package com.example.liftassistant

import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.liftassistant.settings.ThemeMode
import com.example.liftassistant.ui.theme.LiftAssistantTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appSettings = (application as LiftAssistantApplication).container.settings
        setContent {
            val settings by appSettings.settings.collectAsState()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Status and navigation bar icons follow the app's theme, which can differ from the
            // system's when the user picks light or dark in Settings.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { darkTheme }
                )
                onDispose {}
            }
            LiftAssistantTheme(
                darkTheme = darkTheme,
                colors = settings.colorScheme
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LiftAssistantApp()
                }
            }
        }
    }

    // R-WO-15: remind about an open workout once the app has been in the background a while.
    override fun onStart() {
        super.onStart()
        (application as LiftAssistantApplication).container.workoutReminder.cancel()
    }

    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        val container = (application as LiftAssistantApplication).container
        if (!container.settings.settings.value.remindOpenWorkout) return
        lifecycleScope.launch {
            if (container.workoutRepository.findInProgressWorkout() != null) container.workoutReminder.schedule()
        }
    }

    private companion object {
        // The scrims enableEdgeToEdge() uses by default for 3-button navigation.
        val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
