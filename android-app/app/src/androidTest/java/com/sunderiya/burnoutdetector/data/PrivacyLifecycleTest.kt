
package com.sunderiya.burnoutdetector.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sunderiya.burnoutdetector.ConsentPreferences
import com.sunderiya.burnoutdetector.MonitoringGate
import com.sunderiya.burnoutdetector.aggregation.WindowSummary
import com.sunderiya.burnoutdetector.data.local.BurnoutDatabase
import com.sunderiya.burnoutdetector.data.local.entity.FatigueReport
import com.sunderiya.burnoutdetector.lifecycle.MonitoringLifecycleCoordinator
import com.sunderiya.burnoutdetector.lifecycle.MonitoringStopReason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PrivacyLifecycleTest {

    private lateinit var context: Context
    private lateinit var preferences: ConsentPreferences

    private val lifecycle = MonitoringLifecycleCoordinator

    @Before
    fun setUp() = runBlocking(Dispatchers.Main) {

        context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext
            .applicationContext

        preferences = ConsentPreferences(context)

        MonitoringGate.invalidatePendingWrites()

        preferences.clearConsent()

        assertTrue(
            DatabaseCoordinator.deleteDatabase(context)
        )
    }

    @After
    fun tearDown() = runBlocking(Dispatchers.Main) {

        MonitoringGate.invalidatePendingWrites()

        try {

            preferences.clearConsent()

        } finally {

            assertTrue(
                DatabaseCoordinator.deleteDatabase(context)
            )
        }
    }

    // -----------------------------------------
    // Helper methods
    // -----------------------------------------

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

    private suspend fun activate() {

        preferences.saveConsent()

        preferences.setMonitoringEnabled(true)

        assertTrue(MonitoringGate.isAllowed())
    }

    private suspend fun seedRecords() {

        activate()

        assertEquals(
            WindowWriteResult.SAVED,
            DatabaseCoordinator.saveWindow(
                context = context,
                summary = createSummary(),
                session = requireNotNull(
                    MonitoringGate.activeSession()
                )
            )
        )

        DatabaseCoordinator.withRepository(
            context
        ) { repository ->

            repository.saveFatigueReport(
                FatigueReport(
                    promptedAt = null,
                    respondedAt = 600_000L,
                    utcOffsetMinutes = 60,
                    kssScore = 5
                )
            )

            assertEquals(
                1,
                repository.countFatigueReports()
            )
        }
    }

    private suspend fun assertPaused() {

        assertFalse(
            MonitoringGate.isAllowed()
        )

        assertFalse(
            preferences.monitoringEnabled.first()
        )

        assertFalse(
            MonitoringGate.isPrivacyOperationActive()
        )
    }

    private fun assertDatabaseAbsent() {

        val path = context.getDatabasePath(
            BurnoutDatabase.DATABASE_NAME
        ).absolutePath

        listOf(
            "",
            "-wal",
            "-shm",
            "-journal"
        ).forEach { suffix ->

            assertFalse(
                "Database file remains: $suffix",
                File(path + suffix).exists()
            )
        }
    }

    private suspend fun expectRejected(
        operation: suspend () -> Unit
    ) {

        try {

            operation()

            fail("Expected IllegalStateException")

        } catch (expected: IllegalStateException) {

            // Expected rejection.
        }
    }

    // -----------------------------------------
    // PL01: Activation without consent
    // -----------------------------------------

    @Test
    fun activationWithoutConsentRejected() =
        runBlocking(Dispatchers.Main) {

            expectRejected {

                preferences.setMonitoringEnabled(true)
            }

            assertNull(
                preferences.consentTimestamp.first()
            )

            assertPaused()
        }

    // -----------------------------------------
    // PL02: Activation with consent
    // -----------------------------------------

    @Test
    fun activationWithConsentAllowed() =
        runBlocking(Dispatchers.Main) {

            activate()

            assertNotNull(
                preferences.consentTimestamp.first()
            )

            assertTrue(
                preferences.monitoringEnabled.first()
            )
        }

    // -----------------------------------------
    // PL03: Pause retains consent and records
    // -----------------------------------------

    @Test
    fun pauseRetainsConsentAndRecords() =
        runBlocking(Dispatchers.Main) {

            seedRecords()

            val consent =
                preferences.consentTimestamp.first()

            lifecycle.pauseMonitoring(context)

            assertPaused()

            assertEquals(
                consent,
                preferences.consentTimestamp.first()
            )

            assertEquals(1, countWindows())
        }

    // -----------------------------------------
    // PL04: Withdrawal clears consent
    // -----------------------------------------

    @Test
    fun withdrawalClearsConsent() =
        runBlocking(Dispatchers.Main) {

            activate()

            assertTrue(
                lifecycle.withdrawConsent(context)
            )

            assertNull(
                preferences.consentTimestamp.first()
            )

            assertPaused()
        }

    // -----------------------------------------
    // PL05: Withdrawal retains existing records
    // -----------------------------------------

    @Test
    fun withdrawalRetainsRecords() =
        runBlocking(Dispatchers.Main) {

            seedRecords()

            assertTrue(
                lifecycle.withdrawConsent(context)
            )

            assertPaused()

            assertNull(
                preferences.consentTimestamp.first()
            )

            assertEquals(1, countWindows())

            DatabaseCoordinator.withRepository(
                context
            ) { repository ->

                assertEquals(
                    1,
                    repository.countFatigueReports()
                )
            }
        }

    // -----------------------------------------
    // PL06: Deletion removes both tables
    // and database files
    // -----------------------------------------

    @Test
    fun deletionRemovesBothTablesAndFiles() =
        runBlocking(Dispatchers.Main) {

            seedRecords()

            assertTrue(
                lifecycle.deleteData(context)
            )

            assertDatabaseAbsent()

            assertPaused()

            DatabaseCoordinator.withRepository(
                context
            ) { repository ->

                assertEquals(
                    0,
                    repository.countWindows()
                )

                assertEquals(
                    0,
                    repository.countFatigueReports()
                )
            }
        }

    // -----------------------------------------
    // PL07: Deletion retains consent
    // -----------------------------------------

    @Test
    fun deletionRetainsConsent() =
        runBlocking(Dispatchers.Main) {

            seedRecords()

            val consent =
                preferences.consentTimestamp.first()

            assertTrue(
                lifecycle.deleteData(context)
            )

            assertEquals(
                consent,
                preferences.consentTimestamp.first()
            )

            assertPaused()

            assertDatabaseAbsent()
        }

    // -----------------------------------------
    // PL08: Deletion after withdrawal
    // -----------------------------------------

    @Test
    fun deletionAfterWithdrawalSucceeds() =
        runBlocking(Dispatchers.Main) {

            seedRecords()

            assertTrue(
                lifecycle.withdrawConsent(context)
            )

            assertTrue(
                lifecycle.deleteData(context)
            )

            assertNull(
                preferences.consentTimestamp.first()
            )

            assertPaused()

            assertDatabaseAbsent()
        }

    // -----------------------------------------
    // PL09: Activation during privacy operation
    // -----------------------------------------

    @Test
    fun activationDuringPrivacyOperationRejected() =
        runBlocking(Dispatchers.Main) {

            preferences.saveConsent()

            val id = requireNotNull(
                MonitoringGate.beginPrivacyOperation()
            )

            try {

                expectRejected {

                    preferences.setMonitoringEnabled(true)
                }

                assertFalse(
                    MonitoringGate.isAllowed()
                )

            } finally {

                MonitoringGate.finishPrivacyOperation(id)
            }

            assertPaused()
        }

    // -----------------------------------------
    // PL10: Consent during privacy operation
    // -----------------------------------------

    @Test
    fun consentDuringPrivacyOperationRejected() =
        runBlocking(Dispatchers.Main) {

            val id = requireNotNull(
                MonitoringGate.beginPrivacyOperation()
            )

            try {

                expectRejected {

                    preferences.saveConsent()
                }

                assertNull(
                    preferences.consentTimestamp.first()
                )

            } finally {

                MonitoringGate.finishPrivacyOperation(id)
            }

            assertPaused()
        }

    // -----------------------------------------
    // PL11: Withdrawal continues after
    // stop-handler failure
    // -----------------------------------------

    @Test
    fun withdrawalContinuesAfterStopFailure() =
        runBlocking(Dispatchers.Main) {

            seedRecords()

            val handler: (MonitoringStopReason) -> Unit = {

                error("Synthetic stop failure")
            }

            lifecycle.registerStopHandler(handler)

            try {

                expectRejected {

                    lifecycle.withdrawConsent(context)
                }

                assertNull(
                    preferences.consentTimestamp.first()
                )

                assertPaused()

                assertEquals(1, countWindows())

            } finally {

                lifecycle.unregisterStopHandler(handler)
            }
        }

    // -----------------------------------------
    // PL12: Deletion continues after
    // stop-handler failure
    // -----------------------------------------

    @Test
    fun deletionContinuesAfterStopFailure() =
        runBlocking(Dispatchers.Main) {

            seedRecords()

            val handler: (MonitoringStopReason) -> Unit = {

                error("Synthetic stop failure")
            }

            lifecycle.registerStopHandler(handler)

            try {

                expectRejected {

                    lifecycle.deleteData(context)
                }

                assertDatabaseAbsent()

                assertPaused()

                assertNotNull(
                    preferences.consentTimestamp.first()
                )

            } finally {

                lifecycle.unregisterStopHandler(handler)
            }
        }
}
