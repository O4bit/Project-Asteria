package space.o4bit.projectasteria.ui.viewmodels

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import space.o4bit.projectasteria.data.local.NewsArticleEntity
import space.o4bit.projectasteria.data.model.news.NewsContentType
import space.o4bit.projectasteria.data.preferences.NewsPreferences
import space.o4bit.projectasteria.data.repository.SpaceNewsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class SpaceNewsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: SpaceNewsRepository
    private lateinit var articlesFlow: MutableStateFlow<List<NewsArticleEntity>>
    private lateinit var reportsFlow: MutableStateFlow<List<NewsArticleEntity>>
    private lateinit var savedFlow: MutableStateFlow<List<NewsArticleEntity>>

    private fun fakeEntity(
        id: Long,
        type: NewsContentType = NewsContentType.ARTICLE,
        title: String = "Launch Story $id",
        site: String = "SpaceNews",
        bookmarked: Boolean = false
    ) = NewsArticleEntity(
        cacheKey = "${type.apiValue}_$id",
        articleId = id,
        contentType = type.apiValue,
        title = title,
        url = "https://example.com/$id",
        imageUrl = null,
        newsSite = site,
        summary = "Summary for $title",
        publishedAt = "2026-11-28T12:00:00Z",
        publishedAtMillis = 1795867200000L + id,
        updatedAt = null,
        featured = false,
        authorsSummary = "Reporter",
        relatedLaunchId = null,
        isBookmarked = bookmarked,
        cachedAtMillis = 1795867200000L
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        articlesFlow = MutableStateFlow(
            listOf(
                fakeEntity(1L, title = "Artemis Moon Rocket", site = "NASA"),
                fakeEntity(2L, title = "Falcon 9 Starlink", site = "SpaceNews")
            )
        )
        reportsFlow = MutableStateFlow(
            listOf(fakeEntity(10L, type = NewsContentType.REPORT, title = "ISS Daily Report", site = "NASA"))
        )
        savedFlow = MutableStateFlow(
            listOf(fakeEntity(1L, title = "Artemis Moon Rocket", site = "NASA", bookmarked = true))
        )

        repository = mockk(relaxed = true)
        every { repository.observeByType(NewsContentType.ARTICLE) } returns articlesFlow
        every { repository.observeByType(NewsContentType.BLOG) } returns flowOf(emptyList())
        every { repository.observeByType(NewsContentType.REPORT) } returns reportsFlow
        every { repository.observeBookmarked() } returns savedFlow
        every { repository.observeCachedSources() } returns flowOf(listOf("NASA", "SpaceNews"))
        coEvery { repository.fetchAvailableSources() } returns listOf("NASA", "SpaceNews", "ESA")
        coEvery { repository.fetchPostsForSource(any(), any(), any()) } returns emptyList()
        coEvery { repository.refresh(any(), any(), any(), any()) } returns true
        coEvery { repository.loadMore(any(), any(), any(), any(), any()) } returns false
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_loadsArticlesAndSources() = runTest {
        val viewModel = SpaceNewsViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.articles.size)
        assertEquals(listOf("NASA", "SpaceNews", "ESA"), state.availableSources)
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
    }

    @Test
    fun selectTab_switchesToReportsAndSaved() = runTest {
        val viewModel = SpaceNewsViewModel(repository)
        advanceUntilIdle()

        viewModel.selectTab(SpaceNewsTab.REPORTS)
        advanceUntilIdle()
        assertEquals(SpaceNewsTab.REPORTS, viewModel.uiState.value.selectedTab)
        assertEquals("ISS Daily Report", viewModel.uiState.value.articles.first().title)

        viewModel.selectTab(SpaceNewsTab.SAVED)
        advanceUntilIdle()
        assertEquals(SpaceNewsTab.SAVED, viewModel.uiState.value.selectedTab)
        assertFalse(viewModel.uiState.value.hasMore)
        assertEquals(1, viewModel.uiState.value.articles.size)
    }

    @Test
    fun updateSearchQueryAndSource_filtersAndRefreshes() = runTest {
        val viewModel = SpaceNewsViewModel(repository)
        advanceUntilIdle()

        viewModel.updateSearchQuery("Artemis")
        runCurrent()
        assertEquals(1, viewModel.uiState.value.articles.size)
        advanceTimeBy(350L)
        advanceUntilIdle()

        coVerify {
            repository.refresh(NewsContentType.ARTICLE, 20, "Artemis", null)
        }

        viewModel.updateSearchQuery("")
        viewModel.selectSource("SpaceNews")
        advanceUntilIdle()

        assertEquals("SpaceNews", viewModel.uiState.value.selectedSource)
        assertEquals(1, viewModel.uiState.value.articles.size)
        assertEquals("Falcon 9 Starlink", viewModel.uiState.value.articles[0].title)
        assertEquals(2, viewModel.uiState.value.postsBySource.size)

        viewModel.selectSource(null)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.selectedSource)
        assertEquals(2, viewModel.uiState.value.articles.size)
    }

    @Test
    fun loadPostsForSource_fetchesPostsAndHandlesErrors() = runTest {
        val esaPost = fakeEntity(30L, title = "JUICE Mission Update", site = "ESA")
        coEvery { repository.fetchPostsForSource(NewsContentType.ARTICLE, "ESA", 10) } returns listOf(esaPost)
        val viewModel = SpaceNewsViewModel(repository)
        advanceUntilIdle()

        viewModel.loadPostsForSource("ESA")
        advanceUntilIdle()

        coVerify(exactly = 1) {
            repository.fetchPostsForSource(NewsContentType.ARTICLE, "ESA", 10)
        }
        assertTrue(viewModel.uiState.value.loadingSources.isEmpty())
        assertTrue("ESA" in viewModel.uiState.value.attemptedSources)
        assertEquals(listOf(esaPost), viewModel.uiState.value.postsBySource["ESA"])
        assertTrue(viewModel.uiState.value.sourceLoadErrors.isEmpty())

        coEvery {
            repository.fetchPostsForSource(NewsContentType.ARTICLE, "Ars Technica", 10)
        } throws RuntimeException("Timeout")
        viewModel.loadPostsForSource("Ars Technica")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.loadingSources.isEmpty())
        assertEquals("Timeout", viewModel.uiState.value.sourceLoadErrors["Ars Technica"])
    }

    @Test
    fun prefetchSources_autoPullsUnattemptedSourcesWithoutDuplicates() = runTest {
        val esaPost = fakeEntity(31L, title = "Vega C Ready", site = "ESA")
        val spaceNewsPost = fakeEntity(32L, title = "Orbital Launch Roundup", site = "SpaceNews")
        coEvery { repository.fetchPostsForSource(NewsContentType.ARTICLE, "ESA", 10) } returns listOf(esaPost)
        coEvery { repository.fetchPostsForSource(NewsContentType.ARTICLE, "SpaceNews", 10) } returns listOf(spaceNewsPost)
        val viewModel = SpaceNewsViewModel(repository)
        advanceUntilIdle()
        val initialFeedSize = viewModel.uiState.value.articles.size

        viewModel.prefetchSources(listOf("ESA", "SpaceNews", "ESA"))
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.fetchPostsForSource(NewsContentType.ARTICLE, "ESA", 10) }
        coVerify(exactly = 1) { repository.fetchPostsForSource(NewsContentType.ARTICLE, "SpaceNews", 10) }
        assertTrue("ESA" in viewModel.uiState.value.attemptedSources)
        assertTrue("SpaceNews" in viewModel.uiState.value.attemptedSources)
        assertEquals(listOf(esaPost), viewModel.uiState.value.postsBySource["ESA"])
        assertEquals(2, viewModel.uiState.value.postsBySource["SpaceNews"]?.size)
        assertEquals(initialFeedSize, viewModel.uiState.value.articles.size)

        viewModel.prefetchSources(listOf("ESA", "SpaceNews"))
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.fetchPostsForSource(NewsContentType.ARTICLE, "ESA", 10) }
        coVerify(exactly = 1) { repository.fetchPostsForSource(NewsContentType.ARTICLE, "SpaceNews", 10) }
    }

    @Test
    fun cacheArticle_delegatesToRepository() = runTest {
        val viewModel = SpaceNewsViewModel(repository)
        advanceUntilIdle()
        val post = fakeEntity(50L, site = "ESA")

        viewModel.cacheArticle(post)
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.cacheArticle(post) }
    }

    @Test
    fun loadMore_fetchesNextPageWithCurrentCountOffset() = runTest {
        val viewModel = SpaceNewsViewModel(repository)
        advanceUntilIdle()

        viewModel.loadMore()
        advanceUntilIdle()

        coVerify(exactly = 1) {
            repository.loadMore(NewsContentType.ARTICLE, 2, 20, null, null)
        }
        assertFalse(viewModel.uiState.value.hasMore)
        assertFalse(viewModel.uiState.value.isLoadingMore)
    }

    @Test
    fun toggleBookmark_delegatesToRepositoryWithInvertedFlag() = runTest {
        val viewModel = SpaceNewsViewModel(repository)
        advanceUntilIdle()
        val first = viewModel.uiState.value.articles.first()

        viewModel.toggleBookmark(first)
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.toggleBookmark(first.cacheKey, true) }
    }

    @Test
    fun refreshFailure_setsErrorMessageWithoutClearingCache() = runTest {
        coEvery { repository.refresh(any(), any(), any(), any()) } throws RuntimeException("Offline")
        val viewModel = SpaceNewsViewModel(repository)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.articles.isNotEmpty())
        assertEquals("Offline", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun excludeSource_filtersFeedAndClearsSelectedSource() = runTest {
        val prefs = FakeNewsPreferences()
        val viewModel = SpaceNewsViewModel(repository, prefs)
        advanceUntilIdle()

        viewModel.selectSource("NASA")
        advanceUntilIdle()
        assertEquals("NASA", viewModel.uiState.value.selectedSource)

        viewModel.toggleExcludeSource("NASA")
        advanceUntilIdle()

        assertTrue("NASA" in viewModel.uiState.value.excludedSources)
        assertNull(viewModel.uiState.value.selectedSource)
        assertEquals(1, viewModel.uiState.value.articles.size)
        assertEquals("SpaceNews", viewModel.uiState.value.articles.first().newsSite)

        viewModel.clearExcludedSources()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.excludedSources.isEmpty())
        assertEquals(2, viewModel.uiState.value.articles.size)
    }

    @Test
    fun toggleNotifySource_persistsAndTriggersCallback() = runTest {
        val prefs = FakeNewsPreferences()
        var callbackCount = 0
        val viewModel = SpaceNewsViewModel(
            repository = repository,
            newsPreferences = prefs,
            onNotifiedSourcesChanged = { callbackCount++ }
        )
        advanceUntilIdle()

        val added = viewModel.toggleNotifySource("ESA")
        advanceUntilIdle()
        assertTrue(added)
        assertTrue("ESA" in viewModel.uiState.value.notifiedSources)
        assertEquals(1, callbackCount)

        val removed = viewModel.toggleNotifySource("ESA")
        advanceUntilIdle()
        assertFalse(removed)
        assertFalse("ESA" in viewModel.uiState.value.notifiedSources)
        assertEquals(2, callbackCount)
    }

    private class FakeNewsPreferences : NewsPreferences {
        private val _excludedSources = MutableStateFlow<Set<String>>(emptySet())
        private val _notifiedSources = MutableStateFlow<Set<String>>(emptySet())
        private val _selectedSource = MutableStateFlow<String?>(null)
        private val _lastNotifiedArticleIds = MutableStateFlow<Map<String, Int>>(emptyMap())

        override val excludedSources: Flow<Set<String>> = _excludedSources
        override val notifiedSources: Flow<Set<String>> = _notifiedSources
        override val selectedSource: Flow<String?> = _selectedSource
        override val lastNotifiedArticleIds: Flow<Map<String, Int>> = _lastNotifiedArticleIds

        override suspend fun toggleExcludedSource(source: String) {
            val clean = source.trim()
            if (clean.isEmpty()) return
            _excludedSources.update { current ->
                val existing = current.firstOrNull { it.equals(clean, ignoreCase = true) }
                if (existing != null) {
                    current - existing
                } else {
                    if (_selectedSource.value?.equals(clean, ignoreCase = true) == true) {
                        _selectedSource.value = null
                    }
                    current + clean
                }
            }
        }

        override suspend fun setExcludedSources(sources: Set<String>) {
            val clean = sources.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            _excludedSources.value = clean
            val selected = _selectedSource.value
            if (selected != null && clean.any { it.equals(selected, ignoreCase = true) }) {
                _selectedSource.value = null
            }
        }

        override suspend fun clearExcludedSources() {
            _excludedSources.value = emptySet()
        }

        override suspend fun toggleNotifiedSource(source: String) {
            val clean = source.trim()
            if (clean.isEmpty()) return
            _notifiedSources.update { current ->
                val existing = current.firstOrNull { it.equals(clean, ignoreCase = true) }
                if (existing != null) current - existing else current + clean
            }
        }

        override suspend fun clearNotifiedSources() {
            _notifiedSources.value = emptySet()
        }

        override suspend fun setSelectedSource(source: String?) {
            _selectedSource.value = source?.trim()?.takeIf { it.isNotEmpty() }
        }

        override suspend fun updateLastNotifiedArticleId(source: String, articleId: Int) {
            _lastNotifiedArticleIds.update { it + (source.trim() to articleId) }
        }
    }
}
