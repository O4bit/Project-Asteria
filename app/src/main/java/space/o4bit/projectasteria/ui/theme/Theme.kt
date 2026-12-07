package space.o4bit.projectasteria.ui.theme
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import space.o4bit.projectasteria.data.preferences.ColorStyle
private val DarkColorScheme = darkColorScheme(
    primary = CosmicAccent,
    onPrimary = Color(0xFF002435),
    primaryContainer = Color(0xFF004D70),
    onPrimaryContainer = Color(0xFFBDE9FF),
    inversePrimary = Color(0xFF00618F),
    secondary = StardustSilver,
    onSecondary = Color(0xFF162342),
    secondaryContainer = Color(0xFF2D3C65),
    onSecondaryContainer = Color(0xFFDCE4FF),
    tertiary = Color(0xFFDDB8FF),
    onTertiary = Color(0xFF300E4B),
    tertiaryContainer = Color(0xFF4A3062),
    onTertiaryContainer = Color(0xFFF0DBFF),
    background = SpaceBlack,
    surface = DeepSpace,
    onBackground = StardustSilver,
    onSurface = StardustSilver,
    surfaceTint = CosmicAccent,
    surfaceVariant = Color(0xFF38445B),
    onSurfaceVariant = Color(0xFFBBC7DE),
    surfaceDim = Color(0xFF0A1128),
    surfaceBright = Color(0xFF2F3A56),
    surfaceContainerLowest = Color(0xFF050B1B),
    surfaceContainerLow = Color(0xFF101A31),
    surfaceContainer = Color(0xFF152036),
    surfaceContainerHigh = Color(0xFF1D2941),
    surfaceContainerHighest = Color(0xFF27334D),
    outline = Color(0xFF8391AA),
    outlineVariant = Color(0xFF46536A)
)
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00618F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9E9FF),
    onPrimaryContainer = Color(0xFF002E47),
    inversePrimary = CosmicAccent,
    secondary = Color(0xFF465778),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE5FF),
    onSecondaryContainer = Color(0xFF182846),
    tertiary = Color(0xFF794085),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF6DCFF),
    onTertiaryContainer = Color(0xFF351743),
    background = Color.White,
    surface = Color(0xFFF8F9FA),
    onBackground = SpaceBlack,
    onSurface = SpaceBlack,
    surfaceTint = Color(0xFF00618F),
    surfaceVariant = Color(0xFFE0E7F5),
    onSurfaceVariant = Color(0xFF46536A),
    surfaceDim = Color(0xFFD6DDE8),
    surfaceBright = Color(0xFFFAFCFF),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F6FB),
    surfaceContainer = Color(0xFFEBF1F8),
    surfaceContainerHigh = Color(0xFFE4ECF6),
    surfaceContainerHighest = Color(0xFFDDE7F3),
    outline = Color(0xFF67758F),
    outlineVariant = Color(0xFFBDC7DB)
)
private val MonochromeDarkColorScheme = DarkColorScheme.monochrome()
private val MonochromeLightColorScheme = LightColorScheme.monochrome()

@Composable
fun ProjectAsteriaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorStyle: ColorStyle = ColorStyle.MATERIAL_YOU,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        colorStyle == ColorStyle.MONOCHROME -> if (darkTheme) MonochromeDarkColorScheme else MonochromeLightColorScheme
        colorStyle == ColorStyle.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }.let {
        if (darkTheme && pureBlack) {
            it.copy(
                background              = Color.Black,
                surface                 = Color.Black,
                surfaceVariant          = Color(0xFF171717),
                surfaceDim              = Color.Black,
                surfaceContainerLowest  = Color.Black,
                surfaceContainerLow     = Color(0xFF0A0A0A),
                surfaceContainer        = Color(0xFF111111),
                surfaceContainerHigh    = Color(0xFF1A1A1A),
                surfaceContainerHighest = Color(0xFF1F1F1F),
                surfaceBright           = Color(0xFF2A2A2A)
            )
        } else it
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as Activity
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AsteriaShapes
    ) {
        CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground, content = content)
    }
}
private val AsteriaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun ColorScheme.monochrome() = copy(
    primary = primary.gray(),
    onPrimary = onPrimary.gray(),
    primaryContainer = primaryContainer.gray(),
    onPrimaryContainer = onPrimaryContainer.gray(),
    inversePrimary = inversePrimary.gray(),
    secondary = secondary.gray(),
    onSecondary = onSecondary.gray(),
    secondaryContainer = secondaryContainer.gray(),
    onSecondaryContainer = onSecondaryContainer.gray(),
    tertiary = tertiary.gray(),
    onTertiary = onTertiary.gray(),
    tertiaryContainer = tertiaryContainer.gray(),
    onTertiaryContainer = onTertiaryContainer.gray(),
    background = background.gray(),
    onBackground = onBackground.gray(),
    surface = surface.gray(),
    onSurface = onSurface.gray(),
    surfaceVariant = surfaceVariant.gray(),
    onSurfaceVariant = onSurfaceVariant.gray(),
    surfaceTint = surfaceTint.gray(),
    inverseSurface = inverseSurface.gray(),
    inverseOnSurface = inverseOnSurface.gray(),
    outline = outline.gray(),
    outlineVariant = outlineVariant.gray(),
    surfaceDim = surfaceDim.gray(),
    surfaceBright = surfaceBright.gray(),
    surfaceContainerLowest = surfaceContainerLowest.gray(),
    surfaceContainerLow = surfaceContainerLow.gray(),
    surfaceContainer = surfaceContainer.gray(),
    surfaceContainerHigh = surfaceContainerHigh.gray(),
    surfaceContainerHighest = surfaceContainerHighest.gray(),
    primaryFixed = primaryFixed.gray(),
    primaryFixedDim = primaryFixedDim.gray(),
    onPrimaryFixed = onPrimaryFixed.gray(),
    onPrimaryFixedVariant = onPrimaryFixedVariant.gray(),
    secondaryFixed = secondaryFixed.gray(),
    secondaryFixedDim = secondaryFixedDim.gray(),
    onSecondaryFixed = onSecondaryFixed.gray(),
    onSecondaryFixedVariant = onSecondaryFixedVariant.gray(),
    tertiaryFixed = tertiaryFixed.gray(),
    tertiaryFixedDim = tertiaryFixedDim.gray(),
    onTertiaryFixed = onTertiaryFixed.gray(),
    onTertiaryFixedVariant = onTertiaryFixedVariant.gray()
)

private fun Color.gray(): Color {
    val luminance = luminance()
    return Color(luminance, luminance, luminance, alpha, ColorSpaces.LinearSrgb).convert(ColorSpaces.Srgb)
}
