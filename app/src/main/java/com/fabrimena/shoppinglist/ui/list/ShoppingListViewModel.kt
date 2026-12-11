package com.fabrimena.shoppinglist.ui.list

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabrimena.shoppinglist.data.local.ListItemEntity
import com.fabrimena.shoppinglist.data.repository.AddItemResult
import com.fabrimena.shoppinglist.data.repository.NotesRepository
import com.fabrimena.shoppinglist.data.repository.RenameItemResult
import com.fabrimena.shoppinglist.domain.Suggestion
import com.fabrimena.shoppinglist.domain.SuggestionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ShoppingListUiState(
    val isLoaded: Boolean = false,
    val pending: List<ListItemEntity> = emptyList(),
    val checked: List<ListItemEntity> = emptyList(),
    val suggestions: List<Suggestion> = emptyList(),
) {
    val isEmpty: Boolean get() = pending.isEmpty() && checked.isEmpty()
}

/** Avisos de una sola vez para la interfaz. */
sealed interface ShoppingListEvent {
    data class AlreadyPending(val text: String) : ShoppingListEvent

    /** Se editó un artículo con el nombre de otro que ya estaba en la lista y se unieron. */
    data class Merged(val text: String) : ShoppingListEvent
}

@OptIn(FlowPreview::class)
class ShoppingListViewModel(
    private val noteId: Long,
    private val repository: NotesRepository,
    private val applicationScope: CoroutineScope,
) : ViewModel() {

    var title by mutableStateOf("")
        private set

    /** Texto del campo para agregar artículos. */
    var input by mutableStateOf("")
        private set

    private val query = MutableStateFlow("")

    /** Artículo que se está editando (mantener presionado), o `null`. */
    var editingItemId by mutableStateOf<Long?>(null)
        private set

    val state: StateFlow<ShoppingListUiState> =
        combine(repository.observeItems(noteId), repository.observeAllItems(), query) { current, all, typed ->
            ShoppingListUiState(
                isLoaded = true,
                pending = current.filter { !it.checked }.sortedBy { it.position },
                checked = current.filter { it.checked }.sortedByDescending { it.checkedAt ?: 0L },
                suggestions = SuggestionEngine.suggest(
                    query = typed,
                    currentItems = current,
                    otherItems = all.filter { it.noteId != noteId },
                    limit = MAX_SUGGESTIONS,
                ),
            )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ShoppingListUiState())

    private val eventChannel = Channel<ShoppingListEvent>(Channel.BUFFERED)
    val events: Flow<ShoppingListEvent> = eventChannel.receiveAsFlow()

    private var titleVersion = 0
    private var savedTitleVersion = 0
    private val titleChanges = MutableStateFlow(0)
    private var isDeleted = false
    private var isFinished = false

    init {
        viewModelScope.launch {
            repository.getNote(noteId)?.let { title = it.title }
        }
        viewModelScope.launch {
            titleChanges.drop(1).debounce(SAVE_DEBOUNCE_MS).collect { persistTitle() }
        }
    }

    fun onTitleChange(value: String) {
        title = value
        titleVersion++
        titleChanges.value = titleVersion
    }

    fun onInputChange(value: String) {
        input = value
        query.value = value
    }

    /** Agrega lo escrito. Si ya existía como comprado, lo desmarca en vez de duplicarlo. */
    fun submitInput() {
        val text = input
        if (text.isBlank()) return
        clearInput()
        addOrReuse(text)
    }

    fun pickSuggestion(suggestion: Suggestion) {
        clearInput()
        addOrReuse(suggestion.text)
    }

    fun toggle(item: ListItemEntity) {
        viewModelScope.launch { repository.setChecked(item, !item.checked) }
    }

    fun startEditing(item: ListItemEntity) {
        editingItemId = item.id
    }

    /** Cierra cualquier edición; el campo de texto guarda su contenido al desaparecer ([commitEdit]). */
    fun stopEditing() {
        editingItemId = null
    }

    /** Cierra la edición de [item], si sigue siendo el que se edita (no afecta a otro que ya se abrió). */
    fun finishEditing(item: ListItemEntity) {
        if (editingItemId == item.id) editingItemId = null
    }

    /**
     * Guarda el texto editado. La interfaz lo llama cuando el campo de edición sale de pantalla, así
     * que también cubre el caso de empezar a editar otro artículo o salir de la lista. Usa el ámbito
     * de la aplicación para no perder el cambio si la pantalla se está cerrando.
     */
    fun commitEdit(item: ListItemEntity, text: String) {
        if (editingItemId == item.id) editingItemId = null
        if (isDeleted) return
        applicationScope.launch {
            if (repository.renameItem(item, text) == RenameItemResult.MERGED) {
                eventChannel.send(ShoppingListEvent.Merged(text.trim()))
            }
        }
    }

    fun deleteItem(item: ListItemEntity) {
        viewModelScope.launch { repository.deleteItem(item) }
    }

    fun uncheckAll() {
        viewModelScope.launch { repository.uncheckAll(noteId) }
    }

    fun deleteChecked() {
        viewModelScope.launch { repository.deleteChecked(noteId) }
    }

    fun deleteList() {
        isDeleted = true
        applicationScope.launch { repository.deleteNote(noteId) }
    }

    fun saveNow() = persistTitleDetached(cleanUpIfEmpty = false)

    fun finish() {
        if (isFinished || isDeleted) return
        isFinished = true
        persistTitleDetached(cleanUpIfEmpty = true)
    }

    override fun onCleared() {
        finish()
    }

    private fun clearInput() {
        input = ""
        query.value = ""
    }

    private fun addOrReuse(text: String) {
        viewModelScope.launch {
            if (repository.addOrReuseItem(noteId, text) == AddItemResult.ALREADY_PENDING) {
                eventChannel.send(ShoppingListEvent.AlreadyPending(text.trim()))
            }
        }
    }

    private suspend fun persistTitle() {
        val version = titleVersion
        if (version == savedTitleVersion || isDeleted) return
        repository.updateTitle(noteId, title)
        savedTitleVersion = version
    }

    private fun persistTitleDetached(cleanUpIfEmpty: Boolean) {
        if (isDeleted) return
        val version = titleVersion
        val needsSave = version != savedTitleVersion
        if (!needsSave && !cleanUpIfEmpty) return

        val pendingTitle = title
        if (needsSave) savedTitleVersion = version
        applicationScope.launch {
            if (needsSave) repository.updateTitle(noteId, pendingTitle)
            if (cleanUpIfEmpty) repository.deleteIfEmpty(noteId)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val SAVE_DEBOUNCE_MS = 400L
        const val MAX_SUGGESTIONS = 4
    }
}
