package com.sunderiya.burnoutdetector.detection

import com.sunderiya.burnoutdetector.baseline.FeatureType

data class DetectionConfig(
    val zThreshold: Double = 2.5,
    val minScorablePrimaryFeatures: Int = 2,
    val minFlaggedPrimaryFeatures: Int = 2
) {
    init {
        val primaryFeatureCount =
            FeatureType.entries.count { it.isPrimary }

        require(zThreshold.isFinite())
        require(zThreshold > 0.0)

        require(
            minScorablePrimaryFeatures in
                2..primaryFeatureCount
        )

        require(
            minFlaggedPrimaryFeatures in
                2..minScorablePrimaryFeatures
        )
    }
}
