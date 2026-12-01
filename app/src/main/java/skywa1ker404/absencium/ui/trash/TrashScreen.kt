package skywa1ker404.absencium.ui.trash

import skywa1ker404.absencium.ui.components.emptyCard
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import skywa1ker404.absencium.data.trash.TrashKind
import skywa1ker404.absencium.ui.components.ExpressiveEmptyState
import skywa1ker404.absencium.ui.components.bounceIn
import skywa1ker404.absencium.ui.components.hueFor
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.vault.CardChip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import skywa1ker404.absencium.ui.components.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import skywa1ker404.absencium.AppContainer
import skywa1ker404.absencium.data.trash.TrashItem
import skywa1ker404.absencium.data.trash.TrashRepository
import skywa1ker404.absencium.logging.DebugLogger
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.ExpressiveChip
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.MessageCard
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.ScreenScaffold
import skywa1ker404.absencium.ui.containerViewModel

class TrashViewModel(container: AppContainer) : ViewModel() {

    private val repository = container.trashRepository

    /** Null until the first read finishes. */
    val items: StateFlow<List<TrashItem>?> = repository.items
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun restore(item: TrashItem) = run("restore it") {
        repository.restore(item)
        _message.value = "Restored \"${item.title}\"."
    }

    suspend fun attachmentsOf(item: TrashItem): List<String> =
        try { repository.attachmentsOf(item) } catch (e: CancellationException) { throw e } catch (e: Exception) { emptyList() }

    fun purge(item: TrashItem) = run("delete it") {
        repository.purge(item)
        _message.value = "Deleted \"${item.title}\" for good."
    }

    fun restoreAll(all: List<TrashItem>) = run("restore everything") {
        all.forEach { repository.restore(it) }
        _message.value = "Restored ${all.size} ${if (all.size == 1) "item" else "items"}."
    }

    fun emptyTrash() = run("empty the Trash") {
        repository.emptyTrash(items.value.orEmpty())
        _message.value = "The Trash is empty."
    }

    private fun run(action: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DebugLogger.e("Trash", "Could not $action", e)
                _message.value = "Could not $action."
            }
        }
    }
}

