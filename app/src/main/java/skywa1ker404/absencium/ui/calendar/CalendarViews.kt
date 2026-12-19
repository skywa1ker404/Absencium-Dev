package skywa1ker404.absencium.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.domain.Lecture
import skywa1ker404.absencium.domain.countsAbsent
import skywa1ker404.absencium.domain.countsPresent
import skywa1ker404.absencium.domain.hm
import skywa1ker404.absencium.domain.holidayOn
import skywa1ker404.absencium.domain.lecturesOn
import skywa1ker404.absencium.domain.pretty
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.glassFill
import skywa1ker404.absencium.ui.components.hueFor
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/** The ways to look at the calendar, in the order of the switcher. [span] is the number of days a time grid shows. */
enum class CalendarView(val label: String, val span: Int) {
    SCHEDULE("Schedule", 0),
    DAY("Day", 1),
    THREE_DAYS("3 days", 3),
    WEEK("Week", 7),
    MONTH("Month", 0),
}

private val Gutter = 44.dp

/** One attendance status per (subject, day), looked up for the little dot on a lecture. */
private fun lectureStatus(map: Map<Pair<Long, LocalDate>, AttendanceStatus>, lecture: Lecture, date: LocalDate): AttendanceStatus? =
    map[lecture.subject.id to date]

/**
 * Day, 3 days and Week as a time grid, the way Google Calendar draws them: the days across, the hours down the side, each lecture a
 * coloured block where it falls in the day, exams and holidays in a row of their own above the hours, and a line for the time now.
 * The dot on a lecture shows what was marked (Present, Absent); tapping a day chooses it for the panel below.
 */
@Composable
internal fun TimeGridCard(
    span: Int,
    start: LocalDate,
    now: LocalDateTime,
    selected: LocalDate,
    data: CalendarData,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val today = now.toLocalDate()
    val end = start.plusDays(span - 1L)
    val statuses = remember(data.attendance) { data.attendance.associate { (it.subjectId to it.date) to it.status } }
    var swipe by remember { mutableFloatStateOf(0f) }
    val title = when {
        span == 1 -> start.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault()))
        start.month == end.month ->
            "${start.dayOfMonth} to ${end.dayOfMonth} ${end.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${end.year}"
        else ->
            "${start.dayOfMonth} ${start.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} to " +
                "${end.dayOfMonth} ${end.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${end.year}"
    }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onPrevious, modifier = Modifier.semantics { contentDescription = "Previous" }) {
                Icon(AppIcons.ChevronLeft, contentDescription = null)
            }
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            TextButton(onClick = onNext, modifier = Modifier.semantics { contentDescription = "Next" }) {
                Icon(AppIcons.ChevronRight, contentDescription = null)
            }
        }
        AnimatedVisibility(visible = today < start || today > end || selected != today) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PillButton(text = "Today", tonal = true, compact = true, onClick = onToday)
            }
        }
        Box(
            modifier = Modifier.pointerInput(Unit) {
                // Swipe sideways to move by the same step as the arrows.
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (swipe < -70f) onNext() else if (swipe > 70f) onPrevious()
                        swipe = 0f
                    },
                    onDragCancel = { swipe = 0f },
                ) { _, amount -> swipe += amount }
            },
        ) {
            Crossfade(targetState = start, label = "timeGrid") { shown ->
                GridBody(span, shown, now, selected, data, statuses, onSelect)
            }
        }
    }
}

