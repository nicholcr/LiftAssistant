package com.example.liftassistant.settings

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSettingsTest {

    @Test
    fun `defaults when nothing is saved`() {
        val settings = AppSettings(MapPreferences()).settings.value
        assertEquals(Settings(autoStartRestTimer = true, themeMode = ThemeMode.SYSTEM, colorScheme = ColorSchemeChoice.BRAND), settings)
    }

    @Test
    fun `changes are published and survive a restart`() {
        val prefs = MapPreferences()
        val appSettings = AppSettings(prefs)
        appSettings.setAutoStartRestTimer(false)
        appSettings.setThemeMode(ThemeMode.DARK)
        appSettings.setColorScheme(ColorSchemeChoice.WALLPAPER)

        val expected = Settings(autoStartRestTimer = false, themeMode = ThemeMode.DARK, colorScheme = ColorSchemeChoice.WALLPAPER)
        assertEquals(expected, appSettings.settings.value)
        assertEquals(expected, AppSettings(prefs).settings.value)
    }

    @Test
    fun `unknown saved values fall back to the defaults`() {
        val prefs = MapPreferences().apply {
            values["theme_mode"] = "SEPIA"
            values["color_scheme"] = "NEON"
        }
        val settings = AppSettings(prefs).settings.value
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(ColorSchemeChoice.BRAND, settings.colorScheme)
    }
}

/** In-memory SharedPreferences: enough for AppSettings, which only reads and writes values. */
private class MapPreferences : SharedPreferences {
    val values = mutableMapOf<String, Any?>()

    override fun getAll(): Map<String, *> = values
    override fun getString(key: String, defValue: String?) = values[key] as String? ?: defValue
    override fun getStringSet(key: String, defValues: Set<String>?) = defValues
    override fun getInt(key: String, defValue: Int) = values[key] as Int? ?: defValue
    override fun getLong(key: String, defValue: Long) = values[key] as Long? ?: defValue
    override fun getFloat(key: String, defValue: Float) = values[key] as Float? ?: defValue
    override fun getBoolean(key: String, defValue: Boolean) = values[key] as Boolean? ?: defValue
    override fun contains(key: String) = key in values
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private val removals = mutableSetOf<String>()
        override fun putString(key: String, value: String?) = apply { pending[key] = value }
        override fun putStringSet(key: String, values: Set<String>?) = apply { pending[key] = values }
        override fun putInt(key: String, value: Int) = apply { pending[key] = value }
        override fun putLong(key: String, value: Long) = apply { pending[key] = value }
        override fun putFloat(key: String, value: Float) = apply { pending[key] = value }
        override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }
        override fun remove(key: String) = apply { removals += key }
        override fun clear() = apply { removals += values.keys }
        override fun commit(): Boolean { apply(); return true }
        override fun apply() {
            removals.forEach { values.remove(it) }
            values.putAll(pending)
        }
    }
}
