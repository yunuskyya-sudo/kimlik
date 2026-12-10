package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.KimlikIzApplication
import com.example.data.local.HabitLogStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Bildirim uzerindeki "Tamamlandi" ve "2 dk versiyonu yap" hizli eylem butonlarini isler.
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(NotificationHelper.EXTRA_HABIT_ID, -1L)
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1)
        if (habitId <= 0L) return

        val status = when (intent.action) {
            NotificationHelper.ACTION_COMPLETE_TWO_MIN -> HabitLogStatus.TWO_MINUTE
            else -> HabitLogStatus.FULL
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? KimlikIzApplication
                app?.container?.habitRepository?.completeHabitFromNotification(habitId, status)
                if (notifId > 0) {
                    NotificationManagerCompat.from(context).cancel(notifId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
