package space.o4bit.projectasteria.ui.components

import androidx.compose.ui.res.stringResource
import android.app.LocaleManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import space.o4bit.projectasteria.BuildConfig
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.analytics.AnalyticsEvents
import space.o4bit.projectasteria.analytics.AnalyticsParams
import space.o4bit.projectasteria.analytics.AnalyticsScreens
import space.o4bit.projectasteria.analytics.AnalyticsUserProperties
import space.o4bit.projectasteria.analytics.LocalAnalyticsTracker
import space.o4bit.projectasteria.data.preferences.BackgroundPreferencesRepository
import space.o4bit.projectasteria.data.preferences.NewsPreferencesRepository
import space.o4bit.projectasteria.data.preferences.NotificationPreferencesRepository
import space.o4bit.projectasteria.data.preferences.ThemePreferences
import space.o4bit.projectasteria.data.preferences.ThemePreferencesRepository
import space.o4bit.projectasteria.data.preferences.ThemeMode
import space.o4bit.projectasteria.data.repository.SpaceNewsRepository
import space.o4bit.projectasteria.data.worker.DailySpaceWorker
import space.o4bit.projectasteria.data.worker.NewsSourceNotificationWorker
import space.o4bit.projectasteria.notifications.PlatformPushManager
import space.o4bit.projectasteria.ui.components.settings.AsteriaSettingsDivider
import space.o4bit.projectasteria.ui.components.settings.AsteriaBottomNavigation
import space.o4bit.projectasteria.ui.components.settings.BackgroundPickerDialog
import space.o4bit.projectasteria.ui.components.settings.BaseSettingsItem
import space.o4bit.projectasteria.ui.components.settings.ForwardChevronIcon
import space.o4bit.projectasteria.ui.components.settings.NavigationDockBottomMargin
import space.o4bit.projectasteria.ui.components.settings.NavigationDockHeight
import space.o4bit.projectasteria.ui.components.settings.RichSettingsItem
import space.o4bit.projectasteria.ui.components.settings.SettingsDivider
import space.o4bit.projectasteria.ui.components.settings.SettingsGroup
import space.o4bit.projectasteria.ui.components.settings.SettingsItem
import space.o4bit.projectasteria.ui.components.settings.SettingsSwitchItem
import space.o4bit.projectasteria.ui.components.settings.ThemeSelector
import space.o4bit.projectasteria.ui.components.settings.UiScaleSetting
import space.o4bit.projectasteria.ui.components.settings.ThemedIcon
import space.o4bit.projectasteria.ui.components.settings.getBackgroundIcon
import space.o4bit.projectasteria.ui.theme.SeasonalEvent
import space.o4bit.projectasteria.ui.theme.LocalFrostedSurfacesEnabled
import space.o4bit.projectasteria.ui.theme.asteriaOutline
import space.o4bit.projectasteria.ui.navigation.selectTab
import space.o4bit.projectasteria.util.DiagnosticLogger
import java.util.Locale

internal enum class SettingsSection(
    val titleRes: Int,
    val icon: ImageVector,
    val analyticsScreen: String
) {
    APPEARANCE(R.string.ui_appearance, Icons.Outlined.Palette, AnalyticsScreens.SETTINGS_APPEARANCE),
    GENERAL(R.string.ui_general, Icons.Outlined.Tune, AnalyticsScreens.SETTINGS_GENERAL),
    ABOUT(R.string.ui_about, Icons.Outlined.Info, AnalyticsScreens.SETTINGS_ABOUT)
}

