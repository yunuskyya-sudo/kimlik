package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.KimlikIzApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Cihaz yeniden baslatildiginda, saat dilimi veya saat degistiginde tum hatirlaticilari yeniden planlar.
 */
class BootAndTimeZoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            RescheduleRemindersWorker.enqueueImmediate(context)
            val app = context.applicationContext as? KimlikIzApplication ?: return
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val schedules = app.container.reminderRepository.getEnabledSchedulesOnce()
                    app.container.reminderScheduler.rescheduleAll(schedules)
                    val prefs = app.container.preferencesStore.preferencesFlow.first()
                    app.container.reminderScheduler.scheduleTransitionReminders(
                        enabled1730 = prefs.transition1730Enabled,
                        enabled2230 = prefs.transition2230Enabled
                    )
                    app.container.reminderScheduler.scheduleEveningSmartReminder(
                        enabled = prefs.smartEveningReminderEnabled,
                        minuteOfDay = prefs.smartEveningReminderMinute
                    )
                    app.container.reminderScheduler.scheduleSundayWeeklySummary(
                        enabled = prefs.weeklySummaryEnabled
                    )
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
