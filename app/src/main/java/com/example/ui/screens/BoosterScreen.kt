package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AudioTelemetry
import com.example.data.model.BoosterSettings
import com.example.ui.components.AudioWaveformCanvas
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.MintSecondary

@Composable
fun BoosterScreen(
    settings: BoosterSettings,
    telemetry: AudioTelemetry,
    onMicGainChange: (Int) -> Unit,
    onEchoChange: (Int) -> Unit,
    onBeatChange: (Int) -> Unit,
    onBassChange: (Int) -> Unit,
    onMasterChange: (Int) -> Unit,
    onCrystalClearChange: (Boolean) -> Unit,
    onHookAudioChange: (Boolean) -> Unit,
    onResetDsp: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Virtual Mic DSP",
                subtitle = "Full-scale audio injection for cloned voice, gaming & live apps",
                trailing = {
                    TextButton(
                        onClick = onResetDsp,
                        modifier = Modifier.testTag("reset_dsp_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.dsp_reset))
                    }
                }
            )
        }

        // Live Waveform & Telemetry Console
        item {
            TelemetryConsoleCard(settings = settings, telemetry = telemetry)
        }

        // Master Hook & Crystal Clear Switches
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BoosterToggleCard(
                    title = stringResource(R.string.dsp_hook_audio),
                    subtitle = stringResource(R.string.dsp_hook_audio_sub),
                    checked = settings.hookAudioInputEnabled,
                    accentColor = MintSecondary,
                    icon = Icons.Rounded.Mic,
                    testTag = "hook_audio_toggle",
                    onCheckedChange = onHookAudioChange
                )
                BoosterToggleCard(
                    title = stringResource(R.string.dsp_crystal_clear),
                    subtitle = stringResource(R.string.dsp_crystal_clear_sub),
                    checked = settings.crystalClearEnabled,
                    accentColor = CyanPrimary,
                    icon = Icons.Rounded.AutoAwesome,
                    testTag = "crystal_clear_toggle",
                    onCheckedChange = onCrystalClearChange
                )
            }
        }

        // Quick Tuning Presets
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PresetChip("Voice Studio") {
                    onMicGainChange(7500); onEchoChange(1200); onBeatChange(5500); onBassChange(4000); onMasterChange(22000)
                }
                PresetChip("Ultra Loud") {
                    onMicGainChange(19500); onEchoChange(1500); onBeatChange(14000); onBassChange(11500); onMasterChange(48000)
                }
                PresetChip("Deep Bass") {
                    onMicGainChange(11000); onEchoChange(2000); onBeatChange(8500); onBassChange(19800); onMasterChange(32000)
                }
                PresetChip("Stage Echo") {
                    onMicGainChange(9000); onEchoChange(16500); onBeatChange(6000); onBassChange(7500); onMasterChange(28000)
                }
            }
        }

        // Exact Full-Scale Audio Booster Sliders
        item {
            DspSliderCard(
                title = stringResource(R.string.dsp_mic_gain),
                description = "Raw pre-amplification gain stage",
                value = settings.micGain,
                maxValue = BoosterSettings.MAX_EFFECT_SCALE,
                accentColor = CyanPrimary,
                icon = Icons.Rounded.GraphicEq,
                testTag = "slider_mic_gain",
                onValueChange = onMicGainChange
            )
        }
        item {
            DspSliderCard(
                title = stringResource(R.string.dsp_echo_effect),
                description = "Real-time 190ms delay & feedback buffer",
                value = settings.echoEffect,
                maxValue = BoosterSettings.MAX_EFFECT_SCALE,
                accentColor = Color(0xFF7C4DFF),
                icon = Icons.Rounded.SurroundSound,
                testTag = "slider_echo",
                onValueChange = onEchoChange
            )
        }
        item {
            DspSliderCard(
                title = stringResource(R.string.dsp_beat_enhance),
                description = "Vocal transient & punch envelope boost",
                value = settings.beatEnhancement,
                maxValue = BoosterSettings.MAX_EFFECT_SCALE,
                accentColor = AmberTertiary,
                icon = Icons.Rounded.Waves,
                testTag = "slider_beat",
                onValueChange = onBeatChange
            )
        }
        item {
            DspSliderCard(
                title = stringResource(R.string.dsp_bass_boost),
                description = "110Hz 2nd-order Biquad low-shelf filter",
                value = settings.bassBoost,
                maxValue = BoosterSettings.MAX_EFFECT_SCALE,
                accentColor = MintSecondary,
                icon = Icons.Rounded.Hearing,
                testTag = "slider_bass",
                onValueChange = onBassChange
            )
        }
        item {
            DspSliderCard(
                title = stringResource(R.string.dsp_master_volume),
                description = "Full-range output multiplier + soft limiter",
                value = settings.masterVolume,
                maxValue = BoosterSettings.MAX_MASTER_SCALE,
                accentColor = if (settings.masterVolume > 40000) CrimsonError else CyanPrimary,
                icon = Icons.Rounded.VolumeUp,
                testTag = "slider_master_volume",
                onValueChange = onMasterChange
            )
        }

        // Native Engine Footer Badge
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (telemetry.nativeLibraryLoaded) "NDK C++ Engine: libtwinspace_dsp.so"
                            else "DSP Engine: Kotlin Mirror (C++ ready in cpp/)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${telemetry.sampleRateHz} Hz • ${telemetry.bufferFrames} frames • NS=${if (telemetry.nsAvailable) "HW" else "SW"} • AEC=${if (telemetry.aecAvailable) "HW" else "SW"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = if (telemetry.usingRealMic) "LIVE MIC" else if (telemetry.isCapturing) "MONITOR" else "STANDBY",
                        accentColor = if (telemetry.usingRealMic) MintSecondary else AmberTertiary
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryConsoleCard(
    settings: BoosterSettings,
    telemetry: AudioTelemetry
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .border(
                    1.2.dp,
                    if (telemetry.isClipping) CrimsonError.copy(alpha = 0.7f)
                    else if (settings.hookAudioInputEnabled) MintSecondary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(22.dp)
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = telemetry.activeEffectsSummary,
                    accentColor = if (settings.hookAudioInputEnabled) MintSecondary else CyanPrimary
                )
                Text(
                    text = "${String.format("%.1f", telemetry.peakDb)} dBFS",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (telemetry.isClipping) CrimsonError else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }

            AudioWaveformCanvas(
                samples = telemetry.waveformSamples,
                isActive = settings.hookAudioInputEnabled || telemetry.isCapturing,
                isClipping = telemetry.isClipping,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A0D12))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MeterBar(
                    label = "MIC IN",
                    level = telemetry.inputLevel,
                    color = CyanPrimary,
                    modifier = Modifier.weight(1f)
                )
                MeterBar(
                    label = if (telemetry.isClipping) "OUT CLIP" else "DSP OUT",
                    level = telemetry.outputLevel,
                    color = if (telemetry.isClipping) CrimsonError else MintSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MeterBar(
    label: String,
    level: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${(level * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = color)
        }
        LinearProgressIndicator(
            progress = { level.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = Color(0xFF0A0D12),
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun BoosterToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    icon: ImageVector,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (checked) accentColor.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .border(
                    1.dp,
                    if (checked) accentColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF0A0D12),
                    checkedTrackColor = accentColor
                )
            )
        }
    }
}

@Composable
fun DspSliderCard(
    title: String,
    description: String,
    value: Int,
    maxValue: Int,
    accentColor: Color,
    icon: ImageVector,
    testTag: String,
    onValueChange: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                    Column {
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
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0A0D12))
                        .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "%,d".format(value),
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Slider(
                value = value.toFloat(),
                onValueChange = { onValueChange(it.toInt()) },
                valueRange = 0f..maxValue.toFloat(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = Color(0xFF0A0D12)
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${(value.toFloat() / maxValue * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = accentColor)
                Text("%,d".format(maxValue), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PresetChip(label: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = MaterialTheme.colorScheme.onSurface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    )
}
