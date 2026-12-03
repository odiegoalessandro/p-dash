package dev.personaldashboard.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Dark-first palette (ADR 0001): near-black surfaces, near-white text and a teal
 * blue→green accent. Every Material 3 role is set explicitly so unset roles do
 * not fall back to the baseline purple scheme.
 */

// Dark roles.
private const val DARK_PRIMARY = 0xFF57D9BE
private const val DARK_ON_PRIMARY = 0xFF00382F
private const val DARK_PRIMARY_CONTAINER = 0xFF0F443A
private const val DARK_ON_PRIMARY_CONTAINER = 0xFFB3F5E3
private const val DARK_SECONDARY = 0xFF9FC9BF
private const val DARK_ON_SECONDARY = 0xFF0A332B
private const val DARK_SECONDARY_CONTAINER = 0xFF20443C
private const val DARK_ON_SECONDARY_CONTAINER = 0xFFBBE8DD
private const val DARK_TERTIARY = 0xFF8FC7FF
private const val DARK_ON_TERTIARY = 0xFF003257
private const val DARK_TERTIARY_CONTAINER = 0xFF12466F
private const val DARK_ON_TERTIARY_CONTAINER = 0xFFCFE2FF
private const val DARK_BACKGROUND = 0xFF070B0A
private const val DARK_ON_BACKGROUND = 0xFFE3EDEA
private const val DARK_SURFACE = 0xFF0D1412
private const val DARK_ON_SURFACE = 0xFFE3EDEA
private const val DARK_SURFACE_VARIANT = 0xFF1B2623
private const val DARK_ON_SURFACE_VARIANT = 0xFFA7BDB6
private const val DARK_OUTLINE = 0xFF3E544E
private const val DARK_OUTLINE_VARIANT = 0xFF2A3B36
private const val DARK_ERROR = 0xFFFFB4AB
private const val DARK_ON_ERROR = 0xFF690005
private const val DARK_ERROR_CONTAINER = 0xFF93000A
private const val DARK_ON_ERROR_CONTAINER = 0xFFFFDAD6
internal const val DARK_WARNING = 0xFFFFC46B
internal const val DARK_WARNING_CONTAINER = 0xFF4A3400
internal const val DARK_ON_WARNING_CONTAINER = 0xFFFFDDB0

// Light roles: same hue relationships, kept coherent with the dark theme.
private const val LIGHT_PRIMARY = 0xFF006B5C
private const val LIGHT_ON_PRIMARY = 0xFFFFFFFF
private const val LIGHT_PRIMARY_CONTAINER = 0xFF9EF2DC
private const val LIGHT_ON_PRIMARY_CONTAINER = 0xFF00201A
private const val LIGHT_SECONDARY = 0xFF4A635C
private const val LIGHT_ON_SECONDARY = 0xFFFFFFFF
private const val LIGHT_SECONDARY_CONTAINER = 0xFFCCE8DF
private const val LIGHT_ON_SECONDARY_CONTAINER = 0xFF06201A
private const val LIGHT_TERTIARY = 0xFF25618E
private const val LIGHT_ON_TERTIARY = 0xFFFFFFFF
private const val LIGHT_TERTIARY_CONTAINER = 0xFFCFE5FF
private const val LIGHT_ON_TERTIARY_CONTAINER = 0xFF001D33
private const val LIGHT_BACKGROUND = 0xFFF6FBF9
private const val LIGHT_ON_BACKGROUND = 0xFF121A18
private const val LIGHT_SURFACE = 0xFFFBFDFC
private const val LIGHT_ON_SURFACE = 0xFF121A18
private const val LIGHT_SURFACE_VARIANT = 0xFFDCEAE4
private const val LIGHT_ON_SURFACE_VARIANT = 0xFF45564F
private const val LIGHT_OUTLINE = 0xFF6F7F79
private const val LIGHT_OUTLINE_VARIANT = 0xFFBFCBC5
private const val LIGHT_ERROR = 0xFFBA1A1A
private const val LIGHT_ON_ERROR = 0xFFFFFFFF
private const val LIGHT_ERROR_CONTAINER = 0xFFFFDAD6
private const val LIGHT_ON_ERROR_CONTAINER = 0xFF410002
internal const val LIGHT_WARNING = 0xFF8A5300
internal const val LIGHT_WARNING_CONTAINER = 0xFFFFE0B2
internal const val LIGHT_ON_WARNING_CONTAINER = 0xFF2B1700

