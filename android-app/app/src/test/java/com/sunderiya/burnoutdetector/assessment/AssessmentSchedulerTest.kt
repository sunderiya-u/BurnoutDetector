package com.sunderiya.burnoutdetector.assessment

import com.sunderiya.burnoutdetector.data.local.entity.FatigueReport
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class AssessmentSchedulerTest {

    private val zone = ZoneId.of("Europe/Budapest")
    private val scheduler = AssessmentScheduler()

    private fun time(hour: Int, minute: Int): Long {

        return LocalDateTime.of(
            2026, 12, 26, hour, minute
        ).atZone(zone)
            .toInstant()
            .toEpochMilli()
    }

    private fun prompt(
        timestamp: Long,
        score: Int? = null
    ): FatigueReport {

        return FatigueReport(
            promptedAt = timestamp,
            respondedAt =
                if (score != null)
                    timestamp + 1000L
                else
                    null,
            utcOffsetMinutes = 60,
            kssScore = score
        )
    }

    @Test
    fun recognizesAllScheduledSlots() {

        for (hour in listOf(9, 13, 17, 21)) {

            val now = time(hour, 0)
            val slot = scheduler.currentSlot(now, zone)!!

            assertEquals(hour, slot.localHour)
            assertEquals(now, slot.startTimeMs)
            assertEquals(
                now + 30 * 60_000L,
                slot.endTimeMs
            )
        }
    }

    @Test
    fun reminderWindowUsesCorrectBoundaries() {

        assertNull(
            scheduler.currentSlot(time(9, 0) - 1L, zone)
        )

        assertNotNull(
            scheduler.currentSlot(time(9, 30) - 1L, zone)
        )

        assertNull(
            scheduler.currentSlot(time(9, 30), zone)
        )
    }

    @Test
    fun outsideReminderWindowsReturnsNull() {

        assertNull(
            scheduler.currentSlot(time(3, 0), zone)
        )

        assertNull(
            scheduler.currentSlot(time(10, 0), zone)
        )
    }

    @Test
    fun dueSlotExistsWithNoPreviousReports() {

        assertNotNull(
            scheduler.dueSlot(
                time(9, 15),
                emptyList(),
                zone
            )
        )
    }

    @Test
    fun selfAssessmentDoesNotSuppressReminder() {

        val report = FatigueReport(
            promptedAt = null,
            respondedAt = time(9, 5),
            utcOffsetMinutes = 60,
            kssScore = 5
        )

        assertNotNull(
            scheduler.dueSlot(
                time(9, 15),
                listOf(report),
                zone
            )
        )
    }

    @Test
    fun unansweredPromptSuppressesDuplicate() {

        assertNull(
            scheduler.dueSlot(
                time(9, 15),
                listOf(prompt(time(9, 5))),
                zone
            )
        )
    }

    @Test
    fun answeredPromptSuppressesDuplicate() {

        assertNull(
            scheduler.dueSlot(
                time(9, 15),
                listOf(prompt(time(9, 5), score = 6)),
                zone
            )
        )
    }

    @Test
    fun previousSlotDoesNotSuppressNewSlot() {

        assertNotNull(
            scheduler.dueSlot(
                time(13, 15),
                listOf(prompt(time(9, 5))),
                zone
            )
        )
    }

    @Test
    fun slotEndIsExcluded() {

        assertNotNull(
            scheduler.dueSlot(
                time(9, 15),
                listOf(prompt(time(9, 30))),
                zone
            )
        )
    }

    @Test
    fun schedulingUsesLocalTimeZone() {

        val now = time(9, 15)

        assertNotNull(
            scheduler.currentSlot(now, zone)
        )

        assertNull(
            scheduler.currentSlot(
                now,
                ZoneOffset.UTC
            )
        )
    }

    @Test
    fun skipsNonexistentDaylightSavingHour() {

        val custom = AssessmentScheduler(
            AssessmentConfig(
                reminderHours = listOf(2, 9, 13)
            )
        )

        val now = LocalDateTime.of(
            2026, 3, 29, 3, 10
        ).atZone(zone)
            .toInstant()
            .toEpochMilli()

        assertNull(
            custom.currentSlot(now, zone)
        )
    }

    @Test
    fun repeatedDaylightSavingHourDoesNotCreateSecondSlot() {

        val custom = AssessmentScheduler(
            AssessmentConfig(
                reminderHours = listOf(2, 9, 13)
            )
        )

        val localTime = LocalDateTime.of(
            2026, 10, 25, 2, 10
        )

        val offsets =
            zone.rules.getValidOffsets(localTime)

        assertEquals(2, offsets.size)

        val first = localTime
            .atOffset(offsets.first())
            .toInstant()
            .toEpochMilli()

        val second = localTime
            .atOffset(offsets.last())
            .toInstant()
            .toEpochMilli()

        assertNotNull(
            custom.currentSlot(first, zone)
        )

        assertNull(
            custom.currentSlot(second, zone)
        )
    }
}
