package skywa1ker404.absencium.domain

import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.HolidayEntity
import skywa1ker404.absencium.data.db.SubjectEntity
import skywa1ker404.absencium.data.db.TimetableEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One timetable slot together with its subject. */
data class Lecture(val slot: TimetableEntity, val subject: SubjectEntity)

fun CalendarData.holidayOn(date: LocalDate): HolidayEntity? = holidays.firstOrNull { it.date == date }

/** True when [date] is a Saturday or Sunday that the user has chosen to treat as a holiday. */
fun CalendarData.isWeekendHoliday(date: LocalDate): Boolean = when (date.dayOfWeek) {
    DayOfWeek.SATURDAY -> saturdayHoliday
    DayOfWeek.SUNDAY -> sundayHoliday
    else -> false
}

/** The weekdays the timetable offers: Monday to Friday, plus a weekend day when it is not a holiday. */
fun CalendarData.timetableDays(): List<DayOfWeek> = DayOfWeek.entries.filter {
    it.value <= DayOfWeek.FRIDAY.value ||
        (it == DayOfWeek.SATURDAY && !saturdayHoliday) ||
        (it == DayOfWeek.SUNDAY && !sundayHoliday)
}

/**
 * The lectures expected on [date]. Holiday weekends and days with an auto-skip holiday have none.
 * Slots of inactive subjects are left out.
 */
fun CalendarData.lecturesOn(date: LocalDate): List<Lecture> {
    if (isWeekendHoliday(date)) return emptyList()
    val holiday = holidayOn(date)
    if (holiday != null && holiday.autoSkip) return emptyList()
    val activeSubjects = subjects.filter { it.isActive }.associateBy { it.id }
    return timetable
        .filter { it.dayOfWeek == date.dayOfWeek }
        .mapNotNull { slot -> activeSubjects[slot.subjectId]?.let { Lecture(slot, it) } }
        .sortedBy { it.slot.startTime }
}

/** The next lecture that has not finished yet, looking up to two weeks ahead. */
fun CalendarData.nextLecture(now: LocalDateTime): Pair<LocalDate, Lecture>? {
    for (offset in 0..14) {
        val date = now.toLocalDate().plusDays(offset.toLong())
        val lecture = lecturesOn(date)
            .firstOrNull { offset > 0 || it.slot.endTime.isAfter(now.toLocalTime()) }
        if (lecture != null) return date to lecture
    }
    return null
}

/** Up to [limit] lectures after [from] (the same day later, then the following days, two weeks ahead at most). */
fun CalendarData.lecturesAfter(from: Pair<LocalDate, Lecture>, limit: Int = 5): List<Pair<LocalDate, Lecture>> {
    val (date, current) = from
    val out = ArrayList<Pair<LocalDate, Lecture>>()
    for (offset in 0..14) {
        val day = date.plusDays(offset.toLong())
        for (lecture in lecturesOn(day)) {
            val later = offset > 0 || lecture.slot.startTime.isAfter(current.slot.startTime)
            if (later) out.add(day to lecture)
            if (out.size >= limit) return out
        }
    }
    return out
}

private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")
private val TimeInputFormat = DateTimeFormatter.ofPattern("H:mm")
private val DayFormat = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())

fun LocalTime.hm(): String = format(TimeFormat)

fun LocalDate.pretty(): String = format(DayFormat)

/**
 * How a to-do's date reads: "Due today", "Due tomorrow", "Due 12 Dec (in 5 days)", "1 day late" or "3 days late". A finished to-do
 * keeps the plain date, since it is no longer due or late.
 */
fun dueLabel(date: LocalDate, today: LocalDate, done: Boolean): String {
    if (done) return date.pretty()
    val days = java.time.temporal.ChronoUnit.DAYS.between(today, date)
    return when {
        days == 0L -> "Due today"
        days == 1L -> "Due tomorrow"
        days > 1L -> "Due ${date.pretty()} (in $days days)"
        days == -1L -> "1 day late"
        else -> "${-days} days late"
    }
}

/** How soon a lecture today starts: "Starting now", "Starts in 25 min", "Starts in 2 h" or "Starts in 1 h 30 min". */
fun startsInLabel(minutes: Long): String = when {
    minutes <= 0L -> "Starting now"
    minutes < 60L -> "Starts in $minutes min"
    minutes % 60L == 0L -> "Starts in ${minutes / 60} h"
    else -> "Starts in ${minutes / 60} h ${minutes % 60} min"
}

/** Parses "9:30" or "09:30". Returns null if the text is not a valid time. */
fun parseTimeInput(text: String): LocalTime? =
    try {
        LocalTime.parse(text.trim(), TimeInputFormat)
    } catch (e: java.time.format.DateTimeParseException) {
        null
    }
