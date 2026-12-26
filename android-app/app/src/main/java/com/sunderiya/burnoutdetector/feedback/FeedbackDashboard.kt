package com.sunderiya.burnoutdetector.feedback

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sunderiya.burnoutdetector.analysis.AnalysisResult
import androidx.compose.ui.platform.LocalContext
import com.sunderiya.burnoutdetector.BurnoutAccessibilityService
import com.sunderiya.burnoutdetector.MonitoringGate
import com.sunderiya.burnoutdetector.analysis.StoredAnalysisReader
import com.sunderiya.burnoutdetector.monitoring.MonitoringRuntimeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date
import com.sunderiya.burnoutdetector.baseline.FeatureType
import com.sunderiya.burnoutdetector.detection.FeatureDetectionStatus

private data class DashboardAnalysisSnapshot(
    val session: Long,
    val revision: Long,
    val analysis: AnalysisResult?,
    val failed: Boolean = false
)

@Composable
fun FeedbackDashboard(
    controlsEnabled: Boolean
) {

    var showDemo by rememberSaveable {
        mutableStateOf(false)
    }

    var scenarioName by rememberSaveable {
        mutableStateOf(DemoScenario.TYPICAL_BEHAVIOR.name)
    }

    var menuExpanded by remember {
        mutableStateOf(false)
    }

    val scenario = DemoScenario.valueOf(scenarioName)

    val appContext = LocalContext.current.applicationContext

    val activeSession by
        MonitoringRuntimeState.activeSession.collectAsState()

    val revision by
        MonitoringRuntimeState.windowRevision.collectAsState()

    val gateAllowed by
        MonitoringGate.allowed.collectAsState()

    val privacyOperationActive by
        MonitoringGate.privacyOperationActive.collectAsState()

    val session = activeSession

    val availability = when {

        !BurnoutAccessibilityService.LIVE_COLLECTION_READY ->
            MonitoringAvailability.LIVE_COLLECTION_DISABLED

        !controlsEnabled ||
            !gateAllowed ||
            privacyOperationActive ->
            MonitoringAvailability.PAUSED

        session == null ||
            !MonitoringRuntimeState.isActive(session) ->
            MonitoringAvailability.WAITING_FOR_SERVICE

        else ->
            MonitoringAvailability.ACTIVE
    }

    var snapshot by remember {
        mutableStateOf<DashboardAnalysisSnapshot?>(null)
    }

    var displayNowMs by remember {
        mutableStateOf(System.currentTimeMillis())
    }

    LaunchedEffect(availability) {

        if (availability == MonitoringAvailability.ACTIVE) {

            while (true) {
                displayNowMs = System.currentTimeMillis()
                delay(30_000L)
            }
        }
    }

    LaunchedEffect(
        availability,
        session,
        revision
    ) {

        snapshot = null

        if (availability != MonitoringAvailability.ACTIVE ||
            session == null
        ) {
            return@LaunchedEffect
        }

        try {

            val result = StoredAnalysisReader.read(
                appContext,
                session
            )

            if (result != null &&
                MonitoringRuntimeState.isActive(session)
            ) {

                displayNowMs = System.currentTimeMillis()

                snapshot = DashboardAnalysisSnapshot(
                    session = session,
                    revision = revision,
                    analysis = result
                )
            }

        } catch (e: CancellationException) {

            throw e

        } catch (_: Exception) {

            if (MonitoringRuntimeState.isActive(session)) {

                snapshot = DashboardAnalysisSnapshot(
                    session = session,
                    revision = revision,
                    analysis = null,
                    failed = true
                )
            }
        }
    }

    val currentSnapshot = snapshot?.takeIf {
        availability == MonitoringAvailability.ACTIVE &&
            it.session == session &&
            it.revision == revision
    }

    val realAnalysis = currentSnapshot?.analysis?.let { result ->

        val latest = result.latestDetection

        if (latest != null &&
            (
                latest.windowEndTimeMs > displayNowMs ||
                    displayNowMs -
                    latest.windowEndTimeMs > 300_000L
            )
        ) {
            result.copy(detectionResults = emptyList())
        } else {
            result
        }
    }

    val realState = if (currentSnapshot?.failed == true) {

        FeedbackState(FeedbackStatus.ANALYSIS_ERROR)

    } else {

        FeedbackStateResolver.resolveReal(
            availability = availability,
            analysis = realAnalysis
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "Behavioral feedback",
            style = MaterialTheme.typography.titleLarge
        )

        FeedbackSummary(
            state = realState,
            analysis = realAnalysis
        )

        BreakNotificationSettingsCard(
            controlsEnabled = controlsEnabled
        )

        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            enabled = controlsEnabled,
            onClick = {
                showDemo = !showDemo
            }
        ) {
            Text(
                if (showDemo)
                    "Hide demonstration"
                else
                    "Open demonstration"
            )
        }

        if (showDemo && controlsEnabled) {

            val demoAnalysis = remember(scenario) {
                SyntheticFeedbackDemo.analyze(scenario)
            }

            val demoState =
                FeedbackStateResolver.resolveDemo(
                    demoAnalysis
                )

            Text(
                text = "Synthetic demonstration",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Simulated observations only. " +
                    "No research data is collected or stored.",
                style = MaterialTheme.typography.bodySmall
            )

            Box {

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        menuExpanded = true
                    }
                ) {
                    Text("Scenario: ${scenario.label()}")
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = {
                        menuExpanded = false
                    }
                ) {

                    DemoScenario.entries.forEach { option ->

                        DropdownMenuItem(
                            text = {
                                Text(option.label())
                            },
                            onClick = {
                                scenarioName = option.name
                                menuExpanded = false
                            }
                        )
                    }
                }
            }

            FeedbackSummary(
                state = demoState,
                analysis = demoAnalysis
            )
        }

        Text(
            text = "Research prototype. Behavioral deviations " +
                "are not a medical diagnosis.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun FeedbackSummary(
    state: FeedbackState,
    analysis: AnalysisResult?
) {

    val unusual =
        state.status == FeedbackStatus.UNUSUAL_BEHAVIOR

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor =
                if (unusual)
                    MaterialTheme.colorScheme.tertiaryContainer
                else
                    MaterialTheme.colorScheme.surfaceVariant
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                text = state.status.title(),
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = state.status.description(),
                style = MaterialTheme.typography.bodyMedium
            )

            state.calibrationWindowCount?.let { count ->
                Text("Calibration windows: $count")
            }

            state.readyPrimaryFeatureCount?.let { count ->
                Text("Scorable baseline features: $count/3")
            }

            state.flaggedPrimaryCount?.let { count ->
                Text("Flagged primary features: $count/3")
            }

            if (!state.isDemo) {

                state.latestWindowEndMs?.let { timestamp ->

                    val formattedTime = DateFormat
                        .getDateTimeInstance(
                            DateFormat.SHORT,
                            DateFormat.SHORT
                        )
                        .format(Date(timestamp))

                    Text(
                        "Latest observation: $formattedTime",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            val results =
                analysis?.latestDetection?.featureResults.orEmpty()

            if (results.isNotEmpty()) {

                HorizontalDivider()

                Text(
                    text = "Behavioral indicators",
                    style = MaterialTheme.typography.titleSmall
                )

                FeatureType.entries
                    .filter { it.isPrimary }
                    .forEach { feature ->

                        val result = results[feature]

                        val label = when (result?.status) {

                            FeatureDetectionStatus.FLAGGED ->
                                "Flagged"

                            FeatureDetectionStatus.NOT_FLAGGED ->
                                "Not flagged"

                            else ->
                                "Unavailable"
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                Arrangement.SpaceBetween
                        ) {
                            Text(feature.label())
                            Text(label)
                        }
                    }
            }

            if (unusual) {

                Text(
                    text = if (state.isDemo)
                        "Example suggestion: consider taking a short break."
                    else
                        "Consider taking a short break if appropriate."
                )
            }
        }
    }
}

