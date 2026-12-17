package skywa1ker404.absencium.ui.main

import skywa1ker404.absencium.ui.theme.LocalQuality
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import skywa1ker404.absencium.ui.theme.CircleShape
import skywa1ker404.absencium.ui.theme.pillShape
import skywa1ker404.absencium.ui.theme.pillBackground
import androidx.compose.material3.Button
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import skywa1ker404.absencium.ui.components.floatingGlass
import skywa1ker404.absencium.ui.components.glassPuck
import skywa1ker404.absencium.ui.components.liquidPress
import skywa1ker404.absencium.ui.icons.AppIcons
import com.kyant.backdrop.backdrops.LayerBackdrop

class MainTab(val label: String, val icon: ImageVector)

private val PillHeight = 64.dp
private val ItemHeight = 48.dp
private val PillPadding = 8.dp

/** Width of every tab slot. The selected tab gets extra room for its label on top of this. */
private val ItemBase = 52.dp
private val LabelGap = 6.dp
private val LabelPadding = 16.dp

/** How much of tab [index] is "open" (shows its label) when the highlight is at [position]. */
private fun openWeight(index: Int, position: Float): Float = (1f - abs(position - index)).coerceAtLeast(0f)

/**
 * The floating navigation pill. Only the highlighted tab shows its label; the highlight springs to
 * the selected tab and can be dragged across the tabs. While dragging, the page switches as soon
 * as the highlight is over another tab, before the finger lifts. While [compact] the pill shrinks
 * to icons only.
 */
