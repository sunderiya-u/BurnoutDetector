package com.sunderiya.burnoutdetector.baseline

enum class FeatureType(
    val isPrimary: Boolean
) {
    TYPING_SPEED(true),
    CORRECTION_RATIO(true),
    SCROLL_VARIABILITY(true),
    APP_SWITCH_COUNT(false)
}
