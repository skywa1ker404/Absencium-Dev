package skywa1ker404.absencium.ui.components

import skywa1ker404.absencium.ui.theme.pillShape
import skywa1ker404.absencium.ui.theme.pillBackground
import skywa1ker404.absencium.ui.theme.LocalQuality
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import skywa1ker404.absencium.ui.theme.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import skywa1ker404.absencium.data.settings.AppStyle
import skywa1ker404.absencium.ui.theme.LocalAppStyle
import skywa1ker404.absencium.ui.theme.PixelCornerShape
import skywa1ker404.absencium.ui.theme.pixelBevel
import skywa1ker404.absencium.ui.theme.pixelOr
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.theme.LocalGlassEnabled
import skywa1ker404.absencium.ui.theme.LocalBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt

/**
 * The standard content card: a rounded tonal surface (low layer, higher layer when [highlighted]
 * or pressed). It squashes slightly while pressed and springs when its content changes size.
 * Glass is used only on floating elements (top bar, floating bars), never on content,
 * so text on cards always has solid contrast.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    highlighted: Boolean = false,
    /** A tinted tile colour (for example a theme container). Defaults to the plain card surface. */
    container: Color? = null,
    /** A long press, for selecting the card. A card with only this still shows the press animation. */
    onLongClick: (() -> Unit)? = null,
    /** Another outline, for two cards that are joined (the corners where they meet are small). */
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.large,
    content: @Composable ColumnScope.() -> Unit,
) {
    val q = LocalQuality.current
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "cardPress",
    )
    // A tile with its own colour keeps more of it under Liquid Glass, so its text stays readable over a bright part of the wallpaper.
    val tintedTile = container != null
    val container by animateColorAsState(
        targetValue = when {
            // A chosen card is tinted toward the theme's accent container instead of being outlined.
            container != null -> container
            highlighted -> androidx.compose.ui.graphics.lerp(colors.surfaceContainerHigh, colors.primaryContainer, 0.55f)
            pressed -> colors.surfaceContainerHigh
            else -> colors.surfaceContainerLow
        },
        animationSpec = q.spring(),
        label = "cardColor",
    )
    val clickModifier = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick,
        )
    } else {
        Modifier
    }
    val cardBackdrop = LocalCardBackdrop.current
    val pixelStyle = LocalAppStyle.current == AppStyle.PIXELATED
    val dotStyle = LocalAppStyle.current == AppStyle.DOT_MATRIX
    // Pixelated: every card is the stair-step rectangle, whatever outline the screen asked for.
    val cardShape = pixelOr(shape, 2f)
    val glassCard = LocalGlassEnabled.current && !pixelStyle && !dotStyle
    Surface(
        modifier = modifier
            // Liquid Glass: a tappable card swells a little (and the light follows the finger) instead of shrinking.
            .liquidPress(cardShape, glassCard && (onClick != null || onLongClick != null), light = false)
            .graphicsLayer {
                val s = if (glassCard) 1f else scale
                scaleX = s
                scaleY = s
            }
            .animateContentSize(animationSpec = q.spring(dampingRatio = Spring.DampingRatioLowBouncy))
            .then(if (pixelStyle) Modifier.pixelBevel(colors.outline) else Modifier)
            // Dot matrix: a thin line round every card, so cards stay apart from the page and from each other in the dark.
            .then(if (dotStyle) Modifier.border(1.dp, colors.outlineVariant, cardShape) else Modifier)
            // Liquid Glass: the card is a pane of glass over the wallpaper, tinted with its own tonal colour.
            .then(
                when {
                    cardBackdrop != null -> Modifier.glassSurface(cardBackdrop, cardShape, container, if (tintedTile) 0.82f else 0.42f)
                    // In a frosted popup the card is a see-through tinted pane, so the popup's glass shows through it.
                    LocalFrostedPopup.current -> Modifier.flatPane(cardShape, container, 0.4f)
                    else -> Modifier
                },
            ),
        shape = cardShape,
        color = if (cardBackdrop != null || LocalFrostedPopup.current) Color.Transparent else container,
    ) {
        HostAnimatesSize {
            Column(modifier = Modifier.then(clickModifier).padding(20.dp), content = content)
        }
    }
}

