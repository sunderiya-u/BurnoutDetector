package com.sunderiya.burnoutdetector.detection

import com.sunderiya.burnoutdetector.baseline.FeatureType

enum class DetectionStatus {
    BASELINE_NOT_READY,
    INELIGIBLE_WINDOW,
    INSUFFICIENT_DATA,
    NO_COMBINED_ANOMALY,
    UNUSUAL_BEHAVIOR
}

enum class FeatureDetectionStatus {
    MISSING_VALUE,
    INVALID_VALUE,
    BASELINE_UNAVAILABLE,
    NON_FINITE_SCORE,
    NOT_FLAGGED,
    FLAGGED
}

data class FeatureDetectionResult(
    val observedValue: Double?,
    val zScore: Double?,
    val status: FeatureDetectionStatus
) {
    val isScorable: Boolean
        get() = status == FeatureDetectionStatus.NOT_FLAGGED ||
            status == FeatureDetectionStatus.FLAGGED

    val isFlagged: Boolean
        get() = status == FeatureDetectionStatus.FLAGGED
}

data class DetectionResult(
    val windowStartTimeMs: Long,
    val windowEndTimeMs: Long,
    val featureResults: Map<FeatureType, FeatureDetectionResult>,
    val status: DetectionStatus
) {
    val scorablePrimaryCount: Int
        get() = featureResults.count { (feature, result) ->
            feature.isPrimary && result.isScorable
        }

    val flaggedPrimaryCount: Int
        get() = featureResults.count { (feature, result) ->
            feature.isPrimary && result.isFlagged
        }

    val isAnomaly: Boolean
        get() = status == DetectionStatus.UNUSUAL_BEHAVIOR
}
