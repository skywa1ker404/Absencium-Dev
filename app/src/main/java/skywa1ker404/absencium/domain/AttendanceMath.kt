package skywa1ker404.absencium.domain

import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.AttendanceEntity
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.data.db.LectureType
import skywa1ker404.absencium.data.db.SubjectEntity

/** Attendance counts for one subject. Cancelled lectures are not counted as held. */
data class SubjectAttendance(
    val subject: SubjectEntity,
    val present: Int,
    val absent: Int,
    val cancelled: Int,
    /** Already inside [present]: extra classes attended. */
    val extra: Int = 0,
    /** Already inside [absent]: lectures skipped on purpose. */
    val bunked: Int = 0,
) {
    val held: Int get() = present + absent

    /** Null until at least one lecture has been held. */
    val percent: Double? get() = if (held == 0) null else present * 100.0 / held
}

/** The one what-if calculator: attendance after missing [miss] more lectures and attending [attend] more, null if nothing is held. */
fun whatIfPercent(present: Int, held: Int, miss: Int, attend: Int): Double? {
    val total = held + miss + attend
    return if (total <= 0) null else (present + attend) * 100.0 / total
}

/**
 * How far above or below the threshold attendance is.
 * [canSkip] is how many more lectures can be missed while staying at or above the threshold.
 * [mustAttend] is how many lectures in a row must be attended to get back to the threshold.
 * At most one of them is above zero.
 */
data class Margin(val canSkip: Int, val mustAttend: Int)

fun attendanceMargin(present: Int, held: Int, thresholdPercent: Int): Margin {
    if (held == 0) return Margin(canSkip = 0, mustAttend = 0)
    // A goal of 100 % would divide by zero below, so it is treated as 99 %.
    val goal = thresholdPercent.coerceIn(1, 99)
    val surplus = 100 * present - goal * held
    return if (surplus >= 0) {
        Margin(canSkip = surplus / goal, mustAttend = 0)
    } else {
        // Smallest y with (present + y) * 100 >= goal * (held + y).
        val denominator = 100 - goal
        Margin(canSkip = 0, mustAttend = (-surplus + denominator - 1) / denominator)
    }
}

/**
 * How many lectures one logged record counts for. By default every record is 1. With a practical weight above 1 the day's practicals
 * and labs of that subject count that many each, and with a unit length above 0 each class counts as its minutes divided by that
 * (rounded, at least 1). An extra class, which has no timetable slot that day, is 1.
 */
internal fun CalendarData.slotWeight(slot: skywa1ker404.absencium.data.db.TimetableEntity): Int {
    if (practicalWeight <= 1 && attendanceUnitMinutes <= 0) return 1
    val minutes = java.time.Duration.between(slot.startTime, slot.endTime).toMinutes().toInt()
    val units = if (attendanceUnitMinutes > 0) ((minutes + attendanceUnitMinutes / 2) / attendanceUnitMinutes).coerceAtLeast(1) else 1
    val type = if (slot.type == LectureType.PRACTICAL || slot.type == LectureType.LAB) practicalWeight.coerceAtLeast(1) else 1
    return units * type
}

internal fun CalendarData.recordWeights(): (AttendanceEntity) -> Int {
    if (practicalWeight <= 1 && attendanceUnitMinutes <= 0) return { 1 }
    val perDay = timetable.groupBy { it.subjectId to it.dayOfWeek }.mapValues { (_, slots) -> slots.sumOf { slotWeight(it) } }
    return { record -> perDay[record.subjectId to record.date.dayOfWeek] ?: 1 }
}

/** True when [date] is inside the semester set in Settings; with no dates set every date is. */
fun CalendarData.inSemester(date: java.time.LocalDate): Boolean =
    (semesterStart == null || !date.isBefore(semesterStart)) && (semesterEnd == null || !date.isAfter(semesterEnd))

/**
 * The logged records that count. A day that was later made a holiday (a closure nobody planned) no longer counts, so marking it
 * does not have to be undone by hand; an extra class on such a day still does. With [onlyInSemester] the semester dates also apply.
 */
internal fun CalendarData.countedRecords(onlyInSemester: Boolean): List<AttendanceEntity> {
    val closed = holidays.filter { it.autoSkip }.mapTo(HashSet()) { it.date }
    return attendance.filter { record ->
        (!onlyInSemester || inSemester(record.date)) && (record.status == AttendanceStatus.EXTRA || record.date !in closed)
    }
}

/** What is left of the semester for one subject: [left] counted lectures still to come, how many of them must be attended, how many can be missed. */
data class SemesterOutlook(val left: Int, val mustAttend: Int, val canMiss: Int, val reachable: Boolean)

/** Pure arithmetic of the outlook: to end at [goal] percent after [left] more counted lectures, how many must be attended. */
fun semesterOutlook(present: Int, held: Int, left: Int, goal: Int): SemesterOutlook {
    val need = ((goal.coerceIn(1, 100) * (held + left) + 99) / 100 - present).coerceAtLeast(0)
    return if (need > left) SemesterOutlook(left, left, 0, reachable = false) else SemesterOutlook(left, need, left - need, reachable = true)
}

