package space.o4bit.projectasteria.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "theme_preferences")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class ColorStyle { DEFAULT, MATERIAL_YOU, MONOCHROME }

internal const val MIN_UI_SCALE_PERCENT = 75
internal const val MAX_UI_SCALE_PERCENT = 125
internal const val DEFAULT_UI_SCALE_PERCENT = 100
internal const val UI_SCALE_STEP_PERCENT = 5

internal data class ThemePreferences(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val colorStyle: ColorStyle = ColorStyle.MATERIAL_YOU,
    val pureBlack: Boolean = false,
    val frostedSurfaces: Boolean = true,
    val outlines: Boolean = true,
    val colorAccents: Boolean = true,
    val showSeasonalGreeting: Boolean = true,
    val uiScalePercent: Int = DEFAULT_UI_SCALE_PERCENT
)

internal class ThemePreferencesRepository(context: Context) {
    private val store = context.applicationContext.themeDataStore

    companion object {
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        private val FOLLOW_SYSTEM_KEY = booleanPreferencesKey("follow_system")
        private val DYNAMIC_COLOR_KEY = booleanPreferencesKey("dynamic_color")
        private val MONOCHROME_KEY = booleanPreferencesKey("monochrome")
        private val PURE_BLACK_KEY = booleanPreferencesKey("pure_black")
        private val FROSTED_SURFACES_KEY = booleanPreferencesKey("frosted_surfaces")
        private val OUTLINES_KEY = booleanPreferencesKey("outlines")
        private val COLOR_ACCENTS_KEY = booleanPreferencesKey("color_accents")
        private val SHOW_SEASONAL_GREETING_KEY = booleanPreferencesKey("show_seasonal_greeting")
        private val UI_SCALE_PERCENT_KEY = intPreferencesKey("ui_scale_percent")
    }

    val values = store.data.map { preferences ->
        val mode = when {
            preferences[FOLLOW_SYSTEM_KEY] != false -> ThemeMode.SYSTEM
            preferences[DARK_MODE_KEY] != true -> ThemeMode.LIGHT
            else -> ThemeMode.DARK
        }
        val colorStyle = when {
            preferences[MONOCHROME_KEY] == true -> ColorStyle.MONOCHROME
            preferences[DYNAMIC_COLOR_KEY] != false -> ColorStyle.MATERIAL_YOU
            else -> ColorStyle.DEFAULT
        }
        ThemePreferences(
            mode = mode,
            colorStyle = colorStyle,
            pureBlack = mode != ThemeMode.LIGHT && preferences[PURE_BLACK_KEY] == true,
            frostedSurfaces = preferences[FROSTED_SURFACES_KEY] ?: true,
            outlines = preferences[OUTLINES_KEY] ?: true,
            colorAccents = preferences[COLOR_ACCENTS_KEY] ?: true,
            showSeasonalGreeting = preferences[SHOW_SEASONAL_GREETING_KEY] ?: true,
            uiScalePercent = (preferences[UI_SCALE_PERCENT_KEY] ?: DEFAULT_UI_SCALE_PERCENT).supportedUiScale()
        )
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        store.edit {
            it[FOLLOW_SYSTEM_KEY] = mode == ThemeMode.SYSTEM
            it[DARK_MODE_KEY] = mode == ThemeMode.DARK
            if (mode == ThemeMode.LIGHT) it.remove(PURE_BLACK_KEY)
        }
    }

    suspend fun updatePureBlack(enabled: Boolean) {
        store.edit { it[PURE_BLACK_KEY] = enabled }
    }

    suspend fun updateColorStyle(style: ColorStyle) {
        store.edit {
            it[DYNAMIC_COLOR_KEY] = style == ColorStyle.MATERIAL_YOU
            it[MONOCHROME_KEY] = style == ColorStyle.MONOCHROME
        }
    }

    suspend fun updateFrostedSurfaces(enabled: Boolean) {
        store.edit { it[FROSTED_SURFACES_KEY] = enabled }
    }

    suspend fun updateOutlines(enabled: Boolean) {
        store.edit { it[OUTLINES_KEY] = enabled }
    }

    suspend fun updateColorAccents(enabled: Boolean) {
        store.edit { it[COLOR_ACCENTS_KEY] = enabled }
    }

    suspend fun updateShowSeasonalGreeting(enabled: Boolean) {
        store.edit { it[SHOW_SEASONAL_GREETING_KEY] = enabled }
    }

    suspend fun updateUiScalePercent(percent: Int) {
        store.edit { it[UI_SCALE_PERCENT_KEY] = percent.supportedUiScale() }
    }

    suspend fun reset() {
        store.edit {
            it.remove(FOLLOW_SYSTEM_KEY)
            it.remove(DARK_MODE_KEY)
            it.remove(PURE_BLACK_KEY)
            it.remove(DYNAMIC_COLOR_KEY)
            it.remove(MONOCHROME_KEY)
            it.remove(FROSTED_SURFACES_KEY)
            it.remove(OUTLINES_KEY)
            it.remove(COLOR_ACCENTS_KEY)
            it.remove(SHOW_SEASONAL_GREETING_KEY)
            it.remove(UI_SCALE_PERCENT_KEY)
        }
    }
}

private fun Int.supportedUiScale(): Int {
    val clamped = coerceIn(MIN_UI_SCALE_PERCENT, MAX_UI_SCALE_PERCENT)
    return (clamped + UI_SCALE_STEP_PERCENT / 2) / UI_SCALE_STEP_PERCENT * UI_SCALE_STEP_PERCENT
}
