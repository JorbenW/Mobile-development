package edu.ap.savebite.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import edu.ap.savebite.SaveBiteApplication
import edu.ap.savebite.data.SettingsRepository
import edu.ap.savebite.data.model.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** What the whole app needs to know: the chosen theme. */
class AppViewModel(settingsRepository: SettingsRepository) : ViewModel() {
    /** Null until DataStore is read, so the app never starts in the wrong theme. */
    val themeMode: StateFlow<ThemeMode?> =
        settingsRepository.themeMode.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SaveBiteApplication
                AppViewModel(app.container.settingsRepository)
            }
        }
    }
}
