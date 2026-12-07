package space.o4bit.projectasteria

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.data.preferences.NotificationPreferencesRepository
import space.o4bit.projectasteria.data.worker.DailySpaceWorker
import space.o4bit.projectasteria.data.worker.NewsSourceNotificationWorker
import space.o4bit.projectasteria.ui.AsteriaApp
import space.o4bit.projectasteria.ui.components.BackgroundShuffle
import space.o4bit.projectasteria.ui.components.SpaceNotificationBuilder
import space.o4bit.projectasteria.ui.theme.ThemedApp
import space.o4bit.projectasteria.widget.LaunchAppWidgetProvider
import space.o4bit.projectasteria.widget.WidgetClickReceiver

class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val activeLaunchIdState = mutableStateOf<String?>(null)
    private val activeNewsCacheKeyState = mutableStateOf<String?>(null)
    private val activeTargetTabState = mutableStateOf<String?>(null)
    private val activeTargetUrlState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) BackgroundShuffle.beginLaunch()
        if (resources.configuration.smallestScreenWidthDp < 600) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        applyIntentExtras(intent)
        lifecycleScope.launch(Dispatchers.IO) {
            val prefs = NotificationPreferencesRepository(applicationContext)
            if (prefs.dailyNotificationsEnabled.first()) {
                DailySpaceWorker.schedule(applicationContext)
            }
            NewsSourceNotificationWorker.syncSchedule(applicationContext)
        }
        dismissNotificationIfRequested(intent)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            ThemedApp {
                val openFullscreen = intentOpensFullscreen(intent)
                AsteriaApp(
                    openDirectlyFromNotification = openFullscreen,
                    initialLaunchId = activeLaunchIdState.value,
                    onLaunchIdHandled = { activeLaunchIdState.value = null },
                    initialNewsCacheKey = activeNewsCacheKeyState.value,
                    onNewsCacheKeyHandled = { activeNewsCacheKeyState.value = null },
                    initialTargetTab = activeTargetTabState.value,
                    onTargetTabHandled = { activeTargetTabState.value = null },
                    initialTargetUrl = activeTargetUrlState.value,
                    onTargetUrlHandled = { activeTargetUrlState.value = null },
                    onRequestNotificationPermission = ::requestNotificationPermission
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dismissNotificationIfRequested(intent)
        applyIntentExtras(intent)
    }

    private fun applyIntentExtras(intent: Intent?) {
        intent ?: return
        intent.getStringExtra(LaunchAppWidgetProvider.EXTRA_LAUNCH_ID)?.let {
            activeLaunchIdState.value = it
        }
        intent.getStringExtra(SpaceNotificationBuilder.EXTRA_NEWS_CACHE_KEY)?.let {
            activeNewsCacheKeyState.value = it
        }
        intent.getStringExtra(SpaceNotificationBuilder.EXTRA_TARGET_TAB)?.let {
            activeTargetTabState.value = it
        }
        intent.getStringExtra(SpaceNotificationBuilder.EXTRA_TARGET_URL)?.let {
            activeTargetUrlState.value = it
        }
    }

    override fun onPause() {
        super.onPause()
        if (intent?.getBooleanExtra(WidgetClickReceiver.EXTRA_FROM_WIDGET, false) == true) {
            @Suppress("DEPRECATION")
            overridePendingTransition(
                R.anim.widget_open_enter,
                R.anim.widget_open_exit
            )
        }
    }

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                }
                else -> {
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    private fun dismissNotificationIfRequested(intent: Intent?) {
        if (intent?.getBooleanExtra("DISMISS_NOTIFICATION", false) == true) {
            val notificationId = intent.getIntExtra("NOTIFICATION_ID", 0)
            if (notificationId > 0) {
                val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(notificationId)
            }
        }
    }

    private fun intentOpensFullscreen(intent: Intent?): Boolean =
        intent?.getBooleanExtra("OPEN_FULLSCREEN", false) == true ||
            (intent?.data?.scheme == "asteria" && intent.data?.host == "image")
}
