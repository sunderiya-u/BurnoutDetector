package com.sunderiya.burnoutdetector.assessment

import android.content.Context
import com.sunderiya.burnoutdetector.data.DatabaseCoordinator
import com.sunderiya.burnoutdetector.data.local.entity.FatigueReport
import java.util.TimeZone

internal object AssessmentStorage {

    suspend fun saveSelfAssessment(
        context: Context,
        score: Int,
        privacyGeneration: Long,
        respondedAtMs: Long = System.currentTimeMillis()
    ): Long? {

        require(KssScale.isValid(score))
        require(respondedAtMs >= 0L)

        return DatabaseCoordinator.withConsentedRepository(
            context,
            privacyGeneration
        ) { repository ->

            repository.saveFatigueReport(
                FatigueReport(
                    promptedAt = null,
                    respondedAt = respondedAtMs,
                    utcOffsetMinutes =
                        offsetMinutes(respondedAtMs),
                    kssScore = score
                )
            )
        }
    }

    suspend fun createScheduledPrompt(
        context: Context,
        privacyGeneration: Long,
        displayedAtMs: Long,
        slotStartMs: Long,
        slotEndMs: Long
    ): Long? {

        require(slotStartMs >= 0L)
        require(slotEndMs > slotStartMs)
        require(displayedAtMs >= slotStartMs)
        require(displayedAtMs < slotEndMs)

        return DatabaseCoordinator.withConsentedRepository(
            context,
            privacyGeneration
        ) { repository ->

            val alreadyDisplayed =
                repository.getAllFatigueReports().any { report ->

                    val promptedAt = report.promptedAt

                    promptedAt != null &&
                        promptedAt >= slotStartMs &&
                        promptedAt < slotEndMs
                }

            if (alreadyDisplayed) {
                return@withConsentedRepository null
            }

            repository.saveFatigueReport(
                FatigueReport(
                    promptedAt = displayedAtMs,
                    respondedAt = null,
                    utcOffsetMinutes =
                        offsetMinutes(displayedAtMs),
                    kssScore = null
                )
            )
        }
    }

    suspend fun savePromptResponse(
        context: Context,
        promptId: Long,
        score: Int,
        privacyGeneration: Long,
        respondedAtMs: Long = System.currentTimeMillis()
    ): Boolean {

        require(promptId > 0L)
        require(KssScale.isValid(score))
        require(respondedAtMs >= 0L)

        return DatabaseCoordinator.withConsentedRepository(
            context,
            privacyGeneration
        ) { repository ->

            repository.recordFatigueResponse(
                id = promptId,
                respondedAt = respondedAtMs,
                score = score,
                offsetMinutes = offsetMinutes(respondedAtMs)
            )

        } ?: false
    }

    suspend fun readReports(
        context: Context,
        privacyGeneration: Long
    ): List<FatigueReport>? {

        return DatabaseCoordinator.withConsentedRepository(
            context,
            privacyGeneration
        ) { repository ->

            repository.getAllFatigueReports()
        }
    }

    private fun offsetMinutes(timestampMs: Long): Int {

        return TimeZone.getDefault()
            .getOffset(timestampMs) / 60_000
    }
}
