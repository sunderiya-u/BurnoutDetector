package com.sunderiya.burnoutdetector.detection

import com.sunderiya.burnoutdetector.baseline.FeatureType
import com.sunderiya.burnoutdetector.baseline.FeatureStatistics
import kotlin.math.abs

class FeatureAnomalyScorer(
    private val config: DetectionConfig = DetectionConfig()
) {

    fun score(
        feature: FeatureType,
        observedValue: Double?,
        statistics: FeatureStatistics?
    ): FeatureDetectionResult {

        if (observedValue == null) {
            return FeatureDetectionResult(
                observedValue = null,
                zScore = null,
                status = FeatureDetectionStatus.MISSING_VALUE
            )
        }

        if (!observedValue.isFinite() ||
            observedValue < 0.0 ||
            (feature == FeatureType.CORRECTION_RATIO &&
                observedValue > 1.0)
        ) {
            return FeatureDetectionResult(
                observedValue = null,
                zScore = null,
                status = FeatureDetectionStatus.INVALID_VALUE
            )
        }

        val median = statistics?.median
        val mad = statistics?.mad

        if (statistics == null ||
            !statistics.isScorable ||
            median == null ||
            mad == null
        ) {
            return FeatureDetectionResult(
                observedValue = observedValue,
                zScore = null,
                status = FeatureDetectionStatus.BASELINE_UNAVAILABLE
            )
        }

        val scale = 1.4826 * mad

        if (!scale.isFinite() || scale <= 0.0) {
            return FeatureDetectionResult(
                observedValue = observedValue,
                zScore = null,
                status = FeatureDetectionStatus.NON_FINITE_SCORE
            )
        }

        val zScore = (observedValue - median) / scale

        if (!zScore.isFinite()) {
            return FeatureDetectionResult(
                observedValue = observedValue,
                zScore = null,
                status = FeatureDetectionStatus.NON_FINITE_SCORE
            )
        }

        val flagged = when (feature) {

            FeatureType.TYPING_SPEED ->
                zScore <= -config.zThreshold

            FeatureType.CORRECTION_RATIO ->
                zScore >= config.zThreshold

            FeatureType.SCROLL_VARIABILITY,
            FeatureType.APP_SWITCH_COUNT ->
                abs(zScore) >= config.zThreshold
        }

        return FeatureDetectionResult(
            observedValue = observedValue,
            zScore = zScore,
            status = if (flagged) {
                FeatureDetectionStatus.FLAGGED
            } else {
                FeatureDetectionStatus.NOT_FLAGGED
            }
        )
    }
}
