package com.sunderiya.burnoutdetector

import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

class PauseWritePermitTest {

    private var operationId: Long? = null

    @Before
    fun setUp() {
        MonitoringGate.invalidatePendingWrites()
    }

    @After
    fun tearDown() {

        operationId?.let {
            MonitoringGate.finishPrivacyOperation(it)
        }

        MonitoringGate.invalidatePendingWrites()
    }

    private fun startMonitoring(): Long {

        val session = MonitoringGate.close()

        assertTrue(
            MonitoringGate.openIfCurrent(session)
        )

        return session
    }

    // PW01: Active session can obtain a permit.
    @Test
    fun activeSessionCanObtainPermit() {

        val session = startMonitoring()

        assertNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )
    }

    // PW02: Closed session cannot obtain a permit.
    @Test
    fun closedSessionCannotObtainPermit() {

        val session = startMonitoring()

        MonitoringGate.close()

        assertNull(
            MonitoringGate.issuePauseWritePermit(session)
        )
    }

    // PW03: Outdated session cannot obtain a permit.
    @Test
    fun outdatedSessionCannotObtainPermit() {

        val oldSession = startMonitoring()

        startMonitoring()

        assertNull(
            MonitoringGate.issuePauseWritePermit(oldSession)
        )
    }

    // PW04: Normal pause preserves authorization.
    @Test
    fun normalPausePreservesPermit() {

        val session = startMonitoring()

        val permit = requireNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )

        MonitoringGate.close()

        assertTrue(permit.consumeIfValid())
    }

    // PW05: A permit cannot be consumed twice.
    @Test
    fun permitCannotBeReused() {

        val session = startMonitoring()

        val permit = requireNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )

        MonitoringGate.close()

        assertTrue(permit.consumeIfValid())
        assertFalse(permit.consumeIfValid())
    }

    // PW06: Privacy operation invalidates a permit.
    @Test
    fun privacyOperationInvalidatesPermit() {

        val session = startMonitoring()

        val permit = requireNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )

        operationId = MonitoringGate.beginPrivacyOperation()

        assertFalse(permit.consumeIfValid())
    }

    // PW07: Finishing a privacy operation
    // does not restore an old permit.
    @Test
    fun oldPermitRemainsInvalidAfterCompletion() {

        val session = startMonitoring()

        val permit = requireNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )

        operationId = MonitoringGate.beginPrivacyOperation()

        MonitoringGate.finishPrivacyOperation(
            requireNotNull(operationId)
        )

        assertFalse(permit.consumeIfValid())
    }

    // PW08: Explicit invalidation rejects a permit.
    @Test
    fun explicitInvalidationRejectsPermit() {

        val session = startMonitoring()

        val permit = requireNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )

        MonitoringGate.invalidatePendingWrites()

        assertFalse(permit.consumeIfValid())
    }

    // PW09: Cannot issue permits during privacy operations.
    @Test
    fun permitIssuingBlockedDuringPrivacyOperation() {

        val session = startMonitoring()

        operationId = MonitoringGate.beginPrivacyOperation()

        assertNull(
            MonitoringGate.issuePauseWritePermit(session)
        )
    }

    // PW10: Fresh session can obtain a new permit
    // after a privacy operation.
    @Test
    fun freshSessionCanObtainNewPermit() {

        operationId = MonitoringGate.beginPrivacyOperation()

        MonitoringGate.finishPrivacyOperation(
            requireNotNull(operationId)
        )

        val session = startMonitoring()

        val permit = requireNotNull(
            MonitoringGate.issuePauseWritePermit(session)
        )

        MonitoringGate.close()

        assertTrue(permit.consumeIfValid())
    }
}