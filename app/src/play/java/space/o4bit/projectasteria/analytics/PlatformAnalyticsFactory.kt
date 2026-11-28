package space.o4bit.projectasteria.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

object PlatformAnalyticsFactory {
    fun create(context: Context): AnalyticsTracker = FirebaseAnalyticsTracker(context.applicationContext)
}

private class FirebaseAnalyticsTracker(
    private val appContext: Context
) : AnalyticsTracker {
    companion object {
        private const val PREFS_NAME = "play_analytics_prefs"
        private const val KEY_COLLECTION_ENABLED = "analytics_collection_enabled"
    }

    private val prefs by lazy {
        runCatching { appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }.getOrNull()
    }

    override val isAvailable: Boolean = true

    override val isCollectionEnabled: Boolean
        get() = prefs?.getBoolean(KEY_COLLECTION_ENABLED, true) ?: true

    init {
        applyCollectionSetting(isCollectionEnabled)
    }

    private fun isFirebaseReady(): Boolean =
        runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)

    private fun analyticsOrNull(): FirebaseAnalytics? {
        if (!isFirebaseReady()) return null
        return runCatching { FirebaseAnalytics.getInstance(appContext) }.getOrNull()
    }

    private fun crashlyticsOrNull(): FirebaseCrashlytics? {
        if (!isFirebaseReady()) return null
        return runCatching { FirebaseCrashlytics.getInstance() }.getOrNull()
    }

    private fun applyCollectionSetting(enabled: Boolean) {
        analyticsOrNull()?.setAnalyticsCollectionEnabled(enabled)
        crashlyticsOrNull()?.setCrashlyticsCollectionEnabled(enabled)
    }

    override fun logScreenView(screenName: String, screenClass: String) {
        if (!isCollectionEnabled) return
        val safeName = AnalyticsSanitizer.sanitizeParamValue(screenName)
        val safeClass = AnalyticsSanitizer.sanitizeParamValue(screenClass)
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, safeName)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, safeClass)
        }
        analyticsOrNull()?.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
        crashlyticsOrNull()?.log("screen:$safeName")
    }

    override fun logEvent(name: String, params: Map<String, Any>) {
        if (!isCollectionEnabled) return
        val safeName = AnalyticsSanitizer.sanitizeName(name)
        val bundle = Bundle().apply {
            params.forEach { (key, value) ->
                val safeKey = AnalyticsSanitizer.sanitizeName(key)
                when (value) {
                    is String -> putString(safeKey, AnalyticsSanitizer.sanitizeParamValue(value))
                    is Int -> putLong(safeKey, value.toLong())
                    is Long -> putLong(safeKey, value)
                    is Double -> putDouble(safeKey, value)
                    is Float -> putDouble(safeKey, value.toDouble())
                    is Boolean -> putLong(safeKey, if (value) 1L else 0L)
                    else -> putString(safeKey, AnalyticsSanitizer.sanitizeParamValue(value.toString()))
                }
            }
        }
        analyticsOrNull()?.logEvent(safeName, bundle)
        crashlyticsOrNull()?.log("event:$safeName")
    }

    override fun setUserProperty(name: String, value: String?) {
        if (!isCollectionEnabled) return
        val safeName = AnalyticsSanitizer.sanitizeName(name)
        val safeValue = value?.let { AnalyticsSanitizer.sanitizeUserPropertyValue(it) }
        analyticsOrNull()?.setUserProperty(safeName, safeValue)
        crashlyticsOrNull()?.setCustomKey(safeName, safeValue ?: "")
    }

    override fun recordNonFatal(throwable: Throwable, context: String?) {
        if (!isCollectionEnabled) return
        val crashlytics = crashlyticsOrNull() ?: return
        if (!context.isNullOrBlank()) {
            crashlytics.log(AnalyticsSanitizer.sanitizeParamValue(context))
        }
        crashlytics.recordException(throwable)
    }

    override fun setCollectionEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_COLLECTION_ENABLED, enabled)?.apply()
        applyCollectionSetting(enabled)
    }
}
