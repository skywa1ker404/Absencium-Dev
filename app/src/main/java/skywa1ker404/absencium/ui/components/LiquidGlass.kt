package skywa1ker404.absencium.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import kotlinx.coroutines.launch
import skywa1ker404.absencium.ui.theme.LocalGlassEnabled
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.isRuntimeShaderSupported
import skywa1ker404.absencium.ui.theme.LocalQuality
import kotlin.math.roundToInt

/*
 * The parts of Liquid Glass that are not a panel: a press that swells and catches light, a glass bead for the thumb of a switch and a
 * slider, and the switch and slider themselves. All of it is Compose plus the Backdrop library's lens (Apache-2.0, as in Glass.kt);
 * nothing is drawn with a shadow or a glow.
 */

/**
 * The press of a piece of glass: it swells a little (wider than tall, as a drop of liquid would) with a springy settle, and a soft
 * light follows the finger across it while it is held. Never consumes the touch, so the element's own click still works.
 * [enabled] false (glass off) leaves the element untouched.
 */
@Composable
fun Modifier.liquidPress(shape: Shape, enabled: Boolean = true, light: Boolean = true): Modifier {
    if (!enabled) return this
    val tone = liquidTone()
    val q = LocalQuality.current
    var pressed by remember { mutableStateOf(false) }
    var touch by remember { mutableStateOf(Offset.Unspecified) }
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "liquidPress",
    )
    return this
        .graphicsLayer {
            // About 6 dp wider and 2.5 dp taller, however big the element is, so a card breathes and a button swells.
            val grow = 6.dp.toPx()
            scaleX = 1f + minOf(0.06f, grow / size.width.coerceAtLeast(1f)) * press
            scaleY = 1f + minOf(0.025f, grow * 0.4f / size.height.coerceAtLeast(1f)) * press
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                touch = down.position
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull()
                    if (change != null) {
                        touch = change.position
                        // A drag (a scroll) is not a press: let go of the swell once the finger leaves the touch slop.
                        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) pressed = false
                    }
                } while (event.changes.any { it.pressed })
                pressed = false
            }
        }
        .drawWithContent {
            drawContent()
            val at = touch
            if (light && press > 0.01f && at.isSpecified) {
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    brush = Brush.radialGradient(
                        colors = listOf(tone.copy(alpha = tone.alpha * press), Color.Transparent),
                        center = at,
                        radius = minOf(size.maxDimension * 0.75f, 260.dp.toPx()),
                    ),
                )
            }
        }
}

/**
 * The thumb of a glass switch or slider: a bead of glass that bends the wallpaper behind it (with a hint of colour at the edge) and
 * clears as it is pressed, so the lens shows. Without the lens (Performance mode, below Android 13, or inside a popup) it is a plain
 * light bead.
 */
@Composable
internal fun Modifier.glassBead(shape: Shape, press: Float): Modifier {
    val backdrop = LocalCardBackdrop.current
    val q = LocalQuality.current
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val veil = Color.White.copy(alpha = (if (dark) 0.58f else 0.82f) * (1f - 0.6f * press))
    val rim = Color.White.copy(alpha = if (dark) 0.3f else 0.8f)
    if (backdrop == null || !q.glassLens || shape !is CornerBasedShape || !isRuntimeShaderSupported()) {
        return this.clip(shape).background(Color.White.copy(alpha = if (dark) 0.8f else 0.94f)).border(0.6.dp, rim, shape)
    }
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            lens(refractionHeight = 6.dp.toPx(), refractionAmount = 10.dp.toPx(), chromaticAberration = true)
        },
        highlight = if (q.glassHighlight) ({ Highlight.Plain }) else null,
        shadow = null,
        onDrawSurface = { drawRect(veil) },
    )
}

/** Liquid Glass switch: a capsule that fills with the theme's colour, and a glass bead that grows under the finger and can be dragged. */
@Composable
internal fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = MaterialTheme.colorScheme
    val q = LocalQuality.current
    val position by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "glassSwitch",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "glassSwitchPress",
    )
    val dark = c.surface.luminance() < 0.5f
    val track = lerp(c.onSurface.copy(alpha = 0.16f), c.primary.copy(alpha = 0.8f), position.coerceIn(0f, 1f))
    val current by rememberUpdatedState(checked)
    val change by rememberUpdatedState(onCheckedChange)
    val toggle = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked, enabled = enabled, role = Role.Switch, interactionSource = interaction, indication = null,
            onValueChange = onCheckedChange,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(width = 64.dp, height = 28.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            .then(toggle)
            .pointerInput(enabled) {
                if (enabled) detectHorizontalDragGestures { change0, dx ->
                    // A drag past the middle of the track sets it; the bead then follows the spring.
                    if (dx > 1f && !current) { change0.consume(); change?.invoke(true) }
                    if (dx < -1f && current) { change0.consume(); change?.invoke(false) }
                }
            }
            .clip(CircleShape)
            .background(track)
            .border(0.6.dp, Color.White.copy(alpha = if (dark) 0.14f else 0.5f), CircleShape),
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset((2.dp + 20.dp * position).roundToPx(), 2.dp.roundToPx()) }
                .size(width = 40.dp, height = 24.dp)
                .graphicsLayer {
                    scaleX = 1f + 0.16f * press
                    scaleY = 1f + 0.1f * press
                }
                .glassBead(CircleShape, press),
        )
    }
}

