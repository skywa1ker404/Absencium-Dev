package skywa1ker404.absencium.ui.study

import skywa1ker404.absencium.domain.AppClock
import skywa1ker404.absencium.ui.theme.pillShape
import skywa1ker404.absencium.ui.theme.pillBackground
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import skywa1ker404.absencium.ui.theme.CircleShape
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.domain.WeekStart
import skywa1ker404.absencium.ui.calendar.CalendarSurface
import skywa1ker404.absencium.ui.calendar.CalendarView
import skywa1ker404.absencium.ui.calendar.shortWord
import skywa1ker404.absencium.appContainer
import skywa1ker404.absencium.data.db.EventEntity
import skywa1ker404.absencium.data.db.EventRepeat
import skywa1ker404.absencium.data.db.Priority
import skywa1ker404.absencium.data.db.StudyGoalEntity
import skywa1ker404.absencium.domain.AgendaEntry
import skywa1ker404.absencium.domain.AgendaKind
import skywa1ker404.absencium.domain.EventCategories
import skywa1ker404.absencium.domain.agendaFor
import skywa1ker404.absencium.domain.hm
import skywa1ker404.absencium.domain.parseTimeInput
import skywa1ker404.absencium.domain.dueLabel
import skywa1ker404.absencium.ui.components.SwipeToDelete
import skywa1ker404.absencium.domain.pretty
import skywa1ker404.absencium.ui.components.PopupShell
import skywa1ker404.absencium.ui.components.AnimatedPopup
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.AppTextField
import skywa1ker404.absencium.ui.components.DatePickerPopup
import skywa1ker404.absencium.ui.components.ExpressiveChip
import skywa1ker404.absencium.ui.components.AppMenuDivider
import skywa1ker404.absencium.ui.components.AppMenuItem
import skywa1ker404.absencium.ui.components.AppMenu
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import skywa1ker404.absencium.ui.components.Hue
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.PopupBody
import skywa1ker404.absencium.ui.components.ScreenScaffold
import skywa1ker404.absencium.ui.components.bounceIn
import skywa1ker404.absencium.ui.components.drawHatch
import skywa1ker404.absencium.ui.components.hueFor
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.theme.LocalQuality
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
private fun kindHue(kind: AgendaKind): Hue {
    val c = MaterialTheme.colorScheme
    return when (kind) {
        AgendaKind.LECTURE -> hueFor(0)
        AgendaKind.EVENT -> hueFor(1)
        AgendaKind.TODO -> hueFor(3)
        AgendaKind.HOLIDAY -> hueFor(4)
        AgendaKind.EXAM -> Hue(c.errorContainer, c.onErrorContainer, c.error)
    }
}

