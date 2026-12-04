package skywa1ker404.absencium.ui.profile

import skywa1ker404.absencium.domain.AppClock
import skywa1ker404.absencium.domain.countsPresent
import skywa1ker404.absencium.domain.countsAbsent
import skywa1ker404.absencium.ui.theme.pillShape
import skywa1ker404.absencium.ui.theme.pillBackground
import skywa1ker404.absencium.ui.components.AppLinearProgress
import androidx.compose.foundation.background
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import skywa1ker404.absencium.ui.components.ExpressiveChip
import skywa1ker404.absencium.ui.components.hueFor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import skywa1ker404.absencium.ui.components.NavCard
import skywa1ker404.absencium.ui.components.GroupPosition
import skywa1ker404.absencium.ui.components.CardStack
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import skywa1ker404.absencium.ui.theme.CircleShape
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.AiSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PlannerScreenDestination
import com.ramcosta.composedestinations.generated.destinations.AttendanceInsightsScreenDestination
import androidx.compose.material3.toShape
import com.ramcosta.composedestinations.generated.destinations.SettingsHubScreenDestination
import com.ramcosta.composedestinations.generated.destinations.EditProfileScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import skywa1ker404.absencium.appContainer
import skywa1ker404.absencium.data.db.NoteStatus
import skywa1ker404.absencium.data.syllabus.SyllabusTree
import skywa1ker404.absencium.domain.attendanceMargin
import skywa1ker404.absencium.domain.overall
import skywa1ker404.absencium.domain.subjectAttendance
import skywa1ker404.absencium.ui.calendar.subjectColor
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.AppTextField
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.ScreenScaffold
import skywa1ker404.absencium.ui.components.SectionTitle
import skywa1ker404.absencium.ui.components.SettingDivider
import skywa1ker404.absencium.ui.components.SettingGroup
import skywa1ker404.absencium.ui.components.SettingRow
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.main.initialsOf
import skywa1ker404.absencium.ui.settings.rememberSettingsViewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** The student's profile as a page: a banner, the picture and name, tabs, and attendance, statistics and subjects with their shortcuts. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Destination<RootGraph>
@Composable
fun ProfileScreen(navigator: DestinationsNavigator) {
    val container = LocalContext.current.applicationContext.appContainer
    val settingsViewModel = rememberSettingsViewModel()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val data by container.calendarRepository.data.collectAsStateWithLifecycle(initialValue = null)
    val vault by container.vaultRepository.data.collectAsStateWithLifecycle(initialValue = null)
    val syllabus by container.database.syllabusDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val colors = MaterialTheme.colorScheme
    val loaded = settings
    val threshold = loaded.attendanceThresholdPercent

    var showLog by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val rows = remember(data) { data?.subjectAttendance().orEmpty() }
    val overall = remember(rows) { rows.overall() }
    val details = listOfNotNull(loaded.profileCourse.takeIf { it.isNotBlank() }, loaded.profileYear.takeIf { it.isNotBlank() }).joinToString(", ")
    var tab by rememberSaveable { mutableStateOf(0) }
    val tabs = listOf("Overview", "Academic", "Insights")

    ScreenScaffold(
        title = "Profile",
        onBack = { navigator.navigateUp() },
        customTopBar = {
            // Back on the left; Absencium AI and Settings as small round icons on the right.
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RoundIcon(AppIcons.ArrowBack, "Back") { navigator.navigateUp() }
                Spacer(Modifier.weight(1f))
                RoundIcon(AppIcons.AutoAwesome, "Absencium AI") { navigator.navigate(AiSettingsScreenDestination) }
                RoundIcon(AppIcons.Settings, "Settings") { navigator.navigate(SettingsHubScreenDestination) }
            }
        },
        overlay = {
            skywa1ker404.absencium.ui.components.AnimatedPopup(if (showLog && data != null) true else null) {
                data?.let { calendar ->
                    skywa1ker404.absencium.ui.calendar.AttendanceLogPopup(
                        data = calendar,
                        onOpenInsights = { showLog = false; navigator.navigate(AttendanceInsightsScreenDestination) },
                        onDismiss = { showLog = false },
                    )
                }
            }
        },
    ) {
        // Banner with the picture overlapping its lower edge and the edit button under it on the right.
        val drift = if (skywa1ker404.absencium.ui.theme.LocalQuality.current.decorativeMotion) {
            androidx.compose.animation.core.rememberInfiniteTransition(label = "bannerDrift").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    androidx.compose.animation.core.tween(18000, easing = androidx.compose.animation.core.LinearEasing),
                ),
                label = "drift",
            )
        } else null
        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 52.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(skywa1ker404.absencium.ui.theme.pixelOr(RoundedCornerShape(32.dp), 3f))
                    .clickable { navigator.navigate(EditProfileScreenDestination) }
                    .drawBehind {
                        // A slow drift of the gradient and three soft circles; one cheap draw, nothing is recomposed. Off in Performance mode.
                        val t = (drift?.value ?: 0f) * 2f * Math.PI.toFloat()
                        val sway = kotlin.math.sin(t)
                        drawRect(
                            Brush.linearGradient(
                                listOf(colors.primaryContainer, colors.tertiaryContainer),
                                start = Offset(size.width * (0.05f + 0.15f * sway), 0f),
                                end = Offset(size.width * (0.95f - 0.15f * sway), size.height),
                            ),
                        )
                        drawCircle(
                            colors.onPrimaryContainer.copy(alpha = 0.07f), radius = size.height * 0.9f,
                            center = Offset(size.width * (0.85f + 0.05f * kotlin.math.cos(t)), size.height * (0.1f + 0.12f * sway)),
                        )
                        drawCircle(
                            colors.onTertiaryContainer.copy(alpha = 0.06f), radius = size.height * 0.6f,
                            center = Offset(size.width * (0.2f + 0.06f * sway), size.height * (1.05f - 0.1f * kotlin.math.cos(t))),
                        )
                        drawCircle(
                            colors.primary.copy(alpha = 0.05f), radius = size.height * 0.4f,
                            center = Offset(size.width * (0.55f + 0.1f * kotlin.math.cos(t + 2f)), size.height * (0.45f + 0.15f * kotlin.math.sin(t + 2f))),
                        )
                    },
            )
            AvatarPicture(
                fileName = loaded.profileAvatar,
                initials = loaded.displayName,
                size = 104,
                modifier = Modifier.align(Alignment.TopStart).offset(x = 20.dp, y = 140.dp - 52.dp).clickable { navigator.navigate(EditProfileScreenDestination) },
            )
            RoundIcon(
                AppIcons.Edit, "Edit profile",
                modifier = Modifier.align(Alignment.TopEnd).offset(y = 140.dp + 6.dp),
            ) { navigator.navigate(EditProfileScreenDestination) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = loaded.displayName.ifBlank { "Add your name" },
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { navigator.navigate(EditProfileScreenDestination) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                val edit = { navigator.navigate(EditProfileScreenDestination) }
                if (details.isNotBlank()) InfoPill(details, edit)
                if (loaded.profileCollege.isNotBlank()) InfoPill(loaded.profileCollege, edit)
                if (loaded.profileDepartment.isNotBlank()) InfoPill(loaded.profileDepartment, edit)
                if (details.isBlank() && loaded.profileCollege.isBlank()) InfoPill("Add your course and college", edit)
            }
        }

        // Tabs.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            tabs.forEachIndexed { index, label ->
                ExpressiveChip(selected = tab == index, onClick = { tab = index }, label = { Text(label) })
            }
        }

        val today = AppClock.today()
        val stats by container.database.userStatsDao().observeBetween(today.minusDays(120), today).collectAsStateWithLifecycle(initialValue = emptyList())
        val goals by container.database.studyGoalDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
        val events by container.database.eventDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
        val tabData = ProfileTabData(loaded, rows, overall, data, vault, syllabus, stats, goals, events, today, onOpenLog = { showLog = true })
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(skywa1ker404.absencium.ui.theme.tween(160)) togetherWith fadeOut(skywa1ker404.absencium.ui.theme.tween(100)) },
            label = "profileTab",
        ) { page ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (page) {
                    0 -> OverviewTab(navigator, tabData)
                    1 -> AcademicTab(navigator, container, tabData)
                    else -> InsightsTab(navigator, tabData)
                }
            }
        }
    }
}

