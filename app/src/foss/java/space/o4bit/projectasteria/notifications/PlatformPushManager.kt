package space.o4bit.projectasteria.notifications

import android.content.Context

object PlatformPushManager {
    const val isSupported = false

    fun initialize(context: Context) {
    }

    fun setAnnouncementsEnabled(context: Context, enabled: Boolean) {
    }

    fun fetchToken(onResult: (String?) -> Unit) {
        onResult(null)
    }
}
