package space.o4bit.projectasteria.notifications

import android.content.Context
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import space.o4bit.projectasteria.data.preferences.NotificationPreferencesRepository
import space.o4bit.projectasteria.ui.components.SpaceNotificationBuilder

object PlatformPushManager {
    const val isSupported = true
    const val TOPIC_UPDATES = "asteria_updates"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        SpaceNotificationBuilder.ensureChannels(appContext)
        scope.launch {
            val enabled = runCatching {
                NotificationPreferencesRepository(appContext).announcementsEnabled.first()
            }.getOrDefault(true)
            setAnnouncementsEnabled(appContext, enabled)
        }
    }

    fun setAnnouncementsEnabled(context: Context, enabled: Boolean) {
        runCatching {
            val messaging = FirebaseMessaging.getInstance()
            if (enabled) {
                messaging.subscribeToTopic(TOPIC_UPDATES)
            } else {
                messaging.unsubscribeFromTopic(TOPIC_UPDATES)
            }
        }
    }

    fun fetchToken(onResult: (String?) -> Unit) {
        runCatching {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(task.result)
                } else {
                    onResult(null)
                }
            }
        }.onFailure {
            onResult(null)
        }
    }
}
