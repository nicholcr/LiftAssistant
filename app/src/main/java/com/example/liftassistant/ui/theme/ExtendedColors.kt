package com.example.liftassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colors the app needs that Material's ColorScheme has no role for. "Decrease" cues use the
 * scheme's error color; personal records use the brand gold (primary in dark mode).
 */
@Immutable
data class ExtendedColors(
    /** Increase cue, completed sets, rep-range minimum met. */
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    /** Personal-record highlight. */
    val record: Color,
    val onRecord: Color,
)

internal val DarkExtendedColors = ExtendedColors(
    success = Color(0xFF8BD89A),
    onSuccess = Color(0xFF00391A),
    successContainer = Color(0xFF14522D),
    onSuccessContainer = Color(0xFFA6F5B4),
    record = Gold,
    onRecord = Midnight,
)

internal val LightExtendedColors = ExtendedColors(
    success = Color(0xFF2E7D32),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFB8F0BC),
    onSuccessContainer = Color(0xFF002106),
    record = Color(0xFF7B580F),
    onRecord = Color(0xFFFFFFFF),
)

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/** The app's extra color roles, e.g. `MaterialTheme.extendedColors.success`. */
val MaterialTheme.extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current