@Composable
private fun GridBody(
    span: Int,
    start: LocalDate,
    now: LocalDateTime,
    selected: LocalDate,
    data: CalendarData,
    statuses: Map<Pair<Long, LocalDate>, AttendanceStatus>,
    onSelect: (LocalDate) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val today = now.toLocalDate()
    val dates = remember(start, span) { (0 until span).map { start.plusDays(it.toLong()) } }
    val lectures = remember(data, start, span) { dates.associateWith { d -> data.lecturesOn(d).sortedBy { it.slot.startTime } } }
    val dayStatus = remember(data.attendance) {
        data.attendance.groupBy { it.date }.mapNotNull { (date, rows) ->
            val s = when {
                rows.any { it.status.countsAbsent() } -> AttendanceStatus.ABSENT
                rows.any { it.status.countsPresent() } -> AttendanceStatus.PRESENT
                else -> null
            }
            s?.let { date to it }
        }.toMap()
    }
    val all = lectures.values.flatten()
    val firstHour = minOf(8, all.minOfOrNull { it.slot.startTime.hour } ?: 8)
    val lastHour = maxOf(18, all.maxOfOrNull { if (it.slot.endTime.minute > 0) it.slot.endTime.hour + 1 else it.slot.endTime.hour } ?: 18)
        .coerceAtMost(24)
    val hours = lastHour - firstHour
    val hourH: Dp = if (span >= 7) 44.dp else 56.dp
    val line = colors.outlineVariant.copy(alpha = 0.6f)
    val exams = remember(data.exams) { data.exams.groupBy { it.date } }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Day names and dates.
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Spacer(Modifier.width(Gutter))
            dates.forEach { date ->
                DayHeader(
                    date = date,
                    isToday = date == today,
                    isSelected = date == selected,
                    status = dayStatus[date],
                    onClick = { onSelect(date) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        // Exams and holidays: the "all day" row.
        val hasAllDay = dates.any { data.holidayOn(it) != null || exams[it].orEmpty().isNotEmpty() }
        if (hasAllDay) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Spacer(Modifier.width(Gutter))
                dates.forEach { date ->
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 1.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        data.holidayOn(date)?.let { holiday ->
                            AllDayChip(holiday.title, colors.tertiaryContainer, colors.onTertiaryContainer, span >= 7)
                        }
                        val dayExams = exams[date].orEmpty()
                        dayExams.take(2).forEach { exam ->
                            val hue = hueFor(exam.subjectId)
                            AllDayChip(exam.title, hue.container, hue.onContainer, span >= 7)
                        }
                        if (dayExams.size > 2) {
                            Text("+${dayExams.size - 2}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        // The hours.
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(hourH * hours)) {
            Box(modifier = Modifier.width(Gutter).fillMaxHeight()) {
                for (h in 0..hours) {
                    if (h == hours) break
                    Text(
                        text = LocalTime.of((firstHour + h) % 24, 0).hm(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.offset(y = hourH * h - 6.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .drawGridLines(hours, span, line),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    dates.forEach { date ->
                        DayColumn(
                            date = date,
                            lectures = lectures[date].orEmpty(),
                            statuses = statuses,
                            firstHour = firstHour,
                            hourH = hourH,
                            compact = span >= 7,
                            isSelected = date == selected,
                            onClick = { onSelect(date) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
                // The time now, as a line across today's column with a dot at its start.
                val index = dates.indexOf(today)
                val into = now.toLocalTime().toSecondOfDay() / 3600f - firstHour
                if (index >= 0 && into in 0f..hours.toFloat()) {
                    val nowColor = colors.error
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val y = into * (size.height / hours)
                        val x0 = size.width / span * index
                        drawLine(nowColor, Offset(x0, y), Offset(x0 + size.width / span, y), strokeWidth = 2.dp.toPx())
                        drawCircle(nowColor, radius = 4.dp.toPx(), center = Offset(x0, y))
                    }
                }
            }
        }
    }
}

/** Hour lines across, and a line between the days. */
private fun Modifier.drawGridLines(hours: Int, span: Int, color: Color): Modifier = this.then(
    Modifier.drawBehindLines(hours, span, color),
)

private fun Modifier.drawBehindLines(hours: Int, span: Int, color: Color): Modifier =
    this.drawBehind {
        val stepY = size.height / hours
        for (i in 0..hours) drawLine(color, Offset(0f, stepY * i), Offset(size.width, stepY * i), strokeWidth = 1f)
        val stepX = size.width / span
        for (i in 0 until span) drawLine(color, Offset(stepX * i, 0f), Offset(stepX * i, size.height), strokeWidth = 1f)
    }

@Composable
private fun DayHeader(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    status: AttendanceStatus?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val fill = when {
        isToday -> colors.primary
        isSelected -> colors.primaryContainer
        else -> Color.Transparent
    }
    val ink = when {
        isToday -> colors.onPrimary
        isSelected -> colors.onPrimaryContainer
        else -> colors.onSurface
    }
    Column(
        modifier = modifier
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .semantics { contentDescription = date.pretty() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            style = MaterialTheme.typography.labelMedium,
            color = if (isToday) colors.primary else colors.onSurfaceVariant,
        )
        Box(modifier = Modifier.padding(top = 2.dp).size(34.dp).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
            Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium, color = ink)
        }
        // What was marked that day, as one dot.
        val dot = when (status) {
            AttendanceStatus.PRESENT -> colors.primary
            AttendanceStatus.ABSENT -> colors.error
            else -> Color.Transparent
        }
        Box(modifier = Modifier.padding(top = 3.dp).size(6.dp).clip(CircleShape).background(dot))
    }
}

@Composable
private fun AllDayChip(text: String, container: Color, content: Color, compact: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = content,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .glassFill(RoundedCornerShape(6.dp), container, 0.85f)
            .padding(horizontal = if (compact) 2.dp else 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun DayColumn(
    date: LocalDate,
    lectures: List<Lecture>,
    statuses: Map<Pair<Long, LocalDate>, AttendanceStatus>,
    firstHour: Int,
    hourH: Dp,
    compact: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // Lectures that overlap in time share the column side by side.
    val lanes = remember(lectures) {
        val laneEnd = mutableListOf<LocalTime>()
        val lane = IntArray(lectures.size)
        lectures.forEachIndexed { i, l ->
            val free = laneEnd.indexOfFirst { !it.isAfter(l.slot.startTime) }
            if (free >= 0) {
                lane[i] = free
                laneEnd[free] = l.slot.endTime
            } else {
                lane[i] = laneEnd.size
                laneEnd.add(l.slot.endTime)
            }
        }
        lane.toList() to maxOf(1, laneEnd.size)
    }
    BoxWithConstraints(
        modifier = modifier
            .then(if (isSelected) Modifier.background(colors.primaryContainer.copy(alpha = 0.22f)) else Modifier)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
    ) {
        val laneWidth = maxWidth / lanes.second
        lectures.forEachIndexed { i, lecture ->
            val startSec = lecture.slot.startTime.toSecondOfDay()
            val endSec = lecture.slot.endTime.toSecondOfDay()
            val top = hourH * (startSec / 3600f - firstHour)
            val height = maxOf(hourH * ((endSec - startSec) / 3600f), 22.dp)
            LectureBlock(
                lecture = lecture,
                status = lectureStatus(statuses, lecture, date),
                compact = compact,
                tall = height >= 44.dp,
                modifier = Modifier
                    .offset(x = laneWidth * lanes.first[i], y = top)
                    .width(laneWidth)
                    .height(height)
                    .padding(1.dp),
            )
        }
    }
}

@Composable
private fun LectureBlock(lecture: Lecture, status: AttendanceStatus?, compact: Boolean, tall: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val hue = hueFor(lecture.subject.id)
    val dot = when {
        status == null -> null
        status.countsPresent() -> colors.primary
        status.countsAbsent() -> colors.error
        else -> colors.outline
    }
    Box(
        modifier = modifier
            .glassFill(RoundedCornerShape(8.dp), hue.container, 0.9f)
            .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        Column {
            Text(
                text = if (compact) lecture.subject.name.trim().split(' ').first().take(6) else lecture.subject.name,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = hue.onContainer,
                maxLines = if (tall && !compact) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (tall && !compact) {
                Text(
                    text = lecture.slot.startTime.hm() + " to " + lecture.slot.endTime.hm(),
                    style = MaterialTheme.typography.labelSmall,
                    color = hue.onContainer.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (dot != null) {
            Box(modifier = Modifier.align(Alignment.TopEnd).size(7.dp).clip(CircleShape).background(dot))
        }
    }
}

/**
 * Schedule: the days that have something on, from the chosen day onward, each with its date on the left and its holidays, exams and
 * lectures as coloured rows on the right (Google Calendar's agenda). Days with nothing on are left out.
 */
@Composable
internal fun ScheduleCard(
    from: LocalDate,
    today: LocalDate,
    data: CalendarData,
    onSelect: (LocalDate) -> Unit,
    onToday: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var days by rememberSaveable { mutableIntStateOf(14) }
    val examsByDate = remember(data.exams) { data.exams.groupBy { it.date } }
    val subjectNames = remember(data.subjects) { data.subjects.associate { it.id to it.name } }
    val rows = remember(data, from, days) {
        (0 until days).map { from.plusDays(it.toLong()) }.mapNotNull { date ->
            val lectures = data.lecturesOn(date).sortedBy { it.slot.startTime }
            val holiday = data.holidayOn(date)
            val exams = examsByDate[date].orEmpty()
            if (lectures.isEmpty() && holiday == null && exams.isEmpty()) null else Triple(date, holiday, exams) to lectures
        }
    }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (from == today) "From today" else "From ${from.pretty()}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            AnimatedVisibility(visible = from != today) { PillButton(text = "Today", tonal = true, compact = true, onClick = onToday) }
        }
        if (rows.isEmpty()) {
            Text(
                text = "Nothing is scheduled in the next $days days.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        rows.forEach { (info, lectures) ->
            val (date, holiday, exams) = info
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null,
                ) { onSelect(date) },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (date == today) colors.primary else colors.onSurfaceVariant,
                    )
                    Box(
                        modifier = Modifier.padding(top = 2.dp).size(38.dp).clip(CircleShape)
                            .background(if (date == today) colors.primary else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (date == today) colors.onPrimary else colors.onSurface,
                        )
                    }
                    Text(
                        text = date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (holiday != null) {
                        EventRow(holiday.title, "Holiday", colors.tertiaryContainer, colors.onTertiaryContainer)
                    }
                    exams.forEach { exam ->
                        val hue = hueFor(exam.subjectId)
                        EventRow(exam.title, "Exam \u00b7 ${subjectNames[exam.subjectId] ?: "Subject"}", hue.container, hue.onContainer)
                    }
                    lectures.forEach { lecture ->
                        val hue = hueFor(lecture.subject.id)
                        val room = lecture.slot.roomNumber?.takeIf { it.isNotBlank() }
                        EventRow(
                            title = lecture.subject.name,
                            detail = lecture.slot.startTime.hm() + " to " + lecture.slot.endTime.hm() + (if (room != null) " \u00b7 Room $room" else ""),
                            container = hue.container,
                            content = hue.onContainer,
                        )
                    }
                }
            }
        }
        if (rows.isNotEmpty() || days < 90) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) {
                PillButton(text = "Show 14 more days", tonal = true, compact = true, onClick = { days += 14 })
            }
        }
    }
}

@Composable
private fun EventRow(title: String, detail: String, container: Color, content: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassFill(RoundedCornerShape(14.dp), container, 0.85f)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = content, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.8f))
    }
}
