package skywa1ker404.absencium.domain

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.AttendanceEntity
import skywa1ker404.absencium.data.db.AttendanceStatus

class MonthlyAttendanceTest {
    private fun row(subject: Long, date: String, status: AttendanceStatus) = AttendanceEntity(subjectId = subject, date = LocalDate.parse(date), status = status)

    @Test
    fun countsPresentAndHeldPerMonthOldestFirst() {
        val data = CalendarData(
            attendance = listOf(
                row(1, "2026-10-05", AttendanceStatus.PRESENT),
                row(1, "2026-10-06", AttendanceStatus.ABSENT),
                row(1, "2026-10-07", AttendanceStatus.CANCELLED),
                row(1, "2026-10-08", AttendanceStatus.EXCUSED),
                row(1, "2026-11-02", AttendanceStatus.PRESENT),
                row(2, "2026-11-02", AttendanceStatus.ABSENT),
                row(1, "2026-11-20", AttendanceStatus.ABSENT), // after today: ignored
            ),
        )
        val months = data.monthlyAttendance(1, LocalDate.parse("2026-11-10"), months = 3)
        assertEquals(listOf(YearMonth.of(2026, 9), YearMonth.of(2026, 10), YearMonth.of(2026, 11)), months.map { it.month })
        assertNull(months[0].percent)
        assertEquals(1, months[1].present)
        assertEquals(2, months[1].held)
        assertEquals(50.0, months[1].percent!!, 0.001)
        assertEquals(100.0, months[2].percent!!, 0.001)
    }
}
