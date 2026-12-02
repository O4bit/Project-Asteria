package space.o4bit.projectasteria.ui.components

import space.o4bit.projectasteria.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import space.o4bit.projectasteria.ui.theme.LocalFrostedSurfacesEnabled

private val HeaderShape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)

@Composable
internal fun Modifier.asteriaHeaderTint(): Modifier =
    background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f), HeaderShape)

@Composable
internal fun asteriaCardColors(featured: Boolean = false) = CardDefaults.cardColors(
    containerColor = (if (featured) MaterialTheme.colorScheme.surfaceContainerHigh
    else MaterialTheme.colorScheme.surfaceContainer).copy(alpha = 0.84f),
    contentColor = MaterialTheme.colorScheme.onSurface
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AsteriaHeader(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    backdrop: Modifier? = null
) {
    val colors = MaterialTheme.colorScheme
    TopAppBar(
        title = title,
        navigationIcon = navigationIcon,
        actions = actions,
        modifier = modifier.then(backdrop ?: Modifier.asteriaHeaderTint()),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = colors.onBackground,
            navigationIconContentColor = colors.onBackground,
            actionIconContentColor = colors.onSurface
        )
    )
}

@OptIn(ExperimentalHazeApi::class)
@Composable
internal fun Modifier.asteriaGlass(hazeState: HazeState?): Modifier {
    val colors = MaterialTheme.colorScheme
    val surface = colors.surfaceContainerHigh
    if (hazeState == null) return background(surface)

    val backdrop = colors.background
    val style = remember(surface, backdrop) {
        HazeStyle(
            backgroundColor = backdrop,
            tint = HazeTint(surface.copy(alpha = if (surface.luminance() > 0.5f) 0.60f else 0.70f)),
            blurRadius = 20.dp,
            noiseFactor = 0f,
            fallbackTint = HazeTint(surface)
        )
    }
    return hazeEffect(state = hazeState, style = style) {
        inputScale = HazeInputScale.Fixed(0.33f)
    }
}

@Composable
internal fun AsteriaBackButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale = animateFloatAsState(if (pressed) 0.88f else 1f, label = "back arrow")
    val colors = MaterialTheme.colorScheme

    FilledTonalIconButton(
        onClick = onClick,
        interactionSource = interaction,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = colors.surfaceContainerHighest,
            contentColor = colors.onSurface
        ),
        modifier = Modifier.padding(start = 4.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.ui_back),
            modifier = Modifier.graphicsLayer {
                scaleX = pressScale.value
                scaleY = pressScale.value
            }
        )
    }
}

@Composable
internal fun AsteriaFrostedScaffold(
    showHeaderBackdrop: Boolean,
    topBar: @Composable (Modifier?) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit
) {
    val haze = if (showHeaderBackdrop && LocalFrostedSurfacesEnabled.current) rememberHazeState() else null
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            topBar(if (showHeaderBackdrop) Modifier.clip(HeaderShape).asteriaGlass(haze) else null)
        }
    ) { insets ->
        val source = if (haze != null) Modifier.hazeSource(haze) else Modifier
        Box(Modifier.fillMaxSize().then(source)) {
            content(insets)
        }
    }
}
