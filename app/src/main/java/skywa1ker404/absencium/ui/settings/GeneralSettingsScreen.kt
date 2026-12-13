package skywa1ker404.absencium.ui.settings

import skywa1ker404.absencium.domain.AppClock
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.SubjectsScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import skywa1ker404.absencium.data.settings.AppSettings
import skywa1ker404.absencium.ui.components.AppCard
import androidx.compose.foundation.horizontalScroll
import skywa1ker404.absencium.ui.components.ExpressiveChip
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.NavCard
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.components.ScreenScaffold
import skywa1ker404.absencium.ui.components.SectionTitle
import skywa1ker404.absencium.ui.components.SliderCard
import skywa1ker404.absencium.ui.components.SwitchCard

@Destination<RootGraph>
@Composable
fun GeneralSettingsScreen(navigator: DestinationsNavigator) {
    val viewModel = rememberSettingsViewModel()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    ScreenScaffold(title = "General", onBack = { navigator.navigateUp() }, largeTitle = true) {
        GeneralSections(settings, viewModel)
        SectionTitle("Subjects")
        NavCard(
            icon = AppIcons.Book,
            title = "Subjects",
            subtitle = null,
            onClick = { navigator.navigate(SubjectsScreenDestination) },
        )
    }
}

/** Attendance goal, weekends, Focus and haptics: the whole General page. */
@Composable
fun GeneralSections(settings: AppSettings, viewModel: SettingsViewModel) {
    AttendanceSections(settings, viewModel)
    LectureWeightSections(settings, viewModel)
    WeekStartSection(settings, viewModel)
    SemesterSection(settings, viewModel)
    if (settings.semesterManagerEnabled) SemesterArchiveSection(settings, viewModel)
    GeneralMoreSections(settings, viewModel)
}

/** The attendance goal and the weekend switches; the setup flow shows just these two, as in Settings, General. */
@Composable
fun AttendanceSections(settings: AppSettings, viewModel: SettingsViewModel) {
    SectionTitle("Attendance")
    SliderCard(
        title = "Attendance goal",
        subtitle = "Warn me below this",
        value = settings.attendanceThresholdPercent,
        range = AppSettings.MIN_ATTENDANCE_THRESHOLD..AppSettings.MAX_ATTENDANCE_THRESHOLD,
        valueLabel = { "$it%" },
        onValueChangeFinished = { viewModel.setAttendanceThreshold(it) },
    )

    SectionTitle("Weekends")
    SwitchCard(
        title = "Sunday is a holiday",
        subtitle = null,
        checked = settings.sundayHoliday,
        onCheckedChange = { viewModel.setSundayHoliday(it) },
    )
    SwitchCard(
        title = "Saturday is a holiday",
        subtitle = null,
        checked = settings.saturdayHoliday,
        onCheckedChange = { viewModel.setSaturdayHoliday(it) },
    )
}

/** How a lecture counts toward the percentage: the weight of practicals and labs, and counting a class by its length. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun LectureWeightSections(settings: AppSettings, viewModel: SettingsViewModel) {
    SectionTitle("How lectures count")
    AppCard(modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
        androidx.compose.material3.Text("Practicals and labs count as", style = androidx.compose.material3.MaterialTheme.typography.titleSmall)
        androidx.compose.foundation.layout.FlowRow(
            modifier = androidx.compose.ui.Modifier.padding(top = 8.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            (1..4).forEach { w ->
                ExpressiveChip(
                    selected = settings.practicalWeight == w,
                    onClick = { viewModel.setPracticalWeight(w) },
                    label = { androidx.compose.material3.Text(if (w == 1) "Same as a lecture" else "$w lectures") },
                )
            }
        }
        androidx.compose.material3.Text(
            "Count a class by its length",
            style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
            modifier = androidx.compose.ui.Modifier.padding(top = 16.dp),
        )
        androidx.compose.foundation.layout.FlowRow(
            modifier = androidx.compose.ui.Modifier.padding(top = 8.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            listOf(0 to "Off", 30 to "Every 30 min", 45 to "Every 45 min", 60 to "Every hour").forEach { (minutes, label) ->
                ExpressiveChip(
                    selected = settings.attendanceUnitMinutes == minutes,
                    onClick = { viewModel.setAttendanceUnitMinutes(minutes) },
                    label = { androidx.compose.material3.Text(label) },
                )
            }
        }
        HintText(
            "Off counts every class as one. A 90 minute class counts as 2 at \"Every hour\" or 3 at \"Every 30 min\". Both settings change the percentages everywhere.",
            modifier = androidx.compose.ui.Modifier.padding(top = 12.dp),
        )
    }
}

/**
 * The semester's first and last day, both optional. With them set, attendance counts only lectures inside the semester and the
 * Attendance insights say how many lectures are left and how many must be attended to finish at the goal.
 */
