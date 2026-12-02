package space.o4bit.projectasteria.ui.components.settings

import space.o4bit.projectasteria.data.preferences.ThemeMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Grid3x3
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pentagon
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.ui.components.AnimatedBackground
import space.o4bit.projectasteria.ui.components.BackgroundType
import space.o4bit.projectasteria.ui.components.RandomInterval
import space.o4bit.projectasteria.ui.theme.SeasonalEvent
import space.o4bit.projectasteria.ui.theme.SeasonalEvent.Companion.backgroundOver

@Composable
fun ModernIconOptionCard(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showCheckmark: Boolean = true
) {
    val shape = remember { RoundedCornerShape(12.dp) }

    val backgroundColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
            selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
        },
        animationSpec = tween(200),
        label = "bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
            selected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        },
        animationSpec = tween(200),
        label = "border"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            selected -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "content"
    )

    Surface(
        modifier = modifier
            .height(64.dp)
            .clip(shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(if (selected && enabled) 2.dp else 1.dp, borderColor)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (selected && showCheckmark && enabled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
            ) {
                ThemedIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected && enabled) FontWeight.SemiBold else FontWeight.Normal,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ThemeSelector(
    selectedMode: ThemeMode,
    dynamicColor: Boolean,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit
) {
    val shape = remember { RoundedCornerShape(16.dp) }
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val canFitFourColumns = LocalConfiguration.current.screenWidthDp >= 424 && LocalDensity.current.fontScale <= 1.2f

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.ui_theme_mode),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            val modes = remember {
                listOf(
                    Triple(ThemeMode.SYSTEM, R.string.ui_theme_system, Icons.Outlined.Contrast),
                    Triple(ThemeMode.LIGHT, R.string.ui_theme_light, Icons.Outlined.LightMode),
                    Triple(ThemeMode.DARK, R.string.ui_theme_dark, Icons.Outlined.DarkMode),
                    Triple(ThemeMode.AMOLED, R.string.ui_theme_amoled, Icons.Outlined.NightsStay)
                )
            }

            OptionGrid(modes, if (canFitFourColumns) 4 else 2, Modifier.selectableGroup()) { (key, label, icon), cellModifier ->
                ModernIconOptionCard(
                    selected = selectedMode == key,
                    onClick = { onThemeModeChanged(key) },
                    icon = icon,
                    label = stringResource(label),
                    modifier = cellModifier,
                    showCheckmark = true
                )
            }

            if (supportsDynamicColor) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                Text(
                    text = stringResource(R.string.ui_color_style),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                val styles = remember {
                    listOf(
                        Triple(false, R.string.ui_color_default, Icons.Outlined.Palette),
                        Triple(true, R.string.ui_color_material_you, Icons.Outlined.AutoAwesome)
                    )
                }

                OptionGrid(styles, 2, Modifier.selectableGroup()) { (isMaterialYou, label, icon), cellModifier ->
                    ModernIconOptionCard(
                        selected = dynamicColor == isMaterialYou,
                        onClick = { onDynamicColorChanged(isMaterialYou) },
                        icon = icon,
                        label = stringResource(label),
                        modifier = cellModifier,
                        showCheckmark = true
                    )
                }
            }
        }
    }
}

@Composable
fun BackgroundSelector(
    selectedBackground: BackgroundType,
    onBackgroundSelected: (BackgroundType) -> Unit
) {
    val columns = 3
    SectionCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OptionGrid(
                items = BackgroundType.USER_SELECTABLE,
                columns = columns
            ) { bgType, cellModifier ->
                ModernIconOptionCard(
                    selected = selectedBackground == bgType,
                    onClick = { onBackgroundSelected(bgType) },
                    icon = getBackgroundIcon(bgType),
                    label = bgType.displayName,
                    modifier = cellModifier
                )
            }
        }
    }
}

