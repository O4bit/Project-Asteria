package space.o4bit.projectasteria.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.data.local.NewsArticleEntity
import space.o4bit.projectasteria.data.model.news.NewsContentType
import space.o4bit.projectasteria.data.preferences.NewsPreferences
import space.o4bit.projectasteria.data.repository.SpaceNewsRepository

enum class SpaceNewsTab(val label: String, val contentType: NewsContentType?) {
    ARTICLES("Articles", NewsContentType.ARTICLE),
    BLOGS("Blogs", NewsContentType.BLOG),
    REPORTS("ISS Reports", NewsContentType.REPORT),
    SAVED("Saved", null)
}

data class SpaceNewsUiState(
    val articles: List<NewsArticleEntity> = emptyList(),
    val postsBySource: Map<String, List<NewsArticleEntity>> = emptyMap(),
    val selectedTab: SpaceNewsTab = SpaceNewsTab.ARTICLES,
    val searchQuery: String = "",
    val selectedSource: String? = null,
    val excludedSources: Set<String> = emptySet(),
    val notifiedSources: Set<String> = emptySet(),
    val availableSources: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadingSources: Set<String> = emptySet(),
    val attemptedSources: Set<String> = emptySet(),
    val sourceLoadErrors: Map<String, String> = emptyMap(),
    val hasMore: Boolean = true,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class SpaceNewsViewModel(
    private val repository: SpaceNewsRepository,
    private val newsPreferences: NewsPreferences? = null,
    private val onNotifiedSourcesChanged: (suspend () -> Unit)? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SpaceNewsUiState(isLoading = true))
    val uiState: StateFlow<SpaceNewsUiState> = _uiState.asStateFlow()

    private val selectedTabFlow = MutableStateFlow(SpaceNewsTab.ARTICLES)
    private val searchQueryFlow = MutableStateFlow("")
    private val selectedSourceFlow = MutableStateFlow<String?>(null)
    private val excludedSourcesFlow = MutableStateFlow<Set<String>>(emptySet())
    private val notifiedSourcesFlow = MutableStateFlow<Set<String>>(emptySet())
    private val remoteSourcesFlow = MutableStateFlow<List<String>>(emptyList())
    private val fetchedSourcePostsFlow = MutableStateFlow<Map<SpaceNewsTab, Map<String, List<NewsArticleEntity>>>>(emptyMap())
    private val pendingPrefetchSources = LinkedHashSet<String>()
    private val inFlightSourceKeys = mutableSetOf<String>()
    private val attemptedSourceKeys = mutableSetOf<String>()
    private val activeWorkerJobs = mutableListOf<Job>()
    private val manualSourceFetchJobs = mutableMapOf<String, Job>()
    private var fetchJob: Job? = null

    init {
        observePreferences()
        observeFeed()
        observeSources()
        observeRemoteFilterChanges()
        loadSources()
    }

    private fun observePreferences() {
        val prefs = newsPreferences ?: return
        viewModelScope.launch {
            prefs.excludedSources.collect { excluded ->
                excludedSourcesFlow.value = excluded
                val activeSelected = selectedSourceFlow.value
                val shouldClearSelected = activeSelected != null &&
                    excluded.any { it.equals(activeSelected, ignoreCase = true) }
                if (shouldClearSelected) {
                    selectedSourceFlow.value = null
                }
                _uiState.update { current ->
                    current.copy(
                        excludedSources = excluded,
                        selectedSource = if (shouldClearSelected) null else current.selectedSource
                    )
                }
            }
        }
        viewModelScope.launch {
            prefs.notifiedSources.collect { notified ->
                notifiedSourcesFlow.value = notified
                _uiState.update { it.copy(notifiedSources = notified) }
            }
        }
        viewModelScope.launch {
            prefs.selectedSource.collect { savedSource ->
                val clean = savedSource?.trim()?.takeIf { it.isNotEmpty() }
                val isExcluded = clean != null &&
                    excludedSourcesFlow.value.any { it.equals(clean, ignoreCase = true) }
                val effective = if (isExcluded) null else clean
                if (selectedSourceFlow.value != effective) {
                    selectedSourceFlow.value = effective
                    _uiState.update { it.copy(selectedSource = effective) }
                }
            }
        }
    }

    private fun observeFeed() {
        viewModelScope.launch {
            val tabAndItemsFlow = selectedTabFlow.flatMapLatest { tab ->
                val contentType = tab.contentType
                val flow = if (contentType == null) {
                    repository.observeBookmarked()
                } else {
                    repository.observeByType(contentType)
                }
                flow.map { items -> tab to items }
            }

            combine(
                tabAndItemsFlow,
                searchQueryFlow,
                selectedSourceFlow,
                excludedSourcesFlow,
                fetchedSourcePostsFlow
            ) { (tab, items), query, source, excluded, fetchedByTab ->
                val roomBySource = items
                    .filter { it.newsSite.isNotBlank() }
                    .groupBy { it.newsSite }
                val postsBySource = if (tab == SpaceNewsTab.SAVED) {
                    roomBySource
                } else {
                    mergePostsBySource(
                        roomBySource = roomBySource,
                        fetchedBySource = fetchedByTab[tab].orEmpty()
                    )
                }
                val effectiveExcluded = if (tab == SpaceNewsTab.SAVED) emptySet() else excluded
                filterArticles(items, query, source, effectiveExcluded) to postsBySource
            }.collect { (filtered, groupedBySource) ->
                _uiState.update { current ->
                    val shouldStopLoading = filtered.isNotEmpty() || current.selectedTab == SpaceNewsTab.SAVED
                    current.copy(
                        articles = filtered,
                        postsBySource = groupedBySource,
                        isLoading = if (shouldStopLoading) false else current.isLoading
                    )
                }
            }
        }
    }

    private fun observeSources() {
        viewModelScope.launch {
            combine(
                remoteSourcesFlow,
                repository.observeCachedSources()
            ) { remote, cached ->
                if (remote.isNotEmpty()) {
                    (cached + remote).distinct()
                } else {
                    cached
                }
            }.collect { sources ->
                _uiState.update { it.copy(availableSources = sources) }
            }
        }
    }

    private fun observeRemoteFilterChanges() {
        viewModelScope.launch {
            combine(
                selectedTabFlow,
                searchQueryFlow.debounce(300L).map { it.trim() },
                selectedSourceFlow
            ) { tab, query, source ->
                Triple(tab, query, source)
            }
                .distinctUntilChanged()
                .collect { (tab, query, source) ->
                    val contentType = tab.contentType
                    if (contentType != null) {
                        fetchInitialPage(contentType, query, source, isUserRefresh = false)
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                isLoadingMore = false,
                                hasMore = false,
                                errorMessage = null
                            )
                        }
                    }
                }
        }
    }

    private fun loadSources() {
        viewModelScope.launch {
            val remote = repository.fetchAvailableSources()
            if (remote.isNotEmpty()) {
                remoteSourcesFlow.value = remote
            }
        }
    }

    private fun fetchInitialPage(
        contentType: NewsContentType,
        query: String,
        source: String?,
        isUserRefresh: Boolean
    ) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    isLoading = !isUserRefresh && current.articles.isEmpty(),
                    isRefreshing = isUserRefresh,
                    isLoadingMore = false,
                    errorMessage = null
                )
            }
            try {
                val hasMore = repository.refresh(
                    type = contentType,
                    limit = PAGE_SIZE,
                    search = query.takeIf { it.isNotEmpty() },
                    newsSite = source
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        hasMore = hasMore,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = e.localizedMessage ?: "Failed to load space news"
                    )
                }
            }
        }
    }

    fun selectTab(tab: SpaceNewsTab) {
        if (selectedTabFlow.value == tab) return
        activeWorkerJobs.forEach { it.cancel() }
        activeWorkerJobs.clear()
        manualSourceFetchJobs.values.forEach { it.cancel() }
        manualSourceFetchJobs.clear()
        pendingPrefetchSources.clear()
        inFlightSourceKeys.clear()

        selectedTabFlow.value = tab
        val prefix = "${tab.name}:"
        val tabAttempted = attemptedSourceKeys
            .filter { it.startsWith(prefix) }
            .map { it.removePrefix(prefix) }
            .toSet()

        _uiState.update {
            it.copy(
                selectedTab = tab,
                loadingSources = emptySet(),
                attemptedSources = tabAttempted,
                sourceLoadErrors = emptyMap(),
                hasMore = tab != SpaceNewsTab.SAVED,
                errorMessage = null
            )
        }
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectSource(source: String?) {
        val next = source?.trim()?.takeIf { it.isNotEmpty() }
        selectedSourceFlow.value = next
        _uiState.update { it.copy(selectedSource = next) }
        viewModelScope.launch {
            newsPreferences?.setSelectedSource(next)
        }
    }

    fun toggleExcludeSource(source: String) {
        val clean = source.trim().takeIf { it.isNotEmpty() } ?: return
        val currentlyExcluded = excludedSourcesFlow.value.any { it.equals(clean, ignoreCase = true) }
        val nextExcluded = if (currentlyExcluded) {
            excludedSourcesFlow.value.filterNot { it.equals(clean, ignoreCase = true) }.toSet()
        } else {
            excludedSourcesFlow.value + clean
        }
        excludedSourcesFlow.value = nextExcluded
        val shouldClearSelected = !currentlyExcluded &&
            selectedSourceFlow.value?.equals(clean, ignoreCase = true) == true
        if (shouldClearSelected) {
            selectedSourceFlow.value = null
        }
        _uiState.update { current ->
            current.copy(
                excludedSources = nextExcluded,
                selectedSource = if (shouldClearSelected) null else current.selectedSource
            )
        }
        viewModelScope.launch {
            newsPreferences?.toggleExcludedSource(clean)
        }
    }

    fun clearExcludedSources() {
        excludedSourcesFlow.value = emptySet()
        _uiState.update { it.copy(excludedSources = emptySet()) }
        viewModelScope.launch {
            newsPreferences?.clearExcludedSources()
        }
    }

    fun toggleNotifySource(source: String): Boolean {
        val clean = source.trim().takeIf { it.isNotEmpty() } ?: return false
        val currentlyNotified = notifiedSourcesFlow.value.any { it.equals(clean, ignoreCase = true) }
        val enabledNow = !currentlyNotified
        val nextNotified = if (currentlyNotified) {
            notifiedSourcesFlow.value.filterNot { it.equals(clean, ignoreCase = true) }.toSet()
        } else {
            notifiedSourcesFlow.value + clean
        }
        notifiedSourcesFlow.value = nextNotified
        _uiState.update { it.copy(notifiedSources = nextNotified) }
        val latestKnownId = _uiState.value.postsBySource[clean]
            ?.maxOfOrNull { it.articleId }
            ?: _uiState.value.articles.filter { it.newsSite.equals(clean, ignoreCase = true) }.maxOfOrNull { it.articleId }
        viewModelScope.launch {
            if (enabledNow && latestKnownId != null) {
                newsPreferences?.updateLastNotifiedArticleId(clean, latestKnownId.toInt())
            }
            newsPreferences?.toggleNotifiedSource(clean)
            onNotifiedSourcesChanged?.invoke()
        }
        return enabledNow
    }

    fun prefetchSources(sources: List<String>) {
        val tab = selectedTabFlow.value
        val contentType = tab.contentType ?: return
        val currentErrors = _uiState.value.sourceLoadErrors
        val prioritized = sources
            .map { it.trim() }
            .filter { clean ->
                if (clean.isEmpty()) return@filter false
                val key = sourceKey(tab, clean)
                !attemptedSourceKeys.contains(key) &&
                    !inFlightSourceKeys.contains(key) &&
                    !currentErrors.containsKey(clean)
            }
            .distinct()

        if (prioritized.isEmpty() && pendingPrefetchSources.isEmpty()) return

        val remaining = pendingPrefetchSources.filterNot { it in prioritized }
        pendingPrefetchSources.clear()
        pendingPrefetchSources.addAll(prioritized)
        pendingPrefetchSources.addAll(remaining)

        activeWorkerJobs.removeAll { !it.isActive }
        while (activeWorkerJobs.size < MAX_CONCURRENT_SOURCE_FETCHES && pendingPrefetchSources.isNotEmpty()) {
            lateinit var workerJob: Job
            workerJob = viewModelScope.launch {
                try {
                    while (isActive && selectedTabFlow.value == tab && pendingPrefetchSources.isNotEmpty()) {
                        val nextSource = pendingPrefetchSources.iterator().let { iterator ->
                            if (iterator.hasNext()) {
                                val next = iterator.next()
                                iterator.remove()
                                next
                            } else {
                                null
                            }
                        } ?: break
                        fetchSingleSource(tab, contentType, nextSource)
                    }
                } finally {
                    activeWorkerJobs.remove(workerJob)
                }
            }
            activeWorkerJobs.add(workerJob)
        }
    }

    fun loadPostsForSource(source: String, forceRefresh: Boolean = false) {
        val tab = selectedTabFlow.value
        val contentType = tab.contentType ?: return
        val cleanSource = source.trim().takeIf { it.isNotEmpty() } ?: return
        val key = sourceKey(tab, cleanSource)
        if (inFlightSourceKeys.contains(key)) return
        if (!forceRefresh &&
            attemptedSourceKeys.contains(key) &&
            !_uiState.value.sourceLoadErrors.containsKey(cleanSource)
        ) {
            return
        }

        pendingPrefetchSources.remove(cleanSource)
        _uiState.update { it.copy(sourceLoadErrors = it.sourceLoadErrors - cleanSource) }

        manualSourceFetchJobs[key]?.cancel()
        val job = viewModelScope.launch {
            fetchSingleSource(tab, contentType, cleanSource)
        }
        manualSourceFetchJobs[key] = job
        job.invokeOnCompletion {
            if (manualSourceFetchJobs[key] == job) {
                manualSourceFetchJobs.remove(key)
            }
        }
    }

    private suspend fun fetchSingleSource(
        tab: SpaceNewsTab,
        contentType: NewsContentType,
        source: String
    ) {
        val key = sourceKey(tab, source)
        if (!inFlightSourceKeys.add(key)) return
        _uiState.update {
            if (selectedTabFlow.value == tab) {
                it.copy(
                    loadingSources = it.loadingSources + source,
                    sourceLoadErrors = it.sourceLoadErrors - source
                )
            } else {
                it
            }
        }
        try {
            val posts = repository.fetchPostsForSource(
                type = contentType,
                newsSite = source,
                limit = SOURCE_PREVIEW_PAGE_SIZE
            )
            attemptedSourceKeys.add(key)
            fetchedSourcePostsFlow.update { current ->
                val tabMap = current[tab].orEmpty().toMutableMap()
                tabMap[source] = posts
                current + (tab to tabMap)
            }
            if (selectedTabFlow.value == tab) {
                _uiState.update {
                    it.copy(
                        attemptedSources = it.attemptedSources + source,
                        sourceLoadErrors = it.sourceLoadErrors - source
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (selectedTabFlow.value == tab) {
                _uiState.update {
                    it.copy(
                        sourceLoadErrors = it.sourceLoadErrors +
                            (source to (e.localizedMessage ?: "Failed to load posts for $source"))
                    )
                }
            }
        } finally {
            inFlightSourceKeys.remove(key)
            _uiState.update {
                if (selectedTabFlow.value == tab) {
                    it.copy(loadingSources = it.loadingSources - source)
                } else {
                    it
                }
            }
        }
    }

    fun cacheArticle(article: NewsArticleEntity) {
        viewModelScope.launch {
            repository.cacheArticle(article)
        }
    }

    fun refresh() {
        val tab = selectedTabFlow.value
        val contentType = tab.contentType ?: return
        fetchInitialPage(
            contentType = contentType,
            query = searchQueryFlow.value.trim(),
            source = selectedSourceFlow.value,
            isUserRefresh = true
        )
    }

    fun loadMore() {
        val state = _uiState.value
        val contentType = state.selectedTab.contentType ?: return
        if (state.isLoading || state.isRefreshing || state.isLoadingMore || !state.hasMore) return

        val offset = state.articles.size
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }
            try {
                val hasMore = repository.loadMore(
                    type = contentType,
                    offset = offset,
                    limit = PAGE_SIZE,
                    search = state.searchQuery.trim().takeIf { it.isNotEmpty() },
                    newsSite = state.selectedSource
                )
                _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        hasMore = hasMore,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        errorMessage = e.localizedMessage ?: "Failed to load more articles"
                    )
                }
            }
        }
    }

    fun toggleBookmark(article: NewsArticleEntity) {
        viewModelScope.launch {
            repository.toggleBookmark(article.cacheKey, !article.isBookmarked)
        }
    }

    private fun sourceKey(tab: SpaceNewsTab, source: String): String = "${tab.name}:$source"

    private fun mergePostsBySource(
        roomBySource: Map<String, List<NewsArticleEntity>>,
        fetchedBySource: Map<String, List<NewsArticleEntity>>
    ): Map<String, List<NewsArticleEntity>> {
        if (fetchedBySource.isEmpty()) return roomBySource
        val merged = LinkedHashMap<String, List<NewsArticleEntity>>(roomBySource.size + fetchedBySource.size)
        val allSources = roomBySource.keys + fetchedBySource.keys
        for (source in allSources) {
            val roomPosts = roomBySource[source].orEmpty()
            val fetchedPosts = fetchedBySource[source].orEmpty()
            if (fetchedPosts.isEmpty()) {
                merged[source] = roomPosts
            } else if (roomPosts.isEmpty()) {
                merged[source] = fetchedPosts
            } else {
                val byKey = LinkedHashMap<String, NewsArticleEntity>(roomPosts.size + fetchedPosts.size)
                for (post in roomPosts) {
                    byKey[post.cacheKey] = post
                }
                for (post in fetchedPosts) {
                    if (!byKey.containsKey(post.cacheKey)) {
                        byKey[post.cacheKey] = post
                    }
                }
                merged[source] = byKey.values.sortedByDescending { it.publishedAtMillis }
            }
        }
        return merged
    }

    private fun filterArticles(
        items: List<NewsArticleEntity>,
        query: String,
        source: String?,
        excludedSources: Set<String>
    ): List<NewsArticleEntity> {
        val cleanQuery = query.trim().lowercase()
        val cleanSource = source?.trim()?.takeIf { it.isNotEmpty() }
        return items.filter { item ->
            val isExcluded = cleanSource == null &&
                excludedSources.any { it.equals(item.newsSite, ignoreCase = true) }
            val matchesSource = cleanSource == null || item.newsSite.equals(cleanSource, ignoreCase = true)
            val matchesQuery = cleanQuery.isEmpty() ||
                item.title.lowercase().contains(cleanQuery) ||
                item.summary.lowercase().contains(cleanQuery) ||
                item.newsSite.lowercase().contains(cleanQuery) ||
                item.authorsSummary.lowercase().contains(cleanQuery)
            !isExcluded && matchesSource && matchesQuery
        }
    }

    class Factory(
        private val repository: SpaceNewsRepository,
        private val newsPreferences: NewsPreferences? = null,
        private val onNotifiedSourcesChanged: (suspend () -> Unit)? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SpaceNewsViewModel(repository, newsPreferences, onNotifiedSourcesChanged) as T
        }
    }

    companion object {
        private const val PAGE_SIZE = 20
        private const val SOURCE_PREVIEW_PAGE_SIZE = 10
        private const val MAX_CONCURRENT_SOURCE_FETCHES = 4
    }
}
