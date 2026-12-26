package com.sunderiya.burnoutdetector.baseline

import org.junit.Assert.*
import org.junit.Test

class BaselineCalculatorTest {

    private val duration = 300_000L

    private val calculator = BaselineCalculator(
        BaselineConfig(
            calibrationDurationMs = 4 * duration,
            minObservationsPerFeature = 3
        )
    )

    private fun window(
        index: Long,
        typing: Double? = 100.0 + index * 10.0,
        correction: Double? = 0.1 + index * 0.02,
        scroll: Double? = null,
        switches: Double? = 0.0,
        complete: Boolean = true
    ): FeatureWindow {
        return FeatureWindow(
            startTimeMs = index * duration,
            endTimeMs = (index + 1) * duration,
            isComplete = complete,
            values = mapOf(
                FeatureType.TYPING_SPEED to typing,
                FeatureType.CORRECTION_RATIO to correction,
                FeatureType.SCROLL_VARIABILITY to scroll,
                FeatureType.APP_SWITCH_COUNT to switches
            )
        )
    }

    @Test
    fun emptyDataReturnsNotStarted() {
        val result = calculator.calculate(
            emptyList(),
            4 * duration
        )

        assertEquals(BaselineStatus.NOT_STARTED, result.status)
        assertNull(result.calibrationStartMs)
        assertFalse(result.canEvaluate)
    }

    @Test
    fun partialWindowsDoNotStartCalibration() {
        val result = calculator.calculate(
            listOf(window(0, complete = false)),
            duration
        )

        assertEquals(BaselineStatus.NOT_STARTED, result.status)
    }

    @Test
    fun experimentalFeatureAloneDoesNotStartCalibration() {
        val result = calculator.calculate(
            listOf(
                window(
                    0,
                    typing = null,
                    correction = null,
                    scroll = null,
                    switches = 5.0
                )
            ),
            duration
        )

        assertEquals(BaselineStatus.NOT_STARTED, result.status)
    }

    @Test
    fun calibrationRemainsInLearningStateBeforeEnd() {
        val result = calculator.calculate(
            listOf(window(0), window(1), window(2)),
            3 * duration
        )

        assertEquals(BaselineStatus.LEARNING, result.status)
        assertFalse(result.canEvaluate)
    }

    @Test
    fun baselineBecomesReadyAfterCalibration() {
        val result = calculator.calculate(
            listOf(window(0), window(1), window(2), window(3)),
            4 * duration
        )

        assertEquals(BaselineStatus.READY, result.status)
        assertEquals(4, result.eligibleWindowCount)
        assertTrue(result.canEvaluate)

        val typing =
            result.featureStatistics.getValue(
                FeatureType.TYPING_SPEED
            )

        assertEquals(115.0, typing.median!!, 0.0001)
    }

    @Test
    fun excludesPostCalibrationObservations() {
        val result = calculator.calculate(
            listOf(
                window(0),
                window(1),
                window(2),
                window(3),
                window(4, typing = 9999.0)
            ),
            5 * duration
        )

        assertEquals(4, result.eligibleWindowCount)

        val typing =
            result.featureStatistics.getValue(
                FeatureType.TYPING_SPEED
            )

        assertEquals(115.0, typing.median!!, 0.0001)
    }

    @Test
    fun excludesFutureWindows() {
        val result = calculator.calculate(
            listOf(window(0), window(1), window(2)),
            2 * duration
        )

        assertEquals(2, result.eligibleWindowCount)
    }

    @Test
    fun duplicateWindowsAreCountedOnce() {
        val result = calculator.calculate(
            listOf(
                window(0),
                window(1),
                window(1),
                window(2)
            ),
            4 * duration
        )

        assertEquals(3, result.eligibleWindowCount)
    }

    @Test
    fun insufficientPrimaryFeaturesPreventReadiness() {
        val result = calculator.calculate(
            listOf(
                window(0, correction = 0.1, switches = 1.0),
                window(1, correction = 0.1, switches = 2.0),
                window(2, correction = 0.1, switches = 3.0)
            ),
            4 * duration
        )

        assertEquals(
            BaselineStatus.INSUFFICIENT_DATA,
            result.status
        )

        assertFalse(result.canEvaluate)
    }

    @Test
    fun rejectsInvalidCorrectionRatios() {
        val result = calculator.calculate(
            listOf(
                window(0, correction = 0.1),
                window(1, correction = 1.5),
                window(2, correction = 0.2)
            ),
            4 * duration
        )

        val correction =
            result.featureStatistics.getValue(
                FeatureType.CORRECTION_RATIO
            )

        assertEquals(2, correction.observationCount)
        assertFalse(correction.isScorable)
    }
}