/** A small round icon button (back, Absencium AI, Settings, Edit). */
@Composable
private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .size(40.dp)
            .pillBackground(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
    }
}

/** A rounded line of detail under the name. */
@Composable
private fun InfoPill(text: String, onClick: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    skywa1ker404.absencium.ui.components.StatPill(text, colors.secondaryContainer, colors.onSecondaryContainer, onClick = onClick)
}

/** A section title with an arrow that opens the page it belongs to. */
@Composable
internal fun SectionLink(title: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(4.dp).height(20.dp).pillBackground(MaterialTheme.colorScheme.primary))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, modifier = Modifier.padding(start = 10.dp).weight(1f))
        if (onClick != null) Icon(AppIcons.ChevronRight, contentDescription = "Open", tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A large number, its spaced capital label and a caption. */
@Composable
internal fun BigNumber(value: String, label: String, caption: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(value, style = MaterialTheme.typography.headlineLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** One capsule split into the given parts (label, count, colour), with a dot legend under it. */
@Composable
internal fun CapsuleBar(parts: List<Triple<String, Int, Color>>) {
    val total = parts.sumOf { it.second }.coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().height(14.dp).pillBackground(MaterialTheme.colorScheme.surfaceContainerHighest), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            parts.filter { it.second > 0 }.forEach { (_, count, color) ->
                Box(modifier = Modifier.weight(count.toFloat() / total).fillMaxHeight().background(color))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            parts.forEach { (label, count, color) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(8.dp).pillBackground(color))
                    Text("$label $count", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Twelve weeks of days as small squares: present is the primary colour, absent the error colour, nothing logged is faint. */
@Composable
internal fun HeatMap(records: List<skywa1ker404.absencium.data.db.AttendanceEntity>, today: LocalDate) {
    val colors = MaterialTheme.colorScheme
    val byDate = remember(records) {
        records.groupBy { it.date }.mapValues { (_, list) ->
            val absent = list.count { it.status.countsAbsent() }
            val present = list.count { it.status.countsPresent() }
            when {
                absent > 0 -> 2
                present > 0 -> 1
                else -> 0
            }
        }
    }
    val start = today.minusDays((today.dayOfWeek.value % 7).toLong()).minusWeeks(11)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        repeat(12) { week ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                repeat(7) { day ->
                    val date = start.plusDays((week * 7 + day).toLong())
                    val level = if (date.isAfter(today)) -1 else byDate[date] ?: 0
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when (level) {
                                    1 -> colors.primary
                                    2 -> colors.error
                                    0 -> colors.surfaceContainerHighest.copy(alpha = 0.7f)
                                    else -> Color.Transparent
                                },
                            ),
                    )
                }
            }
        }
    }
}

/** A title and a line under it, a number at the end, and a thin bar showing how far along it is. */
@Composable
internal fun ProgressRow(title: String, subtitle: String?, value: Float?, valueText: String, color: androidx.compose.ui.graphics.Color) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Text(valueText, style = MaterialTheme.typography.titleMedium, color = color)
        }
        AppLinearProgress(
            progress = { (value ?: 0f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(skywa1ker404.absencium.ui.theme.pillShape()),
            color = color,
            trackColor = colors.surfaceContainerHighest.copy(alpha = 0.6f),
        )
    }
}

