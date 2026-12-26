package com.sunderiya.burnoutdetector.assessment

import org.junit.Assert.*
import org.junit.Test

class AssessmentConfigTest {

    private fun expectInvalid(
        operation: () -> Unit
    ) {

        try {
            operation()
            fail("Expected invalid configuration")
        } catch (_: IllegalArgumentException) {
            // Expected rejection.
        }
    }

    @Test
    fun defaultConfiguration() {

        val config = AssessmentConfig()

        assertEquals(
            listOf(9, 13, 17, 21),
            config.reminderHours
        )

        assertEquals(30, config.reminderWindowMinutes)
    }

    @Test
    fun rejectsInvalidNumberOfReminderSlots() {

        expectInvalid {
            AssessmentConfig(reminderHours = listOf(9, 13))
        }

        expectInvalid {
            AssessmentConfig(
                reminderHours = listOf(1, 2, 3, 4, 5, 6)
            )
        }
    }

    @Test
    fun rejectsInvalidReminderHours() {

        expectInvalid {
            AssessmentConfig(
                reminderHours = listOf(9, 9, 13)
            )
        }

        expectInvalid {
            AssessmentConfig(
                reminderHours = listOf(13, 9, 17)
            )
        }

        expectInvalid {
            AssessmentConfig(
                reminderHours = listOf(9, 13, 24)
            )
        }
    }

    @Test
    fun rejectsInvalidReminderDuration() {

        expectInvalid {
            AssessmentConfig(reminderWindowMinutes = 0)
        }

        expectInvalid {
            AssessmentConfig(reminderWindowMinutes = 61)
        }
    }
}
