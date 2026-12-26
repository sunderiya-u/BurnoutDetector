package com.sunderiya.burnoutdetector.feedback

internal object BreakNotificationDispatchGate {

    @Volatile
    private var suppressed = false

    fun suppress() {
        suppressed = true
    }

    fun allowAfterOptIn() {
        suppressed = false
    }

    fun isAllowed(): Boolean {
        return !suppressed
    }
}
