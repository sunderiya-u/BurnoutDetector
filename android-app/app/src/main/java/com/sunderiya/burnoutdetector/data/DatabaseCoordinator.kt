package com.sunderiya.burnoutdetector.data

import android.content.Context
import com.sunderiya.burnoutdetector.ConsentPreferences
import kotlinx.coroutines.flow.first
import com.sunderiya.burnoutdetector.MonitoringGate
import com.sunderiya.burnoutdetector.aggregation.WindowSummary
import com.sunderiya.burnoutdetector.data.local.BurnoutDatabase
import com.sunderiya.burnoutdetector.data.repository.BurnoutRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

enum class WindowWriteResult {
    SAVED,
    DUPLICATE,
    SESSION_REJECTED
}

object DatabaseCoordinator {

    private val databaseMutex = Mutex()

    private fun createRepository(
        context: Context
    ): BurnoutRepository {

        val database = BurnoutDatabase.getInstance(
            context.applicationContext
        )

        return BurnoutRepository(
            windowDao = database.interactionWindowDao(),
            fatigueDao = database.fatigueReportDao()
        )
    }

    internal suspend fun <T> withRepository(
        context: Context,
        operation: suspend (BurnoutRepository) -> T
    ): T {

        return databaseMutex.withLock {

            val repository = createRepository(context)

            operation(repository)
        }
    }

    internal suspend fun <T> withConsentedRepository(
        context: Context,
        privacyGeneration: Long,
        operation: suspend (BurnoutRepository) -> T
    ): T? {

        return databaseMutex.withLock {

            if (!MonitoringGate.isPrivacyGenerationValid(
                    privacyGeneration
                )
            ) {
                return@withLock null
            }

            val consent = ConsentPreferences(
                context.applicationContext
            ).consentTimestamp.first()

            if (consent == null ||
                !MonitoringGate.isPrivacyGenerationValid(
                    privacyGeneration
                )
            ) {
                return@withLock null
            }

            val repository = createRepository(context)
            val result = operation(repository)

            if (MonitoringGate.isPrivacyGenerationValid(
                    privacyGeneration
                )
            ) {
                result
            } else {
                null
            }
        }
    }

    suspend fun saveWindow(
        context: Context,
        summary: WindowSummary,
        session: Long
    ): WindowWriteResult {

        return databaseMutex.withLock {

            if (!MonitoringGate.isSessionActive(session)) {

                return@withLock WindowWriteResult.SESSION_REJECTED
            }

            val repository = createRepository(context)

            val insertedId = repository.saveWindow(summary)

            if (insertedId == -1L) {

                WindowWriteResult.DUPLICATE

            } else {

                WindowWriteResult.SAVED
            }
        }
    }

    // Wait until any current database operation finishes.
    internal suspend fun awaitPendingOperations() {

        databaseMutex.withLock {
            // Acquiring the mutex provides a synchronization barrier.
        }
    }

    // Must be called by the privacy lifecycle coordinator
    // while monitoring activation is blocked.
    internal suspend fun deleteDatabase(
        context: Context
    ): Boolean {

        return databaseMutex.withLock {

            check(!MonitoringGate.isAllowed()) {
                "Monitoring must be disabled before deletion."
            }

            withContext(Dispatchers.IO) {

                val appContext = context.applicationContext

                BurnoutDatabase.closeInstance()

                appContext.deleteDatabase(
                    BurnoutDatabase.DATABASE_NAME
                )

                databaseFilesAreAbsent(appContext)
            }
        }
    }

    private fun databaseFilesAreAbsent(
        context: Context
    ): Boolean {

        val databaseFile = context.getDatabasePath(
            BurnoutDatabase.DATABASE_NAME
        )

        val databasePath = databaseFile.absolutePath

        val relatedFiles = listOf(
            databaseFile,
            File("$databasePath-wal"),
            File("$databasePath-shm"),
            File("$databasePath-journal")
        )

        return relatedFiles.none { file ->
            file.exists()
        }
    }
    internal suspend fun savePausedWindow(
        context: Context,
        summary: WindowSummary,
        permit: MonitoringGate.PauseWritePermit
    ): WindowWriteResult {

        return databaseMutex.withLock {

            // Validate and consume the permit only
            // after acquiring the database mutex.
            if (!permit.consumeIfValid()) {

                return@withLock WindowWriteResult.SESSION_REJECTED
            }

            val repository = createRepository(context)

            val insertedId = repository.saveWindow(summary)

            if (insertedId == -1L) {

                WindowWriteResult.DUPLICATE

            } else {

                WindowWriteResult.SAVED
            }
        }
    }
}