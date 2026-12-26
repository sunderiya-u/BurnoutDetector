package com.sunderiya.burnoutdetector.detection

import com.sunderiya.burnoutdetector.baseline.*
import org.junit.Assert.*
import org.junit.Test

class AnomalyDetectorTest {

    private val duration = 300_000L
    private val calibrationEnd = 4 * duration
    private val detector = AnomalyDetector()

    private fun profile(
        status: BaselineStatus = BaselineStatus.READY
    ): BaselineProfile {
        return BaselineProfile(
            calibrationStartMs = 0L,
            calibrationEndMs = calibrationEnd,
            eligibleWindowCount = 10,
            featureStatistics = mapOf(
                FeatureType.TYPING_SPEED to
                    FeatureStatistics(10, 120.0, 10.0),

                FeatureType.CORRECTION_RATIO to
                    FeatureStatistics(10, 0.1, 0.02),

                FeatureType.SCROLL_VARIABILITY to
                    FeatureStatistics(10, 100.0, 20.0),

                FeatureType.APP_SWITCH_COUNT to
                    FeatureStatistics(10, 5.0, 1.0)
            ),
            status = status
        )
    }

    private fun window(
        start: Long = calibrationEnd,
        typing: Double? = 120.0,
        correction: Double? = 0.1,
        scroll: Double? = 100.0,
        switches: Double? = 5.0,
        complete: Boolean = true,
        length: Long = duration
    ): FeatureWindow {
        return FeatureWindow(
            startTimeMs = start,
            endTimeMs = start + length,
            isComplete = complete,
            values = mapOf(
                FeatureType.TYPING_SPEED to typing,
                FeatureType.CORRECTION_RATIO to correction,
                FeatureType.SCROLL_VARIABILITY to scroll,
                FeatureType.APP_SWITCH_COUNT to switches
            )
        )
    }

    private fun evaluate(
        window: FeatureWindow,
        baseline: BaselineProfile = profile(),
        asOfTimeMs: Long = window.endTimeMs
    ): DetectionResult {
        return detector.evaluate(
            baseline,
            window,
            asOfTimeMs
        )
    }

    @Test
    fun rejectsUnreadyBaseline() {
        val result = evaluate(
            window(),
            profile(BaselineStatus.LEARNING)
        )

        assertEquals(
            DetectionStatus.BASELINE_NOT_READY,
            result.status
        )
    }

    @Test
    fun rejectsPartialWindow() {
        assertEquals(
            DetectionStatus.INELIGIBLE_WINDOW,
            evaluate(window(complete = false)).status
        )
    }

    @Test
    fun rejectsIncorrectWindowDuration() {
        assertEquals(
            DetectionStatus.INELIGIBLE_WINDOW,
            evaluate(window(length = 100_000L)).status
        )
    }

    @Test
    fun rejectsCalibrationWindow() {
        assertEquals(
            DetectionStatus.INELIGIBLE_WINDOW,
            evaluate(
                window(start = calibrationEnd - duration)
            ).status
        )
    }

    @Test
    fun rejectsFutureWindow() {
        val result = evaluate(
            window(),
            asOfTimeMs = calibrationEnd
        )

        assertEquals(
            DetectionStatus.INELIGIBLE_WINDOW,
            result.status
        )
    }

    @Test
    fun detectsTwoPrimaryAnomalies() {
        val result = evaluate(
            window(
                typing = 80.0,
                correction = 0.2,
                scroll = null
            )
        )

        assertEquals(
            DetectionStatus.UNUSUAL_BEHAVIOR,
            result.status
        )

        assertEquals(2, result.scorablePrimaryCount)
        assertEquals(2, result.flaggedPrimaryCount)
        assertTrue(result.isAnomaly)
    }

    @Test
    fun oneFlagDoesNotTriggerCombinedAnomaly() {
        val result = evaluate(
            window(typing = 80.0)
        )

        assertEquals(
            DetectionStatus.NO_COMBINED_ANOMALY,
            result.status
        )

        assertEquals(1, result.flaggedPrimaryCount)
        assertFalse(result.isAnomaly)
    }

    @Test
    fun typicalValuesAreNotFlagged() {
        val result = evaluate(window())

        assertEquals(
            DetectionStatus.NO_COMBINED_ANOMALY,
            result.status
        )

        assertEquals(0, result.flaggedPrimaryCount)
    }

    @Test
    fun insufficientPrimaryDataDoesNotBecomeNormal() {
        val result = evaluate(
            window(
                typing = 80.0,
                correction = null,
                scroll = null,
                switches = 10.0
            )
        )

        assertEquals(
            DetectionStatus.INSUFFICIENT_DATA,
            result.status
        )

        assertEquals(1, result.scorablePrimaryCount)
        assertFalse(result.isAnomaly)
    }

    @Test
    fun experimentalAppSwitchingDoesNotAffectDecision() {
        val result = evaluate(
            window(
                typing = 80.0,
                switches = 10.0
            )
        )

        assertTrue(
            result.featureResults.getValue(
                FeatureType.APP_SWITCH_COUNT
            ).isFlagged
        )

        assertEquals(1, result.flaggedPrimaryCount)

        assertEquals(
            DetectionStatus.NO_COMBINED_ANOMALY,
            result.status
        )
    }
}
