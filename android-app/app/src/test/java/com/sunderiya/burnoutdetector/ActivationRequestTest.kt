
package com.sunderiya.burnoutdetector

import org.junit.After
import org.junit.Before
import org.junit.Assert.*
import org.junit.Test

class ActivationRequestTest {

    @Before
    fun setUp() {
        MonitoringGate.invalidatePendingWrites()
    }

    @After
    fun tearDown() {
        MonitoringGate.invalidatePendingWrites()
    }

    // AR01
    @Test
    fun activationRequestIsValidInitially() {

        val request =
            MonitoringGate.beginActivationRequest()!!

        assertTrue(
            MonitoringGate.isActivationRequestValid(request)
        )

        assertFalse(MonitoringGate.isAllowed())
    }

    // AR02
    @Test
    fun validRequestCanOpenMonitoring() {

        val request =
            MonitoringGate.beginActivationRequest()!!

        assertTrue(
            MonitoringGate.openIfCurrent(request)
        )

        assertTrue(MonitoringGate.isAllowed())
    }

    // AR03
    @Test
    fun newerRequestInvalidatesOlderRequest() {

        val first =
            MonitoringGate.beginActivationRequest()!!

        val second =
            MonitoringGate.beginActivationRequest()!!

        assertFalse(
            MonitoringGate.isActivationRequestValid(first)
        )

        assertTrue(
            MonitoringGate.isActivationRequestValid(second)
        )

        assertFalse(
            MonitoringGate.openIfCurrent(first)
        )
    }

    // AR04
    @Test
    fun closingGateInvalidatesActivationRequest() {

        val request =
            MonitoringGate.beginActivationRequest()!!

        MonitoringGate.close()

        assertFalse(
            MonitoringGate.isActivationRequestValid(request)
        )

        assertFalse(
            MonitoringGate.openIfCurrent(request)
        )
    }

    // AR05
    @Test
    fun privacyOperationRejectsNewActivationRequest() {

        val operation =
            MonitoringGate.beginPrivacyOperation()!!

        try {

            assertNull(
                MonitoringGate.beginActivationRequest()
            )

            assertFalse(MonitoringGate.isAllowed())

        } finally {

            MonitoringGate.finishPrivacyOperation(operation)
        }
    }

    // AR06
    @Test
    fun privacyOperationInvalidatesExistingRequest() {

        val request =
            MonitoringGate.beginActivationRequest()!!

        val operation =
            MonitoringGate.beginPrivacyOperation()!!

        try {

            assertFalse(
                MonitoringGate.isActivationRequestValid(request)
            )

            assertFalse(
                MonitoringGate.openIfCurrent(request)
            )

        } finally {

            MonitoringGate.finishPrivacyOperation(operation)
        }
    }

    // AR07
    @Test
    fun oldRequestRemainsInvalidAfterPrivacyOperation() {

        val request =
            MonitoringGate.beginActivationRequest()!!

        val operation =
            MonitoringGate.beginPrivacyOperation()!!

        MonitoringGate.finishPrivacyOperation(operation)

        assertFalse(
            MonitoringGate.isActivationRequestValid(request)
        )

        assertFalse(
            MonitoringGate.openIfCurrent(request)
        )

        assertFalse(MonitoringGate.isAllowed())
    }

    // AR08
    @Test
    fun freshRequestCanActivateAfterPrivacyOperation() {

        val operation =
            MonitoringGate.beginPrivacyOperation()!!

        MonitoringGate.finishPrivacyOperation(operation)

        assertFalse(MonitoringGate.isAllowed())

        val request =
            MonitoringGate.beginActivationRequest()!!

        assertTrue(
            MonitoringGate.isActivationRequestValid(request)
        )

        assertTrue(
            MonitoringGate.openIfCurrent(request)
        )

        assertTrue(MonitoringGate.isAllowed())
    }
}
