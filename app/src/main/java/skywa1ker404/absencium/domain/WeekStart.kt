package skywa1ker404.absencium.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * The first day of the week. It follows the phone's region unless the student picked a day in Settings, General; the theme sets
 * [chosen] from that setting, so the calendar grid and the weekly figures all agree.
 */
object WeekStart {
    @Volatile var chosen: DayOfWeek? = null

    fun parse(text: String): DayOfWeek? = DayOfWeek.entries.firstOrNull { it.name == text }

    fun first(): DayOfWeek = chosen ?: WeekFields.of(Locale.getDefault()).firstDayOfWeek

    /** The first day of the week that contains [date]. */
    fun startOf(date: LocalDate, first: DayOfWeek = first()): LocalDate = date.with(TemporalAdjusters.previousOrSame(first))
}
