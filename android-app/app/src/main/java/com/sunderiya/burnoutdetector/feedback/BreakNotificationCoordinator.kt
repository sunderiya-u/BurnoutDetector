package com.sunderiya.burnoutdetector.feedback

import android.content.Context
import androidx.annotation.MainThread
import com.sunderiya.burnoutdetector.ConsentPreferences
import com.sunderiya.burnoutdetector.MonitoringGate
import com.sunderiya.burnoutdetector.analysis.StoredAnalysisReader
import com.sunderiya.burnoutdetector.monitoring.MonitoringRuntimeState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal object BreakNotificationCoordinator {

    private val policy = BreakNotificationPolicy()
    private val dispatchMutex = Mutex()

    @MainThread
    suspend fun onCompleteWindowSaved(
        context: Context,
        session: Long,
        windowEndMs: Long
    ) {

        if (!MonitoringRuntimeState.isActive(session)) {
            return
        }

        dispatchMutex.withLock {

            if (!MonitoringRuntimeState.isActive(session)) {
                return@withLock
            }

            val preferences =
                ConsentPreferences(context.applicationContext)

            val initialSettings =
                preferences.breakNotificationSettings.first()

            if (!initialSettings.consentGranted ||
                !initialSettings.enabled ||
                !BreakNotificationDispatchGate.isAllowed() ||
                !BreakNotificationPublisher.permissionGranted(context)
            ) {
                return@withLock
            }

            val analysis = StoredAnalysisReader.read(
                context,
                session
            ) ?: return@withLock

            if (analysis.latestDetection?.windowEndTimeMs !=
                windowEndMs
            ) {
                return@withLock
            }

            val settings =
                preferences.breakNotificationSettings.first()

            val now = System.currentTimeMillis()

            val decision = policy.evaluate(
                detectionResults = analysis.detectionResults,
                context = policyContext(
                    context,
                    session,
                    settings
                ),
                nowMs = now,
                lastNotification = settings.lastNotification
            )

            if (!decision.shouldNotify) {
                return@withLock
            }

            val triggerEnd =
                decision.triggerWindowEndMs ?: return@withLock

            val record = BreakNotificationRecord(
                sentAtMs = now,
                windowEndMs = triggerEnd
            )

            val reserved = preferences.reserveBreakNotification(
                session = session,
                expectedPrevious = settings.lastNotification,
                record = record
            )

            if (!reserved) {
                return@withLock
            }

            val confirmed =
                preferences.breakNotificationSettings.first()

            if (confirmed.lastNotification != record) {
                return@withLock
            }

            val finalDecision = policy.evaluate(
                detectionResults = analysis.detectionResults,
                context = policyContext(
                    context,
                    session,
                    confirmed
                ),
                nowMs = System.currentTimeMillis(),
                lastNotification = settings.lastNotification
            )

            if (finalDecision.shouldNotify &&
                MonitoringRuntimeState.isActive(session) &&
                BreakNotificationDispatchGate.isAllowed()
            ) {

                BreakNotificationPublisher.publish(
                    context = context,
                    session = session,
                    decision = finalDecision
                )
            }

            Unit
        }
    }

    private fun policyContext(
        context: Context,
        session: Long,
        settings: BreakNotificationSettings
    ): BreakNotificationContext {

        return BreakNotificationContext(
            availability =
                if (MonitoringRuntimeState.isActive(session))
                    MonitoringAvailability.ACTIVE
                else
                    MonitoringAvailability.PAUSED,

            consentGranted = settings.consentGranted,

            notificationsEnabled = settings.enabled &&
                BreakNotificationDispatchGate.isAllowed(),

            permissionGranted =
                BreakNotificationPublisher.permissionGranted(context),

            privacyOperationActive =
                MonitoringGate.isPrivacyOperationActive(),

            isDemo = false
        )
    }
}
