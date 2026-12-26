package com.sunderiya.burnoutdetector.analysis

import com.sunderiya.burnoutdetector.baseline.FeatureType
import com.sunderiya.burnoutdetector.baseline.FeatureWindow
import com.sunderiya.burnoutdetector.data.local.entity.InteractionWindow

object WindowFeatureMapper {

    fun toFeatureWindow(
        window: InteractionWindow
    ): FeatureWindow {

        return FeatureWindow(
            startTimeMs = window.startTime,
            endTimeMs = window.endTime,
            isComplete = window.isComplete,
            values = mapOf(
                FeatureType.TYPING_SPEED to
                    window.typingSpeed,

                FeatureType.CORRECTION_RATIO to
                    window.correctionRatio,

                FeatureType.SCROLL_VARIABILITY to
                    window.scrollVariability,

                FeatureType.APP_SWITCH_COUNT to
                    window.appSwitchCount.toDouble()
            )
        )
    }
}
