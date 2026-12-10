package com.fabrimena.shoppinglist.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TextNormalizerTest {

    @Test
    fun `clean quita espacios de los extremos y compacta los internos`() {
        assertEquals("Azúcar morena", TextNormalizer.clean("  Azúcar    morena \n"))
    }

    @Test
    fun `clean conserva mayusculas y tildes`() {
        assertEquals("Café de Tarrazú", TextNormalizer.clean("Café de Tarrazú"))
    }

    @Test
    fun `normalize ignora mayusculas tildes y dieresis`() {
        assertEquals("azucar", TextNormalizer.normalize("AZÚCAR"))
        assertEquals("pinguino", TextNormalizer.normalize("Pingüino"))
        assertEquals("cafe de tarrazu", TextNormalizer.normalize(" Café  de Tarrazú "))
    }

    @Test
    fun `normalize trata la enie como n para tolerar teclados sin acentos`() {
        assertEquals("pina", TextNormalizer.normalize("Piña"))
    }

    @Test
    fun `normalize de texto vacio o con solo espacios es vacio`() {
        assertEquals("", TextNormalizer.normalize("   "))
    }
}
