package skywa1ker404.absencium.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StartsInLabelTest {
    @Test
    fun readsMinutesThenHours() {
        assertEquals("Starting now", startsInLabel(0))
        assertEquals("Starts in 1 min", startsInLabel(1))
        assertEquals("Starts in 25 min", startsInLabel(25))
        assertEquals("Starts in 1 h", startsInLabel(60))
        assertEquals("Starts in 1 h 30 min", startsInLabel(90))
        assertEquals("Starts in 3 h", startsInLabel(180))
    }
}
