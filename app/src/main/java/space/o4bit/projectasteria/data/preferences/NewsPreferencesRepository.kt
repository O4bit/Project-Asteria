package space.o4bit.projectasteria.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.newsDataStore: DataStore<Preferences> by preferencesDataStore(name = "news_preferences")

interface NewsPreferences {
    val excludedSources: Flow<Set<String>>
    val notifiedSources: Flow<Set<String>>
    val selectedSource: Flow<String?>
    val lastNotifiedArticleIds: Flow<Map<String, Int>>

    suspend fun toggleExcludedSource(source: String)
    suspend fun setExcludedSources(sources: Set<String>)
    suspend fun clearExcludedSources()
    suspend fun toggleNotifiedSource(source: String)
    suspend fun clearNotifiedSources()
    suspend fun setSelectedSource(source: String?)
    suspend fun updateLastNotifiedArticleId(source: String, articleId: Int)
}

class NewsPreferencesRepository(private val context: Context) : NewsPreferences {
    companion object {
        private val EXCLUDED_SOURCES_KEY = stringSetPreferencesKey("excluded_sources")
        private val NOTIFIED_SOURCES_KEY = stringSetPreferencesKey("notified_sources")
        private val SELECTED_SOURCE_KEY = stringPreferencesKey("selected_source")
        private val LAST_NOTIFIED_IDS_KEY = stringSetPreferencesKey("last_notified_article_ids")
        private const val PAIR_SEPARATOR = "||"
    }

    override val excludedSources: Flow<Set<String>> = context.newsDataStore.data.map { prefs ->
        prefs[EXCLUDED_SOURCES_KEY] ?: emptySet()
    }

    override val notifiedSources: Flow<Set<String>> = context.newsDataStore.data.map { prefs ->
        prefs[NOTIFIED_SOURCES_KEY] ?: emptySet()
    }

    override val selectedSource: Flow<String?> = context.newsDataStore.data.map { prefs ->
        prefs[SELECTED_SOURCE_KEY]?.trim()?.takeIf { it.isNotEmpty() }
    }

    override val lastNotifiedArticleIds: Flow<Map<String, Int>> = context.newsDataStore.data.map { prefs ->
        val raw = prefs[LAST_NOTIFIED_IDS_KEY] ?: emptySet()
        buildMap {
            for (entry in raw) {
                val sepIdx = entry.lastIndexOf(PAIR_SEPARATOR)
                if (sepIdx > 0) {
                    val source = entry.substring(0, sepIdx)
                    val id = entry.substring(sepIdx + PAIR_SEPARATOR.length).toIntOrNull()
                    if (id != null) {
                        put(source, id)
                    }
                }
            }
        }
    }

    override suspend fun toggleExcludedSource(source: String) {
        val clean = source.trim()
        if (clean.isEmpty()) return
        context.newsDataStore.edit { prefs ->
            val current = prefs[EXCLUDED_SOURCES_KEY].orEmpty().toMutableSet()
            val existing = current.firstOrNull { it.equals(clean, ignoreCase = true) }
            if (existing != null) {
                current.remove(existing)
            } else {
                current.add(clean)
                val selected = prefs[SELECTED_SOURCE_KEY]
                if (selected != null && selected.equals(clean, ignoreCase = true)) {
                    prefs.remove(SELECTED_SOURCE_KEY)
                }
            }
            prefs[EXCLUDED_SOURCES_KEY] = current
        }
    }

    override suspend fun setExcludedSources(sources: Set<String>) {
        val clean = sources.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        context.newsDataStore.edit { prefs ->
            prefs[EXCLUDED_SOURCES_KEY] = clean
            val selected = prefs[SELECTED_SOURCE_KEY]
            if (selected != null && clean.any { it.equals(selected, ignoreCase = true) }) {
                prefs.remove(SELECTED_SOURCE_KEY)
            }
        }
    }

    override suspend fun clearExcludedSources() {
        context.newsDataStore.edit { prefs ->
            prefs.remove(EXCLUDED_SOURCES_KEY)
        }
    }

    override suspend fun toggleNotifiedSource(source: String) {
        val clean = source.trim()
        if (clean.isEmpty()) return
        context.newsDataStore.edit { prefs ->
            val current = prefs[NOTIFIED_SOURCES_KEY].orEmpty().toMutableSet()
            val existing = current.firstOrNull { it.equals(clean, ignoreCase = true) }
            if (existing != null) {
                current.remove(existing)
            } else {
                current.add(clean)
            }
            prefs[NOTIFIED_SOURCES_KEY] = current
        }
    }

    override suspend fun clearNotifiedSources() {
        context.newsDataStore.edit { prefs ->
            prefs.remove(NOTIFIED_SOURCES_KEY)
        }
    }

    override suspend fun setSelectedSource(source: String?) {
        val clean = source?.trim()?.takeIf { it.isNotEmpty() }
        context.newsDataStore.edit { prefs ->
            if (clean == null) {
                prefs.remove(SELECTED_SOURCE_KEY)
            } else {
                prefs[SELECTED_SOURCE_KEY] = clean
            }
        }
    }

    override suspend fun updateLastNotifiedArticleId(source: String, articleId: Int) {
        val clean = source.trim()
        if (clean.isEmpty()) return
        context.newsDataStore.edit { prefs ->
            val current = prefs[LAST_NOTIFIED_IDS_KEY].orEmpty()
                .filterNot { it.startsWith("$clean$PAIR_SEPARATOR", ignoreCase = true) }
                .toMutableSet()
            current.add("$clean$PAIR_SEPARATOR$articleId")
            prefs[LAST_NOTIFIED_IDS_KEY] = current
        }
    }
}
