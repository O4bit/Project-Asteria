package space.o4bit.projectasteria.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import space.o4bit.projectasteria.data.preferences.ThemeMode
import space.o4bit.projectasteria.data.preferences.ThemePreferences
import space.o4bit.projectasteria.data.preferences.ThemePreferencesRepository

val LocalFrostedSurfacesEnabled = staticCompositionLocalOf { true }

@Composable
fun ThemedApp(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val themePreferences = remember(context) { ThemePreferencesRepository(context) }
    val appearance by themePreferences.values.collectAsStateWithLifecycle(initialValue = ThemePreferences())
    val darkTheme = when (appearance.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    ProjectAsteriaTheme(
        darkTheme = darkTheme,
        dynamicColor = appearance.dynamicColor,
        pureBlack = appearance.mode == ThemeMode.AMOLED
    ) {
        CompositionLocalProvider(LocalFrostedSurfacesEnabled provides appearance.frostedSurfaces, content = content)
    }
}
