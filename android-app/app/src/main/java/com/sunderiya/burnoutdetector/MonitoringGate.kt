package com.sunderiya.burnoutdetector

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object MonitoringGate {

    private val _allowed = MutableStateFlow(false)

    val allowed = _allowed.asStateFlow()

    private val _privacyOperationActive =
        MutableStateFlow(false)

    val privacyOperationActive =
        _privacyOperationActive.asStateFlow()

    private var generation = 0L

    private var privacyOperationId = 0L

    // Changes when previously authorized data
    // must no longer be persisted.
    private var privacyGeneration = 0L

    fun isAllowed(): Boolean {
        return _allowed.value
    }

    @Synchronized
    fun close(): Long {

        generation++

        _allowed.value = false

        return generation
    }

    @Synchronized
    fun openIfCurrent(request: Long): Boolean {

        if (_privacyOperationActive.value) {
            return false
        }

        if (request != generation) {
            return false
        }

        _allowed.value = true

        return true
    }

    @Synchronized
    fun currentGeneration(): Long {
        return generation
    }

    @Synchronized
    fun beginActivationRequest(): Long? {

        if (_privacyOperationActive.value) {
            return null
        }

        generation++

        _allowed.value = false

        return generation
    }

    @Synchronized
    fun isActivationRequestValid(
        request: Long
    ): Boolean {

        return !_privacyOperationActive.value &&
                request == generation
    }


    @Synchronized
    fun activeSession(): Long? {

        return if (
            _allowed.value &&
            !_privacyOperationActive.value
        ) {
            generation
        } else {
            null
        }
    }

    @Synchronized
    fun isSessionActive(session: Long): Boolean {

        return _allowed.value &&
                !_privacyOperationActive.value &&
                session == generation
    }

    fun isPrivacyOperationActive(): Boolean {

        return _privacyOperationActive.value
    }

    // NEW: Return the current privacy generation.
    @Synchronized
    fun currentPrivacyGeneration(): Long {

        return privacyGeneration
    }

    // NEW: Check whether a privacy generation
    // has remained valid.
    @Synchronized
    fun isPrivacyGenerationValid(
        expectedGeneration: Long
    ): Boolean {

        return !_privacyOperationActive.value &&
                expectedGeneration == privacyGeneration
    }

    // NEW: Explicitly invalidate pending
    // privacy-sensitive writes.
    @Synchronized
    fun invalidatePendingWrites() {

        privacyGeneration++

        generation++

        _allowed.value = false
    }

    @Synchronized
    fun beginPrivacyOperation(): Long? {

        if (_privacyOperationActive.value) {
            return null
        }

        generation++

        // Invalidate previously authorized writes.
        privacyGeneration++

        _allowed.value = false

        privacyOperationId++

        _privacyOperationActive.value = true

        return privacyOperationId
    }

    @Synchronized
    fun finishPrivacyOperation(
        operationId: Long
    ): Boolean {

        if (!_privacyOperationActive.value) {
            return false
        }

        if (operationId != privacyOperationId) {
            return false
        }

        generation++

        _allowed.value = false

        _privacyOperationActive.value = false

        return true
    }
    class PauseWritePermit private constructor(
        private val authorizedPrivacyGeneration: Long
    ) {

        private var consumed = false

        companion object {

            internal fun issue(
                session: Long
            ): PauseWritePermit? {

                return synchronized(MonitoringGate) {

                    if (!MonitoringGate.isSessionActive(session)) {

                        null

                    } else {

                        PauseWritePermit(
                            MonitoringGate.currentPrivacyGeneration()
                        )
                    }
                }
            }
        }

        internal fun consumeIfValid(): Boolean {

            return synchronized(MonitoringGate) {

                if (consumed) {

                    false

                } else {

                    consumed = true

                    MonitoringGate.isPrivacyGenerationValid(
                        authorizedPrivacyGeneration
                    )
                }
            }
        }
    }

    @Synchronized
    internal fun issuePauseWritePermit(
        session: Long
    ): PauseWritePermit? {

        return PauseWritePermit.issue(session)
    }
}