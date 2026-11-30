package com.sunderiya.burnoutdetector

import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

class MonitoringSessionTest {

    @Before
    fun setUp() {
        MonitoringGate.close()
    }

    @After
    fun tearDown() {
        MonitoringGate.close()
    }

    // MS01: Closed gate has no active session.
    @Test
    fun closedGateHasNoActiveSession() {

        assertNull(MonitoringGate.activeSession())
    }

    // MS02: Closing the gate increments generation.
    @Test
    fun closingGateIncrementsGeneration() {

        val previous = MonitoringGate.currentGeneration()

        val current = MonitoringGate.close()

        assertEquals(previous + 1L, current)
        assertEquals(current, MonitoringGate.currentGeneration())
    }

    // MS03: Opening the gate creates an active session.
    @Test
    fun openingGateCreatesActiveSession() {

        val request = MonitoringGate.close()

        assertTrue(MonitoringGate.openIfCurrent(request))
        assertEquals(request, MonitoringGate.activeSession())
    }

    // MS04: Current session is valid.
    @Test
    fun currentSessionIsActive() {

        val session = MonitoringGate.close()

        MonitoringGate.openIfCurrent(session)

        assertTrue(MonitoringGate.isSessionActive(session))
    }

    // MS05: Closing the gate invalidates the session.
    @Test
    fun closingGateInvalidatesSession() {

        val session = MonitoringGate.close()

        MonitoringGate.openIfCurrent(session)
        MonitoringGate.close()

        assertFalse(MonitoringGate.isSessionActive(session))
        assertNull(MonitoringGate.activeSession())
    }

    // MS06: A stale request cannot reopen the gate.
    @Test
    fun staleRequestCannotReopenGate() {

        val oldRequest = MonitoringGate.close()

        MonitoringGate.close()

        assertFalse(MonitoringGate.openIfCurrent(oldRequest))
        assertNull(MonitoringGate.activeSession())
    }

    // MS07: Re-enabling monitoring does not restore old sessions.
    @Test
    fun reopeningDoesNotRestoreOldSession() {

        val oldSession = MonitoringGate.close()

        MonitoringGate.openIfCurrent(oldSession)

        val newSession = MonitoringGate.close()

        MonitoringGate.openIfCurrent(newSession)

        assertFalse(MonitoringGate.isSessionActive(oldSession))
        assertTrue(MonitoringGate.isSessionActive(newSession))
    }

    // MS08: Future session identifiers are rejected.
    @Test
    fun futureSessionIsRejected() {

        val session = MonitoringGate.close()

        MonitoringGate.openIfCurrent(session)

        assertFalse(
            MonitoringGate.isSessionActive(session + 1L)
        )
    }

    // MS09: Current generation is not active when closed.
    @Test
    fun closedGenerationIsNotActive() {

        val generation = MonitoringGate.close()

        assertEquals(
            generation,
            MonitoringGate.currentGeneration()
        )

        assertFalse(
            MonitoringGate.isSessionActive(generation)
        )
    }

    // MS10: Multiple closures invalidate previous requests.
    @Test
    fun multipleClosuresInvalidatePreviousRequests() {

        val first = MonitoringGate.close()
        val second = MonitoringGate.close()
        val third = MonitoringGate.close()

        assertFalse(MonitoringGate.openIfCurrent(first))
        assertFalse(MonitoringGate.openIfCurrent(second))
        assertTrue(MonitoringGate.openIfCurrent(third))

        assertFalse(MonitoringGate.isSessionActive(first))
        assertFalse(MonitoringGate.isSessionActive(second))
        assertTrue(MonitoringGate.isSessionActive(third))

        assertEquals(third, MonitoringGate.activeSession())
    }
}