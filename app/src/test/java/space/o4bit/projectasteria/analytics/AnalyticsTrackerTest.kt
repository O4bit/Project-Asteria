package space.o4bit.projectasteria.analytics

import android.content.Context
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import space.o4bit.projectasteria.BuildConfig

class AnalyticsTrackerTest {

    @Test
    fun routeMapper_mapsAllKnownRoutes() {
        assertEquals(
            AnalyticsScreens.TAB_ISS,
            AnalyticsRouteMapper.screenForRoute("main", false, AnalyticsScreens.TAB_ISS)
        )
        assertEquals(
            AnalyticsScreens.SETTINGS,
            AnalyticsRouteMapper.screenForRoute("settings", false, AnalyticsScreens.TAB_APOD)
        )
        assertEquals(
            AnalyticsScreens.HISTORY,
            AnalyticsRouteMapper.screenForRoute("history?favorites={favorites}", false, AnalyticsScreens.TAB_APOD)
        )
        assertEquals(
            AnalyticsScreens.FAVORITES,
            AnalyticsRouteMapper.screenForRoute("history?favorites={favorites}", true, AnalyticsScreens.TAB_APOD)
        )
        assertEquals(
            AnalyticsScreens.FULLSCREEN_APOD,
            AnalyticsRouteMapper.screenForRoute("fullscreen?date={date}", false, AnalyticsScreens.TAB_APOD)
        )
        assertEquals(
            AnalyticsScreens.APOD_EXPLANATION,
            AnalyticsRouteMapper.screenForRoute("explanation/{date}", false, AnalyticsScreens.TAB_APOD)
        )
        assertEquals(
            AnalyticsScreens.APOD_DETAIL,
            AnalyticsRouteMapper.screenForRoute("apod_detail/{date}", false, AnalyticsScreens.TAB_APOD)
        )
        assertEquals(
            AnalyticsScreens.LAUNCH_DETAIL,
            AnalyticsRouteMapper.screenForRoute("launch_detail/{launchId}", false, AnalyticsScreens.TAB_APOD)
        )
        assertEquals(
            AnalyticsScreens.CELESTIAL_DETAIL,
            AnalyticsRouteMapper.screenForRoute("celestial_detail/{bodyId}", false, AnalyticsScreens.TAB_APOD)
        )
        assertEquals(
            AnalyticsScreens.SPACE_NEWS,
            AnalyticsRouteMapper.screenForRoute("news", false, AnalyticsScreens.TAB_APOD)
        )
        assertEquals(
            AnalyticsScreens.NEWS_DETAIL,
            AnalyticsRouteMapper.screenForRoute("news_detail/{cacheKey}", false, AnalyticsScreens.TAB_APOD)
        )
        assertEquals(
            AnalyticsScreens.OSS_LICENSES,
            AnalyticsRouteMapper.screenForRoute("licenses", false, AnalyticsScreens.TAB_APOD)
        )
        assertNull(AnalyticsRouteMapper.screenForRoute(null, false, AnalyticsScreens.TAB_APOD))
        assertNull(AnalyticsRouteMapper.screenForRoute("unknown_route", false, AnalyticsScreens.TAB_APOD))
    }

    @Test
    fun sanitizer_enforcesFirebaseLimitsAndCharacters() {
        assertEquals("tab_selected", AnalyticsSanitizer.sanitizeName("Tab-Selected!"))
        assertEquals("e_123_event", AnalyticsSanitizer.sanitizeName("123 event"))
        assertEquals("event", AnalyticsSanitizer.sanitizeName("!!!"))
        assertEquals(40, AnalyticsSanitizer.sanitizeName("a".repeat(60)).length)
        assertEquals(100, AnalyticsSanitizer.sanitizeParamValue("b".repeat(150)).length)
        assertEquals(36, AnalyticsSanitizer.sanitizeUserPropertyValue("c".repeat(50)).length)
    }

    @Test
    fun platformAnalyticsFactory_matchesFlavorBuildConfig() {
        val context = mockk<Context>(relaxed = true)
        every { context.applicationContext } returns context

        val tracker = PlatformAnalyticsFactory.create(context)

        assertEquals(BuildConfig.ANALYTICS_ENABLED, tracker.isAvailable)
        tracker.logScreenView(AnalyticsScreens.TAB_APOD)
        tracker.logEvent(AnalyticsEvents.TAB_SELECTED, mapOf(AnalyticsParams.TAB_NAME to "apod"))
        tracker.setUserProperty(AnalyticsUserProperties.BACKGROUND_TYPE, "SPACE")
        tracker.recordNonFatal(IllegalStateException("test"), "unit_test")
    }
}
