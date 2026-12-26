package com.sunderiya.burnoutdetector.detection

import com.sunderiya.burnoutdetector.baseline.FeatureType
import com.sunderiya.burnoutdetector.baseline.FeatureStatistics
import org.junit.Assert.*
import org.junit.Test

class FeatureAnomalyScorerTest {

    private val scorer = FeatureAnomalyScorer()

    private val typing =
        FeatureStatistics(10, 120.0, 10.0)

    private val correction =
        FeatureStatistics(10, 0.1, 0.02)

    @Test
    fun slowerTypingIsFlagged() {
        val result = scorer.score(
            FeatureType.TYPING_SPEED, 80.0, typing
        )

        assertEquals(
            -40.0 / (1.4826 * 10.0),
            result.zScore!!,
            0.0001
        )

        assertTrue(result.isFlagged)
    }

    @Test
    fun fasterTypingIsNotFlagged() {
        val result = scorer.score(
            FeatureType.TYPING_SPEED, 200.0, typing
        )

        assertFalse(result.isFlagged)
        assertTrue(result.isScorable)
    }

    @Test
    fun correctionRatioUsesPositiveDirection() {
        assertTrue(
            scorer.score(
                FeatureType.CORRECTION_RATIO,
                0.2,
                correction
            ).isFlagged
        )

        assertFalse(
            scorer.score(
                FeatureType.CORRECTION_RATIO,
                0.0,
                correction
            ).isFlagged
        )
    }

    @Test
    fun nondirectionalFeaturesFlagBothDirections() {
        val scroll = FeatureStatistics(10, 100.0, 20.0)
        val switches = FeatureStatistics(10, 5.0, 1.0)

        assertTrue(
            scorer.score(
                FeatureType.SCROLL_VARIABILITY,
                0.0,
                scroll
            ).isFlagged
        )

        assertTrue(
            scorer.score(
                FeatureType.SCROLL_VARIABILITY,
                200.0,
                scroll
            ).isFlagged
        )

        assertTrue(
            scorer.score(
                FeatureType.APP_SWITCH_COUNT,
                0.0,
                switches
            ).isFlagged
        )

        assertTrue(
            scorer.score(
                FeatureType.APP_SWITCH_COUNT,
                10.0,
                switches
            ).isFlagged
        )
    }

    @Test
    fun handlesMissingMeasurement() {
        val result = scorer.score(
            FeatureType.TYPING_SPEED, null, typing
        )

        assertEquals(
            FeatureDetectionStatus.MISSING_VALUE,
            result.status
        )

        assertNull(result.zScore)
        assertFalse(result.isScorable)
    }

    @Test
    fun rejectsInvalidMeasurements() {
        val values = listOf(
            -1.0,
            Double.NaN,
            Double.POSITIVE_INFINITY
        )

        for (value in values) {
            assertEquals(
                FeatureDetectionStatus.INVALID_VALUE,
                scorer.score(
                    FeatureType.TYPING_SPEED,
                    value,
                    typing
                ).status
            )
        }

        assertEquals(
            FeatureDetectionStatus.INVALID_VALUE,
            scorer.score(
                FeatureType.CORRECTION_RATIO,
                1.5,
                correction
            ).status
        )
    }

    @Test
    fun handlesUnavailableBaseline() {
        val unavailable = listOf(
            null,
            FeatureStatistics(2, null, null),
            FeatureStatistics(10, 120.0, 0.0)
        )

        for (statistics in unavailable) {
            val result = scorer.score(
                FeatureType.TYPING_SPEED,
                80.0,
                statistics
            )

            assertEquals(
                FeatureDetectionStatus.BASELINE_UNAVAILABLE,
                result.status
            )

            assertNull(result.zScore)
        }
    }

    @Test
    fun handlesNumericalOverflow() {
        val result = scorer.score(
            FeatureType.TYPING_SPEED,
            100.0,
            FeatureStatistics(10, 120.0, Double.MAX_VALUE)
        )

        assertEquals(
            FeatureDetectionStatus.NON_FINITE_SCORE,
            result.status
        )

        assertFalse(result.isScorable)
    }

    @Test
    fun thresholdIsInclusive() {
        val threshold = 40.0 / (1.4826 * 10.0)

        val boundaryScorer = FeatureAnomalyScorer(
            DetectionConfig(zThreshold = threshold)
        )

        val result = boundaryScorer.score(
            FeatureType.TYPING_SPEED,
            80.0,
            typing
        )

        assertTrue(result.isFlagged)
    }
}
