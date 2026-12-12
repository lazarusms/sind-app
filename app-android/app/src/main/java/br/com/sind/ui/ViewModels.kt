package br.com.sind.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.sind.AppContainer
import br.com.sind.SindApplication

/** Cria o ViewModel com acesso ao [AppContainer] (repositório, preferências…). */
@Composable
inline fun <reified VM : ViewModel> sindViewModel(
    key: String? = null,
    crossinline create: (AppContainer) -> VM,
): VM {
    val container = (LocalContext.current.applicationContext as SindApplication).container
    return viewModel(key = key) { create(container) }
}
