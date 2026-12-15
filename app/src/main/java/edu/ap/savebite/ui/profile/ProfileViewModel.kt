package edu.ap.savebite.ui.profile

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import edu.ap.savebite.R
import edu.ap.savebite.SaveBiteApplication
import edu.ap.savebite.data.AuthRepository
import edu.ap.savebite.data.Role
import edu.ap.savebite.data.SettingsRepository
import edu.ap.savebite.data.model.AppLanguage
import edu.ap.savebite.data.model.ThemeMode
import edu.ap.savebite.ui.authErrorMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val name: String = "",
    val email: String = "",
    @StringRes val role: Int? = null,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isLoading: Boolean = true,
    /** The name and role could not be loaded; the settings still work (G1). */
    @StringRes val errorMessage: Int? = null,
)

/** Profiel: who is logged in, the settings of the app, and logging out (A2). */
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState(email = authRepository.currentEmail.orEmpty()))
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
        viewModelScope.launch {
            settingsRepository.themeMode.collect { mode -> _uiState.update { it.copy(themeMode = mode) } }
        }
    }

    private fun loadProfile() {
        val uid = authRepository.currentUid ?: return
        viewModelScope.launch {
            try {
                val profile = authRepository.getProfile(uid)
                val role = when (profile.role) {
                    Role.CUSTOMER -> R.string.role_customer
                    Role.MERCHANT -> R.string.role_merchant
                    null -> null
                }
                _uiState.update { it.copy(name = profile.name, role = role, isLoading = false) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Loading the profile failed", e)
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = authErrorMessage(e, R.string.error_profile_failed))
                }
            }
        }
    }

    /** The language can also change in the settings of the phone, so read it every time the screen opens. */
    fun refreshLanguage() = _uiState.update { it.copy(language = settingsRepository.language()) }

    fun onLanguageChange(language: AppLanguage) {
        settingsRepository.setLanguage(language)
        _uiState.update { it.copy(language = language) }
    }

    fun onThemeChange(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun logout() = authRepository.logout()

    companion object {
        private const val TAG = "ProfileViewModel"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaveBiteApplication).container
                ProfileViewModel(container.authRepository, container.settingsRepository)
            }
        }
    }
}
