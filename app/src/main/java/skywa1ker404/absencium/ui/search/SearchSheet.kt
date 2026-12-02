package skywa1ker404.absencium.ui.search

import skywa1ker404.absencium.ui.theme.pillShape
import skywa1ker404.absencium.ui.theme.pillBackground
import skywa1ker404.absencium.ui.components.ExpressiveEmptyState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import skywa1ker404.absencium.ui.theme.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import skywa1ker404.absencium.ui.theme.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import skywa1ker404.absencium.ui.components.AppTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import skywa1ker404.absencium.ui.components.OverlayStage
import skywa1ker404.absencium.ui.components.PopupShell
import skywa1ker404.absencium.ui.components.sheetContainerColor
import skywa1ker404.absencium.ui.components.sheetScrimColor
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import skywa1ker404.absencium.data.calendar.CalendarData
import skywa1ker404.absencium.data.db.ExamEntity
import skywa1ker404.absencium.data.db.GuideEntity
import skywa1ker404.absencium.data.db.FlashcardEntity
import skywa1ker404.absencium.data.db.NoteEntity
import skywa1ker404.absencium.data.db.SyllabusNodeEntity
import skywa1ker404.absencium.domain.FuzzySearch
import skywa1ker404.absencium.domain.pretty
import skywa1ker404.absencium.ui.calendar.subjectColor
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.SectionTitle
import skywa1ker404.absencium.ui.containerViewModel
import skywa1ker404.absencium.ui.icons.AppIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_PER_GROUP = 8

private data class SearchResults(
    val notes: List<NoteEntity> = emptyList(),
    val guides: List<GuideEntity> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val topics: List<SyllabusNodeEntity> = emptyList(),
    val cards: List<FlashcardEntity> = emptyList(),
) {
    val isEmpty: Boolean get() = notes.isEmpty() && guides.isEmpty() && exams.isEmpty() && topics.isEmpty() && cards.isEmpty()
}

/** Only the start of a very long note is scored, so one huge note cannot stall the search. */
private const val MAX_SCORED_BODY = 20_000

private fun <T> List<T>.ranked(score: (T) -> Int): List<T> =
    map { it to score(it) }.filter { it.second > 0 }.sortedByDescending { it.second }.map { it.first }.take(MAX_PER_GROUP)