@Composable
fun SemesterSection(settings: AppSettings, viewModel: SettingsViewModel) {
    var picking by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val start = runCatching { java.time.LocalDate.parse(settings.semesterStart) }.getOrNull()
    val end = runCatching { java.time.LocalDate.parse(settings.semesterEnd) }.getOrNull()
    val format = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")
    SectionTitle("Semester")
    AppCard(modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
        androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            PillButton(
                text = start?.format(format)?.let { "Starts $it" } ?: "Set the start",
                tonal = true,
                onClick = { picking = 1 },
                modifier = androidx.compose.ui.Modifier.weight(1f),
            )
            PillButton(
                text = end?.format(format)?.let { "Ends $it" } ?: "Set the end",
                tonal = true,
                onClick = { picking = 2 },
                modifier = androidx.compose.ui.Modifier.weight(1f),
            )
        }
        if (start != null || end != null) {
            androidx.compose.material3.TextButton(onClick = { viewModel.setSemesterDates("", "") }) { androidx.compose.material3.Text("Clear the dates") }
        }
        HintText(
            "Optional. With dates set, only lectures inside the semester count, and Attendance insights shows what is left until the end.",
            modifier = androidx.compose.ui.Modifier.padding(top = 8.dp),
        )
    }
    skywa1ker404.absencium.ui.components.AnimatedPopup(if (picking != 0) true else null) {
        skywa1ker404.absencium.ui.components.DatePickerPopup(
            initial = (if (picking == 2) end else start) ?: AppClock.today(),
            title = if (picking == 2) "Last day of the semester" else "First day of the semester",
            onPicked = { date ->
                val iso = date.toString()
                if (picking == 2) viewModel.setSemesterDates(settings.semesterStart, iso) else viewModel.setSemesterDates(iso, settings.semesterEnd)
            },
            onDismiss = { picking = 0 },
        )
    }
}

/** Focus and feedback: the rest of the General page. */
@Composable
fun GeneralMoreSections(settings: AppSettings, viewModel: SettingsViewModel) {
    SectionTitle("Focus")
    SliderCard(
        title = "Time away allowed",
        subtitle = "How long you can be away before Focus Guard steps in",
        value = settings.focusGraceMinutes,
        range = 1..30,
        valueLabel = { "$it min" },
        onValueChangeFinished = { viewModel.setFocusGraceMinutes(it) },
    )
    SwitchCard(
        title = "Exam Mode auto-silence",
        subtitle = "Silence notifications during exams",
        checked = settings.examModeAutoSilence,
        onCheckedChange = { viewModel.setExamModeAutoSilence(it) },
    )

    SectionTitle("Privacy")
    SwitchCard(
        title = "Offline mode",
        subtitle = "Keeps the whole app offline: no AI calls and no online pictures. Your AI settings are kept for when you turn it off.",
        checked = settings.offlineMode,
        onCheckedChange = { viewModel.setOfflineMode(it) },
    )

    SectionTitle("Feedback")
    SwitchCard(
        title = "Haptics",
        subtitle = "Vibration for taps, tabs and AI messages",
        checked = settings.hapticsEnabled,
        onCheckedChange = { viewModel.setHapticsEnabled(it) },
    )
    if (settings.hapticsEnabled) {
        SwitchCard(
            title = "Subtle haptics",
            subtitle = "Only the lightest tick, never the stronger buzz",
            checked = settings.subtleHaptics,
            onCheckedChange = { viewModel.setSubtleHaptics(it) },
        )
    }
    SwitchCard(
        title = "Reduce motion",
        subtitle = "No bounce or looping animations. Also calms itself in Battery Saver, when the phone is hot or Android removes animations",
        checked = settings.reduceMotion,
        onCheckedChange = { viewModel.setReduceMotion(it) },
    )
}

/** The first day of the week for the calendar and the weekly figures: the phone's region by default, or Saturday, Sunday or Monday. */
@Composable
fun WeekStartSection(settings: AppSettings, viewModel: SettingsViewModel) {
    SectionTitle("Week starts on")
    androidx.compose.foundation.layout.Row(
        modifier = androidx.compose.ui.Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        listOf("" to "Phone's region", "SATURDAY" to "Saturday", "SUNDAY" to "Sunday", "MONDAY" to "Monday").forEach { (value, label) ->
            ExpressiveChip(selected = settings.weekStart == value, onClick = { viewModel.setWeekStart(value) }, label = { androidx.compose.material3.Text(label) })
        }
    }
}
