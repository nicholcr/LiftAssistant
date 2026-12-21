package com.example.liftassistant

import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.android.tools.screenshot.PreviewTest
import com.example.liftassistant.settings.Settings
import com.example.liftassistant.ui.settings.SettingsContent
import com.example.liftassistant.ui.theme.LiftAssistantTheme

@PreviewTest
@PhonePreviews
@Composable
fun SettingsScreenScreenshot() {
    LiftAssistantTheme {
        Scaffold(
            topBar = { LiftAssistantTopAppBar(title = stringResource(R.string.settings), canNavigateBack = true) }
        ) { padding ->
            SettingsContent(
                settings = Settings(),
                onAutoStartRestTimerChange = {},
                onThemeModeChange = {},
                onColorSchemeChange = {},
                contentPadding = padding,
                wallpaperColorsAvailable = true
            )
        }
    }
}
