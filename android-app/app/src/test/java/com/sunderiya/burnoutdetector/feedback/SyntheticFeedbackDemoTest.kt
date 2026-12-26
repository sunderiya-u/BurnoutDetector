package com.sunderiya.burnoutdetector.feedback

import com.sunderiya.burnoutdetector.baseline.FeatureType
import com.sunderiya.burnoutdetector.detection.DetectionStatus
import org.junit.Assert.*
import org.junit.Test

class SyntheticFeedbackDemoTest {

    @Test
    fun learningScenario() {
        val state = FeedbackStateResolver.resolveDemo(
            SyntheticFeedbackDemo.analyze(
                DemoScenario.LEARNING
            )
        )

        assertEquals(
            FeedbackStatus.BASELINE_LEARNING,
            state.status
        )

        assertEquals(6, state.calibrationWindowCount!!)
        assertTrue(state.isDemo)
    }

    @Test
    fun insufficientDataScenario() {
        val state = FeedbackStateResolver.resolveDemo(
            SyntheticFeedbackDemo.analyze(
                DemoScenario.INSUFFICIENT_DATA
            )
        )

        assertEquals(
            FeedbackStatus.INSUFFICIENT_DATA,
            state.status
        )

        assertEquals(5, state.calibrationWindowCount!!)
    }

    @Test
    fun awaitingEvaluationScenario() {
        val state = FeedbackStateResolver.resolveDemo(
            SyntheticFeedbackDemo.analyze(
                DemoScenario.AWAITING_EVALUATION
            )
        )

        assertEquals(
            FeedbackStatus.AWAITING_EVALUATION,
            state.status
        )

        assertEquals(3, state.readyPrimaryFeatureCount!!)
    }

    @Test
    fun typicalBehaviorScenario() {
        val state = FeedbackStateResolver.resolveDemo(
            SyntheticFeedbackDemo.analyze(
                DemoScenario.TYPICAL_BEHAVIOR
            )
        )

        assertEquals(
            FeedbackStatus.NO_COMBINED_ANOMALY,
            state.status
        )

        assertEquals(0, state.flaggedPrimaryCount!!)
    }

    @Test
    fun unusualBehaviorScenario() {
        val analysis = SyntheticFeedbackDemo.analyze(
            DemoScenario.UNUSUAL_BEHAVIOR
        )

        assertEquals(2, analysis.detectionResults.size)

        assertTrue(
            analysis.detectionResults.all {
                it.status == DetectionStatus.UNUSUAL_BEHAVIOR
            }
        )

        val latest = analysis.latestDetection!!

        assertEquals(2, latest.flaggedPrimaryCount)

        assertTrue(
            latest.featureResults.getValue(
                FeatureType.TYPING_SPEED
            ).isFlagged
        )

        assertTrue(
            latest.featureResults.getValue(
                FeatureType.CORRECTION_RATIO
            ).isFlagged
        )

        assertFalse(
            latest.featureResults.getValue(
                FeatureType.SCROLL_VARIABILITY
            ).isFlagged
        )
    }
}
