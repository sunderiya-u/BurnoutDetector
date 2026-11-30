package com.sunderiya.burnoutdetector.monitoring

import android.os.SystemClock
import java.util.TimeZone

data class MonitoringTimestamp(
    val wallTimeMs: Long,
    val elapsedTimeMs: Long,
    val offsetMinutes: Int
)

object MonitoringClock {

    fun now(): MonitoringTimestamp {

        val wallTimeMs = System.currentTimeMillis()

        val elapsedTimeMs = SystemClock.elapsedRealtime()

        val offsetMinutes = TimeZone
            .getDefault()
            .getOffset(wallTimeMs) / 60_000

        return MonitoringTimestamp(
            wallTimeMs = wallTimeMs,
            elapsedTimeMs = elapsedTimeMs,
            offsetMinutes = offsetMinutes
        )
    }
}