@Composable
internal fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onShowLicenses: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    newsRepository: SpaceNewsRepository?,
    onOpenNewsArticle: (String) -> Unit,
    initialSection: SettingsSection = SettingsSection.APPEARANCE
) {
    val tabs = SettingsSection.entries
    val pagerState = rememberPagerState(initialPage = initialSection.ordinal, pageCount = { tabs.size })
    val scrollStates = tabs.map { rememberScrollState() }
    val currentTab = tabs[pagerState.currentPage]
    val hasScrolled by remember(pagerState, scrollStates) {
        derivedStateOf { scrollStates[pagerState.currentPage].value > 0 }
    }
    val scope = rememberCoroutineScope()
    BackHandler(enabled = currentTab != SettingsSection.APPEARANCE) {
        scope.launch { pagerState.selectTab(SettingsSection.APPEARANCE.ordinal) }
    }
    val analytics = LocalAnalyticsTracker.current
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page -> analytics.logScreenView(tabs[page].analyticsScreen) }
    }
    val dockHaze = if (LocalFrostedSurfacesEnabled.current) rememberHazeState() else null
    val dockInset = NavigationDockHeight + NavigationDockBottomMargin +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val icons = remember { tabs.map { it.icon } }

    AsteriaFrostedScaffold(
        showHeaderBackdrop = hasScrolled,
        topBar = { chrome ->
            AsteriaHeader(
                title = {
                    Text(
                        text = stringResource(currentTab.titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = { AsteriaBackButton(onNavigateBack) },
                backdrop = chrome
            )
        }
    ) { insets ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            HorizontalPager(
                state = pagerState,
                key = { tabs[it].name },
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (dockHaze != null) Modifier.hazeSource(dockHaze) else Modifier)
            ) { page ->
                val pageInsets = PaddingValues(top = insets.calculateTopPadding(), bottom = dockInset)
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Box(
                        Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    ) {
                        val scroll = scrollStates[page]
                        when (tabs[page]) {
                            SettingsSection.APPEARANCE -> AppearanceTabContent(scroll, pageInsets)
                            SettingsSection.GENERAL -> GeneralTabContent(
                                scroll, pageInsets, onRequestNotificationPermission, newsRepository, onOpenNewsArticle
                            )
                            SettingsSection.ABOUT -> AboutTabContent(scroll, pageInsets, onShowLicenses)
                        }
                    }
                }
            }
            AsteriaBottomNavigation(
                tabs = tabs.map { stringResource(it.titleRes) },
                selectedIcons = icons,
                unselectedIcons = icons,
                selectedIndex = pagerState.currentPage,
                onTabSelected = { page -> scope.launch { pagerState.selectTab(page) } },
                modifier = Modifier.align(Alignment.BottomCenter),
                tabAnimationsEnabled = false,
                hazeState = dockHaze
            )
        }
    }
}

private fun Modifier.settingsPageContent(scrollState: ScrollState, insets: PaddingValues): Modifier =
    fillMaxSize()
        .verticalScroll(scrollState)
        .padding(
            start = 16.dp,
            top = insets.calculateTopPadding() + 12.dp,
            end = 16.dp,
            bottom = insets.calculateBottomPadding() + 20.dp
        )

@Composable
private fun SettingsSegments(vararg rows: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEachIndexed { index, row ->
            val top = if (index == 0) 20.dp else 4.dp
            val bottom = if (index == rows.lastIndex) 20.dp else 4.dp
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
                color = colors.surfaceContainerHigh.copy(alpha = 0.78f),
                contentColor = colors.onSurface,
                border = asteriaOutline(colors.outlineVariant.copy(alpha = 0.72f)),
                content = row
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)
            .semantics { heading() },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsLanguageItem() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val localeManager = remember(context) { context.getSystemService(LocaleManager::class.java) } ?: return
    val current = localeManager.applicationLocales[0]?.language.orEmpty()
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val systemLanguage = stringResource(R.string.ui_language_system)
    val languages = remember(systemLanguage) {
        listOf("" to systemLanguage) + listOf("en", "de", "es").map { tag ->
            val locale = Locale.forLanguageTag(tag)
            tag to locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
        }
    }
    SettingsItem(
        icon = Icons.Outlined.Language,
        title = stringResource(R.string.ui_app_language),
        description = languages.firstOrNull { it.first == current }?.second ?: systemLanguage,
        onClick = { pickerOpen = true },
        showChevron = true
    )
    if (pickerOpen) {
        AlertDialog(
            onDismissRequest = { pickerOpen = false },
            title = { Text(stringResource(R.string.ui_app_language)) },
            text = {
                Column(Modifier.selectableGroup()) {
                    languages.forEach { (tag, name) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = tag == current, role = Role.RadioButton) {
                                    pickerOpen = false
                                    localeManager.applicationLocales = LocaleList.forLanguageTags(tag)
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = tag == current, onClick = null)
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickerOpen = false }) { Text(stringResource(R.string.ui_cancel)) }
            }
        )
    }
}

