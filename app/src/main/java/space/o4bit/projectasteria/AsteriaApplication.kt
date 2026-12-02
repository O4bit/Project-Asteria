package space.o4bit.projectasteria

import android.app.Application
import android.os.Build
import androidx.room.Room
import androidx.work.Configuration
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import okhttp3.OkHttpClient
import space.o4bit.projectasteria.analytics.AnalyticsTracker
import space.o4bit.projectasteria.analytics.PlatformAnalyticsFactory
import space.o4bit.projectasteria.data.local.ApodDatabase
import space.o4bit.projectasteria.notifications.PlatformPushManager

class AsteriaApplication : Application(), Configuration.Provider, ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader {
        val httpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "ProjectAsteria/${BuildConfig.VERSION_NAME} (Android; +https:" + "/" + "/github.com/O4bit/Project-Asteria)")
                    .build()
                chain.proceed(request)
            }
            .build()
        return ImageLoader.Builder(this)
            .okHttpClient(httpClient)
            .memoryCache {
                MemoryCache.Builder(applicationContext)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.02)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(true)
            .components {
                add(GifDecoder.Factory())
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                }
            }
            .build()
    }

    val database: ApodDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            ApodDatabase::class.java,
            "apod_database"
        )
            .addMigrations(*ApodDatabase.ALL_MIGRATIONS)
            .build()
    }

    val sortingPreferences: space.o4bit.projectasteria.data.preferences.SortingPreferencesRepository by lazy {
        space.o4bit.projectasteria.data.preferences.SortingPreferencesRepository(applicationContext)
    }

    val reminderPreferences: space.o4bit.projectasteria.data.preferences.ReminderPreferencesRepository by lazy {
        space.o4bit.projectasteria.data.preferences.ReminderPreferencesRepository(applicationContext)
    }

    val backgroundPreferences: space.o4bit.projectasteria.data.preferences.BackgroundPreferencesRepository by lazy {
        space.o4bit.projectasteria.data.preferences.BackgroundPreferencesRepository(applicationContext)
    }

    val newsPreferences: space.o4bit.projectasteria.data.preferences.NewsPreferencesRepository by lazy {
        space.o4bit.projectasteria.data.preferences.NewsPreferencesRepository(applicationContext)
    }

    val analyticsTracker: AnalyticsTracker by lazy {
        PlatformAnalyticsFactory.create(applicationContext)
    }

    override fun onCreate() {
        super.onCreate()
        analyticsTracker
        PlatformPushManager.initialize(this)
        Coil.setImageLoader(newImageLoader())
        space.o4bit.projectasteria.util.DiagnosticLogger.initialize(this)
        space.o4bit.projectasteria.utils.WidgetPinningUtils.registerWidgetPreviews(this)
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            space.o4bit.projectasteria.util.DiagnosticLogger.log("CRASH", "Uncaught exception on thread ${thread.name}", throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
}
