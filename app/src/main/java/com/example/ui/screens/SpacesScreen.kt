package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.CloneInstanceEntity
import com.example.ui.components.RealAppIconOrBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.MintSecondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val LONG_PRESS_DURATION_MS = 3500

@Composable
fun SpacesScreen(
    clones: List<CloneInstanceEntity>,
    floatingSidebarEnabled: Boolean,
    onCloneClick: (CloneInstanceEntity) -> Unit,
    onCloneLongPressComplete: (CloneInstanceEntity) -> Unit,
    onAddCloneClick: () -> Unit,
    onToggleSidebar: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var inspectedClone by remember(clones) { mutableStateOf(clones.firstOrNull()) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 108.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            SandboxHeroBanner(
                cloneCount = clones.size,
                activeCount = clones.count { it.isRunning },
                guardedCount = clones.count { it.isGuardChecked },
                sidebarEnabled = floatingSidebarEnabled,
                onAddClone = onAddCloneClick,
                onToggleSidebar = { onToggleSidebar(!floatingSidebarEnabled) }
            )
        }

        // Section Header + 3.5s hold tip
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioSectionHeader(
                    title = "Cloned Instances",
                    subtitle = "${clones.size} strictly isolated virtual user spaces",
                    trailing = {
                        StatusPill(
                            text = "HOLD 3.5s",
                            accentColor = AmberTertiary,
                            showDot = false
                        )
                    }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = AmberTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.long_press_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Cloned App Grid Tiles with real 3500ms press-and-hold radial progress
        items(items = clones, key = { it.id }) { clone ->
            CloneGridTile(
                clone = clone,
                isSelected = inspectedClone?.id == clone.id,
                onTap = {
                    inspectedClone = clone
                    onCloneClick(clone)
                },
                onHoldComplete = {
                    inspectedClone = clone
                    onCloneLongPressComplete(clone)
                }
            )
        }

        // "+ Clone App" tile at end of grid
        item {
            AddCloneGridTile(onClick = onAddCloneClick)
        }

        // Isolated Storage Sandbox Inspector Card
        inspectedClone?.let { selected ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                StorageIsolationCard(clone = selected)
            }
        }
    }
}

@Composable
private fun SandboxHeroBanner(
    cloneCount: Int,
    activeCount: Int,
    guardedCount: Int,
    sidebarEnabled: Boolean,
    onAddClone: () -> Unit,
    onToggleSidebar: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .border(
                1.dp,
                CyanPrimary.copy(alpha = 0.28f),
                RoundedCornerShape(22.dp)
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_sandbox_hero_1797889527204),
            contentDescription = "Virtual sandbox abstract visualization",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xF01C0205),
                            Color(0xCC120103),
                            Color(0x55080808)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(text = "ROOTLESS SANDBOX", accentColor = CyanPrimary)
                StatusPill(text = "$guardedCount GUARDED", accentColor = MintSecondary)
            }
            Column {
                Text(
                    text = stringResource(R.string.hero_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$cloneCount instances • $activeCount active process slots",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB7C5DA)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAddClone,
                    modifier = Modifier.testTag("hero_clone_app_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanPrimary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clone App", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onToggleSidebar,
                    modifier = Modifier.testTag("hero_sidebar_toggle_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (sidebarEnabled) MintSecondary else Color.White.copy(alpha = 0.35f)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (sidebarEnabled) MintSecondary else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (sidebarEnabled) "Sidebar ON" else "Call Sidebar",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (sidebarEnabled) MintSecondary else Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun CloneGridTile(
    clone: CloneInstanceEntity,
    isSelected: Boolean,
    onTap: () -> Unit,
    onHoldComplete: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val holdProgress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }

    val accent = Color(clone.accentColorHex)
    val borderColor by animateColorAsState(
        when {
            isHolding -> AmberTertiary
            isSelected -> accent.copy(alpha = 0.7f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "tile_border"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isHolding) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(1.2.dp, borderColor, RoundedCornerShape(18.dp))
            .pointerInput(clone.id, clone.customName) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        var triggered = false
                        val job = scope.launch {
                            holdProgress.snapTo(0f)
                            holdProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = LONG_PRESS_DURATION_MS,
                                    easing = LinearEasing
                                )
                            )
                            triggered = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onHoldComplete()
                        }
                        val released = try {
                            tryAwaitRelease()
                        } catch (_: CancellationException) {
                            false
                        }
                        job.cancel()
                        isHolding = false
                        scope.launch { holdProgress.snapTo(0f) }
                        if (released && !triggered) {
                            onTap()
                        }
                    }
                )
            }
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .testTag("clone_tile_uid_${clone.userId}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(66.dp),
            contentAlignment = Alignment.Center
        ) {
            RealAppIconOrBadge(
                packageName = clone.packageName,
                iconKey = clone.iconKey,
                accentColor = accent,
                size = 52.dp
            )

            // 3.5-second continuous hold radial progress ring
            if (holdProgress.value > 0f) {
                Canvas(modifier = Modifier.size(66.dp)) {
                    drawArc(
                        color = AmberTertiary.copy(alpha = 0.25f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = AmberTertiary,
                        startAngle = -90f,
                        sweepAngle = 360f * holdProgress.value,
                        useCenter = false,
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Running / Hidden status indicator
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (clone.isHiddenInBackground) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = "Hidden background active",
                        tint = MintSecondary,
                        modifier = Modifier.size(11.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (clone.isRunning) MintSecondary else MaterialTheme.colorScheme.outline)
                    )
                }
            }

            // User ID badge bottom-left
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xE60A0D12))
                    .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "U${clone.userId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isHolding) "${String.format("%.1f", holdProgress.value * 3.5f)}s / 3.5s" else clone.customName,
                style = MaterialTheme.typography.titleSmall,
                color = if (isHolding) AmberTertiary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${clone.processSlot} • ${if (clone.isGuardChecked) "Guarded" else "Std"}",
                style = MaterialTheme.typography.labelSmall,
                color = if (clone.isGuardChecked) MintSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AddCloneGridTile(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.2.dp, CyanPrimary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("grid_add_clone_button"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(CyanPrimary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.add_clone_action),
                tint = CyanPrimary,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.add_clone_action),
            style = MaterialTheme.typography.titleSmall,
            color = CyanPrimary
        )
    }
}

@Composable
private fun StorageIsolationCard(clone: CloneInstanceEntity) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp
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
                Icon(
                    imageVector = Icons.Rounded.FolderSpecial,
                    contentDescription = null,
                    tint = CyanPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Isolated Sandbox Path • ${clone.customName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusPill(
                    text = "UID ${clone.userId}",
                    accentColor = Color(clone.accentColorHex),
                    showDot = false
                )
            }
            Text(
                text = "DATA  ${clone.isolatedDataPath}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "CACHE ${clone.isolatedCachePath}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = MintSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Process ${clone.processSlot} • Zero cross-instance data leakage",
                    style = MaterialTheme.typography.bodySmall,
                    color = MintSecondary
                )
            }
        }
    }
}
