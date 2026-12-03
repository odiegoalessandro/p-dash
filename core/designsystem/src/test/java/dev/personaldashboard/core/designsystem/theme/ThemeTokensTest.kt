package dev.personaldashboard.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    fun typographyDefinesTitleBodyAndLabelHierarchy() {
        val type = pdashTypography

        assertEquals(24.sp, type.headlineSmall.fontSize)
        assertEquals(22.sp, type.titleLarge.fontSize)
        assertEquals(16.sp, type.titleMedium.fontSize)
        assertEquals(14.sp, type.titleSmall.fontSize)

        assertEquals(16.sp, type.bodyLarge.fontSize)
        assertEquals(14.sp, type.bodyMedium.fontSize)
        assertEquals(12.sp, type.bodySmall.fontSize)

        assertEquals(14.sp, type.labelLarge.fontSize)
        assertEquals(12.sp, type.labelMedium.fontSize)
        assertEquals(11.sp, type.labelSmall.fontSize)
    }

    @Test
    fun typographyWeightsDescendFromHeadlineToBody() {
        val type = pdashTypography

        assertEquals(FontWeight.SemiBold, type.headlineSmall.fontWeight)
        assertEquals(FontWeight.SemiBold, type.titleLarge.fontWeight)
        assertEquals(FontWeight.SemiBold, type.titleMedium.fontWeight)
        assertEquals(FontWeight.SemiBold, type.titleSmall.fontWeight)
        assertEquals(FontWeight.Normal, type.bodyLarge.fontWeight)
        assertEquals(FontWeight.Normal, type.bodyMedium.fontWeight)
        assertEquals(FontWeight.Normal, type.bodySmall.fontWeight)
    }

    @Test
    fun typographySizesUseScalableSpUnits() {
        val type = pdashTypography
        val styles = listOf(
            type.headlineSmall,
            type.titleLarge,
            type.titleMedium,
            type.titleSmall,
            type.bodyLarge,
            type.bodyMedium,
            type.bodySmall,
            type.labelLarge,
            type.labelMedium,
            type.labelSmall,
        )

        // sp (not dp/px) keeps every style responsive to the user's font scale.
        styles.forEach { style ->
            assertEquals(TextUnitType.Sp, style.fontSize.type)
            assertEquals(TextUnitType.Sp, style.lineHeight.type)
            assertEquals(TextUnitType.Sp, style.letterSpacing.type)
        }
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
