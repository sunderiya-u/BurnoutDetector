package com.sunderiya.burnoutdetector.analysis

import com.sunderiya.burnoutdetector.baseline.FeatureType
import com.sunderiya.burnoutdetector.data.local.entity.InteractionWindow
import org.junit.Assert.*
import org.junit.Test

class WindowFeatureMapperTest {

    private fun sampleWindow(): InteractionWindow {
        return InteractionWindow(
            startTime = 0L,
            endTime = 300_000L,
            utcOffsetMinutes = 0,
            monitoredMs = 300_000L,
            isComplete = true,
            eventCount = 40,
            invalidEventCount = 0,
            typedCharCount = 30,
            deletionCount = 3,
            replacementCount = 0,
            activeTypingMs = 15_000L,
            typingSpeed = 120.0,
            correctionRatio = 3.0 / 33.0,
            scrollGestureCount = 2,
            scrollActiveMs = 400L,
            scrollVariability = 35.0,
            scrollDistancePx = null,
            appSwitchCount = 2
        )
    }

    @Test
    fun mapsBehavioralFeaturesCorrectly() {
        val result = WindowFeatureMapper.toFeatureWindow(
            sampleWindow()
        )

        assertEquals(0L, result.startTimeMs)
        assertEquals(300_000L, result.endTimeMs)
        assertTrue(result.isComplete)

        assertEquals(
            120.0,
            result.values[FeatureType.TYPING_SPEED]!!,
            0.0001
        )

        assertEquals(
            3.0 / 33.0,
            result.values[FeatureType.CORRECTION_RATIO]!!,
            0.0001
        )

        assertEquals(
            35.0,
            result.values[FeatureType.SCROLL_VARIABILITY]!!,
            0.0001
        )

        assertEquals(
            2.0,
            result.values[FeatureType.APP_SWITCH_COUNT]!!,
            0.0001
        )
    }

    @Test
    fun preservesMissingValuesAndCompleteness() {
        val result = WindowFeatureMapper.toFeatureWindow(
            sampleWindow().copy(
                isComplete = false,
                typingSpeed = null,
                correctionRatio = null,
                scrollVariability = null,
                appSwitchCount = 0
            )
        )

        assertFalse(result.isComplete)
        assertNull(result.values[FeatureType.TYPING_SPEED])
        assertNull(result.values[FeatureType.CORRECTION_RATIO])
        assertNull(result.values[FeatureType.SCROLL_VARIABILITY])

        assertEquals(
            0.0,
            result.values[FeatureType.APP_SWITCH_COUNT]!!,
            0.0001
        )
    }
}
