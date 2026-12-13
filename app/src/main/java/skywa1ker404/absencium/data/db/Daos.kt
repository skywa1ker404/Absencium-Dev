package skywa1ker404.absencium.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.LocalDate

@Dao
interface SubjectDao {
    @Insert
    suspend fun insert(subject: SubjectEntity): Long

    @Update
    suspend fun update(subject: SubjectEntity)

    @Delete
    suspend fun delete(subject: SubjectEntity)

    @Query("SELECT * FROM Subjects_Table ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM Subjects_Table WHERE id = :id")
    suspend fun getById(id: Long): SubjectEntity?

    /** Removes the rows the Test Lab adds (names that start with "Sample: "). Returns how many were removed. */
    @Query("DELETE FROM Subjects_Table WHERE name LIKE 'Sample: %'")
    suspend fun deleteSamples(): Int
}

@Dao
interface AttendanceDao {
    @Insert
    suspend fun insert(entry: AttendanceEntity): Long

    @Update
    suspend fun update(entry: AttendanceEntity)

    @Delete
    suspend fun delete(entry: AttendanceEntity)

    @Query("SELECT * FROM Attendance_Table WHERE date = :date ORDER BY id")
    fun observeForDate(date: LocalDate): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM Attendance_Table WHERE subject_id = :subjectId ORDER BY date DESC, id DESC")
    fun observeForSubject(subjectId: Long): Flow<List<AttendanceEntity>>

    @Query("SELECT COUNT(*) FROM Attendance_Table WHERE subject_id = :subjectId AND status = :status")
    fun observeCount(subjectId: Long, status: AttendanceStatus): Flow<Int>

    @Query("SELECT * FROM Attendance_Table ORDER BY date, id")
    fun observeAll(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM Attendance_Table WHERE subject_id = :subjectId AND date = :date LIMIT 1")
    suspend fun getFor(subjectId: Long, date: LocalDate): AttendanceEntity?

    @Query("UPDATE Attendance_Table SET notes_collected = :collected WHERE subject_id = :subjectId AND date = :date")
    suspend fun setNotesCollected(subjectId: Long, date: LocalDate, collected: Boolean)
}

@Dao
interface HolidayDao {
    @Insert
    suspend fun insert(holiday: HolidayEntity): Long

    @Update
    suspend fun update(holiday: HolidayEntity)

    @Delete
    suspend fun delete(holiday: HolidayEntity)

    @Query("SELECT * FROM Holidays_Table WHERE deleted_at IS NULL ORDER BY date")
    fun observeAll(): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM Holidays_Table WHERE date = :date AND deleted_at IS NULL LIMIT 1")
    suspend fun getForDate(date: LocalDate): HolidayEntity?

    @Query("UPDATE Holidays_Table SET deleted_at = :at WHERE id = :id")
    suspend fun softDelete(id: Long, at: Long)

    @Query("UPDATE Holidays_Table SET deleted_at = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("SELECT * FROM Holidays_Table WHERE deleted_at IS NOT NULL ORDER BY deleted_at DESC")
    fun observeTrashed(): Flow<List<HolidayEntity>>

    @Query("DELETE FROM Holidays_Table WHERE id = :id AND deleted_at IS NOT NULL")
    suspend fun purge(id: Long)

    @Query("DELETE FROM Holidays_Table WHERE deleted_at IS NOT NULL AND deleted_at < :before")
    suspend fun purgeBefore(before: Long): Int
}

@Dao
interface ExamDao {
    @Insert
    suspend fun insert(exam: ExamEntity): Long

    @Update
    suspend fun update(exam: ExamEntity)

    @Delete
    suspend fun delete(exam: ExamEntity)

