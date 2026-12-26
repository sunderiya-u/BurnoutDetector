package com.sunderiya.burnoutdetector.feedback

import org.junit.Assert.*
import org.junit.Test

class BreakNotificationDispatchGateTest {

    @Test
    fun optOutImmediatelySuppressesDispatch() {
        try {
            BreakNotificationDispatchGate.allowAfterOptIn()
            assertTrue(BreakNotificationDispatchGate.isAllowed())

            BreakNotificationDispatchGate.suppress()
            assertFalse(BreakNotificationDispatchGate.isAllowed())

            BreakNotificationDispatchGate.allowAfterOptIn()
            assertTrue(BreakNotificationDispatchGate.isAllowed())

        } finally {
            BreakNotificationDispatchGate.allowAfterOptIn()
        }
    }
}
