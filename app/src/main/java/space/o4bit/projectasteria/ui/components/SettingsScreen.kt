package space.o4bit.projectasteria.ui.components

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.BuildConfig
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.analytics.AnalyticsEvents
import space.o4bit.projectasteria.analytics.AnalyticsParams
import space.o4bit.projectasteria.analytics.AnalyticsScreens
import space.o4bit.projectasteria.analytics.AnalyticsUserProperties
import space.o4bit.projectasteria.analytics.LocalAnalyticsTracker
import space.o4bit.projectasteria.data.preferences.BackgroundPreferencesRepository
import space.o4bit.projectasteria.data.preferences.NotificationPreferencesRepository
import space.o4bit.projectasteria.data.preferences.ThemePreferencesRepository
import space.o4bit.projectasteria.data.preferences.UiHintsPreferencesRepository
import space.o4bit.projectasteria.data.worker.DailySpaceWorker
import space.o4bit.projectasteria.ui.components.settings.AccentColorSelector
import space.o4bit.projectasteria.ui.components.settings.ActionGlassButton
import space.o4bit.projectasteria.ui.components.settings.AsteriaSettingsDivider
import space.o4bit.projectasteria.ui.components.settings.BackgroundPickerDialog
import space.o4bit.projectasteria.ui.components.settings.BaseSettingsItem
import space.o4bit.projectasteria.ui.components.settings.GlassButton
import space.o4bit.projectasteria.ui.components.settings.LandscapeNavPanel
import space.o4bit.projectasteria.ui.components.settings.RichSettingsItem
import space.o4bit.projectasteria.ui.components.settings.SectionTitle
import space.o4bit.projectasteria.ui.components.settings.SettingsBottomPillDock
import space.o4bit.projectasteria.ui.components.settings.SettingsDivider
import space.o4bit.projectasteria.ui.components.settings.SettingsGroup
import space.o4bit.projectasteria.ui.components.settings.SettingsItem
import space.o4bit.projectasteria.ui.components.settings.SettingsSwitchItem
import space.o4bit.projectasteria.ui.components.settings.ThemeSelector
import space.o4bit.projectasteria.ui.components.settings.ThemedIcon
import space.o4bit.projectasteria.ui.components.settings.getBackgroundIcon
import space.o4bit.projectasteria.ui.theme.SeasonalEvent
import space.o4bit.projectasteria.util.DiagnosticLogger
import space.o4bit.projectasteria.util.toHexString
import java.util.Locale

