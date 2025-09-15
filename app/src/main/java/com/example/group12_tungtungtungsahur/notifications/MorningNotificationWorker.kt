package com.example.group12_tungtungtungsahur.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.group12_tungtungtungsahur.MainActivity
import kotlin.random.Random

class MorningNotificationWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    private val tips = listOf(
        "Remember to bring a reusable bottle today! 💧",
        "Turn off unused lights to save electricity! 💡",
        "Recycle your plastic waste properly ♻️",
        "Use public transport or bike to reduce emissions 🚴",
        "Bring your own bag to avoid single-use plastics 🛍️",
        "Save water while brushing your teeth 🪥💧",
        "Plant a tree or water your plants today 🌳",
        "Avoid food waste: plan your meals 🥗",
        "Switch to energy-saving appliances ⚡",
        "Support local sustainable products 🛒"
    )

    override fun doWork(): Result {

        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channelId = "daily_tip_channel"
        val channelName = "Daily Tips"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Pick a random tip
        val tip = tips[Random.nextInt(tips.size)]

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle("🌱 Daily Eco Tip")
            .setContentText(tip)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1001, notification)
        return Result.success()
    }
}
