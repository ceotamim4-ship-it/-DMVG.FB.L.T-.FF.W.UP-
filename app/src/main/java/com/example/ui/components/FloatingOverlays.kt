package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.CloneInstanceEntity
import com.example.data.model.BoosterSettings
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.MintSecondary
import kotlin.math.roundToInt

/**
 * In-app interactive Floating Booster Icon -> tap to expand Full Booster Control Bar.
 * Works immediately in the emulator demo AND mirrors TwinSpaceOverlayService when system
 * overlay permission is granted.
 */
@Composable
fun FloatingBoosterOverlay(
    visible: Boolean,
    expanded: Boolean,
    settings: BoosterSettings,
    onExpandToggle: (Boolean) -> Unit,
    onMicGainChange: (Int) -> Unit,
    onEchoChange: (Int) -> Unit,
    onBeatChange: (Int) -> Unit,
    onBassChange: (Int) -> Unit,
    onMasterChange: (Int) -> Unit,
    onCrystalClearChange: (Boolean) -> Unit,
    onHookAudioChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(24f) }
    var offsetY by remember { mutableFloatStateOf(260f) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.8f),
        exit = fadeOut() + scaleOut(targetScale = 0.8f),
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(expanded) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX = (offsetX + dragAmount.x).coerceIn(0f, 820f)
                    offsetY = (offsetY + dragAmount.y).coerceIn(0f, 1500f)
                }
            }
    ) {
        if (!expanded) {
            // Compact Draggable Floating Booster Icon
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(14.dp, CircleShape, ambientColor = CyanPrimary, spotColor = CyanPrimary)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xF5141C29), Color(0xF50A0E15))
                        )
                    )
                    .border(
                        width = 2.dp,
                        color = if (settings.hookAudioInputEnabled) MintSecondary else CyanPrimary,
                        shape = CircleShape
                    )
                    .clickable { onExpandToggle(true) }
                    .testTag("floating_booster_bubble"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Open floating mic booster control bar",
                        tint = if (settings.hookAudioInputEnabled) MintSecondary else CyanPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "DSP",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            // Expanded Full Booster Control Bar
            Surface(
                modifier = Modifier
                    .width(292.dp)
                    .shadow(18.dp, RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xF510151F)
            ) {
                Column(
                    modifier = Modifier
                        .border(1.4.dp, CyanPrimary.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                        .padding(14.dp)
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.DragIndicator, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Mic Booster Bar",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                        }
                        IconButton(
                            onClick = { onExpandToggle(false) },
                            modifier = Modifier.testTag("floating_booster_minimize_button")
                        ) {
                            Icon(
                                Icons.Rounded.Minimize,
                                contentDescription = "Minimize floating booster bar",
                                tint = CyanPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    CompactOverlaySlider("Mic Gain", settings.micGain, BoosterSettings.MAX_EFFECT_SCALE, CyanPrimary, onMicGainChange)
                    CompactOverlaySlider("Echo Effect", settings.echoEffect, BoosterSettings.MAX_EFFECT_SCALE, Color(0xFF7C4DFF), onEchoChange)
                    CompactOverlaySlider("Beat Enhance", settings.beatEnhancement, BoosterSettings.MAX_EFFECT_SCALE, AmberTertiary, onBeatChange)
                    CompactOverlaySlider("Bass Boost", settings.bassBoost, BoosterSettings.MAX_EFFECT_SCALE, MintSecondary, onBassChange)
                    CompactOverlaySlider(
                        "Main Volume",
                        settings.masterVolume,
                        BoosterSettings.MAX_MASTER_SCALE,
                        if (settings.masterVolume > 40_000) CrimsonError else CyanPrimary,
                        onMasterChange
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(16.dp))
                            Text("Crystal Clear", style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
                        Switch(
                            checked = settings.crystalClearEnabled,
                            onCheckedChange = onCrystalClearChange,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0A0D12), checkedTrackColor = CyanPrimary)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, tint = MintSecondary, modifier = Modifier.size(16.dp))
                            Text("Hook Audio Input", style = MaterialTheme.typography.bodySmall, color = MintSecondary, fontWeight = FontWeight.SemiBold)
                        }
                        Switch(
                            checked = settings.hookAudioInputEnabled,
                            onCheckedChange = onHookAudioChange,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0A0D12), checkedTrackColor = MintSecondary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactOverlaySlider(
    label: String,
    value: Int,
    max: Int,
    color: Color,
    onChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB7C5DA))
            Text("%,d".format(value), style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..max.toFloat(),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = Color(0xFF232C3C)
            )
        )
    }
}

