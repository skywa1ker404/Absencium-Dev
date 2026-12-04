package skywa1ker404.absencium.domain

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The one place the app asks what time it is. Reminders, events, the day boundary at midnight, month and year changes and the leap
 * day all read the same clock and the time zone the phone has right now, so a trip across zones or a changed date cannot leave one
 * screen on another day than the next. Tests can fix it with [override].
 */
object AppClock {
    @Volatile
    private var fixed: Clock? = null

    /** Tests only: use [clock] until [override] is called again with null. */
    fun override(clock: Clock?) {
        fixed = clock
    }

    private fun clock(): Clock = fixed ?: Clock.systemDefaultZone()

    fun zone(): ZoneId = clock().zone

    fun today(): LocalDate = LocalDate.now(clock())

    fun now(): LocalDateTime = LocalDateTime.now(clock())

    fun instant(): Instant = clock().instant()

    fun millis(): Long = clock().millis()
}
