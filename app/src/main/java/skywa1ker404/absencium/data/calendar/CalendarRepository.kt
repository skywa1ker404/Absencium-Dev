package skywa1ker404.absencium.data.calendar

import skywa1ker404.absencium.domain.AppClock
import skywa1ker404.absencium.data.db.AttendanceEntity
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.data.db.ExamEntity
import skywa1ker404.absencium.data.db.HolidayEntity
import skywa1ker404.absencium.data.db.Priority
import skywa1ker404.absencium.data.db.SubjectEntity
import skywa1ker404.absencium.data.db.TimetableEntity
import skywa1ker404.absencium.data.db.AbsenciumDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** The longest holiday range that can be added in one go. */
private const val MAX_HOLIDAY_DAYS = 366

/** Everything the Calendar and Home screens need, read from Room in one snapshot. */
data class CalendarData(
    val subjects: List<SubjectEntity> = emptyList(),
    val timetable: List<TimetableEntity> = emptyList(),
    val holidays: List<HolidayEntity> = emptyList(),
    val attendance: List<AttendanceEntity> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    /** From Settings: Saturdays and Sundays that are always holidays. */
    val saturdayHoliday: Boolean = true,
    val sundayHoliday: Boolean = true,
    /** From Settings: how much a practical or lab counts for, and the minutes one counted unit of a class lasts (0 is off). */
    val practicalWeight: Int = 1,
    val attendanceUnitMinutes: Int = 0,
    /** From Settings, optional: when set, attendance counts only the lectures from [semesterStart] to [semesterEnd]. */
    val semesterStart: LocalDate? = null,
    val semesterEnd: LocalDate? = null,
)