/**
 * Draggable & Collapsible Floating Cloned App Automation Sidebar Box + Auto-Join Pill.
 * Lists numbered cloned instances (1, 2, 3...) with checkboxes to activate Hide + Auto-Receive 1000ms.
 */
@Composable
fun FloatingAutomationSidebarOverlay(
    visible: Boolean,
    collapsed: Boolean,
    clones: List<CloneInstanceEntity>,
    onCollapseToggle: (Boolean) -> Unit,
    onClose: () -> Unit,
    onGuardCheckedChange: (CloneInstanceEntity, Boolean) -> Unit,
    onTriggerDemoCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(460f) }
    var offsetY by remember { mutableFloatStateOf(300f) }
    val armedCount = clones.count { it.isGuardChecked }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 0.85f),
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(collapsed) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX = (offsetX + dragAmount.x).coerceIn(0f, 820f)
                    offsetY = (offsetY + dragAmount.y).coerceIn(0f, 1500f)
                }
            }
    ) {
        Surface(
            modifier = Modifier
                .width(if (collapsed) 144.dp else 212.dp)
                .shadow(16.dp, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xF210151F)
        ) {
            Column(
                modifier = Modifier
                    .border(1.2.dp, MintSecondary.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Header + Auto-Join Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MintSecondary.copy(alpha = 0.16f))
                            .clickable { onTriggerDemoCall() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("sidebar_auto_join_pill")
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MintSecondary, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${stringResource(R.string.auto_join_pill_label)} $armedCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onCollapseToggle(!collapsed) },
                            modifier = Modifier.testTag("sidebar_collapse_button")
                        ) {
                            Icon(
                                imageVector = if (collapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                contentDescription = if (collapsed) "Expand sidebar" else "Collapse sidebar",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (!collapsed) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        clones.forEachIndexed { index, clone ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (clone.isGuardChecked) MintSecondary.copy(alpha = 0.12f)
                                        else Color(0xFF171E2A)
                                    )
                                    .padding(start = 8.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${index + 1}.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(clone.accentColorHex),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = clone.customName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Checkbox(
                                    checked = clone.isGuardChecked,
                                    onCheckedChange = { onGuardCheckedChange(clone, it) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = MintSecondary,
                                        checkmarkColor = Color(0xFF00210E)
                                    )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onTriggerDemoCall() }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(14.dp))
                            Text("Test 1s Call", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("sidebar_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close sidebar overlay", tint = Color(0xFF9BA8BC), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Draggable crimson pill ("JOIN ALL CALLS") that joins audio calls across all selected clones.
 */
@Composable
fun FloatingMasterJoinOverlay(
    visible: Boolean,
    selectedCount: Int,
    onJoinAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(40f) }
    var offsetY by remember { mutableFloatStateOf(620f) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 0.85f),
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX = (offsetX + dragAmount.x).coerceIn(0f, 800f)
                    offsetY = (offsetY + dragAmount.y).coerceIn(0f, 1500f)
                }
            }
    ) {
        Row(
            modifier = Modifier
                .shadow(16.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFE53935), Color(0xFFB71C1C))
                    )
                )
                .border(1.8.dp, AmberTertiary, RoundedCornerShape(50))
                .clickable(onClick = onJoinAllClick)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("floating_master_join_pill"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PhoneInTalk,
                contentDescription = stringResource(R.string.join_all_calls_label),
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "${stringResource(R.string.join_all_calls_label)} ($selectedCount)",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