/**
 * The counted lectures still to come for [subjectId] from [today] (when not yet marked) to the semester's last day, skipping holidays
 * and weekends off; null when no end date is set or it has passed.
 */
fun CalendarData.lecturesLeft(subjectId: Long, today: java.time.LocalDate): Int? {
    val end = semesterEnd ?: return null
    if (end.isBefore(today)) return null
    val markedToday = attendance.any { it.subjectId == subjectId && it.date == today }
    var total = 0
    var date = if (markedToday) today.plusDays(1) else today
    while (!date.isAfter(end)) {
        total += lecturesOn(date).filter { it.subject.id == subjectId }.sumOf { slotWeight(it.slot) }
        date = date.plusDays(1)
    }
    return total
}

/**
 * How many of a subject's lectures (practicals and labs by their weight) fall on the days of exams from [today] on, so the what-if
 * can ask "what if I skip those?". Holidays and holiday weekends have no lectures, and with semester dates set only exams inside them count.
 */
fun CalendarData.lecturesOnExamDays(subjectId: Long, today: java.time.LocalDate): Int =
    exams.map { it.date }.distinct().filter { !it.isBefore(today) && inSemester(it) }
        .sumOf { date -> lecturesOn(date).filter { it.subject.id == subjectId }.sumOf { slotWeight(it.slot) } }

/** Attendance per active subject, counted from the logged records. */
fun CalendarData.subjectAttendance(): List<SubjectAttendance> {
    // One pass over the records instead of three passes per subject.
    val weight = recordWeights()
    val bySubject = countedRecords(onlyInSemester = true).groupBy { it.subjectId }
    return subjects.filter { it.isActive }.map { subject ->
        val entries = bySubject[subject.id].orEmpty()
        SubjectAttendance(
            subject = subject,
            present = entries.filter { it.status.countsPresent() }.sumOf(weight),
            absent = entries.filter { it.status.countsAbsent() }.sumOf(weight),
            cancelled = entries.count { it.status == AttendanceStatus.CANCELLED },
            extra = entries.filter { it.status == AttendanceStatus.EXTRA }.sumOf(weight),
            bunked = entries.filter { it.status == AttendanceStatus.BUNKED }.sumOf(weight),
        )
    }
}

/** Present and held lectures added up over all the given subjects. */
data class OverallAttendance(val present: Int, val held: Int) {
    val percent: Double? get() = if (held == 0) null else present * 100.0 / held
}

fun List<SubjectAttendance>.overall(): OverallAttendance =
    OverallAttendance(present = sumOf { it.present }, held = sumOf { it.held })

/** The word for a status in a sentence: "present", "absent", "cancelled" or "excused". */
fun attendanceWord(status: skywa1ker404.absencium.data.db.AttendanceStatus): String =
    if (status == AttendanceStatus.EXTRA) "extra class" else status.name.lowercase()

/** Attended, so it is in the percentage as present: Present and an extra class. */
fun AttendanceStatus.countsPresent(): Boolean = this == AttendanceStatus.PRESENT || this == AttendanceStatus.EXTRA

/** Missed, so it is in the percentage as absent: Absent and a lecture skipped on purpose. Excused and Cancelled are not counted. */
fun AttendanceStatus.countsAbsent(): Boolean = this == AttendanceStatus.ABSENT || this == AttendanceStatus.BUNKED

/**
 * What the Undo offer says after one lecture's mark was set to [after] while [before] was logged: null when nothing was logged
 * (a first mark needs no Undo), "Mark cleared" when the same status was tapped again, otherwise "Changed from X to Y".
 */
fun attendanceChangeMessage(
    before: skywa1ker404.absencium.data.db.AttendanceStatus?,
    after: skywa1ker404.absencium.data.db.AttendanceStatus,
): String? = when {
    before == null -> null
    before == after -> "Mark cleared"
    else -> "Changed from ${attendanceWord(before)} to ${attendanceWord(after)}"
}

/** One month of a subject's attendance: [present] of [held] lectures (cancelled and excused days are not held). */
data class MonthAttendance(val month: java.time.YearMonth, val present: Int, val held: Int) {
    val percent: Double? get() = if (held == 0) null else present * 100.0 / held
}

/** The last [months] months up to and including [today]'s, oldest first, for a subject's history strip. */
fun CalendarData.monthlyAttendance(subjectId: Long, today: java.time.LocalDate, months: Int = 6): List<MonthAttendance> {
    val last = java.time.YearMonth.from(today)
    val weight = recordWeights()
    val mine = countedRecords(onlyInSemester = false).filter { it.subjectId == subjectId && !it.date.isAfter(today) }.groupBy { java.time.YearMonth.from(it.date) }
    return (months - 1 downTo 0).map { back ->
        val month = last.minusMonths(back.toLong())
        val rows = mine[month].orEmpty()
        MonthAttendance(
            month = month,
            present = rows.filter { it.status.countsPresent() }.sumOf(weight),
            held = rows.filter { it.status.countsPresent() || it.status.countsAbsent() }.sumOf(weight),
        )
    }
}
