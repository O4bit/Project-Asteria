package space.o4bit.projectasteria.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsArticleDao {
    @Query("SELECT * FROM news_articles WHERE contentType = :contentType ORDER BY publishedAtMillis DESC")
    fun getByType(contentType: String): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles WHERE contentType = :contentType ORDER BY publishedAtMillis DESC LIMIT :limit")
    fun getLatestByType(contentType: String, limit: Int): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles WHERE isBookmarked = 1 ORDER BY publishedAtMillis DESC")
    fun getBookmarked(): Flow<List<NewsArticleEntity>>

    @Query("SELECT cacheKey FROM news_articles WHERE isBookmarked = 1")
    suspend fun getBookmarkedKeys(): List<String>

    @Query("SELECT * FROM news_articles WHERE cacheKey = :cacheKey LIMIT 1")
    fun getByKeyFlow(cacheKey: String): Flow<NewsArticleEntity?>

    @Query("SELECT * FROM news_articles WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getByKey(cacheKey: String): NewsArticleEntity?

    @Query("SELECT DISTINCT newsSite FROM news_articles WHERE newsSite != '' ORDER BY newsSite ASC")
    fun getDistinctSources(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(articles: List<NewsArticleEntity>)

    @Query("UPDATE news_articles SET isBookmarked = :isBookmarked WHERE cacheKey = :cacheKey")
    suspend fun setBookmarked(cacheKey: String, isBookmarked: Boolean)

    @Query("DELETE FROM news_articles WHERE contentType = :contentType AND isBookmarked = 0 AND cacheKey NOT IN (:keepKeys)")
    suspend fun pruneUnbookmarked(contentType: String, keepKeys: List<String>)
}
