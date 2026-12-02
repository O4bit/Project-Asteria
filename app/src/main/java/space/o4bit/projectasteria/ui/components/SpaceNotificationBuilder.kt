package space.o4bit.projectasteria.ui.components

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.toColorInt
import androidx.core.net.toUri
import coil.Coil
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import space.o4bit.projectasteria.MainActivity
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.data.local.NewsArticleEntity
import space.o4bit.projectasteria.data.model.EnhancedAstronomyPicture

object SpaceNotificationBuilder {
    private const val CHANNEL_ID = "space_discovery_channel"
    private const val LAUNCH_CHANNEL_ID = "launch_reminders"
    const val NEWS_CHANNEL_ID = "space_news_alerts"
    const val ANNOUNCEMENTS_CHANNEL_ID = "asteria_announcements"

    const val EXTRA_NEWS_CACHE_KEY = "EXTRA_NEWS_CACHE_KEY"
    const val EXTRA_TARGET_TAB = "target_tab"
    const val EXTRA_TARGET_URL = "url"

    private val PRIMARY_COLOR = "#00B0FF".toColorInt()

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(NotificationManager::class.java) ?: return

            val apodChannel = NotificationChannel(CHANNEL_ID, "APOD Updates", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Daily Astronomy Pictures"
                enableLights(true)
                lightColor = PRIMARY_COLOR
                enableVibration(true)
                setShowBadge(true)
            }
            val launchChannel = NotificationChannel(LAUNCH_CHANNEL_ID, "Launch Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Reminders for scheduled orbital launches"
                enableLights(true)
                lightColor = PRIMARY_COLOR
                enableVibration(true)
                setShowBadge(true)
            }
            val newsChannel = NotificationChannel(NEWS_CHANNEL_ID, "Space News Alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "New stories from your followed space news publishers"
                enableLights(true)
                lightColor = PRIMARY_COLOR
                enableVibration(true)
                setShowBadge(true)
            }
            val announcementsChannel = NotificationChannel(ANNOUNCEMENTS_CHANNEL_ID, "Updates & Announcements", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "New features, major releases, and mission highlights"
                enableLights(true)
                lightColor = PRIMARY_COLOR
                enableVibration(true)
                setShowBadge(true)
            }

