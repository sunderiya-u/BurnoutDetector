package com.sunderiya.burnoutdetector.export

import android.content.Context
import com.sunderiya.burnoutdetector.data.DatabaseCoordinator

internal object ResearchExportReader {

    suspend fun read(
        context: Context,
        privacyGeneration: Long
    ): ResearchExportSnapshot? {

        return DatabaseCoordinator.withConsentedRepository(
            context,
            privacyGeneration
        ) { repository ->

            val windows =
                repository.getAllWindows().toList()

            val reports =
                repository.getAllFatigueReports().toList()

            ResearchExportSnapshot(
                interactionWindows = windows,
                fatigueReports = reports,
                createdAtMs = System.currentTimeMillis()
            )
        }
    }
}
