package com.sunderiya.burnoutdetector.assessment

object KssScale {

    const val MIN_SCORE = 1
    const val MAX_SCORE = 9

    val scores: IntRange
        get() = MIN_SCORE..MAX_SCORE

    fun isValid(score: Int): Boolean {
        return score in scores
    }
}
