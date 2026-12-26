package com.sunderiya.burnoutdetector.assessment

data class AssessmentConfig(
    val reminderHours: List<Int> =
        listOf(9, 13, 17, 21),

    val reminderWindowMinutes: Int = 30
) {
    init {
        require(reminderHours.size in 3..5)

        require(
            reminderHours.all { it in 0..23 }
        )

        require(
            reminderHours.distinct() == reminderHours.sorted()
        )

        require(
            reminderWindowMinutes in 1..60
        )
    }
}
