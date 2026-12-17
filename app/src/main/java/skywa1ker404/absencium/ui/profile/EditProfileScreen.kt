package skywa1ker404.absencium.ui.profile

import skywa1ker404.absencium.ui.components.glassFill
import skywa1ker404.absencium.domain.AppClock
import skywa1ker404.absencium.ui.components.AppSlider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import me.rerere.rikkahub.ui.components.dots.Icon
import skywa1ker404.absencium.ui.components.AlertDialog
import androidx.compose.ui.unit.sp
import androidx.compose.material3.toShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.AppMenu
import skywa1ker404.absencium.ui.components.AppTextField
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.ScreenScaffold
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.settings.rememberSettingsViewModel
import skywa1ker404.absencium.ui.theme.toComposeShape
import skywa1ker404.absencium.ui.vault.entry.ImageTools
import skywa1ker404.absencium.ui.vault.entry.PhotoCropDialog
import java.io.File

private val COURSES = listOf(
    "B.Pharm", "D.Pharm", "Pharm.D", "M.Pharm", "MBBS", "BDS", "B.Sc", "M.Sc", "B.Tech", "B.E.", "M.Tech", "BCA", "MCA",
    "B.Com", "M.Com", "BA", "MA", "BBA", "MBA", "LLB", "Diploma",
)
private const val OTHER = "Other"

/** A profile picture stored as "emoji:" plus the emoji instead of a file name. */
const val EMOJI_PREFIX = "emoji:"
private val YEARS = (1..6).map { "Year $it" } + (1..12).map { "Semester $it" }

/** Course and year are kept as one entry ("B.Pharm, Year 2") so the AI never sees them as two unrelated facts. */
private fun splitCourseYear(joined: String): Pair<String, String> {
    val i = joined.lastIndexOf(", ")
    if (i < 0) return joined to ""
    val year = joined.substring(i + 2)
    return if (year in YEARS) joined.substring(0, i) to year else joined to ""
}

/** The profile as its own page: the whole [ProfileEditor] with Save and Cancel. */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Destination<RootGraph>
@Composable
fun EditProfileScreen(navigator: DestinationsNavigator) {
    ScreenScaffold(title = "Edit profile", onBack = { navigator.navigateUp() }, largeTitle = true) {
        ProfileEditor(autoSave = false, onDone = { navigator.navigateUp() })
    }
}

/**
 * Picture (with the app's crop tool, emoji and web address), name, course and year as two pickers saved as one entry, college and
 * department. The Edit profile page shows it with Save and Cancel; with [autoSave] (the setup flow) there are no buttons and each
 * change is saved a moment after typing stops, and again when the page is left.
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProfileEditor(autoSave: Boolean, onDone: () -> Unit = {}) {
    val context = LocalContext.current
    val settingsViewModel = rememberSettingsViewModel()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val loaded = settings
    // While autosaving, the fields must not be reset by the settings that their own save sends back, or a fast typist loses letters.
    fun <T> keyOf(value: T): Any? = if (autoSave) null else value

    var name by remember(keyOf(loaded.displayName)) { mutableStateOf(loaded.displayName) }
    val initial = remember(keyOf(loaded.profileCourse), keyOf(loaded.profileYear)) {
        // An older profile kept the year apart; join it the first time the page opens.
        val (c, y) = splitCourseYear(loaded.profileCourse)
        c to y.ifBlank { loaded.profileYear }
    }
    var course by remember(initial) { mutableStateOf(initial.first) }
    var year by remember(initial) { mutableStateOf(initial.second) }
    var college by remember(keyOf(loaded.profileCollege)) { mutableStateOf(loaded.profileCollege) }
    var department by remember(keyOf(loaded.profileDepartment)) { mutableStateOf(loaded.profileDepartment) }
    var cropPath by remember { mutableStateOf<String?>(null) }
    var showAvatarCard by remember { mutableStateOf(false) }
    var showEmojiSheet by remember { mutableStateOf(false) }
    var showUrlCard by remember { mutableStateOf(false) }
    var urlText by rememberSaveable { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }
    var urlBusy by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val temp = File(context.cacheDir, "profile-pick.jpg")
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input -> temp.outputStream().use { input.copyTo(it) } }
                cropPath = temp.absolutePath
            }
        }
    }

    fun save() {
        settingsViewModel.setDisplayName(name.trim())
        val joined = listOf(course.trim(), year.trim()).filter { it.isNotBlank() }.joinToString(", ")
        settingsViewModel.setProfileDetails(joined, "", college)
        settingsViewModel.setProfileDepartment(department)
    }

    // The Edit profile page asks before throwing away typed changes; the setup flow saves as it goes and never asks.
    val dirty = !autoSave && (
        name.trim() != loaded.displayName.trim() || course.trim() != initial.first.trim() || year.trim() != initial.second.trim() ||
            college.trim() != loaded.profileCollege.trim() || department.trim() != loaded.profileDepartment.trim()
        )
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = dirty) { confirmLeave = true }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Discard your changes?") },
            text = { Text("What you typed on this page has not been saved.") },
            confirmButton = { TextButton(onClick = { confirmLeave = false; onDone() }) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Keep editing") } },
        )
    }
    if (autoSave) {
        val fields = listOf(name, course, year, college, department)
        val first = remember { fields }
        val latestSave = androidx.compose.runtime.rememberUpdatedState { save() }
        val changed = androidx.compose.runtime.rememberUpdatedState(fields != first)
        androidx.compose.runtime.LaunchedEffect(fields) {
            if (fields != first) {
                kotlinx.coroutines.delay(500)
                save()
            }
        }
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { if (changed.value) latestSave.value() } }
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AvatarPicture(
                fileName = loaded.profileAvatar, initials = name, size = 112,
                modifier = Modifier.clickable { showAvatarCard = true },
            )
            PillButton(text = "Change avatar", onClick = { showAvatarCard = true }, tonal = true, compact = true)
        }
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true,
                    shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth(),
                )
                var custom by remember(initial) { mutableStateOf(initial.first.isNotBlank() && initial.first !in COURSES) }
                PickerField(
                    label = "Course",
                    value = if (custom) OTHER else course,
                    options = COURSES + OTHER,
                    onPick = {
                        if (it == OTHER) { custom = true; course = "" } else { custom = false; course = it }
                    },
                )
                if (custom) {
                    AppTextField(
                        value = course, onValueChange = { course = it }, label = { Text("Your course") }, singleLine = true,
                        shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth(),
                    )
                }
                PickerField(label = "Year or semester", value = year, options = YEARS, onPick = { year = it })
                AppTextField(
                    value = college, onValueChange = { college = it }, label = { Text("College or institution") }, singleLine = true,
                    shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth(),
                )
                AppTextField(
                    value = department, onValueChange = { department = it }, label = { Text("Department or branch") }, singleLine = true,
                    shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth(),
                )
                HintText("Course and year are saved as one line.")
                if (!autoSave) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                        PillButton(text = "Save", onClick = {
                            save()
                            onDone()
                        })
                        PillButton(text = "Cancel", tonal = true, onClick = { if (dirty) confirmLeave = true else onDone() })
                    }
                }
            }
        }
    }

    if (showAvatarCard) {
        // The same choices as the AI's avatar card: pick an image, pick an emoji, use a web address (fetched once and kept on the phone), or reset.
        AlertDialog(
            onDismissRequest = { showAvatarCard = false },
            title = { Text("Change avatar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton(text = "Pick image", modifier = Modifier.fillMaxWidth(), onClick = {
                        showAvatarCard = false
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    })
                    PillButton(text = "Pick emoji", modifier = Modifier.fillMaxWidth(), onClick = {
                        showAvatarCard = false
                        showEmojiSheet = true
                    })
                    PillButton(text = "Web address", modifier = Modifier.fillMaxWidth(), onClick = {
                        showAvatarCard = false
                        urlText = ""
                        urlError = null
                        showUrlCard = true
                    })
                    PillButton(text = "Reset", tonal = true, modifier = Modifier.fillMaxWidth(), onClick = {
                        showAvatarCard = false
                        if (loaded.profileAvatar.isNotBlank() && !loaded.profileAvatar.startsWith(EMOJI_PREFIX)) File(context.filesDir, loaded.profileAvatar).delete()
                        settingsViewModel.setProfileAvatar("")
                    })
                }
            },
            confirmButton = { TextButton(onClick = { showAvatarCard = false }) { Text("Cancel") } },
        )
    }
    if (showUrlCard) {
        AlertDialog(
            onDismissRequest = { if (!urlBusy) showUrlCard = false },
            title = { Text("Picture web address") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = urlText, onValueChange = { urlText = it; urlError = null }, label = { Text("https://…") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text(
                        urlError ?: "The picture is downloaded once and kept on this phone, so it works offline afterwards.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (urlError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = !urlBusy && urlText.isNotBlank(), onClick = {
                    urlBusy = true
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                val link = urlText.trim()
                                require(link.startsWith("https://") || link.startsWith("http://")) { "Use an address starting with https://" }
                                val temp = File(context.cacheDir, "profile-pick.jpg")
                                val connection = java.net.URL(link).openConnection() as java.net.HttpURLConnection
                                connection.connectTimeout = 10_000
                                connection.readTimeout = 15_000
                                try {
                                    check(connection.responseCode in 200..299) { "The site answered ${connection.responseCode}" }
                                    check(connection.contentLengthLong <= 12_000_000L) { "That picture is too large" }
                                    connection.inputStream.use { input -> temp.outputStream().use { input.copyTo(it) } }
                                } finally {
                                    connection.disconnect()
                                }
                                check(ImageTools.decode(temp.absolutePath, 64) != null) { "That address is not a picture" }
                                temp.absolutePath
                            }
                        }
                        urlBusy = false
                        result.onSuccess { cropPath = it; showUrlCard = false }
                            .onFailure { urlError = it.message ?: "Could not download the picture" }
                    }
                }) { Text(if (urlBusy) "Loading…" else "Use") }
            },
            dismissButton = { TextButton(enabled = !urlBusy, onClick = { showUrlCard = false }) { Text("Cancel") } },
        )
    }
    if (showEmojiSheet) {
        // The emoji list lives in the AI hub's container, which only starts when the hub is first opened: start it here too.
        androidx.compose.runtime.remember { me.rerere.rikkahub.AiApp.start(context.applicationContext as android.app.Application); true }
        ModalBottomSheet(onDismissRequest = { showEmojiSheet = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            me.rerere.rikkahub.ui.components.ui.EmojiPicker(
                onEmojiSelected = { emoji ->
                    if (loaded.profileAvatar.isNotBlank() && !loaded.profileAvatar.startsWith(EMOJI_PREFIX)) File(context.filesDir, loaded.profileAvatar).delete()
                    settingsViewModel.setProfileAvatar(EMOJI_PREFIX + emoji.emoji)
                    showEmojiSheet = false
                },
                modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 16.dp),
            )
        }
    }

    cropPath?.let { path ->
        PhotoCropDialog(
            path = path,
            newFile = { File(context.filesDir, "profile-${AppClock.millis()}.jpg") },
            onCancel = { cropPath = null },
            onDone = { file ->
                if (loaded.profileAvatar.isNotBlank() && !loaded.profileAvatar.startsWith(EMOJI_PREFIX)) File(context.filesDir, loaded.profileAvatar).delete()
                settingsViewModel.setProfileAvatar(file.name)
                File(path).delete()
                cropPath = null
            },
        )
    }
}

/** A read-only field that opens a menu of [options]. */
@Composable
private fun PickerField(label: String, value: String, options: List<String>, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedCard(onClick = { open = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value.ifBlank { "Choose" }, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                }
                Icon(AppIcons.ExpandMore, contentDescription = null)
            }
        }
        AppMenu(expanded = open, onDismiss = { open = false }, solid = true) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { open = false; onPick(option) })
            }
        }
    }
}

