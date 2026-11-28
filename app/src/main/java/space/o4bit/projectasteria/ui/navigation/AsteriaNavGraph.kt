package space.o4bit.projectasteria.ui.navigation
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import android.net.Uri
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
import space.o4bit.projectasteria.ui.components.NewsDetailScreen
import space.o4bit.projectasteria.ui.components.OssLicensesScreen
import space.o4bit.projectasteria.ui.components.SettingsScreen
import space.o4bit.projectasteria.ui.components.SpaceNewsScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
private const val SLIDE_MS = 350
private const val FADE_MS  = 300
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AsteriaNavGraph(
    navController: NavHostController,
    spaceRepository: SpaceRepository,
    solarSystemRepository: SolarSystemRepository? = null,
    spaceNewsRepository: SpaceNewsRepository? = null,
    currentApodPicture: () -> EnhancedAstronomyPicture?,
    onRequestNotificationPermission: () -> Unit = {},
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
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(
                navController = navController,
                startDestination = "main",
                enterTransition = {
                    fadeIn(tween(fadeMs)) +
                        slideInHorizontally(tween(slideMs)) { (it * 0.1f).toInt() }
                },
                exitTransition = {
                    fadeOut(tween(fadeMs)) +
                        slideOutHorizontally(tween(slideMs)) { -(it * 0.1f).toInt() }
                },
                popEnterTransition = {
                    fadeIn(tween(fadeMs)) +
                        slideInHorizontally(tween(slideMs)) { -(it * 0.1f).toInt() }
                },
                popExitTransition = {
                    fadeOut(tween(fadeMs)) +
                        slideOutHorizontally(tween(slideMs)) { (it * 0.1f).toInt() }
                }
            ) {
                composable("main") {
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        mainContent()
                    }
                }
                composable("settings") {
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        SettingsScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onShowLicenses = { navController.navigate("licenses") },
                            onRequestNotificationPermission = onRequestNotificationPermission
                        )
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
                        fadeIn(tween(FADE_MS)) +
                            slideInVertically(tween(SLIDE_MS)) { (it * 0.25f).toInt() }
                    },
                    exitTransition = { fadeOut(tween(FADE_MS)) },
                    popExitTransition = {
                        fadeOut(tween(FADE_MS)) +
                            slideOutVertically(tween(SLIDE_MS)) { (it * 0.25f).toInt() }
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
                        fadeIn(tween(FADE_MS)) +
                            slideInVertically(tween(SLIDE_MS)) { (it * 0.25f).toInt() }
                    },
                    exitTransition = { fadeOut(tween(FADE_MS)) },
                    popExitTransition = {
                        fadeOut(tween(FADE_MS)) +
                            slideOutVertically(tween(SLIDE_MS)) { (it * 0.25f).toInt() }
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