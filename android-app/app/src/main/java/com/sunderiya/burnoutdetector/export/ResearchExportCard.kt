package com.sunderiya.burnoutdetector.export

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sunderiya.burnoutdetector.MonitoringGate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

@Composable
fun ResearchExportCard(
    controlsEnabled: Boolean
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()

    var showConfirmation by remember {
        mutableStateOf(false)
    }

    var pendingGeneration by remember {
        mutableStateOf<Long?>(null)
    }

    var pickerPending by remember {
        mutableStateOf(false)
    }

    var exporting by remember {
        mutableStateOf(false)
    }

    var message by remember {
        mutableStateOf<String?>(null)
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/zip"
        )
    ) { uri ->

        val generation = pendingGeneration
        pendingGeneration = null
        pickerPending = false

        if (uri == null) {
            message = "Export cancelled."
        } else {
            exporting = true

            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    if (
                        generation == null ||
                        !controlsEnabled ||
                        !MonitoringGate.isPrivacyGenerationValid(generation)
                    ) {
                        val removed =
                            ResearchExportWriter.discardDestination(
                                context,
                                uri
                            )

                        message = if (removed) {
                            "Export authorization is no longer valid."
                        } else {
                            "Export cancelled. An incomplete file may remain."
                        }
                    } else {
                        val result = ResearchExportWriter.export(
                            context,
                            uri,
                            generation
                        )

                        val statusMessage = when (result.status) {
                            ResearchExportStatus.SUCCESS ->
                                "Export saved successfully. " +
                                "${result.interactionWindowCount} interaction windows, " +
                                "${result.fatigueReportCount} assessments."

                            ResearchExportStatus.AUTHORIZATION_REVOKED ->
                                "Export stopped because authorization changed."

                            ResearchExportStatus.FAILED ->
                                "Research export failed."
                        }

                        message = if (result.partialFileMayRemain) {
                            "$statusMessage An incomplete file may remain."
                        } else {
                            statusMessage
                        }
                    }
                } catch (exception: CancellationException) {
                    throw exception
                } finally {
                    exporting = false
                }
            }
        }
    }

    LaunchedEffect(controlsEnabled) {
        if (!controlsEnabled) {
            showConfirmation = false
            pendingGeneration = null
            message = null
        }
    }

    Text(
        text = "Research data export",
        style = MaterialTheme.typography.headlineSmall
    )

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Export locally stored research records",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "Create a ZIP archive containing aggregated " +
                    "interaction measurements and sleepiness assessments.",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "Exported records contain timestamps and may " +
                    "include sensitive research information.",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = "Deleting data inside the app does not delete " +
                    "previously exported files.",
                style = MaterialTheme.typography.bodySmall
            )

            OutlinedButton(
                onClick = {
                    message = null
                    showConfirmation = true
                },
                enabled = controlsEnabled &&
                    !exporting &&
                    !pickerPending,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (exporting) {
                        "Exporting..."
                    } else {
                        "Export research data"
                    }
                )
            }

            if (exporting) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            message?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    if (showConfirmation && controlsEnabled) {
        AlertDialog(
            onDismissRequest = {
                showConfirmation = false
            },
            title = {
                Text("Export research data?")
            },
            text = {
                Text(
                    "You are creating a separate copy of your research " +
                    "records. Choose a trusted storage location. " +
                    "External or cloud copies are not controlled by this app."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmation = false

                        val generation =
                            MonitoringGate.currentPrivacyGeneration()

                        if (
                            controlsEnabled &&
                            MonitoringGate.isPrivacyGenerationValid(generation)
                        ) {
                            pendingGeneration = generation
                            pickerPending = true

                            try {
                                launcher.launch(
                                    "burnout_research_export.zip"
                                )
                            } catch (_: Exception) {
                                pendingGeneration = null
                                pickerPending = false
                                message = "File picker could not be opened."
                            }
                        }
                    }
                ) {
                    Text("Choose location")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showConfirmation = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
