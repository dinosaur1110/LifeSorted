package com.lifesorted.app.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lifesorted.app.MainActivity
import com.lifesorted.app.R
import com.lifesorted.app.core.util.ReminderMessage

object NotificationHelper {

    const val CHANNEL_ID_BILLING = "billing_reminders"

    fun ensureChannelsCreated(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID_BILLING,
            "Billing & Dues Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Cycle-end settlement reminders and scheduled personal due reminders"
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postBillingReminder(context: Context, message: ReminderMessage): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannelsCreated(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            message.notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_BILLING)
            .setSmallIcon(R.drawable.ic_notification_drop)
            .setContentTitle(message.title)
            .setContentText(message.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(message.notificationId, notification)
        return true
    }
}
