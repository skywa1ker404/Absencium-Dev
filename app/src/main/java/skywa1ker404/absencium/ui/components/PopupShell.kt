package skywa1ker404.absencium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import skywa1ker404.absencium.ui.theme.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.theme.LocalBackdrop
import skywa1ker404.absencium.ui.theme.LocalQuality

/** The open and close state of the popup being shown, so the card and its dim can leave with an animation too. */
private val LocalPopupTransition = staticCompositionLocalOf<MutableTransitionState<Boolean>?> { null }

/** True inside a frosted popup: cards there are see-through tonal fills so the glass shows through them. */
val LocalFrostedPopup = staticCompositionLocalOf { false }

private class Held<T : Any> { var value: T? = null }

/**
 * Shows a popup while [item] is not null and keeps it on screen while it animates away after [item] goes back to null,
 * using the last value it had. Every popup in the app is placed through this, so each one opens and closes the same way.
 * It must be placed in the full-screen layer of the screen (inside its root Box), above the page it floats over.
 */
@Composable
fun <T : Any> AnimatedPopup(item: T?, content: @Composable (T) -> Unit) {
    val transition = remember { MutableTransitionState(false) }
    val held = remember { Held<T>() }
    if (item != null) held.value = item
    transition.targetState = item != null
    val shown = held.value
    if (shown != null && (transition.currentState || transition.targetState)) {
        CompositionLocalProvider(LocalPopupTransition provides transition) { content(shown) }
    }
}

/**
 * The card every popup of the app is built on (Add Entry, Import, Search, Profile, calendar entries, Timetable, Drafts).
 *
 * - It lives in the screen's own window, so with Liquid Glass and "Frosted popups" on it is real
 *   glass: it blurs the page behind it exactly like the navigation pill does, with the same blur strength setting.
 *   Otherwise it is a plain solid card.
 * - It starts at the bottom of the screen and grows upwards, so the bottom edge stays put while its content changes.
 * - The card owns the one size animation. Everything inside only fades and changes size at once
 *   ([LocalHostAnimatesSize]); two competing size animations make the layout stutter.
 *
 * [centered] shows it in the middle of the screen (growing from the centre) instead of at the bottom.
 * [scrollable] wraps the content in a scroll; pass false when the content scrolls itself (a list, or its own column).
 * Tapping the dimmed area calls [onDismissRequest] only when [dismissOnOutsideTap] is set (forms keep it off).
 */
@Composable
fun PopupShell(
    onDismissRequest: () -> Unit,
    scrollable: Boolean = true,
    dismissOnOutsideTap: Boolean = false,
    centered: Boolean = false,
    content: @Composable () -> Unit,
) {
    val q = LocalQuality.current
    val colors = solidColors()
    val supplied = LocalPopupTransition.current
    val own = remember { MutableTransitionState(false).also { it.targetState = true } }
    val transition = supplied ?: own
    val backdrop = LocalBackdrop.current
    val frosted = LocalFrostedOverlays.current && backdrop != null
    val shape = skywa1ker404.absencium.ui.theme.pixelOr(RoundedCornerShape(34.dp), 3f)

    BackHandler(enabled = transition.targetState) { onDismissRequest() }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visibleState = transition, enter = fadeIn(tween(220)), exit = fadeOut(tween(200))) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim.copy(alpha = if (frosted) 0.28f else 0.4f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        if (dismissOnOutsideTap) onDismissRequest()
                    },
            )
        }
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = if (centered) Alignment.Center else Alignment.BottomCenter,
        ) {
            val maxCardHeight = maxHeight
            AnimatedVisibility(
                visibleState = transition,
                // The card opens at its full size and only moves, scales and fades in. An expanding size animation squeezed the content
                // into a tiny height for a moment, so its rows drew on top of each other.
                enter = fadeIn(tween(160)) + slideInVertically(q.spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)) { if (centered) it / 12 else it / 5 } +
                    scaleIn(q.spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.94f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, if (centered) 0.5f else 1f)),
                exit = fadeOut(tween(140)) + slideOutVertically(tween(200)) { if (centered) it / 12 else it / 6 },
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        // The height limit comes first so the size animation can never outgrow it: with the keyboard open
                        // the available height shrinks, and an animation running past it cut off the bottom of the card.
                        .heightIn(max = maxCardHeight)
                        .animateContentSize(q.spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMediumLow))
                        .clip(shape),
                ) {
                    // The pane sits in its own layer beneath the content. Drawn on the content's own node, the blur was
                    // redone on every scroll frame, checkbox toggle and keystroke; as a sibling layer it is redone only
                    // when the card itself changes size.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer()
                            .then(
                                if (frosted) {
                                    Modifier.floatingGlass(backdrop, shape, colors.surfaceContainerHigh, lens = false, denseVeil = true)
                                } else {
                                    Modifier.glassFill(shape, colors.surfaceContainerHigh)
                                },
                            ),
                    )
                    CompositionLocalProvider(
                        LocalCardBackdrop provides null,
                        LocalHostAnimatesSize provides true,
                        LocalFrostedPopup provides frosted,
                    ) {
                        SolidSurfaces {
                            if (scrollable) {
                                Box(modifier = Modifier.verticalScroll(rememberScrollState())) { content() }
                            } else {
                                content()
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Opens a [PopupShell] popup from inside content that scrolls (a section of a settings page). A [PopupShell] is laid out in its own
 * parent, and inside a scrolling column that parent has no height limit, so its scroll measured an infinite height and the app crashed.
 * Here it gets a window of its own, which is always the size of the screen. The window is not blurred behind (no backdrop there).
 */
@Composable
fun FloatingPopupHost(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        // The popup draws its own dimming, so the window adds none.
        val view = LocalView.current
        SideEffect { (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f) }
        CompositionLocalProvider(LocalBackdrop provides null, LocalCardBackdrop provides null) {
            Box(modifier = Modifier.fillMaxSize()) { content() }
        }
    }
}

/** The header of a popup: a round-cornered close button and the title, with room for a short line under it. */
@Composable
fun PopupHeader(title: String, onClose: () -> Unit, subtitle: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .size(48.dp)
                .glassPane(RoundedCornerShape(16.dp), MaterialTheme.colorScheme.surfaceContainerHighest, 0.5f),
        ) {
            Icon(AppIcons.Close, contentDescription = "Close")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** A popup's usual body: padded, with a header, and the content spaced like the cards of a screen. */
@Composable
fun PopupBody(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PopupHeader(title = title, onClose = onClose)
        content()
    }
}
