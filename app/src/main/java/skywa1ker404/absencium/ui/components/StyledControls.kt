package skywa1ker404.absencium.ui.components

import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import skywa1ker404.absencium.ui.theme.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.ui.components.dots.LocalDotIcons
import skywa1ker404.absencium.data.settings.AppStyle
import skywa1ker404.absencium.ui.theme.LocalAppStyle
import skywa1ker404.absencium.ui.theme.LocalGlassEnabled
import skywa1ker404.absencium.ui.theme.LocalQuality
import skywa1ker404.absencium.ui.theme.PixelCornerShape
import skywa1ker404.absencium.ui.theme.pixelBevel
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/*
 * The app's switch, slider, progress bars and spinners. In the Default and Liquid Glass styles they are Material's own; in Pixelated
 * they are square-edged blocks, and in Dot matrix the bars and spinners are rows and grids of round dots.
 */

@Composable
private fun isPixelStyle(): Boolean = LocalAppStyle.current == AppStyle.PIXELATED

@Composable
private fun isDotStyle(): Boolean = LocalDotIcons.current

/** Material's Switch, a square-thumbed block switch in Pixelated, or a row of dots with a round thumb in Dot matrix. [onCheckedChange] null means the parent handles the tap. */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dot = isDotStyle()
    if (!isPixelStyle() && !dot) {
        // Liquid Glass: a glass bead on a capsule that grows under the finger; the other styles keep Material's switch.
        if (LocalGlassEnabled.current) GlassSwitch(checked, onCheckedChange, modifier, enabled)
        else Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
        return
    }
    val c = MaterialTheme.colorScheme
    val q = LocalQuality.current
    val position by animateFloatAsState(if (checked) 1f else 0f, q.spring(), label = "pixelSwitch")
    val shape = PixelCornerShape(2f)
    val toggle = if (onCheckedChange != null) {
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    } else {
        Modifier
    }
    if (dot) {
        // Dot matrix: a row of round dots for the track and a round thumb that slides along it, masking the dots it passes.
        val trackDot = if (checked) c.primary else c.outline
        val maskColor = c.surface
        val thumbColor = if (checked) c.primary else c.outline
        val glyphColor = if (checked) c.onPrimary else c.surface
        Box(
            modifier = modifier
                .size(width = 52.dp, height = 28.dp)
                .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
                .then(toggle),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val n = 8
                val r = 2.dp.toPx()
                val pad = 4.dp.toPx() + r
                val gap = (size.width - 2 * pad) / (n - 1)
                for (i in 0 until n) drawCircle(trackDot.copy(alpha = 0.55f), r, Offset(pad + gap * i, size.height / 2f))
                val thumbR = 11.dp.toPx()
                val cx = thumbR + 3.dp.toPx() + (size.width - 2 * (thumbR + 3.dp.toPx())) * position
                drawCircle(maskColor, thumbR + 2.dp.toPx(), Offset(cx, size.height / 2f))
                drawCircle(thumbColor, thumbR, Offset(cx, size.height / 2f))
                drawCircle(glyphColor, 3.dp.toPx(), Offset(cx, size.height / 2f))
            }
        }
        return
    }
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 28.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            .then(toggle)
            .clip(shape)
            .background(if (checked) c.primary else c.surfaceContainerHighest)
            .pixelBevel(c.outline),
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset((4.dp + 24.dp * position).roundToPx(), 4.dp.roundToPx()) }
                .size(20.dp)
                .clip(shape)
                .background(if (checked) c.onPrimary else c.outline)
                .pixelBevel(c.outline),
        )
    }
}

/** Material's Slider; in Pixelated a segmented bar with a square block thumb; in Dot matrix a row of dots with a round thumb. */
@Composable
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val dot = isDotStyle()
    val glass = LocalGlassEnabled.current && !isPixelStyle() && !dot
    if (!isPixelStyle() && !dot && !glass) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
        )
        return
    }
    // Drawn by hand: a block bar with a square thumb, dragged or tapped. Steps snap to equal stops.
    val c = MaterialTheme.colorScheme
    val shape = PixelCornerShape(2f)
    val start = valueRange.start
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-6f)
    val fraction = ((value - start) / span).coerceIn(0f, 1f)
    var widthPx by remember { mutableFloatStateOf(1f) }
    val currentChange by rememberUpdatedState(onValueChange)
    val currentFinished by rememberUpdatedState(onValueChangeFinished)
    fun valueAt(x: Float): Float {
        var f = (x / widthPx).coerceIn(0f, 1f)
        if (steps > 0) f = (f * (steps + 1)).roundToInt() / (steps + 1f)
        return start + f * span
    }
    val ink = if (enabled) c.primary else c.onSurface.copy(alpha = 0.38f)
    var held by remember { androidx.compose.runtime.mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, steps, start, span) {
                if (enabled) detectTapGestures(
                    onPress = {
                        held = true
                        tryAwaitRelease()
                        held = false
                    },
                ) { offset ->
                    currentChange(valueAt(offset.x))
                    currentFinished?.invoke()
                }
            }
            .pointerInput(enabled, steps, start, span) {
                if (enabled) detectHorizontalDragGestures(
                    onDragEnd = { currentFinished?.invoke() },
                    onDragCancel = { currentFinished?.invoke() },
                ) { change, _ ->
                    change.consume()
                    currentChange(valueAt(change.position.x))
                }
            }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(valueRange), valueRange, steps)
                if (enabled) setProgress { target ->
                    currentChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
                    true
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (glass) {
            GlassSliderVisual(fraction = fraction, steps = steps, pressed = held, enabled = enabled, widthPx = widthPx)
            return@Box
        }
        StepBar(
            fraction = fraction,
            modifier = Modifier.fillMaxWidth().height(12.dp),
            color = ink,
            trackColor = c.surfaceContainerHighest,
            dotted = dot,
        )
        val thumbW = if (dot) 24.dp else 14.dp
        Box(
            modifier = Modifier
                .offset { IntOffset(((widthPx - thumbW.toPx()) * fraction).roundToInt(), 0) }
                .size(width = thumbW, height = if (dot) 24.dp else 28.dp)
                .clip(if (dot) CircleShape else shape)
                .background(ink)
                .then(if (dot) Modifier else Modifier.pixelBevel(c.outline)),
        )
    }
}

