#include <jni.h>
#include <android/log.h>
#include <memory>
#include <mutex>

#include "audio_dsp_engine.h"

#define LOG_TAG "TwinSpaceDSP"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

namespace {
std::mutex gEngineMutex;
std::unique_ptr<twinspace::AudioDspEngine> gEngine;
} // namespace

extern "C" {

JNIEXPORT void JNICALL
Java_com_example_audio_NativeAudioDspBridge_nativeInit(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint sampleRate
) {
    std::lock_guard<std::mutex> lock(gEngineMutex);
    gEngine = std::make_unique<twinspace::AudioDspEngine>(sampleRate);
    LOGI("Initialized native TwinSpace DSP engine at %d Hz", sampleRate);
}

JNIEXPORT void JNICALL
Java_com_example_audio_NativeAudioDspBridge_nativeUpdateParams(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint micGain,
    jint echoEffect,
    jint beatEnhancement,
    jint bassBoost,
    jint masterVolume,
    jboolean hookEnabled
) {
    std::lock_guard<std::mutex> lock(gEngineMutex);
    if (!gEngine) return;
    gEngine->updateParameters(
        micGain,
        echoEffect,
        beatEnhancement,
        bassBoost,
        masterVolume,
        hookEnabled == JNI_TRUE
    );
}

JNIEXPORT jfloatArray JNICALL
Java_com_example_audio_NativeAudioDspBridge_nativeProcessPcm16(
    JNIEnv* env,
    jobject /*thiz*/,
    jshortArray pcmBuffer,
    jint length
) {
    std::lock_guard<std::mutex> lock(gEngineMutex);
    jfloatArray metrics = env->NewFloatArray(2);
    float values[2] = {0.0f, 0.0f};

    if (gEngine && pcmBuffer && length > 0) {
        jshort* samples = env->GetShortArrayElements(pcmBuffer, nullptr);
        if (samples) {
            gEngine->processPcm16(reinterpret_cast<int16_t*>(samples), length);
            env->ReleaseShortArrayElements(pcmBuffer, samples, 0);
            values[0] = gEngine->lastInputRms();
            values[1] = gEngine->lastOutputRms();
        }
    }

    env->SetFloatArrayRegion(metrics, 0, 2, values);
    return metrics;
}

JNIEXPORT void JNICALL
Java_com_example_audio_NativeAudioDspBridge_nativeReset(
    JNIEnv* /*env*/,
    jobject /*thiz*/
) {
    std::lock_guard<std::mutex> lock(gEngineMutex);
    if (gEngine) {
        gEngine->reset();
    }
}

JNIEXPORT void JNICALL
Java_com_example_audio_NativeAudioDspBridge_nativeRelease(
    JNIEnv* /*env*/,
    jobject /*thiz*/
) {
    std::lock_guard<std::mutex> lock(gEngineMutex);
    gEngine.reset();
}

} // extern "C"
