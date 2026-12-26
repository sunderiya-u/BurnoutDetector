package com.sunderiya.burnoutdetector.export

import java.io.BufferedWriter
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.io.Writer
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ResearchZipExporter {

    fun write(
        output: OutputStream,
        snapshot: ResearchExportSnapshot,
        checkAuthorization: () -> Unit = {}
    ) {

        ZipOutputStream(output).use { zip ->

            writeEntry(
                zip,
                "interaction_windows.csv",
                snapshot.createdAtMs,
                checkAuthorization
            ) { writer ->

                CsvExporter.writeInteractionWindows(
                    writer,
                    snapshot.interactionWindows,
                    checkAuthorization
                )
            }

            writeEntry(
                zip,
                "fatigue_reports.csv",
                snapshot.createdAtMs,
                checkAuthorization
            ) { writer ->

                CsvExporter.writeFatigueReports(
                    writer,
                    snapshot.fatigueReports,
                    checkAuthorization
                )
            }

            writeEntry(
                zip,
                "README.txt",
                snapshot.createdAtMs,
                checkAuthorization
            ) { writer ->

                CsvExporter.writeReadme(
                    writer,
                    snapshot,
                    checkAuthorization
                )
            }

            checkAuthorization()

            zip.finish()
        }
    }

    private fun writeEntry(
        zip: ZipOutputStream,
        name: String,
        timestampMs: Long,
        checkAuthorization: () -> Unit,
        writeContent: (Writer) -> Unit
    ) {

        checkAuthorization()

        val entry = ZipEntry(name).apply {
            time = timestampMs
        }

        zip.putNextEntry(entry)

        val writer = BufferedWriter(
            OutputStreamWriter(
                zip,
                Charsets.UTF_8
            )
        )

        writeContent(writer)

        checkAuthorization()

        writer.flush()

        checkAuthorization()

        zip.closeEntry()
    }
}
