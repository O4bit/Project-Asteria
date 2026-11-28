package space.o4bit.projectasteria.analytics

import android.content.Context

object PlatformAnalyticsFactory {
    fun create(context: Context): AnalyticsTracker = NoOpAnalyticsTracker
}
