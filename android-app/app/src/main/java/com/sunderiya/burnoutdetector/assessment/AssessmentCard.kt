package com.sunderiya.burnoutdetector.assessment

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.sunderiya.burnoutdetector.ConsentPreferences
import com.sunderiya.burnoutdetector.MonitoringGate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

private data class AssessmentEntry(
    val privacyGeneration: Long,
    val scheduledSlot: AssessmentSlot? = null,
    val promptId: Long? = null,
    val selectedScore: Int? = null
)

private fun findLifecycle(context: Context): Lifecycle? {

    var current = context

    while (true) {

        if (current is LifecycleOwner) {
            return current.lifecycle
        }

        val wrapper = current as? ContextWrapper
            ?: return null

        val base = wrapper.baseContext

        if (base === current) {
            return null
        }

        current = base
    }
}

@Composable
fun AssessmentCard(
    controlsEnabled: Boolean
) {

    val activityContext = LocalContext.current
    val context = activityContext.applicationContext

    val lifecycle = remember(activityContext) {
        findLifecycle(activityContext)
    }

    val preferences = remember(context) {
        ConsentPreferences(context)
    }

    val scheduler = remember {
        AssessmentScheduler()
    }

    val scope = rememberCoroutineScope()

    var foreground by remember(lifecycle) {
        mutableStateOf(
            lifecycle?.currentState
                ?.isAtLeast(Lifecycle.State.RESUMED) == true
        )
    }

    var entry by remember {
        mutableStateOf<AssessmentEntry?>(null)
    }

    var saving by remember {
        mutableStateOf(false)
    }

    var message by remember {
        mutableStateOf<String?>(null)
    }

    var remindersEnabled by remember {
        mutableStateOf<Boolean?>(null)
    }

    var reminderSaving by remember {
        mutableStateOf(false)
    }

    var suppressReminders by remember {
        mutableStateOf(false)
    }

    var lastAttemptedSlotStart by remember {
        mutableStateOf<Long?>(null)
    }

    DisposableEffect(lifecycle) {

        val observer = LifecycleEventObserver { _, _ ->

            foreground =
                lifecycle?.currentState
                    ?.isAtLeast(Lifecycle.State.RESUMED) == true
        }

        lifecycle?.addObserver(observer)

        onDispose {
            lifecycle?.removeObserver(observer)
        }
    }

    LaunchedEffect(preferences) {

        try {

            preferences.assessmentRemindersEnabled.collect {
                remindersEnabled = it
            }

        } catch (e: CancellationException) {

            throw e

        } catch (_: Exception) {

            remindersEnabled = null
            message = "Reminder settings are unavailable."
        }
    }

    val canSchedule =
        controlsEnabled &&
            foreground &&
            remindersEnabled == true &&
            !suppressReminders

    LaunchedEffect(canSchedule, controlsEnabled) {

        if (!controlsEnabled) {

            entry = null
            message = null

        } else if (!canSchedule &&
            entry?.scheduledSlot != null
        ) {

            entry = null
        }
    }

    LaunchedEffect(
        canSchedule,
        entry == null,
        saving
    ) {

        if (!canSchedule ||
            entry != null ||
            saving
        ) {
            return@LaunchedEffect
        }

        while (true) {

            val slot = scheduler.currentSlot(
                System.currentTimeMillis()
            )

            if (slot != null &&
                slot.startTimeMs != lastAttemptedSlotStart
            ) {

                val generation =
                    MonitoringGate.currentPrivacyGeneration()

                try {

                    val reports = AssessmentStorage.readReports(
                        context,
                        generation
                    )

                    if (reports != null &&
                        controlsEnabled &&
                        foreground &&
                        remindersEnabled == true &&
                        !suppressReminders &&
                        lifecycle?.currentState
                            ?.isAtLeast(Lifecycle.State.RESUMED) == true &&
                        MonitoringGate.isPrivacyGenerationValid(generation) &&
                        entry == null &&
                        !saving
                    ) {

                        val dueSlot = scheduler.dueSlot(
                            nowMs = System.currentTimeMillis(),
                            reports = reports
                        )

                        lastAttemptedSlotStart =
                            slot.startTimeMs

                        if (dueSlot != null &&
                            dueSlot.startTimeMs == slot.startTimeMs
                        ) {

                            entry = AssessmentEntry(
                                privacyGeneration = generation,
                                scheduledSlot = dueSlot
                            )

                            return@LaunchedEffect
                        }
                    }

                } catch (e: CancellationException) {

                    throw e

                } catch (_: Exception) {

                    lastAttemptedSlotStart = slot.startTimeMs
                    message = "Assessment reminder could not be prepared."
                }
            }

            delay(30_000L)
        }
    }

    fun saveReminderPreference(enabled: Boolean) {

        if (reminderSaving) return

        val generation =
            MonitoringGate.currentPrivacyGeneration()

        reminderSaving = true
        message = null

        if (!enabled) {

            suppressReminders = true

            if (entry?.scheduledSlot != null) {
                entry = null
            }
        }

        scope.launch {

            try {

                preferences.setAssessmentRemindersEnabled(
                    enabled = enabled,
                    privacyGeneration = generation
                )

                if (enabled &&
                    MonitoringGate.isPrivacyGenerationValid(generation)
                ) {
                    suppressReminders = false
                }

            } catch (e: CancellationException) {

                throw e

            } catch (_: Exception) {

                message = "Reminder setting could not be saved."

            } finally {

                reminderSaving = false
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = "Sleepiness assessment",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                "Record your current subjective sleepiness " +
                    "using a score from 1 to 9."
            )

            Text(
                text = "Prototype testing only. Your submitted score " +
                    "and response timestamp are stored locally.",
                style = MaterialTheme.typography.bodySmall
            )

            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = controlsEnabled && !saving,
                onClick = {

                    val generation =
                        MonitoringGate.currentPrivacyGeneration()

                    if (MonitoringGate.isPrivacyGenerationValid(
                            generation
                        )
                    ) {

                        message = null

                        entry = AssessmentEntry(
                            privacyGeneration = generation
                        )
                    }
                }
            ) {
                Text("Record assessment")
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = "Assessment reminders",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "09:00 · 13:00 · 17:00 · 21:00",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Switch(
                    checked = remindersEnabled == true,
                    enabled = controlsEnabled &&
                        remindersEnabled != null &&
                        !reminderSaving,
                    onCheckedChange = {
                        saveReminderPreference(it)
                    }
                )
            }

            Text(
                text = "Reminders appear only while the app is open. " +
                    "The display time is stored even if you skip the assessment.",
                style = MaterialTheme.typography.bodySmall
            )

            if (controlsEnabled) {

                message?.let {

                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }

    val activeEntry = entry?.takeIf {

        controlsEnabled &&
            MonitoringGate.isPrivacyGenerationValid(
                it.privacyGeneration
            ) &&
            (it.scheduledSlot == null || canSchedule)
    }

    if (activeEntry != null) {

        val scheduledSlot = activeEntry.scheduledSlot

        val waitingForPrompt =
            scheduledSlot != null &&
                activeEntry.promptId == null

        AlertDialog(

            onDismissRequest = {
                if (!saving && !waitingForPrompt) {
                    entry = null
                }
            },

            title = {
                Text(
                    if (scheduledSlot != null)
                        "Scheduled assessment"
                    else
                        "Sleepiness assessment"
                )
            },

            text = {

                Column(
                    modifier = Modifier.verticalScroll(
                        rememberScrollState()
                    ),
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {

                    Text("How sleepy do you feel right now?")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {

                        Text(
                            "Lower sleepiness",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            "Higher sleepiness",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    KssScale.scores.chunked(3).forEach { row ->

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {

                            row.forEach { score ->

                                if (activeEntry.selectedScore == score) {

                                    Button(
                                        modifier = Modifier.weight(1f),
                                        enabled = !saving && !waitingForPrompt,
                                        onClick = {}
                                    ) {
                                        Text(score.toString())
                                    }

                                } else {

                                    OutlinedButton(
                                        modifier = Modifier.weight(1f),
                                        enabled = !saving && !waitingForPrompt,
                                        onClick = {
                                            entry = activeEntry.copy(
                                                selectedScore = score
                                            )
                                        }
                                    ) {
                                        Text(score.toString())
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = activeEntry.selectedScore?.let {
                            "Selected score: $it/9"
                        } ?: "Select a score to continue."
                    )

                    Text(
                        text = when {

                            waitingForPrompt ->
                                "Preparing scheduled assessment..."

                            scheduledSlot != null ->
                                "You may skip without saving a score."

                            else ->
                                "Your response is stored only when saved."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },

            confirmButton = {

                TextButton(
                    enabled = activeEntry.selectedScore != null &&
                        !saving &&
                        !waitingForPrompt,

                    onClick = {

                        val score = activeEntry.selectedScore

                        if (score != null &&
                            !saving &&
                            !waitingForPrompt &&
                            controlsEnabled &&
                            MonitoringGate.isPrivacyGenerationValid(
                                activeEntry.privacyGeneration
                            )
                        ) {

                            saving = true

                            val respondedAt =
                                System.currentTimeMillis()

                            scope.launch {

                                try {

                                    val promptId =
                                        activeEntry.promptId

                                    val saved = if (promptId == null) {

                                        AssessmentStorage.saveSelfAssessment(
                                            context = context,
                                            score = score,
                                            privacyGeneration =
                                                activeEntry.privacyGeneration,
                                            respondedAtMs = respondedAt
                                        ) != null

                                    } else {

                                        AssessmentStorage.savePromptResponse(
                                            context = context,
                                            promptId = promptId,
                                            score = score,
                                            privacyGeneration =
                                                activeEntry.privacyGeneration,
                                            respondedAtMs = respondedAt
                                        )
                                    }

                                    if (saved) {
                                        entry = null
                                        message = "Assessment saved locally."
                                    } else {
                                        message = "Assessment could not be saved."
                                    }

                                } catch (e: CancellationException) {

                                    throw e

                                } catch (_: Exception) {

                                    message = "Assessment storage failed."

                                } finally {

                                    saving = false
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        if (saving)
                            "Saving..."
                        else
                            "Save assessment"
                    )
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !saving && !waitingForPrompt,
                    onClick = {
                        entry = null
                    }
                ) {
                    Text(
                        if (scheduledSlot != null)
                            "Skip"
                        else
                            "Cancel"
                    )
                }
            }
        )

        if (waitingForPrompt && scheduledSlot != null) {

            LaunchedEffect(
                activeEntry.privacyGeneration,
                scheduledSlot
            ) {

                withFrameNanos {}

                val displayedAt =
                    System.currentTimeMillis()

                if (!foreground ||
                    remindersEnabled != true ||
                    suppressReminders ||
                    lifecycle?.currentState
                        ?.isAtLeast(Lifecycle.State.RESUMED) != true ||
                    !scheduledSlot.contains(displayedAt) ||
                    !MonitoringGate.isPrivacyGenerationValid(
                        activeEntry.privacyGeneration
                    )
                ) {
                    entry = null
                    return@LaunchedEffect
                }

                try {

                    val promptId =
                        AssessmentStorage.createScheduledPrompt(
                            context = context,
                            privacyGeneration =
                                activeEntry.privacyGeneration,
                            displayedAtMs = displayedAt,
                            slotStartMs = scheduledSlot.startTimeMs,
                            slotEndMs = scheduledSlot.endTimeMs
                        )

                    val current = entry

                    if (promptId != null &&
                        current != null &&
                        current.scheduledSlot == scheduledSlot &&
                        current.privacyGeneration ==
                            activeEntry.privacyGeneration
                    ) {

                        entry = current.copy(
                            promptId = promptId
                        )

                    } else {

                        entry = null
                        message = "Scheduled assessment is no longer available."
                    }

                } catch (e: CancellationException) {

                    throw e

                } catch (_: Exception) {

                    entry = null
                    message = "Scheduled assessment could not be saved."
                }
            }
        }
    }
}
