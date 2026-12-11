package com.fabrimena.shoppinglist.domain

import com.fabrimena.shoppinglist.data.local.ListItemEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemMergeTest {

    private fun item(id: Long, position: Long, checkedAt: Long? = null) = ListItemEntity(
        id = id,
        noteId = 1,
        text = "Leche",
        normalized = "leche",
        checked = checkedAt != null,
        position = position,
        checkedAt = checkedAt,
    )

    @Test
    fun `si el editado estaba pendiente queda pendiente en su mismo lugar`() {
        val edited = item(id = 1, position = 3)
        val existing = item(id = 2, position = 8, checkedAt = 100)

        assertEquals(
            ItemMerge.Result(checked = false, checkedAt = null, position = 3),
            ItemMerge.merge(edited, existing),
        )
    }

    @Test
    fun `si solo el existente estaba pendiente se conserva como estaba`() {
        val edited = item(id = 1, position = 3, checkedAt = 100)
        val existing = item(id = 2, position = 8)

        assertEquals(
            ItemMerge.Result(checked = false, checkedAt = null, position = 8),
            ItemMerge.merge(edited, existing),
        )
    }

    @Test
    fun `si ambos estaban comprados sigue comprado con la fecha mas reciente`() {
        val edited = item(id = 1, position = 3, checkedAt = 500)
        val existing = item(id = 2, position = 8, checkedAt = 100)

        assertEquals(
            ItemMerge.Result(checked = true, checkedAt = 500, position = 8),
            ItemMerge.merge(edited, existing),
        )
    }

    @Test
    fun `si ambos estaban pendientes gana el lugar del editado`() {
        val edited = item(id = 1, position = 3)
        val existing = item(id = 2, position = 8)

        assertEquals(3, ItemMerge.merge(edited, existing).position)
    }
}
