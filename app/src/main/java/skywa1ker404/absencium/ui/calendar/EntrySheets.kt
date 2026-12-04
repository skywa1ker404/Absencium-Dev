package skywa1ker404.absencium.ui.calendar

import skywa1ker404.absencium.domain.AppClock
import skywa1ker404.absencium.ui.theme.pillShape
import skywa1ker404.absencium.ui.theme.pillBackground
import skywa1ker404.absencium.ui.components.AppLinearProgress
import skywa1ker404.absencium.ui.components.AppSwitch
import skywa1ker404.absencium.ui.theme.LocalQuality
import androidx.compose.animation.AnimatedVisibility
import skywa1ker404.absencium.ui.components.Reveal
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import skywa1ker404.absencium.ui.theme.CircleShape
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import skywa1ker404.absencium.ui.components.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import skywa1ker404.absencium.ui.components.ExpressiveChip
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import skywa1ker404.absencium.ui.components.AppTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import skywa1ker404.absencium.ui.components.OverlayStage
import skywa1ker404.absencium.ui.components.AnimatedPopup
import skywa1ker404.absencium.ui.components.DatePickerPopup
import skywa1ker404.absencium.ui.components.PopupShell
import skywa1ker404.absencium.ui.components.sheetContainerColor
import skywa1ker404.absencium.ui.components.sheetScrimColor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import skywa1ker404.absencium.data.db.ExamEntity
import skywa1ker404.absencium.data.db.HolidayEntity
import skywa1ker404.absencium.data.db.Priority
import skywa1ker404.absencium.data.db.SubjectEntity
import skywa1ker404.absencium.domain.pretty
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.components.PillButton
import java.time.LocalDate

private enum class EntryType { EXAM, HOLIDAY }

