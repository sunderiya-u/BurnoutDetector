package com.sunderiya.burnoutdetector.export

import com.sunderiya.burnoutdetector.data.local.entity.InteractionWindow
import com.sunderiya.burnoutdetector.data.local.entity.FatigueReport

data class ResearchExportSnapshot(
    val interactionWindows: List<InteractionWindow>,
    val fatigueReports: List<FatigueReport>,
    val createdAtMs: Long
) {
    init {
        require(createdAtMs >= 0L)
    }

    val isEmpty: Boolean
        get() = interactionWindows.isEmpty() &&
            fatigueReports.isEmpty()
}
