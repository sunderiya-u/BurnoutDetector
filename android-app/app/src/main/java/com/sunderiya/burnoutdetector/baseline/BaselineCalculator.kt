package com.sunderiya.burnoutdetector.baseline

class BaselineCalculator(
    private val config: BaselineConfig = BaselineConfig()
) {

    companion object {
        private const val WINDOW_DURATION_MS = 300_000L
        private const val MIN_SCORABLE_FEATURES = 2
    }

    fun calculate(
        windows: Iterable<FeatureWindow>,
        asOfTimeMs: Long
    ): BaselineProfile {

        require(asOfTimeMs >= 0L)

        val completeWindows = windows
            .filter { window ->
                window.isComplete &&
                    window.endTimeMs - window.startTimeMs ==
                        WINDOW_DURATION_MS &&
                    window.endTimeMs <= asOfTimeMs
            }
            .sortedBy { it.startTimeMs }
            .distinctBy { it.startTimeMs }

        val firstEligibleWindow = completeWindows
            .firstOrNull { window ->
                FeatureType.entries.any { feature ->
                    feature.isPrimary &&
                        validValue(window, feature) != null
                }
            }

        if (firstEligibleWindow == null) {
            return emptyProfile()
        }

        val calibrationStart =
            firstEligibleWindow.startTimeMs

        require(
            calibrationStart <=
                Long.MAX_VALUE - config.calibrationDurationMs
        )

        val calibrationEnd =
            calibrationStart + config.calibrationDurationMs

        val calibrationWindows = completeWindows.filter {
            it.startTimeMs >= calibrationStart &&
                it.endTimeMs <= calibrationEnd
        }

        val statistics = FeatureType.entries.associateWith {
            feature ->

            val values = calibrationWindows.map { window ->
                validValue(window, feature)
            }

            BaselineStatisticsCalculator.calculate(
                values = values,
                minObservations =
                    config.minObservationsPerFeature
            )
        }

        val scorablePrimaryFeatures =
            statistics.count { (feature, stats) ->
                feature.isPrimary && stats.isScorable
            }

        val status = when {
            asOfTimeMs < calibrationEnd ->
                BaselineStatus.LEARNING

            scorablePrimaryFeatures < MIN_SCORABLE_FEATURES ->
                BaselineStatus.INSUFFICIENT_DATA

            else ->
                BaselineStatus.READY
        }

        return BaselineProfile(
            calibrationStartMs = calibrationStart,
            calibrationEndMs = calibrationEnd,
            eligibleWindowCount = calibrationWindows.size,
            featureStatistics = statistics,
            status = status
        )
    }

    private fun validValue(
        window: FeatureWindow,
        feature: FeatureType
    ): Double? {

        val value = window.values[feature] ?: return null

        if (!value.isFinite() || value < 0.0) {
            return null
        }

        if (feature == FeatureType.CORRECTION_RATIO &&
            value > 1.0
        ) {
            return null
        }

        return value
    }

    private fun emptyProfile(): BaselineProfile {

        return BaselineProfile(
            calibrationStartMs = null,
            calibrationEndMs = null,
            eligibleWindowCount = 0,
            featureStatistics =
                FeatureType.entries.associateWith {
                    FeatureStatistics(
                        observationCount = 0,
                        median = null,
                        mad = null
                    )
                },
            status = BaselineStatus.NOT_STARTED
        )
    }
}
