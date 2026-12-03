package skywa1ker404.absencium.domain

import java.time.LocalDate
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.AttendanceStatus

/** One earlier day to fill: [subjectIds] are the subjects with a lecture that day and no mark yet. */
data class PastDay(val date: LocalDate, val status: AttendanceStatus, val subjectIds: List<Long>)

/**
 * What filling the past would do, for the preview before anything is saved.
 * [lectureDays] counts the days with lectures between the chosen date and yesterday; [days] are the ones that get new marks.
 */
data class PastPlan(val days: List<PastDay>, val lectureDays: Int, val present: Int, val absent: Int, val kept: Int)

/**
 * Fills backwards from yesterday using the weekly timetable: the latest [presentDays] days that had lectures (holidays and
 * weekends off do not count) are Present, the earlier ones since [since] are Absent. Days or subjects that already have a mark are kept.
 */
fun CalendarData.planPastAttendance(since: LocalDate, presentDays: Int, today: LocalDate): PastPlan {
    val marked = attendance.mapTo(HashSet()) { it.subjectId to it.date }
    val days = ArrayList<PastDay>()
    var lectureDays = 0
    var kept = 0
    var date = today.minusDays(1)
    while (!date.isBefore(since)) {
        val lectures = lecturesOn(date)
        if (lectures.isNotEmpty()) {
            val status = if (lectureDays < presentDays) AttendanceStatus.PRESENT else AttendanceStatus.ABSENT
            lectureDays++
            val open = lectures.map { it.subject.id }.distinct().filter { (it to date) !in marked }
            if (open.isEmpty()) kept++ else days += PastDay(date, status, open)
        }
        date = date.minusDays(1)
    }
    return PastPlan(
        days = days,
        lectureDays = lectureDays,
        present = days.count { it.status == AttendanceStatus.PRESENT },
        absent = days.count { it.status == AttendanceStatus.ABSENT },
        kept = kept,
    )
}
