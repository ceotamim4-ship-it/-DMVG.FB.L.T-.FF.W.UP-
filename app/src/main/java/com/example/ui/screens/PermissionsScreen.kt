package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PermissionProxyStatus
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.MintSecondary

@Composable
fun PermissionsScreen(
    status: PermissionProxyStatus,
    nativeDspLoaded: Boolean,
    onRequestMic: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestStorageSaf: () -> Unit,
    onRequestMediaProjection: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onRequestNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCount = listOf(
        status.microphoneGranted,
        status.cameraGranted,
        status.storageGranted,
        status.mediaProjectionReady,
        status.overlayGranted,
        status.notificationsGranted
    ).count { it }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Dynamic Proxy",
                subtitle = "Grant host permissions once to proxy safely to all cloned apps",
                trailing = {
                    StatusPill(
                        text = "$activeCount / 6 READY",
                        accentColor = if (activeCount >= 4) MintSecondary else AmberTertiary
                    )
                }
            )
        }

        item {
            PermissionProxyCard(
                title = stringResource(R.string.permission_mic_title),
                description = stringResource(R.string.permission_mic_desc),
                icon = Icons.Rounded.Mic,
                accentColor = CyanPrimary,
                granted = status.microphoneGranted,
                buttonLabel = stringResource(R.string.grant_action),
                testTag = "grant_mic_button",
                onClick = onRequestMic
            )
        }
        item {
            PermissionProxyCard(
                title = stringResource(R.string.permission_overlay_title),
                description = stringResource(R.string.permission_overlay_desc),
                icon = Icons.Rounded.Layers,
                accentColor = MintSecondary,
                granted = status.overlayGranted,
                buttonLabel = stringResource(R.string.settings_action),
                testTag = "grant_overlay_button",
                onClick = onOpenOverlaySettings
            )
        }
        item {
            PermissionProxyCard(
                title = stringResource(R.string.permission_camera_title),
                description = stringResource(R.string.permission_camera_desc),
                icon = Icons.Rounded.CameraAlt,
                accentColor = AmberTertiary,
                granted = status.cameraGranted,
                buttonLabel = stringResource(R.string.grant_action),
                testTag = "grant_camera_button",
                onClick = onRequestCamera
            )
        }
        item {
            PermissionProxyCard(
                title = stringResource(R.string.permission_storage_title),
                description = status.selectedSafTreeUri?.let { "Linked SAF folder: $it" }
                    ?: stringResource(R.string.permission_storage_desc),
                icon = Icons.Rounded.FolderOpen,
                accentColor = Color(0xFF448AFF),
                granted = status.storageGranted,
                buttonLabel = "Link Folder",
                testTag = "grant_storage_button",
                onClick = onRequestStorageSaf
            )
        }
        item {
            PermissionProxyCard(
                title = stringResource(R.string.permission_projection_title),
                description = stringResource(R.string.permission_projection_desc),
                icon = Icons.Rounded.Cast,
                accentColor = Color(0xFF7C4DFF),
                granted = status.mediaProjectionReady,
                buttonLabel = "Authorize",
                testTag = "grant_projection_button",
                onClick = onRequestMediaProjection
            )
        }
        item {
            PermissionProxyCard(
                title = stringResource(R.string.permission_notif_title),
                description = stringResource(R.string.permission_notif_desc),
                icon = Icons.Rounded.NotificationsActive,
                accentColor = CyanPrimary,
                granted = status.notificationsGranted,
                buttonLabel = stringResource(R.string.grant_action),
                testTag = "grant_notif_button",
                onClick = onRequestNotifications
            )
        }

        // Virtualization & NDK Architecture Summary Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Architecture & Native Hooks",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    ArchDetailRow("Sandbox Adapter", "Isolated userId FS + VirtualEngineAdapter")
                    ArchDetailRow("Local NDK DSP", if (nativeDspLoaded) "libtwinspace_dsp.so Loaded" else "cpp/ CMake Ready (Kotlin Fallback)")
                    ArchDetailRow("Hook Targets", "AudioRecord / OpenSL ES / AAudio")
                    ArchDetailRow("Shortcut Mode", "ShortcutManagerCompat (userId Intent)")
                }
            }
        }
    }
}

@Composable
private fun PermissionProxyCard(
    title: String,
    description: String,
    icon: ImageVector,
    accentColor: Color,
    granted: Boolean,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .border(
                    1.dp,
                    if (granted) MintSecondary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(18.dp)
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background((if (granted) MintSecondary else accentColor).copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (granted) MintSecondary else accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (granted) {
                StatusPill(
                    text = stringResource(R.string.granted_label),
                    accentColor = MintSecondary
                )
            } else {
                Button(
                    onClick = onClick,
                    modifier = Modifier.testTag(testTag),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color(0xFF0A0D12)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(buttonLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ArchDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = CyanPrimary
        )
    }
}
