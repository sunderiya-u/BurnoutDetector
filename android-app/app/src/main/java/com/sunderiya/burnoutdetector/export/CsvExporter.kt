package com.sunderiya.burnoutdetector.export

import com.sunderiya.burnoutdetector.data.local.entity.InteractionWindow
import com.sunderiya.burnoutdetector.data.local.entity.FatigueReport
import java.io.Writer
import java.time.Instant

object CsvExporter {

    fun writeInteractionWindows(
        writer: Writer,
        windows: Iterable<InteractionWindow>,
        checkAuthorization: () -> Unit = {}
    ) {

        checkAuthorization()

        writeRow(
            writer,
            listOf(
                "window_start_utc_ms",
                "window_end_utc_ms",
                "utc_offset_minutes",
                "monitored_ms",
                "is_complete",
                "event_count",
                "invalid_event_count",
                "typed_char_count",
                "deletion_count",
                "replacement_count",
                "active_typing_ms",
                "typing_speed_cpm",
                "correction_ratio",
                "scroll_gesture_count",
                "scroll_active_ms",
                "scroll_variability_ms",
                "scroll_distance_px",
                "app_switch_count"
            )
        )

        for (window in windows.sortedBy { it.startTime }) {

            checkAuthorization()

            writeRow(
                writer,
                listOf(
                    window.startTime,
                    window.endTime,
                    window.utcOffsetMinutes,
                    window.monitoredMs,
                    window.isComplete,
                    window.eventCount,
                    window.invalidEventCount,
                    window.typedCharCount,
                    window.deletionCount,
                    window.replacementCount,
                    window.activeTypingMs,
                    window.typingSpeed,
                    window.correctionRatio,
                    window.scrollGestureCount,
                    window.scrollActiveMs,
                    window.scrollVariability,
                    window.scrollDistancePx,
                    window.appSwitchCount
                )
            )
        }
    }

    fun writeFatigueReports(
        writer: Writer,
        reports: Iterable<FatigueReport>,
        checkAuthorization: () -> Unit = {}
    ) {

        checkAuthorization()

        writeRow(
            writer,
            listOf(
                "prompted_at_utc_ms",
                "responded_at_utc_ms",
                "utc_offset_minutes",
                "kss_score",
                "report_type",
                "is_answered"
            )
        )

        val orderedReports = reports.sortedWith(
            compareBy<FatigueReport> {
                it.promptedAt ?: it.respondedAt ?: Long.MAX_VALUE
            }.thenBy { it.id }
        )

        for (report in orderedReports) {

            checkAuthorization()

            writeRow(
                writer,
                listOf(
                    report.promptedAt,
                    report.respondedAt,
                    report.utcOffsetMinutes,
                    report.kssScore,
                    if (report.promptedAt != null)
                        "scheduled"
                    else
                        "self_initiated",
                    report.respondedAt != null &&
                        report.kssScore != null
                )
            )
        }
    }

    fun writeReadme(
        writer: Writer,
        snapshot: ResearchExportSnapshot,
        checkAuthorization: () -> Unit = {}
    ) {

        checkAuthorization()

        writer.write(
            """
            Burnout Detector - Research Data Export

            Export format version: 1
            Exported at UTC: ${Instant.ofEpochMilli(snapshot.createdAtMs)}

            Interaction windows: ${snapshot.interactionWindows.size}
            Fatigue reports: ${snapshot.fatigueReports.size}

            FILES

            interaction_windows.csv
            Aggregated behavioral measurements.

            fatigue_reports.csv
            Self-initiated assessments, scheduled prompts
            and recorded responses.

            DATA DEFINITIONS

            UTC timestamps are Unix epoch milliseconds.

            UTC offsets are expressed in minutes.
            For answered assessments, the stored offset
            corresponds to the response.

            Missing values are represented by empty fields,
            not by zero.

            Typing speed is measured in characters per minute.
            Correction ratio is represented between 0 and 1.
            Scroll variability is measured in milliseconds.
            Scroll distance is an exploratory pixel measurement.

            Sleepiness scores range from 1 to 9.
            Unanswered prompts have no response or score.

            RESEARCH LIMITATIONS

            This application is a research prototype.
            Behavioral deviations do not establish a medical diagnosis.

            Exported records may contain prototype test data.
            The synthetic feedback demonstration is not stored
            in the research database.

            PRIVACY

            No raw typed text, application package names,
            or personal identifiers are included.

            The exported measurements and timestamps may
            still contain sensitive information.

            Local data deletion cannot remove exported copies.
            """.trimIndent() + "\n"
        )
    }

    private fun writeRow(
        writer: Writer,
        values: List<Any?>
    ) {

        writer.write(
            values.joinToString(",") {
                encodeCell(it)
            }
        )

        writer.write("\r\n")
    }

    private fun encodeCell(value: Any?): String {

        val raw = when (value) {

            null -> ""

            is Double -> {
                require(value.isFinite())
                value.toString()
            }

            else -> value.toString()
        }

        return if (
            raw.contains(',') ||
            raw.contains('"') ||
            raw.contains('\r') ||
            raw.contains('\n')
        ) {

            "\"" + raw.replace("\"", "\"\"") + "\""

        } else {

            raw
        }
    }
}
