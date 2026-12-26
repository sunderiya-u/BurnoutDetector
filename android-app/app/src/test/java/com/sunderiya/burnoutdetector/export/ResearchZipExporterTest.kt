package com.sunderiya.burnoutdetector.export

import com.sunderiya.burnoutdetector.data.local.entity.FatigueReport
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class ResearchZipExporterTest {

    private fun snapshot() = ResearchExportSnapshot(
        interactionWindows = emptyList(),
        fatigueReports = listOf(
            FatigueReport(
                promptedAt = null,
                respondedAt = 2000L,
                utcOffsetMinutes = 60,
                kssScore = 5
            )
        ),
        createdAtMs = 1700000000000L
    )

    private fun export(
        snapshot: ResearchExportSnapshot
    ): Map<String, String> {
        val output = ByteArrayOutputStream()

        ResearchZipExporter.write(output, snapshot)

        val entries = linkedMapOf<String, String>()

        ZipInputStream(
            ByteArrayInputStream(output.toByteArray())
        ).use { zip ->

            while (true) {
                val entry = zip.nextEntry ?: break

                entries[entry.name] =
                    zip.readBytes().toString(Charsets.UTF_8)

                zip.closeEntry()
            }
        }

        return entries
    }

    @Test
    fun archiveContainsExactlyThreeExpectedFiles() {
        val entries = export(snapshot())

        assertEquals(
            setOf(
                "interaction_windows.csv",
                "fatigue_reports.csv",
                "README.txt"
            ),
            entries.keys
        )
    }

    @Test
    fun archiveContainsSavedAssessment() {
        val entries = export(snapshot())

        assertTrue(
            entries.getValue("fatigue_reports.csv")
                .contains(",2000,60,5,self_initiated,true")
        )
    }

    @Test
    fun emptySnapshotStillProducesValidArchive() {
        val snapshot = ResearchExportSnapshot(
            interactionWindows = emptyList(),
            fatigueReports = emptyList(),
            createdAtMs = 1700000000000L
        )

        val entries = export(snapshot)

        assertTrue(snapshot.isEmpty)

        assertEquals(3, entries.size)

        for (name in listOf(
            "interaction_windows.csv",
            "fatigue_reports.csv"
        )) {
            assertEquals(
                1,
                entries.getValue(name)
                    .lineSequence()
                    .filter { it.isNotBlank() }
                    .count()
            )
        }
    }

    @Test
    fun archiveContainsResearchDocumentation() {
        val entries = export(snapshot())

        assertTrue(
            entries.getValue("README.txt").isNotBlank()
        )
    }

    @Test
    fun authorizationFailureStopsExport() {
        var stopped = false

        try {
            ResearchZipExporter.write(
                ByteArrayOutputStream(),
                snapshot()
            ) {
                throw SecurityException("Authorization revoked")
            }
        } catch (_: SecurityException) {
            stopped = true
        }

        assertTrue(stopped)
    }
}
