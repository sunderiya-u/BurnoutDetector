package com.sunderiya.burnoutdetector.lifecycle

import android.content.Context
import androidx.annotation.MainThread
import com.sunderiya.burnoutdetector.ConsentPreferences
import com.sunderiya.burnoutdetector.MonitoringGate
import com.sunderiya.burnoutdetector.data.DatabaseCoordinator
import com.sunderiya.burnoutdetector.feedback.BreakNotificationPublisher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

object MonitoringLifecycleCoordinator {

    private var stopHandler:
            ((MonitoringStopReason) -> Unit)? = null

    @MainThread
    fun registerStopHandler(
        handler: (MonitoringStopReason) -> Unit
    ) {
        stopHandler = handler
    }

    @MainThread
    fun unregisterStopHandler(
        handler: (MonitoringStopReason) -> Unit
    ) {
        if (stopHandler === handler) {
            stopHandler = null
        }
    }

    @MainThread
    fun stopMonitoring(
        reason: MonitoringStopReason
    ) {

        if (reason.preservePartialWindow) {

            try {

                // Finalize authorized windows while
                // the monitoring session is still active.
                stopHandler?.invoke(reason)

            } catch (exception: Exception) {

                MonitoringGate.invalidatePendingWrites()

                stopHandler?.invoke(
                    MonitoringStopReason.ERROR
                )

                throw exception

            } finally {

                MonitoringGate.close()
            }

        } else {

            // Invalidate authorization before discarding.
            MonitoringGate.invalidatePendingWrites()

            stopHandler?.invoke(reason)
        }
    }

    @MainThread
    suspend fun pauseMonitoring(
        context: Context
    ) {

        val preferences =
            ConsentPreferences(context.applicationContext)

        try {

            stopMonitoring(
                MonitoringStopReason.USER_PAUSE
            )

        } finally {

            withContext(NonCancellable) {

                try {
                    BreakNotificationPublisher.cancel(context)
                } finally {
                    preferences.setMonitoringEnabled(false)
                }
            }
        }
    }


    @MainThread
    suspend fun withdrawConsent(
        context: Context
    ): Boolean {

        val operationId =
            MonitoringGate.beginPrivacyOperation()
                ?: return false

        return withContext(NonCancellable) {

            try {

                val preferences =
                    ConsentPreferences(context.applicationContext)

                var failure: Exception? = null

                failure = attemptCleanup(failure) {

                    stopMonitoring(
                        MonitoringStopReason.CONSENT_WITHDRAWN
                    )
                }

                failure = attemptCleanup(failure) {

                    BreakNotificationPublisher.cancel(context)
                }

                failure = attemptCleanup(failure) {

                    preferences.clearConsent()
                }

                failure = attemptCleanup(failure) {

                    DatabaseCoordinator.awaitPendingOperations()
                }

                failure?.let { throw it }

                true

            } finally {

                MonitoringGate.finishPrivacyOperation(
                    operationId
                )
            }
        }
    }



    @MainThread
    suspend fun deleteData(
        context: Context
    ): Boolean {

        val operationId =
            MonitoringGate.beginPrivacyOperation()
                ?: return false

        return withContext(NonCancellable) {

            try {

                val preferences =
                    ConsentPreferences(context.applicationContext)

                var failure: Exception? = null

                failure = attemptCleanup(failure) {

                    stopMonitoring(
                        MonitoringStopReason.DATA_DELETION
                    )
                }

                failure = attemptCleanup(failure) {

                    preferences.setMonitoringEnabled(false)
                }

                failure = attemptCleanup(failure) {

                    BreakNotificationPublisher.cancel(context)
                }

                failure = attemptCleanup(failure) {

                    preferences.clearBreakNotificationData()
                }

                failure = attemptCleanup(failure) {

                    preferences.clearAssessmentReminderPreference()
                }

                failure = attemptCleanup(failure) {

                    check(
                        DatabaseCoordinator.deleteDatabase(
                            context.applicationContext
                        )
                    ) {
                        "Database deletion could not be verified."
                    }
                }

                failure?.let { throw it }

                true

            } finally {

                MonitoringGate.finishPrivacyOperation(
                    operationId
                )
            }
        }
    }


    private suspend fun attemptCleanup(
        previousFailure: Exception?,
        operation: suspend () -> Unit
    ): Exception? {

        return try {

            operation()

            previousFailure

        } catch (exception: Exception) {

            if (previousFailure != null) {

                if (previousFailure !== exception) {
                    previousFailure.addSuppressed(exception)
                }

                previousFailure

            } else {

                exception
            }
        }
    }

}