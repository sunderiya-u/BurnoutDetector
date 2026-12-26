package com.sunderiya.burnoutdetector.export

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sunderiya.burnoutdetector.ConsentPreferences
import com.sunderiya.burnoutdetector.MonitoringGate
import com.sunderiya.burnoutdetector.aggregation.WindowSummary
import com.sunderiya.burnoutdetector.data.DatabaseCoordinator
import com.sunderiya.burnoutdetector.data.local.BurnoutDatabase
import com.sunderiya.burnoutdetector.data.local.entity.FatigueReport
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ResearchExportReaderTest {

    private lateinit var context: Context
    private lateinit var preferences: ConsentPreferences

    @Before
    fun setUp() = runBlocking {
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
    fun tearDown() = runBlocking {
        MonitoringGate.invalidatePendingWrites()
        preferences.clearConsent()

        assertTrue(
            DatabaseCoordinator.deleteDatabase(context)
        )
    }

    private suspend fun seedResearchData() {
        DatabaseCoordinator.withRepository(context) { repository ->

            repository.saveWindow(
                WindowSummary(
                    startTime = 300000L,
                    endTime = 600000L,
                    utcOffsetMinutes = 60,
                    monitoredMs = 300000L,
                    isComplete = true,
                    eventCount = 10,
                    invalidEventCount = 0,
                    typedCharCount = 30,
                    deletionCount = 5,
                    replacementCount = 2,
                    activeTypingMs = 30000L,
                    typingSpeed = 60.0,
                    correctionRatio = 5.0 / 35.0,
                    scrollGestureCount = 2,
                    scrollActiveMs = 1000L,
                    scrollVariability = 100.0,
                    scrollDistancePx = 500L,
                    appSwitchCount = 2
                )
            )

            repository.saveFatigueReport(
                FatigueReport(
                    promptedAt = null,
                    respondedAt = 600000L,
                    utcOffsetMinutes = 60,
                    kssScore = 5
                )
            )
        }
    }

    private suspend fun readCurrent(): ResearchExportSnapshot? {
        return ResearchExportReader.read(
            context,
            MonitoringGate.currentPrivacyGeneration()
        )
    }

    @Test
    fun exportWithoutConsentIsRejected() = runBlocking {
        assertNull(readCurrent())

        assertFalse(
            context.getDatabasePath(
                BurnoutDatabase.DATABASE_NAME
            ).exists()
        )
    }

    @Test
    fun consentAllowsEmptySnapshotWhileMonitoringIsDisabled() =
        runBlocking {

            preferences.saveConsent()

            assertFalse(MonitoringGate.isAllowed())

            val snapshot = requireNotNull(readCurrent())

            assertTrue(snapshot.isEmpty)
        }

    @Test
    fun snapshotContainsBothResearchTables() = runBlocking {
        preferences.saveConsent()
        seedResearchData()

        val snapshot = requireNotNull(readCurrent())

        assertEquals(1, snapshot.interactionWindows.size)
        assertEquals(1, snapshot.fatigueReports.size)

        assertEquals(
            60.0,
            snapshot.interactionWindows.first().typingSpeed!!,
            0.0001
        )

        assertEquals(
            5,
            snapshot.fatigueReports.first().kssScore!!
        )
    }

    @Test
    fun repeatedExportDoesNotModifyStoredRecords() = runBlocking {
        preferences.saveConsent()
        seedResearchData()

        val first = requireNotNull(readCurrent())
        val second = requireNotNull(readCurrent())

        assertEquals(
            first.interactionWindows,
            second.interactionWindows
        )

        assertEquals(
            first.fatigueReports,
            second.fatigueReports
        )
    }

    @Test
    fun withdrawnConsentPreventsExportOfRetainedRecords() =
        runBlocking {

            preferences.saveConsent()
            seedResearchData()

            MonitoringGate.invalidatePendingWrites()
            preferences.clearConsent()

            assertNull(readCurrent())

            DatabaseCoordinator.withRepository(context) { repository ->
                assertEquals(1, repository.countWindows())
                assertEquals(1, repository.countFatigueReports())
            }
        }

    @Test
    fun outdatedAuthorizationCannotRecreateDeletedDatabase() =
        runBlocking {

            preferences.saveConsent()
            seedResearchData()

            val oldGeneration =
                MonitoringGate.currentPrivacyGeneration()

            MonitoringGate.invalidatePendingWrites()

            assertTrue(
                DatabaseCoordinator.deleteDatabase(context)
            )

            assertNull(
                ResearchExportReader.read(
                    context,
                    oldGeneration
                )
            )

            assertFalse(
                context.getDatabasePath(
                    BurnoutDatabase.DATABASE_NAME
                ).exists()
            )
        }

    @Test
    fun activePrivacyOperationBlocksExport() = runBlocking {
        preferences.saveConsent()
        seedResearchData()

        val operationId = requireNotNull(
            MonitoringGate.beginPrivacyOperation()
        )

        try {
            assertNull(readCurrent())
        } finally {
            assertTrue(
                MonitoringGate.finishPrivacyOperation(operationId)
            )
        }
    }
}
