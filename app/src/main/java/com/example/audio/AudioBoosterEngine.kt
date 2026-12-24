package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import androidx.core.content.ContextCompat
import com.example.data.model.AudioTelemetry
import com.example.data.model.BoosterSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sin

class AudioBoosterEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var captureJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null

    private val _telemetry = MutableStateFlow(
        AudioTelemetry(
            nativeLibraryLoaded = NativeAudioDspBridge.isNativeLoaded,
            nsAvailable = NoiseSuppressor.isAvailable(),
            aecAvailable = AcousticEchoCanceler.isAvailable()
        )
    )
    val telemetry: StateFlow<AudioTelemetry> = _telemetry.asStateFlow()

    @Volatile
    private var currentSettings = BoosterSettings()

    init {
        NativeAudioDspBridge.init(SAMPLE_RATE)
    }

    fun applySettings(settings: BoosterSettings) {
        currentSettings = settings
        NativeAudioDspBridge.updateParams(settings)
        noiseSuppressor?.enabled = settings.crystalClearEnabled
        echoCanceler?.enabled = settings.crystalClearEnabled

        val shouldRun = settings.hookAudioInputEnabled || settings.floatingBoosterEnabled
        if (shouldRun && captureJob?.isActive != true) {
            startEngine()
        } else if (!shouldRun && captureJob?.isActive == true) {
            stopEngine()
        } else {
            _telemetry.value = _telemetry.value.copy(
                activeEffectsSummary = buildEffectsSummary(settings)
            )
        }
    }

    fun startEngine() {
        if (captureJob?.isActive == true) return

        captureJob = scope.launch {
            val hasMicPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )

            val startedRealMic = if (hasMicPermission && minBuf > 0) {
                tryStartAudioRecord(max(minBuf, BUFFER_FRAMES * 2))
            } else {
                false
            }

            if (startedRealMic) {
                runRealMicLoop()
            } else {
                runMonitorFallbackLoop()
            }
        }
    }

    private fun tryStartAudioRecord(bufferBytes: Int): Boolean {
        return runCatching {
            val record = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferBytes
            )
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                return@runCatching false
            }
            audioRecord = record
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(record.audioSessionId)?.apply {
                    enabled = currentSettings.crystalClearEnabled
                }
            }
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(record.audioSessionId)?.apply {
                    enabled = currentSettings.crystalClearEnabled
                }
            }
            record.startRecording()
            record.recordingState == AudioRecord.RECORDSTATE_RECORDING
        }.getOrElse {
            releaseAudioResources()
            false
        }
    }

    private suspend fun runRealMicLoop() {
        val pcmBuffer = ShortArray(BUFFER_FRAMES)
        val waveform = ArrayDeque<Float>(WAVEFORM_SIZE).apply { repeat(WAVEFORM_SIZE) { add(0.05f) } }
        try {
            while (scope.isActive && captureJob?.isActive == true) {
                val record = audioRecord ?: break
                val read = record.read(pcmBuffer, 0, pcmBuffer.size)
                if (read > 0) {
                    val (inRms, outRms) = NativeAudioDspBridge.processPcm16(pcmBuffer, read)
                    val db = if (outRms > 0.0001f) (20f * log10(outRms)).coerceIn(-60f, 3f) else -60f
                    waveform.removeFirst()
                    waveform.addLast((outRms * 1.4f).coerceIn(0.04f, 1f))
                    _telemetry.value = AudioTelemetry(
                        isCapturing = true,
                        usingRealMic = true,
                        nativeLibraryLoaded = NativeAudioDspBridge.isNativeLoaded,
                        inputLevel = (inRms * 2.5f).coerceIn(0f, 1f),
                        outputLevel = (outRms * 1.15f).coerceIn(0f, 1f),
                        peakDb = db,
                        isClipping = outRms > 0.92f,
                        activeEffectsSummary = buildEffectsSummary(currentSettings),
                        sampleRateHz = SAMPLE_RATE,
                        bufferFrames = BUFFER_FRAMES,
                        nsAvailable = NoiseSuppressor.isAvailable(),
                        aecAvailable = AcousticEchoCanceler.isAvailable(),
                        waveformSamples = waveform.toList()
                    )
                }
                delay(40L)
            }
        } finally {
            releaseAudioResources()
            _telemetry.value = _telemetry.value.copy(
                isCapturing = false,
                usingRealMic = false,
                inputLevel = 0f,
                outputLevel = 0f,
                peakDb = -60f,
                isClipping = false
            )
        }
    }

    /**
     * Safe live DSP monitor loop when RECORD_AUDIO isn't yet granted or mic hardware is absent.
     * Feeds a low-level reference test tone through the real DSP chain so slider adjustments
     * immediately drive realistic metering and clipping feedback during demo inspection.
     */
    private suspend fun runMonitorFallbackLoop() {
        val pcmBuffer = ShortArray(BUFFER_FRAMES)
        val waveform = ArrayDeque<Float>(WAVEFORM_SIZE).apply { repeat(WAVEFORM_SIZE) { add(0.06f) } }
        var phase = 0.0
        while (scope.isActive && captureJob?.isActive == true) {
            val active = currentSettings.hookAudioInputEnabled
            val baseAmp = if (active) 0.14 else 0.04
            for (i in pcmBuffer.indices) {
                val voiceEnvelope = 0.65 + 0.35 * sin(phase * 0.015)
                val sig = baseAmp * voiceEnvelope * (
                    0.65 * sin(phase) + 0.25 * sin(phase * 2.02) + 0.10 * sin(phase * 0.5)
                )
                pcmBuffer[i] = (sig * 32767.0).toInt().toShort()
                phase += 2.0 * PI * 210.0 / SAMPLE_RATE
            }
            val (inRms, outRms) = NativeAudioDspBridge.processPcm16(pcmBuffer, pcmBuffer.size)
            val db = if (outRms > 0.0001f) (20f * log10(outRms)).coerceIn(-60f, 3f) else -60f
            waveform.removeFirst()
            waveform.addLast((outRms * 1.1f).coerceIn(0.04f, 1f))
            _telemetry.value = AudioTelemetry(
                isCapturing = true,
                usingRealMic = false,
                nativeLibraryLoaded = NativeAudioDspBridge.isNativeLoaded,
                inputLevel = (inRms * 3.0f).coerceIn(0f, 1f),
                outputLevel = outRms.coerceIn(0f, 1f),
                peakDb = db,
                isClipping = outRms > 0.92f,
                activeEffectsSummary = buildEffectsSummary(currentSettings),
                sampleRateHz = SAMPLE_RATE,
                bufferFrames = BUFFER_FRAMES,
                nsAvailable = NoiseSuppressor.isAvailable(),
                aecAvailable = AcousticEchoCanceler.isAvailable(),
                waveformSamples = waveform.toList()
            )
            delay(60L)
        }
    }

    fun stopEngine() {
        captureJob?.cancel()
        captureJob = null
        releaseAudioResources()
        NativeAudioDspBridge.reset()
        _telemetry.value = _telemetry.value.copy(
            isCapturing = false,
            usingRealMic = false,
            inputLevel = 0f,
            outputLevel = 0f,
            peakDb = -60f,
            isClipping = false,
            activeEffectsSummary = "Idle",
            waveformSamples = List(WAVEFORM_SIZE) { 0.06f }
        )
    }

    private fun releaseAudioResources() {
        runCatching {
            noiseSuppressor?.release()
            noiseSuppressor = null
        }
        runCatching {
            echoCanceler?.release()
            echoCanceler = null
        }
        runCatching {
            audioRecord?.stop()
        }
        runCatching {
            audioRecord?.release()
        }
        audioRecord = null
    }

    private fun buildEffectsSummary(settings: BoosterSettings): String {
        val active = buildList {
            if (settings.hookAudioInputEnabled) add("HOOK ON")
            if (settings.crystalClearEnabled) add("NS+AEC")
            if (settings.micGain > 1000) add("GAIN")
            if (settings.bassBoost > 1000) add("BASS")
            if (settings.beatEnhancement > 1000) add("BEAT")
            if (settings.echoEffect > 1000) add("ECHO")
        }
        return if (active.isEmpty()) "Bypass" else active.joinToString(" • ")
    }

    companion object {
        private const val SAMPLE_RATE = 48_000
        private const val BUFFER_FRAMES = 512
        private const val WAVEFORM_SIZE = 28
    }
}
