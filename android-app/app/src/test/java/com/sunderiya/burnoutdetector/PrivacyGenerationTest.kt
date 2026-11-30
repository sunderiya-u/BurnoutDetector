package com.sunderiya.burnoutdetector

import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

class PrivacyGenerationTest {

    private var operationId: Long? = null

    @Before
    fun setUp() {
        MonitoringGate.close()
    }

    @After
    fun tearDown() {

        operationId?.let {
            MonitoringGate.finishPrivacyOperation(it)
        }

        MonitoringGate.close()
    }

    // PG01: Current privacy generation is valid.
    @Test
    fun currentPrivacyGenerationIsValid() {

        val generation =
            MonitoringGate.currentPrivacyGeneration()

        assertTrue(
            MonitoringGate.isPrivacyGenerationValid(
                generation
            )
        )
    }

    // PG02: Normal pause preserves privacy generation.
    @Test
    fun normalPausePreservesPrivacyGeneration() {

        val generation =
            MonitoringGate.currentPrivacyGeneration()

        MonitoringGate.close()

        assertEquals(
            generation,
            MonitoringGate.currentPrivacyGeneration()
        )

        assertTrue(
            MonitoringGate.isPrivacyGenerationValid(
                generation
            )
        )
    }

    // PG03: Privacy operation invalidates old generation.
    @Test
    fun privacyOperationInvalidatesOldGeneration() {

        val generation =
            MonitoringGate.currentPrivacyGeneration()

        operationId =
            MonitoringGate.beginPrivacyOperation()

        assertFalse(
            MonitoringGate.isPrivacyGenerationValid(
                generation
            )
        )
    }

    // PG04: Writes are blocked during privacy operations.
    @Test
    fun currentGenerationRejectedDuringPrivacyOperation() {

        operationId =
            MonitoringGate.beginPrivacyOperation()

        val generation =
            MonitoringGate.currentPrivacyGeneration()

        assertFalse(
            MonitoringGate.isPrivacyGenerationValid(
                generation
            )
        )
    }

    // PG05: Completing deletion does not restore old permission.
    @Test
    fun oldGenerationRemainsInvalidAfterCompletion() {

        val generation =
            MonitoringGate.currentPrivacyGeneration()

        operationId =
            MonitoringGate.beginPrivacyOperation()

        MonitoringGate.finishPrivacyOperation(
            requireNotNull(operationId)
        )

        assertFalse(
            MonitoringGate.isPrivacyGenerationValid(
                generation
            )
        )
    }

    // PG06: New generation is valid after completion.
    @Test
    fun newGenerationValidAfterCompletion() {

        operationId =
            MonitoringGate.beginPrivacyOperation()

        MonitoringGate.finishPrivacyOperation(
            requireNotNull(operationId)
        )

        val generation =
            MonitoringGate.currentPrivacyGeneration()

        assertTrue(
            MonitoringGate.isPrivacyGenerationValid(
                generation
            )
        )
    }

    // PG07: Explicit invalidation rejects old writes.
    @Test
    fun explicitInvalidationRejectsOldWrites() {

        val generation =
            MonitoringGate.currentPrivacyGeneration()

        MonitoringGate.invalidatePendingWrites()

        assertFalse(
            MonitoringGate.isPrivacyGenerationValid(
                generation
            )
        )
    }

    // PG08: Explicit invalidation closes monitoring.
    @Test
    fun explicitInvalidationClosesMonitoring() {

        val session = MonitoringGate.close()

        MonitoringGate.openIfCurrent(session)

        MonitoringGate.invalidatePendingWrites()

        assertFalse(MonitoringGate.isAllowed())

        assertFalse(
            MonitoringGate.isSessionActive(session)
        )
    }
}