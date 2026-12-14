package skywa1ker404.absencium.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import skywa1ker404.absencium.logging.DebugLogger

/**
 * The single local database for the app: `Absencium.db`. Its name is a stable identifier (see docs/IDENTITY.md).
 *
 * Upgrades keep the user's data: change an entity, bump [version] and add a Migration (logging through [DebugLogger]).
 * `fallbackToDestructiveMigration` is never used.
 */
@Database(
    entities = [
        SubjectEntity::class,
        AttendanceEntity::class,
        HolidayEntity::class,
        ExamEntity::class,
        TimetableEntity::class,
        NoteEntity::class,
        GuideEntity::class,
        AudioMemoEntity::class,
        RecallQuizEntity::class,
        AiHistoryEntity::class,
        UserStatsEntity::class,
        MomentumLogEntity::class,
        RecallAttemptEntity::class,
        AttachmentEntity::class,
        SyllabusNodeEntity::class,
        NoteVersionEntity::class,
        FlashcardEntity::class,
        StudyGoalEntity::class,
        EventEntity::class,
    ],
    version = 7,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AbsenciumDatabase : RoomDatabase() {

    abstract fun subjectDao(): SubjectDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun holidayDao(): HolidayDao
    abstract fun examDao(): ExamDao
    abstract fun timetableDao(): TimetableDao
    abstract fun noteDao(): NoteDao
    abstract fun guideDao(): GuideDao
    abstract fun audioMemoDao(): AudioMemoDao
    abstract fun recallQuizDao(): RecallQuizDao
    abstract fun aiHistoryDao(): AiHistoryDao
    abstract fun userStatsDao(): UserStatsDao
    abstract fun momentumLogDao(): MomentumLogDao
    abstract fun recallAttemptDao(): RecallAttemptDao
    abstract fun subjectCascadeDao(): SubjectCascadeDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun entryDao(): EntryDao
    abstract fun syllabusDao(): SyllabusDao
    abstract fun noteVersionDao(): NoteVersionDao
    abstract fun flashcardDao(): FlashcardDao
    abstract fun studyGoalDao(): StudyGoalDao
    abstract fun eventDao(): EventDao

    companion object {
        const val DATABASE_NAME = "Absencium.db"
        private const val TAG = "Room"

        // Absencium's schema history: version 1 is the first released schema. Every change after it needs a version bump
        // and a Migration added to the list below, never a destructive reset. The schema JSON of each version is exported
        // to app/schemas and checked by CI, so an edit without a version bump fails the build.
        private val MIGRATIONS: Array<Migration> = arrayOf(Migration2, Migration3, Migration4, Migration5, Migration6, Migration7)

        @Volatile
        private var instance: AbsenciumDatabase? = null

        fun get(context: Context): AbsenciumDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AbsenciumDatabase::class.java,
                    DATABASE_NAME,
                ).addMigrations(*MIGRATIONS)
                    .addCallback(TouchTriggers)
                    .build().also { instance = it }
            }

        /**
         * Opens the database now, which is when Room creates it or runs migrations, and logs the
         * outcome. Open and migration failures are written to debug.log with the full stack trace.
         * Call from a background thread. Failures are logged, not rethrown: the next real query
         * will throw again and surface through the crash handler.
         */
        fun verifyOpen(context: Context) {
            try {
                val database = get(context).openHelper.writableDatabase
                val tables = mutableListOf<String>()
                database.query(
                    "SELECT name FROM sqlite_master WHERE type = 'table' " +
                        "AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' " +
                        "AND name != 'room_master_table' ORDER BY name",
                ).use { cursor ->
                    while (cursor.moveToNext()) tables.add(cursor.getString(0))
                }
                DebugLogger.i(
                    TAG,
                    "Database ready: $DATABASE_NAME version=${database.version} " +
                        "tables(${tables.size})=${tables.joinToString()}",
                )
            } catch (t: Throwable) {
                DebugLogger.e(TAG, "Database failed to open or migrate: $DATABASE_NAME", t)
            }
        }

        /** Tables whose rows carry `uuid` and `updated_at`. */
        val TOUCHED_TABLES = listOf(
            "Subjects_Table", "Attendance_Table", "Holidays_Table", "Exams_Table",
            "Timetable_Table", "Notes_Table", "Attachments_Table", "Guides_Table",
        )

        /** Tables that got `uuid` and `updated_at` in version 3 (not in version 2, so Migration2 must not touch them). */
        val TOUCHED_TABLES_V3 = listOf("Syllabus_Nodes_Table")

        /** Tables whose rows can be moved to the Trash (`deleted_at`). */
        val TRASHABLE_TABLES = listOf("Holidays_Table", "Exams_Table", "Timetable_Table", "Notes_Table")
    }
}

