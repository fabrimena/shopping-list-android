package com.fabrimena.shoppinglist.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabrimena.shoppinglist.data.local.ListItemEntity
import com.fabrimena.shoppinglist.data.local.NoteEntity
import com.fabrimena.shoppinglist.data.local.NoteType
import com.fabrimena.shoppinglist.data.repository.NotesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lo que muestra cada tarjeta de la pantalla de inicio. */
@Immutable
data class NoteSummary(
    val id: Long,
    val type: NoteType,
    val title: String,
    val preview: String,
    val pendingItems: List<String>,
    val pendingCount: Int,
    val checkedCount: Int,
)

class HomeViewModel(private val repository: NotesRepository) : ViewModel() {

    /** `null` mientras se lee la base de datos, para no mostrar el estado vacío por un instante. */
    val notes: StateFlow<List<NoteSummary>?> =
        combine(repository.observeNotes(), repository.observeAllItems()) { notes, items ->
            val itemsByNote = items.groupBy { it.noteId }
            notes.map { it.toSummary(itemsByNote[it.id].orEmpty()) }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private var isCreating = false

    init {
        viewModelScope.launch { repository.deleteEmptyNotes() }
    }

    fun createNote(type: NoteType, onCreated: (Long) -> Unit) {
        if (isCreating) return
        isCreating = true
        viewModelScope.launch {
            try {
                onCreated(repository.createNote(type))
            } finally {
                isCreating = false
            }
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val PREVIEW_ITEMS = 5
        const val PREVIEW_CHARS = 300

        fun NoteEntity.toSummary(items: List<ListItemEntity>): NoteSummary {
            val pending = items.filter { !it.checked }.sortedBy { it.position }
            return NoteSummary(
                id = id,
                type = type,
                title = title.trim(),
                preview = content.trim().take(PREVIEW_CHARS),
                pendingItems = pending.take(PREVIEW_ITEMS).map { it.text },
                pendingCount = pending.size,
                checkedCount = items.size - pending.size,
            )
        }
    }
}
