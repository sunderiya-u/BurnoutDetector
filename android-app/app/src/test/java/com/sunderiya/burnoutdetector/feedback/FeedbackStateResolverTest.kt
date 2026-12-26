package com.sunderiya.burnoutdetector.feedback

import com.sunderiya.burnoutdetector.analysis.AnalysisCoordinator
import com.sunderiya.burnoutdetector.detection.DetectionStatus
import org.junit.Assert.*
import org.junit.Test

class FeedbackStateResolverTest {

    private val unusual =
        SyntheticFeedbackDemo.analyze(
            DemoScenario.UNUSUAL_BEHAVIOR
        )

    @Test
    fun disabledMonitoringMasksAnalysis() {
        val state = FeedbackStateResolver.resolveReal(
            MonitoringAvailability.LIVE_COLLECTION_DISABLED,
            unusual
        )

        assertEquals(
            FeedbackStatus.LIVE_COLLECTION_DISABLED,
            state.status
        )

        assertNull(state.calibrationWindowCount)
        assertNull(state.flaggedPrimaryCount)
        assertFalse(state.isDemo)
    }

    @Test
    fun pausedAndWaitingStatesMaskAnalysis() {
        val paused = FeedbackStateResolver.resolveReal(
            MonitoringAvailability.PAUSED,
            unusual
        )

        val waiting = FeedbackStateResolver.resolveReal(
            MonitoringAvailability.WAITING_FOR_SERVICE,
            unusual
        )

        assertEquals(
            FeedbackStatus.MONITORING_PAUSED,
            paused.status
        )

        assertEquals(
            FeedbackStatus.WAITING_FOR_MONITORING,
            waiting.status
        )

        assertNull(paused.flaggedPrimaryCount)
        assertNull(waiting.flaggedPrimaryCount)
    }

    @Test
    fun activeMonitoringWithoutAnalysisIsPending() {
        val state = FeedbackStateResolver.resolveReal(
            MonitoringAvailability.ACTIVE,
            null
        )

        assertEquals(
            FeedbackStatus.ANALYSIS_PENDING,
            state.status
        )
    }

    @Test
    fun emptyObservationsReturnNotStarted() {
        val analysis = AnalysisCoordinator().analyze(
            emptyList(),
            0L
        )

        val state = FeedbackStateResolver.resolveReal(
            MonitoringAvailability.ACTIVE,
            analysis
        )

        assertEquals(
            FeedbackStatus.BASELINE_NOT_STARTED,
            state.status
        )
    }

    @Test
    fun typicalBehaviorMapsCorrectly() {
        val analysis = SyntheticFeedbackDemo.analyze(
            DemoScenario.TYPICAL_BEHAVIOR
        )

        val state = FeedbackStateResolver.resolveReal(
            MonitoringAvailability.ACTIVE,
            analysis
        )

        assertEquals(
            FeedbackStatus.NO_COMBINED_ANOMALY,
            state.status
        )

        assertEquals(0, state.flaggedPrimaryCount!!)
    }

    @Test
    fun unusualBehaviorMapsCorrectly() {
        val state = FeedbackStateResolver.resolveDemo(
            unusual
        )

        assertEquals(
            FeedbackStatus.UNUSUAL_BEHAVIOR,
            state.status
        )

        assertTrue(state.isDemo)
        assertEquals(2, state.flaggedPrimaryCount!!)
        assertEquals(3, state.scorablePrimaryCount!!)
    }

    @Test
    fun ineligibleWindowReturnsInsufficientData() {
        val latest = unusual.latestDetection!!.copy(
            status = DetectionStatus.INELIGIBLE_WINDOW,
            featureResults = emptyMap()
        )

        val analysis = unusual.copy(
            detectionResults = listOf(latest)
        )

        val state = FeedbackStateResolver.resolveReal(
            MonitoringAvailability.ACTIVE,
            analysis
        )

        assertEquals(
            FeedbackStatus.INSUFFICIENT_DATA,
            state.status
        )
    }
}
