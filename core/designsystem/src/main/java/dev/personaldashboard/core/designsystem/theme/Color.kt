package dev.personaldashboard.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private const val DARK_PRIMARY = 0xFFA8C7FA
private const val DARK_ON_PRIMARY = 0xFF0B3050
private const val DARK_PRIMARY_CONTAINER = 0xFF27496D
private const val DARK_ON_PRIMARY_CONTAINER = 0xFFD6E3FF
private const val DARK_SECONDARY = 0xFFBFC6DC
private const val DARK_ON_SECONDARY = 0xFF293042
private const val DARK_SURFACE = 0xFF111318
private const val DARK_ON_SURFACE = 0xFFE2E2E9
private const val DARK_SURFACE_VARIANT = 0xFF44474F
private const val DARK_ON_SURFACE_VARIANT = 0xFFC4C6D0

private const val LIGHT_PRIMARY = 0xFF3B608F
private const val LIGHT_ON_PRIMARY = 0xFFFFFFFF
private const val LIGHT_PRIMARY_CONTAINER = 0xFFD6E3FF
private const val LIGHT_ON_PRIMARY_CONTAINER = 0xFF001B3A
private const val LIGHT_SECONDARY = 0xFF565E71
private const val LIGHT_ON_SECONDARY = 0xFFFFFFFF
private const val LIGHT_SURFACE = 0xFFFDFBFF
private const val LIGHT_ON_SURFACE = 0xFF1A1C1E
private const val LIGHT_SURFACE_VARIANT = 0xFFE1E2EC
private const val LIGHT_ON_SURFACE_VARIANT = 0xFF44474F

internal val pdashDarkColorScheme = darkColorScheme(
    primary = Color(DARK_PRIMARY),
    onPrimary = Color(DARK_ON_PRIMARY),
    primaryContainer = Color(DARK_PRIMARY_CONTAINER),
    onPrimaryContainer = Color(DARK_ON_PRIMARY_CONTAINER),
    secondary = Color(DARK_SECONDARY),
    onSecondary = Color(DARK_ON_SECONDARY),
    surface = Color(DARK_SURFACE),
    onSurface = Color(DARK_ON_SURFACE),
    surfaceVariant = Color(DARK_SURFACE_VARIANT),
    onSurfaceVariant = Color(DARK_ON_SURFACE_VARIANT),
)

internal val pdashLightColorScheme = lightColorScheme(
    primary = Color(LIGHT_PRIMARY),
    onPrimary = Color(LIGHT_ON_PRIMARY),
    primaryContainer = Color(LIGHT_PRIMARY_CONTAINER),
    onPrimaryContainer = Color(LIGHT_ON_PRIMARY_CONTAINER),
    secondary = Color(LIGHT_SECONDARY),
    onSecondary = Color(LIGHT_ON_SECONDARY),
    surface = Color(LIGHT_SURFACE),
    onSurface = Color(LIGHT_ON_SURFACE),
    surfaceVariant = Color(LIGHT_SURFACE_VARIANT),
    onSurfaceVariant = Color(LIGHT_ON_SURFACE_VARIANT),
)
