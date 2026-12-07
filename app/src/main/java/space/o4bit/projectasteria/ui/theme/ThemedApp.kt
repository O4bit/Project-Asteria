package space.o4bit.projectasteria.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import space.o4bit.projectasteria.data.preferences.ColorStyle
import space.o4bit.projectasteria.data.preferences.DEFAULT_UI_SCALE_PERCENT
import space.o4bit.projectasteria.data.preferences.ThemeMode
import space.o4bit.projectasteria.data.preferences.ThemePreferences
import space.o4bit.projectasteria.data.preferences.ThemePreferencesRepository

val LocalFrostedSurfacesEnabled = staticCompositionLocalOf { true }
val LocalOutlinesEnabled = staticCompositionLocalOf { true }
val LocalColorAccentsEnabled = staticCompositionLocalOf { true }
val LocalSeasonalGreetingEnabled = staticCompositionLocalOf { true }

@Composable
internal fun asteriaOutline(color: Color, width: Dp = 1.dp): BorderStroke? =
    if (LocalOutlinesEnabled.current) BorderStroke(width, color) else null

@Composable
fun ThemedApp(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val themePreferences = remember(context) { ThemePreferencesRepository(context) }
    val appearance by themePreferences.values.collectAsStateWithLifecycle(initialValue = ThemePreferences())
    val systemDensity = LocalDensity.current
    val appDensity = remember(systemDensity, appearance.uiScalePercent) {
        if (appearance.uiScalePercent == DEFAULT_UI_SCALE_PERCENT) systemDensity
        else systemDensity.withUiScale(appearance.uiScalePercent / 100f)
    }
    val darkTheme = when (appearance.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    ProjectAsteriaTheme(
        darkTheme = darkTheme,
        colorStyle = appearance.colorStyle,
        pureBlack = appearance.pureBlack
    ) {
        CompositionLocalProvider(
            LocalDensity provides appDensity,
            LocalFrostedSurfacesEnabled provides appearance.frostedSurfaces,
            LocalOutlinesEnabled provides appearance.outlines,
            LocalColorAccentsEnabled provides (appearance.colorAccents && appearance.colorStyle != ColorStyle.MONOCHROME),
            LocalSeasonalGreetingEnabled provides appearance.showSeasonalGreeting,
            content = content
        )
    }
}

internal fun Density.withUiScale(scale: Float): Density {
    val systemDensity = this
    return object : Density {
        override val density = systemDensity.density * scale
        override val fontScale = systemDensity.fontScale
        override fun TextUnit.toDp(): Dp = with(systemDensity) { this@toDp.toDp() }
        override fun Dp.toSp(): TextUnit = with(systemDensity) { this@toSp.toSp() }
    }
}