/** The Add Calendar Entry form: a scheduled exam or a college holiday. */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AddEntrySheet(
    subjects: List<SubjectEntity>,
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onSaveExam: (subjectId: Long, date: LocalDate, title: String, weightage: Double?, room: String?, notes: String?, priority: Priority) -> Unit,
    onSaveHoliday: (start: LocalDate, end: LocalDate, title: String, autoSkip: Boolean, priority: Priority) -> Unit,
    /** Set to edit a saved exam instead of adding one; the form opens filled in. */
    editExam: ExamEntity? = null,
    /** Set to edit a saved holiday instead of adding one. A single day can be edited. */
    editHoliday: HolidayEntity? = null,
    onUpdateExam: (ExamEntity) -> Unit = {},
    onUpdateHoliday: (HolidayEntity) -> Unit = {},
    /** Opens the AI holiday import. Shown in the holiday form when set. */
    onImportWithAi: (() -> Unit)? = null,
) {
    val q = LocalQuality.current
    val colors = MaterialTheme.colorScheme
    val editing = editExam != null || editHoliday != null
    var type by remember {
        mutableStateOf(if (editHoliday != null) EntryType.HOLIDAY else EntryType.EXAM)
    }
    var title by rememberSaveable { mutableStateOf(editExam?.title ?: editHoliday?.title ?: "") }
    var subjectId by remember { mutableStateOf<Long?>(editExam?.subjectId ?: subjects.firstOrNull()?.id) }
    var date by remember { mutableStateOf(editExam?.date ?: editHoliday?.date ?: initialDate) }
    var showPicker by remember { mutableStateOf(false) }
    // Which date the picker is editing: the start (or only) day, or the last day of a holiday range.
    var pickingEnd by remember { mutableStateOf(false) }
    var multiDay by remember { mutableStateOf(false) }
    var endDate by rememberSaveable { mutableStateOf(initialDate) }
    var priority by remember { mutableStateOf(editExam?.priority ?: editHoliday?.priority ?: Priority.HIGH) }
    var autoSkip by remember { mutableStateOf(editHoliday?.autoSkip ?: true) }
    var weightage by remember { mutableStateOf(editExam?.weightage?.let { trimNumber(it) } ?: "") }
    var room by remember { mutableStateOf(editExam?.room ?: "") }
    var notes by remember { mutableStateOf(editExam?.syllabusNotes ?: "") }

    val weightageValue = weightage.trim().toDoubleOrNull()
    val weightageInvalid = weightage.isNotBlank() && weightageValue == null
    val rangeInvalid = type == EntryType.HOLIDAY && multiDay && endDate.isBefore(date)
    val canSave = title.isNotBlank() && !weightageInvalid && !rangeInvalid &&
        (type == EntryType.HOLIDAY || subjectId != null)

    PopupShell(onDismissRequest = onDismiss, scrollable = false, dismissOnOutsideTap = false) {
        OverlayStage {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            skywa1ker404.absencium.ui.components.PopupHeader(
                title = when {
                    editExam != null -> "Edit exam"
                    editHoliday != null -> "Edit holiday"
                    else -> "Add Calendar Entry"
                },
                onClose = onDismiss,
            )

            if (!editing) Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressiveChip(
                    selected = type == EntryType.EXAM,
                    onClick = {
                        type = EntryType.EXAM
                        priority = Priority.HIGH
                    },
                    label = { Text("Scheduled exam", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                )
                ExpressiveChip(
                    selected = type == EntryType.HOLIDAY,
                    onClick = {
                        type = EntryType.HOLIDAY
                        priority = Priority.LOW
                    },
                    label = { Text("College holiday", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                )
            }

            if (type == EntryType.HOLIDAY && !editing && onImportWithAi != null) {
                OutlinedButton(onClick = onImportWithAi, shape = CircleShape, modifier = Modifier.fillMaxWidth()) {
                    Icon(AppIcons.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Import from text, photo or PDF with AI", modifier = Modifier.padding(start = 8.dp))
                }
            }

            AppTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (type == EntryType.EXAM) "Exam title" else "Holiday name") },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // Common names, one tap to fill the title.
            if (title.isBlank()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (if (type == EntryType.EXAM) listOf("Unit test", "Mid-term", "Final exam", "Practical", "Viva") else listOf("Semester break", "Festival", "Sports day", "Public holiday"))
                        .forEach { name -> ExpressiveChip(selected = false, onClick = { title = name }, label = { Text(name) }, shape = CircleShape) }
                }
            }

            if (type == EntryType.EXAM) {
                if (subjects.isEmpty()) {
                    HintText("Add a subject first in Settings, General, Subjects.")
                } else {
                    var subjectMenu by remember { mutableStateOf(false) }
                    Box {
                        PillButton(
                            text = subjects.firstOrNull { it.id == subjectId }?.name ?: "Choose a subject",
                            tonal = true,
                            onClick = { subjectMenu = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        androidx.compose.material3.DropdownMenu(expanded = subjectMenu, onDismissRequest = { subjectMenu = false }) {
                            subjects.forEach { subject ->
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(subject.name) },
                                    onClick = { subjectId = subject.id; subjectMenu = false },
                                )
                            }
                        }
                    }
                }
            }

            val todayDate = remember { AppClock.today() }
            fun dayText(d: LocalDate) = "${d.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())}, ${d.pretty()} ${d.year}"
            if (type == EntryType.HOLIDAY && !editing) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpressiveChip(selected = !multiDay, onClick = { multiDay = false }, label = { Text("One day") }, shape = CircleShape)
                    ExpressiveChip(
                        selected = multiDay,
                        onClick = {
                            multiDay = true
                            if (endDate.isBefore(date)) endDate = date
                        },
                        label = { Text("Several days") },
                        shape = CircleShape,
                    )
                }
            }
            Text(if (type == EntryType.HOLIDAY && multiDay) "From" else "Date", style = MaterialTheme.typography.labelLarge)
            PillButton(
                text = dayText(date),
                tonal = true,
                onClick = { pickingEnd = false; showPicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
            if (!(type == EntryType.HOLIDAY && multiDay)) {
                // Quick dates, then how far away the chosen one is.
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Today" to 0L, "Tomorrow" to 1L, "In a week" to 7L, "In 2 weeks" to 14L).forEach { (label, days) ->
                        ExpressiveChip(
                            selected = date == todayDate.plusDays(days),
                            onClick = { date = todayDate.plusDays(days) },
                            label = { Text(label) },
                            shape = CircleShape,
                        )
                    }
                }
                HintText(daysLabel(todayDate, date))
            }
            if (type == EntryType.HOLIDAY && !editing) {
                Reveal(visible = multiDay) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("To", style = MaterialTheme.typography.labelLarge)
                        PillButton(
                            text = dayText(endDate),
                            tonal = true,
                            onClick = { pickingEnd = true; showPicker = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (rangeInvalid) {
                            HintText("The last day must not be before the first day.")
                        } else {
                            val days = java.time.temporal.ChronoUnit.DAYS.between(date, endDate) + 1
                            HintText("$days day${if (days == 1L) "" else "s"}")
                        }
                    }
                }
            }

            Text("Priority", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Priority.entries.forEach { option ->
                    ExpressiveChip(
                        selected = priority == option,
                        onClick = { priority = option },
                        label = { Text(option.label()) },
                        shape = CircleShape,
                    )
                }
            }

            if (type == EntryType.HOLIDAY) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Skip lectures on this day", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Lectures that day are not counted in attendance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    AppSwitch(checked = autoSkip, onCheckedChange = { autoSkip = it })
                }
            } else {
                AppTextField(
                    value = weightage,
                    onValueChange = { weightage = it },
                    label = { Text("Weightage in marks or percent (optional)") },
                    isError = weightageInvalid,
                    supportingText = if (weightageInvalid) {
                        { Text("Enter a number such as 40") }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                AppTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                AppTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Syllabus notes (optional)") },
                    minLines = 2,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            PillButton(
                text = if (editing) "Save changes" else "Save",
                enabled = canSave,
                onClick = {
                    val cleanTitle = title.trim()
                    if (editExam != null) {
                        onUpdateExam(
                            editExam.copy(
                                subjectId = subjectId ?: return@PillButton,
                                date = date,
                                title = cleanTitle,
                                weightage = weightageValue,
                                room = room.trim().ifEmpty { null },
                                syllabusNotes = notes.trim().ifEmpty { null },
                                priority = priority,
                            ),
                        )
                    } else if (editHoliday != null) {
                        onUpdateHoliday(
                            editHoliday.copy(date = date, title = cleanTitle, autoSkip = autoSkip, priority = priority),
                        )
                    } else if (type == EntryType.EXAM) {
                        onSaveExam(
                            subjectId ?: return@PillButton,
                            date,
                            cleanTitle,
                            weightageValue,
                            room.trim().ifEmpty { null },
                            notes.trim().ifEmpty { null },
                            priority,
                        )
                    } else {
                        onSaveHoliday(date, if (multiDay) endDate else date, cleanTitle, autoSkip, priority)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        }
    }

    AnimatedPopup(if (showPicker) true else null) {
        DatePickerPopup(
            initial = if (pickingEnd) endDate else date,
            title = if (pickingEnd) "Pick the end date" else "Pick a date",
            onPicked = {
                if (pickingEnd) {
                    endDate = it
                } else {
                    date = it
                    if (endDate.isBefore(date)) endDate = date
                }
            },
            onDismiss = { showPicker = false },
        )
    }
}

/** Exam details: topics, weightage, room and syllabus notes, with a delete action. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamDetailSheet(
    exam: ExamEntity,
    subjectName: String,
    today: LocalDate,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var confirmDelete by remember { mutableStateOf(false) }

    PopupShell(onDismissRequest = onDismiss, scrollable = false, dismissOnOutsideTap = true) {
        OverlayStage {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val days = java.time.temporal.ChronoUnit.DAYS.between(today, exam.date)
            val urgency = when {
                days < 0 -> colors.onSurfaceVariant
                days <= 3 -> colors.error
                days <= 7 -> colors.tertiary
                else -> colors.primary
            }
            // Title with the subject as a small chip under it.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(exam.title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = subjectName,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSecondaryContainer,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.pillBackground(colors.secondaryContainer).padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            // The countdown is the one thing worth reading at a glance.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(urgency.copy(alpha = 0.14f)).padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Column {
                    Text(
                        text = if (days == 0L) "Today" else if (days > 0) "$days" else "${-days}",
                        style = MaterialTheme.typography.displaySmall,
                        color = urgency,
                        maxLines = 1,
                    )
                    Text(
                        text = if (days == 0L) "exam day" else if (days > 0) (if (days == 1L) "day to go" else "days to go") else (if (days == -1L) "day ago" else "days ago"),
                        style = MaterialTheme.typography.labelMedium,
                        color = urgency,
                        maxLines = 1,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${exam.date.pretty()} ${exam.date.year}", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(daysLabel(today, exam.date), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            // Priority, weightage and room as three even tiles.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ExamStat(
                    "Priority", exam.priority.label(), Modifier.weight(1f),
                    when (exam.priority) { Priority.HIGH -> colors.error; Priority.NORMAL -> colors.tertiary; Priority.LOW -> colors.primary },
                )
                ExamStat("Weightage", exam.weightage?.let { trimNumber(it) } ?: "Not set", Modifier.weight(1f), null)
                ExamStat("Room", exam.room?.takeIf { it.isNotBlank() } ?: "Not set", Modifier.weight(1f), null)
            }
            // The result, once the marks are in.
            val got = exam.marksObtained
            val max = exam.maxMarks
            if (got != null && max != null && max > 0.0) {
                val fraction = (got / max).toFloat().coerceIn(0f, 1f)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerHigh.copy(alpha = 0.7f)).padding(14.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Result", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                        Text("${trimNumber(got)} / ${trimNumber(max)}  ·  ${(fraction * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                    }
                    AppLinearProgress(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                }
            }
            // Syllabus notes only take room when there are some.
            val notes = exam.syllabusNotes?.takeIf { it.isNotBlank() }
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerHigh.copy(alpha = 0.7f)).padding(14.dp),
            ) {
                Text("Syllabus notes", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                Text(
                    text = notes ?: "No notes yet. Edit the exam to add the topics it covers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (notes == null) colors.onSurfaceVariant else colors.onSurface,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                PillButton(text = "Edit exam", onClick = onEdit, modifier = Modifier.weight(1f))
                PillButton(text = "Delete", tonal = true, onClick = { confirmDelete = true }, modifier = Modifier.weight(1f))
            }
        }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this exam?") },
            text = { Text("${exam.title} will be removed from the calendar.") },
            confirmButton = { TextButton(onClick = onDelete) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
        )
    }
}

@Composable
private fun ExamStat(label: String, value: String, modifier: Modifier, accent: androidx.compose.ui.graphics.Color?) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.clip(RoundedCornerShape(18.dp)).background(colors.surfaceContainerHigh.copy(alpha = 0.7f)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
        Text(
            value, style = MaterialTheme.typography.titleSmall, color = accent ?: colors.onSurface, maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}


/** 40.0 becomes "40" and 12.5 stays "12.5". */
private fun trimNumber(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
