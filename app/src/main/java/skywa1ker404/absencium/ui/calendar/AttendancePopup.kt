package skywa1ker404.absencium.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.domain.overall
import skywa1ker404.absencium.domain.subjectAttendance
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.PopupBody
import skywa1ker404.absencium.ui.components.PopupShell

/**
 * Today's attendance as a popup, opened from the Home screen: the overall figure, the Present / Absent switch for today and,
 * after an absence, the "did you collect today's notes?" list. The same card as on the Attendance tab.
 * Dragging the handle up (or tapping "Show the log") grows it to about 85 % of the screen and lists the latest marked days.
 */
@Composable
fun AttendancePopup(
    data: CalendarData,
    today: LocalDate,
    viewModel: CalendarViewModel,
    onAddNotes: (subjectId: Long, date: LocalDate) -> Unit,
    onOpenAttendanceTab: () -> Unit,
    onDismiss: () -> Unit,
) {
    val overall = remember(data) { data.subjectAttendance().overall() }
    var full by rememberSaveable { mutableStateOf(false) }
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    PopupShell(onDismissRequest = onDismiss, dismissOnOutsideTap = true) {
        PopupBody(title = "Log attendance", onClose = onDismiss) {
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = if (full) screenHeight * 0.85f - 140.dp else 0.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DragHandle(full = full, onChange = { full = it })
                    TodayCard(data = data, today = today, overall = overall, viewModel = viewModel, onAddNotes = onAddNotes)
                    if (full) AttendanceLog(data)
                    else PillButton(text = "Show the log", tonal = true, onClick = { full = true })
                    PillButton(text = "Open the calendar", tonal = true, onClick = onOpenAttendanceTab)
                }
            }
        }
    }
}

/**
 * The attendance log on its own, for the Profile: the overall figure and the latest marked days. Drag the handle up (or tap
 * "Show more") to grow it to about 85 % of the screen; "Open insights" goes to the full Attendance insights page.
 */
@Composable
fun AttendanceLogPopup(data: CalendarData, onOpenInsights: () -> Unit, onDismiss: () -> Unit) {
    val overall = remember(data) { data.subjectAttendance().overall() }
    var full by rememberSaveable { mutableStateOf(false) }
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val colors = MaterialTheme.colorScheme
    PopupShell(onDismissRequest = onDismiss, dismissOnOutsideTap = true) {
        PopupBody(title = "Attendance log", onClose = onDismiss) {
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = if (full) screenHeight * 0.85f - 140.dp else 0.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DragHandle(full = full, onChange = { full = it })
                    val percent = overall.percent
                    Text(
                        if (percent == null) "Nothing marked yet" else String.format(java.util.Locale.US, "%.1f%% overall, %d of %d lectures attended", percent, overall.present, overall.held),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                    )
                    AttendanceLog(data, limit = if (full) 40 else 8)
                    if (!full) PillButton(text = "Show more", tonal = true, onClick = { full = true })
                    PillButton(text = "Open insights", tonal = true, onClick = onOpenInsights)
                }
            }
        }
    }
}

/** A grabber that opens the log when dragged up and folds it back when dragged down. */
@Composable
private fun DragHandle(full: Boolean, onChange: (Boolean) -> Unit) {
    var drag by remember { mutableStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 28.dp)
            .pointerInput(full) {
                detectVerticalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = { if (drag < -40f) onChange(true) else if (drag > 40f) onChange(false) },
                    onVerticalDrag = { _, amount -> drag += amount },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.size(width = 44.dp, height = 5.dp).background(MaterialTheme.colorScheme.outlineVariant, CircleShape))
    }
}

private val logDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM")

/** The latest marked days, newest first, with the subject and what was recorded. */
@Composable
private fun AttendanceLog(data: CalendarData, limit: Int = 40) {
    val names = remember(data.subjects) { data.subjects.associate { it.id to it.name } }
    val latest = remember(data.attendance, limit) { data.attendance.sortedWith(compareByDescending<skywa1ker404.absencium.data.db.AttendanceEntity> { it.date }.thenByDescending { it.updatedAt }).take(limit) }
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Latest marked days", style = MaterialTheme.typography.titleSmall, color = colors.onSurfaceVariant)
        if (latest.isEmpty()) Text("Nothing marked yet.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        latest.forEach { record ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(names[record.subjectId] ?: "Subject", style = MaterialTheme.typography.bodyLarge, color = colors.onSurface, maxLines = 1)
                    Text(record.date.format(logDate), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                Text(record.status.logLabel(), style = MaterialTheme.typography.labelLarge, color = record.status.logColor())
            }
        }
    }
}

private fun AttendanceStatus.logLabel(): String = when (this) {
    AttendanceStatus.PRESENT -> "Present"
    AttendanceStatus.ABSENT -> "Absent"
    AttendanceStatus.CANCELLED -> "Cancelled"
    AttendanceStatus.EXCUSED -> "Excused"
    AttendanceStatus.EXTRA -> "Extra class"
    AttendanceStatus.BUNKED -> "Bunked"
}

@Composable
private fun AttendanceStatus.logColor() = when (this) {
    AttendanceStatus.PRESENT, AttendanceStatus.EXTRA -> MaterialTheme.colorScheme.primary
    AttendanceStatus.ABSENT, AttendanceStatus.BUNKED -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}
