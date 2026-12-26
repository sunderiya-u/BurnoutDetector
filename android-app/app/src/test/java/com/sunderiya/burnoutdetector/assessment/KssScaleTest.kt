package com.sunderiya.burnoutdetector.assessment

import org.junit.Assert.*
import org.junit.Test

class KssScaleTest {

    @Test
    fun acceptsAllNineScores() {

        assertEquals(1..9, KssScale.scores)

        for (score in 1..9) {
            assertTrue(KssScale.isValid(score))
        }
    }

    @Test
    fun rejectsOutOfRangeScores() {

        for (score in listOf(
            Int.MIN_VALUE,
            -1,
            0,
            10,
            Int.MAX_VALUE
        )) {
            assertFalse(KssScale.isValid(score))
        }
    }
}
