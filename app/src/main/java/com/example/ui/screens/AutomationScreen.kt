package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.CloneInstanceEntity
import com.example.data.model.BoosterSettings
import com.example.ui.components.CloneGlyphBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.MintSecondary

@Composable
fun AutomationScreen(
    clones: List<CloneInstanceEntity>,
    settings: BoosterSettings,
    autoAnsweredCount: Int,
    onToggleFloatingSidebar: (Boolean) -> Unit,
    onToggleFloatingMasterJoin: (Boolean) -> Unit,
    onTriggerMasterJoinAll: () -> Unit,
    onRuleHideAppChange: (Boolean) -> Unit,
    onRuleAutoReceiveChange: (Boolean) -> Unit,
    onRuleAutoRejectChange: (Boolean) -> Unit,
    onRuleBypassTimerChange: (Boolean) -> Unit,
    onSaveRules: () -> Unit,
    onReEditRules: () -> Unit,
    onGuardCheckedChange: (CloneInstanceEntity, Boolean) -> Unit,
    onHideWhenActiveChange: (CloneInstanceEntity, Boolean) -> Unit,
    onAutoReceiveChange: (CloneInstanceEntity, Boolean) -> Unit,
    onTriggerDemoCall: (CloneInstanceEntity?) -> Unit,
    modifier: Modifier = Modifier
) {
    val guardedCount = clones.count { it.isGuardChecked }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioSectionHeader(
                title = "Call Automation",
                subtitle = "Floating Sidebar, Master Join All pill & 1000ms auto-receive",
                trailing = {
                    StatusPill(
                        text = "$guardedCount ARMED",
                        accentColor = if (guardedCount > 0) MintSecondary else AmberTertiary
                    )
                }
            )
        }

        // Control Header Card: Sidebar + Master Join All + Demo Call
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, CyanPrimary.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CyanPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.ViewSidebar, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("Floating Automation Sidebar", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("Draggable numbered clone selector", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = settings.floatingSidebarEnabled,
                            onCheckedChange = onToggleFloatingSidebar,
                            modifier = Modifier.testTag("automation_sidebar_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = CyanPrimary)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AmberTertiary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, tint = AmberTertiary, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("Floating Master Join Pill", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("Draggable JOIN ALL CALLS button", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = settings.floatingMasterJoinEnabled,
                            onCheckedChange = onToggleFloatingMasterJoin,
                            modifier = Modifier.testTag("automation_master_join_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF1A0900), checkedTrackColor = AmberTertiary)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onTriggerMasterJoinAll,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("join_all_now_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanPrimary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("JOIN ALL ($guardedCount)", style = MaterialTheme.typography.labelLarge)
                        }
                        StatusPill(
                            text = "JOINED $autoAnsweredCount",
                            accentColor = MintSecondary,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }
        }

        // Global Automation Rule Pack Card (Save / Re-edit)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, AmberTertiary.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Automation Rule Pack",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberTertiary
                        )
                        StatusPill(
                            text = if (settings.rulesLocked) "LOCKED" else "EDITABLE",
                            accentColor = if (settings.rulesLocked) MintSecondary else AmberTertiary
                        )
                    }

                    RuleCheckboxRow(
                        label = "1. Hide Cloned App",
                        checked = settings.ruleHideApp,
                        enabled = !settings.rulesLocked,
                        onCheckedChange = onRuleHideAppChange
                    )
                    RuleCheckboxRow(
                        label = "2. Auto-Receive Call (1000ms)",
                        checked = settings.ruleAutoReceive1000ms,
                        enabled = !settings.rulesLocked,
                        onCheckedChange = onRuleAutoReceiveChange
                    )
                    RuleCheckboxRow(
                        label = "3. Auto-Reject & Fast Join",
                        checked = settings.ruleAutoRejectFastJoin,
                        enabled = !settings.rulesLocked,
                        onCheckedChange = onRuleAutoRejectChange
                    )
                    RuleCheckboxRow(
                        label = "5. Bypass Call Loading Timer",
                        checked = settings.ruleBypassLoadingTimer,
                        enabled = !settings.rulesLocked,
                        accent = MintSecondary,
                        onCheckedChange = onRuleBypassTimerChange
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSaveRules,
                            enabled = !settings.rulesLocked,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("rules_save_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintSecondary,
                                contentColor = Color(0xFF00210E)
                            )
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = onReEditRules,
                            enabled = settings.rulesLocked,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("rules_reedit_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AmberTertiary.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = AmberTertiary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Re-edit", color = AmberTertiary)
                        }
                    }
                }
            }
        }

        // Numbered Clone Guard Rows
        itemsIndexed(clones, key = { _, item -> item.id }) { index, clone ->
            AutomationCloneCard(
                number = index + 1,
                clone = clone,
                onCheckedChange = { onGuardCheckedChange(clone, it) },
                onHideChange = { onHideWhenActiveChange(clone, it) },
                onAutoReceiveChange = { onAutoReceiveChange(clone, it) },
                onTestCall = { onTriggerDemoCall(clone) }
            )
        }
    }
}

@Composable
private fun RuleCheckboxRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    accent: Color = CyanPrimary,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x88080808))
            .padding(start = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
        Checkbox(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = accent,
                checkmarkColor = Color(0xFF080808)
            )
        )
    }
}

@Composable
private fun AutomationCloneCard(
    number: Int,
    clone: CloneInstanceEntity,
    onCheckedChange: (Boolean) -> Unit,
    onHideChange: (Boolean) -> Unit,
    onAutoReceiveChange: (Boolean) -> Unit,
    onTestCall: () -> Unit
) {
    val accent = Color(clone.accentColorHex)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (clone.isGuardChecked) MintSecondary.copy(alpha = 0.06f)
        else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .border(
                    1.dp,
                    if (clone.isGuardChecked) MintSecondary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(18.dp)
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$number",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                CloneGlyphBadge(iconKey = clone.iconKey, accentColor = accent, size = 40.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = clone.customName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "userId=${clone.userId} • ${if (clone.isGuardChecked && clone.hideWhenActive) "Hidden Active" else "Normal"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (clone.isGuardChecked) MintSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Checkbox(
                    checked = clone.isGuardChecked,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag("guard_checkbox_${clone.userId}"),
                    colors = CheckboxDefaults.colors(
                        checkedColor = MintSecondary,
                        checkmarkColor = Color(0xFF00210E)
                    )
                )
            }

            if (clone.isGuardChecked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x99080808))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.hide_when_active_label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Switch(
                        checked = clone.hideWhenActive,
                        onCheckedChange = onHideChange,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = CyanPrimary)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x99080808))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CallReceived, contentDescription = null, tint = MintSecondary, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.auto_receive_label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Switch(
                        checked = clone.autoReceiveCall,
                        onCheckedChange = onAutoReceiveChange,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0A0D12), checkedTrackColor = MintSecondary)
                    )
                }

                OutlinedButton(
                    onClick = onTestCall,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MintSecondary.copy(alpha = 0.45f))
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = MintSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test 1000ms Auto-Receive on #${number}", color = MintSecondary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