/** Deleted entries, exams, holidays and lectures. They can be restored for 30 days, then they are removed for good. */
@Destination<RootGraph>
@Composable
fun TrashScreen(navigator: DestinationsNavigator) {
    val viewModel = containerViewModel { TrashViewModel(it) }
    val items by viewModel.items.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var confirmEmpty by remember { mutableStateOf(false) }
    var confirmPurge by remember { mutableStateOf<TrashItem?>(null) }
    // The item whose contents are open. Kept by key so the preview closes by itself once the item is restored or deleted.
    var previewKey by remember { mutableStateOf<String?>(null) }
    var kindFilter by remember { mutableStateOf<TrashKind?>(null) }
    val everything = items
    // The filter lets go by itself once nothing of that kind is left.
    val activeKind = kindFilter?.takeIf { k -> everything.orEmpty().any { it.kind == k } }
    val list = if (activeKind == null) everything else everything?.filter { it.kind == activeKind }

    ScreenScaffold(title = "Trash", onBack = { navigator.navigateUp() }, largeTitle = true) {
        HintText("Items are removed for good after ${TrashRepository.RETENTION_DAYS} days. Tap one to see what is in it.")
        message?.let { MessageCard(it) }
        if (list != null && list.isEmpty()) {
            ExpressiveEmptyState(
                icon = AppIcons.Delete,
                title = "The Trash is empty",
                text = "Entries, exams, holidays and lectures you delete wait here for ${TrashRepository.RETENTION_DAYS} days.",
                modifier = Modifier.emptyCard(),
            )
        }
        val kinds = everything.orEmpty().groupingBy { it.kind }.eachCount()
        if (kinds.size > 1) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressiveChip(selected = activeKind == null, onClick = { kindFilter = null }, label = { Text("All ${everything.orEmpty().size}") })
                TrashKind.entries.filter { it in kinds }.forEach { k ->
                    ExpressiveChip(selected = activeKind == k, onClick = { kindFilter = k }, label = { Text("${k.label} ${kinds[k]}") })
                }
            }
        }
        if (!list.isNullOrEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                PillButton(text = "Restore all (${list.size})", compact = true, onClick = { viewModel.restoreAll(list) })
                PillButton(text = "Empty the Trash", tonal = true, compact = true, onClick = { confirmEmpty = true })
            }
        }
        list.orEmpty().forEachIndexed { index, item ->
            androidx.compose.runtime.key(item.key) {
                val hue = hueFor(item.kind.ordinal.toLong())
                val left = TrashRepository.daysLeft(item.deletedAt)
                val colors = MaterialTheme.colorScheme
                AppCard(
                    modifier = Modifier.fillMaxWidth().bounceIn((index * 40).coerceAtMost(240)),
                    container = hue.container.copy(alpha = 0.7f),
                    onClick = { previewKey = item.key },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(colors.surface.copy(alpha = 0.9f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = when (item.kind) {
                                    TrashKind.NOTE -> AppIcons.Description
                                    TrashKind.EXAM -> AppIcons.Quiz
                                    TrashKind.HOLIDAY -> AppIcons.CalendarMonth
                                    TrashKind.LECTURE -> AppIcons.Schedule
                                },
                                contentDescription = null,
                                tint = hue.accent,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = hue.onContainer, maxLines = 2)
                            Text(
                                text = listOf(item.kind.label, item.detail).filter { it.isNotBlank() }.joinToString(" \u00b7 "),
                                style = MaterialTheme.typography.bodySmall,
                                color = hue.onContainer.copy(alpha = 0.75f),
                                maxLines = 1,
                            )
                        }
                        // Few days left is the one thing worth a warning colour.
                        CardChip(
                            text = "$left ${if (left == 1) "day" else "days"} left",
                            color = if (left <= 3) colors.error else hue.onContainer,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                        PillButton(text = "Restore", compact = true, onClick = { viewModel.restore(item) })
                        PillButton(text = "Delete for good", compact = true, tonal = true, onClick = { confirmPurge = item })
                    }
                }
            }
        }
    }

    everything?.firstOrNull { it.key == previewKey }?.let { item ->
        TrashPreview(
            item = item,
            attachments = { viewModel.attachmentsOf(item) },
            onClose = { previewKey = null },
            onRestore = { previewKey = null; viewModel.restore(item) },
            onDelete = { previewKey = null; confirmPurge = item },
        )
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Empty the Trash?") },
            text = { Text("Everything in the Trash is deleted for good, with the photos and files of the deleted entries. This cannot be undone.") },
            confirmButton = { TextButton(onClick = { confirmEmpty = false; viewModel.emptyTrash() }) { Text("Empty") } },
            dismissButton = { TextButton(onClick = { confirmEmpty = false }) { Text("Cancel") } },
        )
    }
    confirmPurge?.let { item ->
        AlertDialog(
            onDismissRequest = { confirmPurge = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Delete \"${item.title}\" for good?") },
            text = { Text("It cannot be restored after this.") },
            confirmButton = { TextButton(onClick = { confirmPurge = null; viewModel.purge(item) }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmPurge = null }) { Text("Cancel") } },
        )
    }
}

/** What a deleted item holds, so it can be checked before it is restored or deleted for good. Nothing here can be edited. */
@Composable
private fun TrashPreview(
    item: TrashItem,
    attachments: suspend () -> List<String>,
    onClose: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    // The dialog opens once the attached files are known, so it never grows after it is on screen.
    val loaded by androidx.compose.runtime.produceState<List<String>?>(null, item.key) { value = attachments() }
    val files = loaded ?: return
    val colors = MaterialTheme.colorScheme
    val left = TrashRepository.daysLeft(item.deletedAt)
    AlertDialog(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(28.dp),
        title = { Text(item.title, maxLines = 3) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "${item.kind.label}  \u00b7  $left ${if (left == 1) "day" else "days"} left in the Trash",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                )
                item.facts.forEach { (label, value) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface.copy(alpha = 0.75f), modifier = Modifier.width(92.dp))
                        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
                    }
                }
                if (item.body.isNotBlank()) {
                    Text(
                        if (item.kind == TrashKind.EXAM) "Syllabus notes" else "Text",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface.copy(alpha = 0.75f),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    if (item.kind == TrashKind.NOTE) {
                        // The same formatted view the note page uses, read-only: a trashed note is looked at here, never edited.
                        skywa1ker404.absencium.ui.vault.MarkdownPreview(text = item.body, onToggleCheck = {}, onOpenLink = {})
                    } else {
                        Text(item.body, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                    }
                } else if (item.kind == TrashKind.NOTE && files.isEmpty()) {
                    HintText("This entry has no text.")
                }
                if (files.isNotEmpty()) {
                    Text("Attached files", style = MaterialTheme.typography.labelLarge, color = colors.onSurface.copy(alpha = 0.75f), modifier = Modifier.padding(top = 6.dp))
                    files.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface) }
                }
                PillButton(text = "Delete for good", compact = true, tonal = true, onClick = onDelete, modifier = Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = { TextButton(onClick = onRestore) { Text("Restore") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}
