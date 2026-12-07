package space.o4bit.projectasteria.ui.components

import space.o4bit.projectasteria.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import space.o4bit.projectasteria.ui.theme.LocalColorAccentsEnabled
import space.o4bit.projectasteria.ui.theme.LocalFrostedSurfacesEnabled
import space.o4bit.projectasteria.ui.theme.asteriaOutline

private val HeaderShape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)

internal val LocalScreenHazeState = compositionLocalOf<HazeState?> { null }

@Composable
internal fun Modifier.asteriaHeaderTint(): Modifier =
    background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f), HeaderShape)

@Composable
internal fun asteriaCardColors(featured: Boolean = false): CardColors {
    val colors = MaterialTheme.colorScheme
    val baseColor = if (featured) colors.surfaceContainerHigh else colors.surfaceContainer
    val containerColor = if (featured && LocalColorAccentsEnabled.current) {
        colors.primaryContainer.copy(alpha = 0.24f).compositeOver(baseColor)
    } else baseColor
    return CardDefaults.cardColors(containerColor = containerColor.copy(alpha = 0.84f), contentColor = colors.onSurface)
}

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
    if (hazeState == null) return then(Modifier.background(surface))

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
    return then(
        Modifier.hazeEffect(state = hazeState, style = style) {
            inputScale = HazeInputScale.Fixed(0.33f)
        }
    )
}

@OptIn(ExperimentalHazeApi::class)
@Composable
internal fun Modifier.asteriaFloatingGlass(
    hazeState: HazeState?,
    shape: Shape,
    selected: Boolean = false,
    shadowElevation: Dp = 6.dp
): Modifier {
    val colors = MaterialTheme.colorScheme
    val surface = if (selected) colors.primaryContainer else colors.surfaceContainerHigh
    val glassModifier = if (hazeState == null) {
        Modifier.background(surface)
    } else {
        val backdrop = colors.background
        val tintAlpha = if (selected) {
            if (surface.luminance() > 0.5f) 0.72f else 0.78f
        } else {
            if (surface.luminance() > 0.5f) 0.60f else 0.70f
        }
        val style = remember(surface, backdrop, tintAlpha) {
            HazeStyle(
                backgroundColor = backdrop,
                tint = HazeTint(surface.copy(alpha = tintAlpha)),
                blurRadius = 20.dp,
                noiseFactor = 0f,
                fallbackTint = HazeTint(surface)
            )
        }
        Modifier.hazeEffect(state = hazeState, style = style) {
            inputScale = HazeInputScale.Fixed(0.33f)
        }
    }
    val outlineColor = if (selected) {
        colors.primary.copy(alpha = 0.45f)
    } else {
        colors.outlineVariant.copy(alpha = 0.52f)
    }
    return shadow(elevation = shadowElevation, shape = shape, clip = false)
        .clip(shape)
        .then(glassModifier)
        .then(asteriaOutline(outlineColor)?.let { Modifier.border(it, shape) } ?: Modifier)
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

@Stable
internal class CollapsibleChromeState(
    val visible: Boolean,
    val nestedScrollConnection: NestedScrollConnection
)

@Composable
internal fun rememberCollapsibleChromeState(isAtTop: () -> Boolean): CollapsibleChromeState {
    var hidden by rememberSaveable { mutableStateOf(false) }
    val atTop = isAtTop()
    val thresholdPx = with(LocalDensity.current) { 20.dp.toPx() }
    val connection = remember(thresholdPx) {
        object : NestedScrollConnection {
            private var delta = 0f

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || consumed.y == 0f) return Offset.Zero
                delta = if (consumed.y > 0f) delta.coerceAtLeast(0f) else delta.coerceAtMost(0f)
                delta = (delta + consumed.y).coerceIn(-thresholdPx, thresholdPx)
                if (delta <= -thresholdPx) hidden = true
                if (delta >= thresholdPx) hidden = false
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(atTop) {
        if (atTop) hidden = false
    }
    return CollapsibleChromeState(
        visible = atTop || !hidden,
        nestedScrollConnection = connection
    )
}

@Composable
internal fun AsteriaFloatingChromeScaffold(
    topBar: @Composable (Modifier?) -> Unit,
    modifier: Modifier = Modifier,
    freezeTopPadding: Boolean = false,
    floatingControls: @Composable ColumnScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val screenHaze = if (LocalFrostedSurfacesEnabled.current) rememberHazeState() else null
    val density = LocalDensity.current
    val initialTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp
    var topChromeHeight by remember { mutableStateOf(initialTopPadding) }
    val bottomPadding = LocalFloatingNavBarHeight.current
    val headerBackdrop = if (screenHaze != null) {
        Modifier.clip(HeaderShape).asteriaGlass(screenHaze)
    } else {
        Modifier.asteriaHeaderTint()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (screenHaze != null) Modifier.hazeSource(screenHaze) else Modifier)
        ) {
            content(PaddingValues(top = topChromeHeight, bottom = bottomPadding))
        }
        CompositionLocalProvider(LocalScreenHazeState provides screenHaze) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        if (!freezeTopPadding || topChromeHeight == initialTopPadding) {
                            topChromeHeight = with(density) { size.height.toDp() }
                        }
                    }
            ) {
                topBar(headerBackdrop)
                floatingControls()
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            snackbarHost()
        }
    }
}
