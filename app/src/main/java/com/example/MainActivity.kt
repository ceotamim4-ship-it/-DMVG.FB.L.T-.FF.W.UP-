package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.TwinSpaceViewModel
import com.example.ui.components.ApkExportSettingsDialog
import com.example.ui.components.CloneContextMenuDialog
import com.example.ui.components.ClonePickerSheet
import com.example.ui.components.FloatingAutomationSidebarOverlay
import com.example.ui.components.FloatingBoosterOverlay
import com.example.ui.components.FloatingMasterJoinOverlay
import com.example.ui.components.IncomingCallAutoReceivePill
import com.example.ui.components.RenameCloneDialog
import com.example.ui.components.RgbMarqueeBrandingBanner
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.BoosterScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.SpacesScreen
import com.example.shortcut.CloneShortcutHelper
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.MintSecondary
import com.example.ui.theme.RedGradBottom
import com.example.ui.theme.RedGradMid
import com.example.ui.theme.RedGradTop
import com.example.ui.theme.TwinSpaceTheme
import com.example.virtual.VirtualSandboxEngine

class MainActivity : ComponentActivity() {

    private var pendingShortcutUserId: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContainer = (application as TwinSpaceApp).container

        val targetPackage = intent.getStringExtra(CloneShortcutHelper.EXTRA_TARGET_CLONE_PACKAGE)
        val userId = intent.getIntExtra(CloneShortcutHelper.EXTRA_CLONE_USER_ID, 0)
        if (!targetPackage.isNullOrEmpty()) {
            val customName = intent.getStringExtra(VirtualSandboxEngine.EXTRA_CUSTOM_NAME)
                ?.takeIf { it.isNotBlank() } ?: "Clone #$userId"
            launchClonedApp(appContainer, targetPackage, userId, customName)
            finish()
            return
        }

        enableEdgeToEdge()
        pendingShortcutUserId = extractShortcutUserId(intent)

