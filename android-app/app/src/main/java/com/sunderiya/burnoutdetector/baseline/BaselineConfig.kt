package com.sunderiya.burnoutdetector.baseline

data class BaselineConfig(
    val calibrationDurationMs: Long =
        48L * 60L * 60L * 1000L,

    val minObservationsPerFeature: Int = 10
) {
    init {
        require(calibrationDurationMs > 0L)
        require(minObservationsPerFeature >= 2)
    }
}
