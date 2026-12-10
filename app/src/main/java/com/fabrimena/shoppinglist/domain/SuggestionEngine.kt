package com.fabrimena.shoppinglist.domain

import com.fabrimena.shoppinglist.data.local.ListItemEntity

/** Sugerencia que aparece mientras se escribe un artículo. */
data class Suggestion(
    val text: String,
    val source: Source,
) {
    enum class Source {
        /** Ya está en esta lista como comprado: elegirla lo desmarca. */
        CHECKED_IN_LIST,

        /** Aparece en otra lista: elegirla lo agrega a esta. */
        OTHER_LIST,
    }
}

/**
 * Predictor de artículos. Es una función pura (sin Android ni base de datos) para poder probarla
 * con pruebas unitarias.
 *
 * Reglas:
 * 1. Solo se sugiere lo que coincide con lo escrito, ignorando mayúsculas y tildes.
 * 2. Nunca se sugiere algo que ya está pendiente en la lista actual.
 * 3. Orden: coincidencia exacta, luego "empieza con", luego "una palabra empieza con" y por último
 *    "contiene". Dentro de cada grupo van primero los comprados de esta lista y después los de otras
 *    listas, ordenados por cuántas veces se han usado.
 */
object SuggestionEngine {

    const val DEFAULT_LIMIT = 5

    fun suggest(
        query: String,
        currentItems: List<ListItemEntity>,
        otherItems: List<ListItemEntity>,
        limit: Int = DEFAULT_LIMIT,
    ): List<Suggestion> {
        val key = TextNormalizer.normalize(query)
        if (key.isEmpty() || limit <= 0) return emptyList()

        val keysInList = currentItems.mapTo(HashSet()) { it.normalized }
        val candidates = ArrayList<Candidate>()

        for (item in currentItems) {
            if (!item.checked) continue
            val rank = matchRank(item.normalized, key) ?: continue
            candidates += Candidate(Suggestion(item.text, Suggestion.Source.CHECKED_IN_LIST), rank, uses = 0)
        }

        otherItems
            .filter { it.normalized !in keysInList }
            .groupBy { it.normalized }
            .forEach { (normalized, sameItems) ->
                val rank = matchRank(normalized, key) ?: return@forEach
                // Se muestra la versión escrita más recientemente.
                val text = sameItems.maxBy { it.id }.text
                candidates += Candidate(Suggestion(text, Suggestion.Source.OTHER_LIST), rank, uses = sameItems.size)
            }

        return candidates
            .sortedWith(
                compareBy<Candidate> { it.rank }
                    .thenBy { it.suggestion.source.ordinal }
                    .thenByDescending { it.uses }
                    .thenBy { it.suggestion.text.length }
                    .thenBy { TextNormalizer.normalize(it.suggestion.text) },
            )
            .take(limit)
            .map { it.suggestion }
    }

    /** Menor es mejor; `null` si no coincide. */
    internal fun matchRank(candidate: String, key: String): Int? = when {
        candidate == key -> 0
        candidate.startsWith(key) -> 1
        candidate.split(' ').any { it.startsWith(key) } -> 2
        candidate.contains(key) -> 3
        else -> null
    }

    private class Candidate(val suggestion: Suggestion, val rank: Int, val uses: Int)
}