@Composable
fun BottomPill(
    tabs: List<MainTab>,
    selectedIndex: Int,
    compact: () -> Boolean,
    backdrop: LayerBackdrop?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val barStyle = skywa1ker404.absencium.ui.theme.LocalBottomBar.current
    if (barStyle.anchored) {
        AnchoredBar(tabs, selectedIndex, barStyle.labels, backdrop, onSelect, modifier, hidden = compact())
        return
    }
    val q = LocalQuality.current
    val colors = MaterialTheme.colorScheme
    val isDarkSurface = colors.surface.luminance() < 0.5f
    // Read here, not in the caller, so collapsing the pill only redraws the pill and not the whole screen.
    val isCompact = compact()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val glass = backdrop != null
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge
    val lastIndex = tabs.lastIndex

    val basePx = with(density) { ItemBase.toPx() }
    val paddingPx = with(density) { PillPadding.toPx() }
    val labelExtraPx = with(density) { (LabelGap + LabelPadding).toPx() }
    // How much wider each tab gets when it is the selected one (room for its label).
    val extraPx = remember(tabs, labelStyle, density) {
        tabs.map { textMeasurer.measure(it.label, labelStyle).size.width + labelExtraPx }
    }
    val openFactor by animateFloatAsState(
        targetValue = if (isCompact) 0f else 1f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "pillOpen",
    )
    val open = openFactor.coerceIn(0f, 1f)

    // The highlight's position in tab units (1.5 is halfway between tab 1 and tab 2). It springs to
    // the selected tab, and follows the finger while it is being dragged.
    val indicator = remember { Animatable(selectedIndex.toFloat()) }
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(selectedIndex) {
        if (dragPosition == null) {
            indicator.animateTo(
                selectedIndex.toFloat(),
                q.spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
            )
        }
    }
    val position = (dragPosition ?: indicator.value).coerceIn(0f, lastIndex.toFloat())
    // The highlight swells a little while it is held and dragged.
    val zoom by animateFloatAsState(
        targetValue = if (dragPosition != null) 1.22f else 1f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pillZoom",
    )

    // Geometry of the pill for a highlight position, in pixels. Slot widths follow the position, so
    // the label room travels with the highlight.
    fun slotWidth(index: Int, p: Float) = basePx + extraPx[index] * openWeight(index, p) * open
    fun slotLeft(index: Int, p: Float): Float {
        var left = paddingPx
        for (i in 0 until index) left += slotWidth(i, p)
        return left
    }
    fun indicatorLeft(p: Float): Float {
        val k = p.toInt().coerceIn(0, lastIndex)
        val k2 = (k + 1).coerceAtMost(lastIndex)
        val f = if (k == k2) 0f else (p - k).coerceIn(0f, 1f)
        return slotLeft(k, p) + (slotLeft(k2, p) - slotLeft(k, p)) * f
    }
    fun indicatorWidth(p: Float): Float {
        val k = p.toInt().coerceIn(0, lastIndex)
        val k2 = (k + 1).coerceAtMost(lastIndex)
        val f = if (k == k2) 0f else (p - k).coerceIn(0f, 1f)
        return basePx + (extraPx[k] * (1f - f) + extraPx[k2] * f) * open
    }
    fun indicatorCenter(p: Float) = indicatorLeft(p) + indicatorWidth(p) / 2f
    val totalWidthPx = paddingPx * 2 + (0 until tabs.size).sumOf { slotWidth(it, position).toDouble() }.toFloat()

    val currentGeometryOpen by rememberUpdatedState(open)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentExtras by rememberUpdatedState(extraPx)

    // Not clipped, so the swollen highlight can reach past the edge of the pill.
    Box(modifier = modifier.width(with(density) { totalWidthPx.toDp() }).height(PillHeight)) {
        Box(modifier = Modifier.matchParentSize().floatingGlass(backdrop, pillShape()))
        Box(
            modifier = Modifier
                .offset { IntOffset(indicatorLeft(position).roundToInt(), ((PillHeight - ItemHeight) / 2).roundToPx()) }
                .width(with(density) { indicatorWidth(position).toDp() })
                .height(ItemHeight)
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                }
                // Glass: a clear lens bead (Quality mode) or a faint puck (Performance mode), never a colour.
                // Every other theme: a tonal puck with no outline.
                .then(
                    if (glass) {
                        Modifier.glassPuck(backdrop, pillShape(), isDarkSurface)
                    } else {
                        Modifier.pillBackground(colors.secondaryContainer)
                    },
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .pointerInput(tabs.size, basePx, paddingPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val extras = currentExtras
                        val openNow = currentGeometryOpen
                        fun weight(i: Int, p: Float) = (1f - abs(p - i)).coerceAtLeast(0f)
                        fun leftAt(p: Float): Float {
                            val k = p.toInt().coerceIn(0, lastIndex)
                            val k2 = (k + 1).coerceAtMost(lastIndex)
                            val f = if (k == k2) 0f else (p - k).coerceIn(0f, 1f)
                            fun slotLeftAt(index: Int): Float {
                                var l = paddingPx
                                for (i in 0 until index) l += basePx + extras[i] * weight(i, p) * openNow
                                return l
                            }
                            return slotLeftAt(k) + (slotLeftAt(k2) - slotLeftAt(k)) * f
                        }
                        fun widthAt(p: Float): Float {
                            val k = p.toInt().coerceIn(0, lastIndex)
                            val k2 = (k + 1).coerceAtMost(lastIndex)
                            val f = if (k == k2) 0f else (p - k).coerceIn(0f, 1f)
                            return basePx + (extras[k] * (1f - f) + extras[k2] * f) * openNow
                        }
                        fun centerAt(p: Float) = leftAt(p) + widthAt(p) / 2f

                        val start = dragPosition ?: indicator.value
                        val center = centerAt(start)
                        // Only a touch that starts on the highlight drags it; other touches are plain taps.
                        if (abs(down.position.x - center) > widthAt(start) / 2f) return@awaitEachGesture

                        // The pill is centred on screen and changes width as the highlight moves, so its left edge moves
                        // under the finger. Measuring from the left edge made the highlight and the pill chase each other
                        // at the last tab (the shaking). Everything here is measured from the pill's centre, which stays
                        // put, and the finger's offset from it is compared with the highlight's offset from it.
                        fun totalAt(p: Float): Float {
                            var t = paddingPx * 2
                            for (i in 0..lastIndex) t += basePx + extras[i] * weight(i, p) * openNow
                            return t
                        }
                        fun offsetAt(p: Float) = centerAt(p) - totalAt(p) / 2f
                        // The pill's width in the frame the finger position belongs to (its end padding is outside this row).
                        fun fingerOffset(x: Float) = x - (size.width + paddingPx) / 2f
                        val grab = fingerOffset(down.position.x) - offsetAt(start)

                        // Where the highlight rests on each tab, measured from the centre. The highlight's own offset does not
                        // rise steadily between tabs (the pill narrows around its centre as the last tab opens, which pushes
                        // the highlight back a few pixels near the end), so matching the finger against it exactly could
                        // not settle. The finger is placed between the resting spots instead, which only ever rises.
                        val rests = FloatArray(lastIndex + 1) { offsetAt(it.toFloat()) }
                        fun positionAt(x: Float): Float {
                            val wanted = fingerOffset(x) - grab
                            if (wanted <= rests[0]) return 0f
                            if (wanted >= rests[lastIndex]) return lastIndex.toFloat()
                            var k = 0
                            while (k < lastIndex - 1 && wanted >= rests[k + 1]) k++
                            val span = (rests[k + 1] - rests[k]).coerceAtLeast(1f)
                            return (k + (wanted - rests[k]) / span).coerceIn(0f, lastIndex.toFloat())
                        }

                        var lastCommitted = currentSelected
                        fun update(x: Float) {
                            val p = positionAt(x)
                            dragPosition = p
                            // The page follows the highlight right away, before the finger lifts.
                            val over = p.roundToInt().coerceIn(0, lastIndex)
                            if (over != lastCommitted) {
                                lastCommitted = over
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnSelect(over)
                            }
                        }

                        val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                            change.consume()
                        } ?: return@awaitEachGesture
                        update(slop.position.x)
                        horizontalDrag(slop.id) { change ->
                            change.consume()
                            update(change.position.x)
                        }
                        val releasedAt = dragPosition ?: start
                        val target = releasedAt.roundToInt().coerceIn(0, lastIndex)
                        scope.launch {
                            // Hand the finger's position to the spring so the highlight settles smoothly.
                            indicator.snapTo(releasedAt)
                            dragPosition = null
                            indicator.animateTo(
                                target.toFloat(),
                                q.spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
                            )
                        }
                        if (target != lastCommitted) currentOnSelect(target)
                    }
                }
                .padding(start = PillPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val weight = openWeight(index, position) * open
                PillTab(
                    tab = tab,
                    weight = weight,
                    labelWidth = with(density) { (extraPx[index] - labelExtraPx).toDp() },
                    glass = glass,
                    onClick = { onSelect(index) },
                    modifier = Modifier
                        .width(with(density) { slotWidth(index, position).toDp() })
                        .height(ItemHeight),
                )
            }
        }
    }
}

