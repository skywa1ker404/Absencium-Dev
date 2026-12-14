package skywa1ker404.absencium.data.db

import skywa1ker404.absencium.domain.AppClock
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

// Enums are stored as their name (TEXT). Dates are stored as ISO-8601 text
// (see Converters), so ordering by a date column sorts chronologically.

/** EXCUSED (a medical or approved absence) is left out of the percentage, exactly like CANCELLED. */
/** What kind of session a timetable slot is. Practicals, labs and tutorials show their own label. */
enum class LectureType { LECTURE, PRACTICAL, LAB, TUTORIAL }

/**
 * EXTRA is an extra class that was attended (not in the timetable); it counts like Present.
 * BUNKED is a lecture skipped on purpose; it counts like Absent but is told apart in the analytics.
 * Excused and Cancelled are left out of the percentage.
 */
enum class AttendanceStatus { PRESENT, ABSENT, CANCELLED, EXCUSED, EXTRA, BUNKED }

/** DRAFT is a note that was saved from the Create New Entry screen but is not filed in its folder yet. */
enum class NoteStatus { ACTIVE, FINISHED, DRAFT }

/** How loudly an exam or holiday is surfaced. High is the exam alert, Low is a plain holiday. */
enum class Priority { HIGH, NORMAL, LOW }

enum class GuideType { QP, SYLLABUS, ANSWER_BANK, GUIDE }

/** How far a syllabus unit, chapter or topic has been studied. */
enum class SyllabusStatus { NOT_STARTED, IN_PROGRESS, COMPLETED }

/** What a vault entry was created from. Every entry can hold text and attachments whatever its kind. */
enum class NoteKind { TEXT, PICTURES, DOCUMENT, AUDIO, HOMEWORK, AI_NOTES }

enum class AttachmentKind { IMAGE, DOCUMENT, AUDIO, SKETCH }

/**
 * Not listed in the spec's table list, but every other table references a subject and the
 * Settings hub needs per-subject active/muted state, so subjects need a home.
 */
@Entity(
    tableName = "Subjects_Table",
    indices = [Index(value = ["name"], unique = true), Index(value = ["uuid"], unique = true)],
)
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "is_muted") val isMuted: Boolean = false,
    /** Percent of the marks needed to pass this subject. */
    @ColumnInfo(name = "pass_mark", defaultValue = "40.0") val passMark: Double = 40.0,
    /** The attendance percent the student wants to keep in this subject; null uses the general threshold. */
    @ColumnInfo(name = "attendance_goal") val attendanceGoal: Int? = null,
    /** Stable identity that survives export and import; the numeric id is local to one database. */
    @ColumnInfo(defaultValue = "''") val uuid: String = UUID.randomUUID().toString(),
    /** Epoch milliseconds of the last change; kept current by a database trigger (see AbsenciumDatabase). */
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = AppClock.millis(),
)

@Entity(
    tableName = "Attendance_Table",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("subject_id"), Index("date"), Index(value = ["uuid"], unique = true)],
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "subject_id") val subjectId: Long,
    val date: LocalDate,
    val status: AttendanceStatus,
    val notes: String? = null,
    /** For an absent day: whether the notes that were taught that day have been collected. */
    @ColumnInfo(name = "notes_collected", defaultValue = "0") val notesCollected: Boolean = false,
    /** Stable identity that survives export and import; the numeric id is local to one database. */
    @ColumnInfo(defaultValue = "''") val uuid: String = UUID.randomUUID().toString(),
    /** Epoch milliseconds of the last change; kept current by a database trigger (see AbsenciumDatabase). */
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = AppClock.millis(),
)

