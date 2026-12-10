package com.fabrimena.shoppinglist.domain

import com.fabrimena.shoppinglist.data.local.ListItemEntity
import com.fabrimena.shoppinglist.domain.Suggestion.Source.CHECKED_IN_LIST
import com.fabrimena.shoppinglist.domain.Suggestion.Source.OTHER_LIST
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionEngineTest {

    private var nextId = 1L

    private fun item(text: String, noteId: Long = CURRENT, checked: Boolean = false) = ListItemEntity(
        id = nextId++,
        noteId = noteId,
        text = text,
        normalized = TextNormalizer.normalize(text),
        checked = checked,
        position = nextId,
    )

    @Test
    fun `sin texto no hay sugerencias`() {
        val current = listOf(item("Leche", checked = true))
        assertTrue(SuggestionEngine.suggest("   ", current, emptyList()).isEmpty())
    }

    @Test
    fun `sugiere los comprados de la lista sin importar mayusculas ni tildes`() {
        val current = listOf(item("Azúcar", checked = true), item("Arroz", checked = true))

        val result = SuggestionEngine.suggest("azu", current, emptyList())

        assertEquals(listOf(Suggestion("Azúcar", CHECKED_IN_LIST)), result)
    }

    @Test
    fun `nunca sugiere un articulo que ya esta pendiente`() {
        val current = listOf(item("Leche"), item("Leche de almendra", checked = true))

        val result = SuggestionEngine.suggest("lec", current, emptyList())

        assertEquals(listOf(Suggestion("Leche de almendra", CHECKED_IN_LIST)), result)
    }

    @Test
    fun `no repite de otras listas lo que ya existe en la lista actual`() {
        val current = listOf(item("Pan", checked = true))
        val others = listOf(item("pan", noteId = OTHER))

        val result = SuggestionEngine.suggest("pa", current, others)

        assertEquals(listOf(Suggestion("Pan", CHECKED_IN_LIST)), result)
    }

    @Test
    fun `los comprados de la lista van antes que los de otras listas con la misma coincidencia`() {
        val current = listOf(item("Tomate", checked = true))
        val others = listOf(item("Tortillas", noteId = OTHER))

        val result = SuggestionEngine.suggest("to", current, others)

        assertEquals(
            listOf(Suggestion("Tomate", CHECKED_IN_LIST), Suggestion("Tortillas", OTHER_LIST)),
            result,
        )
    }

    @Test
    fun `una coincidencia al inicio gana sobre una coincidencia en medio`() {
        val current = listOf(
            item("Jugo de naranja", checked = true),
            item("Naranjas", checked = true),
        )

        val result = SuggestionEngine.suggest("naran", current, emptyList()).map { it.text }

        assertEquals(listOf("Naranjas", "Jugo de naranja"), result)
    }

    @Test
    fun `agrupa los repetidos de otras listas y ordena por uso`() {
        val others = listOf(
            item("Queso", noteId = OTHER),
            item("queso", noteId = OTHER + 1),
            item("Quequitos", noteId = OTHER),
        )

        val result = SuggestionEngine.suggest("que", emptyList(), others)

        assertEquals(listOf("queso", "Quequitos"), result.map { it.text })
    }

    @Test
    fun `respeta el limite de sugerencias`() {
        val current = (1..10).map { item("Producto $it", checked = true) }

        val result = SuggestionEngine.suggest("prod", current, emptyList(), limit = 3)

        assertEquals(3, result.size)
    }

    @Test
    fun `matchRank clasifica los tipos de coincidencia`() {
        assertEquals(0, SuggestionEngine.matchRank("pan", "pan"))
        assertEquals(1, SuggestionEngine.matchRank("pan integral", "pan"))
        assertEquals(2, SuggestionEngine.matchRank("leche descremada", "desc"))
        assertEquals(3, SuggestionEngine.matchRank("chocolate", "cola"))
        assertNull(SuggestionEngine.matchRank("arroz", "pan"))
    }

    private companion object {
        const val CURRENT = 1L
        const val OTHER = 2L
    }
}
