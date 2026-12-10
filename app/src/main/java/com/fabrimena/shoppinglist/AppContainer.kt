package com.fabrimena.shoppinglist

import android.content.Context
import com.fabrimena.shoppinglist.data.local.AppDatabase
import com.fabrimena.shoppinglist.data.repository.NotesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Inyección de dependencias manual. Para una app de este tamaño evita el costo de arranque
 * y la complejidad de un framework como Hilt.
 */
class AppContainer(context: Context) {

    /**
     * Ámbito que vive lo mismo que el proceso. Se usa para guardar al salir de un editor,
     * cuando el ámbito del ViewModel ya fue cancelado.
     */
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database: AppDatabase by lazy { AppDatabase.build(context) }

    val notesRepository: NotesRepository by lazy { NotesRepository(database) }
}
