package skywa1ker404.absencium.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.AttendanceEntity
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.data.db.SubjectEntity
import skywa1ker404.absencium.data.db.TimetableEntity

class PastAttendanceTest {
    // Monday 2 November 2026 to Friday 6 November, one subject every weekday.
    private val subject = SubjectEntity(id = 1, name = "Anatomy")
    private val slots = listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY).map {
        TimetableEntity(dayOfWeek = it, subjectId = 1, startTime = LocalTime.of(9, 0), endTime = LocalTime.of(10, 0))
    }
    private val data = CalendarData(subjects = listOf(subject), timetable = slots)
    private val today = LocalDate.of(2026, 11, 9) // a Monday: yesterday is a Sunday off, the week before is the range

    @Test
    fun latestDaysArePresentAndEarlierOnesAbsent() {
        val plan = data.planPastAttendance(since = LocalDate.of(2026, 11, 2), presentDays = 3, today = today)
        assertEquals(5, plan.lectureDays)
        assertEquals(3, plan.present)
        assertEquals(2, plan.absent)
        // Friday, Thursday and Wednesday are the latest three.
        assertEquals(LocalDate.of(2026, 11, 6), plan.days.first().date)
        assertEquals(AttendanceStatus.PRESENT, plan.days[2].status)
        assertEquals(AttendanceStatus.ABSENT, plan.days[3].status)
    }

    @Test
    fun existingMarksAreKept() {
        val withMark = data.copy(attendance = listOf(AttendanceEntity(subjectId = 1, date = LocalDate.of(2026, 11, 5), status = AttendanceStatus.ABSENT)))
        val plan = withMark.planPastAttendance(LocalDate.of(2026, 11, 2), presentDays = 5, today = today)
        assertEquals(1, plan.kept)
        assertEquals(4, plan.days.size)
        assertTrue(plan.days.none { it.date == LocalDate.of(2026, 11, 5) })
    }

    @Test
    fun nothingBetweenWhenTheDateIsNotBeforeToday() {
        val plan = data.planPastAttendance(today, presentDays = 2, today = today)
        assertEquals(0, plan.lectureDays)
        assertTrue(plan.days.isEmpty())
    }
}
