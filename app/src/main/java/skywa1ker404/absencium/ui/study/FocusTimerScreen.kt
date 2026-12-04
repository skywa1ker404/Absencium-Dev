package skywa1ker404.absencium.ui.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import skywa1ker404.absencium.domain.AppClock
import skywa1ker404.absencium.domain.TimerState
import skywa1ker404.absencium.domain.advance
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.delay
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.ScreenScaffold

private val FOCUS_CHOICES = listOf(15, 25, 45, 50)
private val BREAK_CHOICES = listOf(5, 10)

/** The timers of the Study Tools page: Pomodoro rounds, an open stopwatch, and two plain break countdowns. */
object FocusMode {
    const val POMODORO = "pomodoro"
    const val STOPWATCH = "stopwatch"
    const val BREAK_10 = "break10"
    const val BREAK_15 = "break15"
}

/** Runs while this page is open. [mode] is one of [FocusMode]. */
@Destination<RootGraph>
@Composable
fun FocusTimerScreen(navigator: DestinationsNavigator, mode: String = FocusMode.POMODORO) {
    val colors = MaterialTheme.colorScheme
    val stopwatch = mode == FocusMode.STOPWATCH
    val breakOnly = mode == FocusMode.BREAK_10 || mode == FocusMode.BREAK_15
    // The round and break lengths are the ones picked last time, kept in the settings.
    val settingsViewModel = skywa1ker404.absencium.ui.settings.rememberSettingsViewModel()
    val appSettings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val focusSeconds = appSettings.focusMinutes * 60
    val breakSeconds = appSettings.shortBreakMinutes * 60
    val start = when (mode) {
        FocusMode.BREAK_10 -> 10 * 60
        FocusMode.BREAK_15 -> 15 * 60
        FocusMode.STOPWATCH -> 0
        else -> focusSeconds
    }
    // Saved with the screen, so a rotation or the system closing the app in the background does not lose the timer; a running timer
    // catches up by the real time that passed (see the tick below).
    var focus by rememberSaveable { mutableStateOf(!breakOnly) }
    var left by rememberSaveable { mutableIntStateOf(start) }
    var running by rememberSaveable { mutableStateOf(false) }
    var lastTickMs by rememberSaveable { mutableLongStateOf(0L) }
    // The saved lengths arrive a moment after the page opens; a timer that has not started follows them.
    LaunchedEffect(focusSeconds, breakSeconds) {
        if (!running && !stopwatch && !breakOnly) left = if (focus) focusSeconds else breakSeconds
    }
    var rounds by rememberSaveable { mutableIntStateOf(0) }
    val focusNow by rememberUpdatedState(focusSeconds)
    val breakNow by rememberUpdatedState(breakSeconds)

    // The screen stays on while the timer runs, so it can be watched on the desk, and goes back to normal when it stops or the page closes.
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    // Ticks by the clock, not by counting seconds, so time spent in the background or asleep is not lost.
    var firstRun by remember { mutableStateOf(true) }
    LaunchedEffect(running) {
        if (running && !firstRun) lastTickMs = AppClock.millis()
        firstRun = false
        while (running) {
            val nowMs = AppClock.millis()
            val seconds = ((nowMs - lastTickMs) / 1000).toInt()
            if (seconds < 0 || lastTickMs == 0L) lastTickMs = nowMs
            if (seconds > 0) {
                val before = TimerState(focus, left, running, rounds)
                val after = before.advance(seconds, stopwatch, breakOnly, focusNow, breakNow)
                lastTickMs += seconds * 1000L
                focus = after.focus
                left = after.left
                running = after.running
                rounds = after.rounds
                // A tap on the wrist when a round or a break ends, for a phone lying face down.
                if (after.rounds != before.rounds || after.focus != before.focus || (before.running && !after.running)) {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                }
            }
            delay(250)
        }
    }
    val total = when {
        stopwatch -> 60 * 60
        breakOnly -> start
        focus -> focusSeconds
        else -> breakSeconds
    }
    val progress by animateFloatAsState(
        targetValue = if (stopwatch) (left % 3600).toFloat() / total else 1f - left.toFloat() / total,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
        label = "focusProgress",
    )
    val hue = skywa1ker404.absencium.ui.components.hueFor(
        when (mode) { FocusMode.STOPWATCH -> 1L; FocusMode.BREAK_10 -> 2L; FocusMode.BREAK_15 -> 3L; else -> if (focus) 0L else 2L },
    )
    val track = hue.accent.copy(alpha = 0.2f)
    val arc = hue.accent

    ScreenScaffold(title = when (mode) { FocusMode.STOPWATCH -> "Stopwatch"; FocusMode.BREAK_10 -> "10-minute break"; FocusMode.BREAK_15 -> "15-minute break"; else -> "Pomodoro" }, onBack = { navigator.navigateUp() }, largeTitle = true) {
        AppCard(modifier = Modifier.fillMaxWidth(), container = hue.container, shape = MaterialTheme.shapes.extraLarge) {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val ringStyle = skywa1ker404.absencium.ui.theme.LocalAppStyle.current
                Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(220.dp)) {
                        val stroke = 16.dp.toPx()
                        val inset = stroke / 2
                        val box = Size(size.width - stroke, size.height - stroke)
                        drawArc(track, 0f, 360f, false, Offset(inset, inset), box, style = skywa1ker404.absencium.ui.components.gaugeStroke(stroke, ringStyle))
                        drawArc(arc, -90f, 360f * progress, false, Offset(inset, inset), box, style = skywa1ker404.absencium.ui.components.gaugeStroke(stroke, ringStyle))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (left >= 3600) "%d:%02d:%02d".format(left / 3600, left % 3600 / 60, left % 60) else "%02d:%02d".format(left / 60, left % 60), style = MaterialTheme.typography.displayMedium, color = hue.onContainer)
                        Text(if (stopwatch) "Studying" else if (focus) "Focus" else "Break", style = MaterialTheme.typography.titleMedium, color = hue.onContainer.copy(alpha = 0.8f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton(text = if (running) "Pause" else "Start", onClick = { running = !running })
                    PillButton(
                        text = "Reset", tonal = true,
                        onClick = { running = false; focus = !breakOnly; left = start },
                    )
                }
                if (mode == FocusMode.POMODORO && !running) {
                    // Lengths can be changed while the timer is stopped; the choice is kept for next time.
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FOCUS_CHOICES.forEach { m ->
                            skywa1ker404.absencium.ui.components.ExpressiveChip(
                                selected = appSettings.focusMinutes == m,
                                onClick = { settingsViewModel.setFocusMinutes(m); if (focus) left = m * 60 },
                                label = { Text("$m min") },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Break", style = MaterialTheme.typography.labelLarge, color = hue.onContainer.copy(alpha = 0.8f))
                        BREAK_CHOICES.forEach { m ->
                            skywa1ker404.absencium.ui.components.ExpressiveChip(
                                selected = appSettings.shortBreakMinutes == m,
                                onClick = { settingsViewModel.setShortBreakMinutes(m); if (!focus) left = m * 60 },
                                label = { Text("$m min") },
                            )
                        }
                    }
                }
                if (mode == FocusMode.POMODORO) Text("$rounds rounds finished this session", style = MaterialTheme.typography.bodySmall, color = hue.onContainer.copy(alpha = 0.8f))
            }
        }
        HintText("The screen stays on while the timer runs. Keep this page open.", modifier = Modifier.padding(top = 8.dp))
    }
}