/** Material's linear progress bar, a block bar in Pixelated, a row of dots in Dot matrix. Null [progress] is indeterminate. */
@Composable
fun AppLinearProgress(
    progress: (() -> Float)? = null,
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.linearColor,
    trackColor: Color = ProgressIndicatorDefaults.linearTrackColor,
) {
    if (isPixelStyle() || isDotStyle()) {
        StepBar(progress?.invoke(), modifier.defaultMinSize(minHeight = 6.dp), color, trackColor, dotted = isDotStyle())
    } else if (progress != null) {
        LinearProgressIndicator(progress = progress, modifier = modifier, color = color, trackColor = trackColor, gapSize = 0.dp, drawStopIndicator = {})
    } else {
        LinearProgressIndicator(modifier = modifier, color = color, trackColor = trackColor)
    }
}

/** Material's wavy bar, or the same block / dot bar as [AppLinearProgress] in Pixelated and Dot matrix. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppLinearWavy(
    progress: (() -> Float)? = null,
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.linearColor,
    trackColor: Color = ProgressIndicatorDefaults.linearTrackColor,
) {
    if (isPixelStyle() || isDotStyle()) {
        StepBar(progress?.invoke(), modifier.height(10.dp), color, trackColor, dotted = isDotStyle())
    } else if (progress != null) {
        LinearWavyProgressIndicator(progress = progress, modifier = modifier, color = color, trackColor = trackColor)
    } else {
        LinearWavyProgressIndicator(modifier = modifier, color = color, trackColor = trackColor)
    }
}

/** Material's circular spinner, or a chasing ring of blocks (Pixelated) / dots (Dot matrix). */
@Composable
fun AppCircularProgress(modifier: Modifier = Modifier, strokeWidth: androidx.compose.ui.unit.Dp = 2.dp) {
    if (isPixelStyle() || isDotStyle()) {
        StepSpinner(modifier, LocalContentColor.current, dotted = isDotStyle())
    } else {
        CircularProgressIndicator(modifier = modifier, strokeWidth = strokeWidth)
    }
}

/** Material's shape-morphing loader, or the same chasing block / dot spinner in Pixelated and Dot matrix. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppLoading(modifier: Modifier = Modifier) {
    if (isPixelStyle() || isDotStyle()) {
        StepSpinner(modifier, MaterialTheme.colorScheme.primary, dotted = isDotStyle())
    } else {
        LoadingIndicator(modifier = modifier)
    }
}

/**
 * A bar made of separate cells. [fraction] null is indeterminate: a short run of cells sweeps along. Cells are squares in Pixelated and
 * round dots ([dotted]) in Dot matrix; a cell is as tall as the bar.
 */
@Composable
internal fun StepBar(fraction: Float?, modifier: Modifier, color: Color, trackColor: Color, dotted: Boolean) {
    val q = LocalQuality.current
    val sweep = if (fraction == null && q.decorativeMotion) {
        val t = rememberInfiniteTransition(label = "stepBar")
        val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "sweep")
        v
    } else {
        0.3f
    }
    Canvas(modifier = modifier) {
        val h = size.height
        val cell = max(h, 1f)
        val gap = if (dotted) cell * 0.5f else cell * 0.34f
        val pitch = cell + gap
        val count = max(1, floor((size.width + gap) / pitch).toInt())
        val used = count * pitch - gap
        val startX = (size.width - used) / 2f
        val filled = if (fraction != null) fraction * count else 0f
        for (i in 0 until count) {
            val on = if (fraction != null) {
                // The cell the bar is part-way through counts as full once more than half of it is covered.
                i < floor(filled).toInt() || (i == floor(filled).toInt() && filled - floor(filled) >= 0.5f)
            } else {
                val d = ((sweep * count) - i + count) % count
                d < 4f
            }
            val x = startX + i * pitch
            val col = if (on) color else trackColor
            if (dotted) {
                drawCircle(color = col, radius = cell / 2f, center = Offset(x + cell / 2f, h / 2f))
            } else {
                drawRect(color = col, topLeft = Offset(x, 0f), size = Size(cell, h))
            }
        }
    }
}

