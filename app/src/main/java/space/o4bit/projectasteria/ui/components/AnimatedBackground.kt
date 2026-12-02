package space.o4bit.projectasteria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.ui.components.backgrounds.CirclesBackground
import space.o4bit.projectasteria.ui.components.backgrounds.FireworksBackground
import space.o4bit.projectasteria.ui.components.backgrounds.GridBackground
import space.o4bit.projectasteria.ui.components.backgrounds.HalloweenBackground
import space.o4bit.projectasteria.ui.components.backgrounds.LocalPauseBackgroundMotion
import space.o4bit.projectasteria.ui.components.backgrounds.MeshBackground
import space.o4bit.projectasteria.ui.components.backgrounds.NebulaFlowBackground
import space.o4bit.projectasteria.ui.components.backgrounds.ParticlesBackground
import space.o4bit.projectasteria.ui.components.backgrounds.RingsBackground
import space.o4bit.projectasteria.ui.components.backgrounds.ShapesBackground
import space.o4bit.projectasteria.ui.components.backgrounds.SnowBackground
import space.o4bit.projectasteria.ui.components.backgrounds.SignalRainBackground
import space.o4bit.projectasteria.ui.theme.SeasonalEvent
import space.o4bit.projectasteria.ui.theme.SeasonalEvent.Companion.backgroundOver
import kotlin.random.Random

@Composable
fun AnimatedBackground(
    modifier: Modifier = Modifier,
    type: BackgroundType = BackgroundType.DEFAULT,
    launchSpeedMultiplier: Float = 1f,
    applySeasonalOverride: Boolean = true,
    pauseMotion: () -> Boolean = { false },
    content: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val bgPrefs = remember(context) {
        (context.applicationContext as AsteriaApplication).backgroundPreferences
    }
    val enableParallax by bgPrefs.enableParallax.collectAsStateWithLifecycle(initialValue = true)
    val seasonalThemes by bgPrefs.seasonalThemes.collectAsStateWithLifecycle(initialValue = true)
    val randomInterval by bgPrefs.randomInterval.collectAsStateWithLifecycle(initialValue = RandomInterval.ON_LAUNCH)

    val activeSeasonalEvent = remember { SeasonalEvent.on() }
    val seasonallyResolved = if (applySeasonalOverride) {
        activeSeasonalEvent.backgroundOver(type, seasonalThemes)
    } else {
        type
    }

    val randomSeed = remember(randomInterval) {
        when (randomInterval) {
            RandomInterval.ON_LAUNCH -> System.nanoTime()
            else -> System.currentTimeMillis() / randomInterval.durationMs
        }
    }

    val effectiveType = remember(seasonallyResolved, randomSeed) {
        if (seasonallyResolved == BackgroundType.RANDOM) {
            val rng = if (randomSeed != 0L) Random(randomSeed) else Random.Default
            BackgroundType.RANDOM_ELIGIBLE.random(rng)
        } else {
            seasonallyResolved
        }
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
                    when (effectiveType) {
                        BackgroundType.STARRY -> StarryBackground(
                            modifier = Modifier.fillMaxSize(),
                            enableParallax = enableParallax
                        ) {}
                        BackgroundType.SPACE -> SpaceBackground(
                            modifier = Modifier.fillMaxSize(),
                            enableParallax = enableParallax,
                            speedMultiplier = launchSpeedMultiplier
                        ) {}
                        BackgroundType.CIRCLES -> CirclesBackground(
                            modifier = Modifier.fillMaxSize(),
                            enableParallax = enableParallax
                        )
                        BackgroundType.RINGS -> RingsBackground(
                            modifier = Modifier.fillMaxSize(),
                            enableParallax = enableParallax
                        )
                        BackgroundType.MESH -> MeshBackground(
                            modifier = Modifier.fillMaxSize(),
                            enableParallax = enableParallax
                        )
                        BackgroundType.NEBULA_FLOW -> NebulaFlowBackground(enableParallax, Modifier.fillMaxSize())
                        BackgroundType.SIGNAL_RAIN -> SignalRainBackground(enableParallax, Modifier.fillMaxSize())
                        BackgroundType.GRID -> GridBackground(
                            modifier = Modifier.fillMaxSize(),
                            enableParallax = enableParallax
                        )
                        BackgroundType.PARTICLES -> ParticlesBackground(
                            modifier = Modifier.fillMaxSize(),
                            enableParallax = enableParallax
                        )
                        BackgroundType.SHAPES -> ShapesBackground(
                            modifier = Modifier.fillMaxSize(),
                            enableParallax = enableParallax
                        )
                        BackgroundType.SNOW -> SnowBackground(
                            modifier = Modifier.fillMaxSize(),
                            enableParallax = enableParallax,
                            speedMultiplier = launchSpeedMultiplier
                        )
                        BackgroundType.HALLOWEEN -> HalloweenBackground(
                            modifier = Modifier.fillMaxSize(),
                            enableParallax = enableParallax,
                            speedMultiplier = launchSpeedMultiplier
                        )
                        BackgroundType.FIREWORKS -> FireworksBackground(
                            modifier = Modifier.fillMaxSize(),
                            enableParallax = enableParallax,
                            speedMultiplier = launchSpeedMultiplier
                        )
                        BackgroundType.RANDOM -> {}
                        BackgroundType.NONE -> {}
                    }
                }
            }
            content()
        }
    }
}
