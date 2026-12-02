package space.o4bit.projectasteria.data.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.data.model.news.NewsContentType
import space.o4bit.projectasteria.data.preferences.NewsPreferencesRepository
import space.o4bit.projectasteria.data.preferences.NotificationPreferencesRepository
import space.o4bit.projectasteria.data.repository.SpaceNewsRepository
import space.o4bit.projectasteria.ui.components.SpaceNotificationBuilder
import java.util.concurrent.TimeUnit

class NewsSourceNotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AsteriaApplication ?: return Result.success()
        val newsPrefs = app.newsPreferences
        val subscribedSources = newsPrefs.notifiedSources.first()
        if (subscribedSources.isEmpty()) return Result.success()

        val lastSeenMap = newsPrefs.lastNotifiedArticleIds.first()
        val repo = SpaceNewsRepository(app.database.newsArticleDao())

        for (source in subscribedSources) {
            val latest = runCatching {
                repo.fetchPostsForSource(
                    type = NewsContentType.ARTICLE,
                    newsSite = source,
                    limit = 5
                )
            }.getOrNull().orEmpty()

            if (latest.isEmpty()) continue
            val newestId = latest.maxOf { it.articleId }
            val previousId = lastSeenMap.entries
                .firstOrNull { it.key.equals(source, ignoreCase = true) }
                ?.value
                ?.toLong()

            if (previousId == null) {
                newsPrefs.updateLastNotifiedArticleId(source, newestId.toInt())
                continue
            }

            val newPosts = latest
                .filter { it.articleId > previousId }
                .sortedBy { it.articleId }
                .takeLast(MAX_NOTIFICATIONS_PER_SOURCE)

            for (post in newPosts) {
                repo.cacheArticle(post)
                SpaceNotificationBuilder.showNewsSourceNotification(applicationContext, post)
            }

            if (newestId > previousId) {
                newsPrefs.updateLastNotifiedArticleId(source, newestId.toInt())
            }
        }

        return Result.success()
    }

    companion object {
        const val WORK_NAME = "news_source_notifications"
        private const val MAX_NOTIFICATIONS_PER_SOURCE = 3

        suspend fun syncSchedule(context: Context) {
            val appContext = context.applicationContext
            val newsPrefs = NewsPreferencesRepository(appContext)
            val subscribed = newsPrefs.notifiedSources.first()
            val workManager = WorkManager.getInstance(appContext)

            if (subscribed.isEmpty()) {
                workManager.cancelUniqueWork(WORK_NAME)
                return
            }

            val wifiOnly = NotificationPreferencesRepository(appContext).wifiOnlyPrefetch.first()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<NewsSourceNotificationWorker>(
                repeatInterval = 15,
                repeatIntervalTimeUnit = TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
