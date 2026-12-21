package com.example.liftassistant.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import com.example.liftassistant.settings.ColorSchemeChoice

/** Whether this phone can supply wallpaper-based colors (Android 12 and later). */
val supportsWallpaperColors: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * The app theme: Material 3 Expressive with the chosen [colors] (an [AppPalette], "Gilded Eve" by
 * default, or the phone's wallpaper colors when supported). The user picks light, dark or system
 * in Settings; the caller resolves that into [darkTheme].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LiftAssistantTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colors: ColorSchemeChoice = ColorSchemeChoice.BRAND,
    content: @Composable () -> Unit
) {
    val palette = AppPalette.of(colors)
    val colorScheme = when {
        palette != null -> palette.colors(darkTheme)
        supportsWallpaperColors -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> AppPalette.GILDED_EVE.colors(darkTheme)
    }
    CompositionLocalProvider(
        LocalExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = Shapes,
            typography = Typography,
            content = content
        )
    }
}
