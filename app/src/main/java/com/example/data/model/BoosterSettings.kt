package com.example.data.model

data class BoosterSettings(
    val micGain: Int = 6500,             // 0..20,000
    val echoEffect: Int = 2200,          // 0..20,000
    val beatEnhancement: Int = 4800,     // 0..20,000
    val bassBoost: Int = 7200,           // 0..20,000
    val masterVolume: Int = 18500,       // 0..50,000
    val crystalClearEnabled: Boolean = true,
    val hookAudioInputEnabled: Boolean = false,
    val floatingBoosterEnabled: Boolean = false,
    val floatingSidebarEnabled: Boolean = false,
    val floatingMasterJoinEnabled: Boolean = false,
    val ruleHideApp: Boolean = true,
    val ruleAutoReceive1000ms: Boolean = true,
    val ruleAutoRejectFastJoin: Boolean = false,
    val ruleBypassLoadingTimer: Boolean = true,
    val rulesLocked: Boolean = false
) {
    companion object {
        const val MAX_EFFECT_SCALE = 20_000
        const val MAX_MASTER_SCALE = 50_000
    }
}

data class AudioTelemetry(
    val isCapturing: Boolean = false,
    val usingRealMic: Boolean = false,
    val nativeLibraryLoaded: Boolean = false,
    val inputLevel: Float = 0f,          // 0..1 normalized RMS
    val outputLevel: Float = 0f,         // 0..1 normalized post-DSP RMS
    val peakDb: Float = -60f,            // dBFS display value
    val isClipping: Boolean = false,
    val activeEffectsSummary: String = "Idle",
    val sampleRateHz: Int = 48_000,
    val bufferFrames: Int = 512,
    val nsAvailable: Boolean = false,
    val aecAvailable: Boolean = false,
    val waveformSamples: List<Float> = List(28) { 0.08f }
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val category: String,
    val accentColorHex: Long,
    val iconKey: String,
    val isSystemOrDemo: Boolean = false
)

data class IncomingCallEvent(
    val cloneId: Int,
    val userId: Int,
    val cloneName: String,
    val callerLabel: String,
    val remainingMs: Long,
    val totalMs: Long = 1000L,
    val status: CallEventStatus = CallEventStatus.RINGING
)

enum class CallEventStatus {
    RINGING,
    AUTO_ANSWERED,
    DISMISSED
}

data class PermissionProxyStatus(
    val microphoneGranted: Boolean = false,
    val modifyAudioGranted: Boolean = true,
    val cameraGranted: Boolean = false,
    val storageGranted: Boolean = false,
    val mediaProjectionReady: Boolean = false,
    val overlayGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val selectedSafTreeUri: String? = null
)
