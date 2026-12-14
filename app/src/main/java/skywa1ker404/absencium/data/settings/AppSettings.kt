package skywa1ker404.absencium.data.settings

import skywa1ker404.absencium.data.ai.AiProvider
import skywa1ker404.absencium.data.ai.ApiStyle

enum class ThemeMode {
    LIGHT,

    /** A regular dark theme with tinted dark grey surfaces. */
    DARK,

    /** Pitch-black surfaces (#0D0D0D) that switch off OLED pixels. */
    DARK_OLED,
    SYSTEM_AUTO,
}

/** Whole-app size: scales text, icons and spacing together (the phone's own display size and font size still apply). */
enum class DisplaySize(val scale: Float, val label: String) { SMALL(0.9f, "Small"), DEFAULT(1f, "Default"), LARGE(1.1f, "Large"), LARGER(1.2f, "Larger") }

/** The shape of profile pictures everywhere (Material shapes: 8-leaf clover, circle, 4-leaf clover, ghost, rounded square). */
enum class AvatarShape(val label: String) { LEAF8("8-leaf"), CIRCLE("Circle"), LEAF4("4-leaf"), GHOST("Ghost"), NONE("None") }

/** The look of the whole app; only one is on at a time. Liquid Glass and Pixelated take the chosen colour theme, Dot matrix is black and white. */
enum class AppStyle { DEFAULT, LIQUID_GLASS, PIXELATED, DOT_MATRIX }

/** How marks and grade points are shown on the Grades page. */
enum class MarksScale { PERCENTAGE, CGPA_10, GPA_4 }

enum class ColorEngine {
    /** The built-in olive and grey palette, in light and dark. Works on every Android version. */
    DEFAULT_PALETTE,

    /** The colours of the wallpaper chosen in the system settings. Needs Android 12 (API 31) or newer. */
    MONET_WALLPAPER,

    /** One of the schemes on the Presets page, see [AppSettings.themePreset]. */
    PRESET,

    /** The student's own hex colours, see [AppSettings.customColors]. */
    CUSTOM,
}

