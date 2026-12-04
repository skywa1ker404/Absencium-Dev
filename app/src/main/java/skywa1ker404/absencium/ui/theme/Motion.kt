package skywa1ker404.absencium.ui.theme

import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TweenSpec

/** Set by [AbsenciumTheme] from Reduce motion, Battery Saver, a hot phone and Android's "Remove animations". */
object MotionPrefs {
    @Volatile var calm: Boolean = false
}

/** How long a short transition runs once motion is calmed. Looping and slow animations (over 600 ms) are left to their own gating. */
fun calmDuration(durationMillis: Int, calm: Boolean): Int =
    if (calm && durationMillis in 1..600) (durationMillis / 3).coerceAtLeast(40) else durationMillis

/** The app's `tween`: the same as Compose's, but quick when motion is calmed. Files import this instead of the library one. */
fun <T> tween(
    durationMillis: Int = AnimationConstants.DefaultDurationMillis,
    delayMillis: Int = 0,
    easing: Easing = FastOutSlowInEasing,
): TweenSpec<T> = androidx.compose.animation.core.tween(calmDuration(durationMillis, MotionPrefs.calm), if (MotionPrefs.calm) 0 else delayMillis, easing)
