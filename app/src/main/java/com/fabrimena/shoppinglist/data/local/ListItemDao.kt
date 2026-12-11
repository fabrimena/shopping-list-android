package com.fabrimena.shoppinglist.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ListItemDao {

    @Query("SELECT * FROM list_items WHERE note_id = :noteId")
    fun observeForNote(noteId: Long): Flow<List<ListItemEntity>>

    /** Todos los artículos de todas las listas: alimenta las vistas previas y las sugerencias. */
    @Query("SELECT * FROM list_items")
    fun observeAll(): Flow<List<ListItemEntity>>

    @Query("SELECT * FROM list_items WHERE id = :id")
    suspend fun getById(id: Long): ListItemEntity?

    @Query("SELECT * FROM list_items WHERE note_id = :noteId AND normalized = :normalized LIMIT 1")
    suspend fun findByNormalized(noteId: Long, normalized: String): ListItemEntity?

    @Query("SELECT COALESCE(MAX(position), 0) FROM list_items WHERE note_id = :noteId")
    suspend fun maxPosition(noteId: Long): Long

    @Query("SELECT COUNT(*) FROM list_items WHERE note_id = :noteId")
    suspend fun countForNote(noteId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: ListItemEntity): Long

    @Query("UPDATE list_items SET checked = :checked, checked_at = :checkedAt, position = :position WHERE id = :id")
    suspend fun setChecked(id: Long, checked: Boolean, checkedAt: Long?, position: Long)

    @Query("UPDATE list_items SET text = :text, normalized = :normalized WHERE id = :id")
    suspend fun updateText(id: Long, text: String, normalized: String)

    @Query("UPDATE list_items SET checked = 0, checked_at = NULL WHERE note_id = :noteId")
    suspend fun uncheckAll(noteId: Long)

    @Query("DELETE FROM list_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM list_items WHERE note_id = :noteId AND checked = 1")
    suspend fun deleteChecked(noteId: Long)

    @Query("DELETE FROM list_items WHERE note_id = :noteId")
    suspend fun deleteForNote(noteId: Long)
}
