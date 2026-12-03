package skywa1ker404.absencium.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.SubjectsScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import skywa1ker404.absencium.data.settings.AppSettings
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.ExpressiveChip
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.NavCard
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

    SectionTitle("Feedback")
    SwitchCard(
        title = "Haptics",
        subtitle = "Vibration for taps, tabs and AI messages",
        checked = settings.hapticsEnabled,
        onCheckedChange = { viewModel.setHapticsEnabled(it) },
    )
}