@Composable
fun BackgroundPickerDialog(
    currentBackground: BackgroundType,
    enableParallax: Boolean,
    seasonalThemes: Boolean,
    randomInterval: RandomInterval,
    onBackgroundSelected: (BackgroundType) -> Unit,
    onParallaxChanged: (Boolean) -> Unit,
    onSeasonalThemesChanged: (Boolean) -> Unit,
    onRandomIntervalChanged: (RandomInterval) -> Unit,
    onDismiss: () -> Unit
) {
    val activeSeasonalEvent = remember { SeasonalEvent.on() }
    val seasonalForced = seasonalThemes && activeSeasonalEvent != null
    val effectiveBackground = activeSeasonalEvent.backgroundOver(currentBackground, seasonalThemes)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            AnimatedBackground(
                type = effectiveBackground,
                applySeasonalOverride = false,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    tonalElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Animation Type",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OptionGrid(
                            items = BackgroundType.USER_SELECTABLE,
                            columns = 3
                        ) { bgType, cellModifier ->
                            ModernIconOptionCard(
                                selected = currentBackground == bgType,
                                onClick = { onBackgroundSelected(bgType) },
                                icon = getBackgroundIcon(bgType),
                                label = bgType.displayName,
                                modifier = cellModifier,
                                enabled = !seasonalForced,
                                showCheckmark = true
                            )
                        }

                        AnimatedVisibility(
                            visible = currentBackground == BackgroundType.RANDOM && !seasonalForced,
                            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(150))
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Change Interval",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RandomInterval.entries.forEach { interval ->
                                        val isSelected = randomInterval == interval
                                        Surface(
                                            onClick = { onRandomIntervalChanged(interval) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            } else {
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                                            },
                                            border = BorderStroke(
                                                if (isSelected) 2.dp else 1.dp,
                                                if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                                }
                                            )
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = interval.displayName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsGroup {
                            SettingsSwitchItem(
                                icon = Icons.Outlined.ScreenRotation,
                                title = "Parallax Effect",
                                description = "Subtle motion when tilting your device",
                                checked = enableParallax,
                                onCheckedChange = onParallaxChanged,
                                enabled = effectiveBackground != BackgroundType.NONE
                            )

                            SettingsDivider()

                            SettingsSwitchItem(
                                icon = Icons.Outlined.Celebration,
                                title = "Seasonal Themes",
                                description = "Automatically activate festive backgrounds on holidays",
                                checked = seasonalThemes,
                                onCheckedChange = onSeasonalThemesChanged
                            )
                        }

                        AnimatedVisibility(
                            visible = seasonalForced,
                            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(150))
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ThemedIcon(
                                        imageVector = Icons.Outlined.Celebration,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "${activeSeasonalEvent?.displayName ?: "Seasonal"} theme is active. Turn off Seasonal Themes to pick another animation.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

fun getBackgroundIcon(type: BackgroundType): ImageVector = when (type) {
    BackgroundType.STARRY -> Icons.Outlined.Star
    BackgroundType.SPACE -> Icons.Outlined.NightsStay
    BackgroundType.CIRCLES -> Icons.Outlined.Circle
    BackgroundType.RINGS -> Icons.Outlined.RadioButtonUnchecked
    BackgroundType.MESH -> Icons.Outlined.Grid3x3
    BackgroundType.NEBULA_FLOW -> Icons.Outlined.BubbleChart
    BackgroundType.SIGNAL_RAIN -> Icons.Outlined.Grid3x3
    BackgroundType.SHAPES -> Icons.Outlined.Pentagon
    BackgroundType.GRID -> Icons.Outlined.Apps
    BackgroundType.PARTICLES -> Icons.Outlined.BubbleChart
    BackgroundType.SNOW -> Icons.Outlined.AutoAwesome
    BackgroundType.HALLOWEEN -> Icons.Outlined.Celebration
    BackgroundType.FIREWORKS -> Icons.Outlined.Celebration
    BackgroundType.RANDOM -> Icons.Outlined.Shuffle
    BackgroundType.NONE -> Icons.Outlined.VisibilityOff
}
