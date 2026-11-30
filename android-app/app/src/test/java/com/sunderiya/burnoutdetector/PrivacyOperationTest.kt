package com.sunderiya.burnoutdetector

import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

class PrivacyOperationTest {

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

    // PO01: Privacy operation closes monitoring.
    @Test
    fun privacyOperationClosesMonitoring() {

        val session = MonitoringGate.close()
        MonitoringGate.openIfCurrent(session)

        operationId = MonitoringGate.beginPrivacyOperation()

        assertNotNull(operationId)
        assertFalse(MonitoringGate.isAllowed())
        assertTrue(MonitoringGate.isPrivacyOperationActive())
    }

    // PO02: Previous monitoring session becomes invalid.
    @Test
    fun privacyOperationInvalidatesSession() {

        val session = MonitoringGate.close()
        MonitoringGate.openIfCurrent(session)

        operationId = MonitoringGate.beginPrivacyOperation()

        assertFalse(MonitoringGate.isSessionActive(session))
        assertNull(MonitoringGate.activeSession())
    }

    // PO03: Activation is blocked during privacy operations.
    @Test
    fun activationBlockedDuringPrivacyOperation() {

        operationId = MonitoringGate.beginPrivacyOperation()

        val request = MonitoringGate.close()

        assertFalse(MonitoringGate.openIfCurrent(request))
        assertFalse(MonitoringGate.isAllowed())
    }

    // PO04: Two privacy operations cannot run simultaneously.
    @Test
    fun duplicatePrivacyOperationRejected() {

        operationId = MonitoringGate.beginPrivacyOperation()

        assertNotNull(operationId)
        assertNull(MonitoringGate.beginPrivacyOperation())
    }

    // PO05: Incorrect operation ID cannot release the lock.
    @Test
    fun incorrectOperationIdRejected() {

        operationId = MonitoringGate.beginPrivacyOperation()

        val incorrectId = requireNotNull(operationId) + 1L

        assertFalse(
            MonitoringGate.finishPrivacyOperation(incorrectId)
        )

        assertTrue(MonitoringGate.isPrivacyOperationActive())
    }

    // PO06: Correct operation ID releases the lock.
    @Test
    fun correctOperationIdReleasesLock() {

        operationId = MonitoringGate.beginPrivacyOperation()

        assertTrue(
            MonitoringGate.finishPrivacyOperation(
                requireNotNull(operationId)
            )
        )

        assertFalse(MonitoringGate.isPrivacyOperationActive())
    }

    // PO07: Monitoring remains paused after completion.
    @Test
    fun monitoringRemainsPausedAfterCompletion() {

        operationId = MonitoringGate.beginPrivacyOperation()

        MonitoringGate.finishPrivacyOperation(
            requireNotNull(operationId)
        )

        assertFalse(MonitoringGate.isAllowed())
        assertNull(MonitoringGate.activeSession())
    }

    // PO08: Activation requests made during deletion become stale.
    @Test
    fun requestsDuringPrivacyOperationBecomeStale() {

        operationId = MonitoringGate.beginPrivacyOperation()

        val request = MonitoringGate.close()

        MonitoringGate.finishPrivacyOperation(
            requireNotNull(operationId)
        )

        assertFalse(MonitoringGate.openIfCurrent(request))
    }

    // PO09: Fresh activation is possible after completion.
    @Test
    fun freshActivationAllowedAfterCompletion() {

        operationId = MonitoringGate.beginPrivacyOperation()

        MonitoringGate.finishPrivacyOperation(
            requireNotNull(operationId)
        )

        val newRequest = MonitoringGate.close()

        assertTrue(MonitoringGate.openIfCurrent(newRequest))
        assertTrue(MonitoringGate.isAllowed())
    }

    // PO10: Old operation ID cannot release a newer lock.
    @Test
    fun oldOperationCannotReleaseNewLock() {

        operationId = MonitoringGate.beginPrivacyOperation()

        val oldId = requireNotNull(operationId)

        MonitoringGate.finishPrivacyOperation(oldId)

        operationId = MonitoringGate.beginPrivacyOperation()

        assertNotNull(operationId)

        assertFalse(
            MonitoringGate.finishPrivacyOperation(oldId)
        )

        assertTrue(MonitoringGate.isPrivacyOperationActive())
    }
}