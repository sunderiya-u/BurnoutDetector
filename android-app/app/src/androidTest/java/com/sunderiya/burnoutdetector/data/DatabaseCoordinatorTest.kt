package com.sunderiya.burnoutdetector.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sunderiya.burnoutdetector.MonitoringGate
import com.sunderiya.burnoutdetector.aggregation.WindowSummary
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeout
import com.sunderiya.burnoutdetector.data.local.BurnoutDatabase
import java.io.File

@RunWith(AndroidJUnit4::class)
class DatabaseCoordinatorTest {

    private lateinit var context: Context

    @Before
    fun setUp() = runBlocking {

        context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext
            .applicationContext

        MonitoringGate.invalidatePendingWrites()

        assertTrue(
            DatabaseCoordinator.deleteDatabase(context)
        )
    }

    @After
    fun tearDown() = runBlocking {

        MonitoringGate.invalidatePendingWrites()

        assertTrue(
            DatabaseCoordinator.deleteDatabase(context)
        )
    }

    private fun startMonitoring(): Long {

        val session = MonitoringGate.close()

        assertTrue(
            MonitoringGate.openIfCurrent(session)
        )

        return session
    }

    private fun createSummary(
        startTime: Long = 300_000L
    ): WindowSummary {

        return WindowSummary(
            startTime = startTime,
            endTime = startTime + 300_000L,
            utcOffsetMinutes = 60,
            monitoredMs = 300_000L,
            isComplete = true,
            eventCount = 10,
            invalidEventCount = 0,
            typedCharCount = 30,
            deletionCount = 5,
            replacementCount = 2,
            activeTypingMs = 30_000L,
            typingSpeed = 60.0,
            correctionRatio = 5.0 / 35.0,
            scrollGestureCount = 2,
            scrollActiveMs = 1_000L,
            scrollVariability = 100.0,
            scrollDistancePx = 500L,
            appSwitchCount = 2
        )
    }

    private suspend fun countWindows(): Int {

        return DatabaseCoordinator.withRepository(
            context
        ) { repository ->

            repository.countWindows()
        }
    }

    // DC01: Active session can save a window.
    @Test
    fun activeSessionCanSaveWindow() = runBlocking {

        val session = startMonitoring()

        val result = DatabaseCoordinator.saveWindow(
            context = context,
            summary = createSummary(),
            session = session
        )

        assertEquals(
            WindowWriteResult.SAVED,
            result
        )

        assertEquals(1, countWindows())
    }

    // DC02: Duplicate windows are rejected.
    @Test
    fun duplicateWindowReturnsDuplicate() = runBlocking {

        val session = startMonitoring()

        val summary = createSummary()

        val firstResult =
            DatabaseCoordinator.saveWindow(
                context,
                summary,
                session
            )

        val secondResult =
            DatabaseCoordinator.saveWindow(
                context,
                summary,
                session
            )

        assertEquals(
            WindowWriteResult.SAVED,
            firstResult
        )

        assertEquals(
            WindowWriteResult.DUPLICATE,
            secondResult
        )

        assertEquals(1, countWindows())
    }

    // DC03: Closed session cannot save data.
    @Test
    fun closedSessionCannotSaveWindow() = runBlocking {

        val session = startMonitoring()

        MonitoringGate.close()

        val result = DatabaseCoordinator.saveWindow(
            context,
            createSummary(),
            session
        )

        assertEquals(
            WindowWriteResult.SESSION_REJECTED,
            result
        )

        assertEquals(0, countWindows())
    }

    // DC04: Old session cannot write after monitoring resumes.
    @Test
    fun outdatedSessionCannotSaveWindow() = runBlocking {

        val oldSession = startMonitoring()

        val newSession = startMonitoring()

        val oldResult =
            DatabaseCoordinator.saveWindow(
                context,
                createSummary(),
                oldSession
            )

        val newResult =
            DatabaseCoordinator.saveWindow(
                context,
                createSummary(),
                newSession
            )

        assertEquals(
            WindowWriteResult.SESSION_REJECTED,
            oldResult
        )

        assertEquals(
            WindowWriteResult.SAVED,
            newResult
        )

        assertEquals(1, countWindows())
    }

    // DC05: Privacy operation blocks database writes.
    @Test
    fun privacyOperationBlocksWrites() = runBlocking {

        val session = startMonitoring()

        val operationId = requireNotNull(
            MonitoringGate.beginPrivacyOperation()
        )

        try {

            val result =
                DatabaseCoordinator.saveWindow(
                    context,
                    createSummary(),
                    session
                )

            assertEquals(
                WindowWriteResult.SESSION_REJECTED,
                result
            )

        } finally {

            MonitoringGate.finishPrivacyOperation(
                operationId
            )
        }

        assertEquals(0, countWindows())
    }

