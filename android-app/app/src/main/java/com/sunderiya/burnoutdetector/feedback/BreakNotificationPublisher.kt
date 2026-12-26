package com.sunderiya.burnoutdetector.feedback

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.MainThread
import androidx.core.content.ContextCompat
import com.sunderiya.burnoutdetector.BurnoutAccessibilityService
import com.sunderiya.burnoutdetector.MainActivity
import com.sunderiya.burnoutdetector.MonitoringGate
import com.sunderiya.burnoutdetector.monitoring.MonitoringRuntimeState

internal object BreakNotificationPublisher {

    private const val CHANNEL_ID = "break_suggestions"
    private const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {

        val manager = context.getSystemService(
            NotificationManager::class.java
        ) ?: return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Break suggestions",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Optional research break suggestions"
            lockscreenVisibility = Notification.VISIBILITY_SECRET
            setShowBadge(false)
        }

        manager.createNotificationChannel(channel)
    }

    fun permissionGranted(context: Context): Boolean {

        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        val manager = context.getSystemService(
            NotificationManager::class.java
        ) ?: return false

        return manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL_ID)
                ?.importance != NotificationManager.IMPORTANCE_NONE
    }

    @MainThread
    @SuppressLint("MissingPermission")
    fun publish(
        context: Context,
        session: Long,
        decision: BreakNotificationDecision
    ): Boolean {

        if (!BurnoutAccessibilityService.LIVE_COLLECTION_READY ||
            !decision.shouldNotify ||
            !BreakNotificationDispatchGate.isAllowed() ||
            !MonitoringRuntimeState.isActive(session) ||
            MonitoringGate.isPrivacyOperationActive()
        ) {
            return false
        }

        ensureChannel(context)

        if (!permissionGranted(context)) {
            return false
        }

        val manager = context.getSystemService(
            NotificationManager::class.java
        ) ?: return false

        val intent = Intent(
            context,
            MainActivity::class.java
        )

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(
            context,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Time for a short break?")
            .setContentText(
                "Consider taking a moment to rest if appropriate."
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_SECRET)
            .build()

        if (!BreakNotificationDispatchGate.isAllowed() ||
            !MonitoringRuntimeState.isActive(session) ||
            MonitoringGate.isPrivacyOperationActive()
        ) {
            return false
        }

        return try {
            manager.notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancel(context: Context) {

        val manager = context.getSystemService(
            NotificationManager::class.java
        )

        manager?.cancel(NOTIFICATION_ID)
    }
}
