package skywa1ker404.absencium.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import skywa1ker404.absencium.ui.icons.AppIcons

/**
 * A microphone button that fills a prompt by voice using the phone's own speech recogniser (the system dialog), asking it to
 * work offline when it can. Absencium itself records nothing and sends nothing. [onText] receives the words heard.
 */
@Composable
fun VoiceInputButton(onText: (String) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, hidden: Boolean = false) {
    // Shrinks away with a spring while the page behind the prompt is scrolling, and springs back when it stops.
    val shown by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (hidden) 0f else 1f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "micShown",
    )
    val context = LocalContext.current
    val latest = rememberUpdatedState(onText)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!heard.isNullOrBlank()) latest.value(heard)
        }
    }
    IconButton(
        onClick = {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your prompt")
            }
            try {
                launcher.launch(intent)
            } catch (e: ActivityNotFoundException) {
                ToastBus.show("This phone has no speech recogniser installed.")
            }
        },
        modifier = modifier.graphicsLayer { scaleX = shown; scaleY = shown; alpha = shown },
        enabled = enabled && !hidden,
    ) {
        Icon(AppIcons.Mic, contentDescription = "Speak your prompt", tint = MaterialTheme.colorScheme.primary)
    }
}
