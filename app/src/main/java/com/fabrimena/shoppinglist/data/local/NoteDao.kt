package com.fabrimena.shoppinglist.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Query("SELECT * FROM notes ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): NoteEntity?

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Query("UPDATE notes SET title = :title, content = :content, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateText(id: Long, title: String, content: String, updatedAt: Long)

    @Query("UPDATE notes SET title = :title, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateTitle(id: Long, title: String, updatedAt: Long)

    @Query("UPDATE notes SET updated_at = :updatedAt WHERE id = :id")
    suspend fun touch(id: Long, updatedAt: Long)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun delete(id: Long)

    /** Borra las notas que quedaron sin título ni contenido (por ejemplo, si la app se cerró al crearlas). */
    @Query(
        """
        DELETE FROM notes
        WHERE TRIM(title) = ''
          AND (
            (type = 'TEXT' AND TRIM(content) = '')
            OR (type = 'CHECKLIST' AND id NOT IN (SELECT DISTINCT note_id FROM list_items))
          )
        """,
    )
    suspend fun deleteEmpty()
}
