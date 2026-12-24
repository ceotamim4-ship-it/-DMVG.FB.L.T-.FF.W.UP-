package com.example.automation

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * In-app Call Automation coordinator storing active clone selections and rule flags.
 * Uses no AccessibilityService / BIND_ACCESSIBILITY_SERVICE permission so APKs remain
 * compliant and avoid Google Play Protect Enhanced Fraud Protection blocks.
 */
object AutoCallAccessibilityService {
    val selectedCloneUserIds: MutableSet<Int> = mutableSetOf()

    @Volatile var option1HideApp: Boolean = true
    @Volatile var option2AutoReceive1000ms: Boolean = true
    @Volatile var option3AutoRejectFastJoin: Boolean = false
    @Volatile var option5BypassLoadingTimer: Boolean = true

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun triggerMasterJoinAudioCallAllSelected(): Int {
        val count = selectedCloneUserIds.size
        if (count > 0) {
            val bypassTag = if (option5BypassLoadingTimer) " [Timer Bypass]" else ""
            _events.tryEmit("JOIN ALL triggered for $count selected clone(s)$bypassTag")
        }
        return count
    }
}
