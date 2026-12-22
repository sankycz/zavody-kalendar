package cz.zavodyaut.app.model

/**
 * When to ask for a rating in Google Play (In-App Review): after the 3rd, 10th and 25th race
 * added to favorites, at most once in 90 days. Google decides whether the dialog really shows.
 */
data class ReviewState(val added: Int = 0, val asked: Int = 0, val lastAskedAt: Long = 0)

object ReviewPrompt {
    private val THRESHOLDS = listOf(3, 10, 25)
    private const val MIN_DAYS_BETWEEN = 90L

    /** New state after a race was added to favorites, and whether to ask now. */
    fun onFavoriteAdded(state: ReviewState, now: Long): Pair<ReviewState, Boolean> {
        val added = state.added + 1
        val threshold = THRESHOLDS.getOrNull(state.asked)
        val tooSoon = state.asked > 0 && now - state.lastAskedAt < MIN_DAYS_BETWEEN * 86_400_000
        if (threshold == null || added < threshold || tooSoon) return state.copy(added = added) to false
        return ReviewState(added, state.asked + 1, now) to true
    }
}
