package space.o4bit.projectasteria.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import space.o4bit.projectasteria.data.model.news.NewsArticleDto
import space.o4bit.projectasteria.data.model.news.NewsContentType
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZonedDateTime

@Entity(
    tableName = "news_articles",
    indices = [
        Index(value = ["contentType", "publishedAtMillis"]),
        Index(value = ["isBookmarked"])
    ]
)
data class NewsArticleEntity(
    @PrimaryKey
    val cacheKey: String,
    val articleId: Long,
    val contentType: String,
    val title: String,
    val url: String,
    val imageUrl: String?,
    val newsSite: String,
    val summary: String,
    val publishedAt: String,
    val publishedAtMillis: Long,
    val updatedAt: String?,
    val featured: Boolean,
    val authorsSummary: String,
    val relatedLaunchId: String?,
    val isBookmarked: Boolean = false,
    val cachedAtMillis: Long
) {
    companion object {
        fun cacheKeyFor(contentType: NewsContentType, id: Long): String =
            "${contentType.apiValue}_$id"

        fun parseIsoMillis(raw: String?): Long {
            if (raw.isNullOrBlank()) return 0L
            return runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
                ?: runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
                ?: runCatching { ZonedDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
                ?: 0L
        }

        fun fromDto(
            dto: NewsArticleDto,
            contentType: NewsContentType,
            isBookmarked: Boolean = false,
            cachedAtMillis: Long = System.currentTimeMillis()
        ): NewsArticleEntity {
            val authorsSummary = dto.authors
                .map { it.name.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(", ")
            val relatedLaunchId = dto.launches
                .firstOrNull { it.launchId.isNotBlank() }
                ?.launchId
            return NewsArticleEntity(
                cacheKey = cacheKeyFor(contentType, dto.id),
                articleId = dto.id,
                contentType = contentType.apiValue,
                title = dto.title,
                url = dto.url,
                imageUrl = dto.imageUrl?.takeIf { it.isNotBlank() },
                newsSite = dto.newsSite,
                summary = dto.summary,
                publishedAt = dto.publishedAt,
                publishedAtMillis = parseIsoMillis(dto.publishedAt),
                updatedAt = dto.updatedAt,
                featured = dto.featured,
                authorsSummary = authorsSummary,
                relatedLaunchId = relatedLaunchId,
                isBookmarked = isBookmarked,
                cachedAtMillis = cachedAtMillis
            )
        }
    }
}
