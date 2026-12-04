package skywa1ker404.absencium.domain

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeekStartTest {
    @After fun reset() { WeekStart.chosen = null }

    @Test fun chosenDayDecidesTheWeekStart() {
        // 2026-12-04 is a Friday.
        val friday = LocalDate.parse("2026-12-04")
        assertEquals(LocalDate.parse("2026-11-30"), WeekStart.startOf(friday, DayOfWeek.MONDAY))
        assertEquals(LocalDate.parse("2026-11-29"), WeekStart.startOf(friday, DayOfWeek.SUNDAY))
        assertEquals(LocalDate.parse("2026-11-28"), WeekStart.startOf(friday, DayOfWeek.SATURDAY))
    }

    @Test fun aWeekStartingDayStaysItself() {
        val monday = LocalDate.parse("2026-11-30")
        assertEquals(monday, WeekStart.startOf(monday, DayOfWeek.MONDAY))
    }

    @Test fun settingTextIsParsedAndEmptyFollowsThePhone() {
        assertEquals(DayOfWeek.SATURDAY, WeekStart.parse("SATURDAY"))
        assertNull(WeekStart.parse(""))
        assertNull(WeekStart.parse("someday"))
        WeekStart.chosen = DayOfWeek.WEDNESDAY
        assertEquals(DayOfWeek.WEDNESDAY, WeekStart.first())
    }

    @Test fun weekStartCrossesTheYear() {
        assertEquals(LocalDate.parse("2026-12-28"), WeekStart.startOf(LocalDate.parse("2027-01-01"), DayOfWeek.MONDAY))
    }
}
