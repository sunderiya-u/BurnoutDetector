
package com.sunderiya.burnoutdetector

import android.content.Context
import androidx.annotation.MainThread
import com.sunderiya.burnoutdetector.lifecycle.MonitoringLifecycleCoordinator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class MonitoringUiAction(val description: String) {

    ACCEPT_CONSENT("Saving consent..."),

    ENABLE_MONITORING("Enabling monitoring..."),

    PAUSE_MONITORING("Pausing monitoring..."),

    WITHDRAW_CONSENT("Withdrawing consent..."),

    DELETE_DATA("Deleting stored data...")
}

data class MonitoringUiState(

    val action: MonitoringUiAction? = null,

    val errorMessage: String? = null,

    val successMessage: String? = null,

    val recoveryAction: MonitoringUiAction? = null

) {

    val isBusy: Boolean
        get() = action != null
}

object MonitoringUiController {

    private val _state =
        MutableStateFlow(MonitoringUiState())

    val state = _state.asStateFlow()

    @MainThread
    fun execute(
        context: Context,
        action: MonitoringUiAction
    ) {

        val currentState = _state.value

        if (currentState.isBusy) return

        if (MonitoringGate.isPrivacyOperationActive()) {
            return
        }

        val recoveryAction = currentState.recoveryAction

        if (
            recoveryAction != null &&
            action != recoveryAction
        ) {
            return
        }

        val appContext = context.applicationContext

        _state.value = currentState.copy(
            action = action,
            errorMessage = null,
            successMessage = null
        )

        ApplicationScope.scope.launch(
            start = CoroutineStart.UNDISPATCHED
        ) {

            try {

                val preferences =
                    ConsentPreferences(appContext)

                val successMessage = when (action) {

                    MonitoringUiAction.ACCEPT_CONSENT -> {

                        preferences.saveConsent()

                        "Consent saved."
                    }

                    MonitoringUiAction.ENABLE_MONITORING -> {

                        preferences.setMonitoringEnabled(true)

                        "Monitoring requested."
                    }

                    MonitoringUiAction.PAUSE_MONITORING -> {

                        MonitoringLifecycleCoordinator
                            .pauseMonitoring(appContext)

                        "Monitoring paused."
                    }

                    MonitoringUiAction.WITHDRAW_CONSENT -> {

                        check(
                            MonitoringLifecycleCoordinator
                                .withdrawConsent(appContext)
                        ) {
                            "Consent withdrawal was rejected."
                        }

                        "Consent withdrawn. Previously stored " +
                                "data has been retained."
                    }

                    MonitoringUiAction.DELETE_DATA -> {

                        check(
                            MonitoringLifecycleCoordinator
                                .deleteData(appContext)
                        ) {
                            "Data deletion was rejected."
                        }

                        "Stored research data deleted. " +
                                "Monitoring remains paused."
                    }
                }

                _state.value = MonitoringUiState(
                    successMessage = successMessage
                )

            } catch (exception: CancellationException) {

                handleFailure(action)

                throw exception

            } catch (exception: Exception) {

                handleFailure(action)

            } finally {

                _state.value = _state.value.copy(
                    action = null
                )
            }
        }
    }

    private fun handleFailure(
        action: MonitoringUiAction
    ) {

        MonitoringGate.invalidatePendingWrites()

        val requiresRecovery = when (action) {

            MonitoringUiAction.PAUSE_MONITORING,
            MonitoringUiAction.WITHDRAW_CONSENT,
            MonitoringUiAction.DELETE_DATA -> true

            else -> false
        }

        val message = when (action) {

            MonitoringUiAction.ACCEPT_CONSENT ->
                "Could not confirm that consent was saved."

            MonitoringUiAction.ENABLE_MONITORING ->
                "Could not enable monitoring."

            MonitoringUiAction.PAUSE_MONITORING ->
                "Could not complete the pause operation."

            MonitoringUiAction.WITHDRAW_CONSENT ->
                "Could not complete consent withdrawal."

            MonitoringUiAction.DELETE_DATA ->
                "Could not confirm complete data deletion."
        }

        _state.value = MonitoringUiState(

            errorMessage =
                "$message Monitoring remains disabled. " +
                        "Please try again.",

            recoveryAction =
                if (requiresRecovery) action else null
        )
    }

    @MainThread
    fun dismissMessages() {

        _state.value = _state.value.copy(
            errorMessage = null,
            successMessage = null
        )
    }
}
