package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.KimlikIzApplication
import com.example.data.local.ReminderMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val modeName = intent.getStringExtra(EXTRA_MODE) ?: ReminderMode.AWARENESS_INTERVAL.name
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        val label = intent.getStringExtra(EXTRA_LABEL).orEmpty()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? KimlikIzApplication
                when {
                    modeName == MODE_TRANSITION_1730 -> {
                        NotificationHelper.showTransitionReminder(context, isEveningExit = true)
                    }
                    modeName == MODE_TRANSITION_2230 -> {
                        NotificationHelper.showTransitionReminder(context, isEveningExit = false)
                    }
                    modeName == ReminderMode.HABIT.name && habitId > 0L && app != null -> {
                        val habit = app.container.habitRepository.getHabitById(habitId)
                        if (habit != null && !habit.isArchived) {
                            NotificationHelper.showHabitReminder(
                                context = context,
                                habitId = habit.id,
                                habitTitle = habit.title,
                                twoMinuteText = habit.twoMinuteVersion,
                                cueHint = habit.cueLocation
                            )
                        }
                    }
                    else -> {
                        NotificationHelper.showAwarenessReminder(
                            context = context,
                            customPrompt = label.takeIf { it.isNotBlank() && it != "Gün İçi Farkındalık" }
                        )
                    }
                }
                // Sonraki gun/slot dongusunu guvenli sekilde yeniden planla
                RescheduleRemindersWorker.enqueueImmediate(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_MODE = "extra_reminder_mode"
        const val EXTRA_HABIT_ID = "extra_reminder_habit_id"
        const val EXTRA_LABEL = "extra_reminder_label"
        const val MODE_TRANSITION_1730 = "TRANSITION_1730"
        const val MODE_TRANSITION_2230 = "TRANSITION_2230"
    }
}
