package com.sunderiya.burnoutdetector.baseline

enum class BaselineStatus {
    NOT_STARTED,
    LEARNING,
    INSUFFICIENT_DATA,
    READY
}

data class BaselineProfile(
    val calibrationStartMs: Long?,
    val calibrationEndMs: Long?,
    val eligibleWindowCount: Int,
    val featureStatistics: Map<FeatureType, FeatureStatistics>,
    val status: BaselineStatus
) {
    val canEvaluate: Boolean
        get() = status == BaselineStatus.READY
}
