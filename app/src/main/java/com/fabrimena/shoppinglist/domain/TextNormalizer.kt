package com.fabrimena.shoppinglist.domain

import java.text.Normalizer
import java.util.Locale

/**
 * Normaliza los textos de los artículos para poder compararlos sin importar mayúsculas, tildes
 * ni espacios de más: "  Azúcar  morena" y "azucar morena" se consideran el mismo artículo.
 */
object TextNormalizer {

    private val whitespace = Regex("\\s+")
    private val combiningMarks = Regex("\\p{Mn}+")

    /** Quita los espacios al inicio y al final y compacta los espacios internos. Conserva el texto original. */
    fun clean(input: String): String = input.trim().replace(whitespace, " ")

    /** Clave de comparación: texto limpio, sin tildes ni diéresis y en minúscula. */
    fun normalize(input: String): String =
        Normalizer.normalize(clean(input), Normalizer.Form.NFD)
            .replace(combiningMarks, "")
            .lowercase(Locale.ROOT)
}
