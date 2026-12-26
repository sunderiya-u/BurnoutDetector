package com.sunderiya.burnoutdetector.feedback

data class BreakNotificationSettings(
    val consentGranted: Boolean,
    val enabled: Boolean,
    val lastNotification: BreakNotificationRecord?
)
