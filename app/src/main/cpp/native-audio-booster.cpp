#include <jni.h>
#include <algorithm>
#include <atomic>
#include <cmath>
#include <vector>

namespace {
std::atomic<float> gGain{1.0f};
std::atomic<float> gEcho{0.0f};
std::atomic<float> gBeat{0.0f};
std::atomic<float> gBass{0.0f};
std::atomic<float> gMasterVolume{1.0f};
std::atomic<bool> gCrystalClear{true};
std::atomic<bool> gHookAudioInput{false};

std::vector<float> gEchoBuffer(48000, 0.0f);
size_t gEchoIndex = 0;
float gLowPassState = 0.0f;
} // namespace

extern "C" JNIEXPORT void JNICALL
Java_com_example_audio_NativeAudioDspBridge_nativeUpdateBoosterParams(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint gain,
    jint echo,
    jint beat,
    jint bass,
    jint mainVol,
    jboolean crystalClear,
    jboolean hookInput
) {
    gGain.store(1.0f + (static_cast<float>(gain) / 200.0f), std::memory_order_relaxed);
    gEcho.store(static_cast<float>(echo) / 20000.0f, std::memory_order_relaxed);
    gBeat.store(static_cast<float>(beat) / 5000.0f, std::memory_order_relaxed);
    gBass.store(static_cast<float>(bass) / 4000.0f, std::memory_order_relaxed);
    gMasterVolume.store(1.0f + (static_cast<float>(mainVol) / 500.0f), std::memory_order_relaxed);
    gCrystalClear.store(crystalClear == JNI_TRUE, std::memory_order_relaxed);
    gHookAudioInput.store(hookInput == JNI_TRUE, std::memory_order_relaxed);
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_audio_NativeAudioDspBridge_nativeProcessBoosterBuffer(
    JNIEnv* env,
    jobject /*thiz*/,
    jshortArray audioData,
    jint length
) {
    if (!gHookAudioInput.load(std::memory_order_relaxed) || !audioData || length <= 0) return;

    jshort* buffer = env->GetShortArrayElements(audioData, nullptr);
    if (!buffer) return;

    const float gain = gGain.load(std::memory_order_relaxed);
    const float echo = gEcho.load(std::memory_order_relaxed);
    const float beat = gBeat.load(std::memory_order_relaxed);
    const float bass = gBass.load(std::memory_order_relaxed);
    const float masterVol = gMasterVolume.load(std::memory_order_relaxed);
    const bool crystalClear = gCrystalClear.load(std::memory_order_relaxed);
    const size_t bufSize = gEchoBuffer.size();

    for (int i = 0; i < length; ++i) {
        float sample = static_cast<float>(buffer[i]) / 32768.0f;

        // Crystal Clear noise gate
        if (crystalClear && std::abs(sample) < 0.015f) {
            sample *= 0.1f;
        }

        // One-pole low-pass bass boost
        gLowPassState = gLowPassState + 0.15f * (sample - gLowPassState);
        sample += gLowPassState * bass;

        // Vocal transient beat enhancement
        if (std::abs(sample) > 0.25f) {
            sample *= (1.0f + beat * 0.4f);
        }

        // Raw mic gain
        sample *= gain;

        // 1-second circular echo buffer with feedback
        const float delayed = gEchoBuffer[gEchoIndex];
        gEchoBuffer[gEchoIndex] = sample + delayed * (echo * 0.65f);
        gEchoIndex = (gEchoIndex + 1) % bufSize;
        sample += delayed * echo;

        // Master volume multiplier + hard clamp
        sample *= masterVol;
        sample = std::clamp(sample, -1.0f, 1.0f);
        buffer[i] = static_cast<jshort>(sample * 32767.0f);
    }

    env->ReleaseShortArrayElements(audioData, buffer, 0);
}
