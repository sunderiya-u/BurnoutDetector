package com.sunderiya.burnoutdetector.baseline

data class FeatureWindow(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val isComplete: Boolean,
    val values: Map<FeatureType, Double?>
) {
    init {
        require(startTimeMs >= 0L)
        require(endTimeMs > startTimeMs)
    }
}