/**
 * A themed screen: a top bar, a scrolling column of content and an optional floating [bottomBar].
 * The content scrolls underneath the bars. With the Liquid Glass engine the bars are frosted
 * glass that blur the content passing behind them. With [scrollable] false the content is not put in a scroll, for
 * screens whose content is a lazy list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffold(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
    scrollable: Boolean = true,
    /** Replaces the standard title bar (the note editor draws its own, with different buttons in edit and preview). */
    customTopBar: (@Composable () -> Unit)? = null,
    /** Popups of the screen. They sit above the page inside its glass layer, so with Liquid Glass they blur the page like the pill. */
    overlay: @Composable () -> Unit = {},
    /** Replaces the plain title text (the folder screen turns its title into a menu button). */
    titleContent: (@Composable () -> Unit)? = null,
    /** True when the content scrolls behind floating bottom controls: it then runs to the very bottom, under the navigation bar. */
    edgeToEdgeBottom: Boolean = false,
    /** The page's scroll position, when the screen needs to read or guard it (the note editor). */
    scrollState: androidx.compose.foundation.ScrollState? = null,
    /**
     * The content runs under the top and bottom bars instead of stopping at them (a chat that scrolls behind its input box). It then
     * reads the room the bars take from [LocalScaffoldPadding] and keeps that clear at its own ends.
     */
    contentUnderBars: Boolean = false,
    /** A big centred title that scrolls away and hands over to the bar title, as on the chat's settings pages. */
    largeTitle: Boolean = false,
    /** Buttons at the right end of the title bar (the 3-dot menu). */
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val ownScroll = rememberScrollState()
    val pageScroll = scrollState ?: ownScroll
    val glass = LocalGlassEnabled.current
    val backdrop = if (glass) rememberLayerBackdrop() else null
    val colors = MaterialTheme.colorScheme

    CompositionLocalProvider(LocalBackdrop provides backdrop) {
      Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = modifier,
            containerColor = colors.background,
            topBar = {
                if (customTopBar != null) customTopBar() else Box {
                  Box(Modifier.matchParentSize().pageHeaderGlass(colors.background))
                  TopAppBar(
                    title = {
                        if (titleContent != null) titleContent() else {
                            val handOver = with(androidx.compose.ui.platform.LocalDensity.current) { 110.dp.toPx() }
                            Text(
                                title,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = if (largeTitle) Modifier.graphicsLayer {
                                    alpha = ((pageScroll.value - handOver * 0.6f) / (handOver * 0.4f)).coerceIn(0f, 1f)
                                } else Modifier,
                            )
                        }
                    },
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.semantics { contentDescription = "Back" },
                            ) {
                                Icon(AppIcons.ArrowBack, contentDescription = null)
                            }
                        }
                    },
                    actions = actions,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    // A fade of the page colour that is solid behind the title and only dissolves at its lower edge, so scrolling content
                    // never shows through the title text and still does not meet a hard edge. The same fade as the Home, Calendar and Vault header.
                  )
                }
            },
            bottomBar = bottomBar,
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(colors.background),
            ) {
                GlassStage(modifier = Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalScaffoldPadding provides padding) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            // [scrollable] false: the content scrolls itself (a lazy list), so it must not sit in a scroll.
                            .then(if (scrollable) Modifier.verticalScroll(pageScroll) else Modifier)
                            .then(
                                if (contentUnderBars) {
                                    Modifier.padding(horizontal = 16.dp)
                                } else {
                                    Modifier
                                        .padding(if (edgeToEdgeBottom) PaddingValues(top = padding.calculateTopPadding()) else padding)
                                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (edgeToEdgeBottom) 0.dp else 8.dp)
                                },
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = {
                            if (largeTitle) {
                                val fadeOut = with(androidx.compose.ui.platform.LocalDensity.current) { 150.dp.toPx() }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .graphicsLayer {
                                            alpha = (1f - pageScroll.value / fadeOut).coerceIn(0f, 1f)
                                            translationY = pageScroll.value * 0.3f
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                            fontSize = 32.sp,
                                            lineHeight = 38.sp,
                                        ),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                            content()
                        },
                    )
                    }
                }
            }
        }
        overlay()
      }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 14.dp, start = 4.dp),
    )
}

