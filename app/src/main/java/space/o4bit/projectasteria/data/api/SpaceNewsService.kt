package space.o4bit.projectasteria.data.api

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import space.o4bit.projectasteria.BuildConfig
import space.o4bit.projectasteria.data.model.news.NewsInfoResponse
import space.o4bit.projectasteria.data.model.news.NewsListResponse
import java.util.concurrent.TimeUnit

interface SpaceNewsService {
    @GET("articles/")
    suspend fun getArticles(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("search") search: String? = null,
        @Query("news_site") newsSite: String? = null,
        @Query("ordering") ordering: String = "-published_at"
    ): NewsListResponse

    @GET("blogs/")
    suspend fun getBlogs(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("search") search: String? = null,
        @Query("news_site") newsSite: String? = null,
        @Query("ordering") ordering: String = "-published_at"
    ): NewsListResponse

    @GET("reports/")
    suspend fun getReports(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("search") search: String? = null,
        @Query("news_site") newsSite: String? = null,
        @Query("ordering") ordering: String = "-published_at"
    ): NewsListResponse

    @GET("info/")
    suspend fun getInfo(): NewsInfoResponse

    companion object {
        private const val BASE_URL = "https://api.spaceflightnewsapi.net/v4/"

        fun create(): SpaceNewsService {
            val logger = HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            }
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .addHeader("User-Agent", "AsteriaSpaceApp/1.0 (Android)")
                        .build()
                    chain.proceed(request)
                }
                .addInterceptor(logger)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SpaceNewsService::class.java)
        }
    }
}