/** My Calendar: a week strip, the selected day as a timeline of pastel cards, and a to-do list with progress. */
@Destination<RootGraph>
@Composable
fun PlannerScreen(navigator: DestinationsNavigator) {
    val container = LocalContext.current.applicationContext.appContainer
    val goals by container.database.studyGoalDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val events by container.database.eventDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val data by container.calendarRepository.data.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val today = AppClock.today()
    val subjects = data?.subjects?.filter { it.isActive }.orEmpty()
    var notificationsBlocked by rememberSaveable { mutableStateOf(false) }
    val askPermission = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted -> notificationsBlocked = !granted }

    var selected by rememberSaveable { mutableStateOf(today) }
    // The calendar: which view, the first day of a 3-day strip, which kinds are hidden (a comma list), the entry being looked at.
    var viewName by rememberSaveable { mutableStateOf(CalendarView.THREE_DAYS.name) }
    var anchor by rememberSaveable { mutableStateOf(today) }
    var hiddenCsv by rememberSaveable { mutableStateOf("") }
    var detail by remember { mutableStateOf<AgendaEntry?>(null) }
    var detailMessage by remember { mutableStateOf<String?>(null) }
    var aiText by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var calendarMessage by remember { mutableStateOf<String?>(null) }
    var clock by remember { mutableStateOf(AppClock.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            clock = AppClock.now()
        }
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var sheet by rememberSaveable { mutableIntStateOf(0) }
    var aiBusy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    // The add form.
    var isEvent by rememberSaveable { mutableStateOf(true) }
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Event") }
    var custom by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(today) }
    var time by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var repeat by rememberSaveable { mutableStateOf(EventRepeat.NONE) }
    var remind by rememberSaveable { mutableStateOf<Int?>(null) }
    var subjectId by rememberSaveable { mutableStateOf<Long?>(null) }
    var priority by rememberSaveable { mutableStateOf(Priority.NORMAL) }
    // The event being changed in the same form, or null when the form adds a new one.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var endTime by rememberSaveable { mutableStateOf("") }

    val view = CalendarView.entries.firstOrNull { it.name == viewName } ?: CalendarView.THREE_DAYS
    val hiddenKinds = hiddenCsv.split(',').filter { it.isNotEmpty() }.toSet()
    // The first day the view shows: the start of the week, the 1st of the month, the chosen day, or the strip's first day while the chosen day is in it.
    val start = when (view) {
        CalendarView.WEEK -> WeekStart.startOf(selected)
        CalendarView.MONTH -> selected.withDayOfMonth(1)
        CalendarView.YEAR -> selected.withDayOfYear(1)
        CalendarView.THREE_DAYS -> if (!selected.isBefore(anchor) && selected.isBefore(anchor.plusDays(3))) anchor else selected
        else -> selected
    }
    // One lookup per day, kept until the data or the shown kinds change.
    val agendaOf: (LocalDate) -> List<AgendaEntry> = remember(data, events, goals, hiddenCsv) {
        val cache = HashMap<LocalDate, List<AgendaEntry>>()
        val lookup: (LocalDate) -> List<AgendaEntry> = { day ->
            cache.getOrPut(day) {
                val d = data
                if (d == null) emptyList() else agendaFor(day, d, events, goals).filter { it.kind.name !in hiddenKinds }
            }
        }
        lookup
    }
    val entries = agendaOf(selected)

    fun move(direction: Int) {
        if (view == CalendarView.MONTH) {
            selected = selected.plusMonths(direction.toLong())
            return
        }
        if (view == CalendarView.YEAR) {
            selected = selected.plusYears(direction.toLong())
            return
        }
        val step = (if (view == CalendarView.SCHEDULE) 7 else view.span) * direction.toLong()
        anchor = start.plusDays(step)
        selected = selected.plusDays(step)
    }

    /** Opens the form for a new event or to-do. A press and hold on the calendar passes the day and the half hour it was on. */
    fun openAdd(event: Boolean, forDate: LocalDate = selected, at: LocalTime? = null) {
        if (editingId != null) {
            title = ""; notes = ""; time = ""; endTime = ""; custom = ""; category = "Event"; repeat = EventRepeat.NONE; remind = null; subjectId = null
        }
        editingId = null
        isEvent = event
        date = forDate
        if (at != null) {
            time = "%02d:%02d".format(at.hour, at.minute)
            endTime = if (at.hour < 23) "%02d:%02d".format(at.hour + 1, at.minute) else ""
        }
        sheet = 1
    }

    val startParsed = parseTimeInput(time)
    val endParsed = parseTimeInput(endTime)
    val endOk = endTime.isBlank() || (startParsed != null && endParsed != null && endParsed.isAfter(startParsed))
    val canSave = title.isNotBlank() && (!isEvent || ((time.isBlank() || startParsed != null) && endOk))

    /** Saves the form as a new event or to-do, or as the changes to the event being edited. The button and the keyboard's Done both use it. */
    fun saveForm() {
        if (isEvent) {
            val event = EventEntity(
                title = title.trim(), date = date, startTime = parseTimeInput(time), endTime = if (time.isBlank()) null else parseTimeInput(endTime),
                category = custom.trim().ifBlank { category }.take(30), notes = notes.trim().ifBlank { null },
                subjectId = subjectId, repeat = repeat, remindMinutes = remind,
            )
            val old = events.firstOrNull { it.id == editingId }
            if (old != null) {
                scope.launch { container.database.eventDao().update(event.copy(id = old.id, createdAt = old.createdAt)) }
            } else {
                scope.launch { container.database.eventDao().insert(event) }
            }
            if (remind != null && android.os.Build.VERSION.SDK_INT >= 33 && !skywa1ker404.absencium.notify.ReminderScheduler.canNotify(context)) {
                askPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            val goal = StudyGoalEntity(subjectId = subjectId, title = title.trim(), targetDate = date, priority = priority, repeat = repeat, remindMinutes = remind)
            val oldGoal = if (editingId != null) goals.firstOrNull { it.id == editingId } else null
            if (oldGoal != null) {
                scope.launch { container.database.studyGoalDao().update(goal.copy(id = oldGoal.id, done = oldGoal.done, createdAt = oldGoal.createdAt)) }
            } else {
                scope.launch { container.database.studyGoalDao().insert(goal) }
            }
            if (remind != null && android.os.Build.VERSION.SDK_INT >= 33 && !skywa1ker404.absencium.notify.ReminderScheduler.canNotify(context)) {
                askPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        selected = date
        title = ""; notes = ""; time = ""; endTime = ""; custom = ""
        editingId = null
        sheet = 0
    }

    /** Finishes or reopens a to-do. Finishing a repeating one makes the next on its following date, so the list always has the next one waiting. */
    fun toggleGoal(goal: StudyGoalEntity) {
        scope.launch {
            val dao = container.database.studyGoalDao()
            dao.update(goal.copy(done = !goal.done))
            if (!goal.done) {
                skywa1ker404.absencium.domain.nextDue(goal.targetDate ?: today, goal.repeat, today)?.let { next ->
                    dao.insert(goal.copy(id = 0, done = false, targetDate = next))
                    skywa1ker404.absencium.ui.components.ToastBus.show("Done. The next one is due ${next.pretty()}.")
                }
            }
        }
    }

    /** Moves a to-do's date: [days] after today for an overdue one, after its own date otherwise. */
    fun snoozeGoal(goal: StudyGoalEntity, days: Long) {
        val base = maxOf(goal.targetDate ?: today, today)
        scope.launch { container.database.studyGoalDao().update(goal.copy(targetDate = if (days == 0L) today else base.plusDays(days))) }
    }

    fun openEdit(e: EventEntity) {
        editingId = e.id
        isEvent = true
        title = e.title
        date = e.date
        time = e.startTime?.let { "%02d:%02d".format(it.hour, it.minute) }.orEmpty()
        endTime = e.endTime?.let { "%02d:%02d".format(it.hour, it.minute) }.orEmpty()
        if (e.category in EventCategories) { category = e.category; custom = "" } else { category = "Event"; custom = e.category }
        notes = e.notes.orEmpty()
        repeat = e.repeat
        remind = e.remindMinutes
        subjectId = e.subjectId
        sheet = 1
    }

    fun openEditGoal(g: StudyGoalEntity) {
        editingId = g.id
        isEvent = false
        title = g.title
        date = g.targetDate ?: today
        priority = g.priority
        repeat = g.repeat
        remind = g.remindMinutes
        subjectId = g.subjectId
        sheet = 1
    }

    var menuOpen by remember { mutableStateOf(false) }
    ScreenScaffold(
        title = "To-do & upcoming", onBack = { navigator.navigateUp() }, largeTitle = true,
        // The view, search and the layers (lectures, exams, events, to-dos, holidays) live in the 3-dot menu, not as rows of chips.
        actions = {
            if (tab == 0) Box {
                IconButton(onClick = { menuOpen = true }) { Icon(AppIcons.MoreVert, contentDescription = "More") }
                AppMenu(expanded = menuOpen, onDismiss = { menuOpen = false }, solid = true) {
                    CalendarView.entries.forEach { option ->
                        AppMenuItem(if (view == option) AppIcons.Check else AppIcons.CalendarMonth, option.label, { viewName = option.name; anchor = selected; menuOpen = false })
                    }
                    AppMenuDivider()
                    AppMenuItem(AppIcons.Search, if (searching) "Close search" else "Search", { searching = !searching; if (!searching) searchText = ""; menuOpen = false })
                    AppMenuItem(AppIcons.CalendarMonth, "Go to a date", { menuOpen = false; sheet = 4 })
                    AppMenuDivider()
                    listOf(AgendaKind.LECTURE to "Lectures", AgendaKind.EXAM to "Exams", AgendaKind.EVENT to "Events", AgendaKind.TODO to "To-dos", AgendaKind.HOLIDAY to "Holidays").forEach { (kind, label) ->
                        val shown = kind.name !in hiddenKinds
                        AppMenuItem(
                            if (shown) AppIcons.Check else AppIcons.Close,
                            if (shown) label else "$label (hidden)",
                            { hiddenCsv = (if (shown) hiddenKinds + kind.name else hiddenKinds - kind.name).joinToString(",") },
                        )
                    }
                }
            }
        },
        overlay = {
            AnimatedPopup(sheet.takeIf { it != 0 }) { step ->
                if (step == 2) {
                    DatePickerPopup(initial = date, onPicked = { date = it; sheet = 1 }, onDismiss = { sheet = 1 })
                } else if (step == 4) {
                    DatePickerPopup(initial = selected, onPicked = { selected = it; anchor = it; sheet = 0 }, onDismiss = { sheet = 0 })
                } else if (step == 3 && detail != null) {
                    val entry = detail!!
                    EntryDetail(
                        entry = entry,
                        onClose = { sheet = 0 },
                        onEdit = entry.eventId?.let { id -> { events.firstOrNull { it.id == id }?.let { e -> openEdit(e) }; Unit } }
                            ?: entry.goalId?.let { id -> { goals.firstOrNull { it.id == id }?.let { g -> openEditGoal(g) }; Unit } },
                        onToggle = entry.goalId?.let { id -> { goals.firstOrNull { it.id == id }?.let { g -> toggleGoal(g); sheet = 0 }; Unit } },
                        onMark = entry.subjectId?.takeIf { entry.kind == AgendaKind.LECTURE }?.let { sid ->
                            { status: AttendanceStatus ->
                                scope.launch { container.calendarRepository.setAttendance(sid, entry.date, status) }
                                skywa1ker404.absencium.ui.components.ToastBus.show("Marked ${status.shortWord().lowercase()}.")
                                sheet = 0
                            }
                        },
                        onPlan = if (entry.kind == AgendaKind.EXAM || entry.kind == AgendaKind.LECTURE || entry.kind == AgendaKind.EVENT) ({
                            aiBusy = true
                            detailMessage = null
                            scope.launch {
                                val result = container.aiTasks.run(
                                    "Plan for ${entry.title}",
                                    "Plan the preparation for \"${entry.title}\" on ${entry.date} (${entry.detail}). Use app_overview, list_exams, get_syllabus and list_study_goals first so nothing repeats. " +
                                        "Add at most 5 to-dos with add_study_goal, each with a short title, the right subject and a date before ${entry.date} (not before ${today}).",
                                    tools = setOf("app_overview", "list_exams", "get_syllabus", "list_study_goals", "add_study_goal"),
                                )
                                detailMessage = result.error ?: "Done. The new to-dos are in the list."
                                aiBusy = false
                            }
                        }) else null,
                        busy = aiBusy,
                        message = detailMessage,
                    )
                } else {
                    PopupShell(onDismissRequest = { sheet = 0 }, scrollable = false) {
                    PopupBody(title = if (editingId != null) (if (isEvent) "Edit event" else "Edit to-do") else "New", onClose = { sheet = 0 }) {
                        Column(modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (editingId == null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExpressiveChip(selected = isEvent, onClick = { if (!isEvent) { remind = null; repeat = EventRepeat.NONE }; isEvent = true }, label = { Text("Event") })
                                    ExpressiveChip(selected = !isEvent, onClick = { if (isEvent) { remind = null; repeat = EventRepeat.NONE }; isEvent = false }, label = { Text("To-do") })
                                }
                            }
                            AppTextField(
                                value = title, onValueChange = { title = it },
                                label = { Text(if (isEvent) "Title" else "What do you want to do?") }, singleLine = true,
                                // Done on the keyboard saves, as the Save button does, once there is a title.
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences,
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                                ),
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { if (canSave) saveForm() }),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                ExpressiveChip(selected = date == today, onClick = { date = today }, label = { Text("Today") })
                                ExpressiveChip(selected = date == today.plusDays(1), onClick = { date = today.plusDays(1) }, label = { Text("Tomorrow") })
                                PillButton(text = date.pretty(), tonal = true, compact = true, onClick = { sheet = 2 })
                            }
                            if (isEvent) {
                                AppTextField(
                                    value = time, onValueChange = { time = it }, label = { Text("Time (optional, like 14:30)") }, singleLine = true,
                                    isError = time.isNotBlank() && parseTimeInput(time) == null, modifier = Modifier.fillMaxWidth(),
                                )
                                if (time.isNotBlank()) {
                                    AppTextField(
                                        value = endTime, onValueChange = { endTime = it }, label = { Text("Ends (optional, after the start)") }, singleLine = true,
                                        isError = !endOk, modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EventCategories.forEach { c -> ExpressiveChip(selected = category == c && custom.isBlank(), onClick = { category = c; custom = "" }, label = { Text(c) }) }
                                }
                                AppTextField(value = custom, onValueChange = { custom = it }, label = { Text("Or your own type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Text("Repeats", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                                if (editingId != null && repeat != EventRepeat.NONE) HintText("A change here applies to every repeat.")
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EventRepeat.entries.forEach { r ->
                                        ExpressiveChip(selected = repeat == r, onClick = { repeat = r }, label = { Text(if (r == EventRepeat.NONE) "Never" else r.name.lowercase().replaceFirstChar { it.uppercase() }) })
                                    }
                                }
                                Text("Remind me", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf<Pair<Int?, String>>(null to "No", 0 to "At the time", 10 to "10 min before", 60 to "1 hour before", 1440 to "1 day before").forEach { (m, label) ->
                                        ExpressiveChip(selected = remind == m, onClick = { remind = m }, label = { Text(label) })
                                    }
                                }
                            } else {
                                Text("Repeats", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EventRepeat.entries.forEach { r ->
                                        ExpressiveChip(selected = repeat == r, onClick = { repeat = r }, label = { Text(if (r == EventRepeat.NONE) "Never" else r.name.lowercase().replaceFirstChar { it.uppercase() }) })
                                    }
                                }
                                Text("Remind me", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf<Pair<Int?, String>>(null to "No", 0 to "At 8:00 that day", 840 to "6 pm the day before", 1440 to "8:00 the day before").forEach { (m, label) ->
                                        ExpressiveChip(selected = remind == m, onClick = { remind = m }, label = { Text(label) })
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Priority.entries.reversed().forEach { p ->
                                        ExpressiveChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.name.lowercase().replaceFirstChar { it.uppercase() }) })
                                    }
                                }
                            }
                            if (subjects.isNotEmpty()) {
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExpressiveChip(selected = subjectId == null, onClick = { subjectId = null }, label = { Text("No subject") })
                                    subjects.forEach { s -> ExpressiveChip(selected = subjectId == s.id, onClick = { subjectId = s.id }, label = { Text(s.name) }) }
                                }
                            }
                            if (isEvent) AppTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())
                            PillButton(
                                text = if (editingId != null) "Save changes" else "Save",
                                enabled = canSave,
                                onClick = { saveForm() },
                            )
                            if (editingId != null) {
                                PillButton(
                                    text = if (isEvent) "Delete event" else "Delete to-do", tonal = true,
                                    onClick = {
                                        val oldGoal = if (!isEvent) goals.firstOrNull { it.id == editingId } else null
                                        if (oldGoal != null) {
                                            scope.launch { container.database.studyGoalDao().delete(oldGoal.id) }
                                            container.undoBus.offer("Deleted \"${oldGoal.title}\"") { container.database.studyGoalDao().insert(oldGoal) }
                                        }
                                        val old = if (isEvent) events.firstOrNull { it.id == editingId } else null
                                        if (old != null) {
                                            scope.launch { container.database.eventDao().delete(old.id) }
                                            container.undoBus.offer("Deleted \"${old.title}\"") { container.database.eventDao().insert(old) }
                                        }
                                        title = ""; notes = ""; time = ""; endTime = ""; custom = ""
                                        editingId = null
                                        sheet = 0
                                    },
                                )
                            }
                        }
                    }
                    }
                }
            }
        },
    ) {
        // Header: the chosen day and the round add button.
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    selected.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (entries.isEmpty()) "A free day" else "${entries.size} ${if (entries.size == 1) "thing" else "things"} on this day",
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                )
            }
            val q = LocalQuality.current
            val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val pressScale by animateFloatAsState(if (pressed) 0.88f else 1f, q.spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "addPress")
            Box(
                modifier = Modifier.size(52.dp).graphicsLayer { scaleX = pressScale; scaleY = pressScale }.pillBackground(colors.primary)
                    .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current) { openAdd(tab == 0) }
                    .semantics { contentDescription = "Add" },
                contentAlignment = Alignment.Center,
            ) { Icon(AppIcons.Add, contentDescription = null, tint = colors.onPrimary) }
        }

        // Schedule or to-do.
        val openGoals = goals.count { !it.done }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExpressiveChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Schedule") })
            ExpressiveChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text(if (openGoals > 0) "To-do · $openGoals" else "To-do") })
        }

        if (tab == 0) {
            // Say it in words and Absencium AI adds it (events with a time, or a to-do).
            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(
                    value = aiText, onValueChange = { aiText = it },
                    label = { Text("Ask AI to add an event") }, singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                PillButton(
                    text = "Add", compact = true, loading = aiBusy, enabled = !aiBusy && aiText.isNotBlank(),
                    onClick = {
                        val asked = aiText.trim()
                        aiBusy = true
                        calendarMessage = null
                        scope.launch {
                            val result = container.aiTasks.run(
                                "Add to calendar",
                                "Today is $today (${today.dayOfWeek}). The student wrote: \"$asked\". Check list_events and list_study_goals first so nothing is added twice. " +
                                    "Then add it with add_event (a date, a start time HH:mm and end_time HH:mm when a time or length is given, repeat when it repeats) " +
                                    "or with add_study_goal when it is a to-do without a time. Answer in one short line saying what you added.",
                                tools = setOf("add_event", "add_study_goal", "list_events", "list_study_goals", "list_exams", "app_overview"),
                            )
                            calendarMessage = result.error ?: "Done. It is on the calendar."
                            if (result.error == null) aiText = ""
                            aiBusy = false
                        }
                    },
                )
            }
            calendarMessage?.let { HintText(it, modifier = Modifier.padding(top = 4.dp)) }

            if (searching) {
                // Search: events, to-dos, exams and holidays from a month back to six months ahead whose title or details match.
                AppTextField(
                    value = searchText, onValueChange = { searchText = it },
                    label = { Text("Search the calendar") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                val results = remember(searchText, agendaOf) {
                    val q = searchText.trim()
                    if (q.length < 2) {
                        emptyList()
                    } else {
                        (-30..180).flatMap { off -> agendaOf(today.plusDays(off.toLong())) }
                            .filter { it.kind != AgendaKind.LECTURE && (it.title.contains(q, ignoreCase = true) || it.detail.contains(q, ignoreCase = true)) }
                            .distinctBy { Triple(it.kind, it.title, it.date) }
                            .take(60)
                    }
                }
                if (searchText.trim().length < 2) {
                    HintText("Type at least two letters.", modifier = Modifier.padding(top = 6.dp))
                } else if (results.isEmpty()) {
                    HintText("Nothing matches \"${searchText.trim()}\".", modifier = Modifier.padding(top = 6.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    results.forEach { entry ->
                        AppCard(modifier = Modifier.fillMaxWidth(), onClick = { detail = entry; detailMessage = null; sheet = 3 }) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                listOf(entry.date.pretty(), entry.start?.hm().orEmpty(), entry.detail).filter { it.isNotBlank() }.joinToString(" \u00b7 "),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else CalendarSurface(
                view = view,
                start = start,
                selected = selected,
                now = clock,
                agendaOf = agendaOf,
                onPrevious = { move(-1) },
                onNext = { move(1) },
                onToday = { selected = today; anchor = today },
                onSelect = { selected = it },
                onOpen = { entry -> detail = entry; detailMessage = null; sheet = 3 },
                onCreate = { day, at -> openAdd(true, day, at) },
                onTitleClick = { sheet = 4 },
                onOpenMonth = { ym -> selected = if (ym == YearMonth.from(today)) today else ym.atDay(1); viewName = CalendarView.MONTH.name },
            )
            if (notificationsBlocked) {
                skywa1ker404.absencium.ui.components.PermissionDeniedCard("Notifications are blocked, so event reminders cannot show. Allow them in the phone's app settings.", modifier = Modifier.padding(top = 8.dp))
            }
            // Month shows only a few words per day, so the chosen day is listed in full underneath.
            if (view == CalendarView.MONTH) {
                Text(
                    selected.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp),
                )
                if (entries.isEmpty()) {
                    AppCard(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), container = hueFor(2).container) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            ShapeBadge(AppIcons.CalendarMonth, BadgeShape.FLOWER, hueFor(2), size = 56.dp)
                            Column {
                                Text("Nothing planned", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = hueFor(2).onContainer)
                                Text("Tap + or press and hold a day to add something.", style = MaterialTheme.typography.bodySmall, color = hueFor(2).onContainer.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
                val nowTime = clock.toLocalTime()
                val showNow = selected == today && entries.any { it.start != null }
                val nowIndex = if (showNow) (entries.indexOfFirst { it.start != null && it.start.isAfter(nowTime) }.takeIf { it >= 0 } ?: entries.size) else -1
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                    entries.forEachIndexed { index, entry ->
                        if (index == nowIndex) NowMarker()
                        TimelineRow(entry, delayMs = (index * 50).coerceAtMost(300), onOpen = { detail = entry; detailMessage = null; sheet = 3 }) {
                            goals.firstOrNull { it.id == entry.goalId }?.let { g -> toggleGoal(g) }
                        }
                    }
                    if (nowIndex == entries.size && showNow) NowMarker()
                }
            }
        } else {
            val done = goals.count { it.done }
            val progressHue = hueFor(0)
            AppCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), container = progressHue.container) {
                Text("Progress", style = MaterialTheme.typography.labelLarge, color = progressHue.onContainer.copy(alpha = 0.75f))
                Text(
                    if (goals.isEmpty()) "No to-dos yet" else "$done of ${goals.size} done",
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = progressHue.onContainer,
                )
                CapsuleProgress(if (goals.isEmpty()) 0f else done.toFloat() / goals.size, progressHue.accent, Modifier.padding(top = 10.dp))
                PillButton(
                    text = "Plan with AI", tonal = true, compact = true, loading = aiBusy, enabled = !aiBusy, modifier = Modifier.padding(top = 12.dp),
                    onClick = {
                        aiBusy = true
                        message = null
                        scope.launch {
                            val result = container.aiTasks.run(
                                "Study plan",
                                "Make a study to-do list for the next two weeks. Use app_overview, list_exams, get_syllabus and list_study_goals first so nothing repeats. Add one to-do per study block with add_study_goal (a short title, the subject and a date before each exam). Do not add more than 12.",
                                tools = setOf("app_overview", "list_exams", "get_syllabus", "list_study_goals", "add_study_goal"),
                            )
                            message = result.error ?: "Done. The new to-dos are in the list."
                            aiBusy = false
                        }
                    },
                )
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = progressHue.onContainer, modifier = Modifier.padding(top = 8.dp)) }
            }
            val overdueGoals = goals.filter { !it.done && it.targetDate?.isBefore(today) == true }
            if (overdueGoals.isNotEmpty()) {
                AppCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), container = colors.errorContainer) {
                    Text(
                        "${overdueGoals.size} overdue",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onErrorContainer,
                    )
                    Text("Move them to today, or snooze one at a time from its clock button.", style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer)
                    PillButton(
                        text = "Move all to today", tonal = true, compact = true, modifier = Modifier.padding(top = 8.dp),
                        onClick = { overdueGoals.forEach { snoozeGoal(it, 0) } },
                    )
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Open", "Today", "Overdue", "This week", "High", "Done").forEachIndexed { i, label -> ExpressiveChip(selected = filter == i, onClick = { filter = i }, label = { Text(label) }) }
            }
            val shown = goals.filter {
                when (filter) {
                    1 -> !it.done
                    2 -> !it.done && it.targetDate == today
                    3 -> !it.done && it.targetDate?.isBefore(today) == true
                    4 -> !it.done && it.targetDate?.let { d -> !d.isBefore(today) && !d.isAfter(today.plusDays(6)) } == true
                    5 -> it.priority == Priority.HIGH && !it.done
                    6 -> it.done
                    else -> true
                }
            }
            if (shown.isEmpty()) HintText("Nothing here.", modifier = Modifier.padding(top = 8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                shown.forEachIndexed { index, goal ->
                    val hue = hueFor(goal.subjectId ?: goal.id)
                    val subjectName = data?.subjects?.firstOrNull { it.id == goal.subjectId }?.name
                    val late = goal.targetDate?.isBefore(today) == true && !goal.done
                    // Deleting a to-do (the cross or a swipe) offers Undo, which puts it back with the same id and date.
                    val deleteGoal = {
                        scope.launch {
                            val dao = container.database.studyGoalDao()
                            dao.delete(goal.id)
                            container.undoBus.offer("To-do deleted") { dao.insert(goal) }
                        }
                        Unit
                    }
                    SwipeToDelete(onDelete = deleteGoal) {
                        TodoCard(
                            goal = goal, hue = hue, delayMs = (index * 40).coerceAtMost(300),
                            detail = listOfNotNull(subjectName, goal.targetDate?.let { dueLabel(it, today, goal.done) }, goal.repeat.takeIf { it != EventRepeat.NONE }?.let { "Repeats ${it.name.lowercase()}" }, if (goal.remindMinutes != null && !goal.done) "Reminder on" else null).joinToString(" · "),
                            tag = when { late -> "Overdue"; goal.priority == Priority.HIGH && !goal.done -> "High"; else -> null },
                            onToggle = { toggleGoal(goal) },
                            onSnooze = { days -> snoozeGoal(goal, days) },
                            overdue = late,
                            onDelete = deleteGoal,
                        )
                    }
                }
            }
        }
    }
}

/** One entry in full: when it is, what it is, and what can be done with it (edit, tick off, mark attendance, plan with AI). */
@Composable
private fun EntryDetail(
    entry: AgendaEntry,
    onClose: () -> Unit,
    onEdit: (() -> Unit)?,
    onToggle: (() -> Unit)?,
    onMark: ((AttendanceStatus) -> Unit)?,
    onPlan: (() -> Unit)?,
    busy: Boolean,
    message: String?,
) {
    val colors = MaterialTheme.colorScheme
    val whenLine = entry.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault())) + when {
        entry.start == null -> " \u00b7 All day"
        entry.end != null -> " \u00b7 ${entry.start.hm()} to ${entry.end.hm()}"
        else -> " \u00b7 ${entry.start.hm()}"
    }
    PopupShell(onDismissRequest = onClose, scrollable = false) {
        PopupBody(title = entry.title, onClose = onClose) {
            Column(modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(whenLine, style = MaterialTheme.typography.bodyLarge)
                if (entry.detail.isNotBlank()) Text(entry.detail, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                entry.attendance?.let { Text("Marked ${it.shortWord().lowercase()}", style = MaterialTheme.typography.bodyMedium, color = colors.primary) }
                if (onMark != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(text = "Present", tonal = entry.attendance != AttendanceStatus.PRESENT, compact = true, onClick = { onMark(AttendanceStatus.PRESENT) })
                        PillButton(text = "Absent", tonal = entry.attendance != AttendanceStatus.ABSENT, compact = true, onClick = { onMark(AttendanceStatus.ABSENT) })
                    }
                }
                if (onToggle != null) PillButton(text = if (entry.done) "Mark not done" else "Mark done", onClick = onToggle)
                if (onEdit != null) PillButton(text = "Edit", tonal = true, onClick = onEdit)
                if (onPlan != null) PillButton(text = "Plan with AI", tonal = true, loading = busy, enabled = !busy, onClick = onPlan)
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
            }
        }
    }
}

