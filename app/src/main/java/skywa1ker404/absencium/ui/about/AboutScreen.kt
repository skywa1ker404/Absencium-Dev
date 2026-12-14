package skywa1ker404.absencium.ui.about

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ChangelogScreenDestination
import com.ramcosta.composedestinations.generated.destinations.LicensesScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.NavCard
import skywa1ker404.absencium.ui.components.ScreenScaffold
import skywa1ker404.absencium.ui.components.SectionTitle
import skywa1ker404.absencium.ui.icons.AppIcons

const val DEVELOPER_NAME = "Skywa1ker"
const val REPOSITORY_URL = "https://github.com/skywa1ker404/Absencium"
const val ISSUES_URL = "https://github.com/skywa1ker404/Absencium/issues/new"
const val WEBSITE_URL = "https://skywa1ker404.github.io/apps/absencium/"

@Destination<RootGraph>
@Composable
fun AboutScreen(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        } catch (e: Exception) {
            ""
        }
    }

    val versionCode = remember {
        try {
            androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
        } catch (e: Exception) {
            0L
        }
    }
    // What a report needs and nothing private: the app version, Android version and phone model.
    val deviceLine = "Absencium $version ($versionCode), Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}), ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
    var versionTaps by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var showDebug by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    ScreenScaffold(title = "About", onBack = { navigator.navigateUp() }, largeTitle = true) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CookieBadge(icon = AppIcons.School, size = 72.dp)
                Column {
                    Text("Absencium", style = MaterialTheme.typography.headlineSmall)
                    if (version.isNotEmpty()) {
                        Text(
                            modifier = Modifier.clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                            ) {
                                versionTaps += 1
                                if (versionTaps >= 7) {
                                    versionTaps = 0
                                    showDebug = true
                                } else if (versionTaps >= 4) {
                                    skywa1ker404.absencium.ui.components.ToastBus.show("${7 - versionTaps} more taps for the debug info.")
                                }
                            },
                            text = "Version $version",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "Attendance, exams and notes. Offline first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        SectionTitle("Developer")
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CookieBadge(icon = AppIcons.Person)
                Column {
                    Text(DEVELOPER_NAME, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Made by",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        val openLink = { url: String ->
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: ActivityNotFoundException) {
                skywa1ker404.absencium.ui.components.ToastBus.show("No app can open links on this phone.")
            }
        }
        NavCard(
            icon = AppIcons.OpenInNew,
            title = "Website",
            subtitle = "skywa1ker404.github.io/apps/absencium",
            onClick = { openLink(WEBSITE_URL) },
        )
        NavCard(
            icon = AppIcons.OpenInNew,
            title = "GitHub",
            subtitle = "github.com/skywa1ker404/Absencium",
            onClick = { openLink(REPOSITORY_URL) },
        )

        SectionTitle("Feedback")
        NavCard(
            icon = AppIcons.Info,
            title = "Report a bug",
            subtitle = "Opens a GitHub issue with your app and Android version filled in",
            onClick = {
                val body = "**What happened**\n\n\n**What you expected**\n\n\n**Steps to reproduce**\n1. \n\n---\n$deviceLine"
                openLink(Uri.parse(ISSUES_URL).buildUpon().appendQueryParameter("labels", "bug").appendQueryParameter("title", "Bug: ").appendQueryParameter("body", body).build().toString())
            },
        )
        NavCard(
            icon = AppIcons.Sparkle,
            title = "Request a feature",
            subtitle = "Opens a GitHub issue; nothing is sent from the app itself",
            onClick = {
                val body = "**What would you like to do?**\n\n\n**Why it would help**\n\n\n---\n$deviceLine"
                openLink(Uri.parse(ISSUES_URL).buildUpon().appendQueryParameter("labels", "enhancement").appendQueryParameter("title", "Feature: ").appendQueryParameter("body", body).build().toString())
            },
        )

        SectionTitle("What's new")
        NavCard(
            icon = AppIcons.History,
            title = "Changelog",
            subtitle = null,
            onClick = { navigator.navigate(ChangelogScreenDestination) },
        )

        SectionTitle("Legal")
        NavCard(
            icon = AppIcons.Description,
            title = "Open-source licences",
            subtitle = "Fonts, icons, libraries",
            onClick = { navigator.navigate(LicensesScreenDestination) },
        )
    }

    if (showDebug) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDebug = false },
            title = { Text("Debug info") },
            text = { Text("$deviceLine\n\nNo notes, subjects, names or settings are shown here.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Absencium debug info", deviceLine))
                    skywa1ker404.absencium.ui.components.ToastBus.show("Copied")
                    showDebug = false
                }) { Text("Copy") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { showDebug = false }) { Text("Close") } },
        )
    }
}
