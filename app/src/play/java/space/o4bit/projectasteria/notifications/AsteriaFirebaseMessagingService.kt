package space.o4bit.projectasteria.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.data.preferences.NotificationPreferencesRepository
import space.o4bit.projectasteria.ui.components.SpaceNotificationBuilder

class AsteriaFirebaseMessagingService : FirebaseMessagingService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        scope.launch {
            val enabled = runCatching {
                NotificationPreferencesRepository(applicationContext).announcementsEnabled.first()
            }.getOrDefault(true)
            PlatformPushManager.setAnnouncementsEnabled(applicationContext, enabled)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = message.notification?.title?.takeIf { it.isNotBlank() }
            ?: data["title"]?.takeIf { it.isNotBlank() }
            ?: "Project Asteria Update"
        val body = message.notification?.body?.takeIf { it.isNotBlank() }
            ?: data["body"]?.takeIf { it.isNotBlank() }
            ?: return
        val imageUrl = message.notification?.imageUrl?.toString()?.takeIf { it.isNotBlank() }
            ?: data["image"]?.takeIf { it.isNotBlank() }
        val targetTab = data["target_tab"]?.takeIf { it.isNotBlank() }
        val targetUrl = data["url"]?.takeIf { it.isNotBlank() }

        scope.launch {
            val enabled = runCatching {
                NotificationPreferencesRepository(applicationContext).announcementsEnabled.first()
            }.getOrDefault(true)
            if (!enabled) return@launch
            SpaceNotificationBuilder.showAnnouncementNotification(
                context = applicationContext,
                title = title,
                body = body,
                imageUrl = imageUrl,
                targetTab = targetTab,
                targetUrl = targetUrl
            )
        }
    }
}
