package com.sunderiya.burnoutdetector.detection

import com.sunderiya.burnoutdetector.baseline.BaselineProfile
import com.sunderiya.burnoutdetector.baseline.FeatureType
import com.sunderiya.burnoutdetector.baseline.FeatureWindow

class AnomalyDetector(
    private val config: DetectionConfig = DetectionConfig()
) {

    companion object {
        private const val WINDOW_DURATION_MS = 300_000L
    }

    private val scorer = FeatureAnomalyScorer(config)

    fun evaluate(
        baseline: BaselineProfile,
        window: FeatureWindow,
        asOfTimeMs: Long
    ): DetectionResult {

        require(asOfTimeMs >= 0L)

        val calibrationEnd = baseline.calibrationEndMs

        if (!baseline.canEvaluate ||
            calibrationEnd == null ||
            asOfTimeMs < calibrationEnd
        ) {
            return emptyResult(
                window,
                DetectionStatus.BASELINE_NOT_READY
            )
        }

        if (!window.isComplete ||
            window.endTimeMs - window.startTimeMs !=
                WINDOW_DURATION_MS ||
            window.startTimeMs < calibrationEnd ||
            window.endTimeMs > asOfTimeMs
        ) {
            return emptyResult(
                window,
                DetectionStatus.INELIGIBLE_WINDOW
            )
        }

        val featureResults =
            FeatureType.entries.associateWith { feature ->

                scorer.score(
                    feature = feature,
                    observedValue = window.values[feature],
                    statistics =
                        baseline.featureStatistics[feature]
                )
            }

        val scorablePrimaryCount =
            featureResults.count { (feature, result) ->
                feature.isPrimary && result.isScorable
            }

        val flaggedPrimaryCount =
            featureResults.count { (feature, result) ->
                feature.isPrimary && result.isFlagged
            }

        val status = when {

            scorablePrimaryCount <
                config.minScorablePrimaryFeatures ->
                DetectionStatus.INSUFFICIENT_DATA

            flaggedPrimaryCount >=
                config.minFlaggedPrimaryFeatures ->
                DetectionStatus.UNUSUAL_BEHAVIOR

            else ->
                DetectionStatus.NO_COMBINED_ANOMALY
        }

        return DetectionResult(
            windowStartTimeMs = window.startTimeMs,
            windowEndTimeMs = window.endTimeMs,
            featureResults = featureResults,
            status = status
        )
    }

    private fun emptyResult(
        window: FeatureWindow,
        status: DetectionStatus
    ): DetectionResult {

        return DetectionResult(
            windowStartTimeMs = window.startTimeMs,
            windowEndTimeMs = window.endTimeMs,
            featureResults = emptyMap(),
            status = status
        )
    }
}
