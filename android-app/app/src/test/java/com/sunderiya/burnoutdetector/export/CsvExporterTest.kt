package com.sunderiya.burnoutdetector.export

import com.sunderiya.burnoutdetector.data.local.entity.InteractionWindow
import com.sunderiya.burnoutdetector.data.local.entity.FatigueReport
import org.junit.Assert.*
import org.junit.Test
import java.io.StringWriter
import java.util.Locale

class CsvExporterTest {

    private fun window(start: Long = 0L) = InteractionWindow(
        id = 987654L,
        startTime = start,
        endTime = start + 300000L,
        utcOffsetMinutes = 60,
        monitoredMs = 300000L,
        isComplete = true,
        eventCount = 100,
        invalidEventCount = 2,
        typedCharCount = 50,
        deletionCount = 5,
        replacementCount = 1,
        activeTypingMs = 60000L,
        typingSpeed = 50.5,
        correctionRatio = 0.1,
        scrollGestureCount = 10,
        scrollActiveMs = 5000L,
        scrollVariability = 12.5,
        scrollDistancePx = 1000L,
        appSwitchCount = 3
    )

    private fun windowCsv(
        windows: List<InteractionWindow>
    ): String = StringWriter().also {
        CsvExporter.writeInteractionWindows(it, windows)
    }.toString()

    private fun reportCsv(
        reports: List<FatigueReport>
    ): String = StringWriter().also {
        CsvExporter.writeFatigueReports(it, reports)
    }.toString()

    @Test
    fun emptyWindowExportContainsOnlyHeader() {
        val csv = windowCsv(emptyList())

        assertEquals(
            1,
            csv.lineSequence().filter { it.isNotBlank() }.count()
        )

        assertEquals(
            18,
            csv.trim().split(",").size
        )
    }

    @Test
    fun windowValuesAreExportedCorrectly() {
        val csv = windowCsv(listOf(window()))
        val row = csv.lineSequence().drop(1).first()

        assertEquals(
            "0,300000,60,300000,true,100,2,50,5,1,60000,50.5,0.1,10,5000,12.5,1000,3",
            row
        )
    }

    @Test
    fun databaseIdentifiersAreNotExported() {
        val csv = windowCsv(listOf(window()))

        assertFalse(csv.contains("987654"))
    }

    @Test
    fun missingFeaturesAreExportedAsEmptyFields() {
        val observation = window().copy(
            typedCharCount = null,
            deletionCount = null,
            replacementCount = null,
            activeTypingMs = null,
            typingSpeed = null,
            correctionRatio = null
        )

        val fields = windowCsv(listOf(observation))
            .lineSequence()
            .drop(1)
            .first()
            .split(",")

        assertEquals(18, fields.size)

        for (index in 7..12) {
            assertEquals("", fields[index])
        }
    }

    @Test
    fun windowsAreSortedChronologically() {
        val csv = windowCsv(
            listOf(
                window(600000L),
                window(0L),
                window(300000L)
            )
        )

        val starts = csv.lineSequence()
            .drop(1)
            .filter { it.isNotBlank() }
            .map { it.substringBefore(",").toLong() }
            .toList()

        assertEquals(
            listOf(0L, 300000L, 600000L),
            starts
        )
    }

    @Test
    fun decimalFormattingDoesNotDependOnLocale() {
        val originalLocale = Locale.getDefault()

        try {
            Locale.setDefault(Locale.GERMANY)

            val row = windowCsv(listOf(window()))
                .lineSequence()
                .drop(1)
                .first()
                .split(",")

            assertEquals("50.5", row[11])
            assertEquals("0.1", row[12])
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun answeredScheduledReportIsExportedCorrectly() {
        val report = FatigueReport(
            id = 987654,
            promptedAt = 1000L,
            respondedAt = 2000L,
            utcOffsetMinutes = 60,
            kssScore = 5
        )

        val row = reportCsv(listOf(report))
            .lineSequence()
            .drop(1)
            .first()

        assertEquals(
            "1000,2000,60,5,scheduled,true",
            row
        )
    }

    @Test
    fun unansweredReportDoesNotInventScore() {
        val report = FatigueReport(
            promptedAt = 1000L,
            respondedAt = null,
            utcOffsetMinutes = 60,
            kssScore = null
        )

        val row = reportCsv(listOf(report))
            .lineSequence()
            .drop(1)
            .first()

        assertEquals(
            "1000,,60,,scheduled,false",
            row
        )
    }

    @Test
    fun selfInitiatedReportIsDistinguished() {
        val report = FatigueReport(
            promptedAt = null,
            respondedAt = 2000L,
            utcOffsetMinutes = 60,
            kssScore = 6
        )

        val row = reportCsv(listOf(report))
            .lineSequence()
            .drop(1)
            .first()

        assertEquals(
            ",2000,60,6,self_initiated,true",
            row
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonFiniteMeasurementsAreRejected() {
        windowCsv(
            listOf(
                window().copy(typingSpeed = Double.NaN)
            )
        )
    }
}
