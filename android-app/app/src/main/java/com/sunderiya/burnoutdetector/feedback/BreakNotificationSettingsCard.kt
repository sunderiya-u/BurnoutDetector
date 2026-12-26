package com.sunderiya.burnoutdetector.feedback

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.sunderiya.burnoutdetector.BurnoutAccessibilityService
import com.sunderiya.burnoutdetector.ConsentPreferences
import com.sunderiya.burnoutdetector.MonitoringGate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@Composable
fun BreakNotificationSettingsCard(
    controlsEnabled: Boolean
) {

    val context = LocalContext.current
    val appContext = context.applicationContext

    val preferences = remember(appContext) {
        ConsentPreferences(appContext)
    }

    val scope = rememberCoroutineScope()

    var settings by remember {
        mutableStateOf<BreakNotificationSettings?>(null)
    }

    var saving by remember {
        mutableStateOf(false)
    }

    var message by remember {
        mutableStateOf<String?>(null)
    }

    var pendingGeneration by remember {
        mutableStateOf<Long?>(null)
    }

    var permissionAvailable by remember(appContext) {
        mutableStateOf(
            BreakNotificationPublisher.permissionGranted(
                appContext
            )
        )
    }

    LaunchedEffect(preferences) {

        try {
            preferences.breakNotificationSettings.collect {
                settings = it
            }

        } catch (e: CancellationException) {
            throw e

        } catch (_: Exception) {
            settings = null
            message = "Notification preferences are unavailable."
        }
    }

    fun savePreference(
        enabled: Boolean,
        generation: Long
    ) {

        if (saving) return

        saving = true
        message = null

        if (!enabled) {
            BreakNotificationDispatchGate.suppress()

            try {
                BreakNotificationPublisher.cancel(appContext)
            } catch (_: Exception) {
                message = "Existing notification could not be cancelled."
            }
        }

        scope.launch {

            try {

                preferences.setBreakNotificationsEnabled(
                    enabled = enabled,
                    privacyGeneration = generation
                )

                if (enabled &&
                    MonitoringGate.isPrivacyGenerationValid(generation)
                ) {
                    BreakNotificationDispatchGate.allowAfterOptIn()
                }

            } catch (e: CancellationException) {
                throw e

            } catch (_: Exception) {
                message = "Notification setting could not be saved."

            } finally {
                saving = false
            }
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            val generation = pendingGeneration
            pendingGeneration = null

            permissionAvailable =
                BreakNotificationPublisher.permissionGranted(
                    appContext
                )

            if (generation != null &&
                controlsEnabled &&
                MonitoringGate.isPrivacyGenerationValid(generation)
            ) {

                if (granted && permissionAvailable) {

                    savePreference(true, generation)

                } else {

                    message = "Notification permission was not granted."
                }
            }
        }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = "Break notifications",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Optional suggestions to take a short break.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Switch(
                    checked = settings?.enabled == true,

                    enabled = controlsEnabled &&
                        settings?.consentGranted == true &&
                        !saving &&
                        pendingGeneration == null,

                    onCheckedChange = { enabled ->

                        val generation =
                            MonitoringGate.currentPrivacyGeneration()

                        if (!enabled) {

                            savePreference(false, generation)

                        } else {

                            BreakNotificationPublisher.ensureChannel(
                                appContext
                            )

                            permissionAvailable =
                                BreakNotificationPublisher.permissionGranted(
                                    appContext
                                )

                            if (permissionAvailable) {

                                savePreference(true, generation)

                            } else if (
                                Build.VERSION.SDK_INT >=
                                    Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {

                                pendingGeneration = generation

                                permissionLauncher.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )

                            } else {

                                message = "Enable notifications in Android settings first."
                            }
                        }
                    }
                )
            }

            Text(
                text = if (permissionAvailable)
                    "Android notification permission: allowed"
                else
                    "Android notification permission: unavailable",
                style = MaterialTheme.typography.bodySmall
            )

            if (!BurnoutAccessibilityService.LIVE_COLLECTION_READY) {

                Text(
                    text = "Automatic delivery remains disabled in this research build.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            message?.let {

                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