/** Every user setting that is not stored in the database. */
data class AppSettings(
    /** The first-launch intro has been shown (or skipped). It plays once, before the setup wizard. */
    val introSeen: Boolean = false,
    val onboardingComplete: Boolean = false,
    /** Shown on the profile avatar and greeting. Empty until the user sets one. */
    val displayName: String = "",
    /** Optional student details on the profile page; kept on the phone only. */
    val profileCourse: String = "",
    val profileYear: String = "",
    val profileCollege: String = "",
    val profileDepartment: String = "",
    /** File name (in the app's private files) of the cropped profile picture; empty when none is set. */
    val profileAvatar: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM_AUTO,
    val marksScale: MarksScale = MarksScale.PERCENTAGE,
    val colorEngine: ColorEngine = ColorEngine.DEFAULT_PALETTE,
    /** Used while [colorEngine] is [ColorEngine.PRESET]; remembered otherwise. */
    val themePreset: ThemePreset = ThemePreset.CATPPUCCIN,
    /** Liquid Glass on top of whichever theme is active (blur and refraction need Android 12). */
    val liquidGlass: Boolean = false,
    /** The chosen look; [liquidGlass] is true exactly while this is [AppStyle.LIQUID_GLASS]. */
    val appStyle: AppStyle = AppStyle.DEFAULT,
    /** Pure black backgrounds while dark (saves power on OLED screens). Replaces the old OLED theme mode. */
    val pureBlack: Boolean = false,
    val displaySize: DisplaySize = DisplaySize.DEFAULT,
    /** The largest corner radius in dp (cards, sheets); the smaller ones scale with it. */
    val cornerRadiusDp: Int = 28,
    val avatarShape: AvatarShape = AvatarShape.LEAF8,
    /** A ring and a soft background behind avatars. */
    val avatarFrame: Boolean = true,
    /** The bottom bar: false is the floating pill (the original look), true is a bar fixed to the bottom edge. */
    val bottomBarAnchored: Boolean = false,
    /** Only for the anchored bar: a label under every icon. The floating pill always shows the selected tab's label. */
    val bottomBarLabels: Boolean = true,
    /** One switch for every vibration in the app and in the AI hub. Off silences them all. */
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
    /** Subject folders: true shows rich cards, false a compact list. Remembered between visits. */
    val vaultCardMode: Boolean = true,
    /** With haptics on, uses only the lightest tick instead of the stronger ones. */
    val subtleHaptics: Boolean = false,
    /** First day of the week as a day name (MONDAY, SATURDAY or SUNDAY); empty follows the phone's region. */
    val weekStart: String = "",
    /** How long finished AI actions stay in the AI actions folder: 0 keeps them for ever, otherwise the number of days. */
    val aiActionsKeepDays: Int = 0,
    /** With Liquid Glass on: also frost the profile, search, Add Entry, import and other overlays. Off keeps them solid. */
    val frostedOverlays: Boolean = true,
    /** Optional extra shine on glass surfaces. Only offered while Liquid Glass is on; off by default. */
    /** Blur radius of the Liquid Glass surfaces, in dp. */
    val glassBlurDp: Int = DEFAULT_GLASS_BLUR,
    /** Starts at the level recommended for the phone; the user can change it at any time. */
    val visualQuality: VisualQuality = VisualQuality.QUALITY,
    val attendanceThresholdPercent: Int = 75,
    val focusGraceMinutes: Int = 5,
    /** The Pomodoro lengths the student picked last, kept for next time. */
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    /** Minutes before a lecture to remind; 0 is off. All reminders are off until the student chooses. */
    val remindLectureMinutes: Int = 0,
    /** Days before an exam to remind at 8:00; 0 is off. */
    val remindExamDays: Int = 0,
    /** A 6 pm alert when a subject is under its attendance goal. */
    val remindLowAttendance: Boolean = false,
    /** The hour of day (0 to 23) for the exam reminder and for the low-attendance alert. */
    val remindExamHour: Int = 8,
    /** Off by default: reminders use an inexact, battery-friendly alarm. On asks Android to allow exact alarms. */
    val exactReminders: Boolean = false,
    /** How many lectures a practical or a lab counts as in the attendance percentage (1 means the same as a lecture). */
    /** The semester's first and last day as ISO dates, or "" when not set. When set, attendance counts only lectures inside it. */
    val semesterStart: String = "",
    val semesterEnd: String = "",
    /** Archived semesters, one per line (see `domain/SemesterArchive.kt`). */
    val semesterArchive: String = "",
    /** "primary,secondary,tertiary" as hex digits for the Custom colour engine; the last two may be empty. */
    val customColors: String = "",
    val practicalWeight: Int = 1,
    /** When above 0, a class counts as its length divided by this many minutes (rounded, at least 1); 0 counts every class as 1. */
    val attendanceUnitMinutes: Int = 0,
    val remindLowAttendanceHour: Int = 18,
    val examModeAutoSilence: Boolean = false,
    val askAiEnabled: Boolean = false,
    /** One switch that keeps the whole app offline: no AI, no online pictures. Read through [askAiEnabled] and the picture settings. */
    val offlineMode: Boolean = false,
    /** Quiet Mode runs until this time (epoch milliseconds); 0 is off and [Long.MAX_VALUE] means until the student turns it off. Not part of backups. */
    val quietUntilMillis: Long = 0L,
    /** Reminder kinds that still come through in Quiet Mode, as comma-separated [skywa1ker404.absencium.domain.ReminderKind] names. */
    val quietEssential: String = "EXAM",
    /** EXPERIMENTAL: lets Generate Notes look for pictures online. Off by default. */
    val searchImagesEnabled: Boolean = false,
    /** Lets Generate Notes ask a paid Gemini or OpenAI plan to draw pictures. Off by default. */
    val generateImagesEnabled: Boolean = false,
    val aiProvider: AiProvider = AiProvider.OPENAI,
    /** Empty until the user saves a connection. Never has a trailing slash. */
    val aiBaseUrl: String = "",
    val aiModel: String = "",
    /** Only used when [aiProvider] is [AiProvider.CUSTOM]; presets carry their own style. */
    val aiApiStyle: ApiStyle = ApiStyle.OPENAI_COMPATIBLE,
    val momentumTrackerEnabled: Boolean = false,
    val semesterManagerEnabled: Boolean = false,
    val lowStorageCompressorEnabled: Boolean = false,
    /** Saturdays count as holidays: no lectures are expected and the timetable hides the day. */
    val saturdayHoliday: Boolean = true,
    /** Sundays count as holidays: no lectures are expected and the timetable hides the day. */
    val sundayHoliday: Boolean = true,
    /** Epoch milliseconds of the last backup made on this phone, 0 if none. Not part of a backup. */
    val lastBackupAt: Long = 0L,
    /** What that backup was, for the status line in Settings. */
    val lastBackupNote: String = "",
    /** The last set of backup parts the owner saved ("My choice"). Everything until they change it. */
    val backupParts: Set<skywa1ker404.absencium.data.backup.BackupPart> = skywa1ker404.absencium.data.backup.BackupPart.everything,
) {
    /** The API style actually used for requests. */
    val effectiveAiStyle: ApiStyle
        get() = if (aiProvider == AiProvider.CUSTOM) aiApiStyle else aiProvider.style

    /** Provider, URL and model are filled in. Whether a key is needed and saved is checked separately. */
    val aiConnectionSaved: Boolean
        get() = aiBaseUrl.isNotBlank() && aiModel.isNotBlank()

    companion object {
        const val DEFAULT_GLASS_BLUR = 4
        const val MIN_CORNER_RADIUS = 8
        const val MAX_CORNER_RADIUS = 40
        const val MIN_GLASS_BLUR = 0
        const val MAX_GLASS_BLUR = 30
        const val MIN_ATTENDANCE_THRESHOLD = 60
        const val MAX_ATTENDANCE_THRESHOLD = 85
    }
}