private enum class MorpheSettingsTab(
    val title: String,
    val icon: ImageVector,
    val analyticsScreen: String
) {
    APPEARANCE("Appearance", Icons.Outlined.Palette, AnalyticsScreens.SETTINGS_APPEARANCE),
    GENERAL("General", Icons.Outlined.Tune, AnalyticsScreens.SETTINGS_GENERAL),
    ABOUT("About", Icons.Outlined.Info, AnalyticsScreens.SETTINGS_ABOUT)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onShowLicenses: () -> Unit,
    modifier: Modifier = Modifier,
    onRequestNotificationPermission: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val tabs = MorpheSettingsTab.entries
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val context = LocalContext.current
    val analytics = LocalAnalyticsTracker.current
    val uiHintsPrefs = remember { UiHintsPreferencesRepository(context) }
    val settingsTabsHintShown by uiHintsPrefs.settingsTabsHintShown.collectAsState(initial = false)
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                analytics.logScreenView(tabs.getOrElse(page) { MorpheSettingsTab.APPEARANCE }.analyticsScreen)
            }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .collectLatest { page ->
                if (page != 0 && !settingsTabsHintShown) {
                    uiHintsPrefs.setSettingsTabsHintShown(true)
                }
            }
    }

    val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomScrollPadding = if (isLandscape) 24.dp else 136.dp + navBarHeight

    Box(modifier = modifier.fillMaxSize()) {
        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                LandscapeNavPanel {
                    ActionGlassButton(
                        onClick = onNavigateBack,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(54.dp)
                    )
                    tabs.forEachIndexed { index, tab ->
                        val isSelected = pagerState.currentPage == index
                        GlassButton(
                            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                            isSelected = isSelected,
                            modifier = Modifier
                                .width(54.dp)
                                .weight(1f, fill = false),
                            contentDescription = tab.title
                        ) {
                            ThemedIcon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .statusBarsPadding()
                ) { page ->
                    when (page) {
                        0 -> AppearanceTabContent(bottomPadding = bottomScrollPadding)
                        1 -> GeneralTabContent(
                            onRequestNotificationPermission = onRequestNotificationPermission,
                            bottomPadding = bottomScrollPadding
                        )
                        2 -> AboutTabContent(
                            onShowLicenses = onShowLicenses,
                            bottomPadding = bottomScrollPadding
                        )
                    }
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) { page ->
                when (page) {
                    0 -> AppearanceTabContent(bottomPadding = bottomScrollPadding)
                    1 -> GeneralTabContent(
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        bottomPadding = bottomScrollPadding
                    )
                    2 -> AboutTabContent(
                        onShowLicenses = onShowLicenses,
                        bottomPadding = bottomScrollPadding
                    )
                }
            }

            if (!settingsTabsHintShown) {
                SwipeHintOverlay(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 104.dp + navBarHeight),
                    text = "Swipe to change tabs"
                )
            }

            SettingsBottomPillDock(
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                ActionGlassButton(
                    onClick = onNavigateBack,
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )

                tabs.forEachIndexed { index, tab ->
                    val isSelected = pagerState.currentPage == index
                    GlassButton(
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                        isSelected = isSelected,
                        modifier = if (isSelected) Modifier.weight(1f) else Modifier.width(54.dp),
                        contentDescription = tab.title
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            ThemedIcon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            if (isSelected) {
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppearanceTabContent(bottomPadding: androidx.compose.ui.unit.Dp = 96.dp) {
    val context = LocalContext.current
    val analytics = LocalAnalyticsTracker.current
    val coroutineScope = rememberCoroutineScope()
    val themePrefs = remember { ThemePreferencesRepository(context) }
    val bgPrefs = remember { BackgroundPreferencesRepository(context) }
    val followSystem by themePrefs.followSystem.collectAsState(initial = true)
    val isDarkMode by themePrefs.isDarkMode.collectAsState(initial = false)
    val pureBlack by themePrefs.pureBlack.collectAsState(initial = false)
    val customAccent by themePrefs.customAccent.collectAsState(initial = null)
    val customThemeColor by themePrefs.customThemeColor.collectAsState(initial = null)
    val dynamicColor by themePrefs.dynamicColor.collectAsState(initial = true)
    val currentBgName by bgPrefs.backgroundType.collectAsState(initial = BackgroundType.DEFAULT.name)
    val enableParallax by bgPrefs.enableParallax.collectAsState(initial = true)
    val seasonalThemes by bgPrefs.seasonalThemes.collectAsState(initial = true)
    val randomInterval by bgPrefs.randomInterval.collectAsState(initial = RandomInterval.ON_LAUNCH)
    val supportsDynamicColor = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

    var showBackgroundDialog by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    val currentBackground = BackgroundType.fromName(currentBgName)
    val activeSeasonalEvent = remember { SeasonalEvent.on() }
    val baseBackgroundLabel = if (seasonalThemes && activeSeasonalEvent != null) {
        "${activeSeasonalEvent.displayName} (Seasonal Active)"
    } else if (currentBackground == BackgroundType.RANDOM) {
        "Random (${randomInterval.displayName})"
    } else {
        currentBackground.displayName
    }
    val effectiveBackground = if (seasonalThemes && activeSeasonalEvent != null) {
        activeSeasonalEvent.backgroundType
    } else {
        currentBackground
    }
    val backgroundSubtitle = if (effectiveBackground == BackgroundType.NONE) {
        baseBackgroundLabel
    } else {
        val parallaxLabel = if (enableParallax) "Parallax On" else "Parallax Off"
        "$baseBackgroundLabel \u2022 $parallaxLabel"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = bottomPadding
                )
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle(title = "Theme", icon = Icons.Outlined.Palette)
        ThemeSelector(
            followSystem = followSystem,
            isDarkMode = isDarkMode,
            pureBlack = pureBlack,
            dynamicColor = dynamicColor,
            onFollowSystemChanged = {
                analytics.logEvent(AnalyticsEvents.THEME_CHANGED, mapOf(AnalyticsParams.MODE to if (it) "system" else "manual"))
                coroutineScope.launch { themePrefs.updateFollowSystem(it) }
            },
            onDarkModeChanged = {
                analytics.logEvent(AnalyticsEvents.THEME_CHANGED, mapOf(AnalyticsParams.MODE to if (it) "dark" else "light"))
                coroutineScope.launch { themePrefs.updateDarkMode(it) }
            },
            onPureBlackChanged = {
                analytics.logEvent(AnalyticsEvents.THEME_CHANGED, mapOf(AnalyticsParams.MODE to if (it) "pure_black_on" else "pure_black_off"))
                coroutineScope.launch { themePrefs.updatePureBlack(it) }
            },
            onDynamicColorChanged = {
                analytics.logEvent(AnalyticsEvents.THEME_CHANGED, mapOf(AnalyticsParams.MODE to if (it) "dynamic_on" else "dynamic_off"))
                coroutineScope.launch { themePrefs.updateDynamicColor(it) }
            }
        )

        Spacer(modifier = Modifier.height(4.dp))
        SectionTitle(title = "Accent Color", icon = Icons.Outlined.Palette)
        AccentColorSelector(
            selectedColorHex = customAccent ?: customThemeColor,
            onColorSelected = { color ->
                analytics.logEvent(
                    AnalyticsEvents.THEME_CHANGED,
                    mapOf(AnalyticsParams.MODE to if (color == null) "accent_default" else "accent_custom")
                )
                coroutineScope.launch {
                    if (color == null) {
                        themePrefs.updateCustomAccent(null)
                        themePrefs.updateCustomThemeColor(null)
                    } else {
                        val hex = color.toHexString()
                        themePrefs.updateCustomAccent(hex)
                        themePrefs.updateCustomThemeColor(hex)
                    }
                }
            },
            dynamicColorEnabled = dynamicColor && supportsDynamicColor
        )

        Spacer(modifier = Modifier.height(4.dp))
        SectionTitle(title = "Animation & Effects", icon = Icons.Outlined.AutoAwesome)
        SettingsGroup {
            SettingsItem(
                icon = getBackgroundIcon(currentBackground),
                title = "Background Animation",
                description = backgroundSubtitle,
                showChevron = true,
                onClick = { showBackgroundDialog = true }
            )
            SettingsDivider()
            SettingsItem(
                icon = Icons.Outlined.Restore,
                title = "Reset Appearance",
                description = "Restore default theme, accent color, and animation settings",
                showChevron = true,
                onClick = { showResetDialog = true }
            )
        }
    }

    if (showBackgroundDialog) {
        BackgroundPickerDialog(
            currentBackground = currentBackground,
            enableParallax = enableParallax,
            seasonalThemes = seasonalThemes,
            randomInterval = randomInterval,
            onBackgroundSelected = { bg ->
                analytics.logEvent(AnalyticsEvents.BACKGROUND_CHANGED, mapOf(AnalyticsParams.BACKGROUND_TYPE to bg.name))
                analytics.setUserProperty(AnalyticsUserProperties.BACKGROUND_TYPE, bg.name)
                coroutineScope.launch { bgPrefs.updateBackgroundType(bg.name) }
            },
            onParallaxChanged = { enabled ->
                analytics.logEvent(AnalyticsEvents.PARALLAX_TOGGLED, mapOf(AnalyticsParams.ENABLED to enabled))
                analytics.setUserProperty(AnalyticsUserProperties.PARALLAX_ENABLED, enabled.toString())
                coroutineScope.launch { bgPrefs.updateEnableParallax(enabled) }
            },
            onSeasonalThemesChanged = { enabled ->
                analytics.logEvent(AnalyticsEvents.SEASONAL_THEMES_TOGGLED, mapOf(AnalyticsParams.ENABLED to enabled))
                analytics.setUserProperty(AnalyticsUserProperties.SEASONAL_THEMES, enabled.toString())
                coroutineScope.launch { bgPrefs.updateSeasonalThemes(enabled) }
            },
            onRandomIntervalChanged = { interval ->
                coroutineScope.launch { bgPrefs.updateRandomInterval(interval) }
            },
            onDismiss = { showBackgroundDialog = false }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Appearance") },
            text = { Text("Restore theme mode, accent color, animated background, and seasonal preferences to their defaults?") },
            confirmButton = {
                Button(
                    onClick = {
                        analytics.logEvent(AnalyticsEvents.APPEARANCE_RESET)
                        coroutineScope.launch {
                            themePrefs.updateFollowSystem(true)
                            themePrefs.updateDarkMode(false)
                            themePrefs.updatePureBlack(false)
                            themePrefs.updateDynamicColor(true)
                            themePrefs.updateCustomAccent(null)
                            themePrefs.updateCustomThemeColor(null)
                            bgPrefs.updateBackgroundType(BackgroundType.SPACE.name)
                            bgPrefs.updateEnableParallax(true)
                            bgPrefs.updateSeasonalThemes(true)
                            showResetDialog = false
                        }
                    }
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralTabContent(
    onRequestNotificationPermission: () -> Unit = {},
    bottomPadding: androidx.compose.ui.unit.Dp = 96.dp
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val notificationPrefs = remember { NotificationPreferencesRepository(context) }
    val dailyNotificationsEnabled by notificationPrefs.dailyNotificationsEnabled.collectAsState(initial = true)
    val wifiOnlyPrefetch by notificationPrefs.wifiOnlyPrefetch.collectAsState(initial = false)
    val notificationHour by notificationPrefs.notificationHour.collectAsState(initial = 9)
    val notificationMinute by notificationPrefs.notificationMinute.collectAsState(initial = 0)
    val backgroundPrefs = remember { BackgroundPreferencesRepository(context) }
    val analytics = LocalAnalyticsTracker.current
    val hyperdriveThreshold by backgroundPrefs.hyperdriveThresholdMinutes.collectAsState(initial = 1)
    val showSpaceNewsOnHome by backgroundPrefs.showSpaceNewsOnHome.collectAsState(initial = true)
    var showTimePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = bottomPadding
                )
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle(title = "Notifications", icon = Icons.Outlined.Notifications)
        SettingsGroup {
            SettingsSwitchItem(
                icon = Icons.Outlined.Notifications,
                title = "Daily Space Notifications",
                description = "Receive mission updates and astronomy alerts",
                checked = dailyNotificationsEnabled,
                onCheckedChange = { enabled ->
                    coroutineScope.launch {
                        notificationPrefs.updateDailyNotificationsEnabled(enabled)
                        if (enabled) onRequestNotificationPermission()
                    }
                }
            )
            SettingsDivider()
            SettingsItem(
                icon = Icons.Outlined.Schedule,
                title = "Delivery Time",
                description = String.format(Locale.US, "Notifications arrive daily at %02d:%02d", notificationHour, notificationMinute),
                enabled = dailyNotificationsEnabled,
                onClick = { showTimePicker = true },
                trailingContent = {
                    FilledTonalButton(
                        onClick = { showTimePicker = true },
                        enabled = dailyNotificationsEnabled
                    ) {
                        Text("Change")
                    }
                }
            )
            SettingsDivider()
            SettingsSwitchItem(
                icon = Icons.Outlined.Wifi,
                title = "WiFi Only Data Fetch",
                description = "Only download daily images over WiFi",
                checked = wifiOnlyPrefetch,
                onCheckedChange = { coroutineScope.launch { notificationPrefs.updateWifiOnlyPrefetch(it) } }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionTitle(title = "Home Feed", icon = Icons.Outlined.Newspaper)
        SettingsGroup {
            SettingsSwitchItem(
                icon = Icons.Outlined.Newspaper,
                title = "Space News on Home",
                description = "Show latest spaceflight headlines below the daily picture",
                checked = showSpaceNewsOnHome,
                onCheckedChange = { enabled ->
                    analytics.logEvent(
                        AnalyticsEvents.HOME_SPACE_NEWS_TOGGLED,
                        mapOf(AnalyticsParams.ENABLED to enabled)
                    )
                    coroutineScope.launch {
                        backgroundPrefs.updateShowSpaceNewsOnHome(enabled)
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionTitle(title = "ISS & Pinned Launch Settings", icon = Icons.Outlined.RocketLaunch)
        SettingsGroup {
            val autoRemovePinned by backgroundPrefs.autoRemovePinnedLaunches.collectAsState(initial = false)
            val widgetInterval by backgroundPrefs.issWidgetUpdateIntervalHours.collectAsState(initial = 1)
            val pinnedIds by backgroundPrefs.pinnedLaunchIds.collectAsState(initial = emptySet())

            SettingsSwitchItem(
                icon = Icons.Outlined.RocketLaunch,
                title = "Auto-Remove Launched Missions",
                description = "Automatically unpin missions from Home after liftoff",
                checked = autoRemovePinned,
                onCheckedChange = { enabled ->
                    coroutineScope.launch {
                        backgroundPrefs.updateAutoRemovePinnedLaunches(enabled)
                    }
                }
            )
            SettingsDivider()
            var showIntervalDropdown by remember { mutableStateOf(false) }
            Box {
                SettingsItem(
                    icon = Icons.Outlined.Build,
                    title = "ISS Widget Refresh Rate",
                    description = "Update background ISS location every $widgetInterval hour(s)",
                    onClick = { showIntervalDropdown = true },
                    trailingContent = {
                        FilledTonalButton(onClick = { showIntervalDropdown = true }) {
                            Text("${widgetInterval}h")
                        }
                    }
                )
                DropdownMenu(
                    expanded = showIntervalDropdown,
                    onDismissRequest = { showIntervalDropdown = false }
                ) {
                    listOf(1, 2, 3, 6).forEach { interval ->
                        DropdownMenuItem(
                            text = { Text("$interval Hour${if (interval > 1) "s" else ""}") },
                            onClick = {
                                coroutineScope.launch {
                                    backgroundPrefs.updateIssWidgetUpdateIntervalHours(interval)
                                }
                                showIntervalDropdown = false
                            }
                        )
                    }
                }
            }
            if (pinnedIds.isNotEmpty()) {
                SettingsDivider()
                SettingsItem(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Clear Pinned Home Launches",
                    description = "${pinnedIds.size} launch(es) currently pinned to Home",
                    onClick = {
                        coroutineScope.launch {
                            pinnedIds.forEach { id -> backgroundPrefs.removePinnedLaunch(id) }
                        }
                    },
                    trailingContent = {
                        TextButton(
                            onClick = {
                                coroutineScope.launch {
                                    pinnedIds.forEach { id -> backgroundPrefs.removePinnedLaunch(id) }
                                }
                            }
                        ) {
                            Text("Clear All")
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionTitle(title = "Launch Alerts", icon = Icons.Outlined.Settings)
        SettingsGroup {
            SettingsItem(
                icon = Icons.Outlined.RocketLaunch,
                title = "Hyperdrive Threshold",
                description = "T-minus $hyperdriveThreshold minute(s) before launch",
                trailingContent = {
                    Slider(
                        value = hyperdriveThreshold.toFloat(),
                        onValueChange = { coroutineScope.launch { backgroundPrefs.updateHyperdriveThresholdMinutes(it.toInt()) } },
                        valueRange = 1f..120f,
                        steps = 118,
                        modifier = Modifier.width(120.dp)
                    )
                }
            )
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = notificationHour,
            initialMinute = notificationMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    coroutineScope.launch {
                        notificationPrefs.updateNotificationTime(timePickerState.hour, timePickerState.minute)
                        if (dailyNotificationsEnabled) {
                            try {
                                DailySpaceWorker.schedule(context)
                            } catch (_: Exception) {
                            }
                        }
                    }
                    showTimePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            },
            title = {
                Text(text = "Select Release Time")
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }
}

@Composable
fun AboutTabContent(
    onShowLicenses: () -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp = 96.dp
) {
    val context = LocalContext.current
    val analytics = LocalAnalyticsTracker.current
    var showDebugDialog by remember { mutableStateOf(false) }
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    val heroShape = remember { RoundedCornerShape(20.dp) }

    if (showDebugDialog) {
        DebugMenuDialog(onDismiss = { showDebugDialog = false })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = bottomPadding
                )
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = heroShape,
            color = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AsyncImage(
                    model = R.mipmap.ic_launcher,
                    contentDescription = null,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Project Asteria",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (now - lastTapTime < 1500) {
                            tapCount++
                        } else {
                            tapCount = 1
                        }
                        lastTapTime = now
                        if (tapCount >= 3) {
                            tapCount = 0
                            showDebugDialog = true
                            analytics.logEvent(AnalyticsEvents.DEBUG_MENU_UNLOCKED)
                            Toast.makeText(context, "Developer Debug Menu unlocked", Toast.LENGTH_SHORT).show()
                        } else {
                            val remaining = 3 - tapCount
                            Toast.makeText(
                                context,
                                "Tap $remaining more time${if (remaining > 1) "s" else ""} to open Debug Menu",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "Explore NASA Astronomy Picture of the Day, live ISS telemetry, upcoming rocket launches, and the Solar System database.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionTitle(title = "Developers & Attribution", icon = Icons.Outlined.Public)
        SettingsGroup {
            BaseSettingsItem(
                title = "O4bit",
                subtitle = "Creator & Developer",
                icon = {
                    AsyncImage(
                        model = "https://github.com/O4bit.png",
                        contentDescription = "O4bit Profile Picture",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                    )
                },
                onClick = {
                    analytics.logEvent(AnalyticsEvents.EXTERNAL_LINK_OPENED, mapOf(AnalyticsParams.TARGET to "author_github"))
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/O4bit")))
                }
            )
            AsteriaSettingsDivider()
            BaseSettingsItem(
                title = "Vertronix-Systems",
                subtitle = "Software Subdivision",
                icon = {
                    AsyncImage(
                        model = "https://github.com/vertronix-systems.png",
                        contentDescription = "Vertronix Profile Picture",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                    )
                },
                onClick = {
                    analytics.logEvent(AnalyticsEvents.EXTERNAL_LINK_OPENED, mapOf(AnalyticsParams.TARGET to "vertronix_github"))
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/vertronix-systems")))
                }
            )
            AsteriaSettingsDivider()
            SettingsItem(
                icon = Icons.Outlined.Description,
                title = "Open Source Licenses",
                description = "View third-party libraries and attributions",
                showChevron = true,
                onClick = onShowLicenses
            )
            AsteriaSettingsDivider()
            SettingsItem(
                icon = Icons.Outlined.FavoriteBorder,
                title = "Design Inspiration",
                description = "Settings and festive background system inspired by Morphe Manager",
                showChevron = false
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionTitle(title = "Feedback", icon = Icons.Outlined.BugReport)
        SettingsGroup {
            RichSettingsItem(
                title = "Report Issues to GitHub",
                subtitle = "Help us improve Project Asteria",
                icon = Icons.Outlined.BugReport,
                action = {
                    Button(onClick = {
                        analytics.logEvent(AnalyticsEvents.EXTERNAL_LINK_OPENED, mapOf(AnalyticsParams.TARGET to "github_issues"))
                        val githubIssueUrl = "https://github.com/O4bit/Project-Asteria/issues/new/choose"
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(githubIssueUrl))
                        context.startActivity(intent)
                    }) {
                        Text("Report")
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionTitle(title = "Diagnostics", icon = Icons.Outlined.Analytics)
        SettingsGroup {
            if (analytics.isAvailable) {
                var analyticsEnabled by remember { mutableStateOf(analytics.isCollectionEnabled) }
                SettingsSwitchItem(
                    icon = Icons.Outlined.Analytics,
                    title = "Usage Analytics & Crash Reports",
                    description = "Share anonymous screen views and crash reports to improve the app",
                    checked = analyticsEnabled,
                    onCheckedChange = { enabled ->
                        analyticsEnabled = enabled
                        analytics.setCollectionEnabled(enabled)
                    }
                )
                AsteriaSettingsDivider()
            }
            var logCount by remember { mutableIntStateOf(DiagnosticLogger.getLogCount()) }
            RichSettingsItem(
                title = "Share Diagnostic Log",
                subtitle = "Export $logCount local log entries for troubleshooting",
                icon = Icons.Outlined.Share,
                action = {
                    FilledTonalButton(onClick = {
                        analytics.logEvent(
                            AnalyticsEvents.DIAGNOSTIC_LOGS_SHARED,
                            mapOf(AnalyticsParams.ENTRY_COUNT to logCount)
                        )
                        DiagnosticLogger.shareLogs(context)
                    }) {
                        Text("Share Log")
                    }
                }
            )
            AsteriaSettingsDivider()
            RichSettingsItem(
                title = "Clear Logs",
                subtitle = "Clear in-memory diagnostic buffer",
                icon = Icons.Outlined.DeleteOutline,
                action = {
                    OutlinedButton(onClick = {
                        DiagnosticLogger.clearLogs()
                        logCount = DiagnosticLogger.getLogCount()
                    }) {
                        Text("Clear")
                    }
                }
            )
        }
    }
}