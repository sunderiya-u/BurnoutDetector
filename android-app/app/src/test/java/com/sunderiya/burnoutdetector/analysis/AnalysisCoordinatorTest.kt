package com.sunderiya.burnoutdetector.analysis

import com.sunderiya.burnoutdetector.baseline.*
import com.sunderiya.burnoutdetector.detection.DetectionStatus
import com.sunderiya.burnoutdetector.data.local.entity.InteractionWindow
import org.junit.Assert.*
import org.junit.Test

class AnalysisCoordinatorTest {

    private val duration = 300_000L

    private val coordinator = AnalysisCoordinator(
        baselineCalculator = BaselineCalculator(
            BaselineConfig(
                calibrationDurationMs = 3 * duration,
                minObservationsPerFeature = 3
            )
        )
    )

    private fun window(
        index: Long,
        speed: Double = 100.0 + index * 10.0,
        correction: Double = 0.08 + index * 0.01,
        complete: Boolean = true
    ): InteractionWindow {
        return InteractionWindow(
            startTime = index * duration,
            endTime = (index + 1) * duration,
            utcOffsetMinutes = 0,
            monitoredMs = if (complete) duration else 100_000L,
            isComplete = complete,
            eventCount = 40,
            invalidEventCount = 0,
            typedCharCount = 30,
            deletionCount = 3,
            replacementCount = 0,
            activeTypingMs = 15_000L,
            typingSpeed = speed,
            correctionRatio = correction,
            scrollGestureCount = 0,
            scrollActiveMs = 0L,
            scrollVariability = null,
            scrollDistancePx = null,
            appSwitchCount = 0
        )
    }

    @Test
    fun learningBaselineProducesNoDetections() {
        val result = coordinator.analyze(
            listOf(window(0), window(1)),
            2 * duration
        )

        assertEquals(
            BaselineStatus.LEARNING,
            result.baseline.status
        )

        assertTrue(result.detectionResults.isEmpty())
        assertNull(result.latestDetection)
    }

    @Test
    fun analyzesPostCalibrationWindowsChronologically() {
        val result = coordinator.analyze(
            listOf(
                window(4, speed = 110.0, correction = 0.09),
                window(1),
                window(0),
                window(3, speed = 60.0, correction = 0.2),
                window(2),
                window(5)
            ),
            5 * duration
        )

        assertEquals(
            BaselineStatus.READY,
            result.baseline.status
        )

        assertEquals(2, result.detectionResults.size)

        assertEquals(
            listOf(3 * duration, 4 * duration),
            result.detectionResults.map {
                it.windowStartTimeMs
            }
        )

        assertEquals(
            DetectionStatus.UNUSUAL_BEHAVIOR,
            result.detectionResults.first().status
        )

        assertEquals(
            DetectionStatus.NO_COMBINED_ANOMALY,
            result.latestDetection!!.status
        )
    }

    @Test
    fun evaluationDoesNotChangeBaseline() {
        val calibration =
            listOf(window(0), window(1), window(2))

        val initial = coordinator.analyze(
            calibration,
            3 * duration
        )

        val updated = coordinator.analyze(
            calibration +
                window(3, speed = 60.0, correction = 0.2),
            4 * duration
        )

        assertEquals(initial.baseline, updated.baseline)
    }

    @Test
    fun latestPartialWindowIsNotAnAnomaly() {
        val result = coordinator.analyze(
            listOf(
                window(0),
                window(1),
                window(2),
                window(3, speed = 60.0, correction = 0.2),
                window(4, complete = false)
            ),
            5 * duration
        )

        assertEquals(
            DetectionStatus.INELIGIBLE_WINDOW,
            result.latestDetection!!.status
        )

        assertFalse(result.latestDetection!!.isAnomaly)
    }
}
