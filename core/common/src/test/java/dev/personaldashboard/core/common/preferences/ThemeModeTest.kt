package dev.personaldashboard.core.common.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test
    fun darkIsAlwaysDark() {
        assertTrue(ThemeMode.DARK.isDark(systemInDarkTheme = false))
        assertTrue(ThemeMode.DARK.isDark(systemInDarkTheme = true))
    }

    @Test
    fun lightIsNeverDark() {
        assertFalse(ThemeMode.LIGHT.isDark(systemInDarkTheme = false))
        assertFalse(ThemeMode.LIGHT.isDark(systemInDarkTheme = true))
    }

    @Test
    fun systemFollowsTheOsSetting() {
        assertFalse(ThemeMode.SYSTEM.isDark(systemInDarkTheme = false))
        assertTrue(ThemeMode.SYSTEM.isDark(systemInDarkTheme = true))
    }

    @Test
    fun themeModeRoundTripsThroughStorage() {
        ThemeMode.entries.forEach { themeMode ->
            assertEquals(themeMode, themeModeFromStorage(themeMode.storageValue()))
        }
    }

    @Test
    fun unknownStoredThemeModeFallsBackToDark() {
        assertEquals(ThemeMode.DARK, themeModeFromStorage(raw = null))
        assertEquals(ThemeMode.DARK, themeModeFromStorage(raw = "SEPIA"))
    }
}
