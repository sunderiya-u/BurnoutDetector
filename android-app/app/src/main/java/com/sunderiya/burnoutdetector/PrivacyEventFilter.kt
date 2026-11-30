
package com.sunderiya.burnoutdetector

import android.view.accessibility.AccessibilityEvent

object PrivacyEventFilter {

    private val excludedPackages = setOf(

        // System interfaces and settings
        "com.android.systemui",
        "com.android.settings",
        "com.samsung.android.app.settings",

        // Keyboards
        "com.google.android.inputmethod.latin",
        "com.samsung.android.honeyboard",
        "com.swiftkey.swiftkeyconfigurator",
        "com.touchtype.swiftkey",
        "com.android.inputmethod.latin",

        // Permission controllers
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",

        // Launchers
        "com.android.launcher3",
        "com.google.android.apps.nexuslauncher",
        "com.sec.android.app.launcher",

        // Known password managers
        "com.bitwarden.passwordmanager",
        "com.agilebits.onepassword",
        "com.lastpass.lpandroid",

        // Authentication applications
        "com.google.android.apps.authenticator2",
        "com.azure.authenticator",

        // Samsung Pass
        "com.samsung.android.samsungpass"
    )

    fun shouldProcess(
        monitoringAllowed: Boolean,
        isPassword: Boolean,
        packageName: String?,
        ownPackageName: String,
        eventType: Int
    ): Boolean {

        if (!monitoringAllowed) return false

        if (isPassword) return false

        if (packageName.isNullOrBlank()) return false

        if (packageName == ownPackageName) return false

        if (packageName in excludedPackages) return false

        return when (eventType) {

            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED,
            AccessibilityEvent.TYPE_VIEW_SCROLLED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> true

            else -> false
        }
    }
}
