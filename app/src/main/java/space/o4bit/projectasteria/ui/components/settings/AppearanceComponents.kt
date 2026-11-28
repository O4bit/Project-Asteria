package space.o4bit.projectasteria.ui.components.settings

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import space.o4bit.projectasteria.ui.components.AnimatedBackground
import space.o4bit.projectasteria.ui.components.BackgroundType
import space.o4bit.projectasteria.ui.components.RandomInterval
import space.o4bit.projectasteria.ui.theme.SeasonalEvent
import space.o4bit.projectasteria.ui.theme.SeasonalEvent.Companion.backgroundOver
import space.o4bit.projectasteria.util.darken
import space.o4bit.projectasteria.util.toColorOrNull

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
            selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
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
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            selected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "content"
    )

    Surface(
        modifier = modifier
            .height(64.dp)
            .clip(shape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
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
                    .padding(8.dp)
                    .semantics(mergeDescendants = true) {
                        role = Role.RadioButton
                    },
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
fun CompactOptionCard(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        onClick = onClick,
        enabled = enabled
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics(mergeDescendants = true) { role = Role.RadioButton },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp).let { if (!enabled) it.alpha(0.5f) else it }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.let { if (!enabled) it.alpha(0.5f) else it }
            )
        }
    }
}

@Composable
fun ThemeSelector(
    followSystem: Boolean,
    isDarkMode: Boolean,
    pureBlack: Boolean,
    dynamicColor: Boolean,
    onFollowSystemChanged: (Boolean) -> Unit,
    onDarkModeChanged: (Boolean) -> Unit,
    onPureBlackChanged: (Boolean) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit
) {
    val shape = remember { RoundedCornerShape(16.dp) }
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val selectedMode = when {
        followSystem -> "SYSTEM"
        isDarkMode && pureBlack -> "BLACK"
        isDarkMode -> "DARK"
        else -> "LIGHT"
    }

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
                text = "Theme Mode",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            val modes = remember {
                listOf(
                    Triple("SYSTEM", "System", Icons.Outlined.Contrast),
                    Triple("LIGHT", "Light", Icons.Outlined.LightMode),
                    Triple("DARK", "Dark", Icons.Outlined.DarkMode),
                    Triple("BLACK", "AMOLED", Icons.Outlined.NightsStay)
                )
            }

            OptionGrid(items = modes, columns = 4) { (key, label, icon), cellModifier ->
                ModernIconOptionCard(
                    selected = selectedMode == key,
                    onClick = {
                        when (key) {
                            "SYSTEM" -> {
                                onFollowSystemChanged(true)
                                onPureBlackChanged(false)
                            }
                            "LIGHT" -> {
                                onFollowSystemChanged(false)
                                onDarkModeChanged(false)
                                onPureBlackChanged(false)
                            }
                            "DARK" -> {
                                onFollowSystemChanged(false)
                                onDarkModeChanged(true)
                                onPureBlackChanged(false)
                            }
                            "BLACK" -> {
                                onFollowSystemChanged(false)
                                onDarkModeChanged(true)
                                onPureBlackChanged(true)
                            }
                        }
                    },
                    icon = icon,
                    label = label,
                    modifier = cellModifier,
                    showCheckmark = true
                )
            }

            if (supportsDynamicColor) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                Text(
                    text = "Color Style",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                val styles = remember {
                    listOf(
                        Triple(false, "Custom / Default", Icons.Outlined.Palette),
                        Triple(true, "Material You", Icons.Outlined.AutoAwesome)
                    )
                }

                OptionGrid(items = styles, columns = 2) { (isMaterialYou, label, icon), cellModifier ->
                    ModernIconOptionCard(
                        selected = dynamicColor == isMaterialYou,
                        onClick = { onDynamicColorChanged(isMaterialYou) },
                        icon = icon,
                        label = label,
                        modifier = cellModifier,
                        showCheckmark = true
                    )
                }
            }
        }
    }
}

val THEME_PRESET_COLORS = listOf(
    Color(0xFF6750A4), Color(0xFF386641), Color(0xFF0061A4), Color(0xFF8E24AA),
    Color(0xFFEF6C00), Color(0xFF00897B), Color(0xFFD81B60), Color(0xFF5C6BC0),
    Color(0xFF43A047), Color(0xFFFF7043), Color(0xFF1DE9B6), Color(0xFFFFC400),
    Color(0xFF00B8D4), Color(0xFFBA68C8)
)

@Composable
fun AccentColorSelector(
    selectedColorHex: String?,
    onColorSelected: (Color?) -> Unit,
    dynamicColorEnabled: Boolean
) {
    val columns = 7
    val selectedArgb = selectedColorHex.toColorOrNull()?.toArgb()
    val isEnabled = !dynamicColorEnabled
    SectionCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            THEME_PRESET_COLORS.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { preset ->
                        val isSelected = selectedArgb != null && preset.toArgb() == selectedArgb
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) preset.darken(0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .background(preset.copy(alpha = if (isEnabled) 1f else 0.5f), RoundedCornerShape(12.dp))
                                .clickable(enabled = isEnabled) { if (isEnabled) onColorSelected(preset) }
                        )
                    }
                    repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
            CompactOptionCard(
                selected = selectedArgb == null,
                onClick = { if (isEnabled) onColorSelected(null) },
                icon = Icons.Outlined.Close,
                label = "Default Tone",
                modifier = Modifier.fillMaxWidth(),
                enabled = isEnabled
            )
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
    BackgroundType.SHAPES -> Icons.Outlined.Pentagon
    BackgroundType.GRID -> Icons.Outlined.Apps
    BackgroundType.PARTICLES -> Icons.Outlined.BubbleChart
    BackgroundType.SNOW -> Icons.Outlined.AutoAwesome
    BackgroundType.HALLOWEEN -> Icons.Outlined.Celebration
    BackgroundType.FIREWORKS -> Icons.Outlined.Celebration
    BackgroundType.RANDOM -> Icons.Outlined.Shuffle
    BackgroundType.NONE -> Icons.Outlined.VisibilityOff
}