/** Offline-first source of truth for the timetable, attendance, holidays and exams. Room is read as a Flow. */
class CalendarRepository(
    private val database: AbsenciumDatabase,
    private val settings: kotlinx.coroutines.flow.Flow<skywa1ker404.absencium.data.settings.AppSettings>,
) {

    val data: Flow<CalendarData> = combine(
        database.subjectDao().observeAll(),
        database.timetableDao().observeAll(),
        database.holidayDao().observeAll(),
        database.attendanceDao().observeAll(),
        database.examDao().observeAll(),
        settings.map { listOf(it.saturdayHoliday, it.sundayHoliday, it.practicalWeight, it.attendanceUnitMinutes, it.semesterStart, it.semesterEnd) }.distinctUntilChanged(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val rules = values[5] as List<Any>
        CalendarData(
            subjects = values[0] as List<SubjectEntity>,
            timetable = values[1] as List<TimetableEntity>,
            holidays = values[2] as List<HolidayEntity>,
            attendance = values[3] as List<AttendanceEntity>,
            exams = values[4] as List<ExamEntity>,
            saturdayHoliday = rules[0] as Boolean,
            sundayHoliday = rules[1] as Boolean,
            practicalWeight = rules[2] as Int,
            attendanceUnitMinutes = rules[3] as Int,
            semesterStart = runCatching { LocalDate.parse(rules[4] as String) }.getOrNull(),
            semesterEnd = runCatching { LocalDate.parse(rules[5] as String) }.getOrNull(),
        )
    }

    /**
     * Logs [status] for a subject on a date. Tapping the status that is already logged clears it.
     * One record is kept per subject per day, because the attendance table has no lecture slot.
     */
    suspend fun setAttendance(subjectId: Long, date: LocalDate, status: AttendanceStatus) {
        val dao = database.attendanceDao()
        val existing = dao.getFor(subjectId, date)
        when {
            existing == null -> dao.insert(AttendanceEntity(subjectId = subjectId, date = date, status = status))
            existing.status == status -> dao.delete(existing)
            else -> dao.update(existing.copy(status = status, notesCollected = false))
        }
    }

    /** What is logged for each of [subjectIds] on [date] (null where nothing is), so an Undo can put it back exactly. */
    suspend fun attendanceOn(subjectIds: Collection<Long>, date: LocalDate): Map<Long, AttendanceEntity?> {
        val dao = database.attendanceDao()
        return subjectIds.distinct().associateWith { dao.getFor(it, date) }
    }

    /** Puts the rows taken by [attendanceOn] back: a mark that was cleared returns, a changed one returns to its old status and note flag. */
    suspend fun restoreAttendance(date: LocalDate, before: Map<Long, AttendanceEntity?>) {
        val dao = database.attendanceDao()
        for ((subjectId, old) in before) {
            val now = dao.getFor(subjectId, date)
            when {
                old == null -> if (now != null) dao.delete(now)
                now == null -> dao.insert(old)
                else -> dao.update(now.copy(status = old.status, notesCollected = old.notesCollected, notes = old.notes))
            }
        }
    }

    /** Sets [status] for every subject in [subjectIds] on [date], replacing any other status already logged. */
    suspend fun markDay(subjectIds: Collection<Long>, date: LocalDate, status: AttendanceStatus) {
        val dao = database.attendanceDao()
        for (id in subjectIds.distinct()) {
            val existing = dao.getFor(id, date)
            when {
                existing == null -> dao.insert(AttendanceEntity(subjectId = id, date = date, status = status))
                existing.status != status -> dao.update(existing.copy(status = status, notesCollected = false))
            }
        }
    }

    /** Marks whether the notes for an absent day have been collected, for each of [subjectIds]. */
    suspend fun setNotesCollected(subjectIds: Collection<Long>, date: LocalDate, collected: Boolean) {
        val dao = database.attendanceDao()
        for (id in subjectIds.distinct()) dao.setNotesCollected(id, date, collected)
    }

    suspend fun addHoliday(date: LocalDate, title: String, autoSkip: Boolean, priority: Priority) {
        // One holiday per day: a second one on the same date is ignored instead of doubling it.
        if (database.holidayDao().getForDate(date) != null) return
        database.holidayDao().insert(HolidayEntity(date = date, title = title, autoSkip = autoSkip, priority = priority))
    }

    /**
     * Adds one holiday row per day from [start] to [end] (inclusive). A day that already has a holiday
     * is left as it is. Returns how many days were added and how many already had a holiday.
     */
    suspend fun addHolidayRange(
        start: LocalDate,
        end: LocalDate,
        title: String,
        autoSkip: Boolean,
        priority: Priority,
    ): Pair<Int, Int> {
        val dao = database.holidayDao()
        var added = 0
        var skipped = 0
        var day = start
        while (!day.isAfter(end) && added + skipped < MAX_HOLIDAY_DAYS) {
            if (dao.getForDate(day) == null) {
                dao.insert(HolidayEntity(date = day, title = title, autoSkip = autoSkip, priority = priority))
                added++
            } else {
                skipped++
            }
            day = day.plusDays(1)
        }
        return added to skipped
    }

    /** Moves the holiday to the Trash. */
    suspend fun deleteHoliday(holiday: HolidayEntity) = database.holidayDao().softDelete(holiday.id, AppClock.millis())

    suspend fun restoreHoliday(holiday: HolidayEntity) = database.holidayDao().restore(holiday.id)

    suspend fun addExam(
        subjectId: Long,
        date: LocalDate,
        title: String,
        weightage: Double?,
        room: String?,
        syllabusNotes: String?,
        priority: Priority,
    ) {
        database.examDao().insert(
            ExamEntity(
                subjectId = subjectId,
                date = date,
                title = title,
                weightage = weightage,
                room = room,
                syllabusNotes = syllabusNotes,
                priority = priority,
            ),
        )
    }

    /** Moves the exam to the Trash. */
    suspend fun deleteExam(exam: ExamEntity) = database.examDao().softDelete(exam.id, AppClock.millis())

    suspend fun restoreExam(exam: ExamEntity) = database.examDao().restore(exam.id)

    suspend fun updateExam(exam: ExamEntity) = database.examDao().update(exam)

    /**
     * Saves changes to a holiday. Returns false, and changes nothing, when the new date already has a
     * different holiday, because a day can only have one.
     */
    suspend fun updateHoliday(holiday: HolidayEntity): Boolean {
        val dao = database.holidayDao()
        val other = dao.getForDate(holiday.date)
        if (other != null && other.id != holiday.id) return false
        dao.update(holiday)
        return true
    }

    /** Sets one subject's attendance goal in percent; null goes back to the general threshold. */
    suspend fun setAttendanceGoal(subjectId: Long, goal: Int?) {
        val dao = database.subjectDao()
        val subject = dao.getById(subjectId) ?: return
        dao.update(subject.copy(attendanceGoal = goal?.coerceIn(1, 100)))
    }

    suspend fun updateSlot(slot: TimetableEntity) = database.timetableDao().update(slot)

    /** Adds the same lecture to every weekday in [days] (the "same time every day" option). */
    suspend fun addSlots(days: Collection<DayOfWeek>, subjectId: Long, start: LocalTime, end: LocalTime, room: String?, type: skywa1ker404.absencium.data.db.LectureType = skywa1ker404.absencium.data.db.LectureType.LECTURE, teacher: String? = null) {
        for (day in days) addSlot(day, subjectId, start, end, room, type, teacher)
    }

    suspend fun addSlot(
        day: DayOfWeek,
        subjectId: Long,
        start: LocalTime,
        end: LocalTime,
        room: String?,
        type: skywa1ker404.absencium.data.db.LectureType = skywa1ker404.absencium.data.db.LectureType.LECTURE,
        teacher: String? = null,
    ) {
        database.timetableDao().insert(
            TimetableEntity(dayOfWeek = day, subjectId = subjectId, startTime = start, endTime = end, roomNumber = room, type = type, teacher = teacher),
        )
    }

    /** Moves the lecture to the Trash. */
    suspend fun deleteSlot(slot: TimetableEntity) = database.timetableDao().softDelete(slot.id, AppClock.millis())

    suspend fun restoreSlot(slot: TimetableEntity) = database.timetableDao().restore(slot.id)
}
