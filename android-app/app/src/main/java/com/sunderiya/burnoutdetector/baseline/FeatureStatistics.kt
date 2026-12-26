package com.sunderiya.burnoutdetector.baseline

enum class FeatureStatisticsStatus {
    INSUFFICIENT_OBSERVATIONS,
    ZERO_VARIABILITY,
    READY
}

data class FeatureStatistics(
    val observationCount: Int,
    val median: Double?,
    val mad: Double?
) {
    init {
        require(observationCount >= 0)
        require((median == null) == (mad == null))
        require(median == null || median.isFinite())
        require(mad == null || (mad.isFinite() && mad >= 0.0))
    }

    val status: FeatureStatisticsStatus
        get() = when {
            mad == null ->
                FeatureStatisticsStatus.INSUFFICIENT_OBSERVATIONS

            mad == 0.0 ->
                FeatureStatisticsStatus.ZERO_VARIABILITY

            else ->
                FeatureStatisticsStatus.READY
        }

    val isScorable: Boolean
        get() = status == FeatureStatisticsStatus.READY
}
