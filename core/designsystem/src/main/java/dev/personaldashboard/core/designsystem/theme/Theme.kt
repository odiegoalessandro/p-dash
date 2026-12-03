package dev.personaldashboard.core.designsystem.theme

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.common.preferences.ThemeMode

/**
 * Applies the PDash Material 3 theme. Dark is the default (R3.03); callers pass
 * [ThemeMode.LIGHT] or [ThemeMode.SYSTEM] once the persisted preference is read.
 */
@Composable
fun PDashTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val uiMode = LocalConfiguration.current.uiMode
    val systemInDarkTheme =
        (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val useDarkColors = themeMode.isDark(systemInDarkTheme)
    MaterialTheme(
        colorScheme = if (useDarkColors) pdashDarkColorScheme else pdashLightColorScheme,
        shapes = pdashShapes,
        typography = pdashTypography,
        content = content,
    )
}

@Preview(name = "Dark")
@Composable
internal fun PDashThemeDarkPreview() {
    PDashTheme(themeMode = ThemeMode.DARK) { ThemePreviewContent() }
}

@Preview(name = "Light")
@Composable
internal fun PDashThemeLightPreview() {
    PDashTheme(themeMode = ThemeMode.LIGHT) { ThemePreviewContent() }
}

@Composable
private fun ThemePreviewContent() {
    Column(modifier = Modifier.padding(all = 16.dp)) {
        Text(text = "PDash", style = MaterialTheme.typography.headlineSmall)
        Text(text = "Dashboard preview", style = MaterialTheme.typography.bodyMedium)
    }
}
