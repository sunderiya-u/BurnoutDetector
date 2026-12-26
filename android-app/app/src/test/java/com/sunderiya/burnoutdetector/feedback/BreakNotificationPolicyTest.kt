package com.sunderiya.burnoutdetector.feedback

import com.sunderiya.burnoutdetector.detection.DetectionResult
import com.sunderiya.burnoutdetector.detection.DetectionStatus
import org.junit.Assert.*
import org.junit.Test

class BreakNotificationPolicyTest {

    private val duration = 300_000L
    private val policy = BreakNotificationPolicy()

    private val enabledContext = BreakNotificationContext(
        availability = MonitoringAvailability.ACTIVE,
        consentGranted = true,
        notificationsEnabled = true,
        permissionGranted = true,
        privacyOperationActive = false,
        isDemo = false
    )

    private fun result(
        index: Long,
        status: DetectionStatus =
            DetectionStatus.UNUSUAL_BEHAVIOR
    ): DetectionResult {

        return DetectionResult(
            windowStartTimeMs = index * duration,
            windowEndTimeMs = (index + 1) * duration,
            featureResults = emptyMap(),
            status = status
        )
    }

    private val pair = listOf(result(0), result(1))

    private fun evaluate(
        history: List<DetectionResult> = pair,
        context: BreakNotificationContext = enabledContext,
        nowMs: Long = 2 * duration,
        previous: BreakNotificationRecord? = null
    ): BreakNotificationDecision {

        return policy.evaluate(
            detectionResults = history,
            context = context,
            nowMs = nowMs,
            lastNotification = previous
        )
    }

    @Test
    fun consecutiveAnomaliesAreEligible() {
        val decision = evaluate()

        assertTrue(decision.shouldNotify)

        assertEquals(
            2 * duration,
            decision.triggerWindowEndMs!!
        )
    }

    @Test
    fun requiresTwoWindows() {
        assertEquals(
            BreakNotificationStatus.INSUFFICIENT_HISTORY,
            evaluate(history = listOf(result(0))).status
        )
    }

    @Test
    fun latestNormalWindowPreventsNotification() {
        val history = listOf(
            result(0),
            result(1, DetectionStatus.NO_COMBINED_ANOMALY)
        )

        assertEquals(
            BreakNotificationStatus.NOT_CONSECUTIVE_ANOMALIES,
            evaluate(history = history).status
        )
    }

    @Test
    fun gapBetweenWindowsPreventsNotification() {
        assertEquals(
            BreakNotificationStatus.NOT_CONSECUTIVE_ANOMALIES,
            evaluate(
                history = listOf(result(0), result(2)),
                nowMs = 3 * duration
            ).status
        )
    }

    @Test
    fun rejectsIncorrectWindowDuration() {
        val history = listOf(
            result(0).copy(windowStartTimeMs = 1L),
            result(1)
        )

        assertEquals(
            BreakNotificationStatus.NOT_CONSECUTIVE_ANOMALIES,
            evaluate(history = history).status
        )
    }

    @Test
    fun rejectsStaleAndFutureObservations() {
        assertEquals(
            BreakNotificationStatus.STALE_OR_FUTURE_DETECTION,
            evaluate(nowMs = 3 * duration + 1).status
        )

        assertEquals(
            BreakNotificationStatus.STALE_OR_FUTURE_DETECTION,
            evaluate(nowMs = 2 * duration - 1).status
        )
    }

    @Test
    fun acceptsFreshnessBoundary() {
        assertTrue(
            evaluate(nowMs = 3 * duration).shouldNotify
        )
    }

    @Test
    fun preventsDuplicateNotification() {
        val previous = BreakNotificationRecord(
            sentAtMs = 2 * duration,
            windowEndMs = 2 * duration
        )

        assertEquals(
            BreakNotificationStatus.ALREADY_NOTIFIED,
            evaluate(previous = previous).status
        )
    }

    @Test
    fun enforcesCooldown() {
        val previous = BreakNotificationRecord(
            sentAtMs = duration,
            windowEndMs = duration
        )

        assertEquals(
            BreakNotificationStatus.COOLDOWN_ACTIVE,
            evaluate(previous = previous).status
        )
    }

    @Test
    fun acceptsExactCooldownBoundary() {
        val previous = BreakNotificationRecord(
            sentAtMs = 2 * duration,
            windowEndMs = 2 * duration
        )

        assertTrue(
            evaluate(
                history = listOf(result(12), result(13)),
                nowMs = 14 * duration,
                previous = previous
            ).shouldNotify
        )
    }

    @Test
    fun clockRollbackPreventsDelivery() {
        val previous = BreakNotificationRecord(
            sentAtMs = 2 * duration + 1000L,
            windowEndMs = duration
        )

        assertEquals(
            BreakNotificationStatus.COOLDOWN_ACTIVE,
            evaluate(previous = previous).status
        )
    }

    @Test
    fun demonstrationNeverTriggersNotification() {
        assertEquals(
            BreakNotificationStatus.DEMO_MODE,
            evaluate(
                context = enabledContext.copy(isDemo = true)
            ).status
        )
    }

    @Test
    fun inactiveMonitoringPreventsNotification() {
        val inactiveStates = listOf(
            MonitoringAvailability.LIVE_COLLECTION_DISABLED,
            MonitoringAvailability.PAUSED,
            MonitoringAvailability.WAITING_FOR_SERVICE
        )

        for (availability in inactiveStates) {
            assertEquals(
                BreakNotificationStatus.MONITORING_INACTIVE,
                evaluate(
                    context = enabledContext.copy(
                        availability = availability
                    )
                ).status
            )
        }
    }

    @Test
    fun respectsPrivacyRestrictions() {
        assertEquals(
            BreakNotificationStatus.PRIVACY_RESTRICTED,
            evaluate(
                context = enabledContext.copy(
                    consentGranted = false
                )
            ).status
        )

        assertEquals(
            BreakNotificationStatus.PRIVACY_RESTRICTED,
            evaluate(
                context = enabledContext.copy(
                    privacyOperationActive = true
                )
            ).status
        )
    }

    @Test
    fun respectsNotificationOptOut() {
        assertEquals(
            BreakNotificationStatus.NOTIFICATIONS_DISABLED,
            evaluate(
                context = enabledContext.copy(
                    notificationsEnabled = false
                )
            ).status
        )
    }

    @Test
    fun requiresAndroidPermission() {
        assertEquals(
            BreakNotificationStatus.PERMISSION_REQUIRED,
            evaluate(
                context = enabledContext.copy(
                    permissionGranted = false
                )
            ).status
        )
    }
}
