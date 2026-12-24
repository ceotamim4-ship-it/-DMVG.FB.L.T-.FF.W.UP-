package com.example.audio

import com.example.data.model.BoosterSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * JNI Bridge for libtwinspace_dsp.so (compiled from app/src/main/cpp/ including
 * native-audio-booster.cpp when NDK is present).
 * Automatically falls back to the identical Kotlin DSP engine so the app always compiles
 * and runs identically inside environments without NDK/CMake installed.
 */
object NativeAudioDspBridge {

    val isNativeLoaded: Boolean = runCatching {
        System.loadLibrary("twinspace_dsp")
        true
    }.getOrDefault(false)

    private val kotlinFallback = KotlinAudioDspEngine()

    private external fun nativeInit(sampleRate: Int)
    private external fun nativeUpdateParams(
        micGain: Int,
        echoEffect: Int,
        beatEnhancement: Int,
        bassBoost: Int,
        masterVolume: Int,
        hookEnabled: Boolean
    )
    private external fun nativeProcessPcm16(buffer: ShortArray, length: Int): FloatArray
    private external fun nativeReset()
    private external fun nativeRelease()

    fun init(sampleRate: Int) {
        if (isNativeLoaded) {
            nativeInit(sampleRate)
        } else {
            kotlinFallback.setSampleRate(sampleRate)
        }
    }

    fun updateParams(settings: BoosterSettings) {
        if (isNativeLoaded) {
            nativeUpdateParams(
                settings.micGain,
                settings.echoEffect,
                settings.beatEnhancement,
                settings.bassBoost,
                settings.masterVolume,
                settings.hookAudioInputEnabled
            )
        } else {
            kotlinFallback.updateParams(settings)
        }
    }

    fun processPcm16(buffer: ShortArray, length: Int): Pair<Float, Float> {
        return if (isNativeLoaded) {
            val metrics = nativeProcessPcm16(buffer, length)
            Pair(metrics.getOrElse(0) { 0f }, metrics.getOrElse(1) { 0f })
        } else {
            kotlinFallback.processPcm16(buffer, length)
        }
    }

    fun reset() {
        if (isNativeLoaded) nativeReset() else kotlinFallback.reset()
    }

    fun release() {
        if (isNativeLoaded) nativeRelease() else kotlinFallback.reset()
    }
}

private class KotlinAudioDspEngine(private var sampleRate: Int = 48_000) {
    private var echoBuffer = FloatArray(48_000)
    private var echoIdx = 0
    private var lowPassState = 0f

    @Volatile private var micGain = 1.0f
    @Volatile private var echoEffect = 0.0f
    @Volatile private var beatEnhancement = 0.0f
    @Volatile private var bassBoost = 0.0f
    @Volatile private var masterVolume = 1.0f
    @Volatile private var crystalClear = true
    @Volatile private var hookEnabled = false

    fun setSampleRate(rate: Int) {
        sampleRate = rate.coerceAtLeast(8000)
        echoBuffer = FloatArray(sampleRate.coerceAtLeast(1024))
        echoIdx = 0
    }

    fun updateParams(settings: BoosterSettings) {
        micGain = 1.0f + (settings.micGain.coerceIn(0, 20_000) / 200.0f)
        echoEffect = settings.echoEffect.coerceIn(0, 20_000) / 20_000.0f
        beatEnhancement = settings.beatEnhancement.coerceIn(0, 20_000) / 5_000.0f
        bassBoost = settings.bassBoost.coerceIn(0, 20_000) / 4_000.0f
        masterVolume = 1.0f + (settings.masterVolume.coerceIn(0, 50_000) / 500.0f)
        crystalClear = settings.crystalClearEnabled
        hookEnabled = settings.hookAudioInputEnabled
    }

    fun processPcm16(buffer: ShortArray, length: Int): Pair<Float, Float> {
        if (length <= 0) return Pair(0f, 0f)

        val gain = micGain
        val echo = echoEffect
        val beat = beatEnhancement
        val bass = bassBoost
        val masterVol = masterVolume
        val gateOn = crystalClear
        val hookOn = hookEnabled
        val echoSize = echoBuffer.size

        var inEnergy = 0.0
        var outEnergy = 0.0

        for (i in 0 until length) {
            var s = buffer[i] / 32768.0f
            inEnergy += s * s

            if (hookOn) {
                // Crystal Clear noise gate
                if (gateOn && abs(s) < 0.015f) {
                    s *= 0.1f
                }

                // One-pole low-pass bass boost
                lowPassState += 0.15f * (s - lowPassState)
                s += lowPassState * bass

                // Vocal transient / beat enhancement
                if (abs(s) > 0.25f) {
                    s *= (1.0f + beat * 0.4f)
                }

                // Raw mic gain
                s *= gain

                // 1-second echo delay line with 0.65 feedback
                val delayed = echoBuffer[echoIdx]
                echoBuffer[echoIdx] = s + delayed * (echo * 0.65f)
                echoIdx = (echoIdx + 1) % echoSize
                s += delayed * echo

                // Master output scaling + hard clamp
                s *= masterVol
                s = s.coerceIn(-1.0f, 1.0f)
            } else {
                s = (s * 0.65f).coerceIn(-1.0f, 1.0f)
            }

            outEnergy += s * s
            buffer[i] = (s * 32767.0f).toInt().toShort()
        }

        return Pair(
            sqrt(inEnergy / length).toFloat(),
            sqrt(outEnergy / length).toFloat()
        )
    }

    fun reset() {
        echoBuffer.fill(0f)
        echoIdx = 0
        lowPassState = 0f
    }
}
