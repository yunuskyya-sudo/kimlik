package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.KimlikIzApplication
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Bildirim uzerindeki hizli tamamlama butonlarini (+1, Yaptim, 2 dk) ve Android 14+ kaydirma korumasini isler:
 * Deger girilmeden kaydirilan kalici bildirimler SESSIZCE (ses/titresim olmadan) hemen yeniden gosterilir.
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val habitId = intent.getLongExtra(NotificationHelper.EXTRA_HABIT_ID, -1L)
        val attempt = intent.getIntExtra(NotificationHelper.EXTRA_ATTEMPT_COUNT, 1)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleAction(
                    context = context,
                    action = action,
                    habitId = habitId,
                    attempt = attempt,
                    intent = intent
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    internal suspend fun handleAction(
        context: Context,
        action: String,
        habitId: Long,
        attempt: Int = 1,
        intent: Intent = Intent(action)
    ) {
        val app = context.applicationContext as? KimlikIzApplication ?: return
        when (action) {
            NotificationHelper.ACTION_COMPLETE_FULL,
            NotificationHelper.ACTION_COMPLETE_TWO_MIN -> {
                if (habitId <= 0L) return
                val status = if (action == NotificationHelper.ACTION_COMPLETE_TWO_MIN) {
                    HabitLogStatus.TWO_MINUTE
                } else {
                    HabitLogStatus.FULL
                }
                app.container.habitRepository.completeHabitFromNotification(habitId, status)
                NotificationHelper.cancelHabitReminderAndRepeat(context, habitId)
            }

            NotificationHelper.ACTION_INCREMENT_REDUCE -> {
                if (habitId <= 0L) return
                app.container.habitRepository.incrementReduceHabitFromNotification(habitId)
                NotificationHelper.cancelHabitReminderAndRepeat(context, habitId)
            }

            NotificationHelper.ACTION_HABIT_NOTIF_DISMISSED -> {
                if (habitId <= 0L) return
                val today = LocalDayHelper.todayEpochDay()
                val todayLog = app.container.database.habitDao().getLogForDate(habitId, today)
                val habit = app.container.habitRepository.getHabitById(habitId)
                val schedule = app.container.database.reminderDao().getScheduleForHabit(habitId)
                val scheduleEnabled = schedule == null || schedule.isEnabled
                if (todayLog == null && habit != null && !habit.isArchived && scheduleEnabled) {
                    val isReduceHabit = habit.type == HabitType.BAD && habit.targetValue != null
                    NotificationHelper.showHabitReminder(
                        context = context,
                        habitId = habit.id,
                        habitTitle = habit.title,
                        twoMinuteText = habit.twoMinuteVersion,
                        cueHint = habit.cueLocation.ifBlank { habit.promptQuestion },
                        attemptCount = attempt,
                        persistent = true,
                        isReduceHabit = isReduceHabit,
                        todayMeasuredCount = 0,
                        targetUnit = habit.targetUnit.ifBlank { "adet" },
                        silentRepost = true
                    )
                }
            }

            NotificationHelper.ACTION_AWARENESS_NOTIF_DISMISSED -> {
                val prefs = app.container.preferencesStore.preferencesFlow.first()
                if (!prefs.persistentRepeatNotificationsEnabled) return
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
                if (!prefs.persistentRepeatNotificationsEnabled) return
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
    }
}
