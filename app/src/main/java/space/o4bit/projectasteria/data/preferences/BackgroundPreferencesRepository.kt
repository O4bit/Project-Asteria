package space.o4bit.projectasteria.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import space.o4bit.projectasteria.ui.components.RandomInterval

val Context.backgroundDataStore: DataStore<Preferences> by preferencesDataStore(name = "background_preferences")

class BackgroundPreferencesRepository(private val context: Context) {
    companion object {
        private val BACKGROUND_TYPE_KEY = stringPreferencesKey("background_type")
        private val ENABLE_PARALLAX_KEY = booleanPreferencesKey("enable_parallax")
        private val SEASONAL_THEMES_KEY = booleanPreferencesKey("seasonal_themes")
        private val RANDOM_INTERVAL_KEY = stringPreferencesKey("random_interval")
        private val HYPERDRIVE_THRESHOLD_MINUTES_KEY = stringPreferencesKey("hyperdrive_threshold_minutes")
        private val ISS_WIDGET_UPDATE_INTERVAL_HOURS_KEY = intPreferencesKey("iss_widget_update_interval_hours")
        private val PINNED_LAUNCH_IDS_KEY = stringSetPreferencesKey("pinned_launch_ids")
        private val ORDERED_PINNED_LAUNCH_IDS_KEY = stringPreferencesKey("ordered_pinned_launch_ids")
        private val AUTO_REMOVE_PINNED_LAUNCHES_KEY = booleanPreferencesKey("auto_remove_pinned_launches")
        private val NEVER_ASK_REMOVE_PINNED_KEY = booleanPreferencesKey("never_ask_remove_pinned")
        private val SHOW_SPACE_NEWS_ON_HOME_KEY = booleanPreferencesKey("show_space_news_on_home")
        const val DEFAULT_BACKGROUND_TYPE = "SPACE"
        const val DEFAULT_ENABLE_PARALLAX = true
        const val DEFAULT_SEASONAL_THEMES = true
        const val DEFAULT_HYPERDRIVE_THRESHOLD_MINUTES = 1
        const val DEFAULT_ISS_WIDGET_UPDATE_INTERVAL_HOURS = 1
        const val DEFAULT_SHOW_SPACE_NEWS_ON_HOME = true
    }

    val backgroundType: Flow<String> = context.backgroundDataStore.data.map { preferences ->
        preferences[BACKGROUND_TYPE_KEY] ?: DEFAULT_BACKGROUND_TYPE
    }

    val enableParallax: Flow<Boolean> = context.backgroundDataStore.data.map { preferences ->
        preferences[ENABLE_PARALLAX_KEY] ?: DEFAULT_ENABLE_PARALLAX
    }

    val seasonalThemes: Flow<Boolean> = context.backgroundDataStore.data.map { preferences ->
        preferences[SEASONAL_THEMES_KEY] ?: DEFAULT_SEASONAL_THEMES
    }

    val randomInterval: Flow<RandomInterval> = context.backgroundDataStore.data.map { preferences ->
        RandomInterval.fromString(preferences[RANDOM_INTERVAL_KEY])
    }

    val hyperdriveThresholdMinutes: Flow<Int> = context.backgroundDataStore.data.map { preferences ->
        preferences[HYPERDRIVE_THRESHOLD_MINUTES_KEY]?.toIntOrNull() ?: DEFAULT_HYPERDRIVE_THRESHOLD_MINUTES
    }

    val issWidgetUpdateIntervalHours: Flow<Int> = context.backgroundDataStore.data.map { preferences ->
        preferences[ISS_WIDGET_UPDATE_INTERVAL_HOURS_KEY] ?: DEFAULT_ISS_WIDGET_UPDATE_INTERVAL_HOURS
    }

    val pinnedLaunchIds: Flow<Set<String>> = context.backgroundDataStore.data.map { preferences ->
        preferences[PINNED_LAUNCH_IDS_KEY] ?: emptySet()
    }

    val orderedPinnedLaunchIds: Flow<List<String>> = context.backgroundDataStore.data.map { preferences ->
        val setIds = preferences[PINNED_LAUNCH_IDS_KEY] ?: emptySet()
        val orderedRaw = preferences[ORDERED_PINNED_LAUNCH_IDS_KEY]
        if (!orderedRaw.isNullOrBlank()) {
            val ordered = orderedRaw.split(",").filter { it.isNotBlank() && setIds.contains(it) }
            val missing = setIds.filter { !ordered.contains(it) }
            ordered + missing
        } else {
            setIds.toList()
        }
    }

    val autoRemovePinnedLaunches: Flow<Boolean> = context.backgroundDataStore.data.map { preferences ->
        preferences[AUTO_REMOVE_PINNED_LAUNCHES_KEY] ?: false
    }

    val neverAskRemovePinned: Flow<Boolean> = context.backgroundDataStore.data.map { preferences ->
        preferences[NEVER_ASK_REMOVE_PINNED_KEY] ?: false
    }

