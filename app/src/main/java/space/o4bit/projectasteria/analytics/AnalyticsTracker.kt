package space.o4bit.projectasteria.analytics

import androidx.compose.runtime.staticCompositionLocalOf

interface AnalyticsTracker {
    val isAvailable: Boolean
    val isCollectionEnabled: Boolean
    fun logScreenView(screenName: String, screenClass: String = screenName)
    fun logEvent(name: String, params: Map<String, Any> = emptyMap())
    fun setUserProperty(name: String, value: String?)
    fun recordNonFatal(throwable: Throwable, context: String? = null)
    fun setCollectionEnabled(enabled: Boolean)
}

object NoOpAnalyticsTracker : AnalyticsTracker {
    override val isAvailable: Boolean = false
    override val isCollectionEnabled: Boolean = false
    override fun logScreenView(screenName: String, screenClass: String) = Unit
    override fun logEvent(name: String, params: Map<String, Any>) = Unit
    override fun setUserProperty(name: String, value: String?) = Unit
    override fun recordNonFatal(throwable: Throwable, context: String?) = Unit
    override fun setCollectionEnabled(enabled: Boolean) = Unit
}

val LocalAnalyticsTracker = staticCompositionLocalOf<AnalyticsTracker> { NoOpAnalyticsTracker }

object AnalyticsScreens {
    const val TAB_APOD = "tab_apod"
    const val TAB_PLANETS = "tab_planets"
    const val TAB_ISS = "tab_iss"
    const val TAB_LAUNCHES = "tab_launches"
    const val TAB_ASTEROIDS = "tab_asteroids"
    const val SETTINGS = "settings"
    const val SETTINGS_APPEARANCE = "settings_appearance"
    const val SETTINGS_GENERAL = "settings_general"
    const val SETTINGS_ABOUT = "settings_about"
    const val HISTORY = "history"
    const val FAVORITES = "favorites"
    const val FULLSCREEN_APOD = "fullscreen_apod"
    const val APOD_EXPLANATION = "apod_explanation"
    const val APOD_DETAIL = "apod_detail"
    const val LAUNCH_DETAIL = "launch_detail"
    const val CELESTIAL_DETAIL = "celestial_detail"
    const val SPACE_NEWS = "space_news"
    const val NEWS_DETAIL = "news_detail"
    const val OSS_LICENSES = "oss_licenses"
    const val WIDGET_LAUNCH_CONFIG = "widget_launch_config"
    const val WIDGET_SATELLITE_CONFIG = "widget_satellite_config"
}

object AnalyticsEvents {
    const val TAB_SELECTED = "tab_selected"
    const val APOD_FAVORITE_TOGGLED = "apod_favorite_toggled"
    const val APOD_FULLSCREEN_OPENED = "apod_fullscreen_opened"
    const val APOD_EXPLANATION_OPENED = "apod_explanation_opened"
    const val APOD_RETRY_CLICKED = "apod_retry_clicked"
    const val APOD_OFFLINE_DIALOG_OPENED = "apod_offline_dialog_opened"
    const val LAUNCH_OPENED = "launch_opened"
    const val LAUNCH_UNPINNED = "launch_unpinned"
    const val CELESTIAL_BODY_OPENED = "celestial_body_opened"
    const val NEWS_ARTICLE_OPENED = "news_article_opened"
    const val NEWS_FULL_ARTICLE_OPENED = "news_full_article_opened"
    const val NEWS_BOOKMARKED = "news_bookmarked"
    const val NEWS_CATEGORY_CHANGED = "news_category_changed"
    const val NEWS_SOURCE_FILTERED = "news_source_filtered"
    const val NEWS_RELATED_LAUNCH_OPENED = "news_related_launch_opened"
    const val HOME_SPACE_NEWS_TOGGLED = "home_space_news_toggled"
    const val SATELLITE_SELECTED = "satellite_selected"
    const val SATELLITE_TRACKED = "satellite_tracked"
    const val SATELLITE_VIEW_MODE_CHANGED = "satellite_view_mode_changed"
    const val BACKGROUND_CHANGED = "background_changed"
    const val PARALLAX_TOGGLED = "parallax_toggled"
    const val SEASONAL_THEMES_TOGGLED = "seasonal_themes_toggled"
    const val THEME_CHANGED = "theme_changed"
    const val APPEARANCE_RESET = "appearance_reset"
    const val DIAGNOSTIC_LOGS_SHARED = "diagnostic_logs_shared"
    const val EXTERNAL_LINK_OPENED = "external_link_opened"
    const val DEBUG_MENU_UNLOCKED = "debug_menu_unlocked"
    const val WIDGET_CONFIGURED = "widget_configured"
}

object AnalyticsParams {
    const val TAB_NAME = "tab_name"
    const val IS_FAVORITE = "is_favorite"
    const val DATE = "date"
    const val SOURCE = "source"
    const val LAUNCH_ID = "launch_id"
    const val BODY_ID = "body_id"
    const val NEWS_SITE = "news_site"
    const val CONTENT_TYPE = "content_type"
    const val ARTICLE_ID = "article_id"
    const val IS_BOOKMARKED = "is_bookmarked"
    const val NORAD_ID = "norad_id"
    const val SATELLITE_NAME = "satellite_name"
    const val SATELLITE_CATEGORY = "satellite_category"
    const val BACKGROUND_TYPE = "background_type"
    const val ENABLED = "enabled"
    const val MODE = "mode"
    const val ENTRY_COUNT = "entry_count"
    const val TARGET = "target"
    const val WIDGET_TYPE = "widget_type"
}

object AnalyticsUserProperties {
    const val BACKGROUND_TYPE = "background_type"
    const val PARALLAX_ENABLED = "parallax_enabled"
    const val SEASONAL_THEMES = "seasonal_themes"
}

object AnalyticsSanitizer {
    private val INVALID_NAME_CHARS = Regex("[^a-z0-9_]")

    fun sanitizeName(raw: String): String {
        val cleaned = raw.lowercase()
            .replace(INVALID_NAME_CHARS, "_")
            .trim('_')
        if (cleaned.isEmpty()) return "event"
        val prefixed = if (cleaned.first().isLetter()) cleaned else "e_$cleaned"
        return prefixed.take(40)
    }

    fun sanitizeParamValue(raw: String): String = raw.take(100)

    fun sanitizeUserPropertyValue(raw: String): String = raw.take(36)
}

object AnalyticsRouteMapper {
    fun screenForRoute(
        route: String?,
        favorites: Boolean,
        activeTabScreen: String
    ): String? {
        if (route.isNullOrBlank()) return null
        return when {
            route == "main" -> activeTabScreen
            route == "settings" -> AnalyticsScreens.SETTINGS
            route.startsWith("history") -> if (favorites) AnalyticsScreens.FAVORITES else AnalyticsScreens.HISTORY
            route.startsWith("fullscreen") -> AnalyticsScreens.FULLSCREEN_APOD
            route.startsWith("explanation") -> AnalyticsScreens.APOD_EXPLANATION
            route.startsWith("apod_detail") -> AnalyticsScreens.APOD_DETAIL
            route.startsWith("launch_detail") -> AnalyticsScreens.LAUNCH_DETAIL
            route.startsWith("celestial_detail") -> AnalyticsScreens.CELESTIAL_DETAIL
            route == "news" -> AnalyticsScreens.SPACE_NEWS
            route.startsWith("news_detail") -> AnalyticsScreens.NEWS_DETAIL
            route == "licenses" -> AnalyticsScreens.OSS_LICENSES
            else -> null
        }
    }
}
