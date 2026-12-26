package com.sunderiya.burnoutdetector.assessment

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sunderiya.burnoutdetector.ConsentPreferences
import com.sunderiya.burnoutdetector.MonitoringGate
import com.sunderiya.burnoutdetector.data.DatabaseCoordinator
import com.sunderiya.burnoutdetector.data.local.BurnoutDatabase
import com.sunderiya.burnoutdetector.lifecycle.MonitoringLifecycleCoordinator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AssessmentStorageTest {

    private lateinit var context: Context
    private lateinit var preferences: ConsentPreferences

    private val slotStart = 1_800_000L
    private val slotEnd = slotStart + 1_800_000L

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

    private fun generation(): Long {
        return MonitoringGate.currentPrivacyGeneration()
    }

    private suspend fun consent(): Long {

        preferences.saveConsent()

        return generation()
    }

    private suspend fun createPrompt(
        privacyGeneration: Long,
        displayedAt: Long = slotStart + 1000L
    ): Long? {

        return AssessmentStorage.createScheduledPrompt(
            context = context,
            privacyGeneration = privacyGeneration,
            displayedAtMs = displayedAt,
            slotStartMs = slotStart,
            slotEndMs = slotEnd
        )
    }

    private fun assertDatabaseAbsent() {

        val path = context.getDatabasePath(
            BurnoutDatabase.DATABASE_NAME
        ).absolutePath

        for (suffix in listOf(
            "", "-wal", "-shm", "-journal"
        )) {
            assertFalse(
                File(path + suffix).exists()
            )
        }
    }

    @Test
    fun rejectsAssessmentWithoutConsent() =
        runBlocking(Dispatchers.Main) {

            assertNull(
                AssessmentStorage.saveSelfAssessment(
                    context,
                    5,
                    generation()
                )
            )

            assertNull(createPrompt(generation()))

            assertNull(
                AssessmentStorage.readReports(
                    context,
                    generation()
                )
            )

            assertDatabaseAbsent()
        }

    @Test
    fun savesSelfAssessmentWhileMonitoringPaused() =
        runBlocking(Dispatchers.Main) {

            val generation = consent()

            assertFalse(MonitoringGate.isAllowed())

            val id = AssessmentStorage.saveSelfAssessment(
                context = context,
                score = 5,
                privacyGeneration = generation,
                respondedAtMs = 1_000_000L
            )

            assertNotNull(id)

            val reports = AssessmentStorage.readReports(
                context,
                generation
            )!!

            assertEquals(1, reports.size)
            assertNull(reports.first().promptedAt)
            assertEquals(5, reports.first().kssScore!!)
            assertEquals(
                1_000_000L,
                reports.first().respondedAt!!
            )
        }

    @Test
    fun rejectsInvalidScore() =
        runBlocking(Dispatchers.Main) {

            val generation = consent()

            try {

                AssessmentStorage.saveSelfAssessment(
                    context,
                    10,
                    generation
                )

                fail("Expected invalid score rejection")

            } catch (_: IllegalArgumentException) {
                // Expected.
            }

            assertTrue(
                AssessmentStorage.readReports(
                    context,
                    generation
                )!!.isEmpty()
            )
        }

    @Test
    fun createsUnansweredScheduledPrompt() =
        runBlocking(Dispatchers.Main) {

            val generation = consent()

            assertNotNull(createPrompt(generation))

            val reports = AssessmentStorage.readReports(
                context,
                generation
            )!!

            assertEquals(1, reports.size)
            assertNotNull(reports.first().promptedAt)
            assertNull(reports.first().respondedAt)
            assertNull(reports.first().kssScore)
        }

    @Test
    fun rejectsDuplicatePromptInSameSlot() =
        runBlocking(Dispatchers.Main) {

            val generation = consent()

            assertNotNull(createPrompt(generation))

            assertNull(
                createPrompt(
                    generation,
                    slotStart + 2000L
                )
            )

            assertEquals(
                1,
                AssessmentStorage.readReports(
                    context,
                    generation
                )!!.size
            )
        }

    @Test
    fun savesPromptResponseOnlyOnce() =
        runBlocking(Dispatchers.Main) {

            val generation = consent()
            val id = createPrompt(generation)!!

            assertTrue(
                AssessmentStorage.savePromptResponse(
                    context = context,
                    promptId = id,
                    score = 7,
                    privacyGeneration = generation,
                    respondedAtMs = slotStart + 2000L
                )
            )

            assertFalse(
                AssessmentStorage.savePromptResponse(
                    context = context,
                    promptId = id,
                    score = 3,
                    privacyGeneration = generation,
                    respondedAtMs = slotStart + 3000L
                )
            )

            val report = AssessmentStorage.readReports(
                context,
                generation
            )!!.single()

            assertEquals(7, report.kssScore!!)

            assertEquals(
                slotStart + 2000L,
                report.respondedAt!!
            )
        }

    @Test
    fun rejectsResponseBeforePromptTime() =
        runBlocking(Dispatchers.Main) {

            val generation = consent()
            val id = createPrompt(generation)!!

            assertFalse(
                AssessmentStorage.savePromptResponse(
                    context = context,
                    promptId = id,
                    score = 5,
                    privacyGeneration = generation,
                    respondedAtMs = slotStart
                )
            )

            val report = AssessmentStorage.readReports(
                context,
                generation
            )!!.single()

            assertNull(report.respondedAt)
            assertNull(report.kssScore)
        }

    @Test
    fun stalePrivacyGenerationRejectsStorage() =
        runBlocking(Dispatchers.Main) {

            val previousGeneration = consent()

            MonitoringGate.invalidatePendingWrites()

            assertNull(
                AssessmentStorage.saveSelfAssessment(
                    context,
                    5,
                    previousGeneration
                )
            )

            assertNull(
                AssessmentStorage.readReports(
                    context,
                    previousGeneration
                )
            )

            assertDatabaseAbsent()
        }

    @Test
    fun reminderOptInRequiresConsent() =
        runBlocking(Dispatchers.Main) {

            try {

                preferences.setAssessmentRemindersEnabled(true)

                fail("Expected consent rejection")

            } catch (_: IllegalStateException) {
                // Expected.
            }

            assertFalse(
                preferences.assessmentRemindersEnabled.first()
            )
        }

    @Test
    fun reminderPreferenceSharedAcrossInstances() =
        runBlocking(Dispatchers.Main) {

            val generation = consent()

            assertFalse(
                preferences.assessmentRemindersEnabled.first()
            )

            preferences.setAssessmentRemindersEnabled(
                true,
                generation
            )

            val anotherInstance = ConsentPreferences(context)

            assertTrue(
                anotherInstance.assessmentRemindersEnabled.first()
            )

            anotherInstance.setAssessmentRemindersEnabled(false)

            assertFalse(
                preferences.assessmentRemindersEnabled.first()
            )
        }

    @Test
    fun withdrawalRetainsReportsAndClearsReminders() =
        runBlocking(Dispatchers.Main) {

            val generation = consent()

            preferences.setAssessmentRemindersEnabled(
                true,
                generation
            )

            assertNotNull(
                AssessmentStorage.saveSelfAssessment(
                    context,
                    5,
                    generation
                )
            )

            assertTrue(
                MonitoringLifecycleCoordinator.withdrawConsent(
                    context
                )
            )

            assertFalse(
                preferences.assessmentRemindersEnabled.first()
            )

            assertNull(
                AssessmentStorage.readReports(
                    context,
                    generation
                )
            )

            val newGeneration = consent()

            assertEquals(
                1,
                AssessmentStorage.readReports(
                    context,
                    newGeneration
                )!!.size
            )
        }

    @Test
    fun deletionClearsReportsAndReminderPreference() =
        runBlocking(Dispatchers.Main) {

            val generation = consent()

            preferences.setAssessmentRemindersEnabled(
                true,
                generation
            )

            assertNotNull(
                AssessmentStorage.saveSelfAssessment(
                    context,
                    5,
                    generation
                )
            )

            assertTrue(
                MonitoringLifecycleCoordinator.deleteData(
                    context
                )
            )

            assertNotNull(
                preferences.consentTimestamp.first()
            )

            assertFalse(
                preferences.assessmentRemindersEnabled.first()
            )

            assertNull(
                AssessmentStorage.saveSelfAssessment(
                    context,
                    5,
                    generation
                )
            )

            assertDatabaseAbsent()

            assertTrue(
                AssessmentStorage.readReports(
                    context,
                    generation()
                )!!.isEmpty()
            )
        }
}
