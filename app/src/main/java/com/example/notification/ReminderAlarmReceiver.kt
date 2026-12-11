package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.KimlikIzApplication
import com.example.data.local.ReminderMode
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val modeName = intent.getStringExtra(EXTRA_MODE) ?: ReminderMode.AWARENESS_INTERVAL.name
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        val label = intent.getStringExtra(EXTRA_LABEL).orEmpty()
        val attempt = intent.getIntExtra(EXTRA_ATTEMPT_COUNT, 1).coerceAtLeast(1)
        val sinceMillis = intent.getLongExtra(EXTRA_SINCE_MILLIS, System.currentTimeMillis())

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? KimlikIzApplication
                val prefs = app?.container?.preferencesStore?.preferencesFlow?.first()
                val persistentRepeat = prefs?.persistentRepeatNotificationsEnabled ?: true
                val repeatDelayMin = prefs?.notificationRepeatIntervalMinutes ?: 5
                val today = LocalDayHelper.todayEpochDay()

                when {
                    modeName == MODE_TRANSITION_1730 -> {
                        NotificationHelper.showTransitionReminder(
                            context = context,
                            isEveningExit = true,
                            persistent = persistentRepeat
                        )
                    }

                    modeName == MODE_TRANSITION_2230 -> {
                        NotificationHelper.showTransitionReminder(
                            context = context,
                            isEveningExit = false,
                            persistent = persistentRepeat
                        )
                    }

                    (modeName == ReminderMode.HABIT.name || modeName == MODE_HABIT_REPEAT) && habitId > 0L && app != null -> {
                        val habit = app.container.habitRepository.getHabitById(habitId)
                        val todayLog = app.container.database.habitDao().getLogForDate(habitId, today)
                        if (habit == null || habit.isArchived || todayLog != null) {
                            // Deger zaten girildiyse kalici bildirimi ve tekrari kapat
                            NotificationHelper.cancelHabitReminderAndRepeat(context, habitId)
                        } else {
                            NotificationHelper.showHabitReminder(
                                context = context,
                                habitId = habit.id,
                                habitTitle = habit.title,
                                twoMinuteText = habit.twoMinuteVersion,
                                cueHint = habit.cueLocation,
                                attemptCount = attempt,
                                persistent = persistentRepeat
                            )
                            if (persistentRepeat) {
                                app.container.reminderScheduler.scheduleHabitRepeatNag(
                                    habitId = habit.id,
                                    attempt = attempt + 1,
                                    delayMinutes = repeatDelayMin
                                )
                            }
                        }
                    }

                    modeName == MODE_AWARENESS_REPEAT && app != null -> {
                        val hasLoggedSince = app.container.database.awarenessDao()
                            .getAllEntriesOnce()
                            .any { it.createdAt >= sinceMillis }
                        if (hasLoggedSince) {
                            NotificationHelper.cancelAwarenessReminderAndRepeat(context)
                        } else {
                            val prompt = label.takeIf { it.isNotBlank() && it != "Gün İçi Farkındalık" }
                            NotificationHelper.showAwarenessReminder(
                                context = context,
                                customPrompt = prompt,
                                attemptCount = attempt,
                                persistent = persistentRepeat,
                                sinceMillis = sinceMillis
                            )
                            if (persistentRepeat) {
                                app.container.reminderScheduler.scheduleAwarenessRepeatNag(
                                    prompt = prompt.orEmpty(),
                                    attempt = attempt + 1,
                                    sinceMillis = sinceMillis,
                                    delayMinutes = repeatDelayMin
                                )
                            }
                        }
                    }

                    else -> {
                        val nowMillis = System.currentTimeMillis()
                        val prompt = label.takeIf { it.isNotBlank() && it != "Gün İçi Farkındalık" }
                        NotificationHelper.showAwarenessReminder(
                            context = context,
                            customPrompt = prompt,
                            attemptCount = 1,
                            persistent = persistentRepeat,
                            sinceMillis = nowMillis
                        )
                        if (persistentRepeat && app != null) {
                            app.container.reminderScheduler.scheduleAwarenessRepeatNag(
                                prompt = prompt.orEmpty(),
                                attempt = 2,
                                sinceMillis = nowMillis,
                                delayMinutes = repeatDelayMin
                            )
                        }
                    }
                }

                // Sonraki normal gun/slot dongusunu guvenli sekilde yeniden planla
                if (modeName != MODE_HABIT_REPEAT && modeName != MODE_AWARENESS_REPEAT) {
                    RescheduleRemindersWorker.enqueueImmediate(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_MODE = "extra_reminder_mode"
        const val EXTRA_HABIT_ID = "extra_reminder_habit_id"
        const val EXTRA_LABEL = "extra_reminder_label"
        const val EXTRA_ATTEMPT_COUNT = "extra_reminder_attempt_count"
        const val EXTRA_SINCE_MILLIS = "extra_reminder_since_millis"
        const val MODE_TRANSITION_1730 = "TRANSITION_1730"
        const val MODE_TRANSITION_2230 = "TRANSITION_2230"
        const val MODE_HABIT_REPEAT = "HABIT_REPEAT"
        const val MODE_AWARENESS_REPEAT = "AWARENESS_REPEAT"
    }
}
