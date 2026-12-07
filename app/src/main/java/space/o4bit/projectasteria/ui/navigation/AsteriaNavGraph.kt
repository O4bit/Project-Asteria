package space.o4bit.projectasteria.ui.navigation
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import android.net.Uri
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.data.model.AstronomyPicture
import space.o4bit.projectasteria.data.model.EnhancedAstronomyPicture
import space.o4bit.projectasteria.data.repository.SolarSystemRepository
import space.o4bit.projectasteria.data.repository.SpaceNewsRepository
import space.o4bit.projectasteria.data.repository.SpaceRepository
import space.o4bit.projectasteria.ui.components.ApodDetailScreen
import space.o4bit.projectasteria.ui.components.CelestialBodyDetailScreen
import space.o4bit.projectasteria.ui.components.ExplanationDetailScreen
import space.o4bit.projectasteria.ui.components.FullscreenImageViewer
import space.o4bit.projectasteria.ui.components.HistoryScreen
import space.o4bit.projectasteria.ui.components.LaunchDetailScreen
import space.o4bit.projectasteria.ui.components.LocalSettingsReturnNonce
import space.o4bit.projectasteria.ui.components.NewsDetailScreen
import space.o4bit.projectasteria.ui.components.OssLicensesScreen
import space.o4bit.projectasteria.ui.components.SettingsScreen
import space.o4bit.projectasteria.ui.components.SettingsSection
import space.o4bit.projectasteria.ui.components.SpaceNewsScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
private const val SLIDE_MS = 320
private const val FADE_MS  = 240
private const val PAGE_TRANSITION_MS = 300
private const val PAGE_HANDOFF_MS = 90

private fun pageEnter(fromScale: Float, motionEnabled: Boolean): EnterTransition =
    if (!motionEnabled) EnterTransition.None else
        scaleIn(tween(PAGE_TRANSITION_MS, easing = FastOutSlowInEasing), initialScale = fromScale) +
            fadeIn(tween(PAGE_TRANSITION_MS - PAGE_HANDOFF_MS, PAGE_HANDOFF_MS, LinearOutSlowInEasing))

private fun pageExit(toScale: Float, fadeDurationMs: Int, motionEnabled: Boolean): ExitTransition =
    if (!motionEnabled) ExitTransition.None else
        scaleOut(tween(PAGE_TRANSITION_MS, easing = FastOutSlowInEasing), targetScale = toScale) +
            fadeOut(tween(fadeDurationMs, easing = FastOutLinearInEasing))

