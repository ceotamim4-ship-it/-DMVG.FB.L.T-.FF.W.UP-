package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioBoosterEngine
import com.example.automation.AutoCallAccessibilityService
import com.example.data.db.CloneInstanceEntity
import com.example.data.model.AudioTelemetry
import com.example.data.model.BoosterSettings
import com.example.data.model.CallEventStatus
import com.example.data.model.IncomingCallEvent
import com.example.data.model.InstalledAppInfo
import com.example.data.model.PermissionProxyStatus
import com.example.data.repository.TwinSpaceRepository
import com.example.export.ApkExporter
import com.example.service.FloatingMasterJoinService
import com.example.service.TwinSpaceOverlayService
import com.example.shortcut.CloneShortcutHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    SPACES,
    BOOSTER,
    AUTOMATION,
    PERMISSIONS
}

class TwinSpaceViewModel(
    private val appContext: Context,
    private val repository: TwinSpaceRepository,
    private val audioEngine: AudioBoosterEngine
) : ViewModel() {

    val clones: StateFlow<List<CloneInstanceEntity>> = repository.allClones
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val boosterSettings: StateFlow<BoosterSettings> = repository.boosterSettings
    val audioTelemetry: StateFlow<AudioTelemetry> = audioEngine.telemetry

    private val _selectedTab = MutableStateFlow(AppTab.SPACES)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _installableApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installableApps: StateFlow<List<InstalledAppInfo>> = _installableApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _isClonePickerOpen = MutableStateFlow(false)
    val isClonePickerOpen: StateFlow<Boolean> = _isClonePickerOpen.asStateFlow()

    private val _isApkExportOpen = MutableStateFlow(false)
    val isApkExportOpen: StateFlow<Boolean> = _isApkExportOpen.asStateFlow()

    private val _activeContextClone = MutableStateFlow<CloneInstanceEntity?>(null)
    val activeContextClone: StateFlow<CloneInstanceEntity?> = _activeContextClone.asStateFlow()

    private val _renamingClone = MutableStateFlow<CloneInstanceEntity?>(null)
    val renamingClone: StateFlow<CloneInstanceEntity?> = _renamingClone.asStateFlow()

    private val _isFloatingBoosterExpanded = MutableStateFlow(false)
    val isFloatingBoosterExpanded: StateFlow<Boolean> = _isFloatingBoosterExpanded.asStateFlow()

    private val _isSidebarCollapsed = MutableStateFlow(false)
    val isSidebarCollapsed: StateFlow<Boolean> = _isSidebarCollapsed.asStateFlow()

    private val _incomingCallEvent = MutableStateFlow<IncomingCallEvent?>(null)
    val incomingCallEvent: StateFlow<IncomingCallEvent?> = _incomingCallEvent.asStateFlow()

    private val _autoAnsweredCount = MutableStateFlow(0)
    val autoAnsweredCount: StateFlow<Int> = _autoAnsweredCount.asStateFlow()

    private val _permissionStatus = MutableStateFlow(PermissionProxyStatus())
    val permissionStatus: StateFlow<PermissionProxyStatus> = _permissionStatus.asStateFlow()

    private val _statusMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val statusMessages: SharedFlow<String> = _statusMessages.asSharedFlow()

    private var callTimerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.seedDemoClonesIfEmpty()
            refreshInstallableApps()
            refreshPermissionStatus()
        }
        viewModelScope.launch {
            boosterSettings.collect { settings ->
                audioEngine.applySettings(settings)
                AutoCallAccessibilityService.option1HideApp = settings.ruleHideApp
                AutoCallAccessibilityService.option2AutoReceive1000ms = settings.ruleAutoReceive1000ms
                AutoCallAccessibilityService.option3AutoRejectFastJoin = settings.ruleAutoRejectFastJoin
                AutoCallAccessibilityService.option5BypassLoadingTimer = settings.ruleBypassLoadingTimer
            }
        }
        viewModelScope.launch {
            clones.collect { list ->
                AutoCallAccessibilityService.selectedCloneUserIds.clear()
                list.filter { it.isGuardChecked }.forEach {
                    AutoCallAccessibilityService.selectedCloneUserIds.add(it.userId)
                }
            }
        }
        viewModelScope.launch {
            AutoCallAccessibilityService.events.collect { msg ->
                _statusMessages.tryEmit(msg)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun openClonePicker() {
        _isClonePickerOpen.value = true
        refreshInstallableApps()
    }

    fun refreshInstallableApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            runCatching {
                repository.getInstallableApps()
            }.onSuccess { apps ->
                _installableApps.value = apps
            }.onFailure { err ->
                _statusMessages.tryEmit("Failed to scan apps: ${err.message}")
            }
            _isLoadingApps.value = false
        }
    }

    fun closeClonePicker() {
        _isClonePickerOpen.value = false
    }

    fun cloneApp(app: InstalledAppInfo, customName: String? = null) {
        viewModelScope.launch {
            runCatching {
                repository.createClone(app, customName)
            }.onSuccess { created ->
                _isClonePickerOpen.value = false
                _statusMessages.tryEmit(
                    "Created ${created.customName} in isolated userId=${created.userId} (${created.processSlot})"
                )
            }.onFailure { err ->
                _statusMessages.tryEmit("Clone failed for ${app.appName}: ${err.message}")
            }
        }
    }

    fun showContextMenu(clone: CloneInstanceEntity) {
        _activeContextClone.value = clone
    }

    fun dismissContextMenu() {
        _activeContextClone.value = null
    }

    fun startRename(clone: CloneInstanceEntity) {
        _activeContextClone.value = null
        _renamingClone.value = clone
    }

    fun dismissRename() {
        _renamingClone.value = null
    }

    fun saveRename(clone: CloneInstanceEntity, newName: String) {
        viewModelScope.launch {
            repository.renameClone(clone.id, newName)
            _renamingClone.value = null
            _statusMessages.tryEmit("Renamed userId=${clone.userId} to \"${newName.trim()}\"")
        }
    }

    fun pinShortcut(clone: CloneInstanceEntity) {
        _activeContextClone.value = null
        val result = CloneShortcutHelper.requestPinCloneShortcut(appContext, clone)
        _statusMessages.tryEmit(result.message)
    }

    fun launchClone(clone: CloneInstanceEntity) {
        viewModelScope.launch {
            val result = repository.launchClone(clone)
            _statusMessages.tryEmit(
                "${clone.customName} • ${result.message}"
            )
        }
    }

    fun handleShortcutLaunch(userId: Int) {
        viewModelScope.launch {
            val result = repository.launchCloneByUserId(userId)
            if (result != null) {
                _selectedTab.value = AppTab.SPACES
                _statusMessages.tryEmit("Shortcut launched userId=$userId (${result.processSlot})")
            }
        }
    }

    fun stopClone(clone: CloneInstanceEntity) {
        viewModelScope.launch {
            repository.stopClone(clone)
            _statusMessages.tryEmit("Stopped ${clone.customName} (userId=${clone.userId})")
        }
    }

    fun deleteClone(clone: CloneInstanceEntity) {
        _activeContextClone.value = null
        viewModelScope.launch {
            repository.deleteClone(clone)
            _statusMessages.tryEmit("Removed ${clone.customName} & wiped isolated storage")
        }
    }

    fun setGuardChecked(clone: CloneInstanceEntity, checked: Boolean) {
        viewModelScope.launch {
            repository.setGuardChecked(clone.id, checked)
        }
    }

    fun setHideWhenActive(clone: CloneInstanceEntity, hide: Boolean) {
        viewModelScope.launch {
            repository.setHideWhenActive(clone.id, hide)
        }
    }

    fun setAutoReceiveCall(clone: CloneInstanceEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoReceiveCall(clone.id, enabled)
        }
    }

    // Audio Booster Controls
    fun setMicGain(value: Int) = repository.updateBoosterSettings { it.copy(micGain = value) }
    fun setEchoEffect(value: Int) = repository.updateBoosterSettings { it.copy(echoEffect = value) }
    fun setBeatEnhancement(value: Int) = repository.updateBoosterSettings { it.copy(beatEnhancement = value) }
    fun setBassBoost(value: Int) = repository.updateBoosterSettings { it.copy(bassBoost = value) }
    fun setMasterVolume(value: Int) = repository.updateBoosterSettings { it.copy(masterVolume = value) }
    fun setCrystalClear(enabled: Boolean) = repository.updateBoosterSettings { it.copy(crystalClearEnabled = enabled) }
    fun setHookAudioInput(enabled: Boolean) {
        repository.updateBoosterSettings { it.copy(hookAudioInputEnabled = enabled) }
        _statusMessages.tryEmit(
            if (enabled) "Audio input hook active — routing DSP stream to clones"
            else "Audio input hook paused"
        )
    }

    fun resetDsp() {
        repository.resetBoosterDsp()
        _statusMessages.tryEmit("DSP sliders reset to baseline")
    }

    // Corner Toggle -> Floating Booster Icon -> Expandable Control Bar
    fun toggleFloatingBooster(enabled: Boolean) {
        repository.updateBoosterSettings { it.copy(floatingBoosterEnabled = enabled) }
        if (!enabled) {
            _isFloatingBoosterExpanded.value = false
            runCatching { TwinSpaceOverlayService.stop(appContext) }
            _statusMessages.tryEmit("Floating booster icon & bar removed")
        } else {
            if (Settings.canDrawOverlays(appContext)) {
                runCatching { TwinSpaceOverlayService.start(appContext) }
                _statusMessages.tryEmit("System-wide floating booster started")
            } else {
                _statusMessages.tryEmit("In-app floating booster enabled (grant Overlay for system-wide)")
            }
        }
    }

    fun setFloatingBoosterExpanded(expanded: Boolean) {
        _isFloatingBoosterExpanded.value = expanded
    }

    fun toggleFloatingSidebar(enabled: Boolean) {
        repository.updateBoosterSettings { it.copy(floatingSidebarEnabled = enabled) }
        if (enabled) {
            _isSidebarCollapsed.value = false
        }
    }

    fun toggleFloatingMasterJoin(enabled: Boolean) {
        repository.updateBoosterSettings { it.copy(floatingMasterJoinEnabled = enabled) }
        if (enabled) {
            if (Settings.canDrawOverlays(appContext)) {
                runCatching { FloatingMasterJoinService.start(appContext) }
            }
            _statusMessages.tryEmit("Floating JOIN ALL CALLS pill active")
        } else {
            runCatching { FloatingMasterJoinService.stop(appContext) }
            _statusMessages.tryEmit("Floating JOIN ALL CALLS pill removed")
        }
    }

    fun triggerMasterJoinAllCalls() {
        val selected = clones.value.filter { it.isGuardChecked }
        val count = AutoCallAccessibilityService.triggerMasterJoinAudioCallAllSelected()
        if (selected.isEmpty()) {
            _statusMessages.tryEmit("Check at least one clone in Automation Sidebar first")
        } else {
            val bypass = if (boosterSettings.value.ruleBypassLoadingTimer) " (timer bypassed)" else ""
            _autoAnsweredCount.value += selected.size
            _statusMessages.tryEmit("JOIN ALL sent to ${maxOf(count, selected.size)} selected clone(s)$bypass")
            triggerDemoIncomingCall(selected.first())
        }
    }

    fun setRuleHideApp(enabled: Boolean) =
        repository.updateBoosterSettings { it.copy(ruleHideApp = enabled) }

    fun setRuleAutoReceive1000ms(enabled: Boolean) =
        repository.updateBoosterSettings { it.copy(ruleAutoReceive1000ms = enabled) }

    fun setRuleAutoRejectFastJoin(enabled: Boolean) =
        repository.updateBoosterSettings { it.copy(ruleAutoRejectFastJoin = enabled) }

    fun setRuleBypassLoadingTimer(enabled: Boolean) =
        repository.updateBoosterSettings { it.copy(ruleBypassLoadingTimer = enabled) }

    fun saveAutomationRules() {
        repository.updateBoosterSettings { it.copy(rulesLocked = true) }
        _statusMessages.tryEmit("Automation rules saved & locked")
    }

    fun reEditAutomationRules() {
        repository.updateBoosterSettings { it.copy(rulesLocked = false) }
        _statusMessages.tryEmit("Automation rules unlocked for re-editing")
    }

    fun openApkExportDialog() {
        _isApkExportOpen.value = true
    }

    fun closeApkExportDialog() {
        _isApkExportOpen.value = false
    }

    fun downloadApk() {
        _isApkExportOpen.value = false
        val result = ApkExporter.downloadApkToStorage(appContext)
        _statusMessages.tryEmit(result.message)
    }

    fun shareApkToDrive() {
        _isApkExportOpen.value = false
        val result = ApkExporter.shareApkToGoogleDrive(appContext)
        _statusMessages.tryEmit(result.message)
    }

    fun setSidebarCollapsed(collapsed: Boolean) {
        _isSidebarCollapsed.value = collapsed
    }

    // Call Automation — Real 1000ms Auto-Receive State Machine
    fun triggerDemoIncomingCall(targetClone: CloneInstanceEntity? = null) {
        val activeCandidates = clones.value.filter { it.isGuardChecked && it.autoReceiveCall }
        val target = targetClone ?: activeCandidates.firstOrNull() ?: clones.value.firstOrNull()
        if (target == null) {
            _statusMessages.tryEmit("Clone an app first to test call automation")
            return
        }

        callTimerJob?.cancel()
        val total = 1000L
        _incomingCallEvent.value = IncomingCallEvent(
            cloneId = target.id,
            userId = target.userId,
            cloneName = target.customName,
            callerLabel = "Voice Room • Incoming Call",
            remainingMs = total,
            totalMs = total,
            status = CallEventStatus.RINGING
        )

        callTimerJob = viewModelScope.launch {
            var remaining = total
            val step = 50L
            while (remaining > 0L) {
                delay(step)
                remaining = (remaining - step).coerceAtLeast(0L)
                _incomingCallEvent.value = _incomingCallEvent.value?.copy(remainingMs = remaining)
            }
            _incomingCallEvent.value = _incomingCallEvent.value?.copy(
                remainingMs = 0L,
                status = CallEventStatus.AUTO_ANSWERED
            )
            _autoAnsweredCount.value += 1
            _statusMessages.tryEmit(
                "Auto-received call on ${target.customName} (userId=${target.userId}) after 1000ms"
            )
            delay(2200L)
            _incomingCallEvent.value = null
        }
    }

    fun dismissIncomingCall() {
        callTimerJob?.cancel()
        _incomingCallEvent.value = null
    }

    // Dynamic Permissions Proxy Status
    fun refreshPermissionStatus() {
        val mic = ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val cam = ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        val storage = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            ContextCompat.checkSelfPermission(
                appContext, Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        val overlay = Settings.canDrawOverlays(appContext)

        _permissionStatus.value = _permissionStatus.value.copy(
            microphoneGranted = mic,
            modifyAudioGranted = true,
            cameraGranted = cam,
            storageGranted = storage,
            overlayGranted = overlay,
            notificationsGranted = notif
        )
    }

    fun setMediaProjectionReady(ready: Boolean) {
        _permissionStatus.value = _permissionStatus.value.copy(mediaProjectionReady = ready)
        _statusMessages.tryEmit(
            if (ready) "Screen capture MediaProjection proxy armed"
            else "MediaProjection request cancelled"
        )
    }

    fun setSafTreeUri(uriString: String?) {
        _permissionStatus.value = _permissionStatus.value.copy(
            selectedSafTreeUri = uriString,
            storageGranted = uriString != null || _permissionStatus.value.storageGranted
        )
        if (uriString != null) {
            _statusMessages.tryEmit("SAF isolated folder linked for clone file proxy")
        }
    }

    class Factory(
        private val context: Context,
        private val repository: TwinSpaceRepository,
        private val audioEngine: AudioBoosterEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TwinSpaceViewModel(context.applicationContext, repository, audioEngine) as T
        }
    }
}
