package com.fabrimena.shoppinglist.domain

import com.fabrimena.shoppinglist.data.local.ListItemEntity

/**
 * Regla para unir dos artículos de la misma lista cuando uno se renombra con el nombre de otro
 * (por ejemplo, "Lehce" se corrige a "Leche" y "Leche" ya existía). La lista nunca queda con
 * duplicados: el artículo editado desaparece y el que ya existía recibe el estado combinado.
 */
object ItemMerge {

    data class Result(
        val checked: Boolean,
        val checkedAt: Long?,
        val position: Long,
    )

    /**
     * - Si el editado estaba pendiente, el resultado queda pendiente y en el lugar del editado,
     *   para que no "salte" de posición mientras se edita.
     * - Si solo el existente estaba pendiente, se queda como estaba.
     * - Si ambos estaban comprados, sigue comprado con la fecha de compra más reciente.
     */
    fun merge(edited: ListItemEntity, existing: ListItemEntity): Result = when {
        !edited.checked -> Result(checked = false, checkedAt = null, position = edited.position)
        !existing.checked -> Result(checked = false, checkedAt = null, position = existing.position)
        else -> Result(
            checked = true,
            checkedAt = listOfNotNull(edited.checkedAt, existing.checkedAt).maxOrNull(),
            position = existing.position,
        )
    }
}
