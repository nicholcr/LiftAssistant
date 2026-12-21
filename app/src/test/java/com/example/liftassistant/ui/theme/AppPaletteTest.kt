package com.example.liftassistant.ui.theme

import com.example.liftassistant.settings.ColorSchemeChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppPaletteTest {

    @Test
    fun everyChoiceExceptWallpaperHasItsOwnPalette() {
        val palettes = ColorSchemeChoice.entries.filter { it != ColorSchemeChoice.WALLPAPER }
            .map { AppPalette.of(it) }
        assertEquals(AppPalette.entries.toList(), palettes)
        assertNull(AppPalette.of(ColorSchemeChoice.WALLPAPER))
    }

    @Test
    fun gildedEveIsTheDefaultBrandPalette() {
        assertEquals(AppPalette.GILDED_EVE, AppPalette.of(ColorSchemeChoice.BRAND))
        assertEquals(DarkColors, AppPalette.GILDED_EVE.colors(darkTheme = true))
        assertEquals(LightColors, AppPalette.GILDED_EVE.colors(darkTheme = false))
    }
}
