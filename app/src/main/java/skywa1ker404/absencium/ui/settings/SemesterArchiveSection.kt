package skywa1ker404.absencium.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import skywa1ker404.absencium.appContainer
import skywa1ker404.absencium.domain.AppClock
import skywa1ker404.absencium.domain.ArchivedSemester
import skywa1ker404.absencium.domain.archiveChanges
import skywa1ker404.absencium.domain.archiveSemester
import skywa1ker404.absencium.domain.decodeArchive
import skywa1ker404.absencium.domain.encodeArchive
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.AppLinearProgress
import skywa1ker404.absencium.ui.components.AppTextField
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.SectionTitle

private fun pct(value: Double?) = if (value == null) "-" else String.format(Locale.US, "%.1f%%", value)

/**
 * The semester archive: keeps a snapshot of the attendance counts when a semester ends, and lists the snapshots side by side
 * with the change since the one before. Nothing in the timetable or the marks is changed or removed; set the new semester's
 * dates above to start counting afresh.
 */
@Composable
fun SemesterArchiveSection(settings: skywa1ker404.absencium.data.settings.AppSettings, viewModel: SettingsViewModel) {
    val container = LocalContext.current.applicationContext.appContainer
    val data by container.calendarRepository.data.collectAsStateWithLifecycle(initialValue = null)
    val archive = remember(settings.semesterArchive) { decodeArchive(settings.semesterArchive) }
    val changes = remember(archive) { archiveChanges(archive) }
    var name by rememberSaveable { mutableStateOf("") }
    var removing by rememberSaveable { mutableStateOf(-1) }
    val colors = MaterialTheme.colorScheme

    SectionTitle("Semester archive")
    AppCard(modifier = Modifier.fillMaxWidth()) {
        AppTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Name, for example Semester 3") },
            singleLine = true,
        )
        PillButton(
            text = "Archive this semester",
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = data?.let { archiveSemester(it, name, AppClock.today()) != null } == true,
            onClick = {
                val current = data ?: return@PillButton
                val snapshot = archiveSemester(current, name, AppClock.today()) ?: return@PillButton
                viewModel.setSemesterArchive(encodeArchive(archive + snapshot))
                name = ""
            },
        )
        HintText(
            "Saves the counts as they stand now. Your timetable and marks stay as they are; set the new semester's dates to start counting again.",
            modifier = Modifier.padding(top = 8.dp),
        )
    }

    if (archive.isEmpty()) return
    SectionTitle("Past semesters")
    archive.indices.reversed().forEach { i ->
        val s = archive[i]
        ArchivedCard(
            semester = s,
            change = changes[i],
            goal = settings.attendanceThresholdPercent,
            confirmRemove = removing == i,
            onRemove = {
                if (removing == i) {
                    viewModel.setSemesterArchive(encodeArchive(archive.filterIndexed { index, _ -> index != i }))
                    removing = -1
                } else removing = i
            },
        )
    }
}

@Composable
private fun ArchivedCard(semester: ArchivedSemester, change: Double?, goal: Int, confirmRemove: Boolean, onRemove: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val percent = semester.percent
    AppCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(semester.name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                val span = listOf(semester.start, semester.end).filter { it.isNotBlank() }.joinToString(" to ")
                Text(
                    listOf(span.ifBlank { null }, "archived ${semester.archivedOn}").filterNotNull().joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(pct(percent), style = MaterialTheme.typography.titleLarge, color = if (percent != null && percent < goal) colors.error else colors.primary)
                if (change != null) {
                    Text(
                        (if (change >= 0) "+" else "") + String.format(Locale.US, "%.1f", change) + " points",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (change >= 0) colors.primary else colors.error,
                    )
                }
            }
        }
        AppLinearProgress(progress = { ((percent ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        Text("${semester.present} of ${semester.held} lectures attended", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        semester.subjects.forEach { subject ->
            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(subject.name, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, modifier = Modifier.weight(1f), maxLines = 1)
                Text("${subject.present}/${subject.held}  ${pct(subject.percent)}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        TextButton(onClick = onRemove) { Text(if (confirmRemove) "Tap again to remove this snapshot" else "Remove snapshot") }
    }
}