/** One tab: its icon always, and its label growing in as the highlight arrives ([weight] 0 to 1). */
@Composable
private fun PillTab(
    tab: MainTab,
    weight: Float,
    labelWidth: androidx.compose.ui.unit.Dp,
    glass: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val q = LocalQuality.current
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tabPress",
    )
    val selectedColor = if (glass) colors.onSurface else colors.onSecondaryContainer
    val tint = androidx.compose.ui.graphics.lerp(colors.onSurfaceVariant, selectedColor, weight.coerceIn(0f, 1f))
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(pillShape())
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .semantics { contentDescription = tab.label },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Box(
            modifier = Modifier
                .width(((labelWidth + LabelGap) * weight.coerceIn(0f, 1f)).coerceAtLeast(0.dp))
                .clipToBounds(),
        ) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelLarge,
                color = tint,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .padding(start = LabelGap)
                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                    .alpha(weight.coerceIn(0f, 1f)),
            )
        }
    }
}

/** Height of the anchored bar above the system navigation bar. */
private val AnchoredHeightLabels = 72.dp
private val AnchoredHeightIcons = 60.dp

/**
 * How much room the bottom bar takes above the system navigation bar: the floating pill sits 16dp up and is 64dp tall; the
 * anchored bar is flush with the edge. Buttons that float above the bar add their own gap to this.
 */
@Composable
fun bottomBarReserve(): androidx.compose.ui.unit.Dp {
    val bar = skywa1ker404.absencium.ui.theme.LocalBottomBar.current
    return if (!bar.anchored) 16.dp + PillHeight else if (bar.labels) AnchoredHeightLabels else AnchoredHeightIcons
}

/** The gap between the screen's bottom edge and the bar itself: the floating pill hovers 16dp up, the anchored bar has none. */
@Composable
fun bottomBarGap(): androidx.compose.ui.unit.Dp =
    if (skywa1ker404.absencium.ui.theme.LocalBottomBar.current.anchored) 0.dp else 16.dp

