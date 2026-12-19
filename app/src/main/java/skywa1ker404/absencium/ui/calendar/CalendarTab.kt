package skywa1ker404.absencium.ui.calendar

import skywa1ker404.absencium.domain.countsPresent
import skywa1ker404.absencium.domain.countsAbsent
import skywa1ker404.absencium.ui.theme.pillShape
import skywa1ker404.absencium.ui.theme.pillBackground
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ToggleButton
import skywa1ker404.absencium.ui.components.hueFor
import skywa1ker404.absencium.ui.components.bounceIn
import skywa1ker404.absencium.ui.theme.LocalQuality
import androidx.compose.animation.AnimatedVisibility
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import skywa1ker404.absencium.ui.theme.tween
import androidx.compose.animation.core.snap
import androidx.compose.animation.togetherWith
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import skywa1ker404.absencium.ui.components.Reveal
import androidx.compose.animation.core.Spring
import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import skywa1ker404.absencium.ui.components.AttendanceToggle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import skywa1ker404.absencium.ui.theme.CircleShape
import skywa1ker404.absencium.ui.components.AlertDialog
import skywa1ker404.absencium.ui.components.ExpressiveChip
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.unit.dp
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.data.db.ExamEntity
import skywa1ker404.absencium.data.db.HolidayEntity
import skywa1ker404.absencium.domain.hm
import skywa1ker404.absencium.domain.holidayOn
import skywa1ker404.absencium.domain.isWeekendHoliday
import skywa1ker404.absencium.domain.lecturesOn
import skywa1ker404.absencium.domain.pretty
import skywa1ker404.absencium.domain.subjectAttendance
import skywa1ker404.absencium.domain.overall
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.LocalCardBackdrop
import skywa1ker404.absencium.ui.components.glassControl
import skywa1ker404.absencium.ui.components.ExpressiveChip
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.NavCard
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.components.drawHatch
import androidx.compose.ui.graphics.drawscope.clipPath
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.SectionTitle
import skywa1ker404.absencium.ui.components.SemiGauge
import skywa1ker404.absencium.ui.components.StatPill
import skywa1ker404.absencium.ui.main.TabColumn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun CalendarTab(
    data: CalendarData,
    now: LocalDateTime,
    contentPadding: PaddingValues,
    viewModel: CalendarViewModel,
    onOpenExam: (ExamEntity) -> Unit,
    onEditHoliday: (HolidayEntity) -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenPlanner: () -> Unit = {},
    onOpenTimeline: () -> Unit = {},
    onOpenPastAttendance: () -> Unit = {},
    onAddNotes: (subjectId: Long, date: LocalDate) -> Unit,
    onPickMonth: (MonthPickRequest) -> Unit,
    threshold: Int = 75,
) {
    val colors = MaterialTheme.colorScheme
    val today = now.toLocalDate()
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    var selectedIso by rememberSaveable { mutableStateOf(today.toString()) }
    var holidayToDelete by remember { mutableStateOf<HolidayEntity?>(null) }
    val selected = LocalDate.parse(selectedIso)
    val month = YearMonth.from(today).plusMonths(monthOffset.toLong())
    val perSubject = remember(data) { data.subjectAttendance() }
    val overall = remember(perSubject) { perSubject.overall() }
    // How the calendar is shown: Schedule, Day, 3 days, Week (time grids and a list, as in Google Calendar) or Month (the attendance grid).
    var viewName by rememberSaveable { mutableStateOf(CalendarView.MONTH.name) }
    val view = remember(viewName) { CalendarView.entries.firstOrNull { it.name == viewName } ?: CalendarView.MONTH }
    var anchorIso by rememberSaveable { mutableStateOf(today.toString()) }
    val span = view.span.toLong()
    // The first day a time grid shows: the start of the week for Week, otherwise the saved first day while the chosen day is inside it.
    val stripStart = when {
        view == CalendarView.WEEK -> skywa1ker404.absencium.domain.WeekStart.startOf(selected)
        span > 0L -> LocalDate.parse(anchorIso).let { a -> if (!selected.isBefore(a) && selected.isBefore(a.plusDays(span))) a else selected }
        else -> selected
    }
    val shiftDays = { days: Long ->
        anchorIso = stripStart.plusDays(days).toString()
        selectedIso = selected.plusDays(days).toString()
    }

    TabColumn(contentPadding) {
        TodayCard(
            data = data,
            today = today,
            overall = overall,
            viewModel = viewModel,
            onAddNotes = onAddNotes,
        )

        // The view switcher: one tap changes how the calendar is drawn.
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
        ) {
            CalendarView.entries.forEach { option ->
                ExpressiveChip(
                    selected = view == option,
                    onClick = {
                        viewName = option.name
                        anchorIso = selectedIso
                    },
                    label = { Text(option.label) },
                )
            }
        }

        when (view) {
            CalendarView.SCHEDULE -> ScheduleCard(
                from = selected,
                today = today,
                data = data,
                onSelect = { selectedIso = it.toString() },
                onToday = { selectedIso = today.toString() },
            )
            CalendarView.DAY, CalendarView.THREE_DAYS, CalendarView.WEEK -> TimeGridCard(
                span = view.span,
                start = stripStart,
                now = now,
                selected = selected,
                data = data,
                onPrevious = { shiftDays(-span) },
                onNext = { shiftDays(span) },
                onToday = { anchorIso = today.toString(); selectedIso = today.toString() },
                onSelect = { selectedIso = it.toString() },
            )
            CalendarView.MONTH -> MonthCard(
            month = month,
            today = today,
            selected = selected,
            data = data,
            threshold = threshold,
            onPrevious = { monthOffset-- },
            onNext = { monthOffset++ },
            onTitleClick = {
                onPickMonth(
                    MonthPickRequest(month) { picked ->
                        monthOffset = ChronoUnit.MONTHS.between(YearMonth.from(today), picked).toInt()
                    },
                )
            },
            onSelect = { selectedIso = it.toString() },
            onOpenMonth = { monthOffset = ChronoUnit.MONTHS.between(YearMonth.from(today), it).toInt() },
            onToday = { monthOffset = 0; selectedIso = today.toString() },
            onMarkDay = { date, status ->
                selectedIso = date.toString()
                viewModel.markDay(data.lecturesOn(date).map { it.subject.id }.distinct(), date, status)
            },
            )
        }

        DayPanel(
            date = selected,
            today = today,
            data = data,
            onSetStatus = { subjectId, status -> viewModel.setAttendance(subjectId, selected, status) },
            onMarkAll = { status -> viewModel.markDay(data.lecturesOn(selected).map { it.subject.id }.distinct(), selected, status) },
            onSetNotes = { subjectId, collected -> viewModel.setNotesCollected(listOf(subjectId), selected, collected) },
            onOpenExam = onOpenExam,
            onDeleteExam = viewModel::deleteExam,
            onEditHoliday = onEditHoliday,
            onDeleteHoliday = { holidayToDelete = it },
        )

        if (perSubject.isNotEmpty()) {
            SectionTitle("Subjects")
            SubjectAttendanceRows(rows = perSubject, threshold = threshold, onSetGoal = viewModel::setAttendanceGoal)
        }

        SectionTitle("Schedule")
        NavCard(
            icon = AppIcons.Schedule,
            title = "Timetable",
            subtitle = "Weekly lectures",
            onClick = onOpenTimetable,
        )
        NavCard(
            icon = AppIcons.CalendarMonth,
            title = "Coming up",
            subtitle = "Lectures, exams and holidays, day by day",
            onClick = onOpenTimeline,
        )
        NavCard(
            icon = AppIcons.History,
            title = "Past attendance",
            subtitle = "Fill earlier days from the timetable",
            onClick = onOpenPastAttendance,
        )
        NavCard(
            icon = AppIcons.Check,
            title = "To-do & upcoming",
            subtitle = "Your list and your own events",
            onClick = onOpenPlanner,
        )
    }

    val holiday = holidayToDelete
    if (holiday != null) {
        AlertDialog(
            onDismissRequest = { holidayToDelete = null },
            title = { Text("Remove holiday?") },
            text = { Text("${holiday.title} on ${holiday.date.pretty()} will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteHoliday(holiday)
                    holidayToDelete = null
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { holidayToDelete = null }) { Text("Keep") } },
        )
    }
}