/** The look of a Liquid Glass slider, drawn inside the slider's own box: a capsule track filled to the value, and a glass bead for the thumb. */
@Composable
internal fun GlassSliderVisual(fraction: Float, steps: Int, pressed: Boolean, enabled: Boolean, widthPx: Float) {
    val c = MaterialTheme.colorScheme
    val q = LocalQuality.current
    val dark = c.surface.luminance() < 0.5f
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "glassSliderPress",
    )
    val ink = if (enabled) c.primary else c.onSurface.copy(alpha = 0.38f)
    val f = fraction.coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(CircleShape)
            .background(c.onSurface.copy(alpha = 0.14f))
            .border(0.6.dp, Color.White.copy(alpha = if (dark) 0.14f else 0.5f), CircleShape),
    ) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(ink.copy(alpha = 0.85f)))
        if (steps > 0) {
            Canvas(Modifier.matchParentSizeCompat()) {
                val n = steps + 2
                for (i in 0 until n) drawCircle(c.onSurface.copy(alpha = 0.3f), 1.5.dp.toPx(), Offset(size.width * (i / (n - 1f)), size.height / 2f))
            }
        }
    }
    val thumbW = 36.dp
    Box(
        Modifier
            .offset { IntOffset(((widthPx - thumbW.toPx()) * f).roundToInt(), 0) }
            .size(width = thumbW, height = 24.dp)
            .graphicsLayer {
                scaleX = 1f + 0.18f * press
                scaleY = 1f + 0.12f * press
            }
            .glassBead(CircleShape, press),
    )
}

/** The glass look of a two-thumb range slider: the capsule is filled between the beads. */
@Composable
internal fun GlassRangeVisual(startF: Float, endF: Float, steps: Int, pressed: Boolean, enabled: Boolean, widthPx: Float) {
    val c = MaterialTheme.colorScheme
    val q = LocalQuality.current
    val dark = c.surface.luminance() < 0.5f
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "glassRangePress",
    )
    val ink = if (enabled) c.primary else c.onSurface.copy(alpha = 0.38f)
    val a = startF.coerceIn(0f, 1f)
    val b = endF.coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(CircleShape)
            .background(c.onSurface.copy(alpha = 0.14f))
            .border(0.6.dp, Color.White.copy(alpha = if (dark) 0.14f else 0.5f), CircleShape),
    ) {
        Box(
            Modifier
                .offset { IntOffset((widthPx * a).roundToInt(), 0) }
                .width(with(androidx.compose.ui.platform.LocalDensity.current) { (widthPx * (b - a)).toDp() })
                .fillMaxHeight()
                .background(ink.copy(alpha = 0.85f)),
        )
        if (steps > 0) {
            Canvas(Modifier.matchParentSizeCompat()) {
                val n = steps + 2
                for (i in 0 until n) drawCircle(c.onSurface.copy(alpha = 0.3f), 1.5.dp.toPx(), Offset(size.width * (i / (n - 1f)), size.height / 2f))
            }
        }
    }
    val thumbW = 36.dp
    for (f in listOf(a, b)) {
        Box(
            Modifier
                .offset { IntOffset(((widthPx - thumbW.toPx()) * f).roundToInt(), 0) }
                .size(width = thumbW, height = 24.dp)
                .graphicsLayer {
                    scaleX = 1f + 0.18f * press
                    scaleY = 1f + 0.12f * press
                }
                .glassBead(CircleShape, press),
        )
    }
}

private fun Modifier.matchParentSizeCompat(): Modifier = this.fillMaxWidth().fillMaxHeight()

/** The colour of the light that follows a finger on glass: white on dark themes, a soft wash of the theme colour on light ones. */
@Composable
internal fun liquidTone(): Color {
    val c = MaterialTheme.colorScheme
    return if (c.surface.luminance() < 0.5f) Color.White.copy(alpha = 0.2f) else c.primary.copy(alpha = 0.14f)
}

/**
 * Liquid Glass's answer to a tap, for everything that is tappable (it replaces the ripple while the theme is on): a soft light that
 * blooms under the finger and drains away when it lifts. [tone] is the light's colour and strength.
 */
class LiquidIndication(private val tone: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = LiquidIndicationNode(interactionSource, tone)
    override fun equals(other: Any?): Boolean = other is LiquidIndication && other.tone == tone
    override fun hashCode(): Int = tone.hashCode()
}

private class LiquidIndicationNode(private val source: InteractionSource, private val tone: Color) : Modifier.Node(), DrawModifierNode {
    private val level = Animatable(0f)
    private var at = Offset.Unspecified

    override fun onAttach() {
        coroutineScope.launch {
            val scope = this
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        at = interaction.pressPosition
                        scope.launch { level.animateTo(1f, androidx.compose.animation.core.spring(0.7f, Spring.StiffnessMedium)) }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel ->
                        scope.launch { level.animateTo(0f, androidx.compose.animation.core.spring(1f, Spring.StiffnessLow)) }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val v = level.value
        if (v > 0.01f && at.isSpecified) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(tone.copy(alpha = tone.alpha * v), Color.Transparent),
                    center = at,
                    radius = minOf(size.maxDimension * 0.8f, 260.dp.toPx()),
                ),
            )
        }
    }
}

/** Puts [LiquidIndication] in place of the ripple for [content] while Liquid Glass is on. Wrap what sits inside any `MaterialTheme`, which sets the ripple again. */
@Composable
fun LiquidIndicationHost(content: @Composable () -> Unit) {
    if (LocalGlassEnabled.current) {
        val tone = liquidTone()
        val indication: Indication = remember(tone) { LiquidIndication(tone) }
        CompositionLocalProvider(LocalIndication provides indication, content = content)
    } else {
        content()
    }
}
