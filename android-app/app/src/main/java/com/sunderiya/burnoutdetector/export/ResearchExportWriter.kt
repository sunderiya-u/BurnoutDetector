package com.sunderiya.burnoutdetector.export

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.sunderiya.burnoutdetector.ConsentPreferences
import com.sunderiya.burnoutdetector.MonitoringGate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException

enum class ResearchExportStatus {
    SUCCESS,
    AUTHORIZATION_REVOKED,
    FAILED
}

data class ResearchExportResult(
    val status: ResearchExportStatus,
    val interactionWindowCount: Int = 0,
    val fatigueReportCount: Int = 0,
    val partialFileMayRemain: Boolean = false
)

internal object ResearchExportWriter {

    private class AuthorizationRevokedException :
        IllegalStateException()

    suspend fun export(
        context: Context,
        destination: Uri,
        privacyGeneration: Long
    ): ResearchExportResult {

        val appContext = context.applicationContext

        try {

            val snapshot = ResearchExportReader.read(
                appContext,
                privacyGeneration
            ) ?: throw AuthorizationRevokedException()

            val result = withContext(Dispatchers.IO) {

                val exportContext = coroutineContext

                checkAuthorization(privacyGeneration)

                val hasConsent = ConsentPreferences(
                    appContext
                ).consentTimestamp.first() != null

                if (!hasConsent) {
                    throw AuthorizationRevokedException()
                }

                checkAuthorization(privacyGeneration)

                val output = appContext.contentResolver
                    .openOutputStream(destination, "w")
                    ?: throw IOException(
                        "Destination could not be opened."
                    )

                ResearchZipExporter.write(
                    output,
                    snapshot
                ) {

                    exportContext.ensureActive()

                    checkAuthorization(privacyGeneration)
                }

                checkAuthorization(privacyGeneration)

                ResearchExportResult(
                    status = ResearchExportStatus.SUCCESS,
                    interactionWindowCount =
                        snapshot.interactionWindows.size,
                    fatigueReportCount =
                        snapshot.fatigueReports.size
                )
            }

            checkAuthorization(privacyGeneration)

            return result

        } catch (e: CancellationException) {

            withContext(
                NonCancellable + Dispatchers.IO
            ) {
                removeIncompleteDocument(
                    appContext,
                    destination
                )
            }

            throw e

        } catch (_: AuthorizationRevokedException) {

            return failedResult(
                appContext,
                destination,
                ResearchExportStatus.AUTHORIZATION_REVOKED
            )

        } catch (_: Exception) {

            return failedResult(
                appContext,
                destination,
                ResearchExportStatus.FAILED
            )
        }
    }

    private fun checkAuthorization(
        privacyGeneration: Long
    ) {

        if (!MonitoringGate.isPrivacyGenerationValid(
                privacyGeneration
            )
        ) {
            throw AuthorizationRevokedException()
        }
    }

    private suspend fun failedResult(
        context: Context,
        destination: Uri,
        status: ResearchExportStatus
    ): ResearchExportResult {

        val removed = withContext(
            NonCancellable + Dispatchers.IO
        ) {

            removeIncompleteDocument(
                context,
                destination
            )
        }

        return ResearchExportResult(
            status = status,
            partialFileMayRemain = !removed
        )
    }

    suspend fun discardDestination(
        context: Context,
        destination: Uri
    ): Boolean = withContext(NonCancellable + Dispatchers.IO) {
        removeIncompleteDocument(
            context.applicationContext,
            destination
        )
    }

    private fun removeIncompleteDocument(
        context: Context,
        destination: Uri
    ): Boolean {

        return try {

            DocumentsContract.deleteDocument(
                context.contentResolver,
                destination
            )

        } catch (_: Exception) {
            false
        }
    }
}
