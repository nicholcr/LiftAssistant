package com.example.liftassistant.ui.settings

import androidx.lifecycle.ViewModel
import com.example.liftassistant.settings.AppSettings
import com.example.liftassistant.settings.ColorSchemeChoice
import com.example.liftassistant.settings.Settings
import com.example.liftassistant.settings.ThemeMode
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(private val appSettings: AppSettings) : ViewModel() {
    val settings: StateFlow<Settings> = appSettings.settings

    fun setAutoStartRestTimer(enabled: Boolean) = appSettings.setAutoStartRestTimer(enabled)
    fun setRemindOpenWorkout(enabled: Boolean) = appSettings.setRemindOpenWorkout(enabled)
    fun setThemeMode(mode: ThemeMode) = appSettings.setThemeMode(mode)
    fun setColorScheme(choice: ColorSchemeChoice) = appSettings.setColorScheme(choice)
}
