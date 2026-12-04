package skywa1ker404.absencium.domain

/** The study timer's state: whether a focus round is on, the seconds left (or counted up for the stopwatch), and the finished rounds. */
data class TimerState(val focus: Boolean, val left: Int, val running: Boolean, val rounds: Int)

/**
 * Moves a running timer forward by [seconds] of real time, however long the app was away or the phone was asleep, so the clock on
 * screen is the true one: rounds that ended meanwhile are counted and the focus and break rounds alternate. A break-only timer
 * stops at zero. A paused timer does not move.
 */
fun TimerState.advance(seconds: Int, stopwatch: Boolean, breakOnly: Boolean, focusSeconds: Int, breakSeconds: Int): TimerState {
    if (!running || seconds <= 0) return this
    if (stopwatch) return copy(left = left + seconds)
    var state = this
    var remaining = seconds
    var guard = 0
    while (remaining > 0 && state.running && guard++ < 10_000) {
        if (state.left > remaining) {
            state = state.copy(left = state.left - remaining)
            remaining = 0
        } else {
            remaining -= state.left
            state = if (breakOnly) {
                state.copy(left = 0, running = false)
            } else {
                val nextFocus = !state.focus
                state.copy(
                    focus = nextFocus,
                    rounds = if (state.focus) state.rounds + 1 else state.rounds,
                    left = (if (nextFocus) focusSeconds else breakSeconds).coerceAtLeast(1),
                )
            }
        }
    }
    return state
}
