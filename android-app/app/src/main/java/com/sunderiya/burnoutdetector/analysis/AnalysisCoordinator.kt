package com.sunderiya.burnoutdetector.analysis

import com.sunderiya.burnoutdetector.baseline.BaselineCalculator
import com.sunderiya.burnoutdetector.baseline.BaselineProfile
import com.sunderiya.burnoutdetector.data.local.entity.InteractionWindow
import com.sunderiya.burnoutdetector.detection.AnomalyDetector
import com.sunderiya.burnoutdetector.detection.DetectionResult

data class AnalysisResult(
    val baseline: BaselineProfile,
    val detectionResults: List<DetectionResult>
) {
    val latestDetection: DetectionResult?
        get() = detectionResults.lastOrNull()
}

class AnalysisCoordinator(
    private val baselineCalculator: BaselineCalculator =
        BaselineCalculator(),

    private val anomalyDetector: AnomalyDetector =
        AnomalyDetector()
) {

    fun analyze(
        windows: Iterable<InteractionWindow>,
        asOfTimeMs: Long
    ): AnalysisResult {

        require(asOfTimeMs >= 0L)

        val featureWindows = windows
            .map(WindowFeatureMapper::toFeatureWindow)
            .filter { it.endTimeMs <= asOfTimeMs }
            .sortedBy { it.startTimeMs }
            .distinctBy { it.startTimeMs }

        val baseline = baselineCalculator.calculate(
            windows = featureWindows,
            asOfTimeMs = asOfTimeMs
        )

        val calibrationEnd = baseline.calibrationEndMs

        if (!baseline.canEvaluate ||
            calibrationEnd == null
        ) {
            return AnalysisResult(
                baseline = baseline,
                detectionResults = emptyList()
            )
        }

        val detectionResults = featureWindows
            .filter { it.startTimeMs >= calibrationEnd }
            .map { window ->

                anomalyDetector.evaluate(
                    baseline = baseline,
                    window = window,
                    asOfTimeMs = asOfTimeMs
                )
            }

        return AnalysisResult(
            baseline = baseline,
            detectionResults = detectionResults
        )
    }
}
