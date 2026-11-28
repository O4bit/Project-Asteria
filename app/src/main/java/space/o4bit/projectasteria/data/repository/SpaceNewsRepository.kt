package space.o4bit.projectasteria.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import space.o4bit.projectasteria.data.api.SpaceNewsService
import space.o4bit.projectasteria.data.local.NewsArticleDao
import space.o4bit.projectasteria.data.local.NewsArticleEntity
import space.o4bit.projectasteria.data.model.news.NewsContentType
import space.o4bit.projectasteria.data.model.news.NewsListResponse

class SpaceNewsRepository(
    private val newsDao: NewsArticleDao,
    private val newsService: SpaceNewsService = SpaceNewsService.create()
) {
    fun observeByType(type: NewsContentType): Flow<List<NewsArticleEntity>> =
        newsDao.getByType(type.apiValue)

    fun observeLatestHeadlines(limit: Int = 3): Flow<List<NewsArticleEntity>> =
        newsDao.getLatestByType(NewsContentType.ARTICLE.apiValue, limit)

    fun observeBookmarked(): Flow<List<NewsArticleEntity>> =
        newsDao.getBookmarked()

    fun observeArticle(cacheKey: String): Flow<NewsArticleEntity?> =
        newsDao.getByKeyFlow(cacheKey)

    fun observeCachedSources(): Flow<List<String>> =
        newsDao.getDistinctSources()

    suspend fun fetchAvailableSources(): List<String> = withContext(Dispatchers.IO) {
        runCatching {
            newsService.getInfo().newsSites
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
        }.getOrDefault(emptyList())
    }

    suspend fun refresh(
        type: NewsContentType,
        limit: Int = 20,
        search: String? = null,
        newsSite: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanSearch = search?.trim()?.takeIf { it.isNotEmpty() }
        val cleanSource = newsSite?.trim()?.takeIf { it.isNotEmpty() }
        val response = fetchPage(
            type = type,
            limit = limit,
            offset = 0,
            search = cleanSearch,
            newsSite = cleanSource
        )
        val entities = mapWithBookmarks(response, type)
        if (entities.isNotEmpty()) {
            newsDao.upsertAll(entities)
            if (cleanSearch == null && cleanSource == null) {
                newsDao.pruneUnbookmarked(type.apiValue, entities.map { it.cacheKey })
            }
        }
        response.next != null
    }

    suspend fun loadMore(
        type: NewsContentType,
        offset: Int,
        limit: Int = 20,
        search: String? = null,
        newsSite: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanSearch = search?.trim()?.takeIf { it.isNotEmpty() }
        val cleanSource = newsSite?.trim()?.takeIf { it.isNotEmpty() }
        val response = fetchPage(
            type = type,
            limit = limit,
            offset = offset,
            search = cleanSearch,
            newsSite = cleanSource
        )
        val entities = mapWithBookmarks(response, type)
        if (entities.isNotEmpty()) {
            newsDao.upsertAll(entities)
        }
        response.next != null
    }

    suspend fun fetchPostsForSource(
        type: NewsContentType,
        newsSite: String,
        limit: Int = 10
    ): List<NewsArticleEntity> = withContext(Dispatchers.IO) {
        val cleanSource = newsSite.trim()
        if (cleanSource.isEmpty()) return@withContext emptyList()
        val response = fetchPage(
            type = type,
            limit = limit,
            offset = 0,
            search = null,
            newsSite = cleanSource
        )
        mapWithBookmarks(response, type)
    }

    suspend fun cacheArticle(article: NewsArticleEntity) = withContext(Dispatchers.IO) {
        newsDao.upsertAll(listOf(article))
    }

    suspend fun toggleBookmark(cacheKey: String, isBookmarked: Boolean) = withContext(Dispatchers.IO) {
        newsDao.setBookmarked(cacheKey, isBookmarked)
    }

    private suspend fun fetchPage(
        type: NewsContentType,
        limit: Int,
        offset: Int,
        search: String?,
        newsSite: String?
    ): NewsListResponse = when (type) {
        NewsContentType.ARTICLE -> newsService.getArticles(
            limit = limit,
            offset = offset,
            search = search,
            newsSite = newsSite
        )
        NewsContentType.BLOG -> newsService.getBlogs(
            limit = limit,
            offset = offset,
            search = search,
            newsSite = newsSite
        )
        NewsContentType.REPORT -> newsService.getReports(
            limit = limit,
            offset = offset,
            search = search,
            newsSite = newsSite
        )
    }

    private suspend fun mapWithBookmarks(
        response: NewsListResponse,
        type: NewsContentType
    ): List<NewsArticleEntity> {
        val bookmarkedKeys = newsDao.getBookmarkedKeys().toSet()
        val now = System.currentTimeMillis()
        return response.results.map { dto ->
            val key = NewsArticleEntity.cacheKeyFor(type, dto.id)
            NewsArticleEntity.fromDto(
                dto = dto,
                contentType = type,
                isBookmarked = bookmarkedKeys.contains(key),
                cachedAtMillis = now
            )
        }
    }
}
