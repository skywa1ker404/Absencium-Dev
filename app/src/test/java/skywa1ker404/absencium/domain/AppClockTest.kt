package skywa1ker404.absencium.domain

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class AppClockTest {
    @After
    fun reset() = AppClock.override(null)

    @Test
    fun readsTheOneFixedClock() {
        AppClock.override(Clock.fixed(Instant.parse("2028-02-29T21:00:00Z"), ZoneId.of("Asia/Kolkata")))
        // 21:00 UTC on the leap day is 02:30 on 1 March in India.
        assertEquals(LocalDate.of(2028, 3, 1), AppClock.today())
        assertEquals(2, AppClock.now().hour)
        assertEquals(Instant.parse("2028-02-29T21:00:00Z").toEpochMilli(), AppClock.millis())
    }

    @Test
    fun theLeapDayAndYearEndRollOverCorrectly() {
        AppClock.override(Clock.fixed(Instant.parse("2028-02-28T12:00:00Z"), ZoneId.of("UTC")))
        assertEquals(LocalDate.of(2028, 2, 29), AppClock.today().plusDays(1))
        assertEquals(LocalDate.of(2029, 1, 1), LocalDate.of(2028, 12, 31).plusDays(1))
        assertEquals(LocalDate.of(2028, 3, 1), AppClock.today().plusDays(2))
    }
}
