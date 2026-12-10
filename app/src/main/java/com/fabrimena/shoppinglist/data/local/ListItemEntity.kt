package com.fabrimena.shoppinglist.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Artículo de una lista de compras.
 *
 * [normalized] es el texto sin tildes, en minúscula y con los espacios compactados. El índice único
 * sobre (note_id, normalized) garantiza que una lista no tenga dos veces el mismo artículo: si se
 * vuelve a escribir uno que ya estaba comprado, se desmarca en lugar de duplicarse.
 */
@Entity(
    tableName = "list_items",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["note_id", "normalized"], unique = true),
        Index(value = ["normalized"]),
    ],
)
data class ListItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "note_id")
    val noteId: Long,
    val text: String,
    val normalized: String,
    val checked: Boolean = false,
    /** Orden dentro de los pendientes: los artículos nuevos o reutilizados van al final. */
    val position: Long,
    /** Momento en que se marcó; ordena la sección de comprados del más reciente al más antiguo. */
    @ColumnInfo(name = "checked_at")
    val checkedAt: Long? = null,
)
