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
import edu.ap.savebite.data.GeocodingRepository
import edu.ap.savebite.data.LocationRepository
import edu.ap.savebite.data.ReservationRepository
import edu.ap.savebite.data.Role
import edu.ap.savebite.data.SettingsRepository
import edu.ap.savebite.data.model.AppLanguage
import edu.ap.savebite.data.model.ReservationStatus
import edu.ap.savebite.data.model.ThemeMode
import edu.ap.savebite.ui.authErrorMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

data class ProfileUiState(
    val name: String = "",
    val email: String = "",
    /** Null until the profile is loaded. */
    val role: Role? = null,
    /** Bags this customer collected, or that were collected at this store; null while unknown. */
    val collectedBags: Int? = null,
    /** Where the customer searches (K1): true once chosen, with the address when that is known. */
    val hasSearchLocation: Boolean = false,
    val searchAddress: String? = null,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isLoading: Boolean = true,
    /** The name and role could not be loaded; the settings still work (G1). */
    @StringRes val errorMessage: Int? = null,
    /** The text in the dialog to change the name; null when the dialog is closed. */
    val editedName: String? = null,
    @StringRes val editedNameError: Int? = null,
    val isSavingName: Boolean = false,
    /** The name is only changed on this device yet, e.g. without internet. */
    @StringRes val nameMessage: Int? = null,
)

/** Profiel: who is logged in, what they saved, the settings of the app, and logging out (A2). */
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
    private val reservationRepository: ReservationRepository,
    private val locationRepository: LocationRepository,
    private val geocodingRepository: GeocodingRepository,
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
                _uiState.update { it.copy(name = profile.name, role = profile.role, isLoading = false) }
                when (profile.role) {
                    Role.CUSTOMER -> {
                        observeCustomerImpact(uid)
                        observeSearchLocation()
                    }
                    Role.MERCHANT -> observeStoreImpact(uid)
                    null -> Unit
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Loading the profile failed", e)
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = authErrorMessage(e, R.string.error_profile_failed))
                }
            }
        }
    }

    /** From Room, like Bestellingen (K10), so it also works without internet. */
    private fun observeCustomerImpact(uid: String) {
        viewModelScope.launch {
            reservationRepository.observeMyReservations(uid).collect { reservations ->
                val collected = reservations
                    .filter { it.status == ReservationStatus.COLLECTED.value }
                    .sumOf { it.quantity }
                _uiState.update { it.copy(collectedBags = collected) }
            }
        }
        viewModelScope.launch {
            try {
                reservationRepository.syncMyReservations(uid)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Syncing the reservations failed", e)
            }
        }
    }

    private fun observeStoreImpact(uid: String) {
        viewModelScope.launch {
            reservationRepository.observeCollectedAtStore(uid)
                // Only an extra: without it the card simply stays away
                .catch { e -> Log.w(TAG, "Loading the collected bags failed", e) }
                .collect { collected -> _uiState.update { it.copy(collectedBags = collected) } }
        }
    }

    private fun observeSearchLocation() {
        viewModelScope.launch {
            locationRepository.chosenLocation.collectLatest { location ->
                _uiState.update { it.copy(hasSearchLocation = location != null, searchAddress = null) }
                if (location == null) return@collectLatest
                val address = try {
                    geocodingRepository.reverse(location.latitude, location.longitude)?.let { found ->
                        val city = listOfNotNull(found.postcode, found.city).joinToString(" ")
                        listOf(found.street, city).filter { it.isNotEmpty() }.joinToString(", ").ifEmpty { null }
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.w(TAG, "Finding the address failed", e)
                    null
                }
                _uiState.update { it.copy(searchAddress = address) }
            }
        }
    }

    fun onEditName() = _uiState.update { it.copy(editedName = it.name, editedNameError = null, nameMessage = null) }

    fun onEditedNameChange(name: String) =
        _uiState.update { it.copy(editedName = name.take(MAX_NAME_LENGTH), editedNameError = null) }

    fun onEditNameDismiss() = _uiState.update { it.copy(editedName = null, editedNameError = null) }

    fun saveName() {
        val state = _uiState.value
        val name = state.editedName?.trim() ?: return
        val uid = authRepository.currentUid ?: return
        if (state.isSavingName) return
        if (name.isEmpty()) {
            _uiState.update { it.copy(editedNameError = R.string.error_name_empty) }
            return
        }
        _uiState.update { it.copy(isSavingName = true) }
        viewModelScope.launch {
            try {
                // Offline, Firestore keeps the write and never answers: do not wait forever
                withTimeout(SAVE_TIMEOUT_MS) { authRepository.updateName(uid, name) }
                _uiState.update { it.copy(name = name, isSavingName = false, editedName = null) }
            } catch (e: TimeoutCancellationException) {
                _uiState.update {
                    it.copy(
                        name = name, isSavingName = false, editedName = null,
                        nameMessage = R.string.profile_name_saved_offline
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Saving the name failed", e)
                _uiState.update {
                    it.copy(isSavingName = false, editedNameError = authErrorMessage(e, R.string.error_name_save_failed))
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
        private const val SAVE_TIMEOUT_MS = 10_000L
        private const val MAX_NAME_LENGTH = 60

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaveBiteApplication).container
                ProfileViewModel(
                    container.authRepository,
                    container.settingsRepository,
                    container.reservationRepository,
                    container.locationRepository,
                    container.geocodingRepository
                )
            }
        }
    }
}
