package space.o4bit.projectasteria.ui.components.settings

import space.o4bit.projectasteria.data.preferences.ThemeMode
import space.o4bit.projectasteria.data.preferences.ColorStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import android.os.Build
import android.text.format.DateFormat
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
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
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Grid3x3
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pentagon
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WaterDrop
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.ui.components.AnimatedBackground
import space.o4bit.projectasteria.ui.components.BackgroundType
import space.o4bit.projectasteria.ui.components.RandomInterval
import space.o4bit.projectasteria.ui.components.rememberBackgroundDate
import space.o4bit.projectasteria.ui.theme.SeasonalEvent
import space.o4bit.projectasteria.ui.theme.SeasonalEvent.Companion.backgroundOver
import java.time.format.DateTimeFormatter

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
    colorStyle: ColorStyle,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onColorStyleChanged: (ColorStyle) -> Unit
) {
    val shape = remember { RoundedCornerShape(16.dp) }
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val widthInAppDp = configuration.screenWidthDp * configuration.densityDpi / (density.density * 160f)
    val canFitThreeColumns = widthInAppDp >= 372f && density.fontScale <= 1.2f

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
                    Triple(ThemeMode.DARK, R.string.ui_theme_dark, Icons.Outlined.DarkMode)
                )
            }

            OptionGrid(modes, if (canFitThreeColumns) 3 else 2, Modifier.selectableGroup()) { (key, label, icon), cellModifier ->
                ModernIconOptionCard(
                    selected = selectedMode == key,
                    onClick = { onThemeModeChanged(key) },
                    icon = icon,
                    label = stringResource(label),
                    modifier = cellModifier,
                    showCheckmark = true
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Text(
                text = stringResource(R.string.ui_color_style),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            val styles = remember(supportsDynamicColor) {
                buildList {
                    add(Triple(ColorStyle.DEFAULT, R.string.ui_color_default, Icons.Outlined.Palette))
                    if (supportsDynamicColor) {
                        add(Triple(ColorStyle.MATERIAL_YOU, R.string.ui_color_material_you, Icons.Outlined.AutoAwesome))
                    }
                    add(Triple(ColorStyle.MONOCHROME, R.string.ui_color_monochrome, Icons.Outlined.Contrast))
                }
            }
            OptionGrid(styles, if (canFitThreeColumns) styles.size else 2, Modifier.selectableGroup()) { (style, label, icon), cellModifier ->
                ModernIconOptionCard(
                    selected = colorStyle == style,
                    onClick = { onColorStyleChanged(style) },
                    icon = icon,
                    label = stringResource(label),
                    modifier = cellModifier,
                    showCheckmark = true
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
    val application = LocalContext.current.applicationContext as AsteriaApplication
    val matrixUnlocked by application.backgroundPreferences.matrixBackgroundUnlocked
        .collectAsStateWithLifecycle(initialValue = false)
    val date = rememberBackgroundDate()
    val event = remember(date) { SeasonalEvent.on(date) }
    val effectiveBackground = event.backgroundOver(currentBackground, seasonalThemes)
    val seasonalOverride = effectiveBackground != currentBackground && event != null
    val locale = LocalConfiguration.current.locales[0]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(Modifier.fillMaxSize()) {
            AnimatedBackground(
                type = effectiveBackground,
                applySeasonalOverride = false,
                modifier = Modifier.fillMaxSize()
            )

            BoxWithConstraints(
                Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                val columns = when {
                    maxWidth < 310.dp || LocalDensity.current.fontScale > 1.3f -> 2
                    maxWidth < 530.dp -> 3
                    maxWidth < 710.dp -> 4
                    else -> 5
                }
                Surface(
                    modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    tonalElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ui_background),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (seasonalOverride && event != null) {
                            val ends = remember(event, date, locale) {
                                val pattern = DateFormat.getBestDateTimePattern(locale, "MMMMd")
                                DateTimeFormatter.ofPattern(pattern, locale).format(event.endDate(date))
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.background_seasonal_notice,
                                        stringResource(effectiveBackground.labelRes),
                                        ends
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                                )
                            }
                        }

                        OptionGrid(
                            items = BackgroundType.selectable(matrixUnlocked),
                            columns = columns,
                            modifier = Modifier.selectableGroup()
                        ) { background, cellModifier ->
                            ModernIconOptionCard(
                                selected = background == currentBackground,
                                onClick = { onBackgroundSelected(background) },
                                icon = getBackgroundIcon(background),
                                label = stringResource(background.labelRes),
                                modifier = cellModifier
                            )
                        }

                        AnimatedVisibility(
                            visible = currentBackground == BackgroundType.RANDOM,
                            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(150))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.background_interval_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OptionGrid(
                                    items = RandomInterval.entries,
                                    columns = 1,
                                    modifier = Modifier.selectableGroup()
                                ) { interval, cellModifier ->
                                    ModernIconOptionCard(
                                        selected = interval == randomInterval,
                                        onClick = { onRandomIntervalChanged(interval) },
                                        icon = when (interval) {
                                            RandomInterval.ON_LAUNCH -> Icons.Outlined.PlayCircleOutline
                                            RandomInterval.DAILY -> Icons.Outlined.Today
                                            RandomInterval.EVERY_3_DAYS -> Icons.Outlined.CalendarViewWeek
                                        },
                                        label = stringResource(interval.labelRes),
                                        modifier = cellModifier
                                    )
                                }
                            }
                        }

                        SettingsGroup {
                            if (currentBackground != BackgroundType.NONE) {
                                SettingsSwitchItem(
                                    icon = Icons.Outlined.ScreenRotation,
                                    title = stringResource(R.string.background_parallax),
                                    description = stringResource(R.string.background_parallax_description),
                                    checked = enableParallax,
                                    onCheckedChange = onParallaxChanged
                                )
                                SettingsDivider()
                            }
                            SettingsSwitchItem(
                                icon = Icons.Outlined.Celebration,
                                title = stringResource(R.string.background_seasonal),
                                description = stringResource(R.string.background_seasonal_description),
                                checked = seasonalThemes,
                                onCheckedChange = onSeasonalThemesChanged
                            )
                        }

                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(R.string.ui_close))
                        }
                    }
                }
            }
        }
    }
}

fun getBackgroundIcon(type: BackgroundType): ImageVector = when (type) {
    BackgroundType.CIRCLES -> Icons.Outlined.Circle
    BackgroundType.RINGS -> Icons.Outlined.RadioButtonUnchecked
    BackgroundType.MESH -> Icons.Outlined.Grid3x3
    BackgroundType.SPACE -> Icons.Outlined.NightsStay
    BackgroundType.SHAPES -> Icons.Outlined.Pentagon
    BackgroundType.SNOW -> Icons.Outlined.AutoAwesome
    BackgroundType.GRID -> Icons.Outlined.Apps
    BackgroundType.PARTICLES -> Icons.Outlined.BubbleChart
    BackgroundType.LAVA -> Icons.Outlined.WaterDrop
    BackgroundType.MATRIX -> Icons.Outlined.Code
    BackgroundType.HALLOWEEN -> Icons.Outlined.Celebration
    BackgroundType.FIREWORKS -> Icons.Outlined.Celebration
    BackgroundType.NONE -> Icons.Outlined.VisibilityOff
    BackgroundType.RANDOM -> Icons.Outlined.Shuffle
}
