package skywa1ker404.absencium.ui.settings

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import skywa1ker404.absencium.data.settings.ThemeMode
import skywa1ker404.absencium.ui.components.SettingSwitchRow
import skywa1ker404.absencium.ui.components.hueFor
import skywa1ker404.absencium.ui.study.BadgeShape
import skywa1ker404.absencium.ui.study.PastelTile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.AboutScreenDestination
import com.ramcosta.composedestinations.generated.destinations.AiSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ChangelogScreenDestination
import com.ramcosta.composedestinations.generated.destinations.RemindersScreenDestination
import com.ramcosta.composedestinations.generated.destinations.IntroTourScreenDestination
import com.ramcosta.composedestinations.generated.destinations.AppearanceSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.GeneralSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.StorageSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.TestLabScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import skywa1ker404.absencium.ui.components.NavCard
import skywa1ker404.absencium.ui.components.CardStack
import skywa1ker404.absencium.ui.components.GroupPosition
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.components.ScreenScaffold
import skywa1ker404.absencium.ui.components.SectionTitle

@Destination<RootGraph>
@Composable
fun SettingsHubScreen(navigator: DestinationsNavigator) {
    val settingsViewModel = rememberSettingsViewModel()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    // What each page is set to right now, so the state can be read without opening it.
    val reminders = listOf(settings.remindLectureMinutes > 0, settings.remindExamDays > 0, settings.remindLowAttendance).count { it }
    val dark = when (settings.themeMode) {
        ThemeMode.DARK, ThemeMode.DARK_OLED -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM_AUTO -> isSystemInDarkTheme()
    }
    ScreenScaffold(title = "Settings", onBack = { navigator.navigateUp() }, largeTitle = true) {
        // The theme switch sits at the top so the look can be flipped without opening Appearance.
        CardStack {
            SettingSwitchRow(
                title = "Dark theme",
                subtitle = if (settings.themeMode == ThemeMode.SYSTEM_AUTO) "Following the phone now" else null,
                checked = dark,
                onCheckedChange = { settingsViewModel.setThemeMode(if (it) ThemeMode.DARK else ThemeMode.LIGHT) },
            )
        }

        SectionTitle("Quick start")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PastelTile("Appearance", styleName(settings.appStyle), hueFor(0), BadgeShape.COOKIE, AppIcons.Palette, Modifier.weight(1f), 0) {
                    navigator.navigate(AppearanceSettingsScreenDestination)
                }
                PastelTile(
                    "Notifications",
                    if (skywa1ker404.absencium.domain.quietActive(settings, System.currentTimeMillis())) "Quiet Mode is on"
                    else if (reminders == 0) "All off until you choose" else "$reminders ${if (reminders == 1) "reminder" else "reminders"} on",
                    hueFor(1), BadgeShape.CLOVER, AppIcons.Schedule, Modifier.weight(1f), 60,
                ) { navigator.navigate(RemindersScreenDestination) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PastelTile("Absencium AI", if (settings.askAiEnabled) "On" else "Off. Nothing leaves the phone.", hueFor(2), BadgeShape.FLOWER, AppIcons.AutoAwesome, Modifier.weight(1f), 120) {
                    navigator.navigate(AiSettingsScreenDestination)
                }
                PastelTile("Storage & Data", "Back up and restore", hueFor(3), BadgeShape.BURST, AppIcons.Storage, Modifier.weight(1f), 180) {
                    navigator.navigate(StorageSettingsScreenDestination)
                }
            }
        }

        SectionTitle("More")
        CardStack {
            NavCard(
                icon = AppIcons.School,
                title = "General",
                subtitle = "Attendance goal ${settings.attendanceThresholdPercent}%",
                onClick = { navigator.navigate(GeneralSettingsScreenDestination) },
                position = GroupPosition.Only,
            )
        }

        SectionTitle("App")
        CardStack {
            NavCard(
                icon = AppIcons.PlayCircle,
                title = "Replay intro",
                subtitle = null,
                onClick = { navigator.navigate(IntroTourScreenDestination) },
                position = GroupPosition.First,
            )
            NavCard(
                icon = AppIcons.History,
                title = "Changelog",
                subtitle = null,
                onClick = { navigator.navigate(ChangelogScreenDestination) },
                position = GroupPosition.Middle,
            )
            NavCard(
                icon = AppIcons.Info,
                title = "About",
                subtitle = null,
                onClick = { navigator.navigate(AboutScreenDestination) },
                position = GroupPosition.Last,
            )
        }

        SectionTitle("Developer")
        CardStack {
            NavCard(
                icon = AppIcons.Science,
                title = "Test Lab",
                subtitle = null,
                onClick = { navigator.navigate(TestLabScreenDestination) },
                position = GroupPosition.Only,
            )
        }
    }
}