/**
 * The anchored navigation bar: full width, fixed to the bottom edge, one equal slot per tab. The selected tab gets a springy tonal
 * highlight behind its icon; [showLabels] puts a label under every icon. It does not shrink while scrolling.
 */
@Composable
private fun AnchoredBar(
    tabs: List<MainTab>,
    selectedIndex: Int,
    showLabels: Boolean,
    backdrop: LayerBackdrop?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hidden: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val pixel = skywa1ker404.absencium.ui.theme.LocalAppStyle.current == skywa1ker404.absencium.data.settings.AppStyle.PIXELATED
    val glass = backdrop != null
    val edge = colors.outline
    // Scrolling down slides the bar off the bottom edge; scrolling up brings it back (the same distances as the floating pill).
    val away by animateFloatAsState(
        targetValue = if (hidden) 1f else 0f,
        animationSpec = LocalQuality.current.spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "anchoredAway",
    )
    Box(
        modifier = modifier
            .graphicsLayer { translationY = size.height * away }
            .fillMaxWidth()
            .floatingGlass(backdrop, androidx.compose.ui.graphics.RectangleShape, bordered = false, lens = false)
            .then(
                if (pixel) Modifier.drawBehind { drawRect(edge, size = androidx.compose.ui.geometry.Size(size.width, 2.dp.toPx())) } else Modifier,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(if (showLabels) AnchoredHeightLabels else AnchoredHeightIcons),
        ) {
            tabs.forEachIndexed { index, tab ->
                AnchoredTab(
                    tab = tab,
                    selected = index == selectedIndex,
                    showLabel = showLabels,
                    glass = glass,
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AnchoredTab(
    tab: MainTab,
    selected: Boolean,
    showLabel: Boolean,
    glass: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val q = LocalQuality.current
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "anchoredPress",
    )
    val highlightWidth by animateDpAsState(
        targetValue = if (selected) 60.dp else 34.dp,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "anchoredWidth",
    )
    val highlight by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) (if (glass) colors.onSurface.copy(alpha = 0.14f) else colors.secondaryContainer) else Color.Transparent,
        animationSpec = q.spring(),
        label = "anchoredHighlight",
    )
    val tint = if (selected) (if (glass) colors.onSurface else colors.onSecondaryContainer) else colors.onSurfaceVariant
    Column(
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = null, role = androidx.compose.ui.semantics.Role.Tab, onClick = onClick)
            .semantics { contentDescription = tab.label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.width(highlightWidth).height(32.dp).pillBackground(highlight),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        if (showLabel) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp),
            )
        }
    }
}

/**
 * The contextual action button above the bar (New entry, Add subject...). An extended button: icon and label together, and just the
 * icon while [expanded] is false, which the screens set while their list scrolls down. The label grows and shrinks with a spring.
 */
@Composable
fun ShellFab(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop? = null,
    expanded: Boolean = true,
) {
    val q = LocalQuality.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "fabPress",
    )
    val labelIn = androidx.compose.animation.expandHorizontally(
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
    ) + androidx.compose.animation.fadeIn()
    val labelOut = androidx.compose.animation.shrinkHorizontally(
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
    ) + androidx.compose.animation.fadeOut()
    if (backdrop != null) {
        // Glass mode: a plain glass pill with no colour of its own.
        Row(
            modifier = modifier
                .liquidPress(pillShape(), light = false)
                .floatingGlass(backdrop, pillShape())
                .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = if (expanded) null else label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
            androidx.compose.animation.AnimatedVisibility(visible = expanded, enter = labelIn, exit = labelOut) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 8.dp, end = 4.dp),
                )
            }
        }
        return
    }
    Button(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = pillShape(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp, focusedElevation = 0.dp, hoveredElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        interactionSource = interaction,
    ) {
        Icon(imageVector = icon, contentDescription = if (expanded) null else label, modifier = Modifier.size(20.dp))
        androidx.compose.animation.AnimatedVisibility(visible = expanded, enter = labelIn, exit = labelOut) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 8.dp, end = 4.dp),
            )
        }
    }
}

/** One shortcut in the "+" menu. */
class FabAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/**
 * The "+" button. Tapping it fans out a stack of pill shortcuts above it (the first one is the main action
 * of the tab) and the plus turns into a cross. Tonal in the normal themes, plain glass in Liquid Glass.
 */
