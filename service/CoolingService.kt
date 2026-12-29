package com.gameboost.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.gameboost.data.AppSettings
import com.gameboost.engine.CoolingEngine
import kotlinx.coroutines.*

class CoolingService : Service() {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        startForeground(1001, buildNotification("AI Cooling active"))
        CoolingEngine.start(this, scope)
        CoolingEngine.onStateChange = { temp, throttling ->
            val text = "Temp ${"%.1f".format(temp)}°C · ${if (throttling) "Throttled" else "Normal"}"
            val nm = getSystemService(NotificationManager::class.java)
            nm.notify(1001, buildNotification(text))
        }
    }

    private fun buildNotification(text: String): Notification {
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, com.gameboost.MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, "gameboost")
            .setContentTitle("GameBoost Cooling")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        CoolingEngine.stop()
        CoolingEngine.onStateChange = null
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
