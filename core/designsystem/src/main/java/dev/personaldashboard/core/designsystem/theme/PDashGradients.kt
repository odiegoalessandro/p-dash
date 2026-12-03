package dev.personaldashboard.core.designsystem.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Gradient tokens (ADR 0001, D8): a subtle vertical background wash and a single
 * blue→green accent used for the app title / primary emphasis. The colour stops
 * are plain [Color] lists so they are unit-testable without a composition.
 */
object PDashGradients {
    /** Blue→green accent stops, dark to light on the light theme. */
    val accent: List<Color> = listOf(Color(GRADIENT_BLUE), Color(GRADIENT_TEAL))

    /** Top-to-bottom background stops for the requested theme. */
    fun background(dark: Boolean): List<Color> = if (dark) {
        listOf(Color(DARK_BACKGROUND_TOP), Color(DARK_BACKGROUND_BOTTOM))
    } else {
        listOf(Color(LIGHT_BACKGROUND_TOP), Color(LIGHT_BACKGROUND_BOTTOM))
    }

    fun backgroundBrush(dark: Boolean): Brush = Brush.verticalGradient(colors = background(dark))

    fun accentBrush(): Brush = Brush.horizontalGradient(colors = accent)
}
