#include "audio_dsp_engine.h"

#include <algorithm>
#include <cmath>

namespace twinspace {

namespace {
constexpr float kPi = 3.14159265358979323846f;
constexpr float kMaxEffect = 20000.0f;
constexpr float kMaxMaster = 50000.0f;
constexpr float kEchoDelaySeconds = 0.19f;
constexpr float kBassCornerHz = 110.0f;
constexpr float kBassShelfSlope = 0.85f;
} // namespace

AudioDspEngine::AudioDspEngine(int sampleRate) : sampleRate_(std::max(8000, sampleRate)) {
    const size_t delaySamples = static_cast<size_t>(sampleRate_ * kEchoDelaySeconds);
    echoBuffer_.assign(std::max<size_t>(delaySamples, 1024), 0.0f);
    recomputeBassShelf(0.0f);
}

void AudioDspEngine::setSampleRate(int sampleRate) {
    sampleRate_ = std::max(8000, sampleRate);
    const size_t delaySamples = static_cast<size_t>(sampleRate_ * kEchoDelaySeconds);
    echoBuffer_.assign(std::max<size_t>(delaySamples, 1024), 0.0f);
    echoWriteIdx_ = 0;
    bassFilter_.reset();
    recomputeBassShelf((bassBoost_.load(std::memory_order_relaxed) / kMaxEffect) * 14.0f);
}

void AudioDspEngine::updateParameters(
    int micGain,
    int echoEffect,
    int beatEnhancement,
    int bassBoost,
    int masterVolume,
    bool hookEnabled
) {
    micGain_.store(std::clamp(micGain, 0, static_cast<int>(kMaxEffect)), std::memory_order_relaxed);
    echoEffect_.store(std::clamp(echoEffect, 0, static_cast<int>(kMaxEffect)), std::memory_order_relaxed);
    beatEnhancement_.store(std::clamp(beatEnhancement, 0, static_cast<int>(kMaxEffect)), std::memory_order_relaxed);
    const int clampedBass = std::clamp(bassBoost, 0, static_cast<int>(kMaxEffect));
    bassBoost_.store(clampedBass, std::memory_order_relaxed);
    masterVolume_.store(std::clamp(masterVolume, 0, static_cast<int>(kMaxMaster)), std::memory_order_relaxed);
    hookEnabled_.store(hookEnabled, std::memory_order_relaxed);

    recomputeBassShelf((clampedBass / kMaxEffect) * 14.0f);
}

void AudioDspEngine::recomputeBassShelf(float gainDb) {
    const float A = std::pow(10.0f, gainDb / 40.0f);
    const float w0 = 2.0f * kPi * (kBassCornerHz / static_cast<float>(sampleRate_));
    const float cosW0 = std::cos(w0);
    const float sinW0 = std::sin(w0);
    const float alpha = (sinW0 / 2.0f) * std::sqrt((A + 1.0f / A) * (1.0f / kBassShelfSlope - 1.0f) + 2.0f);
    const float twoSqrtAAlpha = 2.0f * std::sqrt(A) * alpha;

    const float b0 = A * ((A + 1.0f) - (A - 1.0f) * cosW0 + twoSqrtAAlpha);
    const float b1 = 2.0f * A * ((A - 1.0f) - (A + 1.0f) * cosW0);
    const float b2 = A * ((A + 1.0f) - (A - 1.0f) * cosW0 - twoSqrtAAlpha);
    const float a0 = (A + 1.0f) + (A - 1.0f) * cosW0 + twoSqrtAAlpha;
    const float a1 = -2.0f * ((A - 1.0f) + (A + 1.0f) * cosW0);
    const float a2 = (A + 1.0f) + (A - 1.0f) * cosW0 - twoSqrtAAlpha;

    bassFilter_.b0 = b0 / a0;
    bassFilter_.b1 = b1 / a0;
    bassFilter_.b2 = b2 / a0;
    bassFilter_.a1 = a1 / a0;
    bassFilter_.a2 = a2 / a0;
}

float AudioDspEngine::softLimit(float x) {
    // Smooth tanh limiter preserving vocal loudness while preventing harsh integer wrap
    if (std::fabs(x) < 0.7f) return x;
    return std::tanh(x * 1.1f);
}

void AudioDspEngine::processPcm16(int16_t* samples, int numSamples) {
    if (!samples || numSamples <= 0) return;

    const float gainNorm = micGain_.load(std::memory_order_relaxed) / kMaxEffect;
    const float echoNorm = echoEffect_.load(std::memory_order_relaxed) / kMaxEffect;
    const float beatNorm = beatEnhancement_.load(std::memory_order_relaxed) / kMaxEffect;
    const float masterNorm = masterVolume_.load(std::memory_order_relaxed) / kMaxMaster;
    const bool hookOn = hookEnabled_.load(std::memory_order_relaxed);

    const float preGain = 1.0f + gainNorm * 11.0f;           // up to +21.5dB raw mic gain
    const float masterGain = 0.25f + masterNorm * 5.75f;     // scaled 0..50,000 multiplier
    const float echoMix = echoNorm * 0.55f;
    const float echoFeedback = echoNorm * 0.42f;
    const size_t echoSize = echoBuffer_.size();

    double inEnergy = 0.0;
    double outEnergy = 0.0;

    for (int i = 0; i < numSamples; ++i) {
        const float raw = static_cast<float>(samples[i]) / 32768.0f;
        inEnergy += static_cast<double>(raw * raw);

        // 1. Pre-amplification gain stage
        float s = raw * preGain;

        // 2. Low-frequency Biquad bass shelf
        s = bassFilter_.process(s);

        // 3. Vocal transient / beat enhancement envelope follower
        const float absSample = std::fabs(s);
        fastEnv_ = 0.28f * absSample + 0.72f * fastEnv_;
        slowEnv_ = 0.015f * absSample + 0.985f * slowEnv_;
        const float transient = std::max(0.0f, fastEnv_ - slowEnv_);
        s *= (1.0f + transient * beatNorm * 3.2f);

        // 4. Real-time circular echo delay & feedback
        const float delayed = echoBuffer_[echoWriteIdx_];
        echoBuffer_[echoWriteIdx_] = s + delayed * echoFeedback;
        echoWriteIdx_ = (echoWriteIdx_ + 1) % echoSize;
        s = s + delayed * echoMix;

        // 5. Master output scaling + soft limiter
        float out = hookOn ? softLimit(s * masterGain) : s * 0.5f;
        out = std::clamp(out, -1.0f, 1.0f);
        outEnergy += static_cast<double>(out * out);

        samples[i] = static_cast<int16_t>(out * 32767.0f);
    }

    lastInputRms_.store(static_cast<float>(std::sqrt(inEnergy / numSamples)), std::memory_order_relaxed);
    lastOutputRms_.store(static_cast<float>(std::sqrt(outEnergy / numSamples)), std::memory_order_relaxed);
}

void AudioDspEngine::reset() {
    std::fill(echoBuffer_.begin(), echoBuffer_.end(), 0.0f);
    echoWriteIdx_ = 0;
    bassFilter_.reset();
    fastEnv_ = slowEnv_ = 0.0f;
    lastInputRms_.store(0.0f, std::memory_order_relaxed);
    lastOutputRms_.store(0.0f, std::memory_order_relaxed);
}

} // namespace twinspace
