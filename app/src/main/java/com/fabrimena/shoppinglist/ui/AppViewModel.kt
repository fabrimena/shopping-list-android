package com.fabrimena.shoppinglist.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fabrimena.shoppinglist.AppContainer
import com.fabrimena.shoppinglist.ShoppingListApp

/**
 * Crea (o recupera) un ViewModel con acceso al [AppContainer]. El ViewModel queda ligado al
 * destino de navegación actual, así que se destruye cuando la pantalla sale de la pila.
 */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (AppContainer) -> VM): VM {
    val container = (LocalContext.current.applicationContext as ShoppingListApp).container
    return viewModel(factory = viewModelFactory { initializer { create(container) } })
}