@Entity(
    tableName = "Holidays_Table",
    indices = [Index("date"), Index(value = ["uuid"], unique = true)],
)
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val title: String,
    @ColumnInfo(name = "auto_skip_flag") val autoSkip: Boolean = true,
    @ColumnInfo(defaultValue = "'LOW'") val priority: Priority = Priority.LOW,
    /** Stable identity that survives export and import; the numeric id is local to one database. */
    @ColumnInfo(defaultValue = "''") val uuid: String = UUID.randomUUID().toString(),
    /** Epoch milliseconds of the last change; kept current by a database trigger (see AbsenciumDatabase). */
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = AppClock.millis(),
    /** Epoch milliseconds when the row was moved to the Trash, or null while it is live. */
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
    tableName = "Exams_Table",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("subject_id"), Index("date"), Index(value = ["uuid"], unique = true)],
)
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "subject_id") val subjectId: Long,
    val date: LocalDate,
    val title: String,
    val weightage: Double? = null,
    val room: String? = null,
    @ColumnInfo(name = "syllabus_notes") val syllabusNotes: String? = null,
    @ColumnInfo(defaultValue = "'HIGH'") val priority: Priority = Priority.HIGH,
    /** The marks the student got and what the exam was out of, once the result is known. */
    @ColumnInfo(name = "marks_obtained") val marksObtained: Double? = null,
    @ColumnInfo(name = "max_marks") val maxMarks: Double? = null,
    /** Stable identity that survives export and import; the numeric id is local to one database. */
    @ColumnInfo(defaultValue = "''") val uuid: String = UUID.randomUUID().toString(),
    /** Epoch milliseconds of the last change; kept current by a database trigger (see AbsenciumDatabase). */
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = AppClock.millis(),
    /** Epoch milliseconds when the row was moved to the Trash, or null while it is live. */
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
    tableName = "Timetable_Table",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("subject_id"), Index("day_of_week"), Index(value = ["uuid"], unique = true)],
)
data class TimetableEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "day_of_week") val dayOfWeek: DayOfWeek,
    @ColumnInfo(name = "subject_id") val subjectId: Long,
    @ColumnInfo(name = "start_time") val startTime: LocalTime,
    @ColumnInfo(name = "end_time") val endTime: LocalTime,
    @ColumnInfo(name = "room_number") val roomNumber: String? = null,
    /** The teacher of the lecture, shown on the timetable. */
    val teacher: String? = null,
    /** Lecture, practical, lab or tutorial. */
    @ColumnInfo(name = "lecture_type", defaultValue = "'LECTURE'") val type: LectureType = LectureType.LECTURE,
    /** Stable identity that survives export and import; the numeric id is local to one database. */
    @ColumnInfo(defaultValue = "''") val uuid: String = UUID.randomUUID().toString(),
    /** Epoch milliseconds of the last change; kept current by a database trigger (see AbsenciumDatabase). */
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = AppClock.millis(),
    /** Epoch milliseconds when the row was moved to the Trash, or null while it is live. */
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
)

@Entity(
    tableName = "Notes_Table",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("subject_id"), Index("status"), Index(value = ["uuid"], unique = true)],
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "subject_id") val subjectId: Long,
    val title: String,
    @ColumnInfo(name = "body_text") val bodyText: String,
    val status: NoteStatus = NoteStatus.ACTIVE,
    /** Epoch milliseconds. */
    @ColumnInfo(name = "created_date") val createdDate: Long = AppClock.millis(),
    @ColumnInfo(defaultValue = "'TEXT'") val kind: NoteKind = NoteKind.TEXT,
    @ColumnInfo(defaultValue = "0") val pinned: Boolean = false,
    /** Comma separated tags. */
    @ColumnInfo(defaultValue = "''") val tags: String = "",
    /** Set once the notes have been written out on the student's own copy. */
    @ColumnInfo(name = "written_on_copy", defaultValue = "0") val writtenOnCopy: Boolean = false,
    /** Epoch milliseconds of when [writtenOnCopy] was set. */
    @ColumnInfo(name = "written_at") val writtenAt: Long? = null,
    /** The absent day these notes were collected for, if any. */
    @ColumnInfo(name = "absent_date") val absentDate: LocalDate? = null,
    /** Epoch milliseconds of the last edit. */
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = 0L,
    /** Stable identity that survives export and import; the numeric id is local to one database. */
    @ColumnInfo(defaultValue = "''") val uuid: String = UUID.randomUUID().toString(),
    /** Epoch milliseconds when the row was moved to the Trash, or null while it is live. */
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    /** The syllabus unit, chapter or topic this note belongs to, or null while it is "Uncategorized". */
    @ColumnInfo(name = "syllabus_node_id") val syllabusNodeId: Long? = null,
)

/** A photo, document, recording or sketch that belongs to an entry. The file lives in the app's own storage. */
@Entity(
    tableName = "Attachments_Table",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("note_id"), Index(value = ["uuid"], unique = true)],
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "note_id") val noteId: Long,
    val kind: AttachmentKind,
    @ColumnInfo(name = "file_path") val filePath: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "mime_type") val mimeType: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    /** Text read from the file by AI (photos, documents) or the voice-to-text transcript (recordings). */
    @ColumnInfo(name = "extracted_text", defaultValue = "''") val extractedText: String = "",
    /** Length of a recording in milliseconds; 0 for everything else. */
    @ColumnInfo(name = "duration_ms", defaultValue = "0") val durationMs: Long = 0L,
    /** Epoch milliseconds. */
    @ColumnInfo(name = "created_at", defaultValue = "0") val createdAt: Long = AppClock.millis(),
    /** Stable identity that survives export and import; the numeric id is local to one database. */
    @ColumnInfo(defaultValue = "''") val uuid: String = UUID.randomUUID().toString(),
    /** Epoch milliseconds of the last change; kept current by a database trigger (see AbsenciumDatabase). */
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = AppClock.millis(),
)

