package skywa1ker404.absencium.ui.study

import skywa1ker404.absencium.domain.AppClock
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import skywa1ker404.absencium.ui.components.AppMenu
import skywa1ker404.absencium.ui.components.AppMenuDivider
import skywa1ker404.absencium.ui.components.AppMenuItem
import skywa1ker404.absencium.ui.components.ExpressiveChip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.AttendanceInsightsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ExportScreenDestination
import com.ramcosta.composedestinations.generated.destinations.FlashcardsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.FocusTimerScreenDestination
import com.ramcosta.composedestinations.generated.destinations.GradesScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PlannerScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import skywa1ker404.absencium.appContainer
import skywa1ker404.absencium.domain.overallPercent
import skywa1ker404.absencium.domain.subjectGrades
import skywa1ker404.absencium.ui.components.ScreenScaffold
import skywa1ker404.absencium.ui.components.hueFor
import skywa1ker404.absencium.ui.icons.AppIcons
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** The home of the study helpers: a summary of today, quick timers, and the study tools. */
@Destination<RootGraph>
@Composable
fun StudyToolsScreen(navigator: DestinationsNavigator) {
    val container = LocalContext.current.applicationContext.appContainer
    val data by container.calendarRepository.data.collectAsStateWithLifecycle(initialValue = null)
    val cards by container.database.flashcardDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val goals by container.database.studyGoalDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val today = AppClock.today()
    val average = data?.subjectGrades()?.overallPercent()
    val due = cards.count { !it.dueDate.isAfter(today) }
    val open = goals.count { !it.done }
    val nextExam = data?.exams?.filter { it.deletedAt == null && !it.date.isBefore(today) }?.minByOrNull { it.date }
    val examDays = nextExam?.let { ChronoUnit.DAYS.between(today, it.date).toInt() }
    val examName = nextExam?.let { e -> data?.subjects?.firstOrNull { it.id == e.subjectId }?.name }

    var menuOpen by remember { mutableStateOf(false) }
    ScreenScaffold(
        title = "Study", onBack = { navigator.navigateUp() }, largeTitle = true,
        actions = {
            Box {
                IconButton(onClick = { menuOpen = true }) { Icon(AppIcons.MoreVert, contentDescription = "More") }
                AppMenu(expanded = menuOpen, onDismiss = { menuOpen = false }) {
                    AppMenuItem(AppIcons.Schedule, "Pomodoro timer", { menuOpen = false; navigator.navigate(FocusTimerScreenDestination(mode = FocusMode.POMODORO)) })
                    AppMenuItem(AppIcons.PlayCircle, "Stopwatch", { menuOpen = false; navigator.navigate(FocusTimerScreenDestination(mode = FocusMode.STOPWATCH)) })
                    AppMenuDivider()
                    AppMenuItem(AppIcons.Check, "Attendance insights", { menuOpen = false; navigator.navigate(AttendanceInsightsScreenDestination) })
                    AppMenuItem(AppIcons.OpenInNew, "Export & share", { menuOpen = false; navigator.navigate(ExportScreenDestination) })
                }
            }
        },
    ) {
        StudyHero(
            label = if (examDays != null) "Next exam" else "Today",
            figure = when {
                examDays == null -> if (due + open == 0) "All clear" else "${due + open} to do"
                examDays == 0 -> "Today"
                examDays == 1 -> "Tomorrow"
                else -> "In $examDays days"
            },
            caption = listOfNotNull(
                examName?.takeIf { examDays != null },
                "$due cards due".takeIf { due > 0 },
                "$open to-dos".takeIf { open > 0 },
            ).joinToString(" · ").ifBlank { "Nothing waiting for you" },
            icon = AppIcons.School, hue = hueFor(0), shape = BadgeShape.SUNNY,
        )

        Text("Timers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExpressiveChip(false, { navigator.navigate(FocusTimerScreenDestination(mode = FocusMode.POMODORO)) }, { Text("Pomodoro") })
            ExpressiveChip(false, { navigator.navigate(FocusTimerScreenDestination(mode = FocusMode.STOPWATCH)) }, { Text("Stopwatch") })
            ExpressiveChip(false, { navigator.navigate(FocusTimerScreenDestination(mode = FocusMode.BREAK_10)) }, { Text("10-min break") })
            ExpressiveChip(false, { navigator.navigate(FocusTimerScreenDestination(mode = FocusMode.BREAK_15)) }, { Text("15-min break") })
        }

        Text("Tools", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ToolCard("Calendar & to-do", "Your day, your list and your own events.", AppIcons.CalendarMonth, hueFor(0), BadgeShape.COOKIE9, delayMs = 0,
                meta = if (open > 0) "$open open" else null) { navigator.navigate(PlannerScreenDestination) }
            ToolCard("Flashcards", "Review decks and keep difficult cards close.", AppIcons.Book, hueFor(1), BadgeShape.CLOVER, delayMs = 60,
                meta = if (due > 0) "$due due today" else null) { navigator.navigate(FlashcardsScreenDestination) }
            ToolCard("Grades & GPA", "Marks, pass marks and your average.", AppIcons.School, hueFor(2), BadgeShape.FLOWER, delayMs = 120,
                meta = average?.let { "Average ${it.roundToInt()}%" }) { navigator.navigate(GradesScreenDestination) }
        }
    }
}