@Composable
private fun ConfirmExitAtRoot(navController: NavHostController, onBackToPrimaryTab: () -> Boolean) {
    val activity = LocalActivity.current ?: return
    val entry by navController.currentBackStackEntryAsState()
    val atRoot = entry?.destination?.route == "main"
    var showConfirmation by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = atRoot && !showConfirmation) {
        if (!onBackToPrimaryTab()) showConfirmation = true
    }
    if (atRoot && showConfirmation) {
        AlertDialog(
            onDismissRequest = { showConfirmation = false },
            title = { Text(stringResource(R.string.ui_quit_title)) },
            text = { Text(stringResource(R.string.ui_quit_message)) },
            confirmButton = {
                Button(onClick = { activity.finish() }) { Text(stringResource(R.string.ui_quit_action)) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmation = false }) { Text(stringResource(R.string.ui_cancel)) }
            }
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AsteriaNavGraph(
    navController: NavHostController,
    spaceRepository: SpaceRepository,
    solarSystemRepository: SolarSystemRepository? = null,
    spaceNewsRepository: SpaceNewsRepository? = null,
    currentApodPicture: () -> EnhancedAstronomyPicture?,
    onRequestNotificationPermission: () -> Unit = {},
    onBackToPrimaryTab: () -> Boolean,
    mainContent: @Composable () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val animationsDisabled = remember(context) {
        try {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.TRANSITION_ANIMATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) { false }
    }
    val slideMs = if (animationsDisabled) 0 else SLIDE_MS
    val fadeMs = if (animationsDisabled) 0 else FADE_MS
    val settingsReturnNonce = LocalSettingsReturnNonce.current
    var previousRoute by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(navController) {
        navController.currentBackStackEntryFlow.collect { entry ->
            val currentRoute = entry.destination.route
            if (previousRoute == "settings" && currentRoute == "main") {
                settingsReturnNonce.intValue++
            }
            previousRoute = currentRoute
        }
    }
    val settingsContent: @Composable (SettingsSection) -> Unit = { initialSection ->
        SettingsScreen(
            onNavigateBack = { navController.popBackStack() },
            onShowLicenses = { navController.navigate("licenses") },
            onRequestNotificationPermission = onRequestNotificationPermission,
            newsRepository = spaceNewsRepository,
            onOpenNewsArticle = { cacheKey ->
                navController.navigate("news_detail/${Uri.encode(cacheKey)}")
            },
            initialSection = initialSection
        )
    }
    ConfirmExitAtRoot(navController, onBackToPrimaryTab)
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(
                navController = navController,
                startDestination = "main",
                enterTransition = { pageEnter(0.8f, !animationsDisabled) },
                exitTransition = { pageExit(1.1f, PAGE_HANDOFF_MS, !animationsDisabled) },
                popEnterTransition = { pageEnter(1.1f, !animationsDisabled) },
                popExitTransition = { pageExit(0.8f, PAGE_HANDOFF_MS, !animationsDisabled) },
                predictivePopEnterTransition = { pageEnter(1.1f, !animationsDisabled) },
                predictivePopExitTransition = { pageExit(0.9f, PAGE_TRANSITION_MS, !animationsDisabled) }
            ) {
                composable("main") {
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        mainContent()
                    }
                }
                composable("settings") {
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        settingsContent(SettingsSection.APPEARANCE)
                    }
                }
                composable(
                    route = "settings/{section}",
                    arguments = listOf(navArgument("section") { type = NavType.StringType })
                ) { entry ->
                    val section = SettingsSection.entries.firstOrNull {
                        it.name == entry.arguments?.getString("section")
                    } ?: return@composable
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        settingsContent(section)
                    }
                }
                composable(
                    route = "history?favorites={favorites}",
                    arguments = listOf(navArgument("favorites") {
                        type = NavType.BoolType
                        defaultValue = false
                    })
                ) { backStackEntry ->
                    val showFavorites = backStackEntry.arguments?.getBoolean("favorites") ?: false
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        HistoryScreen(
                            repository = spaceRepository,
                            initialShowFavorites = showFavorites,
                            onNavigateUp = { navController.popBackStack() },
                            onApodClick = { enhanced ->
                                navController.navigate(
                                    "apod_detail/${enhanced.astronomyPicture.date}"
                                )
                            }
                        )
                    }
                }
                composable(
                    route = "fullscreen?date={date}",
                    arguments = listOf(
                        navArgument("date") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    ),
                    deepLinks = listOf(
                        navDeepLink { uriPattern = "asteria://image?date={date}" },
                        navDeepLink { uriPattern = "asteria://image" }
                    ),
                    enterTransition = {
                        fadeIn(tween(fadeMs, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(slideMs, easing = FastOutSlowInEasing)) { (it * 0.18f).toInt() } +
                            scaleIn(tween(slideMs, easing = FastOutSlowInEasing), initialScale = 0.94f)
                    },
                    exitTransition = { fadeOut(tween(fadeMs, easing = FastOutSlowInEasing)) },
                    popEnterTransition = {
                        fadeIn(tween(fadeMs, easing = FastOutSlowInEasing)) +
                            scaleIn(tween(slideMs, easing = FastOutSlowInEasing), initialScale = 0.97f)
                    },
                    popExitTransition = {
                        fadeOut(tween(fadeMs, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(slideMs, easing = FastOutSlowInEasing)) { (it * 0.22f).toInt() } +
                            scaleOut(tween(slideMs, easing = FastOutSlowInEasing), targetScale = 0.94f)
                    }
                ) { backStackEntry ->
                    val date = backStackEntry.arguments?.getString("date")
                    val picture by produceState<AstronomyPicture?>(
                        initialValue = currentApodPicture()?.astronomyPicture?.takeIf { date == null || it.date == date }
                    ) {
                        if (value == null || (date != null && value?.date != date)) {
                            val target = date
                                ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            value = spaceRepository.getApodByDate(target)?.astronomyPicture
                        }
                    }
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        picture?.let {
                            FullscreenImageViewer(
                                astronomyPicture = it,
                                onBackPressed = { navController.popBackStack() }
                            )
                        }
                    }
                }
                composable(
                    route = "explanation/{date}",
                    arguments = listOf(navArgument("date") { type = NavType.StringType }),
                    enterTransition = {
                        fadeIn(tween(fadeMs, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(slideMs, easing = FastOutSlowInEasing)) { (it * 0.18f).toInt() } +
                            scaleIn(tween(slideMs, easing = FastOutSlowInEasing), initialScale = 0.94f)
                    },
                    exitTransition = { fadeOut(tween(fadeMs, easing = FastOutSlowInEasing)) },
                    popEnterTransition = {
                        fadeIn(tween(fadeMs, easing = FastOutSlowInEasing)) +
                            scaleIn(tween(slideMs, easing = FastOutSlowInEasing), initialScale = 0.97f)
                    },
                    popExitTransition = {
                        fadeOut(tween(fadeMs, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(slideMs, easing = FastOutSlowInEasing)) { (it * 0.22f).toInt() } +
                            scaleOut(tween(slideMs, easing = FastOutSlowInEasing), targetScale = 0.94f)
                    }
                ) { backStackEntry ->
                    val date = backStackEntry.arguments?.getString("date") ?: return@composable
                    val picture by produceState<AstronomyPicture?>(
                        initialValue = currentApodPicture()?.astronomyPicture?.takeIf { it.date == date }
                    ) {
                        if (value == null || value?.date != date) {
                            value = spaceRepository.getApodByDate(date)?.astronomyPicture
                        }
                    }
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        picture?.let {
                            ExplanationDetailScreen(
                                astronomyPicture = it,
                                onBackPressed = { navController.popBackStack() }
                            )
                        }
                    }
                }
                composable("licenses") {
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        OssLicensesScreen(onNavigateUp = { navController.popBackStack() })
                    }
                }
                composable(
                    route = "launch_detail/{launchId}",
                    arguments = listOf(navArgument("launchId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val launchId = backStackEntry.arguments?.getString("launchId")
                        ?: return@composable
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        LaunchDetailScreen(
                            launchId = launchId,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
                composable(
                    route = "apod_detail/{date}",
                    arguments = listOf(navArgument("date") { type = NavType.StringType })
                ) { backStackEntry ->
                    val date = backStackEntry.arguments?.getString("date") ?: return@composable
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        ApodDetailScreen(
                            date = date,
                            repository = spaceRepository,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
                composable(
                    route = "celestial_detail/{bodyId}",
                    arguments = listOf(navArgument("bodyId") { type = NavType.StringType }),
                    deepLinks = listOf(
                        navDeepLink { uriPattern = "asteria://planet/{bodyId}" },
                        navDeepLink { uriPattern = "asteria://body/{bodyId}" }
                    )
                ) { backStackEntry ->
                    val bodyId = backStackEntry.arguments?.getString("bodyId") ?: return@composable
                    solarSystemRepository?.let { repo ->
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            CelestialBodyDetailScreen(
                                bodyId = bodyId,
                                repository = repo,
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                    }
                }
                composable("news") {
                    spaceNewsRepository?.let { repo ->
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            SpaceNewsScreen(
                                repository = repo,
                                onBackClick = { navController.popBackStack() },
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onArticleClick = { cacheKey ->
                                    navController.navigate("news_detail/${Uri.encode(cacheKey)}")
                                }
                            )
                        }
                    }
                }
                composable(
                    route = "news_detail/{cacheKey}",
                    arguments = listOf(navArgument("cacheKey") { type = NavType.StringType })
                ) { backStackEntry ->
                    val rawKey = backStackEntry.arguments?.getString("cacheKey") ?: return@composable
                    val cacheKey = Uri.decode(rawKey)
                    spaceNewsRepository?.let { repo ->
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            NewsDetailScreen(
                                cacheKey = cacheKey,
                                repository = repo,
                                onBackClick = { navController.popBackStack() },
                                onLaunchClick = { launchId ->
                                    navController.navigate("launch_detail/$launchId")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
