package skywa1ker404.absencium.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FocusTimerTest {
    private val start = TimerState(focus = true, left = 100, running = true, rounds = 0)

    @Test
    fun countsDownWithinARound() {
        assertEquals(40, start.advance(60, stopwatch = false, breakOnly = false, focusSeconds = 100, breakSeconds = 50).left)
    }

    @Test
    fun roundsAlternateWhileTheAppWasAway() {
        // 100 focus, 50 break, then 30 into the next focus round.
        val after = start.advance(180, stopwatch = false, breakOnly = false, focusSeconds = 100, breakSeconds = 50)
        assertEquals(true, after.focus)
        assertEquals(70, after.left)
        assertEquals(1, after.rounds)
    }

    @Test
    fun aBreakOnlyTimerStopsAtZero() {
        val after = TimerState(focus = false, left = 30, running = true, rounds = 0).advance(500, stopwatch = false, breakOnly = true, focusSeconds = 100, breakSeconds = 50)
        assertEquals(0, after.left)
        assertFalse(after.running)
    }

    @Test
    fun theStopwatchCountsUpAndAPausedTimerStaysPut() {
        assertEquals(75, TimerState(true, 60, true, 0).advance(15, stopwatch = true, breakOnly = false, focusSeconds = 100, breakSeconds = 50).left)
        assertEquals(100, start.copy(running = false).advance(60, stopwatch = false, breakOnly = false, focusSeconds = 100, breakSeconds = 50).left)
    }
}