    // DC06: Rejected write must not create database.
    @Test
    fun rejectedWriteDoesNotCreateDatabase() = runBlocking {

        val session = startMonitoring()

        MonitoringGate.close()

        val databaseFile = context.getDatabasePath(
            "burnout_detector.db"
        )

        assertFalse(databaseFile.exists())

        val result = DatabaseCoordinator.saveWindow(
            context,
            createSummary(),
            session
        )

        assertEquals(
            WindowWriteResult.SESSION_REJECTED,
            result
        )

        assertFalse(databaseFile.exists())
    }
    private fun createPartialSummary(
        startTime: Long = 300_000L
    ): WindowSummary {

        return createSummary(startTime).copy(
            monitoredMs = 120_000L,
            isComplete = false
        )
    }

    // DC07: Authorized partial window is saved after pause.
    @Test
    fun authorizedPartialWindowSavedAfterPause() = runBlocking {

        val session = startMonitoring()

        val permit = requireNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )

        MonitoringGate.close()

        val result = DatabaseCoordinator.savePausedWindow(
            context = context,
            summary = createPartialSummary(),
            permit = permit
        )

        assertEquals(
            WindowWriteResult.SAVED,
            result
        )

        assertEquals(1, countWindows())

        val storedWindow = DatabaseCoordinator.withRepository(
            context
        ) { repository ->

            repository.getLatestWindow()
        }

        assertNotNull(storedWindow)

        assertFalse(
            requireNotNull(storedWindow).isComplete
        )

        assertEquals(
            120_000L,
            storedWindow.monitoredMs
        )

