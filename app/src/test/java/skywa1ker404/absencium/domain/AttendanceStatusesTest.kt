package skywa1ker404.absencium.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.AttendanceEntity
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.data.db.SubjectEntity

class AttendanceStatusesTest {
    @Test
    fun extraCountsAsPresentAndBunkedAsAbsent() {
        assertTrue(AttendanceStatus.EXTRA.countsPresent())
        assertTrue(AttendanceStatus.BUNKED.countsAbsent())
        listOf(AttendanceStatus.CANCELLED, AttendanceStatus.EXCUSED).forEach {
            assertFalse(it.countsPresent())
            assertFalse(it.countsAbsent())
        }
    }

    @Test
    fun subjectTotalsKeepExtraAndBunkedInsidePresentAndAbsent() {
        fun row(day: Int, status: AttendanceStatus) = AttendanceEntity(subjectId = 1, date = LocalDate.of(2026, 11, day), status = status)
        val data = CalendarData(
            subjects = listOf(SubjectEntity(id = 1, name = "Anatomy")),
            attendance = listOf(
                row(2, AttendanceStatus.PRESENT), row(3, AttendanceStatus.EXTRA), row(4, AttendanceStatus.ABSENT),
                row(5, AttendanceStatus.BUNKED), row(6, AttendanceStatus.CANCELLED), row(9, AttendanceStatus.EXCUSED),
            ),
        )
        val item = data.subjectAttendance().single()
        assertEquals(2, item.present)
        assertEquals(2, item.absent)
        assertEquals(4, item.held)
        assertEquals(1, item.extra)
        assertEquals(1, item.bunked)
        assertEquals(1, item.cancelled)
        assertEquals(50.0, item.percent!!, 0.001)
    }
}
