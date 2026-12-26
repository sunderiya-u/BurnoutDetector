
package com.sunderiya.burnoutdetector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sunderiya.burnoutdetector.feedback.FeedbackDashboard
import com.sunderiya.burnoutdetector.assessment.AssessmentCard
import com.sunderiya.burnoutdetector.export.ResearchExportCard
import com.sunderiya.burnoutdetector.ui.theme.BurnoutDetectorTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        val consentPreferences =
            ConsentPreferences(applicationContext)

        setContent {

            BurnoutDetectorTheme {

                ConsentApp(consentPreferences)
            }
        }
    }
}

@Composable
fun ConsentApp(
    consentPreferences: ConsentPreferences
) {

    val context = LocalContext.current.applicationContext

    val uiState by
    MonitoringUiController.state.collectAsState()

    val privacyOperationActive by
    MonitoringGate.privacyOperationActive.collectAsState()

    var consentTimestamp by remember {
        mutableStateOf<Long?>(null)
    }

    var monitoringEnabled by remember {
        mutableStateOf(false)
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var storageReadError by remember {
        mutableStateOf(false)
    }

    var retryCount by remember {
        mutableStateOf(0)
    }

    var showWithdrawDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showDeleteDialog by rememberSaveable {
        mutableStateOf(false)
    }

    val isBusy =
        uiState.isBusy || privacyOperationActive

    val requiresRecovery =
        uiState.recoveryAction != null

    val controlsEnabled =
        !isBusy && !requiresRecovery

    LaunchedEffect(consentPreferences, retryCount) {

        isLoading = true

        storageReadError = false

        combine(

            consentPreferences.consentTimestamp,

            consentPreferences.monitoringEnabled

        ) { timestamp, enabled ->

            Pair(timestamp, enabled)

        }.catch { exception ->

            if (exception is CancellationException) {
                throw exception
            }

            MonitoringGate.invalidatePendingWrites()

            monitoringEnabled = false

            storageReadError = true

            isLoading = false

        }.collect { (timestamp, enabled) ->

            consentTimestamp = timestamp

            monitoringEnabled = enabled

            isLoading = false
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize()
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),

            verticalArrangement =
                Arrangement.spacedBy(16.dp)
        ) {

            Text(
                text = "Burnout Detector",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Mental fatigue research prototype",
                style = MaterialTheme.typography.bodyMedium
            )

            if (isBusy) {

                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = uiState.action?.description
                        ?: "Privacy operation in progress..."
                )
            }

            if (requiresRecovery) {

                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(12.dp)
                    ) {

                        Text(
                            text = "Action requires attention",
                            style =
                                MaterialTheme.typography.titleMedium
                        )

                        Text(
                            "A previous operation could not be " +
                                    "completed. Monitoring remains " +
                                    "disabled until you retry."
                        )

                        Button(
                            enabled = !isBusy,

                            onClick = {

                                uiState.recoveryAction?.let { action ->

                                    MonitoringUiController.execute(
                                        context,
                                        action
                                    )
                                }
                            }
                        ) {

                            Text("Retry previous operation")
                        }
                    }
                }
            }

            when {

                storageReadError -> {

                    StorageErrorScreen(

                        enabled = controlsEnabled,

                        onRetry = {
                            retryCount++
                        },

                        onDelete = {
                            showDeleteDialog = true
                        },

                        onWithdraw = {
                            showWithdrawDialog = true
                        }
                    )
                }

                isLoading -> {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),

                        contentAlignment = Alignment.Center
                    ) {

                        CircularProgressIndicator()
                    }
                }

                consentTimestamp != null -> {

                    HomeScreen(

                        monitoringEnabled = monitoringEnabled,

                        controlsEnabled = controlsEnabled,

                        onToggleMonitoring = {

                            val action =

                                if (monitoringEnabled) {

                                    MonitoringUiAction
                                        .PAUSE_MONITORING

                                } else {

                                    MonitoringUiAction
                                        .ENABLE_MONITORING
                                }

                            MonitoringUiController.execute(
                                context,
                                action
                            )
                        },

                        onWithdraw = {
                            showWithdrawDialog = true
                        },

                        onDelete = {
                            showDeleteDialog = true
                        }
                    )
                }

                else -> {

                    ConsentScreen(

                        controlsEnabled = controlsEnabled,

                        onAccept = {

                            MonitoringUiController.execute(
                                context,
                                MonitoringUiAction.ACCEPT_CONSENT
                            )
                        },

                        onDelete = {
                            showDeleteDialog = true
                        }
                    )
                }
            }
        }
    }

    // Consent withdrawal confirmation.

    if (showWithdrawDialog) {

        AlertDialog(

            onDismissRequest = {
                showWithdrawDialog = false
            },

            title = {
                Text("Withdraw consent?")
            },

            text = {

                Text(
                    "Monitoring will stop immediately. " +
                            "Unfinished measurements will be " +
                            "discarded and your saved consent " +
                            "will be removed.\n\n" +
                            "Previously stored research data " +
                            "will remain on this device. " +
                            "You can delete it separately."
                )
            },

            confirmButton = {

                TextButton(

                    enabled = controlsEnabled,

                    onClick = {

                        showWithdrawDialog = false

                        MonitoringUiController.execute(
                            context,
                            MonitoringUiAction.WITHDRAW_CONSENT
                        )
                    }
                ) {

                    Text("Withdraw")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showWithdrawDialog = false
                    }
                ) {

                    Text("Cancel")
                }
            }
        )
    }

    // Data deletion confirmation.

    if (showDeleteDialog) {

        AlertDialog(

            onDismissRequest = {
                showDeleteDialog = false
            },

            title = {
                Text("Delete stored data?")
            },

            text = {

                Text(
                    "This will stop monitoring and delete " +
                            "all locally stored interaction " +
                            "summaries and fatigue reports.\n\n" +
                            "Unfinished measurements will be " +
                            "discarded. Your consent preference " +
                            "will not be removed.\n\n" +
                            "This action cannot be undone " +
                            "through the application."
                )
            },

            confirmButton = {

                TextButton(

                    enabled = controlsEnabled,

                    onClick = {

                        showDeleteDialog = false

                        MonitoringUiController.execute(
                            context,
                            MonitoringUiAction.DELETE_DATA
                        )
                    }
                ) {

                    Text(
                        text = "Delete data",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showDeleteDialog = false
                    }
                ) {

                    Text("Cancel")
                }
            }
        )
    }

    // Operation feedback.

    val message =
        uiState.errorMessage ?: uiState.successMessage

    if (message != null) {

        AlertDialog(

            onDismissRequest = {
                MonitoringUiController.dismissMessages()
            },

            title = {

                Text(
                    if (uiState.errorMessage != null)
                        "Operation unsuccessful"
                    else
                        "Operation completed"
                )
            },

            text = {
                Text(message)
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        MonitoringUiController.dismissMessages()
                    }
                ) {

                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun HomeScreen(

    monitoringEnabled: Boolean,

    controlsEnabled: Boolean,

    onToggleMonitoring: () -> Unit,

    onWithdraw: () -> Unit,

    onDelete: () -> Unit

) {

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(20.dp),

            verticalArrangement =
                Arrangement.spacedBy(16.dp)
        ) {

            Text(
                text = "Monitoring status",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text =
                    if (monitoringEnabled)
                        "Monitoring requested"
                    else
                        "Monitoring paused",

                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                text =
                    if (monitoringEnabled) {

                        "Monitoring has been requested. " +
                                "This does not confirm that " +
                                "interaction collection is active."

                    } else {

                        "Monitoring is currently disabled."
                    }
            )

            Button(

                modifier = Modifier.fillMaxWidth(),

                enabled = controlsEnabled,

                onClick = onToggleMonitoring

            ) {

                Text(
                    if (monitoringEnabled)
                        "Pause monitoring"
                    else
                        "Enable monitoring"
                )
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(

            modifier = Modifier.padding(20.dp),

            verticalArrangement =
                Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = "Privacy and data",
                style = MaterialTheme.typography.titleLarge
            )

            Text("Consent granted")

            HorizontalDivider()

            Text(
                "Withdrawing consent stops monitoring " +
                        "but retains previously stored data."
            )

            OutlinedButton(

                modifier = Modifier.fillMaxWidth(),

                enabled = controlsEnabled,

                onClick = onWithdraw

            ) {

                Text("Withdraw consent")
            }

            HorizontalDivider()

            Text(
                "Deleting data removes locally stored " +
                        "research records and stops monitoring."
            )

            OutlinedButton(

                modifier = Modifier.fillMaxWidth(),

                enabled = controlsEnabled,

                onClick = onDelete

            ) {

                Text(
                    text = "Delete stored data",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }

    AssessmentCard(
        controlsEnabled = controlsEnabled
    )

    ResearchExportCard(
        controlsEnabled = controlsEnabled
    )

    FeedbackDashboard(
        controlsEnabled = controlsEnabled
    )

    Text(
        text = "Monitoring must be manually enabled again " +
                "after an application process or device restart.",

        style = MaterialTheme.typography.bodySmall
    )

    Text(
        text = "Development mode: live interaction collection " +
                "is currently disabled.",

        style = MaterialTheme.typography.bodySmall
    )

    Text(
        text = "Local storage • Research prototype • " +
                "Not a medical diagnosis",

        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
fun ConsentScreen(

    controlsEnabled: Boolean,

    onAccept: () -> Unit,

    onDelete: () -> Unit

) {

    var consentChecked by rememberSaveable {
        mutableStateOf(false)
    }

    Text(
        text = "Research consent",
        style = MaterialTheme.typography.headlineSmall
    )

    Text(
        "This research application investigates " +
                "short-term mental fatigue using smartphone " +
                "interaction patterns."
    )

    Text(
        text = "Research measurements",
        style = MaterialTheme.typography.titleMedium
    )

    Text(
        "• Typing-related character counts and timing\n" +
                "• Correction frequency\n" +
                "• Scrolling activity and variability\n" +
                "• Application switching counts\n" +
                "• Optional prototype sleepiness ratings"
    )

    Text(
        text = "Privacy protection",
        style = MaterialTheme.typography.titleMedium
    )

    Text(
        "The application is designed to process interaction " +
                "metadata and store aggregated five-minute " +
                "summaries locally on your device."
    )

    Text(
        "Optional sleepiness assessments store submitted scores " +
                "and response timestamps locally. When assessment " +
                "reminders are enabled, the application records " +
                "prompt display times even if no score is submitted."
    )

    Text(
        "Research data export is voluntary. Exported copies " +
                "are stored in a location selected by you and " +
                "are not removed by in-app data deletion."
    )

    Text(
        "The application does not intentionally read or " +
                "store typed messages, passwords, screenshots " +
                "or application package names in its database."
    )

    Text(
        "Application identifiers may be processed temporarily " +
                "in memory to calculate application switching counts."
    )

    Text(
        "Password-field and sensitive-application filtering " +
                "provides additional protection, but cannot " +
                "guarantee recognition of every sensitive context."
    )

    Text(
        text = "Your choices",
        style = MaterialTheme.typography.titleMedium
    )

    Text(
        "Participation is voluntary. Monitoring requires " +
                "explicit activation and Android accessibility " +
                "permission."
    )

    Text(
        "• Pause monitoring to stop collection while retaining consent.\n\n" +
                "• Withdraw consent to stop monitoring and remove " +
                "your saved consent. Existing records remain stored.\n\n" +
                "• Delete stored data to remove local research " +
                "records without withdrawing consent."
    )

    Text(
        "Development mode: live interaction collection is " +
                "currently disabled. Assessment and detection " +
                "features are available for prototype testing only."
    )

    Text(
        "This application is a research prototype and does " +
                "not provide a medical diagnosis."
    )

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {

        Checkbox(

            checked = consentChecked,

            enabled = controlsEnabled,

            onCheckedChange = {
                consentChecked = it
            }
        )

        Text("I understand and agree to participate.")
    }

    Button(

        modifier = Modifier.fillMaxWidth(),

        enabled = consentChecked && controlsEnabled,

        onClick = {

            consentChecked = false

            onAccept()
        }

    ) {

        Text("Accept consent")
    }

    HorizontalDivider()

    Text(
        text = "Previously stored data",
        style = MaterialTheme.typography.titleMedium
    )

    Text(
        "You can delete previously stored research data " +
                "without accepting consent again."
    )

    OutlinedButton(

        modifier = Modifier.fillMaxWidth(),

        enabled = controlsEnabled,

        onClick = onDelete

    ) {

        Text(
            text = "Delete stored data",
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
fun StorageErrorScreen(

    enabled: Boolean,

    onRetry: () -> Unit,

    onDelete: () -> Unit,

    onWithdraw: () -> Unit

) {

    Text(
        text = "Storage error",
        style = MaterialTheme.typography.headlineSmall
    )

    Text(
        "Could not read consent preferences. " +
                "Monitoring has been disabled for your privacy."
    )

    Button(

        modifier = Modifier.fillMaxWidth(),

        enabled = enabled,

        onClick = onRetry

    ) {

        Text("Retry")
    }

    OutlinedButton(

        modifier = Modifier.fillMaxWidth(),

        enabled = enabled,

        onClick = onWithdraw

    ) {

        Text("Withdraw consent")
    }

    OutlinedButton(

        modifier = Modifier.fillMaxWidth(),

        enabled = enabled,

        onClick = onDelete

    ) {

        Text("Delete stored data")
    }
}
