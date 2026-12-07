package space.o4bit.projectasteria.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import space.o4bit.projectasteria.AsteriaApplication
import space.o4bit.projectasteria.MainActivity
import space.o4bit.projectasteria.R
import space.o4bit.projectasteria.data.local.SatelliteElementEntity
import space.o4bit.projectasteria.data.model.iss.IssPosition
import space.o4bit.projectasteria.data.model.satellite.SatelliteCatalog
import space.o4bit.projectasteria.data.model.satellite.SatelliteCategory
import space.o4bit.projectasteria.data.repository.IssRepository
import space.o4bit.projectasteria.data.repository.SatelliteRepository
import space.o4bit.projectasteria.data.satellite.OrbitalPropagator
import space.o4bit.projectasteria.ui.components.SpaceNotificationBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class IssAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                for (appWidgetId in appWidgetIds) {
                    updateWidget(context, appWidgetManager, appWidgetId)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error updating ISS widgets", e)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == AppWidgetManager.ACTION_APPWIDGET_UPDATE ||
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == ACTION_REFRESH
        ) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, IssAppWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (appWidgetIds.isNotEmpty()) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        for (id in appWidgetIds) {
                            updateWidget(context, appWidgetManager, id)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in onReceive updating ISS widgets", e)
                    } finally {
                        pendingResult?.finish()
                    }
                }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (appWidgetId in appWidgetIds) {
            SatelliteWidgetPreferences.removeWidgetConfig(context, appWidgetId)
        }
    }

    companion object {
        private const val TAG = "IssAppWidgetProvider"
        const val ACTION_REFRESH = "space.o4bit.projectasteria.widget.ACTION_REFRESH_ISS"

        fun updateWidgetById(context: Context, appWidgetId: Int) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    updateWidget(context, appWidgetManager, appWidgetId)
                } catch (e: Exception) {
                    Log.e(TAG, "Error updating satellite widget $appWidgetId", e)
                }
            }
        }

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, IssAppWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (appWidgetIds.isNotEmpty()) {
                CoroutineScope(Dispatchers.IO).launch {
                    for (id in appWidgetIds) {
                        updateWidget(context, appWidgetManager, id)
                    }
                }
            }
        }

        private suspend fun resolveElement(
            context: Context,
            noradId: Int,
            nowMillis: Long
        ): SatelliteElementEntity {
            val dao = (context.applicationContext as? AsteriaApplication)?.database?.satelliteElementDao()
            val cached = runCatching { dao?.getAllOnce() }.getOrNull().orEmpty()
            return cached.firstOrNull { it.noradId == noradId }
                ?: SatelliteCatalog.fallbackElements(nowMillis).firstOrNull { it.noradId == noradId }
                ?: SatelliteCatalog.fallbackElements(nowMillis).first { it.noradId == SatelliteWidgetPreferences.DEFAULT_NORAD_ID }
        }

        private suspend fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.iss_app_widget_layout)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(SpaceNotificationBuilder.EXTRA_TARGET_TAB, "iss")
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.iss_widget_root, openAppPendingIntent)

            val configIntent = Intent(context, SatelliteWidgetConfigActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val configPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 2000,
                configIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.iss_widget_btn_config, configPendingIntent)

            val refreshIntent = Intent(context, IssAppWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId + 1000,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.iss_widget_btn_refresh, refreshPendingIntent)

            val noradId = SatelliteWidgetPreferences.getSatelliteNoradId(context, appWidgetId)
            val nowMillis = System.currentTimeMillis()
            val element = resolveElement(context, noradId, nowMillis)
            val metadata = SatelliteCatalog.metadataFor(
                element.noradId,
                element.name,
                SatelliteCategory.fromId(element.category)
            )
            views.setTextViewText(R.id.iss_widget_title, metadata.displayName)
            val propagated = OrbitalPropagator.propagate(element, nowMillis, orbitSamples = 4)

            bindTelemetry(
                views = views,
                latitude = propagated.latitude,
                longitude = propagated.longitude,
                altitudeKm = propagated.altitudeKm,
                speedKms = propagated.velocityKms,
                statusLabel = "SYNCING",
                updatedLabel = "Live Telemetry"
            )
            val initialMap = IssWidgetMapRenderer.generateMapBitmap(
                context = context,
                widthPx = 720,
                heightPx = 360,
                issPosition = null,
                satelliteElement = element,
                nowMillis = nowMillis,
                isSunlitFallback = propagated.isSunlit
            )
            views.setImageViewBitmap(R.id.iss_widget_map_image, initialMap)

            withContext(Dispatchers.Main) {
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }

            if (element.noradId == SatelliteWidgetPreferences.DEFAULT_NORAD_ID) {
                try {
                    val position: IssPosition = IssRepository().getIssPosition()
                    val liveNowMillis = System.currentTimeMillis()
                    val isDaylight = position.visibility.equals("daylight", ignoreCase = true)
                    val speedKms = position.velocity / 3600.0
                    val updatedTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(liveNowMillis))

                    val liveMap = IssWidgetMapRenderer.generateMapBitmap(
                        context = context,
                        widthPx = 720,
                        heightPx = 360,
                        issPosition = position,
                        satelliteElement = element,
                        nowMillis = liveNowMillis,
                        isSunlitFallback = isDaylight
                    )
                    views.setImageViewBitmap(R.id.iss_widget_map_image, liveMap)
                    bindTelemetry(
                        views = views,
                        latitude = position.latitude,
                        longitude = position.longitude,
                        altitudeKm = position.altitude,
                        speedKms = speedKms,
                        statusLabel = if (isDaylight) "DAYLIGHT" else "ECLIPSE",
                        updatedLabel = "Updated $updatedTime"
                    )
                    withContext(Dispatchers.Main) {
                        appWidgetManager.updateAppWidget(appWidgetId, views)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to fetch live ISS telemetry, keeping propagated orbit", e)
                    val fallbackTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
                    bindTelemetry(
                        views = views,
                        latitude = propagated.latitude,
                        longitude = propagated.longitude,
                        altitudeKm = propagated.altitudeKm,
                        speedKms = propagated.velocityKms,
                        statusLabel = "ORBIT EST",
                        updatedLabel = "Orbit est • $fallbackTime"
                    )
                    withContext(Dispatchers.Main) {
                        appWidgetManager.updateAppWidget(appWidgetId, views)
                    }
                }
            } else {
                val dao = (context.applicationContext as? AsteriaApplication)?.database?.satelliteElementDao()
                if (dao != null) {
                    runCatching { SatelliteRepository(dao).refreshIfStale(force = false) }
                }
                val liveNowMillis = System.currentTimeMillis()
                val freshest = resolveElement(context, noradId, liveNowMillis)
                val liveState = OrbitalPropagator.propagate(freshest, liveNowMillis, orbitSamples = 4)
                val updatedTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(liveNowMillis))
                val refreshedMap = IssWidgetMapRenderer.generateMapBitmap(
                    context = context,
                    widthPx = 720,
                    heightPx = 360,
                    issPosition = null,
                    satelliteElement = freshest,
                    nowMillis = liveNowMillis,
                    isSunlitFallback = liveState.isSunlit
                )
                views.setImageViewBitmap(R.id.iss_widget_map_image, refreshedMap)
                bindTelemetry(
                    views = views,
                    latitude = liveState.latitude,
                    longitude = liveState.longitude,
                    altitudeKm = liveState.altitudeKm,
                    speedKms = liveState.velocityKms,
                    statusLabel = if (liveState.isSunlit) "DAYLIGHT" else "ECLIPSE",
                    updatedLabel = "Updated $updatedTime"
                )
                withContext(Dispatchers.Main) {
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }

        private fun bindTelemetry(
            views: RemoteViews,
            latitude: Double,
            longitude: Double,
            altitudeKm: Double,
            speedKms: Double,
            statusLabel: String,
            updatedLabel: String
        ) {
            val latHemisphere = if (latitude >= 0.0) "N" else "S"
            val lonHemisphere = if (longitude >= 0.0) "E" else "W"
            views.setTextViewText(
                R.id.iss_widget_lat,
                String.format(Locale.US, "%.2f° %s", abs(latitude), latHemisphere)
            )
            views.setTextViewText(
                R.id.iss_widget_lon,
                String.format(Locale.US, "%.2f° %s", abs(longitude), lonHemisphere)
            )
            views.setTextViewText(
                R.id.iss_widget_alt,
                String.format(Locale.US, "%.0f km", altitudeKm)
            )
            views.setTextViewText(
                R.id.iss_widget_speed,
                String.format(Locale.US, "%.2f km/s", speedKms)
            )
            views.setTextViewText(R.id.iss_widget_status, statusLabel)
            views.setTextViewText(R.id.iss_widget_updated, updatedLabel)
        }
    }
}
