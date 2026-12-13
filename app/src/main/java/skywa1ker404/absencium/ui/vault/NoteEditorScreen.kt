package skywa1ker404.absencium.ui.vault

import skywa1ker404.absencium.domain.AppClock
import skywa1ker404.absencium.ui.components.pageHeaderGlass
import skywa1ker404.absencium.ui.components.AppMenu
import skywa1ker404.absencium.ui.components.AppMenuDivider
import skywa1ker404.absencium.ui.components.AppMenuItem
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import skywa1ker404.absencium.ui.theme.tween
import androidx.compose.animation.togetherWith
import skywa1ker404.absencium.ui.theme.pillBackground
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import skywa1ker404.absencium.ui.theme.pillShape
import androidx.compose.foundation.text.BasicTextField
import skywa1ker404.absencium.ui.components.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.AiSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.NoteEditorScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ReadingScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SyllabusScreenDestination
import skywa1ker404.absencium.ui.syllabus.SyllabusPickerDialog
import skywa1ker404.absencium.ui.syllabus.syllabusLabel
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import skywa1ker404.absencium.data.db.AttachmentEntity
import skywa1ker404.absencium.data.db.AttachmentKind
import skywa1ker404.absencium.data.db.NoteEntity
import skywa1ker404.absencium.data.db.NoteStatus
import skywa1ker404.absencium.data.share.ShareFormat
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.ExpressiveChip
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.ScreenScaffold
import skywa1ker404.absencium.ui.containerViewModel
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.vault.entry.PhotoCropDialog
import skywa1ker404.absencium.ui.vault.entry.PhotoPreviewDialog
import skywa1ker404.absencium.ui.vault.entry.PhotoThumb
import skywa1ker404.absencium.ui.vault.markdown.EditHistory
import skywa1ker404.absencium.ui.vault.markdown.Edited
import skywa1ker404.absencium.ui.vault.markdown.EditKind
import skywa1ker404.absencium.ui.vault.markdown.EmbedKind
import skywa1ker404.absencium.ui.vault.markdown.LiveFormat
import skywa1ker404.absencium.ui.vault.markdown.MarkdownEdit
import skywa1ker404.absencium.ui.vault.markdown.MarkerHeal
import skywa1ker404.absencium.ui.vault.markdown.NoteBlocks
import skywa1ker404.absencium.ui.vault.markdown.NoteDoc
import skywa1ker404.absencium.ui.vault.markdown.NoteTemplate
import skywa1ker404.absencium.ui.vault.markdown.PartKind
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val UNTITLED = "Untitled note"

/** Where the text on screen stands compared with what is in the database. */
private enum class SaveState { SAVED, UNSAVED, SAVING, FAILED }

/**
 * A saved note. The page is always editable and always shows the note as it will look: headings, lists, colours, pictures,
 * doodles and tables appear as they are, and the formatting characters stay out of sight. Changes are saved a moment after
 * typing stops, and again when the screen closes. [startInEdit] is kept for the callers that open a new note; the page is the
 * same either way.
 */
@Destination<RootGraph>
@Composable
fun NoteEditorScreen(noteId: Long, navigator: DestinationsNavigator, startInEdit: Boolean = false) {
    val viewModel = containerViewModel { VaultViewModel(it) }
    val message by viewModel.message.collectAsStateWithLifecycle()
    var note by remember { mutableStateOf<NoteEntity?>(null) }
    var missing by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) {
        skywa1ker404.absencium.data.ai.AiContext.noteViewed(noteId)
        note = viewModel.getNote(noteId)
        if (note == null) missing = true
    }

    val loaded = note
    if (loaded != null) {
        EditorBody(loaded, viewModel, navigator, startInEdit, message)
    } else {
        ScreenScaffold(title = "Note", onBack = { navigator.navigateUp() }) {
            HintText(if (missing) "This note could not be found. It may have been deleted." else "Loading...")
        }
    }
}

