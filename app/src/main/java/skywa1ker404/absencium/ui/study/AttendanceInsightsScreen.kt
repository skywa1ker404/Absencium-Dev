package skywa1ker404.absencium.ui.study

import skywa1ker404.absencium.ui.components.glassFill
import skywa1ker404.absencium.domain.AppClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import skywa1ker404.absencium.appContainer
import skywa1ker404.absencium.domain.MonthAttendance
import skywa1ker404.absencium.domain.attendanceMargin
import skywa1ker404.absencium.domain.lecturesLeft
import skywa1ker404.absencium.domain.semesterOutlook
import skywa1ker404.absencium.domain.whatIfPercent
import skywa1ker404.absencium.domain.lecturesOnExamDays
import skywa1ker404.absencium.domain.monthlyAttendance
import skywa1ker404.absencium.domain.subjectAttendance
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.ScreenScaffold
import skywa1ker404.absencium.ui.components.SectionTitle
import skywa1ker404.absencium.ui.settings.rememberSettingsViewModel
import java.util.Locale

/** Per subject: where attendance stands against its goal and what missing a few more lectures would do. */
@Destination<RootGraph>
@Composable
fun AttendanceInsightsScreen(navigator: DestinationsNavigator) {
    val container = LocalContext.current.applicationContext.appContainer
    val settingsViewModel = rememberSettingsViewModel()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val data by container.calendarRepository.data.collectAsStateWithLifecycle(initialValue = null)
    val rows = remember(data) { data?.subjectAttendance().orEmpty() }
    val today = remember { AppClock.today() }
    val colors = MaterialTheme.colorScheme
    ScreenScaffold(title = "Attendance insights", onBack = { navigator.navigateUp() }, largeTitle = true) {
        val held = rows.sumOf { it.held }
        val overall = if (held > 0) rows.sumOf { it.present } * 100.0 / held else null
        StudyHero(
            label = "Overall attendance",
            figure = overall?.let { String.format(Locale.US, "%.1f%%", it) } ?: "–",
            caption = if (overall == null) "Log some lectures to see insights" else "Goal ${settings.attendanceThresholdPercent}% · $held lectures held",
            icon = skywa1ker404.absencium.ui.icons.AppIcons.CalendarMonth,
            hue = skywa1ker404.absencium.ui.components.hueFor(3), shape = BadgeShape.SUNNY,
        )
        if (rows.isEmpty()) HintText("Log some lectures to see insights.")
        rows.forEach { item ->
            val goal = item.subject.attendanceGoal ?: settings.attendanceThresholdPercent
            val margin = attendanceMargin(item.present, item.held, goal)
            var skip by remember(item.subject.id) { mutableIntStateOf(1) }
            var attendMore by remember(item.subject.id) { mutableIntStateOf(0) }
            SectionTitle(item.subject.name)
            AppCard(modifier = Modifier.fillMaxWidth()) {
                val p = item.percent
                Text(
                    text = p?.let { String.format(Locale.US, "%.1f%%", it) } ?: "No lectures yet",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (p != null && p < goal) colors.error else colors.primary,
                )
                val excused = data?.attendance.orEmpty().count { it.subjectId == item.subject.id && it.status == skywa1ker404.absencium.data.db.AttendanceStatus.EXCUSED }
                Text(
                    text = "Goal $goal% · ${item.present} present, ${item.absent} absent, ${item.cancelled} cancelled" + (if (excused > 0) ", $excused excused" else "") +
                        (if (item.bunked > 0) ", ${item.bunked} bunked" else "") + (if (item.extra > 0) ", ${item.extra} extra" else ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                if (p != null) CapsuleProgress((p / 100.0).toFloat(), if (p < goal) colors.error else colors.primary, Modifier.padding(top = 10.dp))
                if (item.held > 0) {
                    Text(
                        text = if (margin.mustAttend > 0) "Attend the next ${margin.mustAttend} lectures to reach the goal"
                        else "You can skip ${margin.canSkip} lectures and stay at the goal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (margin.mustAttend > 0) colors.error else colors.onSurface,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(text = "−", onClick = { if (skip > 1) skip-- }, tonal = true, compact = true)
                        Text("Miss $skip more", style = MaterialTheme.typography.titleSmall)
                        PillButton(text = "+", onClick = { if (skip < 30) skip++ }, tonal = true, compact = true)
                    }
                    // Lectures that clash with exam days: one tap sets "Miss more" to that number.
                    val onExamDays = remember(data, item.subject.id) { data?.lecturesOnExamDays(item.subject.id, today) ?: 0 }
                    if (onExamDays > 0) {
                        PillButton(
                            text = "Skip the $onExamDays on exam days",
                            onClick = { skip = onExamDays.coerceIn(1, 30) },
                            tonal = true,
                            compact = true,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(text = "−", onClick = { if (attendMore > 0) attendMore-- }, tonal = true, compact = true)
                        Text("Attend $attendMore more", style = MaterialTheme.typography.titleSmall)
                        PillButton(text = "+", onClick = { if (attendMore < 30) attendMore++ }, tonal = true, compact = true)
                    }
                    Text(
                        text = "Attendance would be " + String.format(Locale.US, "%.1f%%", whatIfPercent(item.present, item.held, skip, attendMore) ?: 0.0),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                // Where the semester will end up, when its last day is set in Settings.
                val left = remember(data, item.subject.id) { data?.lecturesLeft(item.subject.id, today) }
                if (left != null && data != null) {
                    val outlook = semesterOutlook(item.present, item.held, left, goal)
                    val endText = data!!.semesterEnd!!.format(java.time.format.DateTimeFormatter.ofPattern("d MMM"))
                    Text(
                        text = when {
                            left == 0 -> "No lectures left until $endText."
                            !outlook.reachable -> "$left lectures left until $endText. Even attending all of them ends under $goal%."
                            outlook.mustAttend == 0 -> "$left lectures left until $endText. You can miss all of them and still end at $goal%."
                            else -> "$left lectures left until $endText. Attend at least ${outlook.mustAttend} to end at $goal%; you can miss ${outlook.canMiss}."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (!outlook.reachable) colors.error else colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                // How the last months went, so a slide shows before the total moves much.
                val history = remember(data, item.subject.id) { data?.monthlyAttendance(item.subject.id, today).orEmpty() }
                if (history.any { it.held > 0 }) MonthStrip(history, goal)
            }
        }
        HintText("Excused and cancelled lectures are not counted as held.", modifier = Modifier.padding(top = 8.dp))
    }
}

/**
 * Six small bars, one per month, oldest on the left: each shows the month's percent above a track that fills from the bottom,
 * red when the month fell under the goal. A month with no lectures held shows a dash and an empty track.
 */
@Composable
private fun MonthStrip(months: List<MonthAttendance>, goal: Int) {
    val colors = MaterialTheme.colorScheme
    val shape = skywa1ker404.absencium.ui.theme.RoundedCornerShape(8.dp)
    Column(modifier = Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Last ${months.size} months", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            months.forEach { m ->
                val percent = m.percent
                val name = m.month.month.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault())
                val spoken = if (percent == null) "$name, no lectures held" else "$name, ${percent.toInt()} percent"
                Column(
                    modifier = Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = spoken },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = percent?.let { "${it.toInt()}%" } ?: "\u2013",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (percent != null && percent < goal) colors.error else colors.onSurface,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier.fillMaxWidth().height(48.dp).glassFill(shape, colors.surfaceContainerHighest),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        if (percent != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight((percent / 100.0).toFloat().coerceIn(0f, 1f))
                                    .background(if (percent < goal) colors.error else colors.primary),
                            )
                        }
                    }
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