        setContent {
            TwinSpaceTheme(darkTheme = true) {
                val vm: TwinSpaceViewModel = viewModel(
                    factory = TwinSpaceViewModel.Factory(
                        context = applicationContext,
                        repository = appContainer.repository,
                        audioEngine = appContainer.audioBoosterEngine
                    )
                )

                LaunchedEffect(pendingShortcutUserId) {
                    pendingShortcutUserId?.let { uid ->
                        vm.handleShortcutLaunch(uid)
                        pendingShortcutUserId = null
                    }
                }

                TwinSpaceRoot(viewModel = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val targetPackage = intent.getStringExtra(CloneShortcutHelper.EXTRA_TARGET_CLONE_PACKAGE)
        val userId = intent.getIntExtra(CloneShortcutHelper.EXTRA_CLONE_USER_ID, 0)
        if (!targetPackage.isNullOrEmpty()) {
            val appContainer = (application as TwinSpaceApp).container
            val customName = intent.getStringExtra(VirtualSandboxEngine.EXTRA_CUSTOM_NAME)
                ?.takeIf { it.isNotBlank() } ?: "Clone #$userId"
            launchClonedApp(appContainer, targetPackage, userId, customName)
            finish()
            return
        }
        pendingShortcutUserId = extractShortcutUserId(intent)
    }

    private fun launchClonedApp(
        appContainer: AppContainer,
        targetPackage: String,
        userId: Int,
        customName: String
    ) {
        appContainer.sandboxEngine.launchInSandbox(
            context = this,
            userId = userId,
            packageName = targetPackage,
            customName = customName
        )
    }

    private fun extractShortcutUserId(intent: Intent?): Int? {
        if (intent?.action == VirtualSandboxEngine.ACTION_LAUNCH_CLONE &&
            intent.hasExtra(VirtualSandboxEngine.EXTRA_VIRTUAL_USER_ID)
        ) {
            return intent.getIntExtra(VirtualSandboxEngine.EXTRA_VIRTUAL_USER_ID, -1)
                .takeIf { it >= 0 }
        }
        return null
    }
}

@Composable
private fun TwinSpaceRoot(viewModel: TwinSpaceViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val clones by viewModel.clones.collectAsStateWithLifecycle()
    val boosterSettings by viewModel.boosterSettings.collectAsStateWithLifecycle()
    val audioTelemetry by viewModel.audioTelemetry.collectAsStateWithLifecycle()
    val installableApps by viewModel.installableApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val isClonePickerOpen by viewModel.isClonePickerOpen.collectAsStateWithLifecycle()
    val isApkExportOpen by viewModel.isApkExportOpen.collectAsStateWithLifecycle()
    val activeContextClone by viewModel.activeContextClone.collectAsStateWithLifecycle()
    val renamingClone by viewModel.renamingClone.collectAsStateWithLifecycle()
    val isBoosterExpanded by viewModel.isFloatingBoosterExpanded.collectAsStateWithLifecycle()
    val isSidebarCollapsed by viewModel.isSidebarCollapsed.collectAsStateWithLifecycle()
    val incomingCallEvent by viewModel.incomingCallEvent.collectAsStateWithLifecycle()
    val autoAnsweredCount by viewModel.autoAnsweredCount.collectAsStateWithLifecycle()
    val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.statusMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = selectedTab != AppTab.SPACES) {
        viewModel.selectTab(AppTab.SPACES)
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.refreshPermissionStatus() }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissionStatus() }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissionStatus() }

    val safFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            viewModel.setSafTreeUri(uri.toString())
        }
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.setMediaProjectionReady(result.resultCode == Activity.RESULT_OK)
    }

    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissionStatus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(RedGradTop, RedGradMid, RedGradBottom)
                )
            )
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(bottom = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TwinSpaceTopBar(
                        floatingBoosterEnabled = boosterSettings.floatingBoosterEnabled,
                        onOpenSettings = viewModel::openApkExportDialog,
                        onFloatingBoosterToggle = viewModel::toggleFloatingBooster
                    )
                    // Requested Branding Banner: Image 1 + [Dev Credit + Animated RGB Marquee Box] + Image 2
                    RgbMarqueeBrandingBanner()
                }
            },
            floatingActionButton = {
                if (selectedTab == AppTab.SPACES) {
                    FloatingActionButton(
                        onClick = viewModel::openClonePicker,
                        modifier = Modifier.testTag("fab_clone_app"),
                        containerColor = CyanPrimary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.add_clone_action)
                        )
                    }
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = Color(0xF0120406),
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = selectedTab == AppTab.SPACES,
                        onClick = { viewModel.selectTab(AppTab.SPACES) },
                        icon = {
                            Icon(
                                if (selectedTab == AppTab.SPACES) Icons.Rounded.Apps else Icons.Outlined.Apps,
                                contentDescription = stringResource(R.string.tab_spaces)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_spaces)) },
                        colors = navItemColors(),
                        modifier = Modifier.testTag("nav_tab_spaces")
                    )
                    NavigationBarItem(
                        selected = selectedTab == AppTab.BOOSTER,
                        onClick = { viewModel.selectTab(AppTab.BOOSTER) },
                        icon = {
                            Icon(
                                if (selectedTab == AppTab.BOOSTER) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq,
                                contentDescription = stringResource(R.string.tab_booster)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_booster)) },
                        colors = navItemColors(),
                        modifier = Modifier.testTag("nav_tab_booster")
                    )
                    NavigationBarItem(
                        selected = selectedTab == AppTab.AUTOMATION,
                        onClick = { viewModel.selectTab(AppTab.AUTOMATION) },
                        icon = {
                            Icon(
                                if (selectedTab == AppTab.AUTOMATION) Icons.Rounded.Shield else Icons.Outlined.Shield,
                                contentDescription = stringResource(R.string.tab_automation)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_automation)) },
                        colors = navItemColors(),
                        modifier = Modifier.testTag("nav_tab_automation")
                    )
                    NavigationBarItem(
                        selected = selectedTab == AppTab.PERMISSIONS,
                        onClick = { viewModel.selectTab(AppTab.PERMISSIONS) },
                        icon = {
                            Icon(
                                if (selectedTab == AppTab.PERMISSIONS) Icons.Rounded.AdminPanelSettings else Icons.Outlined.AdminPanelSettings,
                                contentDescription = stringResource(R.string.tab_permissions)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_permissions)) },
                        colors = navItemColors(),
                        modifier = Modifier.testTag("nav_tab_permissions")
                    )
                }
            }
        ) { innerPadding ->
            Crossfade(
                targetState = selectedTab,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "tab_crossfade"
            ) { tab ->
                when (tab) {
                    AppTab.SPACES -> SpacesScreen(
                        clones = clones,
                        floatingSidebarEnabled = boosterSettings.floatingSidebarEnabled,
                        onCloneClick = viewModel::launchClone,
                        onCloneLongPressComplete = viewModel::showContextMenu,
                        onAddCloneClick = viewModel::openClonePicker,
                        onToggleSidebar = viewModel::toggleFloatingSidebar
                    )

                    AppTab.BOOSTER -> BoosterScreen(
                        settings = boosterSettings,
                        telemetry = audioTelemetry,
                        onMicGainChange = viewModel::setMicGain,
                        onEchoChange = viewModel::setEchoEffect,
                        onBeatChange = viewModel::setBeatEnhancement,
                        onBassChange = viewModel::setBassBoost,
                        onMasterChange = viewModel::setMasterVolume,
                        onCrystalClearChange = viewModel::setCrystalClear,
                        onHookAudioChange = viewModel::setHookAudioInput,
                        onResetDsp = viewModel::resetDsp
                    )

                    AppTab.AUTOMATION -> AutomationScreen(
                        clones = clones,
                        settings = boosterSettings,
                        autoAnsweredCount = autoAnsweredCount,
                        onToggleFloatingSidebar = viewModel::toggleFloatingSidebar,
                        onToggleFloatingMasterJoin = viewModel::toggleFloatingMasterJoin,
                        onTriggerMasterJoinAll = viewModel::triggerMasterJoinAllCalls,
                        onRuleHideAppChange = viewModel::setRuleHideApp,
                        onRuleAutoReceiveChange = viewModel::setRuleAutoReceive1000ms,
                        onRuleAutoRejectChange = viewModel::setRuleAutoRejectFastJoin,
                        onRuleBypassTimerChange = viewModel::setRuleBypassLoadingTimer,
                        onSaveRules = viewModel::saveAutomationRules,
                        onReEditRules = viewModel::reEditAutomationRules,
                        onGuardCheckedChange = viewModel::setGuardChecked,
                        onHideWhenActiveChange = viewModel::setHideWhenActive,
                        onAutoReceiveChange = viewModel::setAutoReceiveCall,
                        onTriggerDemoCall = viewModel::triggerDemoIncomingCall
                    )

                    AppTab.PERMISSIONS -> PermissionsScreen(
                        status = permissionStatus,
                        nativeDspLoaded = audioTelemetry.nativeLibraryLoaded,
                        onRequestMic = {
                            micLauncher.launch(
                                arrayOf(
                                    Manifest.permission.RECORD_AUDIO,
                                    Manifest.permission.MODIFY_AUDIO_SETTINGS
                                )
                            )
                        },
                        onRequestCamera = {
                            cameraLauncher.launch(Manifest.permission.CAMERA)
                        },
                        onRequestStorageSaf = {
                            safFolderLauncher.launch(null)
                        },
                        onRequestMediaProjection = {
                            val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                            mediaProjectionLauncher.launch(mgr.createScreenCaptureIntent())
                        },
                        onOpenOverlaySettings = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            overlaySettingsLauncher.launch(intent)
                        },
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.refreshPermissionStatus()
                            }
                        }
                    )
                }
            }
        }

        // In-App Draggable Floating Booster Icon -> Expandable Control Bar
        FloatingBoosterOverlay(
            visible = boosterSettings.floatingBoosterEnabled,
            expanded = isBoosterExpanded,
            settings = boosterSettings,
            onExpandToggle = viewModel::setFloatingBoosterExpanded,
            onMicGainChange = viewModel::setMicGain,
            onEchoChange = viewModel::setEchoEffect,
            onBeatChange = viewModel::setBeatEnhancement,
            onBassChange = viewModel::setBassBoost,
            onMasterChange = viewModel::setMasterVolume,
            onCrystalClearChange = viewModel::setCrystalClear,
            onHookAudioChange = viewModel::setHookAudioInput
        )

        // In-App Draggable & Collapsible Clone Guard Sidebar + Auto-Join Pill
        FloatingAutomationSidebarOverlay(
            visible = boosterSettings.floatingSidebarEnabled,
            collapsed = isSidebarCollapsed,
            clones = clones,
            onCollapseToggle = viewModel::setSidebarCollapsed,
            onClose = { viewModel.toggleFloatingSidebar(false) },
            onGuardCheckedChange = viewModel::setGuardChecked,
            onTriggerDemoCall = { viewModel.triggerDemoIncomingCall(null) }
        )

        // In-App Draggable Master "JOIN ALL CALLS" Crimson Pill
        FloatingMasterJoinOverlay(
            visible = boosterSettings.floatingMasterJoinEnabled,
            selectedCount = clones.count { it.isGuardChecked },
            onJoinAllClick = viewModel::triggerMasterJoinAllCalls
        )

        // Animated 1000ms Incoming Call Auto-Receive Pill at Top
        IncomingCallAutoReceivePill(
            event = incomingCallEvent,
            onDismiss = viewModel::dismissIncomingCall,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 92.dp)
        )
    }

    // Clone App Picker Bottom Sheet
    if (isClonePickerOpen) {
        ClonePickerSheet(
            apps = installableApps,
            isLoading = isLoadingApps,
            onRefresh = viewModel::refreshInstallableApps,
            onCloneSelect = { app -> viewModel.cloneApp(app) },
            onDismiss = viewModel::closeClonePicker
        )
    }

    // Settings -> APK Export Dialog (Download / Share to Google Drive)
    if (isApkExportOpen) {
        ApkExportSettingsDialog(
            onDownloadApk = viewModel::downloadApk,
            onShareToDrive = viewModel::shareApkToDrive,
            onDismiss = viewModel::closeApkExportDialog
        )
    }

    // 3.5-Second Long-Press Context Menu
    activeContextClone?.let { clone ->
        CloneContextMenuDialog(
            clone = clone,
            onRename = { viewModel.startRename(clone) },
            onCreateShortcut = { viewModel.pinShortcut(clone) },
            onDelete = { viewModel.deleteClone(clone) },
            onDismiss = viewModel::dismissContextMenu
        )
    }

    // Rename Dialog
    renamingClone?.let { clone ->
        RenameCloneDialog(
            clone = clone,
            onSave = { newName -> viewModel.saveRename(clone, newName) },
            onDismiss = viewModel::dismissRename
        )
    }
}

