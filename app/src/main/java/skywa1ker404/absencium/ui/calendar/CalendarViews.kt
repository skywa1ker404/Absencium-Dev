package skywa1ker404.absencium.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import skywa1ker404.absencium.data.db.AttendanceStatus
import skywa1ker404.absencium.data.settings.AppStyle
import skywa1ker404.absencium.domain.AgendaEntry
import skywa1ker404.absencium.domain.AgendaKind
import skywa1ker404.absencium.domain.WeekStart
import skywa1ker404.absencium.domain.countsAbsent
import skywa1ker404.absencium.domain.countsPresent
import skywa1ker404.absencium.domain.hm
import skywa1ker404.absencium.domain.pretty
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.Hue
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.glassFill
import skywa1ker404.absencium.ui.components.hueFor
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.theme.CircleShape
import skywa1ker404.absencium.ui.theme.LocalAppStyle
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import skywa1ker404.absencium.ui.theme.pillBackground
import skywa1ker404.absencium.ui.theme.pixelBevel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** The ways to look at the calendar, in the order of the switcher. [span] is the number of days a time grid shows. */
enum class CalendarView(val label: String, val span: Int) {
    SCHEDULE("Schedule", 0),
    DAY("Day", 1),
    THREE_DAYS("3 days", 3),
    WEEK("Week", 7),
    MONTH("Month", 0),
    YEAR("Year", 0),
}

private val Gutter = 44.dp

/** The colour of an entry: a lecture, event or to-do takes its subject's colour, an exam is red, a holiday has its own. */
@Composable
internal fun entryHue(entry: AgendaEntry): Hue {
    val c = MaterialTheme.colorScheme
    return when (entry.kind) {
        AgendaKind.LECTURE -> hueFor(entry.subjectId ?: 0L)
        AgendaKind.EVENT -> hueFor(entry.subjectId ?: 1L)
        AgendaKind.TODO -> hueFor(entry.subjectId ?: 3L)
        AgendaKind.HOLIDAY -> hueFor(4L)
        AgendaKind.EXAM -> Hue(c.errorContainer, c.onErrorContainer, c.error)
    }
}

/**
 * The fill of one entry, drawn in the current style: a pane of glass in Liquid Glass, a stepped block with a bevel in Pixelated, a
 * dotted block with a thin line in Dot matrix, and a plain tonal block otherwise.
 */
@Composable
internal fun Modifier.entrySurface(shape: Shape, color: Color, ink: Color): Modifier {
    val colors = MaterialTheme.colorScheme
    return when (LocalAppStyle.current) {
        AppStyle.PIXELATED -> this.clip(shape).background(color).pixelBevel(colors.outline, 1f)
        AppStyle.DOT_MATRIX -> this
            .clip(shape)
            .background(color)
            .border(1.dp, ink.copy(alpha = 0.4f), shape)
            .dotTexture(ink.copy(alpha = 0.16f))
        else -> this.glassFill(shape, color, 0.9f)
    }
}

private fun Modifier.dotTexture(color: Color): Modifier = this.drawBehind {
    val step = 7.dp.toPx()
    val r = 0.9.dp.toPx()
    var y = step / 2f
    while (y < size.height) {
        var x = step / 2f
        while (x < size.width) {
            drawCircle(color, r, Offset(x, y))
            x += step
        }
        y += step
    }
}

/** A start and end in seconds of the day; an entry with no end lasts an hour, and nothing runs past midnight. */
private fun AgendaEntry.startSec(): Int = (start ?: LocalTime.MIDNIGHT).toSecondOfDay()

private fun AgendaEntry.endSec(): Int {
    val s = startSec()
    val e = end?.toSecondOfDay()?.takeIf { it > s } ?: (s + 3600)
    return e.coerceAtMost(24 * 3600).coerceAtLeast(minOf(s + 900, 24 * 3600))
}

@Composable
private fun NavIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .pillBackground(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = LocalIndication.current, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface) }
}