@Composable
fun ShellFabMenu(
    expanded: Boolean,
    onToggle: () -> Unit,
    actions: List<FabAction>,
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop? = null,
) {
    val q = LocalQuality.current
    val colors = MaterialTheme.colorScheme
    val progress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "fabMenu",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "fabMenuPress",
    )
    Column(modifier = modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (progress > 0.01f || expanded) {
            // The first action is nearest the button, so it fans out first.
            actions.asReversed().forEachIndexed { reversedIndex, action ->
                val index = actions.lastIndex - reversedIndex
                val t = ((progress * (actions.size + 1) - index) / 1f).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = t
                            translationY = (1f - t) * 28.dp.toPx()
                            scaleX = 0.85f + 0.15f * t
                            scaleY = 0.85f + 0.15f * t
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)
                        }
                        .then(
                            if (backdrop != null) {
                                Modifier.liquidPress(pillShape(), light = false).floatingGlass(backdrop, pillShape())
                            } else {
                                Modifier.pillBackground(colors.primaryContainer)
                            },
                        )
                        .clickable(enabled = expanded) { action.onClick() }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val tint = if (backdrop != null) colors.onSurface else colors.onPrimaryContainer
                    Icon(action.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = tint,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    scaleX = press
                    scaleY = press
                }
                .then(
                    if (backdrop != null) {
                        Modifier.floatingGlass(backdrop, pillShape())
                    } else {
                        Modifier.pillBackground(colors.primary)
                    },
                )
                .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onToggle)
                .semantics { contentDescription = if (expanded) "Close menu" else "Open quick actions" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Add,
                contentDescription = null,
                tint = if (backdrop != null) colors.onSurface else colors.onPrimary,
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer { rotationZ = 45f * progress },
            )
        }
    }
}

