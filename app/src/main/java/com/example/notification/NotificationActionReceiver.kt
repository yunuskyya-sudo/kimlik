package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.KimlikIzApplication
import com.example.data.local.HabitLogStatus
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Bildirim uzerindeki hizli tamamlama butonlarini ve Android 14+ kaydirma korumasini isler:
 * Deger girilmeden kaydirilan kalici bildirimler aninda yeniden gosterilir.
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val habitId = intent.getLongExtra(NotificationHelper.EXTRA_HABIT_ID, -1L)
        val attempt = intent.getIntExtra(NotificationHelper.EXTRA_ATTEMPT_COUNT, 1)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? KimlikIzApplication ?: return@launch
                when (action) {
                    NotificationHelper.ACTION_COMPLETE_FULL,
                    NotificationHelper.ACTION_COMPLETE_TWO_MIN -> {
                        if (habitId <= 0L) return@launch
                        val status = if (action == NotificationHelper.ACTION_COMPLETE_TWO_MIN) {
                            HabitLogStatus.TWO_MINUTE
                        } else {
                            HabitLogStatus.FULL
                        }
                        app.container.habitRepository.completeHabitFromNotification(habitId, status)
                        NotificationHelper.cancelHabitReminderAndRepeat(context, habitId)
                    }

                    NotificationHelper.ACTION_HABIT_NOTIF_DISMISSED -> {
                        if (habitId <= 0L) return@launch
                        val prefs = app.container.preferencesStore.preferencesFlow.first()
                        if (!prefs.persistentRepeatNotificationsEnabled) return@launch
                        val today = LocalDayHelper.todayEpochDay()
                        val todayLog = app.container.database.habitDao().getLogForDate(habitId, today)
                        val habit = app.container.habitRepository.getHabitById(habitId)
                        if (todayLog == null && habit != null && !habit.isArchived) {
                            NotificationHelper.showHabitReminder(
                                context = context,
                                habitId = habit.id,
                                habitTitle = habit.title,
                                twoMinuteText = habit.twoMinuteVersion,
                                cueHint = habit.cueLocation,
                                attemptCount = attempt,
                                persistent = true
                            )
                        }
                    }

                    NotificationHelper.ACTION_AWARENESS_NOTIF_DISMISSED -> {
                        val prefs = app.container.preferencesStore.preferencesFlow.first()
                        if (!prefs.persistentRepeatNotificationsEnabled) return@launch
                        val sinceMillis = intent.getLongExtra(NotificationHelper.EXTRA_SINCE_MILLIS, 0L)
                        val prompt = intent.getStringExtra(NotificationHelper.EXTRA_PROMPT_TEXT)
                        val hasLogged = app.container.database.awarenessDao()
                            .getAllEntriesOnce()
                            .any { it.createdAt >= sinceMillis }
                        if (!hasLogged) {
                            NotificationHelper.showAwarenessReminder(
                                context = context,
                                customPrompt = prompt,
                                attemptCount = attempt,
                                persistent = true,
                                sinceMillis = sinceMillis
                            )
                        }
                    }

                    NotificationHelper.ACTION_TRANSITION_NOTIF_DISMISSED -> {
                        val prefs = app.container.preferencesStore.preferencesFlow.first()
                        if (!prefs.persistentRepeatNotificationsEnabled) return@launch
                        val isEveningExit = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_EVENING_EXIT, true)
                        val today = LocalDayHelper.todayEpochDay()
                        val hasLoggedToday = app.container.database.habitDao()
                            .getAllLogsOnce()
                            .any { it.dateEpochDay == today }
                        if (!hasLoggedToday) {
                            NotificationHelper.showTransitionReminder(
                                context = context,
                                isEveningExit = isEveningExit,
                                persistent = true
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
