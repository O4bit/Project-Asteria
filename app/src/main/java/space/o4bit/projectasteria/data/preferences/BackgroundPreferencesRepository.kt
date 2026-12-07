package space.o4bit.projectasteria.data.preferences

import android.content.Context
import androidx.datastore.core.DataMigration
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
import space.o4bit.projectasteria.ui.components.BackgroundType
import space.o4bit.projectasteria.ui.components.RandomInterval

private val BACKGROUND_TYPE_KEY = stringPreferencesKey("background_type")
private val MATRIX_UNLOCKED_KEY = booleanPreferencesKey("matrix_background_unlocked")
private val LAST_RANDOM_BACKGROUND_KEY = stringPreferencesKey("last_random_background")
private val retiredBackgroundNames = setOf("STARRY", "NEBULA_FLOW", "SIGNAL_RAIN")

private object BackgroundNameMigration : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        currentData[BACKGROUND_TYPE_KEY]?.let(retiredBackgroundNames::contains) == true

    override suspend fun migrate(currentData: Preferences): Preferences {
        val saved = currentData[BACKGROUND_TYPE_KEY] ?: return currentData
        return currentData.toMutablePreferences().apply {
            this[BACKGROUND_TYPE_KEY] = BackgroundType.fromName(saved).name
            if (saved == "SIGNAL_RAIN") this[MATRIX_UNLOCKED_KEY] = true
        }
    }

    override suspend fun cleanUp() = Unit
}

val Context.backgroundDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "background_preferences",
    produceMigrations = { listOf(BackgroundNameMigration) }
)

internal data class BackgroundShufflePreferences(
    val matrixUnlocked: Boolean,
    val previousLaunch: BackgroundType?
)

class BackgroundPreferencesRepository(private val context: Context) {
    companion object {
        private val ENABLE_PARALLAX_KEY = booleanPreferencesKey("enable_parallax")
        private val SEASONAL_THEMES_KEY = booleanPreferencesKey("seasonal_themes")
        private val RANDOM_INTERVAL_KEY = stringPreferencesKey("random_interval")
        private val HYPERDRIVE_ENABLED_KEY = booleanPreferencesKey("hyperdrive_enabled")
        private val ISS_WIDGET_UPDATE_INTERVAL_HOURS_KEY = intPreferencesKey("iss_widget_update_interval_hours")
        private val PINNED_LAUNCH_IDS_KEY = stringSetPreferencesKey("pinned_launch_ids")
        private val ORDERED_PINNED_LAUNCH_IDS_KEY = stringPreferencesKey("ordered_pinned_launch_ids")
        private val AUTO_REMOVE_PINNED_LAUNCHES_KEY = booleanPreferencesKey("auto_remove_pinned_launches")
        private val NEVER_ASK_REMOVE_PINNED_KEY = booleanPreferencesKey("never_ask_remove_pinned")
        private val SHOW_SPACE_NEWS_ON_HOME_KEY = booleanPreferencesKey("show_space_news_on_home")
        const val DEFAULT_BACKGROUND_TYPE = "CIRCLES"
        const val DEFAULT_ENABLE_PARALLAX = true
        const val DEFAULT_SEASONAL_THEMES = true
        const val DEFAULT_HYPERDRIVE_ENABLED = true
        const val DEFAULT_ISS_WIDGET_UPDATE_INTERVAL_HOURS = 1
        const val DEFAULT_SHOW_SPACE_NEWS_ON_HOME = true
    }

    val backgroundType: Flow<String> = context.backgroundDataStore.data.map { preferences ->
        preferences[BACKGROUND_TYPE_KEY] ?: DEFAULT_BACKGROUND_TYPE
    }

    val matrixBackgroundUnlocked: Flow<Boolean> = context.backgroundDataStore.data.map { preferences ->
        preferences[MATRIX_UNLOCKED_KEY] ?: false
    }

    internal val shufflePreferences: Flow<BackgroundShufflePreferences> = context.backgroundDataStore.data.map { preferences ->
        BackgroundShufflePreferences(
            matrixUnlocked = preferences[MATRIX_UNLOCKED_KEY] ?: false,
            previousLaunch = preferences[LAST_RANDOM_BACKGROUND_KEY]?.let { BackgroundType.fromName(it) }
        )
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

    val hyperdriveEnabled: Flow<Boolean> = context.backgroundDataStore.data.map { preferences ->
        preferences[HYPERDRIVE_ENABLED_KEY] ?: DEFAULT_HYPERDRIVE_ENABLED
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

    suspend fun unlockMatrixBackground() {
        context.backgroundDataStore.edit { preferences ->
            preferences[MATRIX_UNLOCKED_KEY] = true
            preferences[BACKGROUND_TYPE_KEY] = BackgroundType.MATRIX.name
        }
    }

    suspend fun forgetMatrixBackground() {
        context.backgroundDataStore.edit { preferences ->
            preferences.remove(MATRIX_UNLOCKED_KEY)
            if (preferences[BACKGROUND_TYPE_KEY] == BackgroundType.MATRIX.name) {
                preferences[BACKGROUND_TYPE_KEY] = DEFAULT_BACKGROUND_TYPE
            }
        }
    }

    internal suspend fun rememberRandomBackgroundForLaunch(background: BackgroundType) {
        context.backgroundDataStore.edit { preferences ->
            preferences[LAST_RANDOM_BACKGROUND_KEY] = background.name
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

    suspend fun updateHyperdriveEnabled(enabled: Boolean) {
        context.backgroundDataStore.edit { preferences ->
            preferences[HYPERDRIVE_ENABLED_KEY] = enabled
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