@Entity(
    tableName = "Guides_Table",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("subject_id"), Index(value = ["uuid"], unique = true)],
)
data class GuideEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "subject_id") val subjectId: Long,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "local_uri") val localUri: String,
    @ColumnInfo(name = "guide_type") val guideType: GuideType,
    /** Stable identity that survives export and import; the numeric id is local to one database. */
    @ColumnInfo(defaultValue = "''") val uuid: String = UUID.randomUUID().toString(),
    /** Epoch milliseconds of the last change; kept current by a database trigger (see AbsenciumDatabase). */
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = AppClock.millis(),
    /** The syllabus unit, chapter or topic this material belongs to, or null while it is "Uncategorized". */
    @ColumnInfo(name = "syllabus_node_id") val syllabusNodeId: Long? = null,
    /** A name the student chose; [fileName] stays the name of the stored copy, so renaming never touches the file. */
    @ColumnInfo(name = "display_name") val displayName: String? = null,
) {
    /** What the app shows: the chosen name, or the file's own name. */
    val title: String get() = displayName?.takeIf { it.isNotBlank() } ?: fileName
}

/**
 * One node of a subject's syllabus tree: a unit, chapter, topic or subtopic (its depth says which). [parentId] is null for
 * a top-level unit. Deleting a subject or a parent removes the nodes below it; notes and materials that pointed at a
 * removed node are set back to "Uncategorized" by the repository.
 */
@Entity(
    tableName = "Syllabus_Nodes_Table",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = SyllabusNodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["parent_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("subject_id"), Index("parent_id"), Index(value = ["uuid"], unique = true)],
)
data class SyllabusNodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "subject_id") val subjectId: Long,
    @ColumnInfo(name = "parent_id") val parentId: Long? = null,
    val title: String,
    /** Objective or content text of the node. */
    val details: String? = null,
    @ColumnInfo(defaultValue = "'NOT_STARTED'") val status: SyllabusStatus = SyllabusStatus.NOT_STARTED,
    /** Order among its siblings. */
    @ColumnInfo(defaultValue = "0") val position: Int = 0,
    @ColumnInfo(defaultValue = "''") val uuid: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = AppClock.millis(),
)

@Entity(
    tableName = "Audio_Memos_Table",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("note_id")],
)
data class AudioMemoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "note_id") val noteId: Long,
    @ColumnInfo(name = "file_path") val filePath: String,
    /** Recording length in milliseconds. */
    @ColumnInfo(name = "duration") val durationMs: Long,
    /** JSON array of bookmark timestamps. */
    @ColumnInfo(name = "timestamps_json") val timestampsJson: String = "[]",
)

@Entity(
    tableName = "Recall_Quiz_Table",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("note_id"), Index("next_due_date")],
)
data class RecallQuizEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "note_id") val noteId: Long,
    @ColumnInfo(name = "prompt_text") val promptText: String,
    @ColumnInfo(name = "correct_answer") val correctAnswer: String,
    @ColumnInfo(name = "last_answered_date") val lastAnsweredDate: LocalDate? = null,
    @ColumnInfo(name = "next_due_date") val nextDueDate: LocalDate,
    @ColumnInfo(name = "is_repeat") val isRepeat: Boolean = false,
    @ColumnInfo(name = "streak_count") val streakCount: Int = 0,
)

/** History is kept when its source note is deleted; the link is cleared instead. */
@Entity(
    tableName = "AI_History_Table",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("note_id")],
)
data class AiHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "note_id") val noteId: Long? = null,
    @ColumnInfo(name = "selected_text") val selectedText: String,
    @ColumnInfo(name = "ai_response") val aiResponse: String,
    /** Epoch milliseconds. */
    val timestamp: Long = AppClock.millis(),
)

/**
 * One row per study session so each session can carry its own category tag.
 * Daily totals are the sum of a date's rows.
 */
@Entity(
    tableName = "User_Stats_Table",
    indices = [Index("date")],
)
data class UserStatsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    @ColumnInfo(name = "study_duration_minutes") val studyDurationMinutes: Int,
    @ColumnInfo(name = "streak_achieved") val streakAchieved: Boolean = false,
    @ColumnInfo(name = "category_tag") val categoryTag: String? = null,
)