/** The title for what a view shows now. */
internal fun calendarTitle(view: CalendarView, start: LocalDate, today: LocalDate): String {
    val locale = Locale.getDefault()
    return when (view) {
        CalendarView.SCHEDULE -> if (start == today) "From today" else "From ${start.pretty()}"
        CalendarView.DAY -> start.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale))
        CalendarView.MONTH -> start.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        CalendarView.YEAR -> start.year.toString()
        else -> {
            val end = start.plusDays(view.span - 1L)
            if (start.month == end.month) {
                "${start.dayOfMonth} to ${end.dayOfMonth} ${end.month.getDisplayName(TextStyle.FULL, locale)} ${end.year}"
            } else {
                "${start.dayOfMonth} ${start.month.getDisplayName(TextStyle.SHORT, locale)} to " +
                    "${end.dayOfMonth} ${end.month.getDisplayName(TextStyle.SHORT, locale)} ${end.year}"
            }
        }
    }
}

/**
 * The calendar card: arrows, the title and Today on top, then the chosen view. Swiping sideways moves by the same step as the arrows.
 * [start] is the first day a grid shows, the first day of the month for Month and the first day listed for Schedule.
 */
@Composable
internal fun CalendarSurface(
    view: CalendarView,
    start: LocalDate,
    selected: LocalDate,
    now: LocalDateTime,
    agendaOf: (LocalDate) -> List<AgendaEntry>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    onOpen: (AgendaEntry) -> Unit,
    onCreate: (LocalDate, LocalTime?) -> Unit,
    onTitleClick: () -> Unit = {},
    onOpenMonth: (YearMonth) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val today = now.toLocalDate()
    var swipe by remember { mutableFloatStateOf(0f) }
    // The gesture below lives as long as the card, so it must read the newest arrows, not the ones from when it began.
    val goPrevious by rememberUpdatedState(onPrevious)
    val goNext by rememberUpdatedState(onNext)
    val inView = when (view) {
        CalendarView.MONTH -> YearMonth.from(start) == YearMonth.from(today)
        CalendarView.YEAR -> start.year == today.year
        CalendarView.SCHEDULE -> start == today
        else -> today >= start && today < start.plusDays(view.span.toLong())
    }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NavIcon(AppIcons.ChevronLeft, "Previous", onPrevious)
            Text(
                text = calendarTitle(view, start, today),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier
                    .weight(1f)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onTitleClick)
                    .semantics { contentDescription = "Go to a date" },
            )
            NavIcon(AppIcons.ChevronRight, "Next", onNext)
        }
        AnimatedVisibility(visible = !inView) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                PillButton(text = "Today", tonal = true, compact = true, onClick = onToday)
            }
        }
        Box(
            modifier = Modifier.padding(top = 6.dp).pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (swipe < -70f) goNext() else if (swipe > 70f) goPrevious()
                        swipe = 0f
                    },
                    onDragCancel = { swipe = 0f },
                ) { _, amount -> swipe += amount }
            },
        ) {
            Crossfade(targetState = view to start, label = "calendarView") { (shownView, shownStart) ->
                when (shownView) {
                    CalendarView.MONTH -> MonthGrid(YearMonth.from(shownStart), today, selected, agendaOf, onSelect, onOpen, onCreate)
                    CalendarView.SCHEDULE -> ScheduleList(shownStart, today, agendaOf, onSelect, onOpen)
                    CalendarView.YEAR -> YearGrid(shownStart.year, today, agendaOf, onOpenMonth)
                    else -> TimeGrid(shownView.span, shownStart, now, selected, agendaOf, onSelect, onOpen, onCreate)
                }
            }
        }
        if (view != CalendarView.SCHEDULE && view != CalendarView.YEAR) {
            Text(
                text = "Press and hold a free spot to add something there.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------
// Day, 3 days and Week
// ---------------------------------------------------------------------------------------------------------------------------

@Composable
private fun TimeGrid(
    span: Int,
    start: LocalDate,
    now: LocalDateTime,
    selected: LocalDate,
    agendaOf: (LocalDate) -> List<AgendaEntry>,
    onSelect: (LocalDate) -> Unit,
    onOpen: (AgendaEntry) -> Unit,
    onCreate: (LocalDate, LocalTime?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val today = now.toLocalDate()
    val dates = remember(start, span) { (0 until span).map { start.plusDays(it.toLong()) } }
    val perDay = dates.associateWith { agendaOf(it) }
    val timed = perDay.mapValues { (_, list) -> list.filter { it.start != null }.sortedBy { it.startSec() } }
    val allTimed = timed.values.flatten()
    val firstHour = minOf(8, allTimed.minOfOrNull { it.startSec() / 3600 } ?: 8)
    val lastHour = maxOf(18, allTimed.maxOfOrNull { (it.endSec() + 3599) / 3600 } ?: 18).coerceAtMost(24)
    val hours = lastHour - firstHour
    val hourH: Dp = if (span >= 7) 44.dp else 56.dp
    val line = colors.outlineVariant.copy(alpha = 0.6f)
    val compact = span >= 7

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Spacer(Modifier.width(Gutter))
            dates.forEach { date ->
                DayHeader(date, date == today, date == selected, perDay[date].orEmpty().size, { onSelect(date) }, Modifier.weight(1f))
            }
        }
        // Everything with no time: holidays, exams, to-dos and all-day events.
        val allDay = perDay.mapValues { (_, list) -> list.filter { it.start == null } }
        if (allDay.values.any { it.isNotEmpty() }) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Spacer(Modifier.width(Gutter))
                dates.forEach { date ->
                    val list = allDay[date].orEmpty()
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 1.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        list.take(3).forEach { AllDayChip(it, compact, onOpen) }
                        if (list.size > 3) {
                            Text("+${list.size - 3}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(hourH * hours)) {
            Box(modifier = Modifier.width(Gutter).fillMaxHeight()) {
                for (h in 0 until hours) {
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
            Box(modifier = Modifier.weight(1f).fillMaxHeight().drawBehind {
                val stepY = size.height / hours
                for (i in 0..hours) drawLine(line, Offset(0f, stepY * i), Offset(size.width, stepY * i), strokeWidth = 1f)
                val stepX = size.width / span
                for (i in 0 until span) drawLine(line, Offset(stepX * i, 0f), Offset(stepX * i, size.height), strokeWidth = 1f)
            }) {
                Row(modifier = Modifier.fillMaxSize()) {
                    dates.forEach { date ->
                        DayColumn(
                            date = date,
                            entries = timed[date].orEmpty(),
                            firstHour = firstHour,
                            hourH = hourH,
                            compact = compact,
                            isSelected = date == selected,
                            onSelect = onSelect,
                            onOpen = onOpen,
                            onCreate = onCreate,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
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

@Composable
private fun DayHeader(date: LocalDate, isToday: Boolean, isSelected: Boolean, count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
        // How much is on that day, as one dot.
        Box(modifier = Modifier.padding(top = 3.dp).size(6.dp).clip(CircleShape).background(if (count > 0) colors.outline else Color.Transparent))
    }
}

@Composable
private fun AllDayChip(entry: AgendaEntry, compact: Boolean, onOpen: (AgendaEntry) -> Unit) {
    val hue = entryHue(entry)
    val mark = if (entry.kind == AgendaKind.TODO) (if (entry.done) "\u2713 " else "\u25CB ") else ""
    Text(
        text = mark + entry.title,
        style = MaterialTheme.typography.labelSmall,
        color = hue.onContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textDecoration = if (entry.done) TextDecoration.LineThrough else null,
        modifier = Modifier
            .fillMaxWidth()
            .entrySurface(RoundedCornerShape(6.dp), hue.container, hue.onContainer)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = LocalIndication.current) { onOpen(entry) }
            .padding(horizontal = if (compact) 2.dp else 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun DayColumn(
    date: LocalDate,
    entries: List<AgendaEntry>,
    firstHour: Int,
    hourH: Dp,
    compact: Boolean,
    isSelected: Boolean,
    onSelect: (LocalDate) -> Unit,
    onOpen: (AgendaEntry) -> Unit,
    onCreate: (LocalDate, LocalTime?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val create by rememberUpdatedState(onCreate)
    val select by rememberUpdatedState(onSelect)
    // Entries that overlap in time share the column side by side.
    val lanes = remember(entries) {
        val laneEnd = mutableListOf<Int>()
        val lane = IntArray(entries.size)
        entries.forEachIndexed { i, e ->
            val free = laneEnd.indexOfFirst { it <= e.startSec() }
            if (free >= 0) {
                lane[i] = free
                laneEnd[free] = e.endSec()
            } else {
                lane[i] = laneEnd.size
                laneEnd.add(e.endSec())
            }
        }
        lane.toList() to maxOf(1, laneEnd.size)
    }
    BoxWithConstraints(
        modifier = modifier
            .then(if (isSelected) Modifier.background(colors.primaryContainer.copy(alpha = 0.22f)) else Modifier)
            .pointerInput(date, firstHour, hourH) {
                detectTapGestures(
                    onTap = { select(date) },
                    onLongPress = { at ->
                        // The nearest half hour to the finger.
                        val halfHours = ((at.y / hourH.toPx() + firstHour) * 2f).toInt().coerceIn(0, 47)
                        create(date, LocalTime.of(halfHours / 2, (halfHours % 2) * 30))
                    },
                )
            },
    ) {
        val laneWidth = maxWidth / lanes.second
        entries.forEachIndexed { i, entry ->
            val top = hourH * (entry.startSec() / 3600f - firstHour)
            val height = maxOf(hourH * ((entry.endSec() - entry.startSec()) / 3600f), 22.dp)
            TimedBlock(
                entry = entry,
                compact = compact,
                tall = height >= 44.dp,
                onOpen = onOpen,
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
private fun TimedBlock(entry: AgendaEntry, compact: Boolean, tall: Boolean, onOpen: (AgendaEntry) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val hue = entryHue(entry)
    val dot = when {
        entry.attendance == null -> null
        entry.attendance.countsPresent() -> colors.primary
        entry.attendance.countsAbsent() -> colors.error
        else -> colors.outline
    }
    Box(
        modifier = modifier
            .entrySurface(RoundedCornerShape(8.dp), hue.container, hue.onContainer)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = LocalIndication.current) { onOpen(entry) }
            .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        Column {
            Text(
                text = if (compact) entry.title.trim().split(' ').first().take(6) else entry.title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = hue.onContainer,
                maxLines = if (tall && !compact) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (tall && !compact && entry.start != null) {
                Text(
                    text = entry.start.hm() + (entry.end?.let { " to " + it.hm() } ?: ""),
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

// ---------------------------------------------------------------------------------------------------------------------------
// Month
// ---------------------------------------------------------------------------------------------------------------------------

@Composable
private fun MonthGrid(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    agendaOf: (LocalDate) -> List<AgendaEntry>,
    onSelect: (LocalDate) -> Unit,
    onOpen: (AgendaEntry) -> Unit,
    onCreate: (LocalDate, LocalTime?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val first = WeekStart.startOf(month.atDay(1))
    val lead = java.time.temporal.ChronoUnit.DAYS.between(first, month.atDay(1)).toInt()
    val rows = (lead + month.lengthOfMonth() + 6) / 7
    val line = colors.outlineVariant.copy(alpha = 0.5f)
    val create by rememberUpdatedState(onCreate)
    val select by rememberUpdatedState(onSelect)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                val day = DayOfWeek.of((WeekStart.first().value - 1 + i) % 7 + 1)
                Text(
                    text = day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth().height(74.dp)) {
                for (c in 0 until 7) {
                    val date = first.plusDays((r * 7 + c).toLong())
                    val inMonth = YearMonth.from(date) == month
                    val entries = agendaOf(date)
                    val isToday = date == today
                    val isSelected = date == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .drawBehind {
                                drawLine(line, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1f)
                            }
                            .then(if (isSelected) Modifier.background(colors.primaryContainer.copy(alpha = 0.3f)) else Modifier)
                            .pointerInput(date) {
                                detectTapGestures(onTap = { select(date) }, onLongPress = { create(date, null) })
                            }
                            .padding(1.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.size(22.dp).clip(CircleShape).background(if (isToday) colors.primary else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isToday -> colors.onPrimary
                                    inMonth -> colors.onSurface
                                    else -> colors.onSurfaceVariant.copy(alpha = 0.5f)
                                },
                            )
                        }
                        Column(modifier = Modifier.padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            entries.take(2).forEach { e ->
                                val hue = entryHue(e)
                                Text(
                                    text = e.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = hue.onContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textDecoration = if (e.done) TextDecoration.LineThrough else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .entrySurface(RoundedCornerShape(4.dp), hue.container, hue.onContainer)
                                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = LocalIndication.current) { onOpen(e) }
                                        .padding(horizontal = 2.dp),
                                )
                            }
                            if (entries.size > 2) {
                                Text("+${entries.size - 2}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}


// ---------------------------------------------------------------------------------------------------------------------------
// Year
// ---------------------------------------------------------------------------------------------------------------------------

/** Year: twelve small months, three across. Days with something on are bold with a dot; tapping a month opens it. */
@Composable
private fun YearGrid(year: Int, today: LocalDate, agendaOf: (LocalDate) -> List<AgendaEntry>, onOpenMonth: (YearMonth) -> Unit) {
    val busy = remember(year, agendaOf) {
        val days = HashSet<LocalDate>()
        var day = LocalDate.of(year, 1, 1)
        while (day.year == year) {
            if (agendaOf(day).isNotEmpty()) days.add(day)
            day = day.plusDays(1)
        }
        days
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in 0 until 4) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (col in 0 until 3) {
                    MiniMonth(YearMonth.of(year, row * 3 + col + 1), today, busy, onOpenMonth, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MiniMonth(month: YearMonth, today: LocalDate, busy: Set<LocalDate>, onOpen: (YearMonth) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val first = WeekStart.startOf(month.atDay(1))
    val isCurrent = month == YearMonth.from(today)
    Column(
        modifier = modifier
            .entrySurface(RoundedCornerShape(12.dp), if (isCurrent) colors.primaryContainer else colors.surfaceContainerHigh, colors.onSurface)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = LocalIndication.current) { onOpen(month) }
            .padding(6.dp)
            .semantics { contentDescription = month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) },
    ) {
        Text(
            text = month.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (isCurrent) colors.onPrimaryContainer else colors.onSurface,
        )
        for (r in 0 until 6) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val date = first.plusDays((r * 7 + c).toLong())
                    val inMonth = YearMonth.from(date) == month
                    Box(modifier = Modifier.weight(1f).height(14.dp), contentAlignment = Alignment.Center) {
                        if (inMonth) {
                            val isToday = date == today
                            Box(
                                modifier = Modifier.size(13.dp).clip(CircleShape).background(if (isToday) colors.primary else Color.Transparent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    fontSize = 8.sp,
                                    lineHeight = 8.sp,
                                    fontWeight = if (date in busy) FontWeight.ExtraBold else FontWeight.Normal,
                                    color = if (isToday) colors.onPrimary else if (date in busy) colors.tertiary else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------
// Schedule
// ---------------------------------------------------------------------------------------------------------------------------

/** Schedule: the days that have something on, from [from] onward, each with its date on the left and its entries as rows. */
@Composable
private fun ScheduleList(
    from: LocalDate,
    today: LocalDate,
    agendaOf: (LocalDate) -> List<AgendaEntry>,
    onSelect: (LocalDate) -> Unit,
    onOpen: (AgendaEntry) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var days by rememberSaveable { mutableIntStateOf(14) }
    val rows = (0 until days).map { from.plusDays(it.toLong()) }.mapNotNull { date ->
        agendaOf(date).takeIf { it.isNotEmpty() }?.let { date to it }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        if (rows.isEmpty()) {
            Text(
                text = "Nothing is planned in the next $days days.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        rows.forEach { (date, entries) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.width(44.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(date) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (date == today) colors.primary else colors.onSurfaceVariant,
                    )
                    Box(
                        modifier = Modifier.padding(top = 2.dp).size(38.dp).clip(CircleShape).background(if (date == today) colors.primary else Color.Transparent),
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
                    entries.forEach { ScheduleRow(it, onOpen) }
                }
            }
        }
        if (days < 180) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) {
                PillButton(text = "Show 14 more days", tonal = true, compact = true, onClick = { days += 14 })
            }
        }
    }
}

@Composable
private fun ScheduleRow(entry: AgendaEntry, onOpen: (AgendaEntry) -> Unit) {
    val hue = entryHue(entry)
    val whenText = when {
        entry.start == null -> "All day"
        entry.end != null -> entry.start.hm() + " to " + entry.end.hm()
        else -> entry.start.hm()
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .entrySurface(RoundedCornerShape(14.dp), hue.container, hue.onContainer)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = LocalIndication.current) { onOpen(entry) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleSmall,
            color = hue.onContainer,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (entry.done) TextDecoration.LineThrough else null,
        )
        Text(
            text = listOf(whenText, entry.detail).filter { it.isNotBlank() }.joinToString(" \u00b7 "),
            style = MaterialTheme.typography.bodySmall,
            color = hue.onContainer.copy(alpha = 0.8f),
        )
    }
}

/** Marks used by [AttendanceStatus] checks above; kept here so the planner can show the same wording. */
internal fun AttendanceStatus.shortWord(): String = when {
    countsPresent() -> "Present"
    countsAbsent() -> "Absent"
    else -> name.lowercase().replaceFirstChar { it.uppercase() }
}
