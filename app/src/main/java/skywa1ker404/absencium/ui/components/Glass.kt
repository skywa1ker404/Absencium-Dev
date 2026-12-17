package skywa1ker404.absencium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.isRuntimeShaderSupported
import skywa1ker404.absencium.ui.theme.LocalGlassBlur
import skywa1ker404.absencium.ui.theme.LocalGlassEnabled
import skywa1ker404.absencium.ui.theme.LocalQuality
import skywa1ker404.absencium.ui.theme.LocalSolidColorScheme
import skywa1ker404.absencium.ui.theme.glassSurfaces

/**
 * The look of a floating element (top bar, floating navigation bar). With a [backdrop] (Liquid Glass
 * in Quality mode on Android 12+) it is plain, colourless glass built on the Backdrop library: it
 * blurs what scrolls behind it and, on Android 13+, bends that content like a lens. Without one it is
 * a solid [tint] surface.
 */
@Composable
fun Modifier.floatingGlass(
    backdrop: LayerBackdrop?,
    shape: Shape,
    tint: Color = solidColors().surfaceContainerHigh,
    bordered: Boolean = true,
    /** Large surfaces (popups) skip the lens: it would bend the whole screen behind them on every frame of their motion. */
    lens: Boolean = true,
    /** A denser veil for surfaces that carry a lot of text, so it reads over busy content. */
    denseVeil: Boolean = false,
): Modifier {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    if (backdrop == null) {
        // Solid look (Monet, Default, a preset, or glass switched off): a plain tonal surface, no outline.
        return this.clip(shape).background(tint)
    }
    val quality = LocalQuality.current
    // The glass takes the colours of the active theme: a veil of the surface colour, nudged toward its accent container.
    val scheme = MaterialTheme.colorScheme
    val veilBase = lerp(scheme.surface, scheme.primaryContainer, 0.18f)
    // A popup (dense veil) carries text over whatever is behind it, so it blurs harder and veils more: nothing behind it may
    // read through as a second layer of labels. Bars and the pill keep the lighter look.
    val veil = veilBase.copy(alpha = if (denseVeil) (if (isDark) 0.66f else 0.52f) else if (isDark) 0.42f else 0.5f)
    val blurDp = if (denseVeil) maxOf(LocalGlassBlur.current, 24.dp) else LocalGlassBlur.current
    // Lens refraction needs rounded corners and Android 13 (a runtime shader); a plain rectangle only blurs.
    val useLens = lens && quality.glassLens && shape is CornerBasedShape && isRuntimeShaderSupported()
    val rim = if (bordered && !quality.glassHighlight) {
        Modifier.border(1.dp, Color.White.copy(alpha = if (isDark) 0.16f else 0.55f), shape)
    } else {
        Modifier
    }
    // Without the lens, only a blur is drawn, and a blur spills past rounded corners as a square patch. Clipping the
    // whole surface to its shape keeps the corners round (the drop shadow is given up with it).
    return (if (useLens) this else this.clip(shape))
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                // A dense popup veil hides the colour boost, so the extra full-size pass is skipped there.
                if (!denseVeil) vibrancy()
                if (blurDp.value > 0f) blur(blurDp.toPx())
                if (useLens) {
                    lens(refractionHeight = 12.dp.toPx(), refractionAmount = 24.dp.toPx())
                }
            },
            // Popups use the plain, even edge of Kyant's dialog; bars keep the angled light of the original look.
            highlight = if (bordered && quality.glassHighlight) ({ if (denseVeil) Highlight.Plain else Highlight.Default }) else null,
            shadow = null,
            // Plain glass: no colour of its own, only a faint light or dark veil so it reads on any content.
            onDrawSurface = { drawRect(veil) },
        )
        .then(rim)
}

/** The theme's colours with opaque surfaces: for popups, dialogs and menus, which sit in their own window or pane. */
@Composable
fun solidColors(): androidx.compose.material3.ColorScheme = LocalSolidColorScheme.current ?: MaterialTheme.colorScheme

/** Runs [content] with opaque surface colours (inside Liquid Glass the screen's own are see-through). A plain pass-through otherwise. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SolidSurfaces(content: @Composable () -> Unit) {
    val solid = LocalSolidColorScheme.current
    if (solid == null || MaterialTheme.colorScheme.surfaceContainerHigh == solid.surfaceContainerHigh) {
        content()
    } else {
        androidx.compose.material3.MaterialExpressiveTheme(
            colorScheme = solid,
            motionScheme = MaterialTheme.motionScheme,
            shapes = MaterialTheme.shapes,
            typography = MaterialTheme.typography,
            content = content,
        )
    }
}

/** The backdrop that cards and tiles sample: only the wallpaper behind the content, never the content itself. */
val LocalCardBackdrop = androidx.compose.runtime.staticCompositionLocalOf<LayerBackdrop?> { null }