private fun DemoScenario.label(): String =
    when (this) {
        DemoScenario.LEARNING -> "Learning"
        DemoScenario.INSUFFICIENT_DATA -> "Insufficient data"
        DemoScenario.AWAITING_EVALUATION -> "Awaiting evaluation"
        DemoScenario.TYPICAL_BEHAVIOR -> "Typical behavior"
        DemoScenario.UNUSUAL_BEHAVIOR -> "Unusual behavior"
    }

private fun FeatureType.label(): String =
    when (this) {
        FeatureType.TYPING_SPEED -> "Typing speed"
        FeatureType.CORRECTION_RATIO -> "Correction ratio"
        FeatureType.SCROLL_VARIABILITY -> "Scroll variability"
        FeatureType.APP_SWITCH_COUNT -> "App switching"
    }

private fun FeedbackStatus.title(): String =
    when (this) {
        FeedbackStatus.LIVE_COLLECTION_DISABLED ->
            "Live collection disabled"
        FeedbackStatus.MONITORING_PAUSED ->
            "Monitoring paused"
        FeedbackStatus.WAITING_FOR_MONITORING ->
            "Waiting for monitoring"
        FeedbackStatus.ANALYSIS_PENDING ->
            "Preparing analysis"
        FeedbackStatus.ANALYSIS_ERROR ->
            "Analysis unavailable"
        FeedbackStatus.BASELINE_NOT_STARTED ->
            "Awaiting calibration data"
        FeedbackStatus.BASELINE_LEARNING ->
            "Learning your baseline"
        FeedbackStatus.INSUFFICIENT_DATA ->
            "Insufficient data"
        FeedbackStatus.AWAITING_EVALUATION ->
            "Baseline ready"
        FeedbackStatus.NO_COMBINED_ANOMALY ->
            "No combined anomaly detected"
        FeedbackStatus.UNUSUAL_BEHAVIOR ->
            "Unusual behavior detected"
    }

private fun FeedbackStatus.description(): String =
    when (this) {
        FeedbackStatus.LIVE_COLLECTION_DISABLED ->
            "Live behavioral collection is disabled in this build."
        FeedbackStatus.MONITORING_PAUSED ->
            "Behavioral monitoring is paused."
        FeedbackStatus.WAITING_FOR_MONITORING ->
            "Active collection has not been confirmed."
        FeedbackStatus.ANALYSIS_PENDING ->
            "Preparing available behavioral measurements."
        FeedbackStatus.ANALYSIS_ERROR ->
            "Stored observations could not be analyzed."
        FeedbackStatus.BASELINE_NOT_STARTED ->
            "Waiting for eligible behavioral observations."
        FeedbackStatus.BASELINE_LEARNING ->
            "The calibration period is still in progress."
        FeedbackStatus.INSUFFICIENT_DATA ->
            "Not enough valid measurements are available."
        FeedbackStatus.AWAITING_EVALUATION ->
            "Waiting for a recent post-calibration observation."
        FeedbackStatus.NO_COMBINED_ANOMALY ->
            "Recent observations did not meet the combined threshold."
        FeedbackStatus.UNUSUAL_BEHAVIOR ->
            "Recent interaction patterns differ from the personal baseline."
    }
