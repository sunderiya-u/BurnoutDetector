package com.sunderiya.burnoutdetector.lifecycle

enum class MonitoringStopReason(
    val preservePartialWindow: Boolean
) {

    USER_PAUSE(true),

    SERVICE_DISCONNECTED(true),

    SCREEN_OFF(true),

    CONSENT_WITHDRAWN(false),

    DATA_DELETION(false),

    ERROR(false)
}