    @Query("SELECT * FROM Exams_Table WHERE deleted_at IS NULL ORDER BY date, id")
    fun observeAll(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM Exams_Table WHERE date >= :from AND deleted_at IS NULL ORDER BY date, id")
    fun observeUpcoming(from: LocalDate): Flow<List<ExamEntity>>

    @Query("SELECT * FROM Exams_Table WHERE date BETWEEN :start AND :end AND deleted_at IS NULL ORDER BY date, id")
    fun observeBetween(start: LocalDate, end: LocalDate): Flow<List<ExamEntity>>

    @Query("SELECT * FROM Exams_Table WHERE id = :id AND deleted_at IS NULL")
    suspend fun getById(id: Long): ExamEntity?

    @Query("UPDATE Exams_Table SET deleted_at = :at WHERE id = :id")
    suspend fun softDelete(id: Long, at: Long)

    @Query("UPDATE Exams_Table SET deleted_at = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("SELECT * FROM Exams_Table WHERE deleted_at IS NOT NULL ORDER BY deleted_at DESC")
    fun observeTrashed(): Flow<List<ExamEntity>>

    @Query("DELETE FROM Exams_Table WHERE id = :id AND deleted_at IS NOT NULL")
    suspend fun purge(id: Long)

    @Query("DELETE FROM Exams_Table WHERE deleted_at IS NOT NULL AND deleted_at < :before")
    suspend fun purgeBefore(before: Long): Int
}

@Dao
interface TimetableDao {
    @Insert
    suspend fun insert(slot: TimetableEntity): Long

    @Update
    suspend fun update(slot: TimetableEntity)

    @Delete
    suspend fun delete(slot: TimetableEntity)

    @Query("SELECT * FROM Timetable_Table WHERE day_of_week = :day AND deleted_at IS NULL ORDER BY start_time")
    fun observeForDay(day: DayOfWeek): Flow<List<TimetableEntity>>

    @Query("SELECT * FROM Timetable_Table WHERE deleted_at IS NULL ORDER BY start_time")
    fun observeAll(): Flow<List<TimetableEntity>>

    @Query("UPDATE Timetable_Table SET deleted_at = :at WHERE id = :id")
    suspend fun softDelete(id: Long, at: Long)

    @Query("UPDATE Timetable_Table SET deleted_at = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("SELECT * FROM Timetable_Table WHERE deleted_at IS NOT NULL ORDER BY deleted_at DESC")
    fun observeTrashed(): Flow<List<TimetableEntity>>

    @Query("DELETE FROM Timetable_Table WHERE id = :id AND deleted_at IS NOT NULL")
    suspend fun purge(id: Long)

    @Query("DELETE FROM Timetable_Table WHERE deleted_at IS NOT NULL AND deleted_at < :before")
    suspend fun purgeBefore(before: Long): Int
}

@Dao
interface NoteDao {
    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("SELECT * FROM Notes_Table WHERE subject_id = :subjectId AND status = :status AND deleted_at IS NULL ORDER BY created_date DESC")
    fun observeBySubject(subjectId: Long, status: NoteStatus): Flow<List<NoteEntity>>

    @Query("SELECT * FROM Notes_Table WHERE deleted_at IS NULL ORDER BY created_date DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM Notes_Table WHERE id = :id AND deleted_at IS NULL")
    suspend fun getById(id: Long): NoteEntity?

    /** Any note, in the Trash or not, for restoring and purging. */
    @Query("SELECT * FROM Notes_Table WHERE id = :id")
    suspend fun getAnyById(id: Long): NoteEntity?

    @Query("UPDATE Notes_Table SET deleted_at = :at WHERE id = :id")
    suspend fun softDelete(id: Long, at: Long)

    @Query("UPDATE Notes_Table SET syllabus_node_id = :nodeId WHERE id = :id")
    suspend fun setSyllabusNode(id: Long, nodeId: Long?)

    @Query("UPDATE Notes_Table SET title = :title, created_date = :createdDate WHERE id = :id")
    suspend fun setTitleAndDate(id: Long, title: String, createdDate: Long)

    @Query("UPDATE Notes_Table SET syllabus_node_id = NULL WHERE syllabus_node_id IN (:nodeIds)")
    suspend fun clearSyllabusNodes(nodeIds: List<Long>)

    @Query("UPDATE Notes_Table SET deleted_at = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("SELECT * FROM Notes_Table WHERE deleted_at IS NOT NULL ORDER BY deleted_at DESC")
    fun observeTrashed(): Flow<List<NoteEntity>>

    @Query("SELECT id FROM Notes_Table WHERE deleted_at IS NOT NULL AND deleted_at < :before")
    suspend fun trashedIdsBefore(before: Long): List<Long>
}

@Dao
interface AttachmentDao {
    @Insert
    suspend fun insert(attachment: AttachmentEntity): Long

    @Update
    suspend fun update(attachment: AttachmentEntity)

    @Delete
    suspend fun delete(attachment: AttachmentEntity)

    @Query("SELECT * FROM Attachments_Table ORDER BY created_at, id")
    fun observeAll(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM Attachments_Table WHERE note_id = :noteId ORDER BY created_at, id")
    suspend fun getForNote(noteId: Long): List<AttachmentEntity>

    @Query("SELECT * FROM Attachments_Table WHERE id = :id")
    suspend fun getById(id: Long): AttachmentEntity?
}

/** Creates an entry and its attachments together, so a failure never leaves half an entry behind. */
@Dao
abstract class EntryDao {
    @Insert
    abstract suspend fun insertNote(note: NoteEntity): Long

    @Insert
    abstract suspend fun insertAttachment(attachment: AttachmentEntity): Long

    @Transaction
    open suspend fun createWithAttachments(note: NoteEntity, attachments: List<AttachmentEntity>): Long {
        val id = insertNote(note)
        attachments.forEach { insertAttachment(it.copy(noteId = id)) }
        return id
    }
}

@Dao
interface GuideDao {
    @Insert
    suspend fun insert(guide: GuideEntity): Long

    @Delete
    suspend fun delete(guide: GuideEntity)

    @Query("SELECT * FROM Guides_Table WHERE subject_id = :subjectId ORDER BY file_name COLLATE NOCASE")
    fun observeBySubject(subjectId: Long): Flow<List<GuideEntity>>

    @Query("SELECT * FROM Guides_Table ORDER BY file_name COLLATE NOCASE")
    fun observeAll(): Flow<List<GuideEntity>>

    @Query("SELECT * FROM Guides_Table WHERE id = :id")
    suspend fun getById(id: Long): GuideEntity?

    @Query("UPDATE Guides_Table SET display_name = :name WHERE id = :id")
    suspend fun setDisplayName(id: Long, name: String?)

    @Query("UPDATE Guides_Table SET syllabus_node_id = :nodeId WHERE id = :id")
    suspend fun setSyllabusNode(id: Long, nodeId: Long?)

    @Query("UPDATE Guides_Table SET syllabus_node_id = NULL WHERE syllabus_node_id IN (:nodeIds)")
    suspend fun clearSyllabusNodes(nodeIds: List<Long>)
}

@Dao
interface SyllabusDao {
    @Insert
    suspend fun insert(node: SyllabusNodeEntity): Long

    @Insert
    suspend fun insertAll(nodes: List<SyllabusNodeEntity>): List<Long>

    @Update
    suspend fun update(node: SyllabusNodeEntity)

    @Query("DELETE FROM Syllabus_Nodes_Table WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM Syllabus_Nodes_Table WHERE subject_id = :subjectId ORDER BY position, id")
    fun observeBySubject(subjectId: Long): Flow<List<SyllabusNodeEntity>>

    @Query("SELECT * FROM Syllabus_Nodes_Table ORDER BY subject_id, position, id")
    fun observeAll(): Flow<List<SyllabusNodeEntity>>

    @Query("SELECT * FROM Syllabus_Nodes_Table WHERE id = :id")
    suspend fun getById(id: Long): SyllabusNodeEntity?
}

@Dao
interface AudioMemoDao {
    @Insert
    suspend fun insert(memo: AudioMemoEntity): Long

    @Update
    suspend fun update(memo: AudioMemoEntity)

    @Delete
    suspend fun delete(memo: AudioMemoEntity)

    @Query("SELECT * FROM Audio_Memos_Table WHERE note_id = :noteId ORDER BY id")
    fun observeForNote(noteId: Long): Flow<List<AudioMemoEntity>>
}

@Dao
interface RecallQuizDao {
    @Insert
    suspend fun insert(question: RecallQuizEntity): Long

    @Update
    suspend fun update(question: RecallQuizEntity)

    @Delete
    suspend fun delete(question: RecallQuizEntity)

    @Query("SELECT * FROM Recall_Quiz_Table WHERE next_due_date <= :today ORDER BY next_due_date, id")
    fun observeDue(today: LocalDate): Flow<List<RecallQuizEntity>>

    @Query("SELECT * FROM Recall_Quiz_Table WHERE id = :id")
    suspend fun getById(id: Long): RecallQuizEntity?
}

@Dao
interface AiHistoryDao {
    @Insert
    suspend fun insert(entry: AiHistoryEntity): Long

    @Delete
    suspend fun delete(entry: AiHistoryEntity)

    @Query("SELECT * FROM AI_History_Table ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<AiHistoryEntity>>
}

@Dao
interface UserStatsDao {
    @Insert
    suspend fun insert(stats: UserStatsEntity): Long

    @Update
    suspend fun update(stats: UserStatsEntity)

    @Query("SELECT * FROM User_Stats_Table WHERE date BETWEEN :start AND :end ORDER BY date, id")
    fun observeBetween(start: LocalDate, end: LocalDate): Flow<List<UserStatsEntity>>

    @Query("SELECT COALESCE(SUM(study_duration_minutes), 0) FROM User_Stats_Table WHERE date = :date")
    fun observeMinutesForDate(date: LocalDate): Flow<Int>
}

@Dao
interface MomentumLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MomentumLogEntity)

    @Query("SELECT * FROM Momentum_Log_Table ORDER BY date DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<MomentumLogEntity>>
}

@Dao
interface RecallAttemptDao {
    @Insert
    suspend fun insert(attempt: RecallAttemptEntity): Long

    @Query("SELECT * FROM Recall_Attempts_Table ORDER BY answered_at DESC")
    fun observeAll(): Flow<List<RecallAttemptEntity>>
}

/**
 * Deleting a subject together with everything filed under it. The subject's tables use RESTRICT, so
 * the rows that point at it have to go first, all in one transaction. Deleting the notes also
 * removes their audio memos and recall questions (those cascade); AI history only loses its link.
 */
@Dao
abstract class SubjectCascadeDao {
    @Query(
        "SELECT (SELECT COUNT(*) FROM Attendance_Table WHERE subject_id = :id) + " +
            "(SELECT COUNT(*) FROM Exams_Table WHERE subject_id = :id AND deleted_at IS NULL) + " +
            "(SELECT COUNT(*) FROM Timetable_Table WHERE subject_id = :id AND deleted_at IS NULL) + " +
            "(SELECT COUNT(*) FROM Notes_Table WHERE subject_id = :id AND deleted_at IS NULL) + " +
            "(SELECT COUNT(*) FROM Guides_Table WHERE subject_id = :id)",
    )
    abstract suspend fun entryCount(id: Long): Int

    @Query("DELETE FROM Attendance_Table WHERE subject_id = :id")
    abstract suspend fun deleteAttendance(id: Long)

    @Query("DELETE FROM Exams_Table WHERE subject_id = :id")
    abstract suspend fun deleteExams(id: Long)

    @Query("DELETE FROM Timetable_Table WHERE subject_id = :id")
    abstract suspend fun deleteTimetable(id: Long)

    @Query("DELETE FROM Notes_Table WHERE subject_id = :id")
    abstract suspend fun deleteNotes(id: Long)

    @Query("DELETE FROM Guides_Table WHERE subject_id = :id")
    abstract suspend fun deleteGuides(id: Long)

    @Query("DELETE FROM Subjects_Table WHERE id = :id")
    abstract suspend fun deleteSubject(id: Long)

    /** Rows of this subject that are in the Trash. They still point at it, so they go before the subject can. */
    @Query("DELETE FROM Exams_Table WHERE subject_id = :id AND deleted_at IS NOT NULL")
    abstract suspend fun purgeTrashedExams(id: Long)

    @Query("DELETE FROM Timetable_Table WHERE subject_id = :id AND deleted_at IS NOT NULL")
    abstract suspend fun purgeTrashedTimetable(id: Long)

    @Query("DELETE FROM Notes_Table WHERE subject_id = :id AND deleted_at IS NOT NULL")
    abstract suspend fun purgeTrashedNotes(id: Long)

    @Transaction
    open suspend fun purgeTrashedFor(id: Long) {
        purgeTrashedExams(id)
        purgeTrashedTimetable(id)
        purgeTrashedNotes(id)
    }

    @Transaction
    open suspend fun deleteWithEntries(id: Long) {
        deleteAttendance(id)
        deleteExams(id)
        deleteTimetable(id)
        deleteNotes(id)
        deleteGuides(id)
        deleteSubject(id)
    }
}

@Dao
interface NoteVersionDao {
    @Insert
    suspend fun insert(version: NoteVersionEntity): Long

    @Query("SELECT * FROM Note_Versions_Table WHERE note_id = :noteId ORDER BY saved_at DESC, id DESC")
    suspend fun forNote(noteId: Long): List<NoteVersionEntity>

    @Query("SELECT * FROM Note_Versions_Table WHERE id = :id")
    suspend fun getById(id: Long): NoteVersionEntity?

    /** Keeps only the newest [keep] versions of a note. */
    @Query("DELETE FROM Note_Versions_Table WHERE note_id = :noteId AND id NOT IN (SELECT id FROM Note_Versions_Table WHERE note_id = :noteId ORDER BY saved_at DESC, id DESC LIMIT :keep)")
    suspend fun trim(noteId: Long, keep: Int)
}

@Dao
interface FlashcardDao {
    @Insert
    suspend fun insert(card: FlashcardEntity): Long

    @Update
    suspend fun update(card: FlashcardEntity)

    @Query("DELETE FROM Flashcards_Table WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM Flashcards_Table ORDER BY due_date, id")
    fun observeAll(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM Flashcards_Table WHERE id = :id")
    suspend fun getById(id: Long): FlashcardEntity?
}

@Dao
interface StudyGoalDao {
    @Insert
    suspend fun insert(goal: StudyGoalEntity): Long

    @Update
    suspend fun update(goal: StudyGoalEntity)

    @Query("DELETE FROM Study_Goals_Table WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM Study_Goals_Table ORDER BY done, CASE WHEN target_date IS NULL THEN 1 ELSE 0 END, target_date, id")
    fun observeAll(): Flow<List<StudyGoalEntity>>

    @Query("SELECT * FROM Study_Goals_Table WHERE id = :id")
    suspend fun getById(id: Long): StudyGoalEntity?
}

@Dao
interface EventDao {
    @Insert
    suspend fun insert(event: EventEntity): Long

    @Update
    suspend fun update(event: EventEntity)

    @Query("DELETE FROM Events_Table WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM Events_Table ORDER BY date, start_time, id")
    fun observeAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM Events_Table WHERE id = :id")
    suspend fun getById(id: Long): EventEntity?
}
