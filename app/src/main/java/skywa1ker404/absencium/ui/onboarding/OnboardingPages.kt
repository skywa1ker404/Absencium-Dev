package skywa1ker404.absencium.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.rerere.rikkahub.ui.components.dots.Icon
import skywa1ker404.absencium.appContainer
import skywa1ker404.absencium.data.settings.AppSettings
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.AppTextField
import skywa1ker404.absencium.ui.components.DurationWheels
import skywa1ker404.absencium.ui.components.ExpressiveChip
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.OptionCard
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.SectionTitle
import skywa1ker404.absencium.ui.components.TimeWheels
import skywa1ker404.absencium.ui.components.hueFor
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.settings.SettingsViewModel
import skywa1ker404.absencium.ui.study.BadgeShape
import skywa1ker404.absencium.ui.study.badgeShape
import skywa1ker404.absencium.ui.theme.CircleShape
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

// ---------------------------------------------------------------------------------------------------------------------
// Page 0: the welcome
// ---------------------------------------------------------------------------------------------------------------------

/**
 * The first thing a student sees: a few big shapes in the theme's colours behind a rounded sheet with a two-line title. The Next
 * button of the setup bar plays the part of "Get started".
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WelcomePage() {
    val colors = MaterialTheme.colorScheme
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val spin by animateFloatAsState(targetValue = if (shown) 1f else 0f, animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = 60f), label = "welcomeShapes")
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(modifier = Modifier.fillMaxWidth().height(250.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier.size(210.dp).rotate(-12f * spin).clip(badgeShape(BadgeShape.COOKIE9)).background(colors.primaryContainer),
            )
            Box(
                modifier = Modifier.align(Alignment.TopEnd).offset(x = (-12).dp, y = 8.dp).size(78.dp).rotate(20f * spin)
                    .clip(badgeShape(BadgeShape.CLOVER)).background(colors.tertiaryContainer),
            )
            Box(
                modifier = Modifier.align(Alignment.BottomStart).offset(x = 12.dp, y = (-6).dp).size(64.dp).rotate(-8f * spin)
                    .clip(badgeShape(BadgeShape.SUNNY)).background(colors.secondaryContainer),
            )
            Box(
                modifier = Modifier.size(104.dp).clip(badgeShape(BadgeShape.BURST)).background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.School, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(46.dp))
            }
        }
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Your classes,\nyour notes, your phone.", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Absencium keeps your attendance, timetable, exams and notes on this phone. No account, no ads, no internet needed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    "Setup takes a minute and you leave with your subjects and timetable already in.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Page: subjects
// ---------------------------------------------------------------------------------------------------------------------

private val SUGGESTED_SUBJECTS = listOf("Mathematics", "Physics", "Chemistry", "Biology", "English", "Computer Science", "Economics", "History")

/** Adds the student's subjects straight into the database, with quick suggestions; each can be removed again. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectsPage() {
    val container = LocalContext.current.applicationContext.appContainer
    val subjects by container.subjectRepository.subjects.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var text by rememberSaveable { mutableStateOf("") }
    var problem by remember { mutableStateOf<String?>(null) }

    fun add(name: String) {
        scope.launch {
            problem = container.subjectRepository.add(name)
            if (problem == null && name == text.trim()) text = ""
        }
    }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTextField(
                    value = text, onValueChange = { text = it.take(60); problem = null }, singleLine = true,
                    placeholder = { Text("Subject name") }, modifier = Modifier.weight(1f),
                )
                PillButton(text = "Add", onClick = { add(text) }, enabled = text.isNotBlank(), compact = true)
            }
            problem?.let { HintText(it) }
            val missing = SUGGESTED_SUBJECTS.filter { s -> subjects.none { it.name.equals(s, ignoreCase = true) } }
            if (missing.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    missing.forEach { s -> ExpressiveChip(selected = false, onClick = { add(s) }, label = { Text("+ $s") }) }
                }
            }
        }
    }
    if (subjects.isNotEmpty()) {
        SectionTitle("Your subjects")
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                subjects.forEach { subject ->
                    val hue = hueFor(subject.id)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(hue.accent))
                        Text(subject.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(
                            AppIcons.Close, contentDescription = "Remove ${subject.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp).clip(CircleShape).clickable { scope.launch { container.subjectRepository.delete(subject) } },
                        )
                    }
                }
            }
        }
    }
    HintText("Add the ones you attend now. More can be added later in the Vault.")
}

// ---------------------------------------------------------------------------------------------------------------------
// Page: timetable
// ---------------------------------------------------------------------------------------------------------------------

private val QUICK_MINUTES = listOf(45, 60, 90, 120)

/** One lecture slot at a time: a subject, the days it happens on, the time and the length. Added slots are listed below the form. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimetablePage(settings: AppSettings) {
    val container = LocalContext.current.applicationContext.appContainer
    val subjects by container.subjectRepository.subjects.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val is24 = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
    val timeFormat = remember(is24) { java.time.format.DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm a") }

    var subjectId by rememberSaveable { mutableStateOf(-1L) }
    var days by rememberSaveable { mutableStateOf(setOf<Int>()) }
    var startMinutes by rememberSaveable { mutableStateOf(9 * 60) }
    var duration by rememberSaveable { mutableStateOf(60) }
    var custom by rememberSaveable { mutableStateOf(false) }
    var room by rememberSaveable { mutableStateOf("") }
    var added by rememberSaveable { mutableStateOf(listOf<String>()) }

    if (subjects.isEmpty()) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Text("Add your subjects on the previous page first.", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
        }
        HintText("You can also skip this page and build the timetable in the app: Attendance, then Timetable.")
        return
    }
    val chosen = subjects.firstOrNull { it.id == subjectId } ?: subjects.first()
    val weekdays = DayOfWeek.values().filter {
        !(it == DayOfWeek.SATURDAY && settings.saturdayHoliday) && !(it == DayOfWeek.SUNDAY && settings.sundayHoliday)
    }
    val start = LocalTime.of(startMinutes / 60, startMinutes % 60)
    val end = start.plusMinutes(duration.toLong()).let { if (start.plusMinutes(duration.toLong()).isBefore(start)) LocalTime.of(23, 59) else it }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Subject", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                subjects.forEach { s -> ExpressiveChip(selected = s.id == chosen.id, onClick = { subjectId = s.id }, label = { Text(s.name) }) }
            }
            Text("Days", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                weekdays.forEach { d ->
                    ExpressiveChip(
                        selected = d.value in days,
                        onClick = { days = if (d.value in days) days - d.value else days + d.value },
                        label = { Text(d.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                    )
                }
            }
            Text("Starts at ${start.format(timeFormat)}", style = MaterialTheme.typography.labelLarge)
            TimeWheels(value = start, is24Hour = is24, onChange = { startMinutes = it.hour * 60 + it.minute })
            Text("Length", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                QUICK_MINUTES.forEach { m ->
                    ExpressiveChip(selected = !custom && duration == m, onClick = { custom = false; duration = m }, label = { Text(if (m % 60 == 0) "${m / 60} h" else "$m min") })
                }
                ExpressiveChip(selected = custom, onClick = { custom = true }, label = { Text("Custom") })
            }
            AnimatedVisibility(visible = custom) { DurationWheels(minutes = duration, onChange = { duration = it.coerceAtLeast(1) }) }
            HintText("Ends at ${end.format(timeFormat)}")
            AppTextField(
                value = room, onValueChange = { room = it.take(30) }, singleLine = true,
                label = { Text("Room (optional)") }, modifier = Modifier.fillMaxWidth(),
            )
            PillButton(
                text = if (days.size > 1) "Add to ${days.size} days" else "Add lecture",
                enabled = days.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val picked = weekdays.filter { it.value in days }
                    scope.launch {
                        container.calendarRepository.addSlots(picked, chosen.id, start, end, room.trim().ifBlank { null })
                        added = added + "${chosen.name}  ·  ${picked.joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }}  ·  ${start.format(timeFormat)}"
                        days = emptySet()
                    }
                },
            )
        }
    }
    if (added.isNotEmpty()) {
        SectionTitle("Added")
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                added.forEach { line ->
                    val (title, detail) = line.split("  ·  ", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
                    Column {
                        Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    HintText("Different times on different days? Add each as its own lecture. You can also import with AI or a calendar file later.")
}

// ---------------------------------------------------------------------------------------------------------------------
// Page: AI quick setup
// ---------------------------------------------------------------------------------------------------------------------

private const val MODELS_SHOWN = 10

/**
 * Connects one AI provider without leaving the setup, in three steps: choose a provider (or your own server), get and paste a key,
 * connect. The models load, a chat model is chosen, and any other can be picked afterwards. It writes to the same settings as
 * Absencium AI's Providers and Models pages, so those show the result. Nothing is sent until Connect is tapped, and then only to
 * the provider chosen. The key is kept out of saved screen state.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiQuickSetupCard() {
    val context = LocalContext.current
    val application = context.applicationContext as android.app.Application
    val scope = rememberCoroutineScope()
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val colors = MaterialTheme.colorScheme
    val providers by androidx.compose.runtime.produceState<List<me.rerere.rikkahub.AiQuickSetup.Provider>?>(null) {
        value = runCatching { me.rerere.rikkahub.AiQuickSetup.providers(application) }.getOrDefault(emptyList())
    }
    val connected by remember { me.rerere.rikkahub.AiQuickSetup.connected(application) }
        .collectAsStateWithLifecycle(initialValue = null)
    var chosen by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    var changing by rememberSaveable { mutableStateOf(false) }
    var allModels by rememberSaveable { mutableStateOf(false) }

    AppCard(container = colors.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier.size(52.dp).clip(badgeShape(BadgeShape.COOKIE9)).background(colors.primary),
                contentAlignment = Alignment.Center,
            ) { Icon(AppIcons.AutoAwesome, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(26.dp)) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Connect your AI", style = MaterialTheme.typography.titleMedium, color = colors.onPrimaryContainer)
                Text(
                    "Absencium asks the provider you pick, with your own key. Nothing is sent until you press Connect, and the key stays on this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.85f),
                )
            }
        }
    }

    val now = connected
    if (now != null && !changing) {
        AppCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(badgeShape(BadgeShape.CLOVER)).background(colors.primary),
                        contentAlignment = Alignment.Center,
                    ) { Icon(AppIcons.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(24.dp)) }
                    Column {
                        Text("Connected", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${now.provider}  ·  ${now.model}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (now.models.size > 1) {
                    Text("Model for notes, chat and photos", style = MaterialTheme.typography.labelLarge)
                    val shown = if (allModels) now.models else now.models.take(MODELS_SHOWN).let { top ->
                        // The model in use is always visible, even if it is further down the list.
                        if (top.any { it.id == now.modelId }) top else top + now.models.first { it.id == now.modelId }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        shown.forEach { m ->
                            ExpressiveChip(
                                selected = m.id == now.modelId,
                                onClick = { scope.launch { me.rerere.rikkahub.AiQuickSetup.setChatModel(application, m.id) } },
                                label = { Text(m.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                        if (now.models.size > MODELS_SHOWN) {
                            ExpressiveChip(
                                selected = false,
                                onClick = { allModels = !allModels },
                                label = { Text(if (allModels) "Show fewer" else "Show all ${now.models.size}") },
                            )
                        }
                    }
                }
                PillButton(text = "Use another provider", tonal = true, compact = true, onClick = { changing = true })
            }
        }
        HintText("Models, assistants and web search are in Settings, Absencium AI.")
        return
    }

    val list = providers
    SectionTitle("1  Choose a provider")
    when {
        list == null -> HintText("Loading providers…")
        list.isEmpty() -> HintText("No providers could be listed. Use Settings, Absencium AI, Providers and keys.")
        else -> list.forEachIndexed { index, p ->
            OptionCard(
                title = if (index == 0 && !p.custom) "${p.name}  ·  Recommended" else p.name,
                subtitle = p.description,
                selected = chosen == p.name,
                onClick = { chosen = p.name; problem = null },
            )
        }
    }

    val provider = list?.firstOrNull { it.name == chosen }
    if (provider != null) {
        SectionTitle(if (provider.custom) "2  Your server's address" else "2  Get a key")
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (provider.custom) {
                    AppTextField(
                        value = address, onValueChange = { address = it; problem = null }, singleLine = true,
                        label = { Text("Address") }, placeholder = { Text("http://192.168.1.20:11434/v1") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri),
                    )
                    HintText("Use an address this phone can reach. localhost only works when the server runs on this phone.")
                } else {
                    Text(
                        "Make a key in your ${provider.name} account, then copy it. Some providers charge per use.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    val url = provider.keyUrl
                    if (url != null) {
                        PillButton(text = "Open the key page", tonal = true, compact = true, onClick = { runCatching { uriHandler.openUri(url) } })
                    } else {
                        HintText("Look for API keys in your ${provider.name} account settings.")
                    }
                }
            }
        }

        SectionTitle("3  Connect")
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppTextField(
                    value = key, onValueChange = { key = it.trim(); problem = null }, singleLine = true,
                    label = { Text(if (provider.custom) "API key (only if the server wants one)" else "API key") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (showKey) androidx.compose.ui.text.input.VisualTransformation.None
                    else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password),
                    trailingIcon = {
                        Text(
                            text = if (showKey) "Hide" else "Show",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showKey = !showKey }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillButton(
                        text = "Paste",
                        tonal = true,
                        compact = true,
                        onClick = { clipboard.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { key = it; problem = null } },
                    )
                    if (key.isNotEmpty()) PillButton(text = "Clear", tonal = true, compact = true, onClick = { key = "" })
                }
                problem?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
                PillButton(
                    text = if (busy) "Loading models…" else "Connect",
                    enabled = !busy && (if (provider.custom) address.isNotBlank() else key.isNotBlank()),
                    loading = busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        busy = true
                        problem = null
                        scope.launch {
                            val error = me.rerere.rikkahub.AiQuickSetup.connect(application, provider, key, address)
                            busy = false
                            problem = error
                            if (error == null) {
                                key = ""
                                showKey = false
                                changing = false
                            }
                        }
                    },
                )
            }
        }
        HintText("Your key is stored in this phone's private app storage and is sent only to ${if (provider.custom) "your server" else provider.name}.")
    } else if (list != null && list.isNotEmpty()) {
        HintText("You can skip this and connect later in Settings, Absencium AI.")
    }
}
