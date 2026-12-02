package space.o4bit.projectasteria.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "theme_preferences")

enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }

internal data class ThemePreferences(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val frostedSurfaces: Boolean = true
)

internal class ThemePreferencesRepository(context: Context) {
    private val store = context.applicationContext.themeDataStore

    companion object {
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        private val FOLLOW_SYSTEM_KEY = booleanPreferencesKey("follow_system")
        private val DYNAMIC_COLOR_KEY = booleanPreferencesKey("dynamic_color")
        private val PURE_BLACK_KEY = booleanPreferencesKey("pure_black")
        private val FROSTED_SURFACES_KEY = booleanPreferencesKey("frosted_surfaces")
    }

    val values = store.data.map { preferences ->
        val mode = when {
            preferences[FOLLOW_SYSTEM_KEY] != false -> ThemeMode.SYSTEM
            preferences[DARK_MODE_KEY] != true -> ThemeMode.LIGHT
            preferences[PURE_BLACK_KEY] == true -> ThemeMode.AMOLED
            else -> ThemeMode.DARK
        }
        ThemePreferences(
            mode = mode,
            dynamicColor = preferences[DYNAMIC_COLOR_KEY] ?: true,
            frostedSurfaces = preferences[FROSTED_SURFACES_KEY] ?: true
        )
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        store.edit {
            it[FOLLOW_SYSTEM_KEY] = mode == ThemeMode.SYSTEM
            it[DARK_MODE_KEY] = mode == ThemeMode.DARK || mode == ThemeMode.AMOLED
            it[PURE_BLACK_KEY] = mode == ThemeMode.AMOLED
        }
    }

    suspend fun updateDynamicColor(enabled: Boolean) {
        store.edit { it[DYNAMIC_COLOR_KEY] = enabled }
    }

    suspend fun updateFrostedSurfaces(enabled: Boolean) {
        store.edit { it[FROSTED_SURFACES_KEY] = enabled }
    }

    suspend fun reset() {
        store.edit {
            it.remove(FOLLOW_SYSTEM_KEY)
            it.remove(DARK_MODE_KEY)
            it.remove(PURE_BLACK_KEY)
            it.remove(DYNAMIC_COLOR_KEY)
            it.remove(FROSTED_SURFACES_KEY)
        }
    }
}
