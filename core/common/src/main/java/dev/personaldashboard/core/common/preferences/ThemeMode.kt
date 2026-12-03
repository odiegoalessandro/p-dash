package dev.personaldashboard.core.common.preferences

/**
 * User-selectable theme. Dark is the default per R3.03; system follows the OS setting.
 */
enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM;

    fun isDark(systemInDarkTheme: Boolean): Boolean =
        when (this) {
            DARK -> true
            LIGHT -> false
            SYSTEM -> systemInDarkTheme
        }
}

internal fun ThemeMode.storageValue(): String = name

internal fun themeModeFromStorage(raw: String?): ThemeMode =
    ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
