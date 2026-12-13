package com.example.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.KimlikIzApplication
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class RescheduleRemindersWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? KimlikIzApplication ?: return Result.success()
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
        return Result.success()
    }

    companion object {
        private const val UNIQUE_ONE_TIME = "kimlik_iz_reschedule_now"
        private const val UNIQUE_PERIODIC = "kimlik_iz_daily_reschedule"

        fun enqueueImmediate(context: Context) {
            runCatching {
                val request = OneTimeWorkRequestBuilder<RescheduleRemindersWorker>().build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    UNIQUE_ONE_TIME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }

        fun ensureDailyPeriodic(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<RescheduleRemindersWorker>(12, TimeUnit.HOURS).build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}
