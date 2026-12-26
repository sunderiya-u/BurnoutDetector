package com.sunderiya.burnoutdetector.feedback

import com.sunderiya.burnoutdetector.detection.DetectionResult

data class BreakNotificationContext(
    val availability: MonitoringAvailability,
    val consentGranted: Boolean,
    val notificationsEnabled: Boolean,
    val permissionGranted: Boolean,
    val privacyOperationActive: Boolean,
    val isDemo: Boolean
)

data class BreakNotificationRecord(
    val sentAtMs: Long,
    val windowEndMs: Long
) {
    init {
        require(sentAtMs >= 0L)
        require(windowEndMs >= 0L)
        require(windowEndMs <= sentAtMs)
    }
}

enum class BreakNotificationStatus {
    DEMO_MODE,
    MONITORING_INACTIVE,
    PRIVACY_RESTRICTED,
    NOTIFICATIONS_DISABLED,
    PERMISSION_REQUIRED,
    INSUFFICIENT_HISTORY,
    NOT_CONSECUTIVE_ANOMALIES,
    STALE_OR_FUTURE_DETECTION,
    ALREADY_NOTIFIED,
    COOLDOWN_ACTIVE,
    ELIGIBLE
}

data class BreakNotificationDecision(
    val status: BreakNotificationStatus,
    val triggerWindowEndMs: Long? = null
) {
    val shouldNotify: Boolean
        get() = status == BreakNotificationStatus.ELIGIBLE
}

class BreakNotificationPolicy(
    private val cooldownMs: Long = 60L * 60L * 1000L,
    private val maxLatestWindowAgeMs: Long = 300_000L
) {

    companion object {
        private const val WINDOW_DURATION_MS = 300_000L
    }

    init {
        require(cooldownMs > 0L)
        require(maxLatestWindowAgeMs > 0L)
    }

    fun evaluate(
        detectionResults: List<DetectionResult>,
        context: BreakNotificationContext,
        nowMs: Long,
        lastNotification: BreakNotificationRecord? = null
    ): BreakNotificationDecision {

        require(nowMs >= 0L)

        if (context.isDemo) {
            return decision(BreakNotificationStatus.DEMO_MODE)
        }

        if (!context.consentGranted ||
            context.privacyOperationActive
        ) {
            return decision(
                BreakNotificationStatus.PRIVACY_RESTRICTED
            )
        }

        if (context.availability != MonitoringAvailability.ACTIVE) {
            return decision(
                BreakNotificationStatus.MONITORING_INACTIVE
            )
        }

        if (!context.notificationsEnabled) {
            return decision(
                BreakNotificationStatus.NOTIFICATIONS_DISABLED
            )
        }

        if (!context.permissionGranted) {
            return decision(
                BreakNotificationStatus.PERMISSION_REQUIRED
            )
        }

        if (detectionResults.size < 2) {
            return decision(
                BreakNotificationStatus.INSUFFICIENT_HISTORY
            )
        }

        val previous =
            detectionResults[detectionResults.size - 2]

        val latest = detectionResults.last()

        if (!previous.isAnomaly ||
            !latest.isAnomaly ||
            previous.windowStartTimeMs < 0L ||
            latest.windowStartTimeMs < 0L ||
            previous.windowEndTimeMs -
                previous.windowStartTimeMs != WINDOW_DURATION_MS ||
            latest.windowEndTimeMs -
                latest.windowStartTimeMs != WINDOW_DURATION_MS ||
            previous.windowEndTimeMs != latest.windowStartTimeMs
        ) {
            return decision(
                BreakNotificationStatus.NOT_CONSECUTIVE_ANOMALIES
            )
        }

        if (latest.windowEndTimeMs > nowMs ||
            nowMs - latest.windowEndTimeMs > maxLatestWindowAgeMs
        ) {
            return decision(
                BreakNotificationStatus.STALE_OR_FUTURE_DETECTION
            )
        }

        if (lastNotification != null) {

            if (latest.windowEndTimeMs <=
                lastNotification.windowEndMs
            ) {
                return decision(
                    BreakNotificationStatus.ALREADY_NOTIFIED
                )
            }

            if (nowMs < lastNotification.sentAtMs ||
                nowMs - lastNotification.sentAtMs < cooldownMs
            ) {
                return decision(
                    BreakNotificationStatus.COOLDOWN_ACTIVE
                )
            }
        }

        return BreakNotificationDecision(
            status = BreakNotificationStatus.ELIGIBLE,
            triggerWindowEndMs = latest.windowEndTimeMs
        )
    }

    private fun decision(
        status: BreakNotificationStatus
    ): BreakNotificationDecision {

        return BreakNotificationDecision(status)
    }
}
