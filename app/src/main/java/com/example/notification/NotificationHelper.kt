package com.example.notification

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
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_HABITS = "kimlik_iz_habits"
    const val CHANNEL_AWARENESS = "kimlik_iz_awareness"

    const val EXTRA_DEEP_LINK_DEST = "extra_deep_link_dest"
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_ACTION_TYPE = "extra_action_type"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    const val DEST_TODAY = "today"
    const val DEST_AWARENESS = "awareness"
    const val DEST_PROTOCOL = "protocol"

    const val ACTION_COMPLETE_FULL = "com.example.action.COMPLETE_FULL"
    const val ACTION_COMPLETE_TWO_MIN = "com.example.action.COMPLETE_TWO_MIN"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val habitChannel = NotificationChannel(
                CHANNEL_HABITS,
                context.getString(R.string.notif_channel_habits_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_habits_desc)
                enableVibration(true)
            }

            val awarenessChannel = NotificationChannel(
                CHANNEL_AWARENESS,
                context.getString(R.string.notif_channel_awareness_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_awareness_desc)
                enableVibration(true)
            }

            manager.createNotificationChannel(habitChannel)
            manager.createNotificationChannel(awarenessChannel)
        }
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

    fun showHabitReminder(
        context: Context,
        habitId: Long,
        habitTitle: String,
        twoMinuteText: String,
        cueHint: String
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val notificationId = (20_000 + habitId).toInt()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_DEST, DEST_TODAY)
            putExtra(EXTRA_HABIT_ID, habitId)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_COMPLETE_FULL
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val donePending = PendingIntent.getBroadcast(
            context,
            notificationId + 1000,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val twoMinIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_COMPLETE_TWO_MIN
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val twoMinPending = PendingIntent.getBroadcast(
            context,
            notificationId + 2000,
            twoMinIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = buildString {
            if (cueHint.isNotBlank()) append(cueHint).append(" • ")
            if (twoMinuteText.isNotBlank()) {
                append("2 dk adımı: ").append(twoMinuteText)
            } else {
                append("Kimliğine +1 oy vermek için küçük bir adım at.")
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_HABITS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(habitTitle)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, context.getString(R.string.notif_action_done), donePending)
            .addAction(0, context.getString(R.string.notif_action_two_min), twoMinPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun showAwarenessReminder(context: Context, customPrompt: String? = null) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val notificationId = 10_001

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_DEST, DEST_AWARENESS)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = customPrompt?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.notif_awareness_body)

        val notification = NotificationCompat.Builder(context, CHANNEL_AWARENESS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.notif_awareness_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, context.getString(R.string.notif_action_record), openPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun showTransitionReminder(context: Context, isEveningExit: Boolean) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val notificationId = if (isEveningExit) 30_173 else 30_223

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_DEST, DEST_PROTOCOL)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isEveningExit) {
            "17:30 Alan Değişimi Vakti"
        } else {
            "22:30 Dijital Kapanış & Ayna"
        }
        val body = if (isEveningExit) {
            "Masa başından kalk, ekranı bırak ve 2 dakikalık adımla dışarı çık — akşam çöküşünü kır."
        } else {
            "Telefonu yatağın uzağına koy, 2 dakika Hesap Verebilirlik Aynası yap ve dingin uykuya geç."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_HABITS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Protokolü Aç", openPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
