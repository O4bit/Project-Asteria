package space.o4bit.projectasteria.data.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import space.o4bit.projectasteria.data.api.SpaceNewsService
import space.o4bit.projectasteria.data.local.NewsArticleDao
import space.o4bit.projectasteria.data.model.news.NewsArticleDto
import space.o4bit.projectasteria.data.model.news.NewsAuthorDto
import space.o4bit.projectasteria.data.model.news.NewsContentType
import space.o4bit.projectasteria.data.model.news.NewsInfoResponse
import space.o4bit.projectasteria.data.model.news.NewsLaunchRefDto
import space.o4bit.projectasteria.data.model.news.NewsListResponse

class SpaceNewsRepositoryTest {

    private lateinit var newsDao: NewsArticleDao
    private lateinit var newsService: SpaceNewsService
    private lateinit var repository: SpaceNewsRepository

    private fun fakeDto(id: Long, title: String = "Starship Flight Test") = NewsArticleDto(
        id = id,
        title = title,
        url = "https://example.com/$id",
        imageUrl = "https://example.com/$id.jpg",
        newsSite = "SpaceNews",
        summary = "Test summary for $title",
        publishedAt = "2026-11-28T12:00:00Z",
        featured = id == 1L,
        authors = listOf(NewsAuthorDto("Jane Doe")),
        launches = listOf(NewsLaunchRefDto(launchId = "launch-uuid-$id"))
    )

    @Before
    fun setUp() {
        newsDao = mockk(relaxed = true)
        newsService = mockk()
        coEvery { newsDao.getBookmarkedKeys() } returns emptyList()
        repository = SpaceNewsRepository(newsDao, newsService)
    }

    @Test
    fun refresh_mapsDtosWithCompositeKeyAndPreservesBookmarks() = runTest {
        coEvery { newsDao.getBookmarkedKeys() } returns listOf("article_1")
        coEvery {
            newsService.getArticles(limit = 20, offset = 0, search = null, newsSite = null, ordering = "-published_at")
        } returns NewsListResponse(
            count = 2,
            next = "https://api.spaceflightnewsapi.net/v4/articles/?offset=20",
            results = listOf(fakeDto(1L), fakeDto(2L))
        )

        val hasMore = repository.refresh(NewsContentType.ARTICLE)

        assertTrue(hasMore)
        coVerify(exactly = 1) {
            newsDao.upsertAll(match { list ->
                list.size == 2 &&
                    list[0].cacheKey == "article_1" &&
                    list[0].isBookmarked &&
                    list[0].relatedLaunchId == "launch-uuid-1" &&
                    list[0].authorsSummary == "Jane Doe" &&
                    list[1].cacheKey == "article_2" &&
                    !list[1].isBookmarked
            })
        }
        coVerify(exactly = 1) {
            newsDao.pruneUnbookmarked("article", listOf("article_1", "article_2"))
        }
    }

    @Test
    fun refresh_usesSeparateCacheKeysAcrossContentTypes() = runTest {
        coEvery {
            newsService.getReports(limit = 20, offset = 0, search = null, newsSite = null, ordering = "-published_at")
        } returns NewsListResponse(
            count = 1,
            next = null,
            results = listOf(fakeDto(1L, "ISS Status Report"))
        )

        val hasMore = repository.refresh(NewsContentType.REPORT)

        assertFalse(hasMore)
        coVerify {
            newsDao.upsertAll(match { it.size == 1 && it[0].cacheKey == "report_1" && it[0].contentType == "report" })
        }
    }

    @Test
    fun loadMore_passesOffsetAndSkipsPruning() = runTest {
        coEvery {
            newsService.getBlogs(limit = 20, offset = 20, search = "moon", newsSite = "NASA", ordering = "-published_at")
        } returns NewsListResponse(
            count = 1,
            next = null,
            results = listOf(fakeDto(42L))
        )

        val hasMore = repository.loadMore(
            type = NewsContentType.BLOG,
            offset = 20,
            search = " moon ",
            newsSite = " NASA "
        )

        assertFalse(hasMore)
        coVerify(exactly = 1) {
            newsDao.upsertAll(match { it.size == 1 && it[0].cacheKey == "blog_42" })
        }
        coVerify(exactly = 0) {
            newsDao.pruneUnbookmarked(any(), any())
        }
    }

    @Test
    fun fetchAvailableSources_returnsEmptyListOnError() = runTest {
        coEvery { newsService.getInfo() } throws RuntimeException("Network down")

        val sources = repository.fetchAvailableSources()

        assertTrue(sources.isEmpty())
    }

    @Test
    fun fetchAvailableSources_filtersBlankNames() = runTest {
        coEvery { newsService.getInfo() } returns NewsInfoResponse(
            newsSites = listOf("NASA", " ", "SpaceNews", "NASA")
        )

        val sources = repository.fetchAvailableSources()

        assertEquals(listOf("NASA", "SpaceNews"), sources)
    }

    @Test
    fun fetchPostsForSource_mapsDtosWithoutUpsertingOrPruning() = runTest {
        coEvery {
            newsService.getArticles(limit = 10, offset = 0, search = null, newsSite = "ESA", ordering = "-published_at")
        } returns NewsListResponse(
            count = 1,
            next = null,
            results = listOf(fakeDto(7L, "Ariane 6 Launch"))
        )

        val posts = repository.fetchPostsForSource(NewsContentType.ARTICLE, " ESA ", limit = 10)

        assertEquals(1, posts.size)
        assertEquals("article_7", posts[0].cacheKey)
        coVerify(exactly = 0) { newsDao.upsertAll(any()) }
        coVerify(exactly = 0) { newsDao.pruneUnbookmarked(any(), any()) }
    }

    @Test
    fun fetchPostsForSource_blankSourceReturnsEmptyList() = runTest {
        val posts = repository.fetchPostsForSource(NewsContentType.ARTICLE, "   ")

        assertTrue(posts.isEmpty())
    }

    @Test
    fun cacheArticle_upsertsSingleEntityIntoDao() = runTest {
        val entity = space.o4bit.projectasteria.data.local.NewsArticleEntity.fromDto(
            dto = fakeDto(9L),
            contentType = NewsContentType.ARTICLE,
            isBookmarked = false,
            cachedAtMillis = 1234L
        )

        repository.cacheArticle(entity)

        coVerify(exactly = 1) { newsDao.upsertAll(listOf(entity)) }
    }

    @Test
    fun toggleBookmark_delegatesToDao() = runTest {
        repository.toggleBookmark("article_5", true)

        coVerify(exactly = 1) { newsDao.setBookmarked("article_5", true) }
    }
}
