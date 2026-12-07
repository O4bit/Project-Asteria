package space.o4bit.projectasteria.ui
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.drawscope.Stroke
import space.o4bit.projectasteria.ui.components.OrbitalLoadingIndicator
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import kotlin.random.Random
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import space.o4bit.projectasteria.ui.components.AsteriaLoadingIndicator
import space.o4bit.projectasteria.ui.components.AsteriaSettingsIconButton
import space.o4bit.projectasteria.ui.components.AsteriaTopBarTitle
import space.o4bit.projectasteria.ui.components.AsteriaHeader
import space.o4bit.projectasteria.ui.components.LocalFloatingNavBarHeight
import space.o4bit.projectasteria.ui.components.LocalSettingsReturnNonce
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.layout
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.analytics.AnalyticsEvents
import space.o4bit.projectasteria.analytics.AnalyticsParams
import space.o4bit.projectasteria.analytics.AnalyticsRouteMapper
import space.o4bit.projectasteria.analytics.AnalyticsScreens
import space.o4bit.projectasteria.analytics.AnalyticsUserProperties
import space.o4bit.projectasteria.analytics.LocalAnalyticsTracker
import space.o4bit.projectasteria.data.local.NewsArticleEntity
import space.o4bit.projectasteria.data.model.EnhancedAstronomyPicture
import space.o4bit.projectasteria.data.model.news.NewsContentType
import space.o4bit.projectasteria.data.preferences.BackgroundPreferencesRepository
import space.o4bit.projectasteria.data.preferences.UiHintsPreferencesRepository
import space.o4bit.projectasteria.utils.Constants
import space.o4bit.projectasteria.data.repository.LaunchRepository
import space.o4bit.projectasteria.data.repository.SatelliteRepository
import space.o4bit.projectasteria.data.repository.SolarSystemRepository
import space.o4bit.projectasteria.data.repository.SpaceNewsRepository
import space.o4bit.projectasteria.data.repository.SpaceRepository
import space.o4bit.projectasteria.ui.components.AnimatedBackground
import space.o4bit.projectasteria.ui.components.AstronomyExplanationCard
import space.o4bit.projectasteria.ui.components.AstronomyPictureCard
import space.o4bit.projectasteria.ui.components.BackgroundType
import space.o4bit.projectasteria.ui.components.EarthCameraMemory
import space.o4bit.projectasteria.ui.components.HomeSpaceNewsPreviewCard
import space.o4bit.projectasteria.ui.components.IssScreen
import space.o4bit.projectasteria.ui.components.LaunchScreen
import space.o4bit.projectasteria.ui.components.PinnedLaunchCard
import space.o4bit.projectasteria.ui.components.SolarSystemScreen
import space.o4bit.projectasteria.ui.components.SpaceNewsScreen
import space.o4bit.projectasteria.ui.components.SwipeHintOverlay
import space.o4bit.projectasteria.ui.components.settings.AsteriaBottomNavigation
import space.o4bit.projectasteria.ui.components.settings.NavigationDockBottomMargin
import space.o4bit.projectasteria.ui.components.settings.NavigationDockHeight
import space.o4bit.projectasteria.ui.navigation.AsteriaNavGraph
import space.o4bit.projectasteria.ui.navigation.selectTab
import space.o4bit.projectasteria.ui.theme.SeasonalEvent
import space.o4bit.projectasteria.ui.theme.LocalFrostedSurfacesEnabled
import space.o4bit.projectasteria.ui.theme.LocalSeasonalGreetingEnabled
import space.o4bit.projectasteria.ui.viewmodels.ApodUiState
import space.o4bit.projectasteria.ui.viewmodels.ApodViewModel
import space.o4bit.projectasteria.ui.viewmodels.LaunchUiState
import space.o4bit.projectasteria.ui.viewmodels.LaunchViewModel
import space.o4bit.projectasteria.util.NetworkConnectivityObserver
enum class MainTab(
    val titleRes: Int,
    val analyticsScreen: String,
    val selectedIconFactory: @androidx.compose.runtime.Composable () -> androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIconFactory: @androidx.compose.runtime.Composable () -> androidx.compose.ui.graphics.vector.ImageVector
) {
    APOD(R.string.ui_tab_apod, AnalyticsScreens.TAB_APOD, { Icons.Filled.Image }, { Icons.Outlined.Image }),
    NEWS(R.string.ui_tab_news, AnalyticsScreens.SPACE_NEWS, { Icons.Filled.Newspaper }, { Icons.Outlined.Newspaper }),
    ISS(R.string.ui_tab_satellites, AnalyticsScreens.TAB_ISS, { ImageVector.vectorResource(id = space.o4bit.projectasteria.R.drawable.outline_satellite_alt_24) }, { ImageVector.vectorResource(id = space.o4bit.projectasteria.R.drawable.outline_satellite_alt_24) }),
    LAUNCHES(R.string.ui_tab_launches, AnalyticsScreens.TAB_LAUNCHES, { Icons.Filled.RocketLaunch }, { Icons.Outlined.RocketLaunch }),
    PLANETS(R.string.ui_tab_planets, AnalyticsScreens.TAB_PLANETS, { ImageVector.vectorResource(id = space.o4bit.projectasteria.R.drawable.orbit_24px) }, { ImageVector.vectorResource(id = space.o4bit.projectasteria.R.drawable.orbit_24px) })
}
val LocalNavOffset = androidx.compose.runtime.compositionLocalOf<androidx.compose.runtime.MutableState<Float>> { error("No LocalNavOffset") }

