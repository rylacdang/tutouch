package com.tutouch.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class TuTouchApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_HID_CONNECTION,
            getString(R.string.notification_channel_hid_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_hid_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_HID_CONNECTION = "tutouch_hid_connection"
    }
}
