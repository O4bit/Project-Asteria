package space.o4bit.projectasteria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.data.preferences.BackgroundPreferencesRepository
import space.o4bit.projectasteria.ui.components.backgrounds.CirclesBackground
import space.o4bit.projectasteria.ui.components.backgrounds.FireworksBackground
import space.o4bit.projectasteria.ui.components.backgrounds.GridBackground
import space.o4bit.projectasteria.ui.components.backgrounds.HalloweenBackground
import space.o4bit.projectasteria.ui.components.backgrounds.LavaBackground
import space.o4bit.projectasteria.ui.components.backgrounds.LocalPauseBackgroundMotion
import space.o4bit.projectasteria.ui.components.backgrounds.MatrixBackground
import space.o4bit.projectasteria.ui.components.backgrounds.MeshBackground
import space.o4bit.projectasteria.ui.components.backgrounds.ParticlesBackground
import space.o4bit.projectasteria.ui.components.backgrounds.RingsBackground
import space.o4bit.projectasteria.ui.components.backgrounds.ShapesBackground
import space.o4bit.projectasteria.ui.components.backgrounds.SnowBackground
import space.o4bit.projectasteria.ui.theme.SeasonalEvent
import space.o4bit.projectasteria.ui.theme.SeasonalEvent.Companion.backgroundOver
import java.time.LocalDate

@Composable
fun AnimatedBackground(
    modifier: Modifier = Modifier,
    type: BackgroundType = BackgroundType.DEFAULT,
    launchSpeedMultiplier: Float = 1f,
    applySeasonalOverride: Boolean = true,
    pauseMotion: () -> Boolean = { false },
    completionPulse: Long = 0L,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val bgPrefs = remember(context) {
        (context.applicationContext as AsteriaApplication).backgroundPreferences
    }
    val parallaxPreference by bgPrefs.enableParallax.collectAsStateWithLifecycle(initialValue = true)
    val enableParallax = parallaxPreference && launchSpeedMultiplier != 0f
    val seasonalThemes by bgPrefs.seasonalThemes.collectAsStateWithLifecycle(initialValue = true)
    val randomInterval by bgPrefs.randomInterval.collectAsStateWithLifecycle(initialValue = RandomInterval.ON_LAUNCH)

    val date = rememberBackgroundDate()
    val activeSeasonalEvent = remember(date) { SeasonalEvent.on(date) }
    val seasonallyResolved = if (applySeasonalOverride) {
        activeSeasonalEvent.backgroundOver(type, seasonalThemes)
    } else {
        type
    }

    val effectiveType = if (seasonallyResolved == BackgroundType.RANDOM) {
        rememberShuffledBackground(bgPrefs, randomInterval, date)
    } else {
        seasonallyResolved
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                CompositionLocalProvider(LocalPauseBackgroundMotion provides pauseMotion) {
                    val backgroundModifier = Modifier.fillMaxSize()
                    when (effectiveType) {
                        BackgroundType.CIRCLES -> CirclesBackground(backgroundModifier, enableParallax, launchSpeedMultiplier)
                        BackgroundType.RINGS -> RingsBackground(backgroundModifier, enableParallax, launchSpeedMultiplier)
                        BackgroundType.MESH -> MeshBackground(backgroundModifier, enableParallax, launchSpeedMultiplier)
                        BackgroundType.SPACE -> SpaceBackground(backgroundModifier, enableParallax, launchSpeedMultiplier) {}
                        BackgroundType.SHAPES -> ShapesBackground(backgroundModifier, enableParallax, launchSpeedMultiplier)
                        BackgroundType.SNOW -> SnowBackground(backgroundModifier, enableParallax, launchSpeedMultiplier, completionPulse)
                        BackgroundType.GRID -> GridBackground(backgroundModifier, enableParallax, launchSpeedMultiplier)
                        BackgroundType.PARTICLES -> ParticlesBackground(backgroundModifier, enableParallax, launchSpeedMultiplier)
                        BackgroundType.LAVA -> LavaBackground(backgroundModifier, enableParallax, launchSpeedMultiplier, completionPulse)
                        BackgroundType.MATRIX -> MatrixBackground(backgroundModifier, enableParallax, launchSpeedMultiplier, completionPulse)
                        BackgroundType.HALLOWEEN -> HalloweenBackground(backgroundModifier, enableParallax, launchSpeedMultiplier, completionPulse)
                        BackgroundType.FIREWORKS -> FireworksBackground(backgroundModifier, enableParallax, launchSpeedMultiplier, completionPulse)
                        BackgroundType.NONE, BackgroundType.RANDOM -> Unit
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun rememberShuffledBackground(
    preferences: BackgroundPreferencesRepository,
    interval: RandomInterval,
    date: LocalDate
): BackgroundType {
    val shuffle by preferences.shufflePreferences.collectAsStateWithLifecycle(initialValue = null)
    val resolved = remember(interval, date, shuffle) {
        shuffle?.let { BackgroundShuffle.choose(interval, date, it.matrixUnlocked, it.previousLaunch) }
            ?: BackgroundType.DEFAULT
    }
    if (interval == RandomInterval.ON_LAUNCH && shuffle != null) {
        LaunchedEffect(preferences, resolved) {
            preferences.rememberRandomBackgroundForLaunch(resolved)
        }
    }
    return resolved
}