// Gradient stops shared by the theme and the dashboard chrome.
internal const val GRADIENT_BLUE = 0xFF5AA8FF
internal const val GRADIENT_TEAL = 0xFF57D9BE
internal const val DARK_BACKGROUND_TOP = 0xFF070B0A
internal const val DARK_BACKGROUND_BOTTOM = 0xFF0C1A16
internal const val LIGHT_BACKGROUND_TOP = 0xFFF6FBF9
internal const val LIGHT_BACKGROUND_BOTTOM = 0xFFE7F4EF

internal val pdashDarkColorScheme = darkColorScheme(
    primary = Color(DARK_PRIMARY),
    onPrimary = Color(DARK_ON_PRIMARY),
    primaryContainer = Color(DARK_PRIMARY_CONTAINER),
    onPrimaryContainer = Color(DARK_ON_PRIMARY_CONTAINER),
    secondary = Color(DARK_SECONDARY),
    onSecondary = Color(DARK_ON_SECONDARY),
    secondaryContainer = Color(DARK_SECONDARY_CONTAINER),
    onSecondaryContainer = Color(DARK_ON_SECONDARY_CONTAINER),
    tertiary = Color(DARK_TERTIARY),
    onTertiary = Color(DARK_ON_TERTIARY),
    tertiaryContainer = Color(DARK_TERTIARY_CONTAINER),
    onTertiaryContainer = Color(DARK_ON_TERTIARY_CONTAINER),
    background = Color(DARK_BACKGROUND),
    onBackground = Color(DARK_ON_BACKGROUND),
    surface = Color(DARK_SURFACE),
    onSurface = Color(DARK_ON_SURFACE),
    surfaceVariant = Color(DARK_SURFACE_VARIANT),
    onSurfaceVariant = Color(DARK_ON_SURFACE_VARIANT),
    outline = Color(DARK_OUTLINE),
    outlineVariant = Color(DARK_OUTLINE_VARIANT),
    error = Color(DARK_ERROR),
    onError = Color(DARK_ON_ERROR),
    errorContainer = Color(DARK_ERROR_CONTAINER),
    onErrorContainer = Color(DARK_ON_ERROR_CONTAINER),
)

internal val pdashLightColorScheme = lightColorScheme(
    primary = Color(LIGHT_PRIMARY),
    onPrimary = Color(LIGHT_ON_PRIMARY),
    primaryContainer = Color(LIGHT_PRIMARY_CONTAINER),
    onPrimaryContainer = Color(LIGHT_ON_PRIMARY_CONTAINER),
    secondary = Color(LIGHT_SECONDARY),
    onSecondary = Color(LIGHT_ON_SECONDARY),
    secondaryContainer = Color(LIGHT_SECONDARY_CONTAINER),
    onSecondaryContainer = Color(LIGHT_ON_SECONDARY_CONTAINER),
    tertiary = Color(LIGHT_TERTIARY),
    onTertiary = Color(LIGHT_ON_TERTIARY),
    tertiaryContainer = Color(LIGHT_TERTIARY_CONTAINER),
    onTertiaryContainer = Color(LIGHT_ON_TERTIARY_CONTAINER),
    background = Color(LIGHT_BACKGROUND),
    onBackground = Color(LIGHT_ON_BACKGROUND),
    surface = Color(LIGHT_SURFACE),
    onSurface = Color(LIGHT_ON_SURFACE),
    surfaceVariant = Color(LIGHT_SURFACE_VARIANT),
    onSurfaceVariant = Color(LIGHT_ON_SURFACE_VARIANT),
    outline = Color(LIGHT_OUTLINE),
    outlineVariant = Color(LIGHT_OUTLINE_VARIANT),
    error = Color(LIGHT_ERROR),
    onError = Color(LIGHT_ON_ERROR),
    errorContainer = Color(LIGHT_ERROR_CONTAINER),
    onErrorContainer = Color(LIGHT_ON_ERROR_CONTAINER),
)
