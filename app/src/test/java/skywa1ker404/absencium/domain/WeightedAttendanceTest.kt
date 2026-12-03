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

class SemesterOutlookTest {
    @Test
    fun saysHowManyMustBeAttended() {
        // 30 of 40 so far, 20 to come, goal 75%: 75% of 60 is 45, so 15 of the 20 must be attended and 5 can be missed.
        val outlook = semesterOutlook(present = 30, held = 40, left = 20, goal = 75)
        assertEquals(15, outlook.mustAttend)
        assertEquals(5, outlook.canMiss)
        assertEquals(true, outlook.reachable)
    }

    @Test
    fun saysWhenTheGoalCannotBeReached() {
        val outlook = semesterOutlook(present = 10, held = 30, left = 10, goal = 75)
        assertEquals(false, outlook.reachable)
        assertEquals(10, outlook.mustAttend)
    }

    @Test
    fun missingEverythingIsFineWhenAlreadyAboveTheGoal() {
        val outlook = semesterOutlook(present = 90, held = 100, left = 5, goal = 75)
        assertEquals(0, outlook.mustAttend)
        assertEquals(5, outlook.canMiss)
    }

    @Test
    fun recordsOutsideTheSemesterAreNotCounted() {
        val data = CalendarData(
            subjects = listOf(SubjectEntity(id = 1, name = "Anatomy")),
            attendance = listOf(
                AttendanceEntity(subjectId = 1, date = LocalDate.of(2026, 7, 1), status = AttendanceStatus.ABSENT),
                AttendanceEntity(subjectId = 1, date = LocalDate.of(2026, 9, 1), status = AttendanceStatus.PRESENT),
            ),
            semesterStart = LocalDate.of(2026, 8, 1),
        )
        val item = data.subjectAttendance().single()
        assertEquals(1, item.held)
        assertEquals(1, item.present)
    }
}

class WhatIfPercentTest {
    @Test
    fun missingAndAttendingMoveThePercent() {
        assertEquals(60.0, whatIfPercent(present = 6, held = 9, miss = 1, attend = 0)!!, 0.001)
        assertEquals(71.4, whatIfPercent(present = 6, held = 9, miss = 1, attend = 4)!!.let { Math.round(it * 10) / 10.0 }, 0.001)
        assertEquals(null, whatIfPercent(present = 0, held = 0, miss = 0, attend = 0))
    }
}

class ClosureAttendanceTest {
    @Test
    fun aDayMadeAHolidayNoLongerCountsExceptExtraClasses() {
        val day = LocalDate.of(2026, 11, 4)
        val data = CalendarData(
            subjects = listOf(SubjectEntity(id = 1, name = "Anatomy")),
            attendance = listOf(
                AttendanceEntity(subjectId = 1, date = day, status = AttendanceStatus.ABSENT),
                AttendanceEntity(subjectId = 1, date = LocalDate.of(2026, 11, 5), status = AttendanceStatus.PRESENT),
                AttendanceEntity(subjectId = 1, date = day, status = AttendanceStatus.EXTRA),
            ),
            holidays = listOf(skywa1ker404.absencium.data.db.HolidayEntity(date = day, title = "Closed", autoSkip = true)),
        )
        val item = data.subjectAttendance().single()
        assertEquals(2, item.present)
        assertEquals(0, item.absent)
    }
}
