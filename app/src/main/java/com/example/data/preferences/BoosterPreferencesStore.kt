package com.example.data.preferences

import android.content.Context
import com.example.data.model.BoosterSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BoosterPreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readFromPrefs())
    val settings: StateFlow<BoosterSettings> = _settings.asStateFlow()

    private fun readFromPrefs(): BoosterSettings {
        return BoosterSettings(
            micGain = prefs.getInt(KEY_MIC_GAIN, 6500).coerceIn(0, BoosterSettings.MAX_EFFECT_SCALE),
            echoEffect = prefs.getInt(KEY_ECHO, 2200).coerceIn(0, BoosterSettings.MAX_EFFECT_SCALE),
            beatEnhancement = prefs.getInt(KEY_BEAT, 4800).coerceIn(0, BoosterSettings.MAX_EFFECT_SCALE),
            bassBoost = prefs.getInt(KEY_BASS, 7200).coerceIn(0, BoosterSettings.MAX_EFFECT_SCALE),
            masterVolume = prefs.getInt(KEY_MASTER, 18500).coerceIn(0, BoosterSettings.MAX_MASTER_SCALE),
            crystalClearEnabled = prefs.getBoolean(KEY_CRYSTAL_CLEAR, true),
            hookAudioInputEnabled = prefs.getBoolean(KEY_HOOK_AUDIO, false),
            floatingBoosterEnabled = prefs.getBoolean(KEY_FLOATING_BOOSTER, false),
            floatingSidebarEnabled = prefs.getBoolean(KEY_FLOATING_SIDEBAR, false),
            floatingMasterJoinEnabled = prefs.getBoolean(KEY_FLOATING_MASTER_JOIN, false),
            ruleHideApp = prefs.getBoolean(KEY_RULE_HIDE_APP, true),
            ruleAutoReceive1000ms = prefs.getBoolean(KEY_RULE_AUTO_RECEIVE, true),
            ruleAutoRejectFastJoin = prefs.getBoolean(KEY_RULE_AUTO_REJECT, false),
            ruleBypassLoadingTimer = prefs.getBoolean(KEY_RULE_BYPASS_TIMER, true),
            rulesLocked = prefs.getBoolean(KEY_RULES_LOCKED, false)
        )
    }

    fun update(transform: (BoosterSettings) -> BoosterSettings) {
        val next = transform(_settings.value).let {
            it.copy(
                micGain = it.micGain.coerceIn(0, BoosterSettings.MAX_EFFECT_SCALE),
                echoEffect = it.echoEffect.coerceIn(0, BoosterSettings.MAX_EFFECT_SCALE),
                beatEnhancement = it.beatEnhancement.coerceIn(0, BoosterSettings.MAX_EFFECT_SCALE),
                bassBoost = it.bassBoost.coerceIn(0, BoosterSettings.MAX_EFFECT_SCALE),
                masterVolume = it.masterVolume.coerceIn(0, BoosterSettings.MAX_MASTER_SCALE)
            )
        }
        _settings.value = next
        prefs.edit()
            .putInt(KEY_MIC_GAIN, next.micGain)
            .putInt(KEY_ECHO, next.echoEffect)
            .putInt(KEY_BEAT, next.beatEnhancement)
            .putInt(KEY_BASS, next.bassBoost)
            .putInt(KEY_MASTER, next.masterVolume)
            .putBoolean(KEY_CRYSTAL_CLEAR, next.crystalClearEnabled)
            .putBoolean(KEY_HOOK_AUDIO, next.hookAudioInputEnabled)
            .putBoolean(KEY_FLOATING_BOOSTER, next.floatingBoosterEnabled)
            .putBoolean(KEY_FLOATING_SIDEBAR, next.floatingSidebarEnabled)
            .putBoolean(KEY_FLOATING_MASTER_JOIN, next.floatingMasterJoinEnabled)
            .putBoolean(KEY_RULE_HIDE_APP, next.ruleHideApp)
            .putBoolean(KEY_RULE_AUTO_RECEIVE, next.ruleAutoReceive1000ms)
            .putBoolean(KEY_RULE_AUTO_REJECT, next.ruleAutoRejectFastJoin)
            .putBoolean(KEY_RULE_BYPASS_TIMER, next.ruleBypassLoadingTimer)
            .putBoolean(KEY_RULES_LOCKED, next.rulesLocked)
            .apply()
    }

    fun resetDsp() {
        update {
            it.copy(
                micGain = 0,
                echoEffect = 0,
                beatEnhancement = 0,
                bassBoost = 0,
                masterVolume = 10_000,
                crystalClearEnabled = true,
                hookAudioInputEnabled = false
            )
        }
    }

    companion object {
        private const val PREFS_NAME = "twinspace_booster_prefs"
        private const val KEY_MIC_GAIN = "mic_gain"
        private const val KEY_ECHO = "echo_effect"
        private const val KEY_BEAT = "beat_enhancement"
        private const val KEY_BASS = "bass_boost"
        private const val KEY_MASTER = "master_volume"
        private const val KEY_CRYSTAL_CLEAR = "crystal_clear"
        private const val KEY_HOOK_AUDIO = "hook_audio"
        private const val KEY_FLOATING_BOOSTER = "floating_booster"
        private const val KEY_FLOATING_SIDEBAR = "floating_sidebar"
        private const val KEY_FLOATING_MASTER_JOIN = "floating_master_join"
        private const val KEY_RULE_HIDE_APP = "rule_hide_app"
        private const val KEY_RULE_AUTO_RECEIVE = "rule_auto_receive"
        private const val KEY_RULE_AUTO_REJECT = "rule_auto_reject"
        private const val KEY_RULE_BYPASS_TIMER = "rule_bypass_timer"
        private const val KEY_RULES_LOCKED = "rules_locked"
    }
}