/** A short fade-through between months (M3 Expressive: the old month leaves quickly, the new one eases in). */
private fun AnimatedContentTransitionScope<YearMonth>.monthFade() =
    (fadeIn(tween(210, delayMillis = 90)) togetherWith fadeOut(tween(90))) using SizeTransform(clip = false) { _, _ -> snap() }

@Composable
private fun MonthCard(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    data: CalendarData,
    threshold: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTitleClick: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    onOpenMonth: (YearMonth) -> Unit,
    onToday: () -> Unit,
    onMarkDay: (LocalDate, AttendanceStatus) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val firstDay = skywa1ker404.absencium.domain.WeekStart.first()
    val weekdays = (0..6).map { firstDay.plus(it.toLong()) }
    // Looked up once per change instead of once per day cell on every frame.
    val holidaysByDate = remember(data.holidays) { data.holidays.associateBy { it.date } }
    val examsByDate = remember(data.exams) { data.exams.groupBy { it.date } }
    val weekdaysWithLectures = remember(data.timetable) { data.timetable.map { it.dayOfWeek }.toSet() }
    // One status per day for the grid: Absent if any lecture that day was missed, else Present if one was attended.
    val statusByDate = remember(data.attendance) {
        data.attendance.groupBy { it.date }.mapNotNull { (date, rows) ->
            val status = when {
                rows.any { it.status.countsAbsent() } -> AttendanceStatus.ABSENT
                rows.any { it.status.countsPresent() } -> AttendanceStatus.PRESENT
                else -> null
            }
            status?.let { date to it }
        }.toMap()
    }
    var showAllMonths by rememberSaveable { mutableStateOf(false) }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(
                onClick = onPrevious,
                modifier = Modifier.semantics { contentDescription = "Previous month" },
            ) { Icon(AppIcons.ChevronLeft, contentDescription = null) }
            AnimatedContent(
                targetState = month,
                transitionSpec = { monthFade() },
                label = "monthTitle",
            ) { shown ->
                Text(
                    text = "${shown.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${shown.year}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onTitleClick)
                        .semantics { contentDescription = "Choose month and year" }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
            TextButton(
                onClick = onNext,
                modifier = Modifier.semantics { contentDescription = "Next month" },
            ) { Icon(AppIcons.ChevronRight, contentDescription = null) }
        }
        // Away from the current month: one tap brings the month and the selected day back to today.
        androidx.compose.animation.AnimatedVisibility(visible = month != YearMonth.from(today) || selected != today) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                skywa1ker404.absencium.ui.components.PillButton(text = "Today", tonal = true, compact = true, onClick = onToday)
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        // The grid fades from one month to the next; the card (the size owner) animates the height change.
        var swipe by remember { mutableFloatStateOf(0f) }
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                val forward = targetState > initialState
                (fadeIn(tween(220, delayMillis = 60)) + slideInHorizontally(tween(260)) { if (forward) it / 5 else -it / 5 }) togetherWith
                    (fadeOut(tween(100)) + slideOutHorizontally(tween(200)) { if (forward) -it / 5 else it / 5 }) using SizeTransform(clip = false) { _, _ -> snap() }
            },
            modifier = Modifier.pointerInput(Unit) {
                // Swipe the month left or right to change it, like the arrows.
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (swipe < -70f) onNext() else if (swipe > 70f) onPrevious()
                        swipe = 0f
                    },
                    onDragCancel = { swipe = 0f },
                ) { _, amount -> swipe += amount }
            },
            label = "monthGrid",
        ) { shown ->
            // Number of empty cells before the 1st so it lands under the right weekday.
            val leading = (shown.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
            val totalCells = ((leading + shown.lengthOfMonth() + 6) / 7) * 7
        Column(modifier = Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (week in 0 until totalCells / 7) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (column in 0..6) {
                        val dayNumber = week * 7 + column - leading + 1
                        if (dayNumber < 1 || dayNumber > shown.lengthOfMonth()) {
                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val date = shown.atDay(dayNumber)
                            val status = statusByDate[date]
                            DayCell(
                                date = date,
                                isToday = date == today,
                                isSelected = date == selected,
                                isOff = holidaysByDate.containsKey(date) || data.isWeekendHoliday(date),
                                status = status,
                                // A run of days with the same status is joined by a soft bar, within a week row.
                                joinLeft = status != null && column > 0 && statusByDate[date.minusDays(1)] == status && dayNumber > 1,
                                joinRight = status != null && column < 6 && statusByDate[date.plusDays(1)] == status && dayNumber < shown.lengthOfMonth(),
                                exams = examsByDate[date].orEmpty(),
                                onClick = { onSelect(date) },
                                canMark = !date.isAfter(today) && date.dayOfWeek in weekdaysWithLectures,
                                onMark = { status -> onMarkDay(date, status) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
        }
        MonthSummary(
            month = month,
            statusByDate = statusByDate,
            showAll = showAllMonths,
            onShowAll = { showAllMonths = it },
            threshold = threshold,
            onOpenMonth = onOpenMonth,
            latest = YearMonth.from(today),
        )
    }
}

/** This Month / All Months: the share of marked days that were Present, with the counts beneath. */
@Composable
private fun MonthSummary(
    month: YearMonth,
    statusByDate: Map<LocalDate, AttendanceStatus>,
    showAll: Boolean,
    onShowAll: (Boolean) -> Unit,
    threshold: Int,
    onOpenMonth: (YearMonth) -> Unit,
    latest: YearMonth,
) {
    val colors = MaterialTheme.colorScheme
    val bars = remember(statusByDate, month, latest) {
        // From the earliest month with marks (at least five before the viewed one) up to today or the viewed month.
        val first = minOf(statusByDate.keys.minOrNull()?.let { YearMonth.from(it) } ?: month, month.minusMonths(5))
        val last = maxOf(latest, month)
        val span = java.time.temporal.ChronoUnit.MONTHS.between(first, last).toInt().coerceAtMost(59)
        (span downTo 0).map { back ->
            val m = last.minusMonths(back.toLong())
            val values = statusByDate.filterKeys { YearMonth.from(it) == m }.values
            val p = values.count { it == AttendanceStatus.PRESENT }
            val a = values.count { it == AttendanceStatus.ABSENT }
            MonthBar(m, if (p + a == 0) null else p * 100.0 / (p + a))
        }
    }
    val counted = remember(statusByDate, month, showAll) {
        statusByDate.filterKeys { showAll || YearMonth.from(it) == month }.values
    }
    val present = counted.count { it == AttendanceStatus.PRESENT }
    val absent = counted.count { it == AttendanceStatus.ABSENT }
    val total = present + absent
    val percent = if (total == 0) null else present * 100.0 / total

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MonthScopeSwitch(showAll = showAll, onShowAll = onShowAll)
        SemiGauge(
            percent = percent,
            threshold = threshold,
            arcColor = colors.primary,
            trackColor = colors.surfaceContainerHighest,
            belowColor = colors.error,
            markerColor = colors.onSurfaceVariant,
            numberColor = colors.onSurface,
            captionColor = colors.onSurfaceVariant,
            caption = "of marked days present",
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val q = LocalQuality.current
            val presentShown by animateIntAsState(present, q.spring(), label = "presentCount")
            val absentShown by animateIntAsState(absent, q.spring(), label = "absentCount")
            val totalShown by animateIntAsState(total, q.spring(), label = "totalCount")
            StatTile("Present", presentShown.toString(), colors.primaryContainer, colors.onPrimaryContainer, Modifier.weight(1f))
            StatTile("Absent", absentShown.toString(), colors.errorContainer, colors.onErrorContainer, Modifier.weight(1f))
            StatTile("Total", totalShown.toString(), colors.surfaceContainerHighest, colors.onSurface, Modifier.weight(1f))
        }
        Text("Last 6 months", style = MaterialTheme.typography.titleSmall, color = colors.onSurface, modifier = Modifier.padding(top = 4.dp, start = 4.dp))
        MonthBars(bars = bars, selected = month, threshold = threshold, onPick = onOpenMonth)
    }
}

/**
 * The This month / All months switch. The selected pill slides between the two labels on the app's spring and the
 * label colours cross-fade, instead of the pill jumping.
 */
@Composable
private fun MonthScopeSwitch(showAll: Boolean, onShowAll: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val q = LocalQuality.current
    val slide by animateFloatAsState(
        targetValue = if (showAll) 1f else 0f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "monthScopeSlide",
    )
    Box(
        modifier = Modifier.fillMaxWidth().glassControl(pillShape(), colors.surfaceContainerHighest, 0.6f).padding(4.dp),
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .fillMaxHeight()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) {
                            placeable.place((placeable.width * slide).roundToInt(), 0)
                        }
                    }
                    .glassControl(pillShape(), colors.primary, 0.82f),
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("This month" to false, "All months" to true).forEach { (label, all) ->
                val on = showAll == all
                val textColor by animateColorAsState(
                    targetValue = if (on) colors.onPrimary else colors.onSurfaceVariant,
                    animationSpec = q.spring(),
                    label = "monthScopeLabel",
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(pillShape())
                        .clickable { onShowAll(all) }
                        .padding(vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    isOff: Boolean,
    status: AttendanceStatus?,
    joinLeft: Boolean,
    joinRight: Boolean,
    exams: List<ExamEntity>,
    onClick: () -> Unit,
    canMark: Boolean,
    onMark: (AttendanceStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    // A marked day is a solid circle (Present in the theme's main colour, Absent in its error colour); the
    // bar joining a run of days is the softer container tone. Unmarked days are plain.
    val fill = when (status) {
        AttendanceStatus.PRESENT -> colors.primary
        AttendanceStatus.ABSENT -> colors.error
        // A holiday keeps its own warm tone even when it is the chosen day; the chosen day is told apart by a ring (below).
        else -> when {
            isOff -> lerp(colors.surfaceContainerHigh, colors.tertiaryContainer, 0.85f)
            isSelected -> colors.primaryContainer
            else -> Color.Transparent
        }
    }
    val bar = if (status == AttendanceStatus.ABSENT) colors.errorContainer else colors.primaryContainer
    val textColor = when (status) {
        AttendanceStatus.PRESENT -> colors.onPrimary
        AttendanceStatus.ABSENT -> colors.onError
        else -> when {
            isOff -> colors.onTertiaryContainer
            isSelected -> colors.onPrimaryContainer
            isToday -> colors.primary
            else -> colors.onSurface
        }
    }
    val glass = LocalCardBackdrop.current != null
    val ringColor = colors.primary
    val dotColors = exams.take(3).map { subjectColor(it.subjectId) }
    val spoken = remember(date, isToday, isOff, status, exams.size) {
        buildList {
            add(date.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())))
            if (isToday) add("today")
            if (isOff) add("holiday or day off")
            when (status) {
                AttendanceStatus.PRESENT -> add("present")
                AttendanceStatus.ABSENT -> add("absent")
                else -> {}
            }
            if (exams.isNotEmpty()) add(if (exams.size == 1) "1 exam" else "${exams.size} exams")
        }.joinToString(", ")
    }
    // One text node; the circle, the joining bar and the exam dots are drawn directly so a month of cells
    // stays cheap to compose, measure and draw. The selected day is drawn full size, the rest slightly smaller.
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .drawBehind {
                val half = size.minDimension / 2f
                if (joinLeft || joinRight) {
                    val barHeight = size.height * 0.62f
                    val left = if (joinLeft) 0f else size.width / 2f
                    val right = if (joinRight) size.width else size.width / 2f
                    if (glass && status != null) {
                        // Under a see-through bead the band would show through as hard edges, so it is cut out where the bead is.
                        val bead = androidx.compose.ui.graphics.Path().apply {
                            addOval(androidx.compose.ui.geometry.Rect(center, if (isSelected) half else half * 0.86f))
                        }
                        clipPath(bead, androidx.compose.ui.graphics.ClipOp.Difference) {
                            drawRect(bar, topLeft = Offset(left, (size.height - barHeight) / 2f), size = Size(right - left, barHeight))
                        }
                    } else {
                        drawRect(bar, topLeft = Offset(left, (size.height - barHeight) / 2f), size = Size(right - left, barHeight))
                    }
                }
                if (fill != Color.Transparent) {
                    val radius = if (isSelected || status == null) half else half * 0.86f
                    if (glass) {
                        // A translucent bead: lighter at the top, with a thin lit edge, so it reads as glass on glass.
                        drawCircle(
                            brush = Brush.verticalGradient(
                                listOf(fill.copy(alpha = 0.82f), fill.copy(alpha = 0.5f)),
                                startY = center.y - radius,
                                endY = center.y + radius,
                            ),
                            radius = radius,
                        )
                        drawCircle(
                            Color.White.copy(alpha = 0.22f),
                            radius = radius - 0.5.dp.toPx(),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    } else {
                        drawCircle(fill, radius = radius)
                    }
                }
                if (isOff && status == null) {
                    // A holiday or weekend off is hatched (image 08), over its soft warm tint.
                    val oval = androidx.compose.ui.graphics.Path().apply {
                        addOval(androidx.compose.ui.geometry.Rect(center, half * 0.92f))
                    }
                    clipPath(oval) {
                        drawHatch(colors.onTertiaryContainer.copy(alpha = 0.28f), spacing = 4.dp, strokeWidth = 1.dp)
                    }
                }
                if (isSelected) {
                    // The chosen day: a ring in the theme's main colour around whatever the day already is.
                    drawCircle(ringColor, radius = half - 1.dp.toPx(), style = Stroke(width = 2.dp.toPx()))
                }
                val dot = 2.5.dp.toPx()
                val gap = 2.dp.toPx()
                val total = dotColors.size * dot * 2f + (dotColors.size - 1).coerceAtLeast(0) * gap
                var x = (size.width - total) / 2f + dot
                val y = size.height * 0.8f
                dotColors.forEach { color ->
                    drawCircle(color, radius = dot, center = Offset(x, y))
                    x += dot * 2f + gap
                }
            }
            .clip(pillShape())
            .combinedClickable(
                onClick = onClick,
                // Holding a day with lectures marks all of them at once, without opening the day first.
                onLongClickLabel = if (canMark) "Mark the whole day" else null,
                onLongClick = if (canMark) {
                    {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        menuOpen = true
                    }
                } else null,
            )
            // Read out as one thing ("Monday 12 October, today, absent, 2 exams") instead of a bare number.
            .semantics(mergeDescendants = true) {
                contentDescription = spoken
                selected = isSelected
                role = androidx.compose.ui.semantics.Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = if (isToday || isSelected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
            color = textColor,
            modifier = Modifier.offset(y = if (dotColors.isEmpty()) 0.dp else (-2).dp),
        )
        // The app's menu, fully solid: the day numbers under a see-through menu made its words hard to read.
        skywa1ker404.absencium.ui.components.AppMenu(expanded = menuOpen, onDismiss = { menuOpen = false }, solid = true) {
            skywa1ker404.absencium.ui.components.AppMenuItem(AppIcons.Check, "All present", { menuOpen = false; onMark(AttendanceStatus.PRESENT) })
            skywa1ker404.absencium.ui.components.AppMenuItem(AppIcons.Close, "All absent", { menuOpen = false; onMark(AttendanceStatus.ABSENT) })
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun DayPanel(
    date: LocalDate,
    today: LocalDate,
    data: CalendarData,
    onSetStatus: (Long, AttendanceStatus) -> Unit,
    onMarkAll: (AttendanceStatus) -> Unit,
    onSetNotes: (Long, Boolean) -> Unit,
    onOpenExam: (ExamEntity) -> Unit,
    onDeleteExam: (ExamEntity) -> Unit,
    onEditHoliday: (HolidayEntity) -> Unit,
    onDeleteHoliday: (HolidayEntity) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val holiday = data.holidayOn(date)
    val exams = data.exams.filter { it.date == date }
    val lectures = data.lecturesOn(date)
    val isFuture = date.isAfter(today)
    val subjectNames = data.subjects.associate { it.id to it.name }

    SectionTitle(if (date == today) "Today" else date.pretty())
    if (holiday != null) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(holiday.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (holiday.autoSkip) "Lectures are skipped this day." else "Lectures still count this day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { onEditHoliday(holiday) }) { Text("Edit") }
                TextButton(onClick = { onDeleteHoliday(holiday) }) { Text("Remove") }
            }
        }
    }
    if (holiday == null && data.isWeekendHoliday(date)) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Text("Weekend", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())}s are set as holidays in Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
    exams.forEach { exam ->
        skywa1ker404.absencium.ui.components.SwipeToDelete(onDelete = { onDeleteExam(exam) }) {
            AppCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenExam(exam) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(modifier = Modifier.size(14.dp).pillBackground(subjectColor(exam.subjectId)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(exam.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = subjectNames[exam.subjectId] ?: "Unknown subject",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Icon(AppIcons.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant)
                }
            }
        }
    }
    if (lectures.isEmpty() && holiday == null && exams.isEmpty() && !data.isWeekendHoliday(date)) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Text("Nothing scheduled", style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (data.timetable.isEmpty()) "Add lectures in the timetable to track attendance." else "No lectures on this day.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
    if (lectures.map { it.subject.id }.distinct().size > 1 && !isFuture) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(text = "All present", onClick = { onMarkAll(AttendanceStatus.PRESENT) }, tonal = true, modifier = Modifier.weight(1f))
            PillButton(text = "All absent", onClick = { onMarkAll(AttendanceStatus.ABSENT) }, tonal = true, modifier = Modifier.weight(1f))
        }
    }
    lectures.forEachIndexed { index, lecture ->
        val record = data.attendance.firstOrNull { it.subjectId == lecture.subject.id && it.date == date }
        val logged = record?.status
        val hue = hueFor(lecture.subject.id)
        AppCard(
            modifier = Modifier.fillMaxWidth().bounceIn((index * 50).coerceAtMost(250)),
            container = hue.container.copy(alpha = 0.7f),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(colors.surface.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center,
                ) { Box(modifier = Modifier.size(16.dp).pillBackground(subjectColor(lecture.subject.id))) }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lecture.subject.name, style = MaterialTheme.typography.titleLarge, color = hue.onContainer, maxLines = 2)
                    val room = lecture.slot.roomNumber?.takeIf { it.isNotBlank() }
                    Text(
                        text = "${lecture.slot.startTime.hm()} to ${lecture.slot.endTime.hm()}" +
                            (if (room != null) " \u00b7 Room $room" else ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = hue.onContainer.copy(alpha = 0.8f),
                    )
                }
            }
            // Present / Absent / Cancelled as one connected Material 3 Expressive button group.
            val shown = listOf(AttendanceStatus.PRESENT, AttendanceStatus.ABSENT, AttendanceStatus.CANCELLED)
            Row(
                modifier = Modifier.padding(top = 12.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                shown.forEachIndexed { i, status ->
                    val shapes = when (i) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        shown.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    // Absent stays one button; Excused and Bunked are chips beside "Notes collected" once Absent is chosen.
                    val absentLike = status == AttendanceStatus.ABSENT && logged != null && (logged.countsAbsent() || logged == AttendanceStatus.EXCUSED)
                    ToggleButton(
                        checked = logged == status || absentLike,
                        onCheckedChange = { onSetStatus(lecture.subject.id, if (absentLike) logged!! else status) },
                        enabled = !isFuture,
                        modifier = Modifier.weight(1f),
                        shapes = shapes,
                    ) {
                        Text(status.chipLabel(), maxLines = 1)
                    }
                }
            }
            if (record != null && (record.status.countsAbsent() || record.status == AttendanceStatus.EXCUSED)) {
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpressiveChip(
                        selected = record.notesCollected,
                        onClick = { onSetNotes(lecture.subject.id, !record.notesCollected) },
                        label = { Text("Notes collected") },
                    )
                    // A medical or approved absence, left out of the percentage.
                    ExpressiveChip(
                        selected = record.status == AttendanceStatus.EXCUSED,
                        onClick = {
                            onSetStatus(
                                lecture.subject.id,
                                if (record.status == AttendanceStatus.EXCUSED) AttendanceStatus.ABSENT else AttendanceStatus.EXCUSED,
                            )
                        },
                        label = { Text("Excused") },
                    )
                    // Skipped on purpose: counts as absent, and is told apart in the insights.
                    ExpressiveChip(
                        selected = record.status == AttendanceStatus.BUNKED,
                        onClick = {
                            onSetStatus(
                                lecture.subject.id,
                                if (record.status == AttendanceStatus.BUNKED) AttendanceStatus.ABSENT else AttendanceStatus.BUNKED,
                            )
                        },
                        label = { Text("Bunked") },
                    )
                }
            }
            if (isFuture) {
                HintText("Attendance can be logged once the day has come.", modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
    if (!isFuture) ExtraClasses(date, data, onSetStatus)
}

/**
 * Extra classes attended on a day that are not in the timetable: each one listed with Remove, and one pill that opens the app's
 * menu of the subjects not yet marked that day. An extra class counts as present.
 */
@Composable
private fun ExtraClasses(date: LocalDate, data: CalendarData, onSetStatus: (Long, AttendanceStatus) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val subjectNames = data.subjects.associate { it.id to it.name }
    val extras = data.attendance.filter { it.date == date && it.status == AttendanceStatus.EXTRA }
    val marked = data.attendance.filter { it.date == date }.map { it.subjectId }.toSet()
    val choices = data.subjects.filter { it.isActive && it.id !in marked }
    var menuOpen by remember { mutableStateOf(false) }
    extras.forEach { record ->
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(14.dp).pillBackground(subjectColor(record.subjectId)))
                Column(modifier = Modifier.weight(1f)) {
                    Text(subjectNames[record.subjectId] ?: "Unknown subject", style = MaterialTheme.typography.titleMedium, maxLines = 2)
                    Text("Extra class, counted as present", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                TextButton(onClick = { onSetStatus(record.subjectId, AttendanceStatus.EXTRA) }) { Text("Remove") }
            }
        }
    }
    if (choices.isNotEmpty()) {
        Box {
            PillButton(text = "Add an extra class", tonal = true, onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth())
            skywa1ker404.absencium.ui.components.AppMenu(expanded = menuOpen, onDismiss = { menuOpen = false }, solid = true) {
                choices.forEach { subject ->
                    skywa1ker404.absencium.ui.components.AppMenuItem(AppIcons.Check, subject.name, { menuOpen = false; onSetStatus(subject.id, AttendanceStatus.EXTRA) })
                }
            }
        }
    }
}

private fun AttendanceStatus.chipLabel(): String = when (this) {
    AttendanceStatus.PRESENT -> "Present"
    AttendanceStatus.ABSENT -> "Absent"
    AttendanceStatus.CANCELLED -> "Cancelled"
    AttendanceStatus.EXCUSED -> "Excused"
    AttendanceStatus.EXTRA -> "Extra class"
    AttendanceStatus.BUNKED -> "Bunked"
}

/**
 * The attendance overview with the animated Present / Absent switch for today. When today is marked
 * absent, a "did you collect today's notes?" section appears that can be expanded to pick the
 * subject whose notes to add. Once every absent subject has its notes the list folds away, and a
 * small arrow stays so it can be reopened.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun TodayCard(
    data: CalendarData,
    today: LocalDate,
    overall: skywa1ker404.absencium.domain.OverallAttendance,
    viewModel: CalendarViewModel,
    onAddNotes: (subjectId: Long, date: LocalDate) -> Unit,
) {
    val q = LocalQuality.current
    val colors = MaterialTheme.colorScheme
    val lectures = remember(data) { data.lecturesOn(today) }
    val subjectIds = remember(lectures) { lectures.map { it.subject.id }.distinct() }
    val records = data.attendance.filter { it.date == today && it.subjectId in subjectIds }
    val status: AttendanceStatus? = when {
        subjectIds.isEmpty() -> null
        subjectIds.all { id -> records.any { it.subjectId == id && it.status == AttendanceStatus.PRESENT } } ->
            AttendanceStatus.PRESENT
        subjectIds.all { id -> records.any { it.subjectId == id && it.status == AttendanceStatus.ABSENT } } ->
            AttendanceStatus.ABSENT
        else -> null
    }
    val absent = records.filter { it.status == AttendanceStatus.ABSENT }
    val uncollected = absent.filter { !it.notesCollected }
    val subjectNames = remember(data.subjects) { data.subjects.associate { it.id to it.name } }
    var expanded by rememberSaveable { mutableStateOf(false) }
    // When the last missing note is added, the list collapses by itself.
    LaunchedEffect(uncollected.isEmpty()) { if (uncollected.isEmpty()) expanded = false }
    val arrowRotation by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = q.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
        ),
        label = "notesArrow",
    )

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Text("Attendance", style = MaterialTheme.typography.titleMedium)
        val overallPercent = overall.percent
        Text(
            text = if (overallPercent == null) {
                "No lectures logged yet"
            } else {
                "${"%.1f".format(overallPercent)}% · ${overall.present} present, ${overall.held - overall.present} absent"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        AttendanceToggle(
            selected = status,
            enabled = subjectIds.isNotEmpty(),
            onPresent = { viewModel.markDay(subjectIds, today, AttendanceStatus.PRESENT) },
            onAbsent = { viewModel.markDay(subjectIds, today, AttendanceStatus.ABSENT) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (subjectIds.isEmpty()) {
            HintText(
                text = when {
                    data.isWeekendHoliday(today) -> "Today is a weekend holiday."
                    data.holidayOn(today)?.autoSkip == true -> "Today is a holiday."
                    else -> "No lectures today."
                },
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        Reveal(visible = absent.isNotEmpty()) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uncollected.isEmpty()) "Today's notes collected" else "Collected today's notes?",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "${absent.size - uncollected.size} of ${absent.size} " +
                                if (absent.size == 1) "subject" else "subjects",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = AppIcons.ExpandMore,
                        contentDescription = if (expanded) "Hide notes list" else "Show notes list",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer { rotationZ = arrowRotation },
                    )
                }
                if (uncollected.isNotEmpty() && !expanded) {
                    Row(modifier = Modifier.padding(top = 8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = "Yes, I have them",
                            tonal = true,
                            compact = true,
                            maxLines = 2,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.setNotesCollected(uncollected.map { it.subjectId }, today, true) },
                        )
                        PillButton(
                            text = "Add today's notes",
                            compact = true,
                            maxLines = 2,
                            modifier = Modifier.weight(1f),
                            onClick = { expanded = true },
                        )
                    }
                }
                Reveal(visible = expanded) {
                    Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        absent.forEach { record ->
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(modifier = Modifier.size(12.dp).pillBackground(subjectColor(record.subjectId)))
                                    Text(
                                        text = subjectNames[record.subjectId] ?: "Unknown subject",
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (record.notesCollected) {
                                        Icon(AppIcons.Check, contentDescription = "Collected", tint = colors.primary, modifier = Modifier.size(18.dp))
                                        TextButton(onClick = { viewModel.setNotesCollected(listOf(record.subjectId), today, false) }) {
                                            Text("Undo")
                                        }
                                    }
                                }
                                if (!record.notesCollected) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PillButton(text = "Add notes", compact = true, onClick = { onAddNotes(record.subjectId, today) })
                                        PillButton(
                                            text = "I have them",
                                            tonal = true,
                                            compact = true,
                                            onClick = { viewModel.setNotesCollected(listOf(record.subjectId), today, true) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
