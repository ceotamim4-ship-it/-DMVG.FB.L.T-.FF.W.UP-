#pragma once

#include <atomic>
#include <cstdint>
#include <vector>

namespace twinspace {

struct BiquadState {
    float b0 = 1.0f, b1 = 0.0f, b2 = 0.0f;
    float a1 = 0.0f, a2 = 0.0f;
    float x1 = 0.0f, x2 = 0.0f;
    float y1 = 0.0f, y2 = 0.0f;

    void reset() {
        x1 = x2 = y1 = y2 = 0.0f;
    }

    float process(float in) {
        const float out = b0 * in + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
        x2 = x1;
        x1 = in;
        y2 = y1;
        y1 = out;
        return out;
    }
};

/**
 * Real-time lock-free audio DSP engine supporting full-scale voice amplification:
 * - Mic Gain:          0 .. 20,000
 * - Echo Effect:       0 .. 20,000 (delay + feedback buffer)
 * - Beat Enhancement:  0 .. 20,000 (vocal transient envelope punch)
 * - Bass Boost:        0 .. 20,000 (2nd-order Biquad low-shelf filter @ 110Hz)
 * - Master Volume:     0 .. 50,000 (final output multiplier + soft-knee limiter)
 */
class AudioDspEngine {
public:
    explicit AudioDspEngine(int sampleRate = 48000);

    void setSampleRate(int sampleRate);
    void updateParameters(
        int micGain,
        int echoEffect,
        int beatEnhancement,
        int bassBoost,
        int masterVolume,
        bool hookEnabled
    );

    void processPcm16(int16_t* samples, int numSamples);
    void reset();

    float lastInputRms() const { return lastInputRms_.load(std::memory_order_relaxed); }
    float lastOutputRms() const { return lastOutputRms_.load(std::memory_order_relaxed); }

private:
    void recomputeBassShelf(float gainDb);
    static float softLimit(float x);

    int sampleRate_;
    std::atomic<int> micGain_{6500};
    std::atomic<int> echoEffect_{2200};
    std::atomic<int> beatEnhancement_{4800};
    std::atomic<int> bassBoost_{7200};
    std::atomic<int> masterVolume_{18500};
    std::atomic<bool> hookEnabled_{false};

    std::atomic<float> lastInputRms_{0.0f};
    std::atomic<float> lastOutputRms_{0.0f};

    std::vector<float> echoBuffer_;
    size_t echoWriteIdx_ = 0;

    BiquadState bassFilter_;
    float fastEnv_ = 0.0f;
    float slowEnv_ = 0.0f;
};

} // namespace twinspace
