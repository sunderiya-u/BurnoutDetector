
package com.sunderiya.burnoutdetector

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import com.sunderiya.burnoutdetector.feedback.BreakNotificationRecord
import com.sunderiya.burnoutdetector.feedback.BreakNotificationSettings
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.consentDataStore by
preferencesDataStore(name = "consent_settings")

class ConsentPreferences(context: Context) {

    private val appContext = context.applicationContext

    companion object {

        private val CONSENT_ACCEPTED_AT =
            longPreferencesKey("consent_accepted_at")

        private val MONITORING_ENABLED =
            booleanPreferencesKey("monitoring_enabled")

        private val BREAK_NOTIFICATIONS_ENABLED =
            booleanPreferencesKey("break_notifications_enabled")

        private val LAST_BREAK_NOTIFICATION_AT =
            longPreferencesKey("last_break_notification_at")

        private val LAST_NOTIFIED_WINDOW_END =
            longPreferencesKey("last_notified_window_end")

        private val ASSESSMENT_REMINDERS_ENABLED =
            booleanPreferencesKey("assessment_reminders_enabled")

        private val preferenceMutex = Mutex()
    }

    val consentTimestamp: Flow<Long?> =
        appContext.consentDataStore.data.map { preferences ->
            preferences[CONSENT_ACCEPTED_AT]
        }

    private val savedMonitoringEnabled: Flow<Boolean> =
        appContext.consentDataStore.data.map { preferences ->

            preferences[CONSENT_ACCEPTED_AT] != null &&
                    (preferences[MONITORING_ENABLED] ?: false)
        }

    val monitoringEnabled: Flow<Boolean> =
        combine(
            savedMonitoringEnabled,
            MonitoringGate.allowed
        ) { saved, gateAllowed ->

            saved && gateAllowed
        }


    val breakNotificationSettings: Flow<BreakNotificationSettings> =
        appContext.consentDataStore.data.map { preferences ->

            val hasConsent =
                preferences[CONSENT_ACCEPTED_AT] != null

            BreakNotificationSettings(
                consentGranted = hasConsent,
                enabled = hasConsent &&
                    (preferences[BREAK_NOTIFICATIONS_ENABLED] ?: false),
                lastNotification =
                    readBreakNotificationRecord(preferences)
            )
        }

    suspend fun setBreakNotificationsEnabled(
        enabled: Boolean,
        privacyGeneration: Long =
            MonitoringGate.currentPrivacyGeneration()
    ) {
        preferenceMutex.withLock {

            appContext.consentDataStore.edit { preferences ->

                if (enabled) {
                    check(
                        MonitoringGate.isPrivacyGenerationValid(
                            privacyGeneration
                        )
                    )

                    check(
                        preferences[CONSENT_ACCEPTED_AT] != null
                    )
                }

                preferences[BREAK_NOTIFICATIONS_ENABLED] = enabled
            }
        }
    }

    internal suspend fun reserveBreakNotification(
        session: Long,
        expectedPrevious: BreakNotificationRecord?,
        record: BreakNotificationRecord
    ): Boolean {

        if (!BurnoutAccessibilityService.LIVE_COLLECTION_READY) {
            return false
        }

        return preferenceMutex.withLock {

            var reserved = false

            appContext.consentDataStore.edit { preferences ->

                if (!MonitoringGate.isSessionActive(session) ||
                    preferences[CONSENT_ACCEPTED_AT] == null ||
                    preferences[BREAK_NOTIFICATIONS_ENABLED] != true ||
                    readBreakNotificationRecord(preferences) !=
                        expectedPrevious
                ) {
                    return@edit
                }

                preferences[LAST_BREAK_NOTIFICATION_AT] =
                    record.sentAtMs

                preferences[LAST_NOTIFIED_WINDOW_END] =
                    record.windowEndMs

                reserved = true
            }

            reserved
        }
    }

    internal suspend fun clearBreakNotificationData() {

        preferenceMutex.withLock {

            appContext.consentDataStore.edit { preferences ->

                preferences.remove(BREAK_NOTIFICATIONS_ENABLED)
                preferences.remove(LAST_BREAK_NOTIFICATION_AT)
                preferences.remove(LAST_NOTIFIED_WINDOW_END)
            }
        }
    }