@Composable
private fun TwinSpaceTopBar(
    floatingBoosterEnabled: Boolean,
    onOpenSettings: () -> Unit,
    onFloatingBoosterToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            ),
            color = CyanPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        // Settings button opening APK Export Dialog (Download / Google Drive)
        Button(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("top_settings_apk_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFB71C1C),
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = "Settings APK Export", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.settings_action_label),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp)
            )
        }

        // Dedicated Top-Corner Booster Control Toggle
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (floatingBoosterEnabled) MintSecondary.copy(alpha = 0.14f)
                    else Color(0xFF200A0D)
                )
                .border(
                    1.dp,
                    if (floatingBoosterEnabled) MintSecondary.copy(alpha = 0.55f)
                    else Color(0xFF4F1D22),
                    RoundedCornerShape(14.dp)
                )
                .padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.booster_toggle_label),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                color = if (floatingBoosterEnabled) MintSecondary else Color.White
            )
            Switch(
                checked = floatingBoosterEnabled,
                onCheckedChange = onFloatingBoosterToggle,
                modifier = Modifier.testTag("corner_booster_toggle"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF0A0D12),
                    checkedTrackColor = MintSecondary,
                    uncheckedThumbColor = Color(0xFFD9C2C6),
                    uncheckedTrackColor = Color(0xFF331116)
                )
            )
        }
    }
}

@Composable
private fun navItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = CyanPrimary,
    selectedTextColor = CyanPrimary,
    indicatorColor = CyanPrimary.copy(alpha = 0.18f),
    unselectedIconColor = Color(0xFFB59A9E),
    unselectedTextColor = Color(0xFFB59A9E)
)