/**
 * Eight cells round a square with a bright head that chases round it, leaving a fading tail. Square in Pixelated, round in Dot matrix.
 * With reduced motion the head stays put.
 */
@Composable
internal fun StepSpinner(modifier: Modifier, color: Color, dotted: Boolean) {
    val q = LocalQuality.current
    val head = if (q.decorativeMotion) {
        val t = rememberInfiniteTransition(label = "stepSpinner")
        val v by t.animateFloat(0f, 8f, infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart), label = "head")
        v
    } else {
        0f
    }
    Canvas(modifier = modifier.defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)) {
        val side = min(size.width, size.height)
        val pitch = side / 3f
        val cell = pitch * 0.72f
        val ox = (size.width - side) / 2f
        val oy = (size.height - side) / 2f
        // Clockwise from the top-left corner.
        val ring = listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1, 2 to 2, 1 to 2, 0 to 2, 0 to 1)
        for ((i, p) in ring.withIndex()) {
            val behind = ((head - i) % 8f + 8f) % 8f
            val alpha = (1f - behind / 5f).coerceIn(0.18f, 1f)
            val cx = ox + p.first * pitch + pitch / 2f
            val cy = oy + p.second * pitch + pitch / 2f
            if (dotted) {
                drawCircle(color = color.copy(alpha = alpha), radius = cell / 2f, center = Offset(cx, cy))
            } else {
                drawRect(color = color.copy(alpha = alpha), topLeft = Offset(cx - cell / 2f, cy - cell / 2f), size = Size(cell, cell))
            }
        }
    }
}

/**
 * A two-thumb slider for a range, in the app's styles: glass beads on a capsule in Liquid Glass, block thumbs in Pixelated, round
 * ones in Dot matrix, Material's own otherwise. A touch moves the thumb nearest to it.
 */
@Composable
fun AppRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val dot = isDotStyle()
    val pixel = isPixelStyle()
    val glass = LocalGlassEnabled.current && !pixel && !dot
    if (!pixel && !dot && !glass) {
        androidx.compose.material3.RangeSlider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
        )
        return
    }
    val c = MaterialTheme.colorScheme
    val low = valueRange.start
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-6f)
    val startF = ((value.start - low) / span).coerceIn(0f, 1f)
    val endF = ((value.endInclusive - low) / span).coerceIn(0f, 1f)
    var widthPx by remember { mutableFloatStateOf(1f) }
    var held by remember { androidx.compose.runtime.mutableStateOf(false) }
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    fun valueAt(x: Float): Float {
        var f = (x / widthPx).coerceIn(0f, 1f)
        if (steps > 0) f = (f * (steps + 1)).roundToInt() / (steps + 1f)
        return low + f * span
    }
    val ink = if (enabled) c.primary else c.onSurface.copy(alpha = 0.38f)
    val shape = PixelCornerShape(2f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, steps, low, span) {
                if (enabled) awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val lo = ((current.start - low) / span) * widthPx
                    val hi = ((current.endInclusive - low) / span) * widthPx
                    val x0 = down.position.x
                    val movingStart = abs(x0 - lo) < abs(x0 - hi) || (abs(x0 - lo) == abs(x0 - hi) && x0 < lo)
                    held = true
                    fun setFrom(x: Float) {
                        val v = valueAt(x)
                        if (movingStart) change(minOf(v, current.endInclusive)..current.endInclusive)
                        else change(current.start..maxOf(v, current.start))
                    }
                    setFrom(x0)
                    do {
                        val event = awaitPointerEvent()
                        val move = event.changes.firstOrNull()
                        if (move != null && move.pressed) {
                            move.consume()
                            setFrom(move.position.x)
                        }
                    } while (event.changes.any { it.pressed })
                    held = false
                    finished?.invoke()
                }
            }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value.start.coerceIn(valueRange), valueRange, steps)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (glass) {
            GlassRangeVisual(startF, endF, steps, held, enabled, widthPx)
            return@Box
        }
        // Block and dot styles: the bar filled to the high thumb, then the part below the low thumb painted back as track.
        StepBar(endF, Modifier.fillMaxWidth().height(12.dp), ink, c.surfaceContainerHighest, dot)
        if (startF > 0f) StepBar(startF, Modifier.fillMaxWidth().height(12.dp), c.surfaceContainerHighest, Color.Transparent, dot)
        val thumbW = if (dot) 24.dp else 14.dp
        for (f in listOf(startF, endF)) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(((widthPx - thumbW.toPx()) * f).roundToInt(), 0) }
                    .size(width = thumbW, height = if (dot) 24.dp else 28.dp)
                    .clip(if (dot) CircleShape else shape)
                    .background(ink)
                    .then(if (dot) Modifier else Modifier.pixelBevel(c.outline)),
            )
        }
    }
}

