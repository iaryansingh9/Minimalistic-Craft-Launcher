package com.minimalistic.craftlauncher.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Process-local runtime coordinator between Launcher UI and local Accessibility/Notification services.
 */
object WellbeingRuntimeState {

    private val _isAccessibilityRunning = MutableStateFlow(false)
    val isAccessibilityRunning: StateFlow<Boolean> = _isAccessibilityRunning.asStateFlow()

    private val _lockScreenRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val lockScreenRequests: SharedFlow<Unit> = _lockScreenRequests.asSharedFlow()

    private val _openNotificationsRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val openNotificationsRequests: SharedFlow<Unit> = _openNotificationsRequests.asSharedFlow()

    // Packages temporarily approved after completing Mindful Launch Delay or Time Extension
    private val approvedUntilMs = ConcurrentHashMap<String, Long>()

    fun setAccessibilityRunning(running: Boolean) {
        _isAccessibilityRunning.value = running
    }

    fun requestScreenLock() {
        _lockScreenRequests.tryEmit(Unit)
    }

    fun requestOpenNotifications() {
        _openNotificationsRequests.tryEmit(Unit)
    }

    fun approveTemporaryAccess(packageName: String, durationMs: Long = 2 * 60_000L) {
        approvedUntilMs[packageName] = System.currentTimeMillis() + durationMs
    }

    fun isTemporarilyApproved(packageName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val until = approvedUntilMs[packageName] ?: return false
        return if (until > nowMs) {
            true
        } else {
            approvedUntilMs.remove(packageName)
            false
        }
    }

    fun clearApproval(packageName: String) {
        approvedUntilMs.remove(packageName)
    }
}
