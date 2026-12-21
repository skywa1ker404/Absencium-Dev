package skywa1ker404.absencium.data.settings

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import skywa1ker404.absencium.data.ai.AiProvider
import skywa1ker404.absencium.data.ai.ApiStyle
import skywa1ker404.absencium.logging.DebugLogger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.IOException

// A settings file that cannot be read (damaged by a crash or a bad restore) is replaced by defaults instead of crashing the
// app on every start; the reason is logged.
private val Context.settingsDataStore by preferencesDataStore(
    name = "absencium_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { error ->
        DebugLogger.e("Settings", "The settings file was damaged and has been reset to the defaults", error)
        emptyPreferences()
    },
)

/**
 * Source of truth for [AppSettings]. Reads are a Flow so the UI follows every change,
 * and writes are suspend functions that finish once the value is on disk.
 */
class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    /** What this phone starts with until the user picks a level. Read once, off the settings path. */
    val deviceProfile: DeviceProfile by lazy { DeviceProfile.read(context.applicationContext) }

    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                DebugLogger.e(TAG, "Could not read settings, using defaults", error)
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { it.toAppSettings() }

    suspend fun setOnboardingComplete(value: Boolean) = write(Keys.ONBOARDING_COMPLETE, value)

    suspend fun setDisplayName(value: String) = write(Keys.DISPLAY_NAME, value.trim().take(40))
    suspend fun setProfileDetails(course: String, year: String, college: String) {
        dataStore.edit {
            it[Keys.PROFILE_COURSE] = course.trim().take(60)
            it[Keys.PROFILE_YEAR] = year.trim().take(30)
            it[Keys.PROFILE_COLLEGE] = college.trim().take(80)
        }
    }

    suspend fun setProfileDepartment(value: String) = write(Keys.PROFILE_DEPARTMENT, value.trim().take(60))

    suspend fun setProfileAvatar(fileName: String) = write(Keys.PROFILE_AVATAR, fileName)

    suspend fun setThemeMode(value: ThemeMode) {
        DebugLogger.i("Theme", "Mode set to ${value.name}")
        write(Keys.THEME_MODE, value.name)
    }

    suspend fun setMarksScale(value: skywa1ker404.absencium.data.settings.MarksScale) = write(Keys.MARKS_SCALE, value.name)

    suspend fun setColorEngine(value: ColorEngine) {
        DebugLogger.i("Theme", "Colour engine set to ${value.name}")
        write(Keys.COLOR_ENGINE, value.name)
    }

    /** Picking a preset also switches the engine to Presets, in one write, so the theme changes at once. */
    suspend fun setThemePreset(value: ThemePreset) {
        dataStore.edit {
            it[Keys.THEME_PRESET] = value.name
            it[Keys.COLOR_ENGINE] = ColorEngine.PRESET.name
        }
    }

    suspend fun setIntroSeen(value: Boolean) = write(Keys.INTRO_SEEN, value)

    suspend fun setLiquidGlass(value: Boolean) = setAppStyle(if (value) AppStyle.LIQUID_GLASS else AppStyle.DEFAULT)

    /** One look at a time; the old Liquid Glass switch is kept in step so older backups and code read the same thing. */
    suspend fun setAppStyle(value: AppStyle) {
        DebugLogger.i("Theme", "Style set to ${value.name}")
        dataStore.edit {
            it[Keys.APP_STYLE] = value.name
            it[Keys.LIQUID_GLASS] = value == AppStyle.LIQUID_GLASS
        }
    }

    suspend fun setFrostedOverlays(value: Boolean) = write(Keys.FROSTED_OVERLAYS, value)

    suspend fun setGlassBlur(dp: Int) = write(
        Keys.GLASS_BLUR,
        dp.coerceIn(AppSettings.MIN_GLASS_BLUR, AppSettings.MAX_GLASS_BLUR),
    )

    suspend fun setVisualQuality(value: VisualQuality) = write(Keys.VISUAL_QUALITY, value.name)

    suspend fun setPureBlack(value: Boolean) = write(Keys.PURE_BLACK, value)

    suspend fun setDisplaySize(value: DisplaySize) = write(Keys.DISPLAY_SIZE, value.name)

    suspend fun setCornerRadius(dp: Int) = write(Keys.CORNER_RADIUS, dp.coerceIn(AppSettings.MIN_CORNER_RADIUS, AppSettings.MAX_CORNER_RADIUS))

    suspend fun setAvatarShape(value: AvatarShape) = write(Keys.AVATAR_SHAPE, value.name)

    suspend fun setAvatarFrame(value: Boolean) = write(Keys.AVATAR_FRAME, value)

    suspend fun setAiActionsKeepDays(days: Int) = write(Keys.AI_ACTIONS_KEEP_DAYS, days.coerceAtLeast(0))

    suspend fun setHapticsEnabled(value: Boolean) = write(Keys.HAPTICS_ENABLED, value)
    suspend fun setReduceMotion(value: Boolean) = write(Keys.REDUCE_MOTION, value)
    suspend fun setVaultCardMode(value: Boolean) = write(Keys.VAULT_CARD_MODE, value)
    suspend fun setWeekStart(value: String) = write(Keys.WEEK_START, value)
    suspend fun setSubtleHaptics(value: Boolean) = write(Keys.SUBTLE_HAPTICS, value)
    suspend fun setBottomBarAnchored(value: Boolean) = write(Keys.BOTTOM_BAR_ANCHORED, value)

    suspend fun setBottomBarLabels(value: Boolean) = write(Keys.BOTTOM_BAR_LABELS, value)

    suspend fun setAttendanceThreshold(percent: Int) = write(
        Keys.ATTENDANCE_THRESHOLD,
        percent.coerceIn(AppSettings.MIN_ATTENDANCE_THRESHOLD, AppSettings.MAX_ATTENDANCE_THRESHOLD),
    )

    suspend fun setRemindLectureMinutes(minutes: Int) = write(Keys.REMIND_LECTURE_MINUTES, minutes.coerceIn(0, 120))

    suspend fun setRemindExamDays(days: Int) = write(Keys.REMIND_EXAM_DAYS, days.coerceIn(0, 14))

    suspend fun setRemindLowAttendance(value: Boolean) = write(Keys.REMIND_LOW_ATTENDANCE, value)

    /** Saves the colours and switches the engine to Custom in one write, so the theme changes at once. */
    suspend fun setCustomColors(value: String) {
        dataStore.edit {
            it[Keys.CUSTOM_COLORS] = value
            it[Keys.COLOR_ENGINE] = ColorEngine.CUSTOM.name
        }
    }

    suspend fun setSemesterArchive(value: String) = write(Keys.SEMESTER_ARCHIVE, value)

    suspend fun setSemesterDates(start: String, end: String) {
        dataStore.edit {
            it[Keys.SEMESTER_START] = start
            it[Keys.SEMESTER_END] = end
        }
    }

    suspend fun setPracticalWeight(weight: Int) = write(Keys.PRACTICAL_WEIGHT, weight.coerceIn(1, 4))

    suspend fun setAttendanceUnitMinutes(minutes: Int) = write(Keys.ATTENDANCE_UNIT_MINUTES, minutes.coerceIn(0, 240))

    suspend fun setExactReminders(value: Boolean) = write(Keys.EXACT_REMINDERS, value)

    suspend fun setRemindExamHour(hour: Int) = write(Keys.REMIND_EXAM_HOUR, hour.coerceIn(0, 23))

    suspend fun setRemindLowAttendanceHour(hour: Int) = write(Keys.REMIND_LOW_ATTENDANCE_HOUR, hour.coerceIn(0, 23))

    suspend fun setFocusGraceMinutes(minutes: Int) = write(Keys.FOCUS_GRACE_MINUTES, minutes.coerceIn(1, 60))

    suspend fun setFocusMinutes(minutes: Int) = write(Keys.FOCUS_MINUTES, minutes.coerceIn(5, 120))

    suspend fun setShortBreakMinutes(minutes: Int) = write(Keys.SHORT_BREAK_MINUTES, minutes.coerceIn(1, 30))

    suspend fun setExamModeAutoSilence(value: Boolean) = write(Keys.EXAM_MODE_AUTO_SILENCE, value)

    suspend fun setAskAiEnabled(value: Boolean) = write(Keys.ASK_AI_ENABLED, value)
    suspend fun setOfflineMode(value: Boolean) = write(Keys.OFFLINE_MODE, value)
    suspend fun setQuietUntil(value: Long) = write(Keys.QUIET_UNTIL, value)
    suspend fun setQuietEssential(value: String) = write(Keys.QUIET_ESSENTIAL, value)
    suspend fun setSearchImagesEnabled(value: Boolean) = write(Keys.SEARCH_IMAGES_ENABLED, value)
    suspend fun setGenerateImagesEnabled(value: Boolean) = write(Keys.GENERATE_IMAGES_ENABLED, value)

    /** Saves the whole AI connection in one write so the settings never hold half of it. */
    suspend fun setAiConnection(provider: AiProvider, baseUrl: String, model: String, style: ApiStyle) {
        dataStore.edit {
            it[Keys.AI_PROVIDER] = provider.name
            it[Keys.AI_BASE_URL] = baseUrl
            it[Keys.AI_MODEL] = model
            it[Keys.AI_API_STYLE] = style.name
        }
    }


    suspend fun setMomentumTrackerEnabled(value: Boolean) = write(Keys.MOMENTUM_ENABLED, value)

    suspend fun setSemesterManagerEnabled(value: Boolean) = write(Keys.SEMESTER_MANAGER_ENABLED, value)

    suspend fun setLowStorageCompressorEnabled(value: Boolean) = write(Keys.LOW_STORAGE_COMPRESSOR_ENABLED, value)

    suspend fun setSaturdayHoliday(value: Boolean) = write(Keys.SATURDAY_HOLIDAY, value)

    suspend fun setSundayHoliday(value: Boolean) = write(Keys.SUNDAY_HOLIDAY, value)


    suspend fun setBackupParts(parts: Set<skywa1ker404.absencium.data.backup.BackupPart>) {
        dataStore.edit { it[Keys.BACKUP_PARTS] = skywa1ker404.absencium.data.backup.BackupPart.format(parts) }
    }

    suspend fun setLastBackup(at: Long, note: String) {
        dataStore.edit {
            it[Keys.LAST_BACKUP_AT] = at
            it[Keys.LAST_BACKUP_NOTE] = note
        }
    }

    /**
     * Every saved setting as JSON, for a backup. Secrets are not in DataStore at all (the AI key lives in its own encrypted
     * vault), and the per-phone backup status is left out.
     */
    suspend fun exportJson(): String {
        val prefs = try {
            dataStore.data.first()
        } catch (e: IOException) {
            emptyPreferences()
        }
        val values = JSONObject()
        prefs.asMap().forEach { (key, value) ->
            if (key.name in Keys.NOT_IN_BACKUP) return@forEach
            when (value) {
                is Boolean, is Int, is Long, is String -> values.put(key.name, value)
            }
        }
        return JSONObject().put("version", 1).put("values", values).toString()
    }

    /** Applies settings from a backup. Only keys this app knows, with the type it expects, are taken; the rest is ignored. */
    suspend fun importJson(json: String): Boolean {
        val values = try {
            JSONObject(json).getJSONObject("values")
        } catch (e: Exception) {
            DebugLogger.w(TAG, "Settings in the backup could not be read: ${e.message}")
            return false
        }
        dataStore.edit { prefs ->
            val names = values.keys()
            while (names.hasNext()) {
                val name = names.next()
                if (name in Keys.NOT_IN_BACKUP) continue
                val raw = values.opt(name)
                when {
                    name in Keys.BOOLEANS && raw is Boolean -> prefs[booleanPreferencesKey(name)] = raw
                    name in Keys.INTS && raw is Int -> prefs[intPreferencesKey(name)] = raw
                    name in Keys.STRINGS && raw is String -> prefs[stringPreferencesKey(name)] = raw
                }
            }
        }
        return true
    }

    private suspend fun <T> write(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }

    private object Keys {
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val PROFILE_COURSE = stringPreferencesKey("profile_course")
        val PROFILE_YEAR = stringPreferencesKey("profile_year")
        val PROFILE_COLLEGE = stringPreferencesKey("profile_college")
        val PROFILE_DEPARTMENT = stringPreferencesKey("profile_department")
        val PROFILE_AVATAR = stringPreferencesKey("profile_avatar")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MARKS_SCALE = stringPreferencesKey("marks_scale")
        val COLOR_ENGINE = stringPreferencesKey("color_engine")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val INTRO_SEEN = booleanPreferencesKey("intro_seen")
        val LIQUID_GLASS = booleanPreferencesKey("liquid_glass")
        val APP_STYLE = stringPreferencesKey("app_style")
        val GLASS_BLUR = intPreferencesKey("glass_blur_dp")
        val AI_ACTIONS_KEEP_DAYS = intPreferencesKey("ai_actions_keep_days")
        val FROSTED_OVERLAYS = booleanPreferencesKey("frosted_overlays")
        val VISUAL_QUALITY = stringPreferencesKey("visual_quality")
        val PURE_BLACK = booleanPreferencesKey("pure_black")
        val DISPLAY_SIZE = stringPreferencesKey("display_size")
        val CORNER_RADIUS = intPreferencesKey("corner_radius_dp")
        val AVATAR_SHAPE = stringPreferencesKey("avatar_shape")
        val AVATAR_FRAME = booleanPreferencesKey("avatar_frame")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val VAULT_CARD_MODE = booleanPreferencesKey("vault_card_mode")
        val SUBTLE_HAPTICS = booleanPreferencesKey("subtle_haptics")
        val WEEK_START = stringPreferencesKey("week_start")
        val BOTTOM_BAR_ANCHORED = booleanPreferencesKey("bottom_bar_anchored")
        val BOTTOM_BAR_LABELS = booleanPreferencesKey("bottom_bar_labels")
        val ATTENDANCE_THRESHOLD = intPreferencesKey("attendance_threshold_percent")
        val FOCUS_GRACE_MINUTES = intPreferencesKey("focus_grace_minutes")
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
        val SHORT_BREAK_MINUTES = intPreferencesKey("short_break_minutes")
        val REMIND_LECTURE_MINUTES = intPreferencesKey("remind_lecture_minutes")
        val REMIND_EXAM_DAYS = intPreferencesKey("remind_exam_days")
        val REMIND_LOW_ATTENDANCE = booleanPreferencesKey("remind_low_attendance")
        val EXACT_REMINDERS = booleanPreferencesKey("exact_reminders")
        val REMIND_EXAM_HOUR = intPreferencesKey("remind_exam_hour")
        val SEMESTER_START = stringPreferencesKey("semester_start")
        val SEMESTER_END = stringPreferencesKey("semester_end")
        val SEMESTER_ARCHIVE = stringPreferencesKey("semester_archive")
        val CUSTOM_COLORS = stringPreferencesKey("custom_colors")
        val PRACTICAL_WEIGHT = intPreferencesKey("practical_weight")
        val ATTENDANCE_UNIT_MINUTES = intPreferencesKey("attendance_unit_minutes")
        val REMIND_LOW_ATTENDANCE_HOUR = intPreferencesKey("remind_low_attendance_hour")
        val EXAM_MODE_AUTO_SILENCE = booleanPreferencesKey("exam_mode_auto_silence")
        val ASK_AI_ENABLED = booleanPreferencesKey("ask_ai_enabled")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val SEARCH_IMAGES_ENABLED = booleanPreferencesKey("search_images_enabled")
        val GENERATE_IMAGES_ENABLED = booleanPreferencesKey("generate_images_enabled")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val AI_API_STYLE = stringPreferencesKey("ai_api_style")
        val MOMENTUM_ENABLED = booleanPreferencesKey("momentum_tracker_enabled")
        val SEMESTER_MANAGER_ENABLED = booleanPreferencesKey("semester_manager_enabled")
        val LOW_STORAGE_COMPRESSOR_ENABLED = booleanPreferencesKey("low_storage_compressor_enabled")
        val SATURDAY_HOLIDAY = booleanPreferencesKey("saturday_holiday")
        val SUNDAY_HOLIDAY = booleanPreferencesKey("sunday_holiday")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val QUIET_UNTIL = longPreferencesKey("quiet_until")
        val QUIET_ESSENTIAL = stringPreferencesKey("quiet_essential")
        val LAST_BACKUP_NOTE = stringPreferencesKey("last_backup_note")

        /** Per-phone state that a backup must not carry over. */
        val BACKUP_PARTS = stringPreferencesKey("backup_parts")
        val NOT_IN_BACKUP = setOf(QUIET_UNTIL.name, LAST_BACKUP_AT.name, LAST_BACKUP_NOTE.name, BACKUP_PARTS.name)

        // The keys a restore may set, by type. A key not listed here is never imported.
        val BOOLEANS = setOf(
            ONBOARDING_COMPLETE, INTRO_SEEN, LIQUID_GLASS, FROSTED_OVERLAYS, PURE_BLACK, AVATAR_FRAME, HAPTICS_ENABLED, REDUCE_MOTION, VAULT_CARD_MODE, SUBTLE_HAPTICS, BOTTOM_BAR_ANCHORED, BOTTOM_BAR_LABELS, EXAM_MODE_AUTO_SILENCE, ASK_AI_ENABLED, OFFLINE_MODE,
            SEARCH_IMAGES_ENABLED, GENERATE_IMAGES_ENABLED,
            MOMENTUM_ENABLED, SEMESTER_MANAGER_ENABLED, LOW_STORAGE_COMPRESSOR_ENABLED, SATURDAY_HOLIDAY, SUNDAY_HOLIDAY, REMIND_LOW_ATTENDANCE, EXACT_REMINDERS,
        ).map { it.name }.toSet()
        val INTS = setOf(AI_ACTIONS_KEEP_DAYS, GLASS_BLUR, CORNER_RADIUS, ATTENDANCE_THRESHOLD, FOCUS_GRACE_MINUTES, FOCUS_MINUTES, SHORT_BREAK_MINUTES, REMIND_LECTURE_MINUTES, REMIND_EXAM_DAYS, REMIND_EXAM_HOUR, REMIND_LOW_ATTENDANCE_HOUR, PRACTICAL_WEIGHT, ATTENDANCE_UNIT_MINUTES).map { it.name }.toSet()
        val STRINGS = setOf(
            DISPLAY_NAME, PROFILE_COURSE, PROFILE_YEAR, PROFILE_COLLEGE, PROFILE_DEPARTMENT, THEME_MODE, MARKS_SCALE, COLOR_ENGINE, APP_STYLE, DISPLAY_SIZE, AVATAR_SHAPE, THEME_PRESET, VISUAL_QUALITY, AI_PROVIDER, AI_BASE_URL, AI_MODEL, AI_API_STYLE, SEMESTER_START, SEMESTER_END, SEMESTER_ARCHIVE, CUSTOM_COLORS, WEEK_START,
        ).map { it.name }.toSet()
    }

    /** The stored style; a phone that only has the older Liquid Glass switch (or the even older engine) maps to Liquid Glass. */
    private fun styleFrom(prefs: Preferences): AppStyle {
        val stored = prefs[Keys.APP_STYLE]
        if (stored != null) return AppStyle.entries.firstOrNull { it.name == stored } ?: AppStyle.DEFAULT
        return if (prefs[Keys.LIQUID_GLASS] ?: (prefs[Keys.COLOR_ENGINE] == "LIQUID_GLASS")) AppStyle.LIQUID_GLASS else AppStyle.DEFAULT
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            introSeen = this[Keys.INTRO_SEEN] ?: defaults.introSeen,
            onboardingComplete = this[Keys.ONBOARDING_COMPLETE] ?: defaults.onboardingComplete,
            displayName = this[Keys.DISPLAY_NAME] ?: defaults.displayName,
            profileCourse = this[Keys.PROFILE_COURSE] ?: defaults.profileCourse,
            profileYear = this[Keys.PROFILE_YEAR] ?: defaults.profileYear,
            profileCollege = this[Keys.PROFILE_COLLEGE] ?: defaults.profileCollege,
            profileDepartment = this[Keys.PROFILE_DEPARTMENT] ?: defaults.profileDepartment,
            profileAvatar = this[Keys.PROFILE_AVATAR] ?: defaults.profileAvatar,
            // The old OLED mode is now Dark plus the Pure black switch.
            themeMode = enumOrDefault(this[Keys.THEME_MODE], defaults.themeMode).let { if (it == ThemeMode.DARK_OLED) ThemeMode.DARK else it },
            pureBlack = this[Keys.PURE_BLACK] ?: (this[Keys.THEME_MODE] == ThemeMode.DARK_OLED.name),
            displaySize = enumOrDefault(this[Keys.DISPLAY_SIZE], defaults.displaySize),
            cornerRadiusDp = (this[Keys.CORNER_RADIUS] ?: defaults.cornerRadiusDp).coerceIn(AppSettings.MIN_CORNER_RADIUS, AppSettings.MAX_CORNER_RADIUS),
            avatarShape = enumOrDefault(this[Keys.AVATAR_SHAPE], defaults.avatarShape),
            avatarFrame = this[Keys.AVATAR_FRAME] ?: defaults.avatarFrame,
            hapticsEnabled = this[Keys.HAPTICS_ENABLED] ?: defaults.hapticsEnabled,
            reduceMotion = this[Keys.REDUCE_MOTION] ?: defaults.reduceMotion,
            vaultCardMode = this[Keys.VAULT_CARD_MODE] ?: defaults.vaultCardMode,
            subtleHaptics = this[Keys.SUBTLE_HAPTICS] ?: defaults.subtleHaptics,
            weekStart = this[Keys.WEEK_START] ?: defaults.weekStart,
            bottomBarAnchored = this[Keys.BOTTOM_BAR_ANCHORED] ?: defaults.bottomBarAnchored,
            aiActionsKeepDays = this[Keys.AI_ACTIONS_KEEP_DAYS] ?: defaults.aiActionsKeepDays,
            bottomBarLabels = this[Keys.BOTTOM_BAR_LABELS] ?: defaults.bottomBarLabels,
            marksScale = enumOrDefault(this[Keys.MARKS_SCALE], defaults.marksScale),
            // Before Liquid Glass became a toggle it was a theme of its own; that setting becomes the toggle on top of
            // the default theme, and Solid Accent (also gone) falls back to the default as well.
            // Everforest is now the Default Theme, so anyone who had picked it as a preset lands on the Default Theme.
            colorEngine = if (this[Keys.THEME_PRESET] == "EVERFOREST" && this[Keys.COLOR_ENGINE] == "PRESET") {
                ColorEngine.DEFAULT_PALETTE
            } else {
                enumOrDefault(this[Keys.COLOR_ENGINE], defaults.colorEngine)
            },
            appStyle = styleFrom(this),
            liquidGlass = styleFrom(this) == AppStyle.LIQUID_GLASS,
            themePreset = enumOrDefault(this[Keys.THEME_PRESET], defaults.themePreset),
            frostedOverlays = this[Keys.FROSTED_OVERLAYS] ?: defaults.frostedOverlays,
            glassBlurDp = this[Keys.GLASS_BLUR] ?: defaults.glassBlurDp,
            visualQuality = visualQualityFrom(this[Keys.VISUAL_QUALITY]),
            attendanceThresholdPercent = this[Keys.ATTENDANCE_THRESHOLD] ?: defaults.attendanceThresholdPercent,
            focusGraceMinutes = this[Keys.FOCUS_GRACE_MINUTES] ?: defaults.focusGraceMinutes,
            focusMinutes = this[Keys.FOCUS_MINUTES] ?: defaults.focusMinutes,
            shortBreakMinutes = this[Keys.SHORT_BREAK_MINUTES] ?: defaults.shortBreakMinutes,
            remindLectureMinutes = this[Keys.REMIND_LECTURE_MINUTES] ?: defaults.remindLectureMinutes,
            remindExamDays = this[Keys.REMIND_EXAM_DAYS] ?: defaults.remindExamDays,
            remindLowAttendance = this[Keys.REMIND_LOW_ATTENDANCE] ?: defaults.remindLowAttendance,
            exactReminders = this[Keys.EXACT_REMINDERS] ?: defaults.exactReminders,
            remindExamHour = this[Keys.REMIND_EXAM_HOUR] ?: defaults.remindExamHour,
            semesterStart = this[Keys.SEMESTER_START] ?: defaults.semesterStart,
            semesterEnd = this[Keys.SEMESTER_END] ?: defaults.semesterEnd,
            semesterArchive = this[Keys.SEMESTER_ARCHIVE] ?: defaults.semesterArchive,
            customColors = this[Keys.CUSTOM_COLORS] ?: defaults.customColors,
            practicalWeight = this[Keys.PRACTICAL_WEIGHT] ?: defaults.practicalWeight,
            attendanceUnitMinutes = this[Keys.ATTENDANCE_UNIT_MINUTES] ?: defaults.attendanceUnitMinutes,
            remindLowAttendanceHour = this[Keys.REMIND_LOW_ATTENDANCE_HOUR] ?: defaults.remindLowAttendanceHour,
            examModeAutoSilence = this[Keys.EXAM_MODE_AUTO_SILENCE] ?: defaults.examModeAutoSilence,
            // Offline mode overrides the AI switch without changing it, so turning offline mode off brings AI back as it was.
            offlineMode = this[Keys.OFFLINE_MODE] ?: defaults.offlineMode,
            askAiEnabled = (this[Keys.ASK_AI_ENABLED] ?: defaults.askAiEnabled) && this[Keys.OFFLINE_MODE] != true,
            searchImagesEnabled = this[Keys.SEARCH_IMAGES_ENABLED] ?: defaults.searchImagesEnabled,
            generateImagesEnabled = this[Keys.GENERATE_IMAGES_ENABLED] ?: defaults.generateImagesEnabled,
            aiProvider = enumOrDefault(this[Keys.AI_PROVIDER], defaults.aiProvider),
            aiBaseUrl = this[Keys.AI_BASE_URL] ?: defaults.aiBaseUrl,
            aiModel = this[Keys.AI_MODEL] ?: defaults.aiModel,
            aiApiStyle = enumOrDefault(this[Keys.AI_API_STYLE], defaults.aiApiStyle),
            momentumTrackerEnabled = this[Keys.MOMENTUM_ENABLED] ?: defaults.momentumTrackerEnabled,
            semesterManagerEnabled = this[Keys.SEMESTER_MANAGER_ENABLED] ?: defaults.semesterManagerEnabled,
            lowStorageCompressorEnabled =
                this[Keys.LOW_STORAGE_COMPRESSOR_ENABLED] ?: defaults.lowStorageCompressorEnabled,
            saturdayHoliday = this[Keys.SATURDAY_HOLIDAY] ?: defaults.saturdayHoliday,
            sundayHoliday = this[Keys.SUNDAY_HOLIDAY] ?: defaults.sundayHoliday,
            lastBackupAt = this[Keys.LAST_BACKUP_AT] ?: defaults.lastBackupAt,
            quietUntilMillis = this[Keys.QUIET_UNTIL] ?: defaults.quietUntilMillis,
            quietEssential = this[Keys.QUIET_ESSENTIAL] ?: defaults.quietEssential,
            lastBackupNote = this[Keys.LAST_BACKUP_NOTE] ?: defaults.lastBackupNote,
            backupParts = skywa1ker404.absencium.data.backup.BackupPart.parse(this[Keys.BACKUP_PARTS]) ?: defaults.backupParts,
        )
    }

    /** Reads the saved mode. The first build with quality levels stored LOW, MID, HIGH or ULTRA; LOW now means Low quality mode. */
    private fun visualQualityFrom(saved: String?): VisualQuality = when (saved) {
        "PERFORMANCE", "MID" -> VisualQuality.PERFORMANCE
        "LOW" -> VisualQuality.LOW
        "QUALITY", "HIGH", "ULTRA" -> VisualQuality.QUALITY
        else -> VisualQuality.QUALITY
    }

    private inline fun <reified E : Enum<E>> enumOrDefault(name: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: default

    private companion object {
        const val TAG = "Settings"
    }
}
