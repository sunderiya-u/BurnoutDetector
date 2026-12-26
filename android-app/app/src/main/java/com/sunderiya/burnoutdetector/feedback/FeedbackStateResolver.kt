package com.sunderiya.burnoutdetector.feedback

import com.sunderiya.burnoutdetector.analysis.AnalysisResult
import com.sunderiya.burnoutdetector.baseline.BaselineStatus
import com.sunderiya.burnoutdetector.detection.DetectionStatus

object FeedbackStateResolver {

    fun resolveReal(
        availability: MonitoringAvailability,
        analysis: AnalysisResult?
    ): FeedbackState {

        return when (availability) {

            MonitoringAvailability.LIVE_COLLECTION_DISABLED ->
                FeedbackState(
                    FeedbackStatus.LIVE_COLLECTION_DISABLED
                )

            MonitoringAvailability.PAUSED ->
                FeedbackState(
                    FeedbackStatus.MONITORING_PAUSED
                )

            MonitoringAvailability.WAITING_FOR_SERVICE ->
                FeedbackState(
                    FeedbackStatus.WAITING_FOR_MONITORING
                )

            MonitoringAvailability.ACTIVE ->
                resolveAnalysis(analysis, isDemo = false)
        }
    }

    fun resolveDemo(
        analysis: AnalysisResult
    ): FeedbackState {
        return resolveAnalysis(analysis, isDemo = true)
    }

    private fun resolveAnalysis(
        analysis: AnalysisResult?,
        isDemo: Boolean
    ): FeedbackState {

        if (analysis == null) {
            return FeedbackState(
                status = FeedbackStatus.ANALYSIS_PENDING,
                isDemo = isDemo
            )
        }

        val baseline = analysis.baseline
        val latest = analysis.latestDetection

        val readyFeatures =
            baseline.featureStatistics.count { (feature, stats) ->
                feature.isPrimary && stats.isScorable
            }

        val status = when (baseline.status) {

            BaselineStatus.NOT_STARTED ->
                FeedbackStatus.BASELINE_NOT_STARTED

            BaselineStatus.LEARNING ->
                FeedbackStatus.BASELINE_LEARNING

            BaselineStatus.INSUFFICIENT_DATA ->
                FeedbackStatus.INSUFFICIENT_DATA

            BaselineStatus.READY ->
                when (latest?.status) {

                    null ->
                        FeedbackStatus.AWAITING_EVALUATION

                    DetectionStatus.NO_COMBINED_ANOMALY ->
                        FeedbackStatus.NO_COMBINED_ANOMALY

                    DetectionStatus.UNUSUAL_BEHAVIOR ->
                        FeedbackStatus.UNUSUAL_BEHAVIOR

                    else ->
                        FeedbackStatus.INSUFFICIENT_DATA
                }
        }

        return FeedbackState(
            status = status,
            isDemo = isDemo,
            calibrationWindowCount =
                baseline.eligibleWindowCount,
            readyPrimaryFeatureCount = readyFeatures,
            scorablePrimaryCount =
                latest?.scorablePrimaryCount,
            flaggedPrimaryCount =
                latest?.flaggedPrimaryCount,
            latestWindowEndMs =
                latest?.windowEndTimeMs
        )
    }
}
