package com.sunderiya.burnoutdetector.assessment

import com.sunderiya.burnoutdetector.data.local.entity.FatigueReport
import java.time.Instant
import java.time.ZoneId

data class AssessmentSlot(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val localHour: Int
) {
    init {
        require(startTimeMs >= 0L)
        require(endTimeMs > startTimeMs)
        require(localHour in 0..23)
    }

    fun contains(timestampMs: Long): Boolean {
        return timestampMs >= startTimeMs &&
            timestampMs < endTimeMs
    }
}

class AssessmentScheduler(
    private val config: AssessmentConfig =
        AssessmentConfig()
) {

    fun currentSlot(
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): AssessmentSlot? {

        require(nowMs >= 0L)

        val localDate = Instant
            .ofEpochMilli(nowMs)
            .atZone(zoneId)
            .toLocalDate()

        val windowDurationMs =
            config.reminderWindowMinutes * 60_000L

        for (hour in config.reminderHours) {

            val localDateTime =
                localDate.atTime(hour, 0)

            val validOffsets =
                zoneId.rules.getValidOffsets(localDateTime)

            if (validOffsets.isEmpty()) {
                continue
            }

            val slotStart = localDateTime
                .atOffset(validOffsets.first())
                .toInstant()
                .toEpochMilli()

            if (slotStart < 0L ||
                slotStart > Long.MAX_VALUE - windowDurationMs
            ) {
                continue
            }

            val slot = AssessmentSlot(
                startTimeMs = slotStart,
                endTimeMs =
                    slotStart + windowDurationMs,
                localHour = hour
            )

            if (slot.contains(nowMs)) {
                return slot
            }
        }

        return null
    }

    fun dueSlot(
        nowMs: Long,
        reports: Iterable<FatigueReport>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): AssessmentSlot? {

        val slot = currentSlot(
            nowMs,
            zoneId
        ) ?: return null

        val alreadyDisplayed = reports.any { report ->

            val promptedAt = report.promptedAt

            promptedAt != null &&
                slot.contains(promptedAt)
        }

        return if (alreadyDisplayed) {
            null
        } else {
            slot
        }
    }
}
