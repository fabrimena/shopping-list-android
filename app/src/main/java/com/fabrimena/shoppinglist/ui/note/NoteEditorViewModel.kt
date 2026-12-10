package com.fabrimena.shoppinglist.ui.note

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabrimena.shoppinglist.data.repository.NotesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Estado del editor de notas de texto.
 *
 * El texto vive en memoria mientras se escribe (así el cursor nunca salta) y se guarda en la base
 * de datos cuando el usuario deja de escribir por un momento, al pasar a segundo plano y al salir.
 */
@OptIn(FlowPreview::class)
class NoteEditorViewModel(
    private val noteId: Long,
    private val repository: NotesRepository,
    private val applicationScope: CoroutineScope,
) : ViewModel() {

    var title by mutableStateOf("")
        private set
    var content by mutableStateOf("")
        private set
    var isLoaded by mutableStateOf(false)
        private set

    // Cada cambio aumenta la versión; se guarda cuando la versión guardada queda atrás.
    private var changeVersion = 0
    private var savedVersion = 0
    private val changes = MutableStateFlow(0)

    private var isDeleted = false
    private var isFinished = false

    init {
        viewModelScope.launch {
            repository.getNote(noteId)?.let { note ->
                title = note.title
                content = note.content
            }
            isLoaded = true
        }
        viewModelScope.launch {
            changes.drop(1).debounce(SAVE_DEBOUNCE_MS).collect { persist() }
        }
    }

    fun onTitleChange(value: String) {
        title = value
        markChanged()
    }

    fun onContentChange(value: String) {
        content = value
        markChanged()
    }

    /** Guarda de inmediato lo pendiente; se usa cuando la app pasa a segundo plano. */
    fun saveNow() = persistDetached(cleanUpIfEmpty = false)

    /** Se llama al salir del editor: guarda lo pendiente y borra la nota si quedó vacía. */
    fun finish() {
        if (isFinished || isDeleted) return
        isFinished = true
        persistDetached(cleanUpIfEmpty = true)
    }

    fun delete() {
        isDeleted = true
        applicationScope.launch { repository.deleteNote(noteId) }
    }

    override fun onCleared() {
        finish()
    }

    private fun markChanged() {
        changeVersion++
        changes.value = changeVersion
    }

    private suspend fun persist() {
        val version = changeVersion
        if (version == savedVersion || isDeleted) return
        repository.updateText(noteId, title, content)
        savedVersion = version
    }

    // Usa el ámbito de la aplicación porque el del ViewModel puede estar cancelándose.
    private fun persistDetached(cleanUpIfEmpty: Boolean) {
        if (isDeleted) return
        val version = changeVersion
        val needsSave = version != savedVersion
        if (!needsSave && !cleanUpIfEmpty) return

        val pendingTitle = title
        val pendingContent = content
        if (needsSave) savedVersion = version
        applicationScope.launch {
            if (needsSave) repository.updateText(noteId, pendingTitle, pendingContent)
            if (cleanUpIfEmpty) repository.deleteIfEmpty(noteId)
        }
    }

    private companion object {
        const val SAVE_DEBOUNCE_MS = 400L
    }
}