/**
 * Glass for content surfaces (cards, tiles). It blurs only the wallpaper layer, so a card never samples itself
 * or the cards around it, and it is lighter than the floating bars: blur and a soft edge, no refraction.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun Modifier.glassSurface(backdrop: LayerBackdrop, shape: Shape, tint: Color, tintAlpha: Float = 0.42f): Modifier =
    flatPane(shape, tint, tintAlpha)

/**
 * A pane of tinted glass drawn flat (no backdrop sampling, so it is cheap to scroll and to animate): the theme's [tint] at a
 * low [tintAlpha] so what is behind shows through, and a thin edge of light that is brightest at the top left. No sheen or glow.
 */
@Composable
fun Modifier.flatPane(shape: Shape, tint: Color, tintAlpha: Float = 0.42f): Modifier {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // No glow: a flat tint, a soft sheen across its top left corner, and a thin edge that catches the light at the top left and the
    // bottom right and lets go in between, as the edge of a real pane does.
    val rim = remember(isDark) { glassRimBrush(isDark) }
    val sheen = remember(isDark) { glassSheenBrush(isDark) }
    return this
        .clip(shape)
        .drawBehind {
            drawRect(tint.copy(alpha = tintAlpha))
            drawRect(sheen)
        }
        .border(0.8.dp, rim, shape)
}

/**
 * A control (button, switch, segmented toggle) in the theme's [tint]. With Liquid Glass it is a pane of glass over
 * the wallpaper, tinted with [tint] at [tintAlpha]; otherwise a plain tonal fill.
 */
@Composable
fun Modifier.glassControl(shape: Shape, tint: Color, tintAlpha: Float = 0.7f): Modifier {
    val backdrop = LocalCardBackdrop.current
    return when {
        backdrop != null -> glassSurface(backdrop, shape, tint, tintAlpha)
        // Inside a frosted popup the popup is the glass; the control is a see-through tinted pane on it.
        LocalFrostedPopup.current -> flatPane(shape, tint, tintAlpha * 0.8f)
        else -> this.clip(shape).background(tint)
    }
}

/** A tinted pane that is glass whenever Liquid Glass is on (drawn flat), and a plain tonal fill otherwise. */
@Composable
fun Modifier.glassPane(shape: Shape, tint: Color, tintAlpha: Float = 0.5f): Modifier =
    if (LocalGlassEnabled.current) flatPane(shape, tint, tintAlpha) else this.clip(shape).background(tint)

/**
 * A tinted pane for small things that move or animate on top of glass (the sliding highlight of a switch): the same tint and
 * sheen as [glassControl], drawn flat with no backdrop sampling, so it never lags behind its own motion or leaves a ghost.
 * Without Liquid Glass it is the plain opaque tint.
 */
@Composable
fun Modifier.flatGlassFill(shape: Shape, tint: Color, tintAlpha: Float = 0.8f): Modifier {
    if (LocalCardBackdrop.current == null) return this.clip(shape).background(tint)
    return this.clip(shape).drawBehind { drawRect(tint.copy(alpha = tintAlpha)) }
}

/** The wallpaper behind everything in glass mode: soft blobs of the theme's own colours for the glass to blur. */
@Composable
fun GlassWallpaper(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val a = scheme.primaryContainer
    val b = scheme.tertiaryContainer
    val c = scheme.secondaryContainer
    val base = scheme.background
    // The colours drift very slowly, so the glass over them always has something moving to bend. Only in Quality mode (no decorative
    // loops elsewhere), and the loop stops by itself when the app is not on screen.
    val q = LocalQuality.current
    val drifting = q.decorativeMotion && q.level == skywa1ker404.absencium.data.settings.VisualQuality.QUALITY
    val phase: Float by if (drifting) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "glassDrift").animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(70_000, easing = androidx.compose.animation.core.LinearEasing),
            ),
            label = "glassDriftPhase",
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }
    Box(
        modifier = modifier
            .background(base)
            .drawBehind {
                val w = size.width
                val h = size.height
                val t = phase
                fun dx(k: Float) = (kotlin.math.sin(t + k) * 0.07f) * w
                fun dy(k: Float) = (kotlin.math.cos(t * 1.0f + k) * 0.05f) * h
                fun blob(color: Color, cx: Float, cy: Float, r: Float, peak: Float = 0.95f) = drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = peak), color.copy(alpha = 0f)),
                        center = Offset(cx, cy),
                        radius = r,
                    ),
                    radius = r,
                    center = Offset(cx, cy),
                )
                blob(a, w * 0.15f + dx(0f), h * 0.12f + dy(0f), w * 0.9f)
                blob(b, w * 0.95f + dx(2f), h * 0.45f + dy(2f), w * 0.85f)
                blob(c, w * 0.2f + dx(4f), h * 0.85f + dy(4f), w * 0.9f)
                // A broad, soft patch of the theme's main colour so glass has something lively to blur (no bright spot).
                blob(scheme.primary, w * 0.5f + dx(1f), h * 0.3f + dy(1f), w * 1.0f, peak = 0.22f)
                blob(lerp(a, b, 0.5f), w * 0.55f + dx(3f), h * 0.65f + dy(3f), w * 0.7f, peak = 0.55f)
            },
    )
}