            notificationManager.createNotificationChannels(
                listOf(apodChannel, launchChannel, newsChannel, announcementsChannel)
            )
        }
    }

    private fun hasPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun showAstronomyNotification(
        context: Context,
        enhancedPicture: EnhancedAstronomyPicture,
        customNotificationId: Int? = null
    ) {
        try {
            ensureChannels(context)
            if (!hasPermission(context)) return
            val notificationId = customNotificationId ?: ((System.currentTimeMillis() % 100000).toInt() + 10)
            val intent = Intent(context, MainActivity::class.java).apply {
                setPackage(context.packageName)
                component = ComponentName(context, MainActivity::class.java)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                action = Intent.ACTION_VIEW
                data = "asteria://image/${enhancedPicture.astronomyPicture.date}".toUri()
                putExtra("ASTRONOMY_PICTURE_DATE", enhancedPicture.astronomyPicture.date)
                putExtra("OPEN_FULLSCREEN", enhancedPicture.astronomyPicture.mediaType == "video")
            }
            val pendingIntent = PendingIntent.getActivity(
                context, notificationId, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val apod = enhancedPicture.astronomyPicture
            val title = apod.title
            val cleanExplanation = space.o4bit.projectasteria.utils.TextUtils.stripHtml(apod.explanation)
            val snippet = if (cleanExplanation.length > 100) cleanExplanation.take(100) + "..." else cleanExplanation
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_asteria)
                .setContentTitle("Today's Space Discovery")
                .setContentText(title)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setColor(PRIMARY_COLOR)
                .setColorized(true)
                .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            if (apod.mediaType == "video") {
                builder.setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText("$title\n\n$snippet")
                )
            } else {
                val imageUrl = apod.url
                val imageBitmap = if (imageUrl != null) loadImageBitmap(context, imageUrl) else null
                if (imageBitmap != null) {
                    builder.setLargeIcon(imageBitmap)
                    builder.setStyle(
                        NotificationCompat.BigPictureStyle()
                            .bigPicture(imageBitmap)
                            .bigLargeIcon(null as Bitmap?)
                            .setBigContentTitle(title)
                            .setSummaryText(snippet)
                    )
                } else {
                    builder.setStyle(
                        NotificationCompat.BigTextStyle()
                            .bigText(snippet)
                    )
                }
                val viewIntent = Intent(context, MainActivity::class.java).apply {
                    setPackage(context.packageName)
                    component = ComponentName(context, MainActivity::class.java)
                    action = Intent.ACTION_VIEW
                    data = "asteria://image/${apod.date}".toUri()
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    putExtra("VIEW_FULL_IMAGE", true)
                    putExtra("ASTRONOMY_PICTURE_DATE", apod.date)
                    putExtra("OPEN_FULLSCREEN", true)
                    putExtra("DISMISS_NOTIFICATION", true)
                    putExtra("NOTIFICATION_ID", notificationId)
                }
                val viewPendingIntent = PendingIntent.getActivity(
                    context, notificationId + 1, viewIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                builder.addAction(
                    NotificationCompat.Action.Builder(
                        IconCompat.createWithResource(context, R.drawable.arrowback),
                        "View Full Image",
                        viewPendingIntent
                    ).build()
                )
            }
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (e: Exception) {
            android.util.Log.e("SpaceNotificationBuilder", "Failed to post astronomy notification", e)
        }
    }

    suspend fun showNewsSourceNotification(
        context: Context,
        article: NewsArticleEntity
    ) {
        try {
            ensureChannels(context)
            if (!hasPermission(context)) return
            val notificationId = article.cacheKey.hashCode()
            val intent = Intent(context, MainActivity::class.java).apply {
                setPackage(context.packageName)
                component = ComponentName(context, MainActivity::class.java)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_NEWS_CACHE_KEY, article.cacheKey)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val snippet = article.summary.trim().take(140).let {
                if (article.summary.trim().length > 140) "$it..." else it
            }
            val builder = NotificationCompat.Builder(context, NEWS_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_asteria)
                .setContentTitle("${article.newsSite}: ${article.title}")
                .setContentText(snippet.ifBlank { article.title })
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setColor(PRIMARY_COLOR)

            val imageBitmap = article.imageUrl?.takeIf { it.isNotBlank() }?.let { loadImageBitmap(context, it) }
            if (imageBitmap != null) {
                builder.setLargeIcon(imageBitmap)
                builder.setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(imageBitmap)
                        .bigLargeIcon(null as Bitmap?)
                        .setBigContentTitle(article.title)
                        .setSummaryText(article.newsSite)
                )
            } else if (snippet.isNotBlank()) {
                builder.setStyle(NotificationCompat.BigTextStyle().bigText(snippet))
            }

            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (e: Exception) {
            android.util.Log.e("SpaceNotificationBuilder", "Failed to post news notification", e)
        }
    }

    suspend fun showAnnouncementNotification(
        context: Context,
        title: String,
        body: String,
        imageUrl: String? = null,
        targetTab: String? = null,
        targetUrl: String? = null
    ) {
        try {
            ensureChannels(context)
            if (!hasPermission(context)) return
            val notificationId = ((System.currentTimeMillis() % 100000).toInt() + 2000)
            val intent = Intent(context, MainActivity::class.java).apply {
                setPackage(context.packageName)
                component = ComponentName(context, MainActivity::class.java)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (!targetTab.isNullOrBlank()) putExtra(EXTRA_TARGET_TAB, targetTab)
                if (!targetUrl.isNullOrBlank()) putExtra(EXTRA_TARGET_URL, targetUrl)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val builder = NotificationCompat.Builder(context, ANNOUNCEMENTS_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_asteria)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setColor(PRIMARY_COLOR)

            val bitmap = imageUrl?.takeIf { it.isNotBlank() }?.let { loadImageBitmap(context, it) }
            if (bitmap != null) {
                builder.setLargeIcon(bitmap)
                builder.setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(bitmap)
                        .bigLargeIcon(null as Bitmap?)
                        .setBigContentTitle(title)
                        .setSummaryText(body)
                )
            } else {
                builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
            }

            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (e: Exception) {
            android.util.Log.e("SpaceNotificationBuilder", "Failed to post announcement notification", e)
        }
    }

    private suspend fun loadImageBitmap(context: Context, imageUrl: String): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                withTimeoutOrNull(4000) {
                    val loader = Coil.imageLoader(context)
                    val request = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .allowHardware(false)
                        .build()
                    val result = loader.execute(request)
                    result.drawable?.toBitmap()
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    fun showLaunchReminderNotification(context: Context, launchName: String, launchId: String) {
        try {
            if (!hasPermission(context)) return
            ensureChannels(context)
            val intent = Intent(context, MainActivity::class.java).apply {
                setPackage(context.packageName)
                component = ComponentName(context, MainActivity::class.java)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                launchId.hashCode(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val builder = NotificationCompat.Builder(context, LAUNCH_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_asteria)
                .setContentTitle("Upcoming Launch!")
                .setContentText("$launchName is launching soon!")
                .setStyle(NotificationCompat.BigTextStyle().bigText("Get ready! $launchName is launching within 15 minutes! Open app for live timer."))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setColor(PRIMARY_COLOR)
                .setContentIntent(pendingIntent)
            NotificationManagerCompat.from(context).notify(launchId.hashCode(), builder.build())
        } catch (e: Exception) {
            android.util.Log.e("SpaceNotificationBuilder", "Failed to post launch notification", e)
        }
    }
}