    val showSpaceNewsOnHome: Flow<Boolean> = context.backgroundDataStore.data.map { preferences ->
        preferences[SHOW_SPACE_NEWS_ON_HOME_KEY] ?: DEFAULT_SHOW_SPACE_NEWS_ON_HOME
    }

    suspend fun updateBackgroundType(type: String) {
        context.backgroundDataStore.edit { preferences ->
            preferences[BACKGROUND_TYPE_KEY] = type
        }
    }

    suspend fun updateEnableParallax(enabled: Boolean) {
        context.backgroundDataStore.edit { preferences ->
            preferences[ENABLE_PARALLAX_KEY] = enabled
        }
    }

    suspend fun updateSeasonalThemes(enabled: Boolean) {
        context.backgroundDataStore.edit { preferences ->
            preferences[SEASONAL_THEMES_KEY] = enabled
        }
    }

    suspend fun updateRandomInterval(interval: RandomInterval) {
        context.backgroundDataStore.edit { preferences ->
            preferences[RANDOM_INTERVAL_KEY] = interval.name
        }
    }

    suspend fun updateHyperdriveThresholdMinutes(minutes: Int) {
        context.backgroundDataStore.edit { preferences ->
            preferences[HYPERDRIVE_THRESHOLD_MINUTES_KEY] = minutes.toString()
        }
    }

    suspend fun updateIssWidgetUpdateIntervalHours(hours: Int) {
        context.backgroundDataStore.edit { preferences ->
            preferences[ISS_WIDGET_UPDATE_INTERVAL_HOURS_KEY] = hours
        }
    }

    private fun extractOrderedList(preferences: Preferences): MutableList<String> {
        val setIds = preferences[PINNED_LAUNCH_IDS_KEY] ?: emptySet()
        val orderedRaw = preferences[ORDERED_PINNED_LAUNCH_IDS_KEY]
        val list = if (!orderedRaw.isNullOrBlank()) {
            val ordered = orderedRaw.split(",").filter { it.isNotBlank() && setIds.contains(it) }
            val missing = setIds.filter { !ordered.contains(it) }
            (ordered + missing).toMutableList()
        } else {
            setIds.toMutableList()
        }
        return list
    }

    suspend fun togglePinLaunch(launchId: String) {
        context.backgroundDataStore.edit { preferences ->
            val currentList = extractOrderedList(preferences)
            if (currentList.contains(launchId)) {
                currentList.remove(launchId)
            } else {
                currentList.add(launchId)
            }
            preferences[PINNED_LAUNCH_IDS_KEY] = currentList.toSet()
            preferences[ORDERED_PINNED_LAUNCH_IDS_KEY] = currentList.joinToString(",")
        }
    }

    suspend fun removePinnedLaunch(launchId: String) {
        context.backgroundDataStore.edit { preferences ->
            val currentList = extractOrderedList(preferences)
            currentList.remove(launchId)
            preferences[PINNED_LAUNCH_IDS_KEY] = currentList.toSet()
            preferences[ORDERED_PINNED_LAUNCH_IDS_KEY] = currentList.joinToString(",")
        }
    }

    suspend fun unpinLaunch(launchId: String) {
        removePinnedLaunch(launchId)
    }

    suspend fun movePinnedLaunch(launchId: String, direction: Int) {
        context.backgroundDataStore.edit { preferences ->
            val currentList = extractOrderedList(preferences)
            val index = currentList.indexOf(launchId)
            if (index != -1) {
                val targetIndex = (index + direction).coerceIn(0, currentList.lastIndex)
                if (targetIndex != index) {
                    val item = currentList.removeAt(index)
                    currentList.add(targetIndex, item)
                    preferences[ORDERED_PINNED_LAUNCH_IDS_KEY] = currentList.joinToString(",")
                }
            }
        }
    }

    suspend fun setPinnedLaunches(launchIds: List<String>) {
        context.backgroundDataStore.edit { preferences ->
            val distinct = launchIds.distinct()
            preferences[PINNED_LAUNCH_IDS_KEY] = distinct.toSet()
            preferences[ORDERED_PINNED_LAUNCH_IDS_KEY] = distinct.joinToString(",")
        }
    }

    suspend fun clearPinnedLaunches() {
        context.backgroundDataStore.edit { preferences ->
            preferences[PINNED_LAUNCH_IDS_KEY] = emptySet()
            preferences[ORDERED_PINNED_LAUNCH_IDS_KEY] = ""
        }
    }

    suspend fun updateAutoRemovePinnedLaunches(autoRemove: Boolean) {
        context.backgroundDataStore.edit { preferences ->
            preferences[AUTO_REMOVE_PINNED_LAUNCHES_KEY] = autoRemove
        }
    }

    suspend fun updateNeverAskRemovePinned(neverAsk: Boolean) {
        context.backgroundDataStore.edit { preferences ->
            preferences[NEVER_ASK_REMOVE_PINNED_KEY] = neverAsk
        }
    }

    suspend fun updateShowSpaceNewsOnHome(show: Boolean) {
        context.backgroundDataStore.edit { preferences ->
            preferences[SHOW_SPACE_NEWS_ON_HOME_KEY] = show
        }
    }
}