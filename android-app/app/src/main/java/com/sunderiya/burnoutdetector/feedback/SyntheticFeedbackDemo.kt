package com.sunderiya.burnoutdetector.feedback

import com.sunderiya.burnoutdetector.analysis.AnalysisCoordinator
import com.sunderiya.burnoutdetector.analysis.AnalysisResult
import com.sunderiya.burnoutdetector.baseline.BaselineConfig
import com.sunderiya.burnoutdetector.data.local.entity.InteractionWindow
import kotlin.math.roundToLong

enum class DemoScenario {
    LEARNING,
    INSUFFICIENT_DATA,
    AWAITING_EVALUATION,
    TYPICAL_BEHAVIOR,
    UNUSUAL_BEHAVIOR
}

object SyntheticFeedbackDemo {

    private const val WINDOW_DURATION_MS = 300_000L

    private val config = BaselineConfig()
    private val coordinator = AnalysisCoordinator()

    fun analyze(scenario: DemoScenario): AnalysisResult {

        val calibrationWindows = (0 until 12).map { index ->

            val variation = index % 5

            createWindow(
                startTimeMs =
                    index.toLong() * WINDOW_DURATION_MS,

                targetTypingSpeed =
                    100.0 + variation * 10.0,

                deletionCount = 3 + variation,

                scrollVariability =
                    60.0 + variation * 10.0
            )
        }

        val calibrationEnd = config.calibrationDurationMs

        val (windows, asOfTimeMs) = when (scenario) {

            DemoScenario.LEARNING ->
                calibrationWindows.take(6) to
                    (6 * WINDOW_DURATION_MS)

            DemoScenario.INSUFFICIENT_DATA ->
                calibrationWindows.take(5) to
                    calibrationEnd

            DemoScenario.AWAITING_EVALUATION ->
                calibrationWindows to calibrationEnd

            DemoScenario.TYPICAL_BEHAVIOR -> {

                val typicalWindow = createWindow(
                    startTimeMs = calibrationEnd,
                    targetTypingSpeed = 120.0,
                    deletionCount = 5,
                    scrollVariability = 80.0
                )

                (calibrationWindows + typicalWindow) to
                    (calibrationEnd + WINDOW_DURATION_MS)
            }

            DemoScenario.UNUSUAL_BEHAVIOR -> {

                val firstAnomaly = createWindow(
                    startTimeMs = calibrationEnd,
                    targetTypingSpeed = 50.0,
                    deletionCount = 15,
                    scrollVariability = 80.0
                )

                val secondAnomaly = createWindow(
                    startTimeMs =
                        calibrationEnd + WINDOW_DURATION_MS,

                    targetTypingSpeed = 45.0,
                    deletionCount = 16,
                    scrollVariability = 80.0
                )

                (
                    calibrationWindows +
                        firstAnomaly +
                        secondAnomaly
                ) to (calibrationEnd + 2 * WINDOW_DURATION_MS)
            }
        }

        return coordinator.analyze(
            windows = windows,
            asOfTimeMs = asOfTimeMs
        )
    }

    private fun createWindow(
        startTimeMs: Long,
        targetTypingSpeed: Double,
        deletionCount: Int,
        scrollVariability: Double
    ): InteractionWindow {

        val typedCharacters = 60

        val activeTypingMs =
            (typedCharacters * 60_000.0 /
                targetTypingSpeed).roundToLong()

        val typingSpeed =
            typedCharacters * 60_000.0 / activeTypingMs

        val correctionRatio =
            deletionCount.toDouble() /
                (typedCharacters + deletionCount)

        return InteractionWindow(
            startTime = startTimeMs,
            endTime = startTimeMs + WINDOW_DURATION_MS,
            utcOffsetMinutes = 0,
            monitoredMs = WINDOW_DURATION_MS,
            isComplete = true,
            eventCount = 8,
            invalidEventCount = 0,
            typedCharCount = typedCharacters,
            deletionCount = deletionCount,
            replacementCount = 0,
            activeTypingMs = activeTypingMs,
            typingSpeed = typingSpeed,
            correctionRatio = correctionRatio,
            scrollGestureCount = 3,
            scrollActiveMs = 3000L,
            scrollVariability = scrollVariability,
            scrollDistancePx = null,
            appSwitchCount = 2
        )
    }
}