/** The round floating search button that sits above the navigation pill. */
@Composable
fun ShellSearchButton(
    backdrop: LayerBackdrop?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector = AppIcons.Search,
    description: String = "Search",
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
) {
    val q = LocalQuality.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "searchPress",
    )
    Box(
        modifier = modifier
            .size(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .floatingGlass(backdrop, shape)
            .clip(shape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** The top bar: the app name on the left and the profile avatar (initials) on the right. */
@Composable
fun ShellTopBar(displayName: String, avatar: String, onProfile: () -> Unit, onStudyTools: () -> Unit, modifier: Modifier = Modifier) {
    val q = LocalQuality.current
    val colors = MaterialTheme.colorScheme
    // Content scrolls under this bar: a fade of the page colour keeps the wordmark readable (not on glass, which shows what is behind).
    val scrim = if (skywa1ker404.absencium.ui.theme.LocalAppStyle.current == skywa1ker404.absencium.data.settings.AppStyle.LIQUID_GLASS) Modifier else Modifier.background(
        androidx.compose.ui.graphics.Brush.verticalGradient(0f to colors.background, 0.8f to colors.background, 1f to androidx.compose.ui.graphics.Color.Transparent),
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(scrim)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AbsenciumWordmark(color = colors.primary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val toolsInteraction = remember { MutableInteractionSource() }
        val toolsPressed by toolsInteraction.collectIsPressedAsState()
        val toolsScale by animateFloatAsState(
            targetValue = if (toolsPressed) 0.9f else 1f,
            animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "toolsPress",
        )
        Box(
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer {
                    scaleX = toolsScale
                    scaleY = toolsScale
                }
                .pillBackground(colors.secondaryContainer)
                .clickable(interactionSource = toolsInteraction, indication = LocalIndication.current, onClick = onStudyTools)
                .semantics { contentDescription = "Study Tools" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(AppIcons.School, contentDescription = null, tint = colors.onSecondaryContainer)
        }
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.9f else 1f,
            animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "avatarPress",
        )
        Box(
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .pillBackground(colors.primaryContainer)
                .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onProfile)
                .semantics { contentDescription = "Profile" },
            contentAlignment = Alignment.Center,
        ) {
            skywa1ker404.absencium.ui.profile.AvatarPicture(fileName = avatar, initials = displayName, size = 44)
        }
        }
    }
}

/** Up to two initials from a name, or null when no name is set. */
fun initialsOf(name: String): String? {
    val parts = name.trim().split(" ").filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> null
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

/**
 * Fades a floating control out and slides it off the right edge while the content scrolls down.
 * [hidden] is read inside this composable, so a change redraws only this control.
 */
@Composable
fun SlideAway(hidden: () -> Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val q = LocalQuality.current
    val isHidden = hidden()
    // With the anchored bar the buttons stay and drop down with it; with the floating pill they slide off to the right.
    val anchored = skywa1ker404.absencium.ui.theme.LocalBottomBar.current.anchored
    val drop = bottomBarReserve()
    val offsetY by animateDpAsState(
        targetValue = if (isHidden && anchored) drop else 0.dp,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "slideDrop",
    )
    val offsetX by animateDpAsState(
        targetValue = if (isHidden && !anchored) 120.dp else 0.dp,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "slideAway",
    )
    // Slide only, no fade: a fading control is drawn into an off-screen layer, and the glass behind the button (a blur over
    // the page) then showed up as a pale square around it until the fade ended. The control leaves the screen anyway.
    Box(
        modifier = modifier.graphicsLayer { translationX = offsetX.toPx(); translationY = offsetY.toPx() },
    ) { content() }
}

val ScrimColor = Color(0x99000000)

/**
 * "Absencium" with the app icon's own A as its first letter, at the size of a normal capital A. The A springs into place
 * when the header first appears (after the intro, that is the moment the icon's A becomes the header's A).
 */
@Composable
fun AbsenciumWordmark(color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    val q = LocalQuality.current
    val appStyle = skywa1ker404.absencium.ui.theme.LocalAppStyle.current
    val dotted = me.rerere.rikkahub.ui.components.dots.LocalDotIcons.current
    val pixel = appStyle == skywa1ker404.absencium.data.settings.AppStyle.PIXELATED
    // The special A and the rest of the name both follow the style: dots in Dot matrix, square pixels in Pixelated.
    val style = MaterialTheme.typography.headlineSmall.copy(
        fontFamily = when {
            dotted -> skywa1ker404.absencium.ui.theme.DotFamily
            pixel -> skywa1ker404.absencium.ui.theme.PixelFamily
            else -> skywa1ker404.absencium.ui.theme.OutfitFamily
        },
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        letterSpacing = if (dotted || pixel) 0.sp else 0.4.sp,
    )
    val logo = androidx.compose.ui.res.painterResource(skywa1ker404.absencium.R.drawable.ic_logo_a)
    val mark = if (dotted || pixel) me.rerere.rikkahub.ui.components.dots.rememberMosaicPainter("absencium_logo_a", logo, square = pixel) else logo
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    Row(modifier = modifier.semantics { contentDescription = "Absencium" }, verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.Image(
            painter = mark,
            contentDescription = null,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(color),
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                },
        )
        Text(text = "bsencium", style = style, color = color, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}


/**
 * Scroll direction for the floating bottom controls of a screen: scrolling down shrinks the pill to icons and slides the button
 * away, scrolling back up brings them back. Put [connection] on the screen (nestedScroll) and read [compact] only inside the
 * controls, so scrolling never recomposes the whole screen. The main screen uses the same distances.
 */
class PillScroll {
    val compact = androidx.compose.runtime.mutableStateOf(false)
    private var travelled = 0f

    val connection = object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                override fun onPostScroll(
            consumed: androidx.compose.ui.geometry.Offset,
            available: androidx.compose.ui.geometry.Offset,
            source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
        ): androidx.compose.ui.geometry.Offset {
            // A finger drag counts even on a page too short to scroll (an empty folder), so the bar still shrinks and grows back.
            val dy = if (consumed.y != 0f) consumed.y
            else if (source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) available.y
            else 0f
            if (dy == 0f) return androidx.compose.ui.geometry.Offset.Zero
            if (travelled * dy < 0f) travelled = 0f
            travelled += dy
            if (travelled < -72f && !compact.value) compact.value = true else if (travelled > 36f && compact.value) compact.value = false
            return androidx.compose.ui.geometry.Offset.Zero
        }
    }
}

@Composable
fun rememberPillScroll(): PillScroll = androidx.compose.runtime.remember { PillScroll() }