/** A selectable card with a radio button. A disabled option is greyed out and explains why. */
@Composable
fun OptionCard(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    AppCard(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f),
        onClick = if (enabled) onClick else null,
        highlighted = selected,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RadioButton(selected = selected, onClick = null, enabled = enabled)
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** A card with a title, an optional description and a pill switch. Tapping anywhere on the card toggles it. */
@Composable
fun SwitchCard(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    AppCard(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f),
        onClick = if (enabled) {
            { onCheckedChange(!checked) }
        } else {
            null
        },
        highlighted = checked,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            AppSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
        }
    }
}

/** Where a card sits in a stack of joined cards: the outer corners are large, the corners where two cards meet are small. */
enum class GroupPosition { Only, First, Middle, Last }

fun groupedCardShape(position: GroupPosition): androidx.compose.ui.graphics.Shape = when (position) {
    GroupPosition.First -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
    GroupPosition.Middle -> RoundedCornerShape(10.dp)
    GroupPosition.Last -> RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    GroupPosition.Only -> RoundedCornerShape(24.dp)
}

/** A stack of joined cards (a few [NavCard]s with a [GroupPosition] each), a thin gap between them. */
@Composable
fun CardStack(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp), content = content)
}

/** A settings row that opens another screen: an emoji tile, a bold title and a short description. */
@Composable
fun NavCard(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    position: GroupPosition = GroupPosition.Only,
) {
    AppCard(modifier = modifier.fillMaxWidth(), onClick = onClick, shape = groupedCardShape(position)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .glassFill(RoundedCornerShape(18.dp), MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A slider card for a whole-number setting. The value is saved once the finger lifts. */
@Composable
fun SliderCard(
    title: String,
    subtitle: String?,
    value: Int,
    range: IntRange,
    valueLabel: (Int) -> String,
    onValueChangeFinished: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember(value) { mutableFloatStateOf(value.toFloat()) }
    AppCard(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueLabel(draft.roundToInt()),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AppSlider(
            value = draft,
            onValueChange = { draft = it },
            onValueChangeFinished = { onValueChangeFinished(draft.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = range.last - range.first - 1,
        )
    }
}

/** A fully rounded button that springs when pressed and shows a spinner while [loading]. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    tonal: Boolean = false,
    compact: Boolean = false,
    /** More than one line lets a long label wrap inside a narrow button instead of being cut off. */
    maxLines: Int = 1,
) {
    val q = LocalQuality.current
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pillPress",
    )
    val active = enabled && !loading
    val tap = rememberTapGuard(onClick = onClick)
    // With Liquid Glass the button is a pane of glass tinted in its usual colour; its own fill becomes clear.
    val glass = LocalCardBackdrop.current != null || LocalFrostedPopup.current
    val tint = if (tonal) colors.secondaryContainer else colors.primary
    val glassModifier = if (glass) Modifier.glassControl(pillShape(), tint, if (active) 0.78f else 0.3f) else Modifier
    val pixelStyle = LocalAppStyle.current == AppStyle.PIXELATED
    val buttonShape: androidx.compose.ui.graphics.Shape = if (pixelStyle) skywa1ker404.absencium.ui.theme.PixelCircleShape() else CircleShape
    val pillModifier = modifier
        .graphicsLayer {
            // Glass swells on press (liquidPress) instead of shrinking.
            val s = if (glass) 1f else scale
            scaleX = s
            scaleY = s
        }
        .liquidPress(pillShape(), glass && active, light = false)
        .then(glassModifier)
        .then(if (pixelStyle) Modifier.pixelBevel(colors.outline, circle = true) else Modifier)
    val padding = if (compact) PaddingValues(horizontal = if (maxLines > 1) 12.dp else 16.dp, vertical = 10.dp) else PaddingValues(horizontal = 28.dp, vertical = 14.dp)
    val label: @Composable RowScope.() -> Unit = {
        if (loading) {
            AppCircularProgress(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = maxLines, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
    if (tonal) {
        FilledTonalButton(
            onClick = tap,
            modifier = pillModifier,
            enabled = active,
            shape = buttonShape,
            contentPadding = padding,
            interactionSource = interaction,
            colors = if (glass) {
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                )
            } else {
                ButtonDefaults.filledTonalButtonColors()
            },
            content = label,
        )
    } else {
        Button(
            onClick = tap,
            modifier = pillModifier,
            enabled = active,
            shape = buttonShape,
            contentPadding = padding,
            interactionSource = interaction,
            colors = if (glass) {
                ButtonDefaults.buttonColors(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent)
            } else {
                ButtonDefaults.buttonColors()
            },
            content = label,
        )
    }
}

/**
 * Wraps a click so a second tap within [windowMs] of the first is ignored. A double tap on Save, Delete or Mark present
 * then does the thing once instead of twice (or, for a toggle, does it and undoes it).
 */
@Composable
fun rememberTapGuard(windowMs: Long = 450L, onClick: () -> Unit): () -> Unit {
    val latest by androidx.compose.runtime.rememberUpdatedState(onClick)
    val last = remember { longArrayOf(0L) }
    return remember(windowMs) {
        {
            val now = android.os.SystemClock.uptimeMillis()
            if (now - last[0] >= windowMs) {
                last[0] = now
                latest()
            }
        }
    }
}


/** Progress dots for the wizard: the current step stretches into a pill. */
@Composable
fun StepIndicator(
    current: Int,
    total: Int,
    modifier: Modifier = Modifier,
    barWidth: Dp = 12.dp,
    activeWidth: Dp = 40.dp,
    gap: Dp = 8.dp,
) {
    val q = LocalQuality.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { index ->
            val width by animateDpAsState(
                targetValue = if (index == current) activeWidth else barWidth,
                animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "stepWidth",
            )
            val barColor by animateColorAsState(
                targetValue = if (index <= current) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                animationSpec = q.spring(),
                label = "stepColor",
            )
            Box(
                modifier = Modifier
                    .height(12.dp)
                    .width(width)
                    .pillBackground(barColor),
            )
        }
    }
}

/** A highlighted card for the result of an action ("Backup saved", "Could not use that folder"). */
@Composable
fun MessageCard(text: String, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier.fillMaxWidth(), highlighted = true) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Small explanatory text under a section. */
@Composable
fun HintText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp),
    )
}

/** Greys out [content] and swallows every touch on it while [disabled], without changing its layout. */
@Composable
fun GreyedOut(disabled: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .alpha(if (disabled) 0.5f else 1f)
            .pointerInput(disabled) {
                if (disabled) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                    }
                }
            },
    ) { content() }
}


/**
 * Selecting text can make the page jump to the top (the text field asks to be scrolled into view and gets the wrong place).
 * While a selection is being made ([selectionKey] not null) a sudden drop to near the top is undone: the page goes back to where
 * it was. A finger scrolling the page is not touched, since the guard only watches for a jump within a second of the selection.
 */
@Composable
fun KeepScrollOnSelection(state: androidx.compose.foundation.ScrollState, selectionKey: Any?) {
    androidx.compose.runtime.LaunchedEffect(selectionKey) {
        if (selectionKey == null) return@LaunchedEffect
        val anchor = state.value
        if (anchor < 300) return@LaunchedEffect
        kotlinx.coroutines.withTimeoutOrNull(900) {
            androidx.compose.runtime.snapshotFlow { state.value }.collect { v ->
                if (v < anchor / 4) state.scrollTo(anchor)
            }
        }
    }
}


/** The room the top and bottom bars of the surrounding [ScreenScaffold] take, for content that runs under them. */
val LocalScaffoldPadding = androidx.compose.runtime.compositionLocalOf { PaddingValues() }
