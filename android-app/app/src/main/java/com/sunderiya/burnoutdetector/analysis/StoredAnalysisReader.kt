package com.sunderiya.burnoutdetector.analysis

import android.content.Context
import com.sunderiya.burnoutdetector.data.DatabaseCoordinator
import com.sunderiya.burnoutdetector.monitoring.MonitoringRuntimeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object StoredAnalysisReader {

    private val coordinator = AnalysisCoordinator()

    suspend fun read(
        context: Context,
        session: Long
    ): AnalysisResult? {

        if (!MonitoringRuntimeState.isActive(session)) {
            return null
        }

        val windows = DatabaseCoordinator.withRepository(
            context
        ) { repository ->

            if (MonitoringRuntimeState.isActive(session)) {
                repository.getAllWindows()
            } else {
                null
            }
        } ?: return null

        if (!MonitoringRuntimeState.isActive(session)) {
            return null
        }

        val result = withContext(Dispatchers.Default) {

            coordinator.analyze(
                windows = windows,
                asOfTimeMs = System.currentTimeMillis()
            )
        }

        return if (MonitoringRuntimeState.isActive(session)) {
            result
        } else {
            null
        }
    }
}
