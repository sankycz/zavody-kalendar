package cz.zavodyaut.app

import cz.zavodyaut.app.model.ReviewPrompt
import cz.zavodyaut.app.model.ReviewState
import org.junit.Assert.assertEquals
import org.junit.Test

class ReviewPromptTest {
    private val day = 86_400_000L

    private fun addMany(count: Int, start: ReviewState, now: Long): Pair<ReviewState, List<Boolean>> {
        var state = start
        val asks = (1..count).map { ReviewPrompt.onFavoriteAdded(state, now).also { state = it.first }.second }
        return state to asks
    }

    @Test fun asksOnThirdFavorite() {
        val (state, asks) = addMany(3, ReviewState(), now = 1000 * day)
        assertEquals(listOf(false, false, true), asks)
        assertEquals(1, state.asked)
    }

    @Test fun waitsNinetyDaysBeforeAskingAgain() {
        val (afterFirst, _) = addMany(3, ReviewState(), now = 1000 * day)
        val (soon, soonAsks) = addMany(7, afterFirst, now = 1010 * day)
        assertEquals(false, soonAsks.any { it })
        val (_, later) = ReviewPrompt.onFavoriteAdded(soon, now = 1091 * day)
        assertEquals(true, later)
    }

    @Test fun stopsAfterThreeAsks() {
        val done = ReviewState(added = 30, asked = 3, lastAskedAt = 0)
        assertEquals(false, ReviewPrompt.onFavoriteAdded(done, now = 1000 * day).second)
    }
}
