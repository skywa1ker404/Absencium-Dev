package skywa1ker404.absencium.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.AttendanceEntity
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.data.db.LectureType
import skywa1ker404.absencium.data.db.SubjectEntity
import skywa1ker404.absencium.data.db.TimetableEntity

class WeightedAttendanceTest {
    private val monday = LocalDate.of(2026, 11, 2)
    private val tuesday = LocalDate.of(2026, 11, 3)

    private fun data(practicalWeight: Int = 1, unitMinutes: Int = 0) = CalendarData(
        subjects = listOf(SubjectEntity(id = 1, name = "Anatomy")),
        timetable = listOf(
            TimetableEntity(dayOfWeek = DayOfWeek.MONDAY, subjectId = 1, startTime = LocalTime.of(9, 0), endTime = LocalTime.of(10, 0)),
            TimetableEntity(dayOfWeek = DayOfWeek.TUESDAY, subjectId = 1, startTime = LocalTime.of(9, 0), endTime = LocalTime.of(11, 30), type = LectureType.LAB),
        ),
        attendance = listOf(
            AttendanceEntity(subjectId = 1, date = monday, status = AttendanceStatus.PRESENT),
            AttendanceEntity(subjectId = 1, date = tuesday, status = AttendanceStatus.ABSENT),
        ),
        practicalWeight = practicalWeight,
        attendanceUnitMinutes = unitMinutes,
    )

    @Test
    fun everyRecordIsOneByDefault() {
        val item = data().subjectAttendance().single()
        assertEquals(1, item.present)
        assertEquals(1, item.absent)
    }

    @Test
    fun aLabCountsItsWeight() {
        val item = data(practicalWeight = 3).subjectAttendance().single()
        assertEquals(1, item.present)
        assertEquals(3, item.absent)
    }

    @Test
    fun aClassCountsItsLengthInUnits() {
        // 60 minutes is 1 unit and 150 minutes is 2.5, rounded to 3, at one unit an hour.
        val item = data(unitMinutes = 60).subjectAttendance().single()
        assertEquals(1, item.present)
        assertEquals(3, item.absent)
    }

    @Test
    fun weightsAndUnitsMultiplyAndFeedTheMonthlyHistory() {
        val item = data(practicalWeight = 2, unitMinutes = 60).subjectAttendance().single()
        assertEquals(6, item.absent)
        val november = data(practicalWeight = 2, unitMinutes = 60).monthlyAttendance(1, LocalDate.of(2026, 11, 10), months = 1).single()
        assertEquals(1, november.present)
        assertEquals(7, november.held)
    }
}
