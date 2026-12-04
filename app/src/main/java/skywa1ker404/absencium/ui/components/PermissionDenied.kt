package skywa1ker404.absencium.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Opens Android's page for this app, where a blocked permission can be allowed again. */
fun openAppSettings(context: android.content.Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/**
 * One explanation for every blocked permission: what stops working, and a button straight to the app's
 * settings page. Android stops showing its own prompt after a refusal, so this is the only way back.
 */
@Composable
fun PermissionDeniedCard(message: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    AppCard(modifier = modifier.fillMaxWidth(), container = MaterialTheme.colorScheme.errorContainer) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
            PillButton(text = "Open app settings", onClick = { openAppSettings(context) }, tonal = true, compact = true)
        }
    }
}

/** The same explanation as [PermissionDeniedCard], as a dialog, for screens with no room for a card. */
@Composable
fun PermissionDeniedDialog(message: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Permission needed") },
        text = { Text(message) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { openAppSettings(context); onDismiss() }) { Text("Open app settings") } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Not now") } },
    )
}
