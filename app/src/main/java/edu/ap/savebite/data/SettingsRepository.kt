package edu.ap.savebite.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import edu.ap.savebite.data.model.AppLanguage
import edu.ap.savebite.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** The settings of the app on this device. */
class SettingsRepository(private val context: Context) {
    /** The chosen theme, from DataStore (lab DataStore). */
    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { ThemeMode.fromValue(it[KEY_THEME]) }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME] = mode.value }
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
    }
}
