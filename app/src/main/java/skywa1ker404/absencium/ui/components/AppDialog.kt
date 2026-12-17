package skywa1ker404.absencium.ui.components

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import skywa1ker404.absencium.ui.theme.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import skywa1ker404.absencium.ui.theme.LocalGlassEnabled

private fun crossWindowBlur(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        runCatching { context.getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true }.getOrDefault(false)

/** Asks the system to blur the app behind this dialog's window (Android 12 and later, where the phone allows it). */
@Composable
private fun BlurBehindDialog(radiusDp: Int) {
    val view = LocalView.current
    val density = LocalDensity.current
    SideEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            val params = window.attributes
            params.blurBehindRadius = (radiusDp * density.density).toInt()
            window.attributes = params
        }
    }
}

/**
 * The app's dialog, used in place of the stock `AlertDialog` everywhere (same parameters). Large rounded corners and a thin edge.
 * With Liquid Glass and frosted overlays it is see-through in the theme's colour and, where the phone supports it, the app behind
 * it is blurred by the system; otherwise it is a plain, nearly opaque surface so the text stays readable.
 */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    /** Callers may set their own corner size; the default is the app's large dialog shape. */
    shape: Shape = skywa1ker404.absencium.ui.theme.pixelOr(RoundedCornerShape(32.dp), 3f),
    containerColor: Color = Color.Unspecified,
    titleContentColor: Color = Color.Unspecified,
    textContentColor: Color = Color.Unspecified,
    properties: DialogProperties = DialogProperties(),
) {
    val colors = solidColors()
    val context = LocalContext.current
    val frosted = LocalGlassEnabled.current && LocalFrostedOverlays.current
    val blur = frosted && remember { crossWindowBlur(context) }
    val container = if (containerColor != Color.Unspecified) containerColor else when {
        blur -> colors.surfaceContainerHigh.copy(alpha = 0.82f)
        frosted -> colors.surfaceContainerHigh.copy(alpha = 0.94f)
        else -> colors.surfaceContainerHigh
    }
    BasicAlertDialog(onDismissRequest = onDismissRequest, modifier = modifier, properties = properties) {
      SolidSurfaces {
        if (blur) BlurBehindDialog(radiusDp = 24)
        // One open motion for every dialog (a spring grow with a fade), and the card resizes with a spring when its content changes.
        val open = remember { MutableTransitionState(false).also { it.targetState = true } }
        AnimatedVisibility(
            visibleState = open,
            enter = fadeIn(tween(140)) + scaleIn(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.9f),
            exit = androidx.compose.animation.ExitTransition.None,
        ) {
        Surface(
            shape = shape,
            color = container,
            tonalElevation = 0.dp,
            border = if (frosted) BorderStroke(0.8.dp, glassRimBrush(colors.surface.luminance() < 0.5f)) else BorderStroke(0.6.dp, Color.White.copy(alpha = 0.08f)),
            // The clip comes after the size animation so the corners stay round while the card is still growing or shrinking.
            modifier = Modifier.widthIn(min = 280.dp, max = 560.dp).animateContentSize(spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMediumLow)).clip(shape),
        ) {
            Column(
                modifier = (if (frosted) Modifier.drawBehind { drawRect(glassSheenBrush(colors.surface.luminance() < 0.5f)) } else Modifier)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (icon != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { icon() }
                if (title != null) {
                    ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                        CompositionLocalProvider(LocalContentColor provides (if (titleContentColor != Color.Unspecified) titleContentColor else colors.onSurface)) { title() }
                    }
                }
                if (text != null) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                        CompositionLocalProvider(LocalContentColor provides (if (textContentColor != Color.Unspecified) textContentColor else colors.onSurfaceVariant)) { text() }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    // Liquid Glass: the buttons swell on press like the rest of the glass.
                    val swell = LocalGlassEnabled.current
                    if (dismissButton != null) {
                        Box(Modifier.liquidPress(androidx.compose.foundation.shape.CircleShape, swell, light = false)) { dismissButton() }
                        Spacer(Modifier.width(8.dp))
                    }
                    Box(Modifier.liquidPress(androidx.compose.foundation.shape.CircleShape, swell, light = false)) { confirmButton() }
                }
            }
        }
        }
      }
    }
}

/** The app's open motion for a dialog's content (a spring grow with a fade); wrap the body of a raw `Dialog` with it. */
@Composable
fun DialogMotion(content: @Composable () -> Unit) {
    val open = remember { MutableTransitionState(false).also { it.targetState = true } }
    AnimatedVisibility(
        visibleState = open,
        enter = fadeIn(tween(140)) + scaleIn(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.92f),
        exit = androidx.compose.animation.ExitTransition.None,
    ) { content() }
}

/**
 * A dialog with one text field: [title], the field with [label], and a confirm button ([confirmLabel]) that is on while [confirmEnabled].
 * The caller owns the text, so it can be reused after the dialog closes.
 */
@Composable
fun TextInputDialog(
    title: String,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmEnabled: Boolean = value.isNotBlank(),
    singleLine: Boolean = true,
    minLines: Int = 1,
    /** An optional second action beside Cancel that keeps the dialog open, such as "Add another" when typing a list of items. */
    extraLabel: String? = null,
    onExtra: () -> Unit = {},
) {
    // The field is focused as the dialog opens and the keyboard's Done confirms, so a name takes one tap fewer to enter.
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { androidx.compose.material3.Text(title) },
        text = {
            AppTextField(
                value = value,
                onValueChange = onValueChange,
                label = { androidx.compose.material3.Text(label) },
                singleLine = singleLine,
                minLines = minLines,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences,
                    imeAction = if (singleLine) androidx.compose.ui.text.input.ImeAction.Done else androidx.compose.ui.text.input.ImeAction.Default,
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { if (confirmEnabled) onConfirm() }),
            )
        },
        confirmButton = {
            androidx.compose.material3.TextButton(enabled = confirmEnabled, onClick = onConfirm) { androidx.compose.material3.Text(confirmLabel) }
        },
        dismissButton = {
            Row {
                if (extraLabel != null) {
                    androidx.compose.material3.TextButton(enabled = confirmEnabled, onClick = onExtra) { androidx.compose.material3.Text(extraLabel) }
                }
                androidx.compose.material3.TextButton(onClick = onDismiss) { androidx.compose.material3.Text("Cancel") }
            }
        },
        modifier = modifier,
    )
}