/**
 * Version 2: stable ids, change times, trash marks and the teacher of a lecture. Every statement only adds to the schema
 * or fills the new columns, so existing rows keep all their data.
 */
internal object Migration2 : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (sql in statements()) db.execSQL(sql)
    }

    /** The statements, as plain text so they can also be run against a copy of the version 1 schema outside Android. */
    fun statements(): List<String> {
        val out = mutableListOf<String>()
        val uuidExpr = "lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || substr(hex(randomblob(2)), 2) || '-' || " +
            "substr('89ab', 1 + (abs(random()) % 4), 1) || substr(hex(randomblob(2)), 2) || '-' || hex(randomblob(6)))"
        val nowMs = "CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER)"
        for (table in AbsenciumDatabase.TOUCHED_TABLES) {
            out += "ALTER TABLE `$table` ADD COLUMN `uuid` TEXT NOT NULL DEFAULT ''"
            out += "UPDATE `$table` SET `uuid` = $uuidExpr"
            out += "CREATE UNIQUE INDEX IF NOT EXISTS `index_${table}_uuid` ON `$table` (`uuid`)"
            // Notes already had updated_at in version 1.
            if (table != "Notes_Table") {
                out += "ALTER TABLE `$table` ADD COLUMN `updated_at` INTEGER NOT NULL DEFAULT 0"
                out += "UPDATE `$table` SET `updated_at` = $nowMs"
            }
        }
        for (table in AbsenciumDatabase.TRASHABLE_TABLES) {
            out += "ALTER TABLE `$table` ADD COLUMN `deleted_at` INTEGER"
        }
        out += "ALTER TABLE `Timetable_Table` ADD COLUMN `teacher` TEXT"
        return out
    }
}

/**
 * Version 3: the syllabus tree and the link from notes and study material to a syllabus node. Only adds a table and two
 * nullable columns, so existing rows keep all their data. The table text matches what Room expects for the entity.
 */
internal object Migration3 : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (sql in statements()) db.execSQL(sql)
    }

    fun statements(): List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `Syllabus_Nodes_Table` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`subject_id` INTEGER NOT NULL, `parent_id` INTEGER, `title` TEXT NOT NULL, `details` TEXT, " +
            "`status` TEXT NOT NULL DEFAULT 'NOT_STARTED', `position` INTEGER NOT NULL DEFAULT 0, " +
            "`uuid` TEXT NOT NULL DEFAULT '', `updated_at` INTEGER NOT NULL DEFAULT 0, " +
            "FOREIGN KEY(`subject_id`) REFERENCES `Subjects_Table`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
            "FOREIGN KEY(`parent_id`) REFERENCES `Syllabus_Nodes_Table`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_Syllabus_Nodes_Table_subject_id` ON `Syllabus_Nodes_Table` (`subject_id`)",
        "CREATE INDEX IF NOT EXISTS `index_Syllabus_Nodes_Table_parent_id` ON `Syllabus_Nodes_Table` (`parent_id`)",
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_Syllabus_Nodes_Table_uuid` ON `Syllabus_Nodes_Table` (`uuid`)",
        "ALTER TABLE `Notes_Table` ADD COLUMN `syllabus_node_id` INTEGER",
        "ALTER TABLE `Guides_Table` ADD COLUMN `syllabus_node_id` INTEGER",
    )
}

/**
 * Keeps `updated_at` current without every write having to remember it: after any update that did not itself change
 * `updated_at`, the row gets the current time. Created on every open (idempotent), so a restored database has them too.
 * SQLite does not run a trigger from its own update unless recursive triggers are on, which they are not.
 */
internal object TouchTriggers : RoomDatabase.Callback() {
    override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)
        for (sql in statements()) db.execSQL(sql)
    }

    fun statements(): List<String> = (AbsenciumDatabase.TOUCHED_TABLES + AbsenciumDatabase.TOUCHED_TABLES_V3).map { table ->
        "CREATE TRIGGER IF NOT EXISTS `touch_$table` AFTER UPDATE ON `$table` FOR EACH ROW " +
            "WHEN NEW.`updated_at` = OLD.`updated_at` BEGIN " +
            "UPDATE `$table` SET `updated_at` = CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER) " +
            "WHERE `rowid` = NEW.`rowid`; END"
    }
}

/**
 * Version 4: a pass mark and an attendance goal per subject, the marks of an exam, the kind of a lecture and the history of a note's
 * text. Every statement only adds, so existing rows keep all their data.
 */
internal object Migration4 : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (sql in statements()) db.execSQL(sql)
    }

    fun statements(): List<String> = listOf(
        "ALTER TABLE `Subjects_Table` ADD COLUMN `pass_mark` REAL NOT NULL DEFAULT 40.0",
        "ALTER TABLE `Subjects_Table` ADD COLUMN `attendance_goal` INTEGER",
        "ALTER TABLE `Exams_Table` ADD COLUMN `marks_obtained` REAL",
        "ALTER TABLE `Exams_Table` ADD COLUMN `max_marks` REAL",
        "ALTER TABLE `Timetable_Table` ADD COLUMN `lecture_type` TEXT NOT NULL DEFAULT 'LECTURE'",
        "CREATE TABLE IF NOT EXISTS `Note_Versions_Table` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`note_id` INTEGER NOT NULL, `title` TEXT NOT NULL, `body_text` TEXT NOT NULL, `saved_at` INTEGER NOT NULL, " +
            "FOREIGN KEY(`note_id`) REFERENCES `Notes_Table`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_Note_Versions_Table_note_id` ON `Note_Versions_Table` (`note_id`)",
    )
}

