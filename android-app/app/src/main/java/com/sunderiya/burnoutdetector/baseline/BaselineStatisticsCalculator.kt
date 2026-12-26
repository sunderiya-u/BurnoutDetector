package com.sunderiya.burnoutdetector.baseline

import kotlin.math.abs

object BaselineStatisticsCalculator {

    fun calculate(
        values: Iterable<Double?>,
        minObservations: Int
    ): FeatureStatistics {

        require(minObservations >= 2)

        val validValues = values
            .filterNotNull()
            .filter { it.isFinite() && it >= 0.0 }
            .sorted()

        val count = validValues.size

        if (count < minObservations) {
            return FeatureStatistics(
                observationCount = count,
                median = null,
                mad = null
            )
        }

        val median = medianOfSorted(validValues)

        val deviations = validValues
            .map { abs(it - median) }
            .sorted()

        val mad = medianOfSorted(deviations)

        return FeatureStatistics(
            observationCount = count,
            median = median,
            mad = mad
        )
    }

    private fun medianOfSorted(
        values: List<Double>
    ): Double {

        require(values.isNotEmpty())

        val middle = values.size / 2

        return if (values.size % 2 == 1) {
            values[middle]
        } else {
            val lower = values[middle - 1]
            val upper = values[middle]

            lower + (upper - lower) / 2.0
        }
    }
}
