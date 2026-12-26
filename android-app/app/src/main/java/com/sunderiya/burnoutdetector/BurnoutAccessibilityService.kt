
package com.sunderiya.burnoutdetector

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import com.sunderiya.burnoutdetector.aggregation.WindowManager
import com.sunderiya.burnoutdetector.aggregation.WindowSummary
import com.sunderiya.burnoutdetector.monitoring.MonitoringClock
import com.sunderiya.burnoutdetector.monitoring.MonitoringRuntimeState
import com.sunderiya.burnoutdetector.feedback.BreakNotificationPublisher
import com.sunderiya.burnoutdetector.feedback.BreakNotificationCoordinator
import com.sunderiya.burnoutdetector.data.DatabaseCoordinator
import com.sunderiya.burnoutdetector.data.WindowWriteResult
import com.sunderiya.burnoutdetector.lifecycle.MonitoringLifecycleCoordinator
import com.sunderiya.burnoutdetector.lifecycle.MonitoringStopReason
import kotlinx.coroutines.delay
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat

class BurnoutAccessibilityService : AccessibilityService() {

    companion object {

        private const val TAG = "BurnoutService"

        private const val TIMER_INTERVAL_MS = 1_000L

        internal const val LIVE_COLLECTION_READY = false
    }

    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main
    )

    private var observerJob: Job? = null
    private var timerJob: Job? = null
    private var screenReceiverRegistered = false

    private var screenAvailable = false

    private val screenStateReceiver =
        object : BroadcastReceiver() {

            override fun onReceive(
                context: Context?,
                intent: Intent?
            ) {

                when (intent?.action) {

                    Intent.ACTION_SCREEN_OFF -> {

                        screenAvailable = false

                        suspendForScreenOff()
                    }

                    Intent.ACTION_SCREEN_ON,
                    Intent.ACTION_USER_PRESENT -> {

                        screenAvailable =
                            isScreenAvailable()

                        synchronizeMonitoringState()
                    }
                }
            }
        }

    private var monitoringAllowed = false
    private var activeMonitoringSession: Long? = null
    private var preservingFinalWindow = false

    private val lifecycleStopHandler:
                (MonitoringStopReason) -> Unit = { reason ->

        handleMonitoringStop(reason)
    }

    private val windowManager = WindowManager(
        onWindowCompleted = ::onWindowCompleted
    )


    override fun onServiceConnected() {

        super.onServiceConnected()

        MonitoringLifecycleCoordinator.registerStopHandler(
            lifecycleStopHandler
        )

        registerScreenReceiver()

        monitoringAllowed = false

        observerJob?.cancel()

        discardWindowMonitoring()

        Log.d(TAG, "Accessibility service connected")

        val preferences =
            ConsentPreferences(applicationContext)

        observerJob = serviceScope.launch {

            Log.d(TAG, "DataStore observer started")

            try {

                preferences.monitoringEnabled.collect { allowed ->

                    monitoringAllowed = allowed

                    synchronizeMonitoringState()

                    Log.d(
                        TAG,
                        "DataStore emitted: allowed=$allowed"
                    )
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                monitoringAllowed = false

                MonitoringLifecycleCoordinator.stopMonitoring(
                    MonitoringStopReason.ERROR
                )

                Log.e(TAG, "Monitoring observer failed")
            }
        }
    }


    private fun shouldProcessEvent(
        event: AccessibilityEvent
    ): Boolean {

        if (!LIVE_COLLECTION_READY) return false

        if (!MonitoringGate.isAllowed()) return false

        if (!monitoringAllowed) return false

        if (!screenAvailable || !isScreenAvailable()) {
            return false
        }

        if (!windowManager.isMonitoring()) return false

        val session = activeMonitoringSession
            ?: return false

        if (!MonitoringGate.isSessionActive(session)) {
            return false
        }

        val allowed = PrivacyEventFilter.shouldProcess(
            monitoringAllowed = monitoringAllowed,
            isPassword = event.isPassword,
            packageName = event.packageName?.toString(),
            ownPackageName = applicationContext.packageName,
            eventType = event.eventType
        )

        if (!allowed) {

            interruptTrackingContext()

            return false
        }

        return true
    }

    private fun interruptTrackingContext() {

        if (!windowManager.isMonitoring()) return

        val session = activeMonitoringSession ?: return

        if (!MonitoringGate.isSessionActive(session)) return

        val timestamp = MonitoringClock.now()

        windowManager.interruptContext(
            wallTimeMs = timestamp.wallTimeMs,
            elapsedTimeMs = timestamp.elapsedTimeMs,
            offsetMinutes = timestamp.offsetMinutes
        )
    }




    override fun onAccessibilityEvent(
        event: AccessibilityEvent?
    ) {

        if (event == null) return

        if (!shouldProcessEvent(event)) return

        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> {

                processTypingEvent(event)
            }
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {

                processScrollEvent(event)
            }
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {

                processAppSwitchEvent(event)
            }
        }
    }

    override fun onInterrupt() {

        monitoringAllowed = false

        MonitoringLifecycleCoordinator.stopMonitoring(
            MonitoringStopReason.SERVICE_DISCONNECTED
        )

        Log.d(TAG, "Accessibility service interrupted")
    }

    override fun onDestroy() {

        monitoringAllowed = false

        try {

            MonitoringLifecycleCoordinator.stopMonitoring(
                MonitoringStopReason.SERVICE_DISCONNECTED
            )

        } finally {

            MonitoringLifecycleCoordinator.unregisterStopHandler(
                lifecycleStopHandler
            )

            discardWindowMonitoring()

            observerJob?.cancel()
            unregisterScreenReceiver()

            serviceScope.cancel()

            Log.d(TAG, "Accessibility service destroyed")

            super.onDestroy()
        }
    }
    private fun startWindowMonitoring() {

        if (!LIVE_COLLECTION_READY) return

        if (!monitoringAllowed) return

        if (!screenAvailable || !isScreenAvailable()) return

        val session = MonitoringGate.activeSession()
            ?: return

        if (
            windowManager.isMonitoring() &&
            activeMonitoringSession == session
        ) {

            MonitoringRuntimeState.markActive(session)

            startWindowTimer()

            return
        }

        discardWindowMonitoring()

        activeMonitoringSession = session

        val timestamp = MonitoringClock.now()

        windowManager.start(
            wallTimeMs = timestamp.wallTimeMs,
            elapsedTimeMs = timestamp.elapsedTimeMs,
            offsetMinutes = timestamp.offsetMinutes
        )

        MonitoringRuntimeState.markActive(session)

        startWindowTimer()

        Log.d(TAG, "Window monitoring started")
    }

    private fun discardWindowMonitoring() {

        MonitoringRuntimeState.markInactive(
            activeMonitoringSession
        )

        stopWindowTimer()

        windowManager.discard()

        activeMonitoringSession = null

        try {
            BreakNotificationPublisher.cancel(applicationContext)
        } catch (_: Exception) {
            Log.e(TAG, "Notification cancellation failed")
        }
    }


    private fun onWindowCompleted(
        summary: WindowSummary
    ) {

        val session = activeMonitoringSession ?: return

        if (!MonitoringGate.isSessionActive(session)) return

        val isFinalWrite = preservingFinalWindow

        val permit = if (isFinalWrite) {

            MonitoringGate.issuePauseWritePermit(session)
                ?: return

        } else {
            null
        }

        val context = applicationContext

        ApplicationScope.scope.launch(Dispatchers.Main) {

            try {

                val result = if (permit != null) {

                    DatabaseCoordinator.savePausedWindow(
                        context = context,
                        summary = summary,
                        permit = permit
                    )

                } else {

                    DatabaseCoordinator.saveWindow(
                        context = context,
                        summary = summary,
                        session = session
                    )
                }

                when (result) {

                    WindowWriteResult.SAVED -> {
                        Log.d(TAG, "Window summary saved")

                        if (permit == null) {
                            MonitoringRuntimeState.markWindowSaved(
                                session
                            )

                            if (summary.isComplete &&
                                MonitoringRuntimeState.isActive(session)
                            ) {
                                try {
                                    BreakNotificationCoordinator
                                        .onCompleteWindowSaved(
                                            context = context,
                                            session = session,
                                            windowEndMs = summary.endTime
                                        )
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    Log.e(TAG, "Notification evaluation failed")
                                }
                            }
                        }
                    }

                    WindowWriteResult.DUPLICATE -> {
                        Log.d(TAG, "Duplicate window ignored")
                    }

                    WindowWriteResult.SESSION_REJECTED -> {
                        Log.d(TAG, "Window write rejected")
                    }
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                Log.e(TAG, "Window persistence failed")

                if (MonitoringGate.isSessionActive(session)) {

                    MonitoringLifecycleCoordinator.stopMonitoring(
                        MonitoringStopReason.ERROR
                    )
                }
            }
        }
    }

    private fun processTypingEvent(
        event: AccessibilityEvent
    ) {

        if (!windowManager.isMonitoring()) return

        val session = activeMonitoringSession ?: return

        if (!MonitoringGate.isSessionActive(session)) return

        if (event.isPassword) return

        val timestamp = MonitoringClock.now()

        windowManager.processTextChange(
            addedCount = event.addedCount,
            removedCount = event.removedCount,
            wallTimeMs = timestamp.wallTimeMs,
            elapsedTimeMs = timestamp.elapsedTimeMs,
            offsetMinutes = timestamp.offsetMinutes
        )
    }
    private fun processScrollEvent(
        event: AccessibilityEvent
    ) {

        if (!windowManager.isMonitoring()) return

        val session = activeMonitoringSession ?: return

        if (!MonitoringGate.isSessionActive(session)) return

        if (event.isPassword) return

        val timestamp = MonitoringClock.now()

        val deltaX = event.scrollDeltaX.takeUnless {
            it == -1
        }

        val deltaY = event.scrollDeltaY.takeUnless {
            it == -1
        }

        windowManager.processScroll(
            wallTimeMs = timestamp.wallTimeMs,
            elapsedTimeMs = timestamp.elapsedTimeMs,
            offsetMinutes = timestamp.offsetMinutes,
            deltaX = deltaX,
            deltaY = deltaY
        )
    }
    private fun processAppSwitchEvent(
        event: AccessibilityEvent
    ) {

        if (!windowManager.isMonitoring()) return

        val session = activeMonitoringSession ?: return

        if (!MonitoringGate.isSessionActive(session)) return

        if (event.isPassword) return

        val packageName = event.packageName
            ?.toString()
            ?: return

        if (packageName.isBlank()) return

        val timestamp = MonitoringClock.now()

        windowManager.processWindowChange(
            packageName = packageName,
            wallTimeMs = timestamp.wallTimeMs,
            elapsedTimeMs = timestamp.elapsedTimeMs,
            offsetMinutes = timestamp.offsetMinutes
        )
    }
    private fun handleMonitoringStop(
        reason: MonitoringStopReason
    ) {

        try {

            val session = activeMonitoringSession

            if (
                reason.preservePartialWindow &&
                windowManager.isMonitoring() &&
                session != null &&
                MonitoringGate.isSessionActive(session)
            ) {

                preservingFinalWindow = true

                val timestamp = MonitoringClock.now()

                windowManager.pause(
                    wallTimeMs = timestamp.wallTimeMs,
                    elapsedTimeMs = timestamp.elapsedTimeMs,
                    offsetMinutes = timestamp.offsetMinutes
                )

            }

        } finally {

            preservingFinalWindow = false

            discardWindowMonitoring()
        }
    }
    private fun startWindowTimer() {

        if (timerJob?.isActive == true) return

        timerJob = serviceScope.launch {

            try {

                while (true) {

                    delay(TIMER_INTERVAL_MS)

                    val session =
                        activeMonitoringSession ?: break

                    if (!MonitoringGate.isSessionActive(session)) {
                        discardWindowMonitoring()
                        break
                    }

                    if (!monitoringAllowed) {
                        discardWindowMonitoring()
                        break
                    }

                    if (!windowManager.isMonitoring()) break

                    if (!screenAvailable || !isScreenAvailable()) {

                        screenAvailable = false

                        discardWindowMonitoring()

                        break
                    }

                    val timestamp = MonitoringClock.now()

                    windowManager.tick(
                        wallTimeMs = timestamp.wallTimeMs,
                        elapsedTimeMs = timestamp.elapsedTimeMs,
                        offsetMinutes = timestamp.offsetMinutes
                    )
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                Log.e(TAG, "Window timer failed")

                MonitoringLifecycleCoordinator.stopMonitoring(
                    MonitoringStopReason.ERROR
                )
            }
        }
    }

    private fun stopWindowTimer() {

        timerJob?.cancel()

        timerJob = null
    }
    private fun isScreenAvailable(): Boolean {

        val powerManager =
            getSystemService(Context.POWER_SERVICE)
                    as PowerManager

        val keyguardManager =
            getSystemService(Context.KEYGUARD_SERVICE)
                    as KeyguardManager

        return powerManager.isInteractive &&
                !keyguardManager.isKeyguardLocked
    }
    private fun registerScreenReceiver() {

        if (screenReceiverRegistered) return

        val filter = IntentFilter().apply {

            addAction(Intent.ACTION_SCREEN_OFF)

            addAction(Intent.ACTION_SCREEN_ON)

            addAction(Intent.ACTION_USER_PRESENT)
        }

        ContextCompat.registerReceiver(
            this,
            screenStateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        screenReceiverRegistered = true

        screenAvailable = isScreenAvailable()
    }

    private fun unregisterScreenReceiver() {

        if (!screenReceiverRegistered) return

        unregisterReceiver(screenStateReceiver)

        screenReceiverRegistered = false

        screenAvailable = false
    }
    private fun suspendForScreenOff() {

        try {

            handleMonitoringStop(
                MonitoringStopReason.SCREEN_OFF
            )

        } catch (e: Exception) {

            Log.e(TAG, "Screen suspension failed")

            MonitoringLifecycleCoordinator.stopMonitoring(
                MonitoringStopReason.ERROR
            )
        }
    }
    private fun synchronizeMonitoringState() {

        if (
            !LIVE_COLLECTION_READY ||
            !monitoringAllowed ||
            !MonitoringGate.isAllowed()
        ) {

            discardWindowMonitoring()

            return
        }

        if (!screenAvailable || !isScreenAvailable()) {

            suspendForScreenOff()

            return
        }

        startWindowMonitoring()
    }
}
