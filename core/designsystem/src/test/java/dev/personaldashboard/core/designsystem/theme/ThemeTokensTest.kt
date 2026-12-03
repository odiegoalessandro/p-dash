package dev.personaldashboard.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTokensTest {
    @Test
    fun darkSchemeUsesTealAccentAndNearBlackSurfaces() {
        val scheme = pdashDarkColorScheme

        assertEquals(Color(0xFF57D9BE), scheme.primary)
        assertEquals(Color(0xFF070B0A), scheme.background)
        // Text on the dark surfaces is near-white so body copy keeps high contrast.
        assertTrue(scheme.onSurface.luminance() > 0.8f)
        // The background is genuinely near-black, not a mid grey.
        assertTrue(scheme.background.luminance() < 0.05f)
    }

    @Test
    fun everyPrimaryRoleIsOverriddenSoNoDefaultPurpleLeaks() {
        val dark = pdashDarkColorScheme
        val light = pdashLightColorScheme

        // Default Material 3 tertiary is purple; PDash replaces it with a blue.
        assertNotEquals(Color(0xFFD0BCFF), dark.tertiary)
        assertNotEquals(Color(0xFF6750A4), light.primary)
        assertEquals(Color(0xFF006B5C), light.primary)
    }

    @Test
    fun cardShapeTokenIsSixteenDp() {
        assertEquals(RoundedCornerShape(16.dp), pdashShapes.medium)
    }

    @Test
    fun gradientsDefineBackgroundAndBlueToGreenAccent() {
        assertEquals(
            listOf(Color(0xFF070B0A), Color(0xFF0C1A16)),
            PDashGradients.background(dark = true),
        )
        assertEquals(
            listOf(Color(0xFFF6FBF9), Color(0xFFE7F4EF)),
            PDashGradients.background(dark = false),
        )
        assertEquals(listOf(Color(0xFF5AA8FF), Color(0xFF57D9BE)), PDashGradients.accent)
    }
}
