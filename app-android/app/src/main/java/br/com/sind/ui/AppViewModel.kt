package br.com.sind.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.sind.data.AppSettings
import br.com.sind.data.UserPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado global: preferências e unidade vinculada. `null` enquanto o DataStore carrega. */
class AppViewModel(private val prefs: UserPreferences) : ViewModel() {

    val settings: StateFlow<AppSettings?> = prefs.settings
        .map<AppSettings, AppSettings?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setLargeText(on: Boolean) = viewModelScope.launch { prefs.setLargeText(on) }
    fun setDarkMode(on: Boolean) = viewModelScope.launch { prefs.setDarkMode(on) }
    fun sair() = viewModelScope.launch { prefs.sair() }
}
