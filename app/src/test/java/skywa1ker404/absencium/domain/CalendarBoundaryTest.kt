package skywa1ker404.absencium.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.AttendanceEntity
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.data.db.HolidayEntity
import skywa1ker404.absencium.data.db.SubjectEntity
import skywa1ker404.absencium.data.db.TimetableEntity

/** Month ends, year ends, the leap day, holidays and rounding, so the counts stay right where the calendar is awkward. */
class CalendarBoundaryTest {
    private fun d(text: String) = LocalDate.parse(text)
    private fun mark(date: String, status: AttendanceStatus) = AttendanceEntity(subjectId = 1, date = d(date), status = status)
    private fun slot(day: DayOfWeek) = TimetableEntity(dayOfWeek = day, subjectId = 1, startTime = LocalTime.of(9, 0), endTime = LocalTime.of(10, 0))
    private val maths = SubjectEntity(id = 1, name = "Maths")

    @Test fun theLeapDayIsALectureDayAndBelongsToFebruary() {
        // 29 February 2028 is a Tuesday.
        val data = CalendarData(
            subjects = listOf(maths),
            timetable = listOf(slot(DayOfWeek.TUESDAY)),
            attendance = listOf(mark("2028-02-29", AttendanceStatus.PRESENT), mark("2028-03-01", AttendanceStatus.ABSENT)),
        )
        assertEquals(DayOfWeek.TUESDAY, d("2028-02-29").dayOfWeek)
        assertEquals(1, data.lecturesOn(d("2028-02-29")).size)
        val months = data.monthlyAttendance(1, d("2028-03-05"), months = 2)
        assertEquals(listOf(YearMonth.of(2028, 2), YearMonth.of(2028, 3)), months.map { it.month })
        assertEquals(1, months[0].held)
        assertEquals(100.0, months[0].percent!!, 0.001)
        assertEquals(0.0, months[1].percent!!, 0.001)
    }

    @Test fun aHolidayOnTheLeapDayRemovesItsLectures() {
        val data = CalendarData(
            subjects = listOf(maths),
            timetable = listOf(slot(DayOfWeek.TUESDAY)),
            holidays = listOf(HolidayEntity(date = d("2028-02-29"), title = "Leap day off")),
        )
        assertTrue(data.lecturesOn(d("2028-02-29")).isEmpty())
    }

    @Test fun theStripCrossesTheNewYear() {
        val data = CalendarData(subjects = listOf(maths), attendance = listOf(mark("2026-12-31", AttendanceStatus.PRESENT), mark("2027-01-01", AttendanceStatus.ABSENT)))
        val months = data.monthlyAttendance(1, d("2027-01-02"), months = 3)
        assertEquals(listOf(YearMonth.of(2026, 11), YearMonth.of(2026, 12), YearMonth.of(2027, 1)), months.map { it.month })
        assertEquals(100.0, months[1].percent!!, 0.001)
        assertEquals(0.0, months[2].percent!!, 0.001)
    }

    @Test fun lastDayOfAMonthStaysInThatMonth() {
        val data = CalendarData(subjects = listOf(maths), attendance = listOf(mark("2026-10-31", AttendanceStatus.PRESENT), mark("2026-11-01", AttendanceStatus.PRESENT)))
        val months = data.monthlyAttendance(1, d("2026-11-30"), months = 2)
        assertEquals(1, months[0].held)
        assertEquals(1, months[1].held)
    }

    @Test fun nextLectureLooksAcrossTheYearEnd() {
        val data = CalendarData(subjects = listOf(maths), timetable = listOf(slot(DayOfWeek.FRIDAY)))
        val next = data.nextLecture(d("2026-12-31").atTime(12, 0))
        assertEquals(d("2027-01-01"), next!!.first)
    }

    @Test fun percentagesAreNotRoundedEarly() {
        val data = CalendarData(
            subjects = listOf(maths),
            attendance = listOf(mark("2026-10-05", AttendanceStatus.PRESENT), mark("2026-10-06", AttendanceStatus.PRESENT), mark("2026-10-07", AttendanceStatus.ABSENT)),
        )
        val overall = data.subjectAttendance().overall()
        assertEquals(2, overall.present)
        assertEquals(3, overall.held)
        assertEquals(66.6667, overall.percent!!, 0.001)
    }
}

class ExamDayLecturesTest {
    private fun d(text: String) = LocalDate.parse(text)
    private val maths = SubjectEntity(id = 1, name = "Maths")
    private val slot = TimetableEntity(dayOfWeek = DayOfWeek.MONDAY, subjectId = 1, startTime = LocalTime.of(9, 0), endTime = LocalTime.of(10, 0))

    private fun exam(date: String) = skywa1ker404.absencium.data.db.ExamEntity(subjectId = 1, title = "Test", date = d(date))

    @Test fun onlyUpcomingExamDaysWithALectureCount() {
        // Mondays: 2026-12-07, 2026-12-14. Tuesday 2026-12-08 has no lecture.
        val data = CalendarData(
            subjects = listOf(maths), timetable = listOf(slot),
            exams = listOf(exam("2026-11-30"), exam("2026-12-07"), exam("2026-12-08"), exam("2026-12-07")),
        )
        assertEquals(1, data.lecturesOnExamDays(1, d("2026-12-04")))
    }

    @Test fun aHolidayExamDayHasNoLectures() {
        val data = CalendarData(
            subjects = listOf(maths), timetable = listOf(slot), exams = listOf(exam("2026-12-14")),
            holidays = listOf(HolidayEntity(date = d("2026-12-14"), title = "Closed")),
        )
        assertEquals(0, data.lecturesOnExamDays(1, d("2026-12-04")))
    }
}