@Entity(tableName = "Momentum_Log_Table")
data class MomentumLogEntity(
    @PrimaryKey val date: LocalDate,
    @ColumnInfo(name = "focus_quality_score") val focusQualityScore: Double,
    @ColumnInfo(name = "rolling_7day_consistency") val rolling7DayConsistency: Double,
)

/** One answered Daily Recall question, kept so the history log can show right and wrong answers per topic. */
@Entity(
    tableName = "Recall_Attempts_Table",
    indices = [Index("answered_at")],
)
data class RecallAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "question_id") val questionId: Long,
    /** The note the question came from. Not a foreign key, so the history survives the note being deleted. */
    @ColumnInfo(name = "note_id") val noteId: Long? = null,
    @ColumnInfo(name = "prompt_text") val promptText: String,
    val correct: Boolean,
    /** Epoch milliseconds. */
    @ColumnInfo(name = "answered_at") val answeredAt: Long = AppClock.millis(),
)

/** An earlier text of a note, kept so an edit can be undone. The newest [VERSIONS_KEPT] per note are kept. */
@Entity(
    tableName = "Note_Versions_Table",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("note_id")],
)
data class NoteVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "note_id") val noteId: Long,
    val title: String,
    @ColumnInfo(name = "body_text") val bodyText: String,
    @ColumnInfo(name = "saved_at") val savedAt: Long = AppClock.millis(),
) {
    companion object {
        const val VERSIONS_KEPT = 20
    }
}

/** One flashcard with its review state (a simple spaced-repetition schedule: the better it is known, the later it returns). */
@Entity(
    tableName = "Flashcards_Table",
    indices = [Index("subject_id"), Index("due_date")],
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** The subject it belongs to, or null for a loose card. Not a foreign key, so deleting a subject never blocks. */
    @ColumnInfo(name = "subject_id") val subjectId: Long? = null,
    val front: String,
    val back: String,
    @ColumnInfo(name = "due_date") val dueDate: LocalDate = AppClock.today(),
    @ColumnInfo(name = "interval_days", defaultValue = "0") val intervalDays: Int = 0,
    @ColumnInfo(defaultValue = "2.5") val ease: Double = 2.5,
    @ColumnInfo(defaultValue = "0") val reps: Int = 0,
    @ColumnInfo(defaultValue = "0") val lapses: Int = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long = AppClock.millis(),
)

/** One thing the student plans to do, optionally for a subject and by a day. */
@Entity(
    tableName = "Study_Goals_Table",
    indices = [Index("subject_id"), Index("target_date")],
)
data class StudyGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "subject_id") val subjectId: Long? = null,
    val title: String,
    @ColumnInfo(name = "target_date") val targetDate: LocalDate? = null,
    @ColumnInfo(defaultValue = "0") val done: Boolean = false,
    @ColumnInfo(defaultValue = "'NORMAL'") val priority: Priority = Priority.NORMAL,
    @ColumnInfo(name = "created_at") val createdAt: Long = AppClock.millis(),
    /** A repeating to-do makes the next one when it is finished. */
    @ColumnInfo(defaultValue = "'NONE'") val repeat: EventRepeat = EventRepeat.NONE,
    /** Minutes before 8:00 on the due day to remind (0 is 8:00 itself, 1440 the day before); null for no reminder. */
    @ColumnInfo(name = "remind_minutes") val remindMinutes: Int? = null,
)

/** What repeats an event has. */
enum class EventRepeat { NONE, DAILY, WEEKLY, MONTHLY }

/** An event the student sets themselves: an assignment due, a test, a meeting, a birthday, a trip, or any label they type. */
@Entity(
    tableName = "Events_Table",
    indices = [Index("date"), Index("subject_id")],
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** The day, or the first day of a repeating event. */
    val date: LocalDate,
    @ColumnInfo(name = "start_time") val startTime: LocalTime? = null,
    @ColumnInfo(name = "end_time") val endTime: LocalTime? = null,
    /** A label such as Assignment, Test, Meeting or whatever the student typed. */
    @ColumnInfo(defaultValue = "'Event'") val category: String = "Event",
    val notes: String? = null,
    @ColumnInfo(name = "subject_id") val subjectId: Long? = null,
    @ColumnInfo(defaultValue = "'NONE'") val repeat: EventRepeat = EventRepeat.NONE,
    /** Minutes before the start (or before 8:00 for an all-day event) to remind; null for no reminder. */
    @ColumnInfo(name = "remind_minutes") val remindMinutes: Int? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = AppClock.millis(),
)
