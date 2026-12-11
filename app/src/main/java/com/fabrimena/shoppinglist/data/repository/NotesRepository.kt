package com.fabrimena.shoppinglist.data.repository

import androidx.room.withTransaction
import com.fabrimena.shoppinglist.data.local.AppDatabase
import com.fabrimena.shoppinglist.data.local.ListItemEntity
import com.fabrimena.shoppinglist.data.local.NoteEntity
import com.fabrimena.shoppinglist.data.local.NoteType
import com.fabrimena.shoppinglist.domain.ItemMerge
import com.fabrimena.shoppinglist.domain.TextNormalizer
import kotlinx.coroutines.flow.Flow

/** Resultado de agregar un artículo desde el campo de texto o desde una sugerencia. */
enum class AddItemResult {
    /** El artículo no existía en la lista y se creó. */
    ADDED,

    /** El artículo ya estaba en la lista como comprado y se desmarcó para reutilizarlo. */
    REUSED,

    /** El artículo ya estaba pendiente; no se hizo nada. */
    ALREADY_PENDING,

    /** El texto estaba vacío. */
    IGNORED,
}

/** Resultado de editar el texto de un artículo. */
enum class RenameItemResult {
    /** El artículo cambió de nombre. */
    RENAMED,

    /** Ya existía otro artículo con ese nombre en la lista y se unieron en uno solo. */
    MERGED,

    /** El texto quedó igual. */
    UNCHANGED,

    /** El texto quedó vacío o el artículo ya no existe; se conserva como estaba. */
    IGNORED,
}

/** Única puerta de entrada a los datos: la UI nunca habla directamente con Room. */
class NotesRepository(
    private val database: AppDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val notes = database.noteDao()
    private val items = database.listItemDao()

    fun observeNotes(): Flow<List<NoteEntity>> = notes.observeAll()

    fun observeAllItems(): Flow<List<ListItemEntity>> = items.observeAll()

    fun observeItems(noteId: Long): Flow<List<ListItemEntity>> = items.observeForNote(noteId)

    suspend fun getNote(id: Long): NoteEntity? = notes.getById(id)

    suspend fun createNote(type: NoteType): Long {
        val now = clock()
        return notes.insert(NoteEntity(type = type, createdAt = now, updatedAt = now))
    }

    suspend fun updateText(id: Long, title: String, content: String) =
        notes.updateText(id, title, content, clock())

    suspend fun updateTitle(id: Long, title: String) = notes.updateTitle(id, title, clock())

    suspend fun deleteNote(id: Long) = database.withTransaction {
        items.deleteForNote(id)
        notes.delete(id)
    }

    /** Borra la nota si quedó vacía. Se llama al salir del editor para no dejar notas en blanco. */
    suspend fun deleteIfEmpty(id: Long) = database.withTransaction {
        val note = notes.getById(id) ?: return@withTransaction
        val isEmpty = note.title.isBlank() && when (note.type) {
            NoteType.TEXT -> note.content.isBlank()
            NoteType.CHECKLIST -> items.countForNote(id) == 0
        }
        if (isEmpty) {
            items.deleteForNote(id)
            notes.delete(id)
        }
    }

    suspend fun deleteEmptyNotes() = notes.deleteEmpty()

    /**
     * Agrega [rawText] a la lista. Si la lista ya tiene ese artículo (comparando sin tildes ni
     * mayúsculas) y está comprado, lo desmarca en lugar de crear un duplicado.
     */
    suspend fun addOrReuseItem(noteId: Long, rawText: String): AddItemResult {
        val text = TextNormalizer.clean(rawText)
        if (text.isEmpty()) return AddItemResult.IGNORED
        val key = TextNormalizer.normalize(text)

        return database.withTransaction {
            val existing = items.findByNormalized(noteId, key)
            val result = when {
                existing == null -> {
                    items.insert(
                        ListItemEntity(
                            noteId = noteId,
                            text = text,
                            normalized = key,
                            position = items.maxPosition(noteId) + 1,
                        ),
                    )
                    AddItemResult.ADDED
                }

                existing.checked -> {
                    items.setChecked(existing.id, checked = false, checkedAt = null, position = items.maxPosition(noteId) + 1)
                    AddItemResult.REUSED
                }

                else -> AddItemResult.ALREADY_PENDING
            }
            if (result != AddItemResult.ALREADY_PENDING) notes.touch(noteId, clock())
            result
        }
    }

    /** Marca o desmarca un artículo. Al desmarcarlo vuelve al final de los pendientes. */
    suspend fun setChecked(item: ListItemEntity, checked: Boolean) = database.withTransaction {
        val now = clock()
        val position = if (checked) item.position else items.maxPosition(item.noteId) + 1
        items.setChecked(item.id, checked, checkedAt = if (checked) now else null, position = position)
        notes.touch(item.noteId, now)
    }

    /**
     * Cambia el texto de un artículo. Si la lista ya tiene otro artículo con el mismo nombre
     * (sin importar tildes ni mayúsculas), ambos se unen con [ItemMerge] para no duplicarlo.
     */
    suspend fun renameItem(item: ListItemEntity, rawText: String): RenameItemResult {
        val text = TextNormalizer.clean(rawText)
        if (text.isEmpty()) return RenameItemResult.IGNORED
        val key = TextNormalizer.normalize(text)

        return database.withTransaction {
            val current = items.getById(item.id) ?: return@withTransaction RenameItemResult.IGNORED
            if (current.text == text) return@withTransaction RenameItemResult.UNCHANGED

            val existing = if (key == current.normalized) null else items.findByNormalized(current.noteId, key)
            val result = if (existing == null) {
                items.updateText(current.id, text, key)
                RenameItemResult.RENAMED
            } else {
                val merged = ItemMerge.merge(edited = current, existing = existing)
                items.delete(current.id)
                items.updateText(existing.id, text, key)
                items.setChecked(existing.id, merged.checked, merged.checkedAt, merged.position)
                RenameItemResult.MERGED
            }
            notes.touch(current.noteId, clock())
            result
        }
    }

    suspend fun deleteItem(item: ListItemEntity) = database.withTransaction {
        items.delete(item.id)
        notes.touch(item.noteId, clock())
    }

    suspend fun uncheckAll(noteId: Long) = database.withTransaction {
        items.uncheckAll(noteId)
        notes.touch(noteId, clock())
    }

    suspend fun deleteChecked(noteId: Long) = database.withTransaction {
        items.deleteChecked(noteId)
        notes.touch(noteId, clock())
    }
}
