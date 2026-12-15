package edu.ap.savebite.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import edu.ap.savebite.data.model.AppLanguage
import edu.ap.savebite.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.osmdroid.util.GeoPoint
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** The settings of the app on this device. */
class SettingsRepository(private val context: Context) {
    /** When the file cannot be read, the app starts with the default settings instead of crashing. */
    private val preferences: Flow<Preferences> =
        context.dataStore.data.catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    /** The chosen theme, from DataStore (lab DataStore). */
    val themeMode: Flow<ThemeMode> = preferences.map { ThemeMode.fromValue(it[KEY_THEME]) }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME] = mode.value }
    }

    /** The place the customer chose to search around (K1), or null when there is none yet. */
    suspend fun searchLocation(): GeoPoint? {
        val saved = preferences.first()
        val lat = saved[KEY_SEARCH_LAT] ?: return null
        val lon = saved[KEY_SEARCH_LON] ?: return null
        return GeoPoint(lat, lon)
    }

    suspend fun setSearchLocation(location: GeoPoint) {
        context.dataStore.edit {
            it[KEY_SEARCH_LAT] = location.latitude
            it[KEY_SEARCH_LON] = location.longitude
        }
    }

    /**
     * The language is kept by Android and not in DataStore, so it is always the same
     * as the language of SaveBite in the settings of the phone.
     */
    fun language(): AppLanguage {
        val tag = AppCompatDelegate.getApplicationLocales()[0]?.language
        return AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.SYSTEM
    }

    /** Android restarts the screen in the new language; the ViewModels stay. */
    fun setLanguage(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag.orEmpty()))
    }

    private companion object {
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_SEARCH_LAT = doublePreferencesKey("search_lat")
        val KEY_SEARCH_LON = doublePreferencesKey("search_lon")
    }
}