@Composable
private fun AppearanceTabContent(scrollState: ScrollState, insets: PaddingValues) {
    val context = LocalContext.current
    val analytics = LocalAnalyticsTracker.current
    val coroutineScope = rememberCoroutineScope()
    val themePrefs = remember { ThemePreferencesRepository(context) }
    val bgPrefs = remember { BackgroundPreferencesRepository(context) }
    val appearance by themePrefs.values.collectAsState(initial = ThemePreferences())
    val currentBgName by bgPrefs.backgroundType.collectAsState(initial = BackgroundType.DEFAULT.name)
    val enableParallax by bgPrefs.enableParallax.collectAsState(initial = true)
    val seasonalThemes by bgPrefs.seasonalThemes.collectAsState(initial = true)
    val randomInterval by bgPrefs.randomInterval.collectAsState(initial = RandomInterval.ON_LAUNCH)
    val hyperdriveEnabled by bgPrefs.hyperdriveEnabled.collectAsState(
        initial = BackgroundPreferencesRepository.DEFAULT_HYPERDRIVE_ENABLED
    )

    var showBackgroundDialog by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    val currentBackground = BackgroundType.fromName(currentBgName)
    val activeSeasonalEvent = remember { SeasonalEvent.on() }
    val baseBackgroundLabel = if (seasonalThemes && activeSeasonalEvent != null && currentBackground != BackgroundType.NONE) {
        "${activeSeasonalEvent.displayName} (Seasonal Active)"
    } else if (currentBackground == BackgroundType.RANDOM) {
        stringResource(R.string.ui_random_background_summary, stringResource(randomInterval.labelRes))
    } else {
        stringResource(currentBackground.labelRes)
    }
    val effectiveBackground = if (seasonalThemes && activeSeasonalEvent != null && currentBackground != BackgroundType.NONE) {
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
        modifier = Modifier.settingsPageContent(scrollState, insets),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle(title = stringResource(R.string.ui_display), icon = Icons.Outlined.Language)
        val scaleRow: @Composable () -> Unit = {
            UiScaleSetting(
                currentScalePercent = appearance.uiScalePercent,
                onApply = { percent -> coroutineScope.launch { themePrefs.updateUiScalePercent(percent) } }
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SettingsSegments({ SettingsLanguageItem() }, scaleRow)
        } else {
            SettingsSegments(scaleRow)
        }

        SectionTitle(title = stringResource(R.string.ui_theme), icon = Icons.Outlined.Palette)
        ThemeSelector(
            selectedMode = appearance.mode,
            colorStyle = appearance.colorStyle,
            onThemeModeChanged = { mode ->
                analytics.logEvent(AnalyticsEvents.THEME_CHANGED, mapOf(AnalyticsParams.MODE to mode.name.lowercase(Locale.ROOT)))
                coroutineScope.launch { themePrefs.updateThemeMode(mode) }
            },
            onColorStyleChanged = { style ->
                analytics.logEvent(
                    AnalyticsEvents.THEME_CHANGED,
                    mapOf(AnalyticsParams.MODE to style.name.lowercase(Locale.ROOT))
                )
                coroutineScope.launch { themePrefs.updateColorStyle(style) }
            }
        )
        val colorAccentsRow: @Composable () -> Unit = {
            SettingsSwitchItem(
                icon = Icons.Outlined.Palette,
                title = stringResource(R.string.ui_color_accents),
                description = stringResource(R.string.ui_color_accents_subtitle),
                checked = appearance.colorAccents,
                onCheckedChange = { coroutineScope.launch { themePrefs.updateColorAccents(it) } }
            )
        }
        if (appearance.mode == ThemeMode.LIGHT) {
            SettingsSegments(colorAccentsRow)
        } else {
            SettingsSegments(
                colorAccentsRow,
                {
                    SettingsSwitchItem(
                        icon = Icons.Outlined.NightsStay,
                        title = stringResource(R.string.ui_theme_amoled),
                        description = stringResource(R.string.ui_pure_black_subtitle),
                        checked = appearance.pureBlack,
                        onCheckedChange = { coroutineScope.launch { themePrefs.updatePureBlack(it) } }
                    )
                }
            )
        }

        SectionTitle(title = stringResource(R.string.ui_effects), icon = Icons.Outlined.AutoAwesome)
        SettingsSegments(
            {
                SettingsSwitchItem(
                    icon = Icons.Outlined.SpaceDashboard,
                    title = stringResource(R.string.ui_outlines),
                    description = stringResource(R.string.ui_outlines_subtitle),
                    checked = appearance.outlines,
                    onCheckedChange = { coroutineScope.launch { themePrefs.updateOutlines(it) } }
                )
            },
            {
                SettingsSwitchItem(
                    icon = Icons.Outlined.BlurOn,
                    title = stringResource(R.string.ui_blur),
                    description = stringResource(R.string.ui_blur_subtitle),
                    checked = appearance.frostedSurfaces,
                    onCheckedChange = { coroutineScope.launch { themePrefs.updateFrostedSurfaces(it) } }
                )
            },
            {
                SettingsSwitchItem(
                    icon = Icons.Outlined.RocketLaunch,
                    title = stringResource(R.string.ui_hyperdrive),
                    description = stringResource(R.string.ui_hyperdrive_subtitle),
                    checked = hyperdriveEnabled,
                    onCheckedChange = { coroutineScope.launch { bgPrefs.updateHyperdriveEnabled(it) } }
                )
            },
            {
                SettingsItem(
                    icon = getBackgroundIcon(currentBackground),
                    title = stringResource(R.string.ui_background),
                    description = backgroundSubtitle,
                    showChevron = true,
                    onClick = { showBackgroundDialog = true }
                )
            }
        )

        SectionTitle(title = stringResource(R.string.ui_screens), icon = Icons.Outlined.SpaceDashboard)
        AppearanceScreenSettings(bgPrefs, themePrefs, appearance.showSeasonalGreeting)

        SettingsSegments({
            SettingsItem(
                icon = Icons.Outlined.Restore,
                title = "Reset Appearance",
                description = "Restore the default display, theme, and effects",
                showChevron = true,
                onClick = { showResetDialog = true }
            )
        })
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
            text = { Text("Restore the default theme, frosted surfaces, and background settings?") },
            confirmButton = {
                Button(
                    onClick = {
                        analytics.logEvent(AnalyticsEvents.APPEARANCE_RESET)
                        coroutineScope.launch {
                            themePrefs.reset()
                            bgPrefs.updateBackgroundType(BackgroundType.DEFAULT.name)
                            bgPrefs.updateEnableParallax(true)
                            bgPrefs.updateSeasonalThemes(true)
                            bgPrefs.updateRandomInterval(RandomInterval.ON_LAUNCH)
                            bgPrefs.updateHyperdriveEnabled(BackgroundPreferencesRepository.DEFAULT_HYPERDRIVE_ENABLED)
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

@Composable
private fun AppearanceScreenSettings(
    bgPrefs: BackgroundPreferencesRepository,
    themePrefs: ThemePreferencesRepository,
    showSeasonalGreeting: Boolean
) {
    val showSpaceNewsOnHome by bgPrefs.showSpaceNewsOnHome.collectAsState(initial = true)
    val analytics = LocalAnalyticsTracker.current
    val scope = rememberCoroutineScope()
    SettingsSegments(
        {
            SettingsSwitchItem(
                icon = Icons.Outlined.AutoAwesome,
                title = stringResource(R.string.ui_greeting),
                description = stringResource(R.string.ui_greeting_subtitle),
                checked = showSeasonalGreeting,
                onCheckedChange = { scope.launch { themePrefs.updateShowSeasonalGreeting(it) } }
            )
        },
        {
            SettingsSwitchItem(
                icon = Icons.Outlined.Newspaper,
                title = stringResource(R.string.ui_home_news),
                description = stringResource(R.string.ui_home_news_subtitle),
                checked = showSpaceNewsOnHome,
                onCheckedChange = { enabled ->
                    analytics.logEvent(AnalyticsEvents.HOME_SPACE_NEWS_TOGGLED, mapOf(AnalyticsParams.ENABLED to enabled))
                    scope.launch { bgPrefs.updateShowSpaceNewsOnHome(enabled) }
                }
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeneralTabContent(
    scrollState: ScrollState,
    insets: PaddingValues,
    onRequestNotificationPermission: () -> Unit,
    newsRepository: SpaceNewsRepository?,
    onOpenNewsArticle: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val notificationPrefs = remember { NotificationPreferencesRepository(context) }
    val newsPrefs = remember { NewsPreferencesRepository(context) }
    val dailyNotificationsEnabled by notificationPrefs.dailyNotificationsEnabled.collectAsState(initial = true)
    val announcementsEnabled by notificationPrefs.announcementsEnabled.collectAsState(initial = true)
    val wifiOnlyPrefetch by notificationPrefs.wifiOnlyPrefetch.collectAsState(initial = false)
    val notificationHour by notificationPrefs.notificationHour.collectAsState(initial = 9)
    val notificationMinute by notificationPrefs.notificationMinute.collectAsState(initial = 0)
    val notifiedNewsSources by newsPrefs.notifiedSources.collectAsState(initial = emptySet())
    val excludedNewsSources by newsPrefs.excludedSources.collectAsState(initial = emptySet())
    val backgroundPrefs = remember { BackgroundPreferencesRepository(context) }
    val analytics = LocalAnalyticsTracker.current
    var showTimePicker by remember { mutableStateOf(false) }
    var showNewsSources by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.settingsPageContent(scrollState, insets),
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
            if (PlatformPushManager.isSupported) {
                SettingsDivider()
                SettingsSwitchItem(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "App Updates & Announcements",
                    description = "Receive alerts about new features and major releases",
                    checked = announcementsEnabled,
                    onCheckedChange = { enabled ->
                        coroutineScope.launch {
                            notificationPrefs.updateAnnouncementsEnabled(enabled)
                            PlatformPushManager.setAnnouncementsEnabled(context, enabled)
                            if (enabled) onRequestNotificationPermission()
                        }
                    }
                )
            }
            if (newsRepository != null) {
                SettingsDivider()
                SettingsItem(
                    icon = Icons.Outlined.Newspaper,
                    title = "News Source Alerts",
                    description = if (notifiedNewsSources.isEmpty() && excludedNewsSources.isEmpty()) {
                        "Manage per-source alerts and hidden publishers"
                    } else {
                        "Following ${notifiedNewsSources.size} source(s) • ${excludedNewsSources.size} hidden"
                    },
                    onClick = { showNewsSources = true },
                    showChevron = true,
                    trailingContent = if (notifiedNewsSources.isNotEmpty()) {
                        {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            newsPrefs.clearNotifiedSources()
                                            NewsSourceNotificationWorker.syncSchedule(context)
                                        }
                                    }
                                ) {
                                    Text("Clear")
                                }
                                ForwardChevronIcon()
                            }
                        }
                    } else {
                        null
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionTitle(title = "Satellite & Pinned Launch Settings", icon = Icons.Outlined.RocketLaunch)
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
                    title = "Satellite Widget Refresh Rate",
                    description = "Update background satellite location every $widgetInterval hour(s)",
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
    }

    if (showNewsSources && newsRepository != null) {
        val newsViewModel = spaceNewsViewModel(newsRepository)
        val newsState by newsViewModel.uiState.collectAsStateWithLifecycle()
        SpaceNewsSourcesDialog(
            viewModel = newsViewModel,
            uiState = newsState,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onArticleClick = onOpenNewsArticle,
            onDismiss = { showNewsSources = false }
        )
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
private fun AboutTabContent(
    scrollState: ScrollState,
    insets: PaddingValues,
    onShowLicenses: () -> Unit
) {
    val context = LocalContext.current
    val analytics = LocalAnalyticsTracker.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val backgroundPreferences = remember(context) { BackgroundPreferencesRepository(context) }
    var showDebugDialog by remember { mutableStateOf(false) }
    var showMatrixDialog by rememberSaveable { mutableStateOf(false) }
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    val heroShape = remember { RoundedCornerShape(20.dp) }

    if (showDebugDialog) {
        DebugMenuDialog(onDismiss = { showDebugDialog = false })
    }
    LaunchedEffect(tapCount) {
        if (tapCount == 0) return@LaunchedEffect
        delay(1500)
        if (tapCount == 3) {
            showDebugDialog = true
            analytics.logEvent(AnalyticsEvents.DEBUG_MENU_UNLOCKED)
        }
        tapCount = 0
    }
    if (showMatrixDialog) {
        AlertDialog(
            onDismissRequest = { showMatrixDialog = false },
            title = { Text(stringResource(R.string.ui_matrix_choice_title)) },
            text = { Text(stringResource(R.string.ui_matrix_choice_message)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBE123C), contentColor = Color.White),
                    onClick = {
                        showMatrixDialog = false
                        scope.launch { backgroundPreferences.unlockMatrixBackground() }
                    }
                ) { Text(stringResource(R.string.ui_matrix_red_pill)) }
            },
            dismissButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8), contentColor = Color.White),
                    onClick = {
                        showMatrixDialog = false
                        scope.launch { backgroundPreferences.forgetMatrixBackground() }
                    }
                ) { Text(stringResource(R.string.ui_matrix_blue_pill)) }
            }
        )
    }

    Column(
        modifier = Modifier.settingsPageContent(scrollState, insets),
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
                        if (tapCount == 4) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (tapCount >= 7) {
                            tapCount = 0
                            showMatrixDialog = true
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
                title = stringResource(R.string.ui_licenses),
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