    private fun readBreakNotificationRecord(
        preferences: Preferences
    ): BreakNotificationRecord? {

        val sentAt = preferences[LAST_BREAK_NOTIFICATION_AT]
        val windowEnd = preferences[LAST_NOTIFIED_WINDOW_END]

        if (sentAt == null && windowEnd == null) {
            return null
        }

        check(sentAt != null && windowEnd != null)

        return BreakNotificationRecord(
            sentAtMs = sentAt,
            windowEndMs = windowEnd
        )
    }

    val assessmentRemindersEnabled: Flow<Boolean> =
        appContext.consentDataStore.data.map { preferences ->

            preferences[CONSENT_ACCEPTED_AT] != null &&
                (preferences[ASSESSMENT_REMINDERS_ENABLED] ?: false)
        }

    suspend fun setAssessmentRemindersEnabled(
        enabled: Boolean,
        privacyGeneration: Long =
            MonitoringGate.currentPrivacyGeneration()
    ) {

        preferenceMutex.withLock {

            appContext.consentDataStore.edit { preferences ->

                if (enabled) {

                    check(
                        MonitoringGate.isPrivacyGenerationValid(
                            privacyGeneration
                        )
                    )

                    check(
                        preferences[CONSENT_ACCEPTED_AT] != null
                    )
                }

                preferences[ASSESSMENT_REMINDERS_ENABLED] = enabled
            }
        }
    }

    internal suspend fun clearAssessmentReminderPreference() {

        preferenceMutex.withLock {

            appContext.consentDataStore.edit { preferences ->

                preferences.remove(ASSESSMENT_REMINDERS_ENABLED)
            }
        }
    }

    suspend fun saveConsent() {

        val request = MonitoringGate.beginActivationRequest()
            ?: error("A privacy operation is in progress.")

        preferenceMutex.withLock {

            check(
                MonitoringGate.isActivationRequestValid(request)
            ) {
                "Consent request is no longer valid."
            }

            appContext.consentDataStore.edit { preferences ->

                check(
                    MonitoringGate.isActivationRequestValid(request)
                ) {
                    "Consent request was cancelled."
                }

                preferences[CONSENT_ACCEPTED_AT] =
                    System.currentTimeMillis()

                preferences[MONITORING_ENABLED] = false
            }
        }
    }


    suspend fun setMonitoringEnabled(enabled: Boolean) {

        if (!enabled) {

            MonitoringGate.close()

            preferenceMutex.withLock {

                appContext.consentDataStore.edit { preferences ->

                    preferences[MONITORING_ENABLED] = false
                }
            }

            return
        }

        val request = MonitoringGate.beginActivationRequest()
            ?: error("A privacy operation is in progress.")

        preferenceMutex.withLock {

            check(
                MonitoringGate.isActivationRequestValid(request)
            ) {
                "Monitoring request is no longer valid."
            }

            val updatedPreferences =
                appContext.consentDataStore.edit { preferences ->

                    check(
                        MonitoringGate.isActivationRequestValid(request)
                    ) {
                        "Monitoring request was cancelled."
                    }

                    val hasConsent =
                        preferences[CONSENT_ACCEPTED_AT] != null

                    preferences[MONITORING_ENABLED] = hasConsent
                }

            val hasConsent =
                updatedPreferences[CONSENT_ACCEPTED_AT] != null

            val savedEnabled =
                updatedPreferences[MONITORING_ENABLED] ?: false

            if (
                hasConsent &&
                savedEnabled &&
                MonitoringGate.openIfCurrent(request)
            ) {
                return@withLock
            }

            appContext.consentDataStore.edit { preferences ->

                preferences[MONITORING_ENABLED] = false
            }

            error("Monitoring activation was rejected.")
        }
    }


    suspend fun clearConsent() {

        MonitoringGate.close()

        preferenceMutex.withLock {

            appContext.consentDataStore.edit { preferences ->

                preferences[MONITORING_ENABLED] = false

                preferences.remove(CONSENT_ACCEPTED_AT)
                preferences.remove(ASSESSMENT_REMINDERS_ENABLED)
                preferences.remove(BREAK_NOTIFICATIONS_ENABLED)
                preferences.remove(LAST_BREAK_NOTIFICATION_AT)
                preferences.remove(LAST_NOTIFIED_WINDOW_END)
            }
        }
    }
}
