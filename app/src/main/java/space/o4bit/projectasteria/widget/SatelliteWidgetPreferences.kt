package space.o4bit.projectasteria.widget

import android.content.Context

object SatelliteWidgetPreferences {
    private const val PREFS_NAME = "satellite_widget_prefs"
    private const val KEY_NORAD_PREFIX = "widget_norad_"
    const val DEFAULT_NORAD_ID = 25544

    fun getSatelliteNoradId(context: Context, appWidgetId: Int): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt("$KEY_NORAD_PREFIX$appWidgetId", DEFAULT_NORAD_ID)
    }

    fun setSatelliteNoradId(context: Context, appWidgetId: Int, noradId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt("$KEY_NORAD_PREFIX$appWidgetId", noradId).apply()
    }

    fun removeWidgetConfig(context: Context, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("$KEY_NORAD_PREFIX$appWidgetId").apply()
    }
}
