package skywa1ker404.absencium.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import skywa1ker404.absencium.AppContainer
import skywa1ker404.absencium.data.db.GuideEntity
import skywa1ker404.absencium.data.db.FlashcardEntity
import skywa1ker404.absencium.data.db.NoteEntity
import skywa1ker404.absencium.data.db.SyllabusNodeEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** The notes and guides the global search looks through, kept live from Room. */
data class SearchIndex(
    val notes: List<NoteEntity> = emptyList(),
    val guides: List<GuideEntity> = emptyList(),
    val topics: List<SyllabusNodeEntity> = emptyList(),
    val cards: List<FlashcardEntity> = emptyList(),
)

class SearchViewModel(container: AppContainer) : ViewModel() {

    val index: StateFlow<SearchIndex> = combine(
        container.database.noteDao().observeAll(),
        container.database.guideDao().observeAll(),
        container.database.syllabusDao().observeAll(),
        container.database.flashcardDao().observeAll(),
    ) { notes, guides, topics, cards -> SearchIndex(notes, guides, topics, cards) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchIndex())
}
