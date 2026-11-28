package space.o4bit.projectasteria.data.model.news

import com.squareup.moshi.Json

enum class NewsContentType(val apiValue: String, val label: String) {
    ARTICLE("article", "Articles"),
    BLOG("blog", "Blogs"),
    REPORT("report", "ISS Reports");

    companion object {
        fun fromApiValue(value: String?): NewsContentType =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: ARTICLE
    }
}

data class NewsListResponse(
    val count: Int = 0,
    val next: String? = null,
    val previous: String? = null,
    val results: List<NewsArticleDto> = emptyList()
)

data class NewsArticleDto(
    val id: Long,
    val title: String,
    val url: String,
    @param:Json(name = "image_url") val imageUrl: String? = null,
    @param:Json(name = "news_site") val newsSite: String = "",
    val summary: String = "",
    @param:Json(name = "published_at") val publishedAt: String = "",
    @param:Json(name = "updated_at") val updatedAt: String? = null,
    val featured: Boolean = false,
    val authors: List<NewsAuthorDto> = emptyList(),
    val launches: List<NewsLaunchRefDto> = emptyList()
)

data class NewsAuthorDto(
    val name: String = ""
)

data class NewsLaunchRefDto(
    @param:Json(name = "launch_id") val launchId: String = "",
    val provider: String? = null
)

data class NewsInfoResponse(
    val version: String? = null,
    @param:Json(name = "news_sites") val newsSites: List<String> = emptyList()
)
