package com.gameboost

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class GameBoostApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val ch = NotificationChannel(
            "gameboost", "GameBoost",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Cooling & sidebar" }
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(ch)
    }
}