@Composable
private fun NowMarker() {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Now", style = MaterialTheme.typography.labelMedium, color = colors.onPrimary, modifier = Modifier.pillBackground(colors.primary).padding(horizontal = 10.dp, vertical = 3.dp))
        Box(modifier = Modifier.weight(1f).height(2.dp).pillBackground(colors.primary.copy(alpha = 0.5f)))
    }
}

@Composable
private fun TimelineRow(entry: AgendaEntry, delayMs: Int, onOpen: () -> Unit, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val hue = kindHue(entry.kind)
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).bounceIn(delayMs), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(modifier = Modifier.width(48.dp).padding(top = 12.dp)) {
            if (entry.start != null) {
                Text(entry.start.hm(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                entry.end?.let { Text(it.hm(), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
            } else {
                Text("All day", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
        }
        AppCard(
            modifier = Modifier.weight(1f), container = hue.container,
            onClick = when (entry.kind) { AgendaKind.TODO -> onToggle; else -> onOpen },
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Box(modifier = Modifier.fillMaxWidth().then(if (entry.kind == AgendaKind.HOLIDAY) Modifier.clip(MaterialTheme.shapes.medium).drawBehind { drawHatch(hue.accent.copy(alpha = 0.25f)) } else Modifier)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(modifier = Modifier.width(5.dp).height(40.dp).pillBackground(hue.accent))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = hue.onContainer,
                            textDecoration = if (entry.done) TextDecoration.LineThrough else null,
                        )
                        Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = hue.onContainer.copy(alpha = 0.78f))
                    }
                    if (entry.kind == AgendaKind.TODO) {
                        Box(
                            modifier = Modifier.size(26.dp).clip(RoundedCornerShape(9.dp))
                                .then(if (entry.done) Modifier.background(hue.accent) else Modifier.border(2.dp, hue.accent, RoundedCornerShape(9.dp))),
                            contentAlignment = Alignment.Center,
                        ) { if (entry.done) Icon(AppIcons.Check, contentDescription = "Done", tint = hue.container, modifier = Modifier.size(16.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodoCard(goal: StudyGoalEntity, hue: Hue, delayMs: Int, detail: String, tag: String?, onToggle: () -> Unit, onSnooze: (Long) -> Unit, overdue: Boolean, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val q = LocalQuality.current
    val fill by animateColorAsState(if (goal.done) hue.accent else androidx.compose.ui.graphics.Color.Transparent, q.spring(), label = "todoFill")
    AppCard(modifier = Modifier.fillMaxWidth().bounceIn(delayMs), container = hue.container, onClick = onToggle, shape = MaterialTheme.shapes.extraLarge) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(10.dp)).background(fill).border(2.dp, hue.accent, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) { if (goal.done) Icon(AppIcons.Check, contentDescription = "Done", tint = hue.container, modifier = Modifier.size(18.dp)) }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = hue.onContainer.copy(alpha = if (goal.done) 0.6f else 1f),
                    textDecoration = if (goal.done) TextDecoration.LineThrough else null,
                )
                if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall, color = hue.onContainer.copy(alpha = 0.78f))
            }
            if (tag != null) {
                Text(
                    tag, style = MaterialTheme.typography.labelMedium,
                    color = if (tag == "Overdue") colors.onError else hue.container,
                    modifier = Modifier.pillBackground(if (tag == "Overdue") colors.error else hue.accent).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            if (!goal.done) Box {
                Box(modifier = Modifier.size(48.dp).clip(pillShape()).clickable { menu = true }, contentAlignment = Alignment.Center) {
                    Icon(AppIcons.Schedule, contentDescription = "Snooze", tint = hue.onContainer.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                }
                skywa1ker404.absencium.ui.components.AppMenu(expanded = menu, onDismiss = { menu = false }) {
                    if (overdue) skywa1ker404.absencium.ui.components.AppMenuItem(AppIcons.Schedule, "Today", { menu = false; onSnooze(0) })
                    skywa1ker404.absencium.ui.components.AppMenuItem(AppIcons.Schedule, "Tomorrow", { menu = false; onSnooze(1) })
                    skywa1ker404.absencium.ui.components.AppMenuItem(AppIcons.Schedule, "In 3 days", { menu = false; onSnooze(3) })
                    skywa1ker404.absencium.ui.components.AppMenuItem(AppIcons.Schedule, "Next week", { menu = false; onSnooze(7) })
                }
            }
            Box(modifier = Modifier.size(48.dp).clip(pillShape()).clickable(onClick = onDelete), contentAlignment = Alignment.Center) {
                Icon(AppIcons.Close, contentDescription = "Delete", tint = hue.onContainer.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
            }
        }
    }
}
