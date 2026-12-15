package edu.ap.savebite.data.model

import androidx.annotation.StringRes
import edu.ap.savebite.R

/** Light or dark (G4). [value] is stored in DataStore, [label] is shown. */
enum class ThemeMode(val value: String, @StringRes val label: Int) {
    SYSTEM("system", R.string.settings_system),
    LIGHT("light", R.string.theme_light),
    DARK("dark", R.string.theme_dark);

    companion object {
        fun fromValue(value: String?) = entries.firstOrNull { it.value == value } ?: SYSTEM
    }
}

/** The languages of the app. [tag] is the language code, null follows the phone. */
enum class AppLanguage(val tag: String?, @StringRes val label: Int) {
    SYSTEM(null, R.string.settings_system),
    DUTCH("nl", R.string.language_dutch),
    ENGLISH("en", R.string.language_english),
    FRENCH("fr", R.string.language_french),
    GERMAN("de", R.string.language_german)
}
