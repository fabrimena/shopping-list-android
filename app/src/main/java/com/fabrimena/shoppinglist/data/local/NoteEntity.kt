package com.fabrimena.shoppinglist.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Tipo de nota. Room lo guarda como texto con el nombre de la constante. */
enum class NoteType {
    /** Nota de texto libre. */
    TEXT,

    /** Lista de compras con casillas. */
    CHECKLIST,
}

@Entity(
    tableName = "notes",
    indices = [Index(value = ["updated_at"])],
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: NoteType,
    val title: String = "",
    /** Contenido de las notas de texto. Las listas guardan sus artículos en [ListItemEntity]. */
    val content: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