        assertFalse(MonitoringGate.isAllowed())
    }

    // DC08: A consumed permit cannot save another window.
    @Test
    fun consumedPermitCannotSaveAnotherWindow() = runBlocking {

        val session = startMonitoring()

        val permit = requireNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )

        MonitoringGate.close()

        val firstResult =
            DatabaseCoordinator.savePausedWindow(
                context,
                createPartialSummary(300_000L),
                permit
            )

        val secondResult =
            DatabaseCoordinator.savePausedWindow(
                context,
                createPartialSummary(600_000L),
                permit
            )

        assertEquals(
            WindowWriteResult.SAVED,
            firstResult
        )

        assertEquals(
            WindowWriteResult.SESSION_REJECTED,
            secondResult
        )

        assertEquals(1, countWindows())
    }

    // DC09: Privacy operation rejects an old pause permit.
    @Test
    fun privacyOperationRejectsPausePermit() = runBlocking {

        val session = startMonitoring()

        val permit = requireNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )

        MonitoringGate.close()

        val operationId = requireNotNull(
            MonitoringGate.beginPrivacyOperation()
        )

        try {

            val result =
                DatabaseCoordinator.savePausedWindow(
                    context,
                    createPartialSummary(),
                    permit
                )

            assertEquals(
                WindowWriteResult.SESSION_REJECTED,
                result
            )

            assertFalse(
                context.getDatabasePath(
                    "burnout_detector.db"
                ).exists()
            )

        } finally {

            MonitoringGate.finishPrivacyOperation(
                operationId
            )
        }

        assertEquals(0, countWindows())
    }

    // DC10: Old permit cannot recreate a deleted database.
    @Test
    fun oldPermitCannotRecreateDeletedDatabase() = runBlocking {

        val session = startMonitoring()

        val permit = requireNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )

        val initialResult =
            DatabaseCoordinator.saveWindow(
                context,
                createSummary(300_000L),
                session
            )

        assertEquals(
            WindowWriteResult.SAVED,
            initialResult
        )

        val operationId = requireNotNull(
            MonitoringGate.beginPrivacyOperation()
        )

        try {

            assertTrue(
                DatabaseCoordinator.deleteDatabase(context)
            )

        } finally {

            MonitoringGate.finishPrivacyOperation(
                operationId
            )
        }

        val result =
            DatabaseCoordinator.savePausedWindow(
                context,
                createPartialSummary(600_000L),
                permit
            )

        assertEquals(
            WindowWriteResult.SESSION_REJECTED,
            result
        )

        assertFalse(
            context.getDatabasePath(
                "burnout_detector.db"
            ).exists()
        )
    }

    // DC11: Authorized pause writes respect duplicate protection.
    @Test
    fun pauseWriteRespectsDuplicateProtection() = runBlocking {

        val session = startMonitoring()

        val permit = requireNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )

        val initialResult =
            DatabaseCoordinator.saveWindow(
                context,
                createSummary(),
                session
            )

        assertEquals(
            WindowWriteResult.SAVED,
            initialResult
        )

        MonitoringGate.close()

        val pauseResult =
            DatabaseCoordinator.savePausedWindow(
                context,
                createPartialSummary(),
                permit
            )

        assertEquals(
            WindowWriteResult.DUPLICATE,
            pauseResult
        )

        assertEquals(1, countWindows())

        val storedWindow = DatabaseCoordinator.withRepository(
            context
        ) { repository ->

            repository.getLatestWindow()
        }

        assertTrue(
            requireNotNull(storedWindow).isComplete
        )

        assertEquals(
            300_000L,
            storedWindow.monitoredMs
        )
    }
    // DC12: Database deletion removes SQLite files.
    @Test
    fun deletionRemovesDatabaseFiles() = runBlocking {

        val session = startMonitoring()

        assertEquals(
            WindowWriteResult.SAVED,
            DatabaseCoordinator.saveWindow(
                context,
                createSummary(),
                session
            )
        )

        val databaseFile = context.getDatabasePath(
            BurnoutDatabase.DATABASE_NAME
        )

        assertTrue(databaseFile.exists())

        val operationId = requireNotNull(
            MonitoringGate.beginPrivacyOperation()
        )

        try {

            assertTrue(
                DatabaseCoordinator.deleteDatabase(context)
            )

            val path = databaseFile.absolutePath

            assertFalse(databaseFile.exists())
            assertFalse(File("$path-wal").exists())
            assertFalse(File("$path-shm").exists())
            assertFalse(File("$path-journal").exists())

        } finally {

            MonitoringGate.finishPrivacyOperation(operationId)
        }
    }

    // DC13: Reopened database contains no previous records.
    @Test
    fun reopenedDatabaseIsEmptyAfterDeletion() = runBlocking {

        val session = startMonitoring()

        assertEquals(
            WindowWriteResult.SAVED,
            DatabaseCoordinator.saveWindow(
                context,
                createSummary(),
                session
            )
        )

        val operationId = requireNotNull(
            MonitoringGate.beginPrivacyOperation()
        )

        try {

            assertTrue(
                DatabaseCoordinator.deleteDatabase(context)
            )

        } finally {

            MonitoringGate.finishPrivacyOperation(operationId)
        }

        assertEquals(0, countWindows())

        val fatigueCount = DatabaseCoordinator.withRepository(
            context
        ) { repository ->

            repository.countFatigueReports()
        }

        assertEquals(0, fatigueCount)
        assertFalse(MonitoringGate.isAllowed())
    }

    // DC14: Deletion is rejected while monitoring is active.
    @Test
    fun deletionRejectedDuringActiveMonitoring() = runBlocking {

        startMonitoring()

        var rejected = false

        try {

            DatabaseCoordinator.deleteDatabase(context)

        } catch (exception: IllegalStateException) {

            rejected = true
        }

        assertTrue(rejected)
        assertTrue(MonitoringGate.isAllowed())
    }

    // DC15: Queued write is rejected after session invalidation.
    @Test
    fun queuedWriteRejectedAfterInvalidation() = runBlocking {

        withTimeout(10_000L) {

            val session = startMonitoring()

            val lockAcquired = CompletableDeferred<Unit>()
            val releaseLock = CompletableDeferred<Unit>()

            val blockingOperation = async {

                DatabaseCoordinator.withRepository(
                    context
                ) {

                    lockAcquired.complete(Unit)

                    releaseLock.await()
                }
            }

            try {

                lockAcquired.await()

                val queuedWrite = async(
                    start = CoroutineStart.UNDISPATCHED
                ) {

                    DatabaseCoordinator.saveWindow(
                        context,
                        createSummary(),
                        session
                    )
                }

                assertFalse(queuedWrite.isCompleted)

                MonitoringGate.invalidatePendingWrites()

                releaseLock.complete(Unit)

                blockingOperation.await()

                assertEquals(
                    WindowWriteResult.SESSION_REJECTED,
                    queuedWrite.await()
                )

                assertEquals(0, countWindows())

            } finally {

                releaseLock.complete(Unit)
            }
        }
    }

    // DC16: Deletion waits for an existing database operation.
    @Test
    fun deletionWaitsForExistingOperation() = runBlocking {

        withTimeout(10_000L) {

            val session = startMonitoring()

            assertEquals(
                WindowWriteResult.SAVED,
                DatabaseCoordinator.saveWindow(
                    context,
                    createSummary(),
                    session
                )
            )

            val lockAcquired = CompletableDeferred<Unit>()
            val releaseLock = CompletableDeferred<Unit>()

            val blockingOperation = async {

                DatabaseCoordinator.withRepository(
                    context
                ) { repository ->

                    lockAcquired.complete(Unit)

                    releaseLock.await()

                    repository.countWindows()
                }
            }

            var operationId: Long? = null

            try {

                lockAcquired.await()

                operationId = requireNotNull(
                    MonitoringGate.beginPrivacyOperation()
                )

                val deletion = async(
                    start = CoroutineStart.UNDISPATCHED
                ) {

                    DatabaseCoordinator.deleteDatabase(context)
                }

                assertFalse(deletion.isCompleted)

                releaseLock.complete(Unit)

                assertEquals(1, blockingOperation.await())

                assertTrue(deletion.await())

                assertFalse(
                    context.getDatabasePath(
                        BurnoutDatabase.DATABASE_NAME
                    ).exists()
                )

            } finally {

                releaseLock.complete(Unit)

                operationId?.let {

                    MonitoringGate.finishPrivacyOperation(it)
                }
            }
        }
    }

}