/** The profile picture, or the initials (a person icon when there is no name) on the primary container. */
@Composable
fun AvatarPicture(fileName: String, initials: String, size: Int, modifier: Modifier = Modifier, shape: androidx.compose.ui.graphics.Shape? = null) {
    val style = skywa1ker404.absencium.ui.theme.LocalAvatarStyle.current
    val appStyle = skywa1ker404.absencium.ui.theme.LocalAppStyle.current
    // Pixelated: a circle made of square pixels; Dot matrix: a full circle. The shape option only applies to the other styles.
    val resolved = shape ?: when {
        appStyle == skywa1ker404.absencium.data.settings.AppStyle.PIXELATED ->
            skywa1ker404.absencium.ui.theme.PixelCircleShape()
        appStyle == skywa1ker404.absencium.data.settings.AppStyle.DOT_MATRIX -> androidx.compose.foundation.shape.CircleShape
        else -> style.shape.toComposeShape()
    }
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val isEmoji = fileName.startsWith(EMOJI_PREFIX)
    val bitmap by produceState<ImageBitmap?>(null, fileName) {
        value = if (fileName.isBlank() || isEmoji) null else withContext(Dispatchers.IO) {
            ImageTools.decode(File(context.filesDir, fileName).absolutePath, size * 3)?.asImageBitmap()
        }
    }
    Box(
        // The picture fills its shape (the container colour only shows behind a transparent picture or the initials); the
        // frame is just a thin line along the shape's border.
        modifier = modifier.size(size.dp).glassFill(resolved, colors.primaryContainer).then(
            if (style.frame) Modifier.border(2.dp, colors.primary.copy(alpha = 0.55f), resolved) else Modifier,
        ),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (isEmoji) {
            Text(fileName.removePrefix(EMOJI_PREFIX), fontSize = (size / 2).sp)
        } else if (image != null) {
            Image(image, contentDescription = "Profile picture", contentScale = ContentScale.Crop, modifier = Modifier.size(size.dp))
        } else {
            val letters = initials.trim().split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
            if (letters.isEmpty()) {
                Icon(AppIcons.Person, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size((size / 2.5).dp))
            } else {
                Text(letters, style = MaterialTheme.typography.headlineMedium, color = colors.onPrimaryContainer)
            }
        }
    }
}
