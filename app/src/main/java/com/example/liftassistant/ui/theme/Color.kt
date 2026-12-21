package com.example.liftassistant.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Brand palette: "Gilded Eve" (colorffy.com/palettes/I8OoTaqVoFXrnEywj46v), chosen by Nick.
 * The five palette colors anchor the scheme; the other roles are tones of the same hues
 * (Material HCT tonal palettes) so contrast meets Material's guidance in both modes.
 */
val Midnight = Color(0xFF0B1626)
val Navy = Color(0xFF1B2D42)
val Gold = Color(0xFFCBA052)
val Cream = Color(0xFFF3E5C8)
val White = Color(0xFFFFFFFF)

// Gold tones
private val Gold10 = Color(0xFF271900)
private val Gold30 = Color(0xFF5E4100)
private val Gold40 = Color(0xFF7B580F)
private val Gold80 = Color(0xFFEEBF6E)
private val Gold90 = Color(0xFFFFDEA9)

// Navy tones
private val Navy10 = Color(0xFF091C31)
private val Navy30 = Color(0xFF36485E)
private val Navy40 = Color(0xFF4E6077)
private val Navy80 = Color(0xFFB6C8E3)
private val Navy90 = Color(0xFFD2E4FF)

// Cream tones
private val Cream30 = Color(0xFF4F4631)
private val Cream40 = Color(0xFF675D47)
private val Cream80 = Color(0xFFD2C5AA)

/** Dark mode is the brand's home: midnight surfaces, navy cards, gold accents, cream text. */
internal val DarkColors = darkColorScheme(
    primary = Gold,
    onPrimary = Midnight,
    primaryContainer = Gold,
    onPrimaryContainer = Midnight,
    inversePrimary = Gold40,
    secondary = Navy80,
    onSecondary = Navy10,
    secondaryContainer = Navy30,
    onSecondaryContainer = Navy90,
    tertiary = Cream80,
    onTertiary = Color(0xFF37301C),
    tertiaryContainer = Cream30,
    onTertiaryContainer = Cream,
    background = Midnight,
    onBackground = Cream,
    surface = Midnight,
    onSurface = Cream,
    surfaceVariant = Navy,
    onSurfaceVariant = Color(0xFFC3C9D6),
    surfaceTint = Gold,
    inverseSurface = Cream,
    inverseOnSurface = Navy,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF6D778B),
    outlineVariant = Color(0xFF2F3A4B),
    scrim = Color.Black,
    surfaceBright = Color(0xFF2A3C52),
    surfaceDim = Midnight,
    surfaceContainerLowest = Color(0xFF07101D),
    surfaceContainerLow = Color(0xFF0F1B2C),
    surfaceContainer = Color(0xFF132234),
    surfaceContainerHigh = Color(0xFF17283B),
    surfaceContainerHighest = Navy,
)

/** Light mode: warm white surfaces, cream cards, navy actions, gold highlights. */
internal val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = White,
    primaryContainer = Gold,
    onPrimaryContainer = Midnight,
    inversePrimary = Gold,
    secondary = Gold40,
    onSecondary = White,
    secondaryContainer = Gold90,
    onSecondaryContainer = Gold10,
    tertiary = Navy40,
    onTertiary = White,
    tertiaryContainer = Navy90,
    onTertiaryContainer = Navy10,
    background = Color(0xFFFFFCF7),
    onBackground = Midnight,
    surface = Color(0xFFFFFCF7),
    onSurface = Midnight,
    surfaceVariant = Cream,
    onSurfaceVariant = Color(0xFF4A505E),
    surfaceTint = Navy,
    inverseSurface = Navy,
    inverseOnSurface = Cream,
    error = Color(0xFFBA1A1A),
    onError = White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF7A8091),
    outlineVariant = Color(0xFFD9CFBA),
    scrim = Color.Black,
    surfaceBright = Color(0xFFFFFCF7),
    surfaceDim = Color(0xFFE6DCC6),
    surfaceContainerLowest = White,
    surfaceContainerLow = Color(0xFFFCF6EA),
    surfaceContainer = Color(0xFFF9F0DE),
    surfaceContainerHigh = Color(0xFFF6EBD3),
    surfaceContainerHighest = Cream,
)