private class BackgroundScrollObserver : NestedScrollConnection {
    private var resumeAtMs = 0L

    val hasRecentMovement: Boolean
        get() = SystemClock.uptimeMillis() < resumeAtMs

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available != Offset.Zero) resumeAtMs = SystemClock.uptimeMillis() + 150L
        return Offset.Zero
    }
}

@Composable
fun AsteriaApp(
    openDirectlyFromNotification: Boolean = false,
    initialLaunchId: String? = null,
    onLaunchIdHandled: () -> Unit = {},
    initialNewsCacheKey: String? = null,
    onNewsCacheKeyHandled: () -> Unit = {},
    initialTargetTab: String? = null,
    onTargetTabHandled: () -> Unit = {},
    initialTargetUrl: String? = null,
    onTargetUrlHandled: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {}
) {
    val context = LocalContext.current
    val application = context.applicationContext as AsteriaApplication
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val initialPage = rememberSaveable { 0 }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { MainTab.entries.size }
    )
    val scrollObserver = remember { BackgroundScrollObserver() }
    val satelliteCamera = remember { EarthCameraMemory() }
    val pauseBackgroundMotion = remember(pagerState, scrollObserver) {
        { pagerState.isScrollInProgress || scrollObserver.hasRecentMovement }
    }
    val navOffset = remember { mutableStateOf(0f) }
    val dockHiddenForApod by remember(pagerState, navOffset) {
        derivedStateOf { pagerState.currentPage == MainTab.APOD.ordinal && navOffset.value >= 1f }
    }
    val settingsReturnNonce = remember { mutableIntStateOf(0) }
    val analytics = remember(application) { application.analyticsTracker }
    val backdropHazeState = if (LocalFrostedSurfacesEnabled.current) rememberHazeState() else null
    val floatingNavBarHeight = NavigationDockHeight + NavigationDockBottomMargin +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    androidx.compose.runtime.CompositionLocalProvider(
        LocalNavOffset provides navOffset,
        LocalSettingsReturnNonce provides settingsReturnNonce,
        LocalFloatingNavBarHeight provides floatingNavBarHeight,
        LocalAnalyticsTracker provides analytics
    ) {
    val spaceRepository = remember { SpaceRepository(application.database.apodDao()) }
    val reminderScheduler = remember { space.o4bit.projectasteria.data.worker.LaunchReminderScheduler(androidx.work.WorkManager.getInstance(context)) }
    val launchRepository = remember {
        LaunchRepository(
            launchDao = application.database.launchDao(),
            sortingPreferences = application.sortingPreferences,
            reminderScheduler = reminderScheduler,
            reminderPreferences = application.reminderPreferences,
            backgroundPreferences = application.backgroundPreferences
        )
    }
    val solarSystemRepository = remember {
        SolarSystemRepository(
            celestialBodyDao = application.database.celestialBodyDao()
        )
    }
    val spaceNewsRepository = remember {
        SpaceNewsRepository(
            newsDao = application.database.newsArticleDao()
        )
    }
    val satelliteRepository = remember {
        SatelliteRepository(
            dao = application.database.satelliteElementDao()
        )
    }
    val backgroundPrefs = remember(application) { application.backgroundPreferences }
    val uiHintsPrefs = remember { UiHintsPreferencesRepository(context) }
    val apodViewModel: ApodViewModel =
        viewModel(factory = ApodViewModel.Factory(spaceRepository))
    val launchViewModel: LaunchViewModel =
        viewModel(factory = LaunchViewModel.Factory(launchRepository, backgroundPrefs))
    val apodState by apodViewModel.uiState.collectAsStateWithLifecycle()
    val launchSpeedMultiplier by launchViewModel.launchSpeedMultiplier.collectAsStateWithLifecycle()
    val hyperdriveEnabled by backgroundPrefs.hyperdriveEnabled.collectAsStateWithLifecycle(
        initialValue = BackgroundPreferencesRepository.DEFAULT_HYPERDRIVE_ENABLED
    )
    var burstHyperdriveActive by remember { mutableStateOf(false) }
    var hyperdriveBurstNonce by remember { mutableLongStateOf(0L) }
    var hyperdrivePulse by remember { mutableLongStateOf(0L) }
    val effectiveSpeedMultiplier = if (burstHyperdriveActive) 15f else launchSpeedMultiplier
    LaunchedEffect(hyperdriveBurstNonce) {
        if (hyperdriveBurstNonce > 0L) {
            burstHyperdriveActive = true
            hyperdrivePulse = System.currentTimeMillis()
            delay(4_500L)
            burstHyperdriveActive = false
        }
    }
    LaunchedEffect(hyperdriveEnabled) {
        if (!hyperdriveEnabled) {
            burstHyperdriveActive = false
            return@LaunchedEffect
        }
        while (true) {
            delay(Random.nextLong(35_000L, 95_000L))
            burstHyperdriveActive = true
            hyperdrivePulse = System.currentTimeMillis()
            delay(Random.nextLong(4_000L, 6_500L))
            burstHyperdriveActive = false
        }
    }
    val backgroundTypeName by backgroundPrefs.backgroundType.collectAsStateWithLifecycle(initialValue = BackgroundType.DEFAULT.name)
    val backgroundType = BackgroundType.fromName(backgroundTypeName)
    val mainTabsHintShown by uiHintsPrefs.mainTabsHintShown.collectAsStateWithLifecycle(initialValue = false)
    val excludedNewsSources by application.newsPreferences.excludedSources.collectAsStateWithLifecycle(initialValue = emptySet())
    val rawLatestNews by spaceNewsRepository.observeLatestHeadlines(15).collectAsStateWithLifecycle(initialValue = emptyList())
    val latestNews = remember(rawLatestNews, excludedNewsSources) {
        rawLatestNews.filterNot { item ->
            excludedNewsSources.any { it.equals(item.newsSite, ignoreCase = true) }
        }.take(3)
    }
    val currentApodPicture = remember(apodState) { { (apodState as? ApodUiState.Success)?.picture } }
    LaunchedEffect(spaceNewsRepository) {
        runCatching { spaceNewsRepository.refresh(NewsContentType.ARTICLE, limit = 15) }
    }
    val orbitIcon = ImageVector.vectorResource(id = R.drawable.orbit_24px)
    val issIcon = ImageVector.vectorResource(id = R.drawable.outline_satellite_alt_24)
    val tabTitles = MainTab.entries.map { stringResource(it.titleRes) }
    val selectedIcons = remember(orbitIcon, issIcon) {
        listOf(Icons.Filled.Image, Icons.Filled.Newspaper, issIcon, Icons.Filled.RocketLaunch, orbitIcon)
    }
    val unselectedIcons = remember(orbitIcon, issIcon) {
        listOf(Icons.Outlined.Image, Icons.Outlined.Newspaper, issIcon, Icons.Outlined.RocketLaunch, orbitIcon)
    }
    LaunchedEffect(backgroundType) {
        analytics.setUserProperty(AnalyticsUserProperties.BACKGROUND_TYPE, backgroundType.name)
    }
    LaunchedEffect(navController, pagerState) {
        combine(
            navController.currentBackStackEntryFlow,
            snapshotFlow { pagerState.settledPage }
        ) { backStackEntry, settledPage ->
            val tabScreen = MainTab.entries.getOrElse(settledPage) { MainTab.APOD }.analyticsScreen
            val favorites = backStackEntry.arguments?.getBoolean("favorites") ?: false
            AnalyticsRouteMapper.screenForRoute(
                route = backStackEntry.destination.route,
                favorites = favorites,
                activeTabScreen = tabScreen
            )
        }
            .distinctUntilChanged()
            .collect { screenName ->
                if (screenName != null) {
                    analytics.logScreenView(screenName)
                }
            }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .collectLatest { page ->
                if (page != 0) {
                    navOffset.value = 0f
                    if (!mainTabsHintShown) {
                        uiHintsPrefs.setMainTabsHintShown(true)
                    }
                }
            }
    }
    LaunchedEffect(openDirectlyFromNotification) {
        if (openDirectlyFromNotification) {
            analytics.logEvent(
                AnalyticsEvents.APOD_FULLSCREEN_OPENED,
                mapOf(AnalyticsParams.SOURCE to "notification")
            )
            navController.navigate("fullscreen")
        }
    }
    LaunchedEffect(initialLaunchId) {
        if (!initialLaunchId.isNullOrEmpty()) {
            analytics.logEvent(
                AnalyticsEvents.LAUNCH_OPENED,
                mapOf(
                    AnalyticsParams.LAUNCH_ID to initialLaunchId,
                    AnalyticsParams.SOURCE to "notification"
                )
            )
            navController.navigate("launch_detail/$initialLaunchId")
            onLaunchIdHandled()
        }
    }
    LaunchedEffect(initialNewsCacheKey) {
        if (!initialNewsCacheKey.isNullOrEmpty()) {
            analytics.logEvent(
                AnalyticsEvents.NEWS_ARTICLE_OPENED,
                mapOf(
                    AnalyticsParams.ARTICLE_ID to initialNewsCacheKey,
                    AnalyticsParams.SOURCE to "notification"
                )
            )
            navController.navigate("news_detail/${Uri.encode(initialNewsCacheKey)}")
            onNewsCacheKeyHandled()
        }
    }
    LaunchedEffect(initialTargetTab) {
        if (!initialTargetTab.isNullOrBlank()) {
            val target = when (initialTargetTab.trim().lowercase()) {
                "apod" -> MainTab.APOD
                "news", "space_news" -> MainTab.NEWS
                "planets", "solar_system" -> MainTab.PLANETS
                "satellites", "iss" -> MainTab.ISS
                "launches" -> MainTab.LAUNCHES
                else -> null
            }
            if (target != null) {
                pagerState.selectTab(target.ordinal)
            }
            onTargetTabHandled()
        }
    }
    LaunchedEffect(initialTargetUrl) {
        if (!initialTargetUrl.isNullOrBlank()) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(initialTargetUrl)))
            }
            onTargetUrlHandled()
        }
    }
    var splashVisible by rememberSaveable { mutableStateOf(true) }
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedBackground(
            type = backgroundType,
            modifier = Modifier.fillMaxSize(),
            launchSpeedMultiplier = effectiveSpeedMultiplier,
            pauseMotion = { false },
            completionPulse = hyperdrivePulse
        ) {
        AsteriaNavGraph(
            navController = navController,
            spaceRepository = spaceRepository,
            solarSystemRepository = solarSystemRepository,
            spaceNewsRepository = spaceNewsRepository,
            currentApodPicture = currentApodPicture,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onBackToPrimaryTab = {
                if (pagerState.currentPage == MainTab.APOD.ordinal) {
                    false
                } else {
                    scope.launch { pagerState.selectTab(MainTab.APOD.ordinal) }
                    true
                }
            }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = true,
                        key = { MainTab.entries[it].name },
                        modifier = Modifier
                            .fillMaxSize()
                            .then(backdropHazeState?.let { Modifier.hazeSource(it) } ?: Modifier)
                    ) { page ->
                        when (MainTab.entries[page]) {
                                MainTab.APOD -> ApodTab(
                                    apodState = apodState,
                                    launchRepo = launchRepository,
                                    latestNews = latestNews,
                                    onNewsClick = {
                                        scope.launch {
                                            pagerState.selectTab(MainTab.NEWS.ordinal)
                                        }
                                    },
                                    onNewsArticleClick = { cacheKey ->
                                        analytics.logEvent(
                                            AnalyticsEvents.NEWS_ARTICLE_OPENED,
                                            mapOf(
                                                AnalyticsParams.SOURCE to "home_preview",
                                                AnalyticsParams.ARTICLE_ID to cacheKey
                                            )
                                        )
                                        navController.navigate("news_detail/${android.net.Uri.encode(cacheKey)}")
                                    },
                                    onSettingsClick = { navController.navigate("settings") },
                                    onLogoSpin = { hyperdriveBurstNonce += 1L },
                                    onHistoryClick  = { navController.navigate("history") },
                                    onFavoritesClick = { navController.navigate("history?favorites=true") },
                                    onCardClick = {
                                        val date = currentApodPicture()
                                            ?.astronomyPicture?.date
                                        analytics.logEvent(
                                            AnalyticsEvents.APOD_FULLSCREEN_OPENED,
                                            buildMap {
                                                put(AnalyticsParams.SOURCE, "card")
                                                if (date != null) put(AnalyticsParams.DATE, date)
                                            }
                                        )
                                        navController.navigate(
                                            if (date != null) "fullscreen?date=$date"
                                            else "fullscreen"
                                        )
                                    },
                                    onExplanationClick = {
                                        val date = currentApodPicture()
                                            ?.astronomyPicture?.date
                                        if (date != null) {
                                            analytics.logEvent(
                                                AnalyticsEvents.APOD_EXPLANATION_OPENED,
                                                mapOf(AnalyticsParams.DATE to date)
                                            )
                                            navController.navigate("explanation/$date")
                                        }
                                    },
                                    onRetryClick = {
                                        analytics.logEvent(AnalyticsEvents.APOD_RETRY_CLICKED)
                                        apodViewModel.loadTodayApod()
                                    },
                                    onToggleFavorite = { enhanced ->
                                        val nextFavorite = !enhanced.isFavorite
                                        analytics.logEvent(
                                            AnalyticsEvents.APOD_FAVORITE_TOGGLED,
                                            mapOf(
                                                AnalyticsParams.IS_FAVORITE to nextFavorite,
                                                AnalyticsParams.DATE to enhanced.astronomyPicture.date
                                            )
                                        )
                                        apodViewModel.toggleFavorite(enhanced.astronomyPicture.date, nextFavorite)
                                    },
                                    onLaunchClick = { launchId ->
                                        analytics.logEvent(
                                            AnalyticsEvents.LAUNCH_OPENED,
                                            mapOf(
                                                AnalyticsParams.LAUNCH_ID to launchId,
                                                AnalyticsParams.SOURCE to "pinned"
                                            )
                                        )
                                        navController.navigate("launch_detail/$launchId")
                                    }
                                )
                                MainTab.NEWS ->
                                    SpaceNewsScreen(
                                        repository = spaceNewsRepository,
                                        onBackClick = null,
                                        onSettingsClick = { navController.navigate("settings") },
                                        onRequestNotificationPermission = onRequestNotificationPermission,
                                        onArticleClick = { cacheKey ->
                                            navController.navigate("news_detail/${Uri.encode(cacheKey)}")
                                        }
                                    )
                                MainTab.PLANETS ->
                                    SolarSystemScreen(
                                        repository = solarSystemRepository,
                                        onSettingsClick = { navController.navigate("settings") },
                                        onBodyClick = { bodyId ->
                                            analytics.logEvent(
                                                AnalyticsEvents.CELESTIAL_BODY_OPENED,
                                                mapOf(AnalyticsParams.BODY_ID to bodyId)
                                            )
                                            navController.navigate("celestial_detail/$bodyId")
                                        }
                                    )
                                MainTab.LAUNCHES ->
                                    LaunchScreen(
                                        launchRepository = launchRepository,
                                        onSettingsClick = { navController.navigate("settings") },
                                        onLaunchClick = { launchId ->
                                            analytics.logEvent(
                                                AnalyticsEvents.LAUNCH_OPENED,
                                                mapOf(
                                                    AnalyticsParams.LAUNCH_ID to launchId,
                                                    AnalyticsParams.SOURCE to "list"
                                                )
                                            )
                                            navController.navigate("launch_detail/$launchId")
                                        }
                                    )
                                MainTab.ISS ->
                                    IssScreen(
                                        satelliteRepository = satelliteRepository,
                                        cameraMemory = satelliteCamera,
                                        onSettingsClick = { navController.navigate("settings") },
                                        isActive = pagerState.settledPage == MainTab.ISS.ordinal,
                                        isPagerScrolling = pagerState.isScrollInProgress
                                    )
                            }
                    }
                    if (!mainTabsHintShown && !dockHiddenForApod) {
                        SwipeHintOverlay(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = floatingNavBarHeight + 8.dp),
                            text = "Swipe to change tabs"
                        )
                    }
                    if (!dockHiddenForApod) {
                        AsteriaBottomNavigation(
                            tabs = tabTitles,
                            selectedIcons = selectedIcons,
                            unselectedIcons = unselectedIcons,
                            selectedIndex = pagerState.currentPage,
                            hazeState = backdropHazeState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .graphicsLayer {
                                    val offset = if (pagerState.currentPage == MainTab.APOD.ordinal) navOffset.value else 0f
                                    translationY = offset * (size.height + 40.dp.toPx())
                                    alpha = (1f - offset * 1.15f).coerceIn(0f, 1f)
                                },
                            onTabSelected = { index ->
                                val selectedTab = MainTab.entries.getOrElse(index) { MainTab.APOD }
                                analytics.logEvent(
                                    AnalyticsEvents.TAB_SELECTED,
                                    mapOf(AnalyticsParams.TAB_NAME to selectedTab.name.lowercase())
                                )
                                scope.launch { pagerState.selectTab(index) }
                            }
                        )
                    }
                }
        }
    }   
        SplashOverlay(
            visible = splashVisible,
            onDismissed = { splashVisible = false }
        )
    }   
    }   
}   
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApodTab(
    apodState: ApodUiState,
    launchRepo: LaunchRepository,
    latestNews: List<NewsArticleEntity> = emptyList(),
    onNewsClick: () -> Unit = {},
    onNewsArticleClick: (String) -> Unit = {},
    onSettingsClick: () -> Unit,
    onLogoSpin: () -> Unit = {},
    onHistoryClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onCardClick: () -> Unit,
    onExplanationClick: () -> Unit,
    onRetryClick: () -> Unit,
    onToggleFavorite: (EnhancedAstronomyPicture) -> Unit = {},
    onLaunchClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val analytics = LocalAnalyticsTracker.current
    val application = context.applicationContext as AsteriaApplication
    val bgPrefs = remember(application) { application.backgroundPreferences }
    val scope = rememberCoroutineScope()
    val pinnedIds by bgPrefs.pinnedLaunchIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val autoRemoveSetting by bgPrefs.autoRemovePinnedLaunches.collectAsStateWithLifecycle(initialValue = false)
    val neverAskSetting by bgPrefs.neverAskRemovePinned.collectAsStateWithLifecycle(initialValue = false)
    val showSpaceNewsOnHome by bgPrefs.showSpaceNewsOnHome.collectAsStateWithLifecycle(initialValue = true)
    val allLaunches by launchRepo.allLaunches.collectAsStateWithLifecycle(initialValue = emptyList())
    val pinnedLaunches = remember(allLaunches, pinnedIds) {
        allLaunches.filter { pinnedIds.contains(it.id) }
    }
    val connectivityObserver = remember { NetworkConnectivityObserver(context) }
    val isOnline by connectivityObserver.observe().collectAsStateWithLifecycle(
        initialValue = connectivityObserver.isCurrentlyOnline()
    )
    var showOfflineDialog by remember { mutableStateOf(false) }
    if (showOfflineDialog) {
        AlertDialog(
            onDismissRequest = { showOfflineDialog = false },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.outline_cloud_off_24),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("No Internet Connection") },
            text = {
                Text(
                    "You're currently offline. Project Asteria is displaying cached content " +
                            "from your last online session. Some features may be unavailable until you reconnect."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showOfflineDialog = false
                    context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                }) { Text("Open Wi-Fi Settings") }
            },
            dismissButton = {
                TextButton(onClick = { showOfflineDialog = false }) { Text("Dismiss") }
            }
        )
    }
    val seasonalThemes by bgPrefs.seasonalThemes.collectAsStateWithLifecycle(initialValue = true)
    val showSeasonalGreeting = LocalSeasonalGreetingEnabled.current
    val seasonalGreeting = remember(seasonalThemes, showSeasonalGreeting) {
        if (seasonalThemes && showSeasonalGreeting) SeasonalEvent.on()?.greetingFor() else null
    }
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            val navOffsetState = LocalNavOffset.current
            Box(modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val offset = navOffsetState.value
                    val placeable = measurable.measure(constraints)
                    val height = (placeable.height * (1f - offset)).toInt()
                    layout(placeable.width, height) {
                        val yShift = (placeable.height * offset).toInt()
                        placeable.place(0, -yShift)
                    }
                }
            ) {
                AsteriaHeader(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedSatelliteEasterEgg(onSpin = onLogoSpin)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                AsteriaTopBarTitle(text = "Project Asteria")
                                if (seasonalGreeting != null) {
                                    Text(
                                        text = seasonalGreeting,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        if (!isOnline) {
                            IconButton(
                                onClick = {
                                    analytics.logEvent(AnalyticsEvents.APOD_OFFLINE_DIALOG_OPENED)
                                    showOfflineDialog = true
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = "You are offline. Tap for details."
                                }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.outline_cloud_off_24),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        IconButton(onClick = onFavoritesClick) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "View favorites",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onHistoryClick) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "View previous APODs"
                            )
                        }
                        AsteriaSettingsIconButton(onClick = onSettingsClick)
                    }
                )
            }
        },
        floatingActionButton = {
            if (!isOnline) {
                SmallFloatingActionButton(
                    onClick = { showOfflineDialog = true },
                    modifier = Modifier.padding(bottom = LocalFloatingNavBarHeight.current),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ) {
                    Icon(
                        painter = painterResource(R.drawable.outline_cloud_off_24),
                        contentDescription = "Offline — tap to see options"
                    )
                }
            }
        }
    ) { paddingValues ->
        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
        val isTabletOrLandscape = configuration.smallestScreenWidthDp >= 600 ||
                (configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && configuration.screenWidthDp >= 640)
        if (isTabletOrLandscape && apodState is ApodUiState.Success) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    AstronomyPictureCard(
                        enhancedPicture = apodState.picture,
                        onCardClick = onCardClick,
                        onToggleFavorite = { onToggleFavorite(apodState.picture) }
                    )
                    if (pinnedLaunches.isNotEmpty()) {
                        Column {
                            pinnedLaunches.forEach { launch ->
                                PinnedLaunchCard(
                                    launch = launch,
                                    onLaunchClick = { onLaunchClick(launch.id) },
                                    onUnpinClick = {
                                        analytics.logEvent(
                                            AnalyticsEvents.LAUNCH_UNPINNED,
                                            mapOf(AnalyticsParams.LAUNCH_ID to launch.id)
                                        )
                                        scope.launch { bgPrefs.removePinnedLaunch(launch.id) }
                                    },
                                    autoRemoveSetting = autoRemoveSetting,
                                    neverAskSetting = neverAskSetting,
                                    onUpdateAutoRemove = { autoRemove -> scope.launch { bgPrefs.updateAutoRemovePinnedLaunches(autoRemove) } },
                                    onUpdateNeverAsk = { neverAsk -> scope.launch { bgPrefs.updateNeverAskRemovePinned(neverAsk) } }
                                )
                            }
                        }
                    }
                    if (showSpaceNewsOnHome) {
                        HomeSpaceNewsPreviewCard(
                            headlines = latestNews,
                            onSeeAllClick = onNewsClick,
                            onArticleClick = onNewsArticleClick
                        )
                    }
                    Spacer(Modifier.height(LocalFloatingNavBarHeight.current))
                }
            }
            Box(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
                    .padding(bottom = LocalFloatingNavBarHeight.current)
            ) {
                AstronomyExplanationCard(
                    explanation = apodState.picture.astronomyPicture.explanation,
                    title = apodState.picture.astronomyPicture.title,
                    date = apodState.picture.astronomyPicture.date,
                    copyright = apodState.picture.astronomyPicture.copyright,
                    modifier = Modifier.fillMaxSize(),
                    onCardClick = onExplanationClick
                )
            }
        }
    } else {
        if (apodState is ApodUiState.Success) {
            ImmersiveApodContent(
                state = apodState,
                onCardClick = onCardClick,
                onToggleFavorite = onToggleFavorite,
                pinnedLaunches = pinnedLaunches,
                onLaunchClick = onLaunchClick,
                onUnpinLaunch = { launchId ->
                    analytics.logEvent(
                        AnalyticsEvents.LAUNCH_UNPINNED,
                        mapOf(AnalyticsParams.LAUNCH_ID to launchId)
                    )
                    scope.launch { bgPrefs.removePinnedLaunch(launchId) }
                },
                autoRemoveSetting = autoRemoveSetting,
                neverAskSetting = neverAskSetting,
                onUpdateAutoRemove = { autoRemove -> scope.launch { bgPrefs.updateAutoRemovePinnedLaunches(autoRemove) } },
                onUpdateNeverAsk = { neverAsk -> scope.launch { bgPrefs.updateNeverAskRemovePinned(neverAsk) } },
                latestNews = latestNews,
                showSpaceNewsOnHome = showSpaceNewsOnHome,
                onNewsClick = onNewsClick,
                onNewsArticleClick = onNewsArticleClick,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues)
            )
        } else {
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    bottom = LocalFloatingNavBarHeight.current
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                when (apodState) {
                    is ApodUiState.Loading -> item {
                        AsteriaLoadingIndicator(
                            label = "Fetching cosmos...",
                            modifier = Modifier.padding(vertical = 48.dp)
                        )
                    }
                    is ApodUiState.Error -> item {
                        if (apodState.cachedPicture != null) {
                            Column {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = apodState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp, vertical = 8.dp
                                        )
                                    )
                                }
                                AstronomyPictureCard(
                                    enhancedPicture = apodState.cachedPicture,
                                    onCardClick = onCardClick
                                )
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(32.dp)
                            ) {
                                Text(
                                    text = apodState.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.height(16.dp))
                                FilledTonalButton(onClick = onRetryClick) { Text("Retry") }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
@Composable
private fun SplashOverlay(
    visible: Boolean,
    onDismissed: () -> Unit,
    holdMs: Long = 900L,
    fadeDurationMs: Int = 500
) {
    if (!visible) return
    var fading by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(holdMs)
        fading = true
        delay(fadeDurationMs.toLong())
        onDismissed()
    }
    val alphaState = animateFloatAsState(
        targetValue = if (fading) 0f else 1f,
        animationSpec = tween(durationMillis = fadeDurationMs, easing = FastOutSlowInEasing),
        label = "splashAlpha"
    )
    val splashTransition = rememberInfiniteTransition(label = "splash_cosmos")
    val ringScale by splashTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_ring_scale"
    )
    val twinklePhase by splashTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_twinkle"
    )
    val splashStars = remember {
        listOf(
            0.14f to 0.18f, 0.82f to 0.15f, 0.28f to 0.30f, 0.72f to 0.27f,
            0.18f to 0.68f, 0.86f to 0.64f, 0.36f to 0.78f, 0.68f to 0.82f,
            0.50f to 0.12f, 0.10f to 0.46f, 0.90f to 0.44f, 0.54f to 0.88f
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = alphaState.value },
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = Color(0xFF0A0A0F))
            val c = Offset(size.width / 2f, size.height / 2f)
            val baseRingR = size.minDimension * 0.34f * ringScale
            drawCircle(
                color = Color(0xFF6366F1).copy(alpha = 0.18f),
                radius = baseRingR,
                center = c,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.10f),
                radius = baseRingR * 1.24f,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )
            splashStars.forEachIndexed { idx, (fx, fy) ->
                val starAlpha = if (idx % 2 == 0) twinklePhase else (1.15f - twinklePhase).coerceIn(0.2f, 0.9f)
                drawCircle(
                    color = Color.White.copy(alpha = starAlpha),
                    radius = if (idx % 3 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
                    center = Offset(size.width * fx, size.height * fy)
                )
            }
        }
        androidx.compose.foundation.Image(
            painter = painterResource(R.drawable.ic_splash_wordmark),
            contentDescription = "Project Asteria",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit
        )
    }
}
@Composable
fun AnimatedSatelliteEasterEgg(onSpin: () -> Unit = {}) {
    val context = LocalContext.current
    val analytics = LocalAnalyticsTracker.current
    var clickCount by remember { mutableStateOf(0) }
    var showDialog by remember { mutableStateOf(false) }
    val rotation = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        rotation.animateTo(
            targetValue = 360f,
            animationSpec = tween(1500, easing = FastOutSlowInEasing)
        )
    }
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Enjoying Project Asteria?") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("If you like the app, it means a lot to me if you could star the repository or join our Discord community!")
                    FilledTonalButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            showDialog = false
                            analytics.logEvent(
                                AnalyticsEvents.EXTERNAL_LINK_OPENED,
                                mapOf(AnalyticsParams.TARGET to "discord")
                            )
                            val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(Constants.DISCORD_INVITE_URL))
                            context.startActivity(intent)
                        }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_discord),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = Color.Unspecified
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Discord")
                    }
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            showDialog = false
                            analytics.logEvent(
                                AnalyticsEvents.EXTERNAL_LINK_OPENED,
                                mapOf(AnalyticsParams.TARGET to "github_repo")
                            )
                            val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(Constants.GITHUB_REPO_URL))
                            context.startActivity(intent)
                        }
                    ) {
                        Text("Star on GitHub")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
    Icon(
        imageVector = ImageVector.vectorResource(id = R.drawable.outline_satellite_alt_24),
        contentDescription = "Satellite",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .size(28.dp)
            .graphicsLayer { rotationZ = rotation.value }
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) {
                onSpin()
                scope.launch {
                    rotation.animateTo(
                        targetValue = rotation.value + 360f,
                        animationSpec = tween(800, easing = FastOutSlowInEasing)
                    )
                }
                clickCount++
                if (clickCount >= 3) {
                    showDialog = true
                    clickCount = 0
                }
            }
    )
}
