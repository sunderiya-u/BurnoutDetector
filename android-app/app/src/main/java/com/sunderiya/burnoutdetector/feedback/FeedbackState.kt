package com.sunderiya.burnoutdetector.feedback

enum class MonitoringAvailability {
    LIVE_COLLECTION_DISABLED,
    PAUSED,
    WAITING_FOR_SERVICE,
    ACTIVE
}

enum class FeedbackStatus {
    LIVE_COLLECTION_DISABLED,
    MONITORING_PAUSED,
    WAITING_FOR_MONITORING,
    ANALYSIS_PENDING,
    ANALYSIS_ERROR,
    BASELINE_NOT_STARTED,
    BASELINE_LEARNING,
    INSUFFICIENT_DATA,
    AWAITING_EVALUATION,
    NO_COMBINED_ANOMALY,
    UNUSUAL_BEHAVIOR
}

data class FeedbackState(
    val status: FeedbackStatus,
    val isDemo: Boolean = false,
    val calibrationWindowCount: Int? = null,
    val readyPrimaryFeatureCount: Int? = null,
    val scorablePrimaryCount: Int? = null,
    val flaggedPrimaryCount: Int? = null,
    val latestWindowEndMs: Long? = null
)