/**
 * Global search over typed note text and titles, guide and PDF titles, and exams. Matching is
 * forgiving of typos. Opening a note edits it, a guide opens in a PDF viewer, and an exam shows its details.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchSheet(
    calendar: CalendarData?,
    onDismiss: () -> Unit,
    onOpenNote: (NoteEntity) -> Unit,
    onOpenGuide: (GuideEntity) -> Unit,
    onOpenExam: (ExamEntity) -> Unit,
    onOpenTopic: (SyllabusNodeEntity) -> Unit = {},
    onOpenFlashcards: () -> Unit = {},
) {
    val viewModel = containerViewModel { SearchViewModel(it) }
    val index by viewModel.index.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val colors = MaterialTheme.colorScheme
    val subjectNames = calendar?.subjects?.associate { it.id to it.name }.orEmpty()
    val exams = calendar?.exams.orEmpty()

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // The last words searched are kept only while the app is open (never written to the phone) and offered again as chips.
    val latestQuery by rememberUpdatedState(query)
    DisposableEffect(Unit) { onDispose { RecentSearches.add(latestQuery) } }

    val results by produceState(SearchResults(), query, index, exams) {
        val text = query.trim()
        value = if (text.isEmpty()) {
            SearchResults()
        } else {
            // Wait for a pause in typing: each key restarts this block, so a fast typist never scores big notes per letter.
            kotlinx.coroutines.delay(180)
            withContext(Dispatchers.Default) {
                SearchResults(
                    notes = index.notes.ranked { note ->
                        // A title match counts double over a match somewhere in the body.
                        maxOf(
                            FuzzySearch.score(text, note.title) * 2,
                            FuzzySearch.score(text, note.bodyText.take(MAX_SCORED_BODY)),
                            // Tags and the subject's name find a note too.
                            FuzzySearch.score(text, note.tags),
                            FuzzySearch.score(text, subjectNames[note.subjectId].orEmpty()) / 2,
                        )
                    },
                    guides = index.guides.ranked { FuzzySearch.score(text, it.fileName) },
                    topics = index.topics.ranked { node ->
                        maxOf(FuzzySearch.score(text, node.title) * 2, FuzzySearch.score(text, node.details.orEmpty().take(MAX_SCORED_BODY)))
                    },
                    cards = index.cards.ranked { card -> maxOf(FuzzySearch.score(text, card.front) * 2, FuzzySearch.score(text, card.back)) },
                    exams = exams.ranked { exam ->
                        maxOf(
                            FuzzySearch.score(text, exam.title),
                            FuzzySearch.score(text, subjectNames[exam.subjectId].orEmpty()),
                        )
                    },
                )
            }
        }
    }

    val searchFocus = androidx.compose.ui.platform.LocalFocusManager.current
    PopupShell(onDismissRequest = onDismiss, scrollable = false, dismissOnOutsideTap = true) {
        OverlayStage {
        Column(
            modifier = Modifier
                .fillMaxHeight(0.9f)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search notes, PDFs, exams, topics, cards", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(AppIcons.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                // The results show as you type; Search on the keyboard just puts the keyboard away so all of them can be seen.
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { RecentSearches.add(query); searchFocus.clearFocus() }),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    query.isBlank() -> ExpressiveEmptyState(AppIcons.Search, "Search everything", "Search notes, study material and subjects.", suggestions = (RecentSearches.items.ifEmpty { listOf("Syllabus", "Exam", "Notes", "Guide") }).map { word -> word to { query = word } })
                    results.isEmpty -> ExpressiveEmptyState(AppIcons.Search, "No matches", "Nothing found for \"${query.trim()}\". Try another word.")
                }

                if (results.notes.isNotEmpty()) {
                    SectionTitle("Notes")
                    results.notes.forEach { note ->
                        ResultCard(
                            title = note.title,
                            subtitle = (subjectNames[note.subjectId] ?: "Unknown subject") +
                                if (note.status == skywa1ker404.absencium.data.db.NoteStatus.DRAFT) " · Draft" else "",
                            dotColor = subjectColor(note.subjectId),
                            snippet = matchSnippet(note.bodyText, query.trim()),
                            onClick = {
                                onDismiss()
                                onOpenNote(note)
                            },
                        )
                    }
                }
                if (results.guides.isNotEmpty()) {
                    SectionTitle("Study material")
                    results.guides.forEach { guide ->
                        ResultCard(
                            title = guide.fileName,
                            subtitle = subjectNames[guide.subjectId] ?: "Unknown subject",
                            dotColor = subjectColor(guide.subjectId),
                            onClick = {
                                onDismiss()
                                onOpenGuide(guide)
                            },
                        )
                    }
                }
                if (results.topics.isNotEmpty()) {
                    SectionTitle("Syllabus")
                    results.topics.forEach { node ->
                        ResultCard(
                            title = node.title,
                            subtitle = subjectNames[node.subjectId] ?: "Unknown subject",
                            dotColor = subjectColor(node.subjectId),
                            snippet = node.details?.let { matchSnippet(it, query.trim()) },
                            onClick = {
                                onDismiss()
                                onOpenTopic(node)
                            },
                        )
                    }
                }
                if (results.cards.isNotEmpty()) {
                    SectionTitle("Flashcards")
                    results.cards.forEach { card ->
                        ResultCard(
                            title = card.front.lineSequence().firstOrNull().orEmpty().take(120),
                            subtitle = card.back.lineSequence().firstOrNull().orEmpty().take(120),
                            dotColor = subjectColor(card.subjectId ?: 0L),
                            onClick = {
                                onDismiss()
                                onOpenFlashcards()
                            },
                        )
                    }
                }
                if (results.exams.isNotEmpty()) {
                    SectionTitle("Exams")
                    results.exams.forEach { exam ->
                        ResultCard(
                            title = exam.title,
                            subtitle = "${subjectNames[exam.subjectId] ?: "Unknown subject"} · ${exam.date.pretty()}",
                            dotColor = subjectColor(exam.subjectId),
                            onClick = {
                                onDismiss()
                                onOpenExam(exam)
                            },
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ResultCard(title: String, subtitle: String, dotColor: Color, onClick: () -> Unit, snippet: String? = null) {
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .pillBackground(dotColor),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (snippet != null) {
                    Text(
                        snippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

/** Words searched since the app started, newest first, at most six; kept in memory only. */
internal object RecentSearches {
    val items = androidx.compose.runtime.mutableStateListOf<String>()

    fun add(raw: String) {
        val word = raw.trim()
        if (word.length < 2) return
        items.removeAll { it.equals(word, ignoreCase = true) }
        items.add(0, word)
        while (items.size > 6) items.removeAt(items.size - 1)
    }
}

/**
 * The words around the first place the search text appears in a note's text, so a result shows why it matched.
 * Null when the text is not found as typed (a title, tag or typo-tolerant match has nothing to show) or is empty.
 */
internal fun matchSnippet(body: String, query: String, around: Int = 40): String? {
    if (query.isBlank() || body.isBlank()) return null
    val at = body.take(MAX_SCORED_BODY).indexOf(query, ignoreCase = true)
    if (at < 0) return null
    val from = (at - around).coerceAtLeast(0)
    val to = (at + query.length + around).coerceAtMost(body.length)
    val piece = body.substring(from, to).replace(Regex("[#*_>`\\[\\]]"), "").replace(Regex("\\s+"), " ").trim()
    return (if (from > 0) "\u2026" else "") + piece + (if (to < body.length) "\u2026" else "")
}