/**
 * Wraps a screen's content in glass mode: draws the [GlassWallpaper] into its own layer and lets cards sample it.
 * Without glass it is transparent to its content.
 */
@Composable
fun GlassStage(modifier: Modifier = Modifier, glassSurfaces: Boolean = true, content: @Composable () -> Unit) {
    val glass = LocalGlassEnabled.current
    val wallpaper = rememberLayerBackdrop()
    // The same layout with Liquid Glass on or off, so switching it never rebuilds the content below (which would reset
    // scroll positions and open sections); only the wallpaper layer and the backdrop appear or go.
    Box(modifier = modifier) {
        if (glass) GlassWallpaper(Modifier.matchParentSize().layerBackdrop(wallpaper))
        CompositionLocalProvider(LocalCardBackdrop provides if (glass) wallpaper else null) { GlassSurfaces(glass && glassSurfaces, content) }
    }
}

/** Under Liquid Glass the colours of everything on a screen are see-through, so no plain Surface becomes an opaque slab. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GlassSurfaces(glass: Boolean, content: @Composable () -> Unit) {
    val solid = LocalSolidColorScheme.current
    if (!glass || solid == null) {
        content()
    } else {
        val scheme = remember(solid) { solid.glassSurfaces() }
        androidx.compose.material3.MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MaterialTheme.motionScheme,
            shapes = MaterialTheme.shapes,
            typography = MaterialTheme.typography,
            content = content,
        )
    }
}

/** Whether overlays (profile, search, Add Entry, import and colour pickers) are frosted: Liquid Glass plus its sub-toggle. */
val LocalFrostedOverlays = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * The content area of a popup. The popup itself is the pane of glass (see [PopupShell]), so what sits inside it is flat:
 * cards and controls are plain tonal fills, never a second layer of glass over the first.
 */
@Composable
fun OverlayStage(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCardBackdrop provides null) { SolidSurfaces { Box(modifier = modifier) { content() } } }
}

/**
 * The selected tab of the glass navigation pill. In Quality mode it is a clear lens: it does not blur, it bends
 * what is behind it, so the pill looks like glass with a bead of clearer glass sliding along it. In Performance
 * mode, or without runtime shaders (below Android 13), it is a plain faint puck. Never coloured.
 */
@Composable
fun Modifier.glassPuck(backdrop: LayerBackdrop?, shape: Shape, isDark: Boolean): Modifier {
    val quality = LocalQuality.current
    val faint = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)
    if (backdrop == null || !quality.glassLens || !isRuntimeShaderSupported() || shape !is CornerBasedShape) {
        return this.clip(shape).background(faint)
    }
    val sheen = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.22f)
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            lens(refractionHeight = 8.dp.toPx(), refractionAmount = 16.dp.toPx())
        },
        highlight = { Highlight.Default },
        onDrawSurface = { drawRect(sheen) },
    )
}

/**
 * Background of bottom sheets (search, profile, entry forms). With Liquid Glass it is the theme's tinted background,
 * and the sheet's cards become glass over its own wallpaper (see [GlassStage]); otherwise the plain themed surface.
 */
@Composable
fun sheetContainerColor(): Color {
    val colors = MaterialTheme.colorScheme
    return if (LocalGlassEnabled.current) {
        // Opaque: a sheet is its own window and cannot blur the app behind it, so it must not let that app show through.
        lerp(colors.background, colors.primaryContainer, 0.2f)
    } else {
        colors.surfaceContainerLow
    }
}

