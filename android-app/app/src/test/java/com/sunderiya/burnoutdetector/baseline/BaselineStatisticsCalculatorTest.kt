package com.sunderiya.burnoutdetector.baseline

import org.junit.Assert.*
import org.junit.Test

class BaselineStatisticsCalculatorTest {

    @Test
    fun calculatesOddMedianAndMad() {
        val result = BaselineStatisticsCalculator.calculate(
            listOf(100.0, 110.0, 120.0, 130.0, 140.0),
            5
        )

        assertEquals(5, result.observationCount)
        assertEquals(120.0, result.median!!, 0.0001)
        assertEquals(10.0, result.mad!!, 0.0001)
        assertTrue(result.isScorable)
    }

    @Test
    fun calculatesEvenMedianAndMad() {
        val result = BaselineStatisticsCalculator.calculate(
            listOf(10.0, 20.0, 30.0, 40.0),
            4
        )

        assertEquals(25.0, result.median!!, 0.0001)
        assertEquals(10.0, result.mad!!, 0.0001)
    }

    @Test
    fun excludesInvalidMeasurements() {
        val result = BaselineStatisticsCalculator.calculate(
            listOf(
                100.0,
                null,
                Double.NaN,
                Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY,
                -10.0,
                120.0,
                140.0
            ),
            3
        )

        assertEquals(3, result.observationCount)
        assertEquals(120.0, result.median!!, 0.0001)
        assertEquals(20.0, result.mad!!, 0.0001)
    }

    @Test
    fun preservesValidZeroMeasurements() {
        val result = BaselineStatisticsCalculator.calculate(
            listOf(0.0, 1.0, 2.0),
            3
        )

        assertEquals(3, result.observationCount)
        assertEquals(1.0, result.median!!, 0.0001)
    }

    @Test
    fun handlesInsufficientObservations() {
        val result = BaselineStatisticsCalculator.calculate(
            listOf(100.0, 120.0),
            10
        )

        assertEquals(2, result.observationCount)
        assertNull(result.median)
        assertNull(result.mad)
        assertFalse(result.isScorable)
        assertEquals(
            FeatureStatisticsStatus.INSUFFICIENT_OBSERVATIONS,
            result.status
        )
    }

    @Test
    fun handlesZeroVariability() {
        val result = BaselineStatisticsCalculator.calculate(
            listOf(100.0, 100.0, 100.0),
            3
        )

        assertEquals(0.0, result.mad!!, 0.0001)
        assertFalse(result.isScorable)
        assertEquals(
            FeatureStatisticsStatus.ZERO_VARIABILITY,
            result.status
        )
    }
}
