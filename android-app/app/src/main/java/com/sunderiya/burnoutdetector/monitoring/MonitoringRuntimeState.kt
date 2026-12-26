package com.sunderiya.burnoutdetector.monitoring

import androidx.annotation.MainThread
import com.sunderiya.burnoutdetector.BurnoutAccessibilityService
import com.sunderiya.burnoutdetector.MonitoringGate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal object MonitoringRuntimeState {

    private val _activeSession =
        MutableStateFlow<Long?>(null)

    val activeSession = _activeSession.asStateFlow()

    private val _windowRevision =
        MutableStateFlow(0L)

    val windowRevision = _windowRevision.asStateFlow()

    @MainThread
    fun markActive(session: Long) {

        if (BurnoutAccessibilityService.LIVE_COLLECTION_READY &&
            MonitoringGate.isSessionActive(session)
        ) {
            _activeSession.value = session
        }
    }

    @MainThread
    fun markInactive(session: Long?) {

        if (session == null ||
            _activeSession.value == session
        ) {
            _activeSession.value = null
        }
    }

    fun isActive(session: Long): Boolean {

        return BurnoutAccessibilityService.LIVE_COLLECTION_READY &&
            _activeSession.value == session &&
            MonitoringGate.isSessionActive(session)
    }

    @MainThread
    fun markWindowSaved(session: Long) {

        if (isActive(session)) {
            _windowRevision.value += 1L
        }
    }
}
