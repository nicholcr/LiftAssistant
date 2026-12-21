package com.example.liftassistant.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Light or dark appearance. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Which colors the app uses: one of the app's palettes or the phone's wallpaper colors.
 * The names are stored, so rename an entry only with a fallback for the old name.
 */
enum class ColorSchemeChoice {
    /** The app's own "Gilded Eve" palette. */
    BRAND,

    // Palettes from Figma's "color combinations" article.
    BLUE_ECLIPSE,
    OCEAN_TIDE,
    EMERALD_ODYSSEY,
    LUSH_FOREST,
    CHOCOLATE_TRUFFLE,
    NEON_NOIR,

    /** Colors taken from the phone's wallpaper (Android 12 and later). */
    WALLPAPER
}

data class Settings(
    /** Start the rest timer, with the last duration, when a set is marked complete. */
    val autoStartRestTimer: Boolean = true,
    /** Notify when a workout is still open after the app has been in the background a while. */
    val remindOpenWorkout: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorScheme: ColorSchemeChoice = ColorSchemeChoice.BRAND
)

/**
 * The user's app settings, saved on the device. Reads are synchronous at startup (so the first
 * frame already has the right theme) and changes are published through [settings].
 */
class AppSettings(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    )

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private fun load(): Settings {
        val defaults = Settings()
        return Settings(
            autoStartRestTimer = prefs.getBoolean(KEY_AUTO_START_REST, defaults.autoStartRestTimer),
            remindOpenWorkout = prefs.getBoolean(KEY_REMIND_OPEN_WORKOUT, defaults.remindOpenWorkout),
            themeMode = enumOrDefault(prefs.getString(KEY_THEME_MODE, null), defaults.themeMode),
            colorScheme = enumOrDefault(prefs.getString(KEY_COLOR_SCHEME, null), defaults.colorScheme)
        )
    }

    fun setAutoStartRestTimer(enabled: Boolean) {
        _settings.value = _settings.value.copy(autoStartRestTimer = enabled)
        prefs.edit { putBoolean(KEY_AUTO_START_REST, enabled) }
    }

    fun setRemindOpenWorkout(enabled: Boolean) {
        _settings.value = _settings.value.copy(remindOpenWorkout = enabled)
        prefs.edit { putBoolean(KEY_REMIND_OPEN_WORKOUT, enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        _settings.value = _settings.value.copy(themeMode = mode)
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
    }

    fun setColorScheme(choice: ColorSchemeChoice) {
        _settings.value = _settings.value.copy(colorScheme = choice)
        prefs.edit { putString(KEY_COLOR_SCHEME, choice.name) }
    }

    private companion object {
        const val KEY_AUTO_START_REST = "auto_start_rest_timer"
        const val KEY_REMIND_OPEN_WORKOUT = "remind_open_workout"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_COLOR_SCHEME = "color_scheme"

        /** An unknown stored name (from a newer or older app version) falls back to the default. */
        inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
            enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}
