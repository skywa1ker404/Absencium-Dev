package skywa1ker404.absencium.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import skywa1ker404.absencium.AppContainer
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.data.db.ExamEntity
import skywa1ker404.absencium.data.db.HolidayEntity
import skywa1ker404.absencium.data.db.Priority
import skywa1ker404.absencium.data.db.TimetableEntity
import skywa1ker404.absencium.domain.attendanceChangeMessage
import skywa1ker404.absencium.domain.attendanceWord
import skywa1ker404.absencium.logging.DebugLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class CalendarViewModel(container: AppContainer) : ViewModel() {

    private val repository = container.calendarRepository
    private val undoBus = container.undoBus

    /** Null until the first read from the database finishes. */
    val data: StateFlow<CalendarData?> = repository.data
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    /** A mark that replaces or clears an earlier one offers Undo; a first mark does not, since tapping it again already takes it back. */
    fun setAttendance(subjectId: Long, date: LocalDate, status: AttendanceStatus) =
        perform("log attendance") {
            val before = repository.attendanceOn(listOf(subjectId), date)
            repository.setAttendance(subjectId, date, status)
            attendanceChangeMessage(before[subjectId]?.status, status)?.let { message ->
                undoBus.offer(message) { repository.restoreAttendance(date, before) }
            }
        }

    /** "All present" and "All absent" overwrite what was marked per subject, so they offer Undo when they changed anything. */
    fun markDay(subjectIds: Collection<Long>, date: LocalDate, status: AttendanceStatus) =
        perform("log attendance") {
            val before = repository.attendanceOn(subjectIds, date)
            repository.markDay(subjectIds, date, status)
            val replaced = before.values.count { it != null && it.status != status }
            if (replaced > 0) {
                undoBus.offer("Changed $replaced ${if (replaced == 1) "mark" else "marks"} to ${attendanceWord(status)}") {
                    repository.restoreAttendance(date, before)
                }
            }
        }

    fun addHoliday(date: LocalDate, title: String, autoSkip: Boolean, priority: Priority) =
        perform("add the holiday") { repository.addHoliday(date, title, autoSkip, priority) }

    fun addHolidayRange(start: LocalDate, end: LocalDate, title: String, autoSkip: Boolean, priority: Priority) {
        viewModelScope.launch {
            try {
                val (added, skipped) = repository.addHolidayRange(start, end, title, autoSkip, priority)
                if (skipped > 0) {
                    _message.value = "Added $added ${if (added == 1) "day" else "days"}. " +
                        "$skipped ${if (skipped == 1) "day" else "days"} already had a holiday and were left as they are."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DebugLogger.e("Calendar", "Could not add the holiday", e)
                _message.value = "Could not add the holiday."
            }
        }
    }

    fun setNotesCollected(subjectIds: Collection<Long>, date: LocalDate, collected: Boolean) =
        perform("update the notes status") { repository.setNotesCollected(subjectIds, date, collected) }

    fun deleteHoliday(holiday: HolidayEntity) = perform("delete the holiday") {
        repository.deleteHoliday(holiday)
        undoBus.offer("Holiday moved to the Trash") { repository.restoreHoliday(holiday) }
    }

    fun addExam(
        subjectId: Long,
        date: LocalDate,
        title: String,
        weightage: Double?,
        room: String?,
        syllabusNotes: String?,
        priority: Priority,
    ) = perform("add the exam") {
        repository.addExam(subjectId, date, title, weightage, room, syllabusNotes, priority)
    }

    fun deleteExam(exam: ExamEntity) = perform("delete the exam") {
        repository.deleteExam(exam)
        undoBus.offer("Exam moved to the Trash") { repository.restoreExam(exam) }
    }

    fun updateExam(exam: ExamEntity) = perform("save the exam") { repository.updateExam(exam) }

    fun updateHoliday(holiday: HolidayEntity) = perform("save the holiday") {
        if (!repository.updateHoliday(holiday)) {
            _message.value = "That day already has a holiday, so the change was not saved."
        }
    }

    /** Saves a previewed [plan] of earlier days; one Undo removes everything it added. */
    fun fillPast(plan: skywa1ker404.absencium.domain.PastPlan) = perform("fill the past attendance") {
        plan.days.forEach { repository.markDay(it.subjectIds, it.date, it.status) }
        undoBus.offer("Filled ${plan.days.size} ${if (plan.days.size == 1) "day" else "days"}") {
            plan.days.forEach { day ->
                repository.restoreAttendance(day.date, day.subjectIds.associateWith { null as skywa1ker404.absencium.data.db.AttendanceEntity? })
            }
        }
    }

    fun setAttendanceGoal(subjectId: Long, goal: Int?) = perform("save the goal") { repository.setAttendanceGoal(subjectId, goal) }

    fun updateSlot(slot: TimetableEntity) = perform("save the lecture") { repository.updateSlot(slot) }

    fun addSlot(day: DayOfWeek, subjectId: Long, start: LocalTime, end: LocalTime, room: String?, type: skywa1ker404.absencium.data.db.LectureType = skywa1ker404.absencium.data.db.LectureType.LECTURE, teacher: String? = null) =
        perform("add the lecture") { repository.addSlot(day, subjectId, start, end, room, type, teacher) }

    fun addSlots(days: Collection<DayOfWeek>, subjectId: Long, start: LocalTime, end: LocalTime, room: String?, type: skywa1ker404.absencium.data.db.LectureType = skywa1ker404.absencium.data.db.LectureType.LECTURE, teacher: String? = null) =
        perform("add the lectures") { repository.addSlots(days, subjectId, start, end, room, type, teacher) }

    /** Copies [slots] onto [to], skipping a lecture the day already has at the same time for the same subject, and says what happened. */
    fun copySlots(slots: List<TimetableEntity>, to: DayOfWeek) = perform("copy the lectures") {
        val have = data.value?.timetable.orEmpty().filter { it.dayOfWeek == to }.map { Triple(it.subjectId, it.startTime, it.endTime) }.toSet()
        val fresh = slots.filter { Triple(it.subjectId, it.startTime, it.endTime) !in have }
        fresh.forEach { repository.addSlot(to, it.subjectId, it.startTime, it.endTime, it.roomNumber, it.type, it.teacher) }
        val dayName = to.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
        _message.value = when {
            fresh.isEmpty() -> "Already on $dayName."
            fresh.size == 1 -> "Copied 1 lecture to $dayName."
            else -> "Copied ${fresh.size} lectures to $dayName."
        }
    }

    fun deleteSlot(slot: TimetableEntity) = perform("delete the lecture") {
        repository.deleteSlot(slot)
        undoBus.offer("Lecture moved to the Trash") { repository.restoreSlot(slot) }
    }

    private fun perform(action: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DebugLogger.e("Calendar", "Could not $action", e)
                _message.value = "Could not $action."
            }
        }
    }
}