/** The dim behind a sheet. */
@Composable
fun sheetScrimColor(): Color =
    Color.Black.copy(alpha = 0.4f)

/**
 * The fade behind a page title. Normally the page colour, solid behind the title so scrolling content never shows through it. Under
 * Liquid Glass only a faint veil, so the wallpaper runs all the way up to the top of the screen instead of ending in a white or black slab.
 */
@androidx.compose.runtime.Composable
fun pageTitleFade(background: androidx.compose.ui.graphics.Color, top: Float = 1f, mid: Float = 1f, midAt: Float = 0.82f): androidx.compose.ui.graphics.Brush =
    if (skywa1ker404.absencium.ui.theme.LocalGlassEnabled.current) androidx.compose.ui.graphics.Brush.verticalGradient(
        0f to background.copy(alpha = 0.26f),
        0.6f to background.copy(alpha = 0.1f),
        1f to androidx.compose.ui.graphics.Color.Transparent,
    ) else androidx.compose.ui.graphics.Brush.verticalGradient(
        0f to background.copy(alpha = top),
        midAt to background.copy(alpha = mid),
        1f to androidx.compose.ui.graphics.Color.Transparent,
    )


/**
 * The glass behind a page header (Liquid Glass only): the page colour as a veil over a blur of whatever scrolls under the header,
 * dissolving at its lower edge so there is no band, only a soft frosting that keeps titles readable. Put it first in a Box and give it
 * `matchParentSize()`; the header goes on top. Without Liquid Glass (or a backdrop) it is the plain [pageTitleFade].
 */
@Composable
fun Modifier.pageHeaderGlass(background: Color, top: Float = 1f, mid: Float = 1f, midAt: Float = 0.82f): Modifier {
    val backdrop = skywa1ker404.absencium.ui.theme.LocalBackdrop.current
    if (!LocalGlassEnabled.current || backdrop == null) return this.background(pageTitleFade(background, top, mid, midAt))
    val blurDp = maxOf(LocalGlassBlur.current, 14.dp)
    return this
        .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            // Dissolve the frosting into the page: opaque under the title, gone at the lower edge.
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to Color.Black,
                    0.6f to Color.Black.copy(alpha = 0.85f),
                    1f to Color.Transparent,
                ),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
            )
        }
        .drawBackdrop(
            backdrop = backdrop,
            shape = { androidx.compose.ui.graphics.RectangleShape },
            effects = { blur(blurDp.toPx()) },
            shadow = null,
            // Clear glass: the blur of what passes behind plus a faint white sheen at the top, no black or white veil of its own.
            onDrawSurface = {
                // A light veil of the page colour keeps the title readable when text scrolls up under it (the blur alone can leave it crisp).
                drawRect(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to background.copy(alpha = 0.6f),
                        1f to background.copy(alpha = 0.15f),
                    ),
                )
                drawRect(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.10f),
                        1f to Color.White.copy(alpha = 0.02f),
                    ),
                )
            },
        )
}

/** The edge of a glass pane: it catches the light at the top left and bottom right and lets go in between. */
internal fun glassRimBrush(dark: Boolean): Brush = Brush.linearGradient(
    0f to Color.White.copy(alpha = if (dark) 0.34f else 0.85f),
    0.4f to Color.White.copy(alpha = if (dark) 0.05f else 0.2f),
    0.7f to Color.White.copy(alpha = if (dark) 0.05f else 0.2f),
    1f to Color.White.copy(alpha = if (dark) 0.2f else 0.55f),
)

/** The soft sheen across the top left of a glass pane (no glow). */
internal fun glassSheenBrush(dark: Boolean): Brush = Brush.linearGradient(
    0f to Color.White.copy(alpha = if (dark) 0.08f else 0.26f),
    0.5f to Color.Transparent,
)

/**
 * A tinted area of the app (a tile, a panel, a pill): a pane of glass in Liquid Glass (its own colour at [alpha], the soft sheen and
 * the edge that catches light), and the plain filled shape otherwise. Pixelated and Dot matrix keep their flat fills.
 */
@Composable
fun Modifier.glassFill(shape: Shape, color: Color, alpha: Float = 0.6f): Modifier {
    val style = skywa1ker404.absencium.ui.theme.LocalAppStyle.current
    val glass = skywa1ker404.absencium.ui.theme.LocalGlassEnabled.current &&
        style != skywa1ker404.absencium.data.settings.AppStyle.PIXELATED && style != skywa1ker404.absencium.data.settings.AppStyle.DOT_MATRIX
    return if (glass) this.flatPane(shape, color, alpha) else this.clip(shape).background(color)
}