/** Version 5: flashcards with their review schedule, study goals (the to-do list) and the student's own events. Three new tables; nothing existing changes. */
internal object Migration5 : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (sql in statements()) db.execSQL(sql)
    }

    fun statements(): List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `Flashcards_Table` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `subject_id` INTEGER, " +
            "`front` TEXT NOT NULL, `back` TEXT NOT NULL, `due_date` TEXT NOT NULL, `interval_days` INTEGER NOT NULL DEFAULT 0, " +
            "`ease` REAL NOT NULL DEFAULT 2.5, `reps` INTEGER NOT NULL DEFAULT 0, `lapses` INTEGER NOT NULL DEFAULT 0, `created_at` INTEGER NOT NULL)",
        "CREATE INDEX IF NOT EXISTS `index_Flashcards_Table_subject_id` ON `Flashcards_Table` (`subject_id`)",
        "CREATE INDEX IF NOT EXISTS `index_Flashcards_Table_due_date` ON `Flashcards_Table` (`due_date`)",
        "CREATE TABLE IF NOT EXISTS `Study_Goals_Table` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `subject_id` INTEGER, " +
            "`title` TEXT NOT NULL, `target_date` TEXT, `done` INTEGER NOT NULL DEFAULT 0, `priority` TEXT NOT NULL DEFAULT 'NORMAL', `created_at` INTEGER NOT NULL)",
        "CREATE INDEX IF NOT EXISTS `index_Study_Goals_Table_subject_id` ON `Study_Goals_Table` (`subject_id`)",
        "CREATE INDEX IF NOT EXISTS `index_Study_Goals_Table_target_date` ON `Study_Goals_Table` (`target_date`)",
        "CREATE TABLE IF NOT EXISTS `Events_Table` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `date` TEXT NOT NULL, " +
            "`start_time` TEXT, `end_time` TEXT, `category` TEXT NOT NULL DEFAULT 'Event', `notes` TEXT, `subject_id` INTEGER, " +
            "`repeat` TEXT NOT NULL DEFAULT 'NONE', `remind_minutes` INTEGER, `created_at` INTEGER NOT NULL)",
        "CREATE INDEX IF NOT EXISTS `index_Events_Table_date` ON `Events_Table` (`date`)",
        "CREATE INDEX IF NOT EXISTS `index_Events_Table_subject_id` ON `Events_Table` (`subject_id`)",
    )
}

/** Version 6: study material can be renamed. One nullable column holds the chosen name; the stored file keeps its own name. */
internal object Migration6 : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (sql in statements()) db.execSQL(sql)
    }

    fun statements(): List<String> = listOf(
        "ALTER TABLE `Guides_Table` ADD COLUMN `display_name` TEXT",
    )
}

/** Version 7: to-dos can repeat and carry a reminder. Existing to-dos stay as they are (no repeat, no reminder). */
internal object Migration7 : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (sql in statements()) db.execSQL(sql)
    }

    fun statements(): List<String> = listOf(
        "ALTER TABLE `Study_Goals_Table` ADD COLUMN `repeat` TEXT NOT NULL DEFAULT 'NONE'",
        "ALTER TABLE `Study_Goals_Table` ADD COLUMN `remind_minutes` INTEGER",
    )
}
