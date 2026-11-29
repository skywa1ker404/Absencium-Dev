package skywa1ker404.absencium.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DueLabelTest {
    private val today = LocalDate.of(2026, 11, 29)

    @Test
    fun readsRelativeToToday() {
        assertEquals("Due today", dueLabel(today, today, false))
        assertEquals("Due tomorrow", dueLabel(today.plusDays(1), today, false))
        assertEquals("1 day late", dueLabel(today.minusDays(1), today, false))
        assertEquals("3 days late", dueLabel(today.minusDays(3), today, false))
    }

    @Test
    fun farDateKeepsTheDayAndSaysHowFar() {
        val label = dueLabel(today.plusDays(5), today, false)
        assertTrue(label, label.startsWith("Due ") && label.endsWith("(in 5 days)"))
    }

    @Test
    fun aFinishedToDoIsNeverLate() {
        val past = today.minusDays(9)
        assertEquals(past.pretty(), dueLabel(past, today, true))
    }
}
