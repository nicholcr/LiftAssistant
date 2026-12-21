package com.example.liftassistant.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.liftassistant.R

/**
 * Barlow Condensed (SIL Open Font License, bundled so the app stays offline) gives headings,
 * timers and weights an athletic, scoreboard feel. Body and label text stay on the system font
 * for readability.
 */
val BarlowCondensed = FontFamily(
    Font(R.font.barlow_condensed_medium, FontWeight.Medium),
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
)

/** Tabular figures, so columns of weights and reps line up and timers don't jitter. */
private const val TabularFigures = "tnum"

private val Base = Typography()

private fun TextStyle.display(weight: FontWeight, size: Int, lineHeight: Int) = copy(
    fontFamily = BarlowCondensed,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = 0.sp,
    fontFeatureSettings = TabularFigures,
)

val Typography = Typography(
    displayLarge = Base.displayLarge.display(FontWeight.Bold, 60, 64),
    displayMedium = Base.displayMedium.display(FontWeight.Bold, 48, 52),
    displaySmall = Base.displaySmall.display(FontWeight.Bold, 38, 44),
    headlineLarge = Base.headlineLarge.display(FontWeight.SemiBold, 34, 40),
    headlineMedium = Base.headlineMedium.display(FontWeight.SemiBold, 30, 36),
    headlineSmall = Base.headlineSmall.display(FontWeight.SemiBold, 26, 32),
    titleLarge = Base.titleLarge.display(FontWeight.SemiBold, 24, 30),
    titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = Base.titleSmall,
    bodyLarge = Base.bodyLarge,
    bodyMedium = Base.bodyMedium,
    bodySmall = Base.bodySmall,
    labelLarge = Base.labelLarge,
    labelMedium = Base.labelMedium,
    labelSmall = Base.labelSmall,
)

/**
 * For numbers that are the point of a row (weights, reps, durations) when the surrounding
 * style is body or label text: same size, tabular figures.
 */
fun TextStyle.tabularNumbers(): TextStyle = copy(fontFeatureSettings = TabularFigures)