private val usedAudio = Regex("\\{\\{audio:(\\d{1,18})")
private val usedEmbeds = Regex("\\{\\{(?:image|doodle):(\\d{1,18})")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorBody(note: NoteEntity, viewModel: VaultViewModel, navigator: DestinationsNavigator, startInEdit: Boolean, message: String?) {
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    val titleFocus = remember { FocusRequester() }
    val focusers = remember(note.id) { HashMap<Int, FocusRequester>() }
    fun focuserFor(i: Int) = focusers.getOrPut(i) { FocusRequester() }

    var title by remember(note.id) { mutableStateOf(note.title) }
    // A picture line cut in two by an older version is joined again as the note opens.
    var text by remember(note.id) { mutableStateOf(NoteBlocks.repair(skywa1ker404.absencium.data.ai.AiNoteCleaner.repairTags(note.bodyText))) }
    var selStart by remember(note.id) { mutableIntStateOf(note.bodyText.length) }
    var selEnd by remember(note.id) { mutableIntStateOf(note.bodyText.length) }
    var focusPart by remember(note.id) { mutableIntStateOf(-1) }
    var focusValue by remember(note.id) { mutableStateOf(TextFieldValue("")) }
    var savedTitle by remember(note.id) { mutableStateOf(note.title) }
    var savedBody by remember(note.id) { mutableStateOf(note.bodyText) }
    var saveState by remember(note.id) { mutableStateOf(SaveState.SAVED) }
    var status by remember(note.id) { mutableStateOf(note.status) }
    var panel by remember(note.id) { mutableStateOf(EditorPanel.NONE) }
    var lastPanel by remember { mutableStateOf(EditorPanel.TEXT) }
    var menuOpen by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var versions by remember { mutableStateOf<List<skywa1ker404.absencium.data.db.NoteVersionEntity>>(emptyList()) }
    var showLinkPicker by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }
    var linkProblem by remember { mutableStateOf<String?>(null) }
    // Set once the note is deleted or filed, so closing the screen does not save it again.
    var skipFlush by remember(note.id) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showLanguages by remember { mutableStateOf(false) }
    var showTopicPicker by remember { mutableStateOf(false) }
    var topicId by remember(note.id) { mutableStateOf(note.syllabusNodeId) }
    val topicNodes by remember(note.subjectId) { viewModel.syllabusNodes(note.subjectId) }.collectAsStateWithLifecycle(emptyList())
    val topicLabel = syllabusLabel(topicNodes, topicId)
    val history = remember(note.id) { EditHistory() }
    var historyVersion by remember(note.id) { mutableIntStateOf(0) }

    val latestTitle by rememberUpdatedState(title)
    val latestBody by rememberUpdatedState(text)
    val latestStatus by rememberUpdatedState(status)

    fun cleanTitle(value: String) = value.trim().ifEmpty { UNTITLED }

    fun isDirty() = title != savedTitle || text != savedBody

    /** Writes what is on screen now. The save runs to the end even if the screen moves on, and the state says what happened. */
    suspend fun saveNow() {
        val t = title
        val b = text
        saveState = SaveState.SAVING
        val id = withContext(NonCancellable) { viewModel.saveNote(note.id, note.subjectId, cleanTitle(t), b, status, note.tags) }
        if (id != null) {
            savedTitle = t
            savedBody = b
            // Typing may have continued during the save; then it is not saved yet, and the next pass writes it.
            saveState = if (isDirty()) SaveState.UNSAVED else SaveState.SAVED
        } else {
            saveState = SaveState.FAILED
        }
    }

    LaunchedEffect(title, text) {
        if (isDirty()) {
            saveState = SaveState.UNSAVED
            delay(600)
            saveNow()
        }
    }
    DisposableEffect(note.id) {
        onDispose {
            val dirty = latestTitle != savedTitle || latestBody != savedBody
            if (!skipFlush && dirty) {
                viewModel.saveInBackground(note.id, note.subjectId, cleanTitle(latestTitle), latestBody, latestStatus, note.tags)
            }
        }
    }

    val vault by viewModel.data.collectAsStateWithLifecycle()
    val otherNotes = remember(vault, note.id) { vault?.notes.orEmpty().filter { it.id != note.id } }
    val attachments = vault?.attachmentsOf(note.id).orEmpty()

    val parts = remember(text) { NoteDoc.split(text) }

    /** Puts the cursor (and the keyboard focus target) in the text part that holds [start]; the fields redraw from [text]. */
    fun refocus(next: String, start: Int, end: Int) {
        val ps = NoteDoc.split(next)
        val i = NoteDoc.nearestText(ps, NoteDoc.partIndexAt(ps, start))
        val p = ps[i]
        val shift = if (p.synthetic) 1 else 0
        val ls = (start - p.start - shift).coerceIn(0, p.text.length)
        val le = (end - p.start - shift).coerceIn(ls, p.text.length)
        focusPart = i
        focusValue = TextFieldValue(p.text, TextRange(ls, le))
    }

    /** Replaces the note text. Typing records history (bursts merge); a toolbar action always starts a new step. */
    fun commit(next: String, start: Int = selStart, end: Int = selEnd, force: Boolean = true) {
        if (next != text) {
            history.record(Edited(text, selStart, selEnd), AppClock.millis(), force)
            historyVersion++
        }
        text = next
        selStart = start.coerceIn(0, next.length)
        selEnd = end.coerceIn(selStart, next.length)
        refocus(next, selStart, selEnd)
    }

    fun apply(edit: Edited) = commit(edit.text, edit.start, edit.end, force = true)

    fun undo() {
        history.undo(Edited(text, selStart, selEnd))?.let {
            text = it.text
            selStart = it.start.coerceIn(0, it.text.length)
            selEnd = it.end.coerceIn(selStart, it.text.length)
            refocus(text, selStart, selEnd)
            historyVersion++
        }
    }

    fun redo() {
        history.redo(Edited(text, selStart, selEnd))?.let {
            text = it.text
            selStart = it.start.coerceIn(0, it.text.length)
            selEnd = it.end.coerceIn(selStart, it.text.length)
            refocus(text, selStart, selEnd)
            historyVersion++
        }
    }

    fun hideKeyboard() {
        keyboard?.hide()
    }

    LaunchedEffect(note.id) {
        // A new, empty note opens with the cursor ready; an older one opens as a page to read.
        if (startInEdit || note.bodyText.isBlank()) {
            delay(80)
            val ps = NoteDoc.split(text)
            val i = if (note.bodyText.isBlank()) 0 else NoteDoc.nearestText(ps, ps.lastIndex)
            refocus(text, ps[i].end, ps[i].end)
            runCatching { focuserFor(i).requestFocus() }
        }
    }
    if (panel != EditorPanel.NONE) lastPanel = panel
    BackHandler(enabled = panel != EditorPanel.NONE) { panel = EditorPanel.NONE }

    fun openLink(linkTitle: String) {
        val target = otherNotes.firstOrNull { it.title.trim().equals(linkTitle.trim(), ignoreCase = true) }
        if (target != null) {
            linkProblem = null
            navigator.navigate(NoteEditorScreenDestination(noteId = target.id))
        } else {
            linkProblem = "There is no note called \"$linkTitle\"."
        }
    }

    fun insertTemplate(template: NoteTemplate) {
        if (text.isBlank()) {
            apply(Edited(template.body, template.body.length, template.body.length))
        } else {
            val moved = MarkdownEdit.leaveFence(text, selEnd)
            if (moved != null) {
                apply(MarkdownEdit.insert(moved.text, moved.end, moved.end, template.body))
                return
            }
            val at = selEnd
            val lead = if (at == 0 || text[at - 1] == '\n') "" else "\n"
            apply(MarkdownEdit.insert(text, at, at, lead + template.body))
        }
    }

    /**
     * Runs a block-level edit (list, checkbox, table, picture, code block). From inside a code block it first steps out below the closing
     * fence, so the new block is never swallowed by the code.
     */
    fun onPage(edit: (text: String, start: Int, end: Int) -> Edited) {
        val moved = MarkdownEdit.leaveFence(text, selEnd)
        if (moved == null) apply(edit(text, selStart, selEnd)) else apply(edit(moved.text, moved.start, moved.end))
    }

    /** Puts [token] lines on the page at the cursor. */
    fun insertBlock(token: String) = onPage { t, _, e -> NoteBlocks.insertEmbed(t, e, token) }

    var viewing by remember { mutableStateOf<AttachmentEntity?>(null) }
    var cropping by remember { mutableStateOf<AttachmentEntity?>(null) }
    var doodling by remember { mutableStateOf(false) }
    var doodleTarget by remember { mutableStateOf<AttachmentEntity?>(null) }
    var tableStart by remember { mutableStateOf<Int?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addPhotos(note.id, uris) { ids ->
                insertBlock(ids.joinToString("\n") { NoteBlocks.token(EmbedKind.IMAGE, it, 100) })
            }
        }
    }

    // A photo taken for "Scan a document" opens the crop editor as soon as it is on the page.
    var scanning by remember { mutableStateOf(false) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val scan = scanning
        scanning = false
        viewModel.cameraFinished(note.id, taken) { photo ->
            insertBlock(NoteBlocks.token(EmbedKind.IMAGE, photo.id, 100))
            if (scan) cropping = photo
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addAudioFiles(note.id, uris) { ids ->
                insertBlock(ids.joinToString("\n") { NoteBlocks.token(EmbedKind.AUDIO, it, 100) })
            }
        }
    }
    val recorderState by viewModel.recorderState.collectAsStateWithLifecycle()
    val extractUi by viewModel.extractUi.collectAsStateWithLifecycle()
    var attachmentMenu by remember { mutableStateOf<AttachmentEntity?>(null) }
    var pdfOpen by remember { mutableStateOf<AttachmentEntity?>(null) }
    var recordClock by remember { mutableStateOf(0L) }
    LaunchedEffect(recorderState.recording) {
        while (recorderState.recording) {
            recordClock = viewModel.recordingElapsed()
            delay(200)
        }
    }
    var micBlocked by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.startRecording() else micBlocked = true
    }
    if (micBlocked) skywa1ker404.absencium.ui.components.PermissionDeniedDialog("The microphone is blocked for Absencium, so it cannot record. Allow it in the phone's app settings.") { micBlocked = false }
    val appContext = androidx.compose.ui.platform.LocalContext.current
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    fun startRecord() {
        val allowed = androidx.core.content.ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.RECORD_AUDIO) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (allowed) viewModel.startRecording() else micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
    }
    DisposableEffect(note.id) { onDispose { viewModel.discardRecording() } }

    val saveText = when (saveState) {
        SaveState.SAVED -> "Saved"
        SaveState.UNSAVED -> "Not saved yet"
        SaveState.SAVING -> "Saving…"
        SaveState.FAILED -> "Could not save. Tap to try again"
    }
    val dateText = remember(note.createdDate) {
        DateTimeFormatter.ofPattern("d MMM yyyy").format(Instant.ofEpochMilli(note.createdDate).atZone(AppClock.zone()))
    }
    // ---- AI panel ----
    var aiState by remember(note.id) { mutableStateOf(AiPanelState()) }
    var aiPrompt by remember(note.id) { mutableStateOf("") }
    val aiHistory = remember(note.id) { mutableStateListOf<AiHistoryItem>() }
    var aiJob by remember(note.id) { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    // The selection the request was made for (null = the whole note), so the answer lands where the text was.
    var aiRange by remember(note.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    val hasSelection = selStart != selEnd
    val sourceText = if (hasSelection) text.substring(selStart.coerceIn(0, text.length), selEnd.coerceIn(0, text.length)) else text

    fun startAi(title: String, request: String, replaces: Boolean) {
        aiRange = if (hasSelection) selStart to selEnd else null
        aiState = aiState.copy(running = true, result = null, error = null, setupMissing = false)
        aiJob = viewModel.askAi(request) { out ->
            aiState = aiState.copy(running = false, result = out.text, resultReplaces = replaces, error = out.error, setupMissing = out.setupMissing)
            out.text?.let {
                aiHistory += AiHistoryItem(title, it, replaces)
                while (aiHistory.size > 20) aiHistory.removeAt(0)
            }
        }
    }

    fun runAiAction(action: AiAction) {
        val trimmed = sourceText.trim()
        if (action.tooShort(trimmed.length)) {
            aiState = aiState.copy(error = "${action.label} needs at least ${action.minChars} characters. Select some text or write a little more.", result = null, setupMissing = false)
            return
        }
        if (action == AiAction.TRANSLATE) {
            showLanguages = true
            return
        }
        startAi(action.label, action.request(AiAction.excerpt(sourceText, action == AiAction.CONTINUE)), action.replaces)
    }

    fun translateInto(language: String) {
        showLanguages = false
        val trimmed = sourceText.trim()
        if (AiAction.TRANSLATE.tooShort(trimmed.length)) {
            aiState = aiState.copy(error = "Select some text or write a little more to translate.", result = null, setupMissing = false)
            return
        }
        startAi("Translate to $language", AiAction.TRANSLATE.request(AiAction.excerpt(sourceText, false), language), true)
    }

    fun sendCustomAi() {
        val ask = aiPrompt.trim()
        if (ask.isEmpty() || aiState.running) return
        // An instruction given with text selected edits that text; without a selection it writes new material below.
        startAi(ask.take(40), AiAction.custom(ask, AiAction.excerpt(sourceText, false)), replaces = hasSelection)
        aiPrompt = ""
    }

    fun applyAiResult(replace: Boolean) {
        val result = aiState.result ?: return
        val range = aiRange
        if (replace) {
            if (range != null) {
                apply(MarkdownEdit.insert(text, range.first.coerceIn(0, text.length), range.second.coerceIn(0, text.length), result))
            } else {
                commit(result, result.length, result.length)
            }
        } else {
            val at = (range?.second ?: text.length).coerceIn(0, text.length)
            var lineEnd = at
            while (lineEnd < text.length && text[lineEnd] != '\n') lineEnd++
            val lead = if (text.isEmpty()) "" else "\n\n"
            apply(MarkdownEdit.insert(text, lineEnd, lineEnd, lead + result))
        }
        aiState = aiState.copy(result = null, error = null)
    }

    // Where each part of the page is on screen, so a block let go after a drag can find the line it landed on.
    val partBounds = remember(note.id) { mutableStateMapOf<Int, Pair<Float, Float>>() }

    /** Puts the block that starts at [part] (it covers [lineCount] lines) where it was let go, and aligns a picture by how far across it landed. */
    fun dropBlock(part: skywa1ker404.absencium.ui.vault.markdown.DocPart, lineCount: Int, rootY: Float, xFraction: Float?, ref: EmbedRef?) {
        val ps = NoteDoc.split(text)
        var before = -1
        for ((j, p) in ps.withIndex()) {
            if (p.kind == part.kind && p.line == part.line) continue
            val b = partBounds[j] ?: continue
            if (rootY >= b.first && rootY <= b.second) {
                val f = ((rootY - b.first) / (b.second - b.first).coerceAtLeast(1f)).coerceIn(0f, 1f)
                before = when {
                    p.kind == PartKind.TEXT -> {
                        val n = p.text.split("\n").size
                        p.line + (f * n).toInt().coerceIn(0, n)
                    }
                    f < 0.5f -> p.line
                    p.kind == PartKind.TABLE -> p.line + NoteBlocks.tableLineCount(text, p.line)
                    else -> p.line + 1
                }
                break
            }
        }
        if (before < 0) {
            val firstTop = partBounds[0]?.first ?: 0f
            before = if (rootY < firstTop) 0 else text.split("\n").size
        }
        val (moved, at) = NoteBlocks.moveToLine(text, part.line, lineCount, before)
        var next = moved
        if (ref != null && xFraction != null && ref.widthPercent < 100) {
            val align = when {
                xFraction < 0.33f -> skywa1ker404.absencium.ui.vault.markdown.Align.START
                xFraction > 0.66f -> skywa1ker404.absencium.ui.vault.markdown.Align.END
                else -> skywa1ker404.absencium.ui.vault.markdown.Align.CENTER
            }
            next = NoteBlocks.resize(next, at, ref.widthPercent, align)
        }
        if (next != text) commit(next)
    }

    val palette = LivePalette(accent = colors.primary, muted = colors.onSurfaceVariant, codeBackground = colors.surfaceContainerHighest)

    val pageScroll = androidx.compose.foundation.rememberScrollState()
    skywa1ker404.absencium.ui.components.KeepScrollOnSelection(pageScroll, if (selStart != selEnd) selStart to selEnd else null)
    ScreenScaffold(
        title = "Note",
        onBack = { navigator.navigateUp() },
        scrollState = pageScroll,
        customTopBar = {
            // Read so the buttons refresh when the history changes.
            @Suppress("UNUSED_VARIABLE") val version = historyVersion
            Box {
            Box(Modifier.matchParentSize().pageHeaderGlass(colors.background, top = 0.9f, mid = 0.55f, midAt = 0.7f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(48.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { navigator.navigateUp() }) { Icon(AppIcons.ArrowBack, contentDescription = "Back") }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = { undo() }, enabled = history.canUndo) { Icon(AppIcons.Undo, contentDescription = "Undo") }
                IconButton(onClick = { redo() }, enabled = history.canRedo) { Icon(AppIcons.Redo, contentDescription = "Redo") }
                Box {
                    IconButton(onClick = { menuOpen = true }) { Icon(AppIcons.MoreVert, contentDescription = "More") }
                    AppMenu(expanded = menuOpen, onDismiss = { menuOpen = false }) {
                        AppMenuItem(AppIcons.Book, "Reading mode", {
                            menuOpen = false
                            scope.launch {
                                if (isDirty()) saveNow()
                                navigator.navigate(ReadingScreenDestination(noteId = note.id))
                            }
                        })
                        AppMenuItem(AppIcons.Sparkle, "Ask Absencium AI", {
                            menuOpen = false
                            scope.launch {
                                if (isDirty()) saveNow()
                                skywa1ker404.absencium.ui.AbsenciumAi.askAboutNote(appContext, note.id, cleanTitle(title))
                            }
                        })
                        AppMenuItem(AppIcons.Folder, "Link to a topic", { menuOpen = false; showTopicPicker = true })
                        AppMenuItem(AppIcons.ContentCopy, "Copy all text", {
                            menuOpen = false
                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(text))
                            skywa1ker404.absencium.ui.components.ToastBus.show("Copied the text of this note.")
                        })
                        AppMenuItem(AppIcons.Add, "Make a copy", {
                            menuOpen = false
                            scope.launch {
                                // The text and tags are copied under the same subject; attached files stay with the original.
                                val copyTitle = cleanTitle(title).let { if (it.isBlank()) "Copy" else "Copy of $it" }
                                viewModel.saveNote(0L, note.subjectId, copyTitle, text, NoteStatus.ACTIVE, note.tags)
                                skywa1ker404.absencium.ui.components.ToastBus.show("Made \"$copyTitle\". Attached files stay with the original.")
                            }
                        })
                        AppMenuItem(AppIcons.Info, "Notes info", { menuOpen = false; showInfo = true })
                        AppMenuItem(AppIcons.History, "History", {
                            menuOpen = false
                            scope.launch {
                                if (isDirty()) saveNow()
                                versions = viewModel.noteVersions(note.id)
                                showHistory = true
                            }
                        })
                        AppMenuDivider()
                        AppMenuItem(AppIcons.Share, "Share or export", { menuOpen = false; showShare = true })
                        AppMenuItem(AppIcons.Check, if (status == NoteStatus.FINISHED) "Reopen" else "Mark as finished", {
                            menuOpen = false
                            skipFlush = true
                            val next = if (status == NoteStatus.FINISHED) NoteStatus.ACTIVE else NoteStatus.FINISHED
                            scope.launch {
                                // Finished notes move to the subject's Finished / Written Notes archive.
                                viewModel.saveNote(note.id, note.subjectId, cleanTitle(title), text, next, note.tags)
                                navigator.navigateUp()
                            }
                        })
                        AppMenuDivider()
                        AppMenuItem(AppIcons.Delete, "Delete", { menuOpen = false; confirmDelete = true }, destructive = true)
                    }
                }
            }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimatedVisibility(
                    visible = panel != EditorPanel.NONE,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val s = selStart
                    val e = selEnd
                    AnimatedContent(
                        targetState = lastPanel,
                        transitionSpec = { fadeIn(tween(130)).togetherWith(fadeOut(tween(80))) },
                        label = "editorPanel",
                    ) { shown ->
                    when (shown) {
                        EditorPanel.AI -> AiPanel(
                            state = aiState.copy(
                                scopeLabel = if (hasSelection) "the selected text" else "the whole note",
                                sourceLength = sourceText.trim().length,
                                canReplace = hasSelection || parts.all { it.kind == PartKind.TEXT },
                            ),
                            prompt = aiPrompt,
                            onPrompt = { aiPrompt = it },
                            onSend = { sendCustomAi() },
                            history = aiHistory,
                            onAction = { runAiAction(it) },
                            onReplace = { applyAiResult(replace = true) },
                            onInsert = { applyAiResult(replace = false) },
                            onDiscard = { aiState = aiState.copy(result = null, error = null) },
                            onCancel = { aiJob?.cancel(); aiState = aiState.copy(running = false) },
                            onOpenHistory = { aiState = aiState.copy(result = it.result, resultReplaces = it.replaces, error = null) },
                            onOpenSettings = { navigator.navigate(AiSettingsScreenDestination) },
                            onUse = ::hideKeyboard,
                        )
                        EditorPanel.TEXT, EditorPanel.NONE -> TextPanel(
                            onWrap = { marker, placeholder -> apply(MarkdownEdit.toggleWrap(text, s, e, marker, placeholder)) },
                            onHeading = { level -> onPage { t, a, b -> MarkdownEdit.heading(t, a, b, level) } },
                            onColor = { apply(MarkdownEdit.setColor(text, s, e, it)) },
                            onSize = { apply(MarkdownEdit.setSize(text, s, e, it)) },
                            onInsert = { apply(MarkdownEdit.insert(text, s, e, it)) },
                            onDivider = { token -> onPage { t, _, b -> NoteBlocks.insertEmbed(t, b, token) } },
                            onTemplate = { insertTemplate(it) },
                            onUse = ::hideKeyboard,
                        )
                        EditorPanel.LISTS -> ListsPanel(
                            onAlign = { apply(MarkdownEdit.setAlign(text, s, e, it)) },
                            onBullet = { onPage { t, a, b -> MarkdownEdit.bullet(t, a, b) } },
                            onNumbered = { onPage { t, a, b -> MarkdownEdit.numbered(t, a, b) } },
                            onLettered = { onPage { t, a, b -> MarkdownEdit.lettered(t, a, b) } },
                            onQuote = { onPage { t, a, b -> MarkdownEdit.quote(t, a, b) } },
                            onUse = ::hideKeyboard,
                        )
                        EditorPanel.MEDIA -> MediaPanel(
                            onGallery = { panel = EditorPanel.NONE; photoPicker.launch("image/*") },
                            onCamera = { panel = EditorPanel.NONE; scanning = false; camera.launch(viewModel.prepareCameraFile()) },
                            onScan = { panel = EditorPanel.NONE; scanning = true; camera.launch(viewModel.prepareCameraFile()) },
                            onUse = ::hideKeyboard,
                        )
                        EditorPanel.RECORD -> RecordPanel(
                            recording = recorderState.recording,
                            takeReady = recorderState.takePath != null,
                            clockText = run {
                                val ms = if (recorderState.recording) recordClock else recorderState.takeMs
                                val sec = ms / 1000
                                "%d:%02d".format(sec / 60, sec % 60)
                            },
                            onRecord = { startRecord() },
                            onStop = { viewModel.stopRecording() },
                            onAdd = {
                                panel = EditorPanel.NONE
                                viewModel.addRecording(note.id) { id -> insertBlock(NoteBlocks.token(EmbedKind.AUDIO, id, 100)) }
                            },
                            onDiscard = { viewModel.discardRecording() },
                            onUse = ::hideKeyboard,
                        )
                        EditorPanel.ADD -> AddPanel(
                            onTable = { panel = EditorPanel.NONE; insertBlock(NoteBlocks.newTable(3, 3)) },
                            onDoodle = { panel = EditorPanel.NONE; doodleTarget = null; doodling = true },
                            onRecord = { panel = EditorPanel.RECORD },
                            onAudioFiles = { panel = EditorPanel.NONE; audioPicker.launch("audio/*") },
                            onLinkNote = { panel = EditorPanel.NONE; showLinkPicker = true },
                            onCodeBlock = { panel = EditorPanel.NONE; onPage { t, a, b -> MarkdownEdit.codeBlock(t, a, b) } },
                            onUse = ::hideKeyboard,
                        )
                    }
                    }
                }
                EditorToolbar(
                    panel = panel,
                    onPanel = { panel = it },
                    onCheck = { onPage { t, a, b -> MarkdownEdit.checklist(t, a, b) } },
                    onUse = ::hideKeyboard,
                )
            }
        },
    ) {
        if (message != null) {
            AppCard(modifier = Modifier.fillMaxWidth(), highlighted = true, onClick = { viewModel.clearMessage() }) {
                Text(message, style = MaterialTheme.typography.bodyMedium)
            }
        }

        BasicTextField(
            value = title,
            onValueChange = { title = it.replace("\n", " ") },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(color = colors.onSurface, fontWeight = FontWeight.Bold),
            cursorBrush = SolidColor(colors.primary),
            modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
            decorationBox = { inner ->
                Box {
                    if (title.isEmpty()) Text("Title", style = MaterialTheme.typography.titleLarge, color = colors.onSurfaceVariant.copy(alpha = 0.6f))
                    inner()
                }
            },
        )

        // Date, size and the save state in one small line; the topic is a dropdown chip under it.
        val visibleCount = remember(parts) {
            parts.filter { it.kind == PartKind.TEXT }.sumOf { LiveFormat.plan(it.text).visible.length }
        }
        val saveTint by androidx.compose.animation.animateColorAsState(
            when (saveState) {
                SaveState.SAVED -> colors.primary
                SaveState.SAVING -> colors.tertiary
                SaveState.UNSAVED -> colors.onSurfaceVariant
                SaveState.FAILED -> colors.error
            },
            animationSpec = androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
            label = "saveTint",
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = if (saveState == SaveState.FAILED) Modifier.clickable { scope.launch { saveNow() } } else Modifier,
        ) {
            Text(
                text = "$dateText  |  ${"%,d".format(visibleCount)} ${if (visibleCount == 1) "character" else "characters"}  |  ",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
            // The save state: a small dot and a word that change with a springy swap as the note saves.
            Box(modifier = Modifier.size(6.dp).pillBackground(saveTint))
            androidx.compose.animation.AnimatedContent(
                targetState = saveText,
                transitionSpec = {
                    (androidx.compose.animation.fadeIn(androidx.compose.animation.core.spring(stiffness = 400f)) +
                        androidx.compose.animation.slideInVertically(androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 400f)) { it / 2 }) togetherWith
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.spring(stiffness = 600f))
                },
                label = "saveText",
            ) { label ->
                Text(
                    text = " $label",
                    style = MaterialTheme.typography.labelSmall,
                    color = saveTint,
                )
            }
        }
        var topicMenuOpen by remember { mutableStateOf(false) }
        Box {
            Row(
                modifier = Modifier
                    .clip(skywa1ker404.absencium.ui.theme.CircleShape)
                    .background(colors.secondaryContainer.copy(alpha = 0.7f))
                    .clickable { topicMenuOpen = true }
                    .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(AppIcons.Folder, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(14.dp))
                Text(
                    topicLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSecondaryContainer,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 260.dp),
                )
                Icon(AppIcons.ExpandMore, contentDescription = "Change topic", tint = colors.onSecondaryContainer, modifier = Modifier.size(18.dp))
            }
            skywa1ker404.absencium.ui.syllabus.TopicMenu(
                expanded = topicMenuOpen,
                onDismiss = { topicMenuOpen = false },
                nodes = topicNodes,
                selectedId = topicId,
                noneLabel = "Uncategorized",
                onPick = { picked ->
                    topicMenuOpen = false
                    topicId = picked
                    viewModel.setNoteSyllabus(note.id, picked)
                },
                onOpenSyllabus = {
                    topicMenuOpen = false
                    navigator.navigate(SyllabusScreenDestination(subjectId = note.subjectId))
                },
            )
        }

        // The page: text parts are live text fields, pictures, doodles and tables are blocks between them.
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            parts.forEachIndexed { i, part ->
                when (part.kind) {
                    PartKind.TEXT -> {
                        val plan = remember(part.text) { LiveFormat.plan(part.text) }
                        val styled = remember(plan, palette.accent, palette.muted, palette.codeBackground) { buildLiveText(plan, palette) }
                        val transformation = remember(plan, styled) { liveTransformation(plan, styled) }
                        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                        val value = when {
                            i != focusPart -> TextFieldValue(part.text)
                            focusValue.text == part.text -> focusValue
                            // Keep the cursor where it was instead of sending it to the start when the two texts briefly differ.
                            else -> TextFieldValue(part.text, TextRange(focusValue.selection.start.coerceIn(0, part.text.length), focusValue.selection.end.coerceIn(0, part.text.length)))
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = { incoming ->
                                // A keyboard can send two events for one key (the text, then the cursor). Always compare with the
                                // note as it is now, never with what this field was drawn from, or the second event would be applied twice.
                                val nowParts = NoteDoc.split(text)
                                val oldPart = nowParts.getOrNull(i)?.text ?: part.text
                                var nv = incoming
                                if (nv.text != oldPart) {
                                    // A backspace that cut into a hidden marker removes the whole marker, never half of it.
                                    MarkerHeal.heal(oldPart, nv.text)?.let { nv = TextFieldValue(it.text, TextRange(it.cursor)) }
                                    // A line break inside styled text must not split the style's markers across two lines.
                                    MarkerHeal.keepStylesWhole(oldPart, incoming.text)?.let { nv = TextFieldValue(it.text, TextRange(it.cursor)) }
                                    val before = Edited(text, selStart, selEnd)
                                    text = NoteDoc.replacePart(text, nowParts, i, nv.text)
                                    history.record(before, AppClock.millis(), false)
                                    historyVersion++
                                }
                                focusPart = i
                                focusValue = nv
                                val afterParts = NoteDoc.split(text)
                                selStart = NoteDoc.globalOffset(afterParts, i, nv.selection.min.coerceAtMost(nv.text.length))
                                selEnd = NoteDoc.globalOffset(afterParts, i, nv.selection.max.coerceAtMost(nv.text.length))
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface, lineHeight = TextUnit.Unspecified),
                            cursorBrush = SolidColor(colors.primary),
                            visualTransformation = transformation,
                            onTextLayout = { layout = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = if (parts.size == 1) 240.dp else 24.dp)
                                .focusRequester(focuserFor(i))
                                .onGloballyPositioned { c ->
                                    val y = c.positionInRoot().y
                                    partBounds[i] = y to y + c.size.height
                                }
                                .onPreviewKeyEvent { ev ->
                                    // Backspace at the very start of a line that follows a picture, doodle, recording or table removes that block.
                                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.Backspace && value.selection.collapsed && value.selection.start == 0 && i > 0) {
                                        val nowParts = NoteDoc.split(text)
                                        val prev = nowParts.getOrNull(i - 1)
                                        if (prev != null && prev.kind != PartKind.TEXT) {
                                            val next = if (prev.kind == PartKind.EMBED) NoteBlocks.remove(text, prev.line)
                                            else text.substring(0, prev.start) + text.substring((prev.end + 1).coerceAtMost(text.length))
                                            commit(next, prev.start, prev.start)
                                            true
                                        } else false
                                    } else false
                                }
                                .onFocusChanged {
                                    if (it.isFocused && focusPart != i) {
                                        focusPart = i
                                        focusValue = TextFieldValue(part.text, TextRange(0))
                                        selStart = NoteDoc.globalOffset(parts, i, 0)
                                        selEnd = selStart
                                    }
                                }
                                .pointerInput(plan) {
                                    // A tap on a check box flips it; a tap on a [[link]] opens that note. Everything else is left to the field.
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                        val up = waitForUpOrCancellation(PointerEventPass.Initial) ?: return@awaitEachGesture
                                        if (up.uptimeMillis - down.uptimeMillis > 350) return@awaitEachGesture
                                        val result = layout ?: return@awaitEachGesture
                                        val at = result.getOffsetForPosition(up.position).coerceIn(0, plan.visible.length)
                                        val check = plan.styles.firstOrNull { it.kind == EditKind.MARKER && (it.arg == 2 || it.arg == 3) && at >= it.start && at < it.end }
                                        if (check != null) {
                                            val line = plan.visible.substring(0, at).count { it == '\n' }
                                            commit(NoteDoc.replacePart(text, parts, i, MarkdownEdit.toggleCheckboxLine(part.text, line)), selStart, selEnd, force = true)
                                            return@awaitEachGesture
                                        }
                                        val link = plan.styles.firstOrNull { it.kind == EditKind.LINK && at > it.start && at < it.end }
                                        if (link != null) openLink(plan.visible.substring(link.start, link.end))
                                    }
                                },
                            decorationBox = { inner ->
                                Box {
                                    if (text.isEmpty() && i == 0) Text("Start writing…", style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant.copy(alpha = 0.6f))
                                    inner()
                                }
                            },
                        )
                    }

                    PartKind.EMBED -> {
                        val ref = EmbedRef.parse(part.text)
                        if (ref != null) {
                            val attachment = attachments.firstOrNull { it.id == ref.id }
                            EmbedBlock(
                                ref = ref,
                                attachment = attachment,
                                version = 0,
                                actions = EmbedActions(
                                    onResize = { w, a -> commit(NoteBlocks.resize(text, part.line, w, a)) },
                                    onMove = { d -> commit(NoteBlocks.move(text, part.line, d).first) },
                                    onDrop = { y, xf -> dropBlock(part, 1, y, xf, ref) },
                                    onRemove = { commit(NoteBlocks.remove(text, part.line)) },
                                    onView = { viewing = attachment },
                                    onCrop = { cropping = attachment },
                                    onDraw = { doodleTarget = attachment; doodling = true },
                                    onExtract = { attachment?.let { viewModel.askExtract(it) } },
                                    onDelete = {
                                        commit(NoteBlocks.remove(text, part.line))
                                        attachment?.let { viewModel.deleteAttachment(it) }
                                    },
                                ),
                            )
                        }
                    }

                    PartKind.TABLE -> {
                        val tableLines = part.text.split("\n").size
                        TableBlock(
                            text = part.text,
                            modifier = Modifier.onGloballyPositioned { c ->
                                val y = c.positionInRoot().y
                                partBounds[i] = y to y + c.size.height
                            },
                            actions = TableActions(
                                onEdit = { tableStart = part.start },
                                onSetRows = { rows -> commit(NoteBlocks.setTableRows(text, part.line, rows)) },
                                onAddColumn = { commit(NoteBlocks.addColumn(text, part.line, 99)) },
                                onRemoveColumn = {
                                    val width = skywa1ker404.absencium.ui.vault.markdown.TableGrid.parse(part.text).maxOf { it.size }
                                    commit(NoteBlocks.deleteColumn(text, part.line, width - 1))
                                },
                                onMove = { d ->
                                    val before = if (d < 0) (part.line - 1).coerceAtLeast(0) else part.line + tableLines + 1
                                    commit(NoteBlocks.moveToLine(text, part.line, tableLines, before).first)
                                },
                                onDrop = { y -> dropBlock(part, tableLines, y, null, null) },
                                onRemove = {
                                    val cut = (part.end + 1).coerceAtMost(text.length)
                                    commit(text.substring(0, part.start) + text.substring(cut))
                                },
                            ),
                        )
                    }
                }
                // Between two blocks there is no line to type on; a thin strip adds one.
                val next = parts.getOrNull(i + 1)
                if (part.kind != PartKind.TEXT && next != null && next.kind != PartKind.TEXT) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                commit(text.substring(0, part.end) + "\n" + text.substring(part.end), part.end + 1, part.end + 1)
                            },
                    )
                }
            }
        }
        linkProblem?.let { HintText(it) }

        // "Ask AI to..." under the page: a short list of the common writing actions; the answer opens in the AI panel.
        var askMenu by remember { mutableStateOf(false) }
        Box(modifier = Modifier.padding(top = 4.dp)) {
            Row(
                modifier = Modifier
                    .clip(pillShape())
                    .border(1.dp, colors.outline, pillShape())
                    .clickable { hideKeyboard(); askMenu = true }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(AppIcons.AutoAwesome, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                Text("Ask AI to...", style = MaterialTheme.typography.labelLarge, color = colors.primary)
            }
            AppMenu(expanded = askMenu, onDismiss = { askMenu = false }) {
                listOf(AiAction.CONTINUE to "Continue writing", AiAction.POLISH to "Improve writing", AiAction.SUMMARISE to "Summarize", AiAction.GRAMMAR to "Fix spelling and grammar").forEach { (action, label) ->
                    AppMenuItem(action.icon(), label, {
                        askMenu = false
                        panel = EditorPanel.AI
                        runAiAction(action)
                    })
                }
            }
        }

        // Tapping the empty space under the page puts the cursor at the end.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    val ps = NoteDoc.split(text)
                    val i = NoteDoc.nearestText(ps, ps.lastIndex)
                    refocus(text, ps[i].end + if (ps[i].synthetic) 1 else 0, ps[i].end + if (ps[i].synthetic) 1 else 0)
                    runCatching { focuserFor(i).requestFocus() }
                },
        )

        // Notes that link here.
        val mentionedIn = remember(otherNotes, note.title) {
            if (note.title.isBlank()) emptyList() else otherNotes.filter { it.bodyText.contains("[[${note.title}]]", ignoreCase = true) }
        }
        if (mentionedIn.isNotEmpty()) {
            Text("Linked from", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mentionedIn.forEach { other ->
                    ExpressiveChip(
                        selected = false,
                        onClick = { navigator.navigate(NoteEditorScreenDestination(noteId = other.id)) },
                        label = { Text(other.title.ifBlank { UNTITLED }) },
                    )
                }
            }
        }

        // Photos that belong to the note but are not on the page (for example those added when the note was made).
        val onPage = remember(text) { usedEmbeds.findAll(text).mapNotNull { it.groupValues[1].toLongOrNull() }.toSet() }
        val onPageAudio = remember(text) { usedAudio.findAll(text).mapNotNull { it.groupValues[1].toLongOrNull() }.toSet() }
        val loose = attachments.filter { (it.kind == AttachmentKind.IMAGE || it.kind == AttachmentKind.SKETCH) && it.id !in onPage }
        if (loose.isNotEmpty()) {
            Text("Not on the page yet. Tap a picture for its options.", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(loose, key = { it.id }) { photo ->
                    PhotoThumb(
                        path = photo.filePath,
                        onClick = { attachmentMenu = photo },
                        onRemove = { viewModel.deleteAttachment(photo) },
                    )
                }
            }
        }

        // Recordings that are not on the page yet, and files attached to the note. Each opens an icon menu.
        val looseAudio = attachments.filter { it.kind == AttachmentKind.AUDIO && it.id !in onPageAudio }
        if (looseAudio.isNotEmpty()) {
            Text("Recordings. Tap one for its options.", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                looseAudio.forEach { a ->
                    ExpressiveChip(selected = false, onClick = { attachmentMenu = a }, label = { Text(a.displayName) })
                }
            }
        }
        val files = attachments.filter { it.kind == AttachmentKind.DOCUMENT }
        if (files.isNotEmpty()) {
            Text("Files", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                files.forEach { f ->
                    ExpressiveChip(selected = false, onClick = { attachmentMenu = f }, label = { Text(f.displayName) })
                }
            }
        }

        attachmentMenu?.let { a ->
            val kind = skywa1ker404.absencium.data.ocr.FileKind.of(a.mimeType, a.displayName)
            IconMenu(
                title = a.displayName,
                onDismiss = { attachmentMenu = null },
                actions = buildList {
                    when (a.kind) {
                        AttachmentKind.IMAGE, AttachmentKind.SKETCH -> {
                            val embed = if (a.kind == AttachmentKind.SKETCH) EmbedKind.DOODLE else EmbedKind.IMAGE
                            add(MenuAction("Put on page", AppIcons.Add) { insertBlock(NoteBlocks.token(embed, a.id, 100)) })
                            add(MenuAction("View", AppIcons.Fullscreen) { viewing = a })
                            if (a.kind == AttachmentKind.IMAGE) add(MenuAction("Edit", AppIcons.Crop) { cropping = a })
                            if (a.kind == AttachmentKind.SKETCH) add(MenuAction("Draw on it", AppIcons.Brush) { doodleTarget = a; doodling = true })
                            if (a.kind == AttachmentKind.IMAGE) add(MenuAction("Extract text", AppIcons.ExtractText) { viewModel.askExtract(a) })
                        }
                        AttachmentKind.AUDIO -> {
                            add(MenuAction("Put on page", AppIcons.Add) { insertBlock(NoteBlocks.token(EmbedKind.AUDIO, a.id, 100)) })
                            add(MenuAction("Turn into text", AppIcons.Transcribe) { viewModel.askExtract(a) })
                        }
                        else -> {
                            add(
                                MenuAction("Open", AppIcons.Description) {
                                    if (kind == skywa1ker404.absencium.data.ocr.FileKind.PDF) pdfOpen = a else linkProblem = openAttachment(appContext, a)
                                },
                            )
                            if (kind != skywa1ker404.absencium.data.ocr.FileKind.OTHER) add(MenuAction("Extract text", AppIcons.ExtractText) { viewModel.askExtract(a) })
                            add(MenuAction("Open in another app", AppIcons.OpenInNew) { linkProblem = openAttachment(appContext, a) })
                        }
                    }
                    add(MenuAction("Delete", AppIcons.Delete, destructive = true) { viewModel.deleteAttachment(a) })
                },
            )
        }

        pdfOpen?.let { a ->
            PdfViewerDialog(
                path = a.filePath,
                name = a.displayName,
                onClose = { pdfOpen = null },
                onExtract = { viewModel.askExtract(a) },
                onOpenElsewhere = { linkProblem = openAttachment(appContext, a) },
            )
        }

        when (val ui = extractUi) {
            is VaultViewModel.ExtractUi.Choosing -> ExtractChoiceDialog(
                fileName = ui.attachment.displayName,
                kind = skywa1ker404.absencium.data.ocr.FileKind.of(ui.attachment.mimeType, ui.attachment.displayName),
                aiReady = viewModel.aiReadyForExtract(),
                onConfirm = { viewModel.runExtract(ui.attachment) },
                onDismiss = { viewModel.dismissExtract() },
            )
            is VaultViewModel.ExtractUi.Running -> ExtractRunningDialog(step = ui.step, onCancel = { viewModel.cancelExtract() })
            is VaultViewModel.ExtractUi.Done -> ExtractResultDialog(
                title = "Text from ${ui.title}",
                text = ui.text,
                acceptLabel = "Add to the note",
                acceptIcon = AppIcons.Add,
                onAccept = { picked ->
                    viewModel.dismissExtract()
                    val at = selEnd.coerceIn(0, text.length)
                    val lead = if (at == 0 || text[at - 1] == '\n') "" else "\n"
                    apply(MarkdownEdit.insert(text, at, at, lead + picked + "\n"))
                },
                onDismiss = { viewModel.dismissExtract() },
            )
            is VaultViewModel.ExtractUi.Problem -> ExtractProblemDialog(
                message = ui.message,
                setupMissing = ui.setupMissing,
                onOpenSettings = { navigator.navigate(AiSettingsScreenDestination) },
                onDismiss = { viewModel.dismissExtract() },
            )
            VaultViewModel.ExtractUi.Idle -> Unit
        }

        viewing?.let { a ->
            PhotoPreviewDialog(paths = listOf(a.filePath), startIndex = 0, onBack = { viewing = null })
        }

        cropping?.let { a ->
            PhotoCropDialog(
                path = a.filePath,
                newFile = viewModel::newPictureFile,
                onCancel = { cropping = null },
                onDone = { file ->
                    viewModel.replaceAttachmentFile(a, file)
                    cropping = null
                },
            )
        }

        if (doodling) {
            val target = doodleTarget
            DoodleDialog(
                existingPath = target?.filePath,
                onCancel = { doodling = false; doodleTarget = null },
                onDone = { bitmap ->
                    doodling = false
                    doodleTarget = null
                    viewModel.saveDoodle(note.id, target, bitmap) { id ->
                        if (target == null) insertBlock(NoteBlocks.token(EmbedKind.DOODLE, id, 100))
                    }
                },
            )
        }

        tableStart?.let { start ->
            val part = parts.firstOrNull { it.kind == PartKind.TABLE && it.start == start }
            if (part == null) {
                tableStart = null
            } else {
                TableEditorDialog(
                    text = part.text,
                    onCancel = { tableStart = null },
                    onDone = { built ->
                        tableStart = null
                        commit(text.substring(0, part.start) + built + text.substring(part.end))
                    },
                    onDeleteTable = {
                        tableStart = null
                        val cut = (part.end + 1).coerceAtMost(text.length)
                        commit(text.substring(0, part.start) + text.substring(cut))
                    },
                )
            }
        }

        ShareHost(viewModel)
        if (showShare) {
            ShareFormatDialog(
                onPick = { format, theme ->
                    showShare = false
                    // What is on screen, even if the automatic save has not run yet.
                    val current = note.copy(title = cleanTitle(title), bodyText = text)
                    viewModel.share(listOf(current), format, theme)
                },
                onDismiss = { showShare = false },
            )
        }

        if (showLinkPicker) {
            LinkNoteDialog(
                notes = otherNotes,
                onPick = { picked ->
                    showLinkPicker = false
                    apply(MarkdownEdit.insert(text, selStart, selEnd, "[[$picked]]"))
                },
                onDismiss = { showLinkPicker = false },
            )
        }

        if (showHistory) {
            val stamp = DateTimeFormatter.ofPattern("d MMM, HH:mm")
            AlertDialog(
                onDismissRequest = { showHistory = false },
                shape = RoundedCornerShape(28.dp),
                title = { Text("History") },
                text = {
                    if (versions.isEmpty()) {
                        Text("No earlier text yet. Each time you save a change, the text before it is kept here (the last 20).")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                            versions.forEach { v ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stamp.format(Instant.ofEpochMilli(v.savedAt).atZone(AppClock.zone())), style = MaterialTheme.typography.titleSmall)
                                        Text(v.bodyText.trim().replace("\n", " ").take(80).ifBlank { "(empty)" }, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    }
                                    TextButton(onClick = {
                                        showHistory = false
                                        skipFlush = true
                                        // The current text is kept as a version by the save itself; the note then closes with the old text back.
                                        scope.launch {
                                            viewModel.saveNote(note.id, note.subjectId, v.title, v.bodyText, status, note.tags)
                                            navigator.navigateUp()
                                        }
                                    }) { Text("Restore") }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Close") } },
            )
        }

        if (showInfo) {
            val subjectName = vault?.subjects.orEmpty().firstOrNull { it.id == note.subjectId }?.name ?: "Unknown"
            val words = text.split(Regex("\\s+")).count { it.isNotEmpty() }
            val edited = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm").format(Instant.ofEpochMilli(maxOf(note.updatedAt, note.createdDate)).atZone(AppClock.zone()))
            AlertDialog(
                onDismissRequest = { showInfo = false },
                shape = RoundedCornerShape(28.dp),
                title = { Text("Notes info") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        InfoLine("Subject", subjectName)
                        InfoLine("Category", topicLabel)
                        InfoLine("Created", dateText)
                        InfoLine("Last edited", edited)
                        InfoLine("Characters", "%,d".format(text.length))
                        InfoLine("Words", "%,d".format(words))
                        InfoLine("Status", status.name.lowercase().replaceFirstChar { it.uppercase() })
                        InfoLine("Pictures", attachments.count { it.kind == AttachmentKind.IMAGE || it.kind == AttachmentKind.SKETCH }.toString())
                    }
                },
                confirmButton = { TextButton(onClick = { showInfo = false }) { Text("Close") } },
            )
        }

        if (showTopicPicker) {
            SyllabusPickerDialog(
                nodes = topicNodes,
                current = topicId,
                onPick = { picked ->
                    topicId = picked
                    viewModel.setNoteSyllabus(note.id, picked)
                    showTopicPicker = false
                },
                onDismiss = { showTopicPicker = false },
                onOpenSyllabus = {
                    showTopicPicker = false
                    navigator.navigate(SyllabusScreenDestination(subjectId = note.subjectId))
                },
            )
        }
        if (showLanguages) LanguagePickerDialog(current = "English", onPick = { translateInto(it) }, onDismiss = { showLanguages = false })
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete this note?") },
                text = { Text("${cleanTitle(title)} moves to the Trash in the Vault. You can restore it from there for 30 days.") },
                confirmButton = {
                    TextButton(onClick = {
                        skipFlush = true
                        confirmDelete = false
                        viewModel.deleteNote(note)
                        navigator.navigateUp()
                    }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
            )
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 16.dp))
    }
}
