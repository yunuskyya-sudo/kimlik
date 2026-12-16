package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.KimlikIzApplication
import com.example.data.local.HabitType
import com.example.data.local.ReminderMode
import com.example.domain.model.IdentityEvolutionEngine
import com.example.domain.model.LocalDayHelper
import com.example.domain.model.WeeklySummaryBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
                handleAlarm(
                    context = context,
                    modeName = modeName,
                    habitId = habitId,
                    label = label,
                    attempt = attempt,
                    sinceMillis = sinceMillis
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    internal suspend fun handleAlarm(
        context: Context,
        modeName: String,
        habitId: Long,
        label: String = "",
        attempt: Int = 1,
        sinceMillis: Long = System.currentTimeMillis()
    ) {
        val app = context.applicationContext as? KimlikIzApplication
        val prefs = app?.container?.preferencesStore?.preferencesFlow?.first()
        val persistentRepeat = prefs?.persistentRepeatNotificationsEnabled ?: true
        val repeatDelayMin = prefs?.notificationRepeatIntervalMinutes ?: 5
        val today = LocalDayHelper.todayEpochDay()
        val nowMinute = EthicalNotificationPolicy.currentMinuteOfDay()

        // Gece yarisi 00:00 gun donumu temizligi (sessiz saat kontrolunden muaf)
        if (modeName == MODE_MIDNIGHT_RESET) {
            NotificationHelper.cancelAllHabitReminders(context)
            if (app != null) {
                val schedules = app.container.reminderRepository.getEnabledSchedulesOnce()
                app.container.reminderScheduler.rescheduleAll(schedules)
            } else {
                RescheduleRemindersWorker.enqueueImmediate(context)
            }
            return
        }

        // Aliskanliga ozel sabit saat veya ertelenmis hatirlatma: kullanicinin acikca belirledigi saat calisir
        val isHabitReminder = modeName == ReminderMode.HABIT.name ||
            modeName == ReminderMode.FIXED.name ||
            modeName == MODE_HABIT_SNOOZE ||
            modeName == MODE_HABIT_REPEAT

        if (isHabitReminder && habitId > 0L && app != null) {
            val habit = app.container.habitRepository.getHabitById(habitId)
            val todayLog = app.container.database.habitDao().getLogForDate(habitId, today)
            val schedule = app.container.database.reminderDao().getScheduleForHabit(habitId)
            val isPureQuit = habit != null && habit.type == HabitType.BAD && habit.targetValue == null
            val scheduleDisabled = modeName != MODE_HABIT_SNOOZE && schedule != null && !schedule.isEnabled
            val dayBit = LocalDayHelper.currentDayOfWeekBit()
            val notScheduledToday = modeName != MODE_HABIT_SNOOZE &&
                schedule != null &&
                (schedule.activeDaysMask and dayBit) == 0

            if (habit == null || habit.isArchived || habit.queuePosition != null || isPureQuit || todayLog != null || scheduleDisabled || notScheduledToday) {
                NotificationHelper.cancelHabitReminderAndRepeat(context, habitId)
            } else {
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
                    todayMeasuredCount = todayLog?.measuredValue?.roundToInt() ?: 0,
                    targetUnit = habit.targetUnit.ifBlank { "adet" },
                    silentRepost = false
                )
            }
            if (modeName != MODE_HABIT_REPEAT && modeName != MODE_HABIT_SNOOZE) {
                RescheduleRemindersWorker.enqueueImmediate(context)
            }
            return
        }

        // Etik sinir 1: Genel/farkindalik bildirimleri icin 23:00–07:00 arasi kesin sessiz
        if (EthicalNotificationPolicy.isInQuietHours(nowMinute)) {
            if (modeName != MODE_AWARENESS_REPEAT) {
                RescheduleRemindersWorker.enqueueImmediate(context)
            }
            return
        }

        // Etik sinir 2: Genel / farkindalik bildirimleri gunde en fazla 3 kez
        suspend fun consumeDailySlotOrSkip(): Boolean {
            val store = app?.container?.preferencesStore ?: return true
            return store.tryConsumeDailyNotificationSlot(
                todayEpochDay = today,
                maxPerDay = EthicalNotificationPolicy.MAX_DAILY_NOTIFICATIONS
            )
        }

        when {
            modeName == MODE_EVENING_SMART && app != null -> {
                val enabled = prefs?.smartEveningReminderEnabled ?: true
                val activeHabits = app.container.database.habitDao().observeActiveHabits().first()
                val allLogs = app.container.database.habitDao().observeAllLogs().first()
                val awareness = app.container.database.awarenessDao().getAllEntriesOnce()
                val awarenessByDay = awareness
                    .groupBy { LocalDayHelper.todayEpochDay(it.createdAt) }
                    .mapValues { (_, list) ->
                        com.example.domain.model.AwarenessDayBonusInfo(
                            hasEntry = list.isNotEmpty(),
                            hasUrge = list.any { it.isUrgeTriggered }
                        )
                    }
                val todayLoggedIds = allLogs
                    .filter { it.dateEpochDay == today }
                    .map { it.habitId }
                    .toSet()
                val loggedActiveCount = activeHabits.count { it.id in todayLoggedIds }
                val evolution = IdentityEvolutionEngine.evaluateFromRawLogs(
                    habits = activeHabits,
                    logsByHabitId = allLogs.groupBy { it.habitId },
                    awarenessByDay = awarenessByDay,
                    restDayEpochDays = prefs?.restDayEpochDays ?: emptySet(),
                    todayEpochDay = today
                )
                val sentCount = if (prefs != null && prefs.dailyNotifCountEpochDay == today) {
                    prefs.dailyNotifSentCount
                } else {
                    0
                }
                val decision = EthicalNotificationPolicy.evaluateEveningSmartReminder(
                    enabled = enabled,
                    activeHabitsCount = activeHabits.size,
                    loggedTodayCount = loggedActiveCount,
                    todayScore = evolution.todayDailyScore,
                    minuteOfDay = nowMinute,
                    sentTodayCount = sentCount
                )
                if (decision.shouldSend && consumeDailySlotOrSkip()) {
                    NotificationHelper.showEveningSmartReminder(
                        context = context,
                        title = decision.title,
                        body = decision.body
                    )
                }
            }

            modeName == MODE_WEEKLY_SUMMARY && app != null -> {
                if (prefs?.weeklySummaryEnabled == true && consumeDailySlotOrSkip()) {
                    val activeHabits = app.container.database.habitDao().observeActiveHabits().first()
                    val allLogs = app.container.database.habitDao().observeAllLogs().first()
                    val awareness = app.container.database.awarenessDao().getAllEntriesOnce()
                    val awarenessByDay = awareness
                        .groupBy { LocalDayHelper.todayEpochDay(it.createdAt) }
                        .mapValues { (_, list) ->
                            com.example.domain.model.AwarenessDayBonusInfo(
                                hasEntry = list.isNotEmpty(),
                                hasUrge = list.any { it.isUrgeTriggered }
                            )
                        }
                    val evolution = IdentityEvolutionEngine.evaluateFromRawLogs(
                        habits = activeHabits,
                        logsByHabitId = allLogs.groupBy { it.habitId },
                        awarenessByDay = awarenessByDay,
                        restDayEpochDays = prefs.restDayEpochDays,
                        todayEpochDay = today
                    )
                    val weekly = WeeklySummaryBuilder.build(evolution)
                    val (title, body) = EthicalNotificationPolicy.buildWeeklySummaryNotificationCopy(
                        averageScore = weekly.averageScore,
                        bestDayScore = weekly.bestDay?.dailyScore?.roundToInt() ?: 0
                    )
                    NotificationHelper.showWeeklySummaryReminder(
                        context = context,
                        title = title,
                        body = body
                    )
                }
            }

            modeName == MODE_TRANSITION_1730 -> {
                if (consumeDailySlotOrSkip()) {
                    NotificationHelper.showTransitionReminder(
                        context = context,
                        isEveningExit = true,
                        persistent = persistentRepeat
                    )
                }
            }

            modeName == MODE_TRANSITION_2230 -> {
                if (consumeDailySlotOrSkip()) {
                    NotificationHelper.showTransitionReminder(
                        context = context,
                        isEveningExit = false,
                        persistent = persistentRepeat
                    )
                }
            }

            modeName == MODE_AWARENESS_REPEAT && app != null -> {
                val hasLoggedSince = app.container.database.awarenessDao()
                    .getAllEntriesOnce()
                    .any { it.createdAt >= sinceMillis }
                if (hasLoggedSince) {
                    NotificationHelper.cancelAwarenessReminderAndRepeat(context)
                } else if (consumeDailySlotOrSkip()) {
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
                if (consumeDailySlotOrSkip()) {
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
        }

        if (modeName != MODE_AWARENESS_REPEAT) {
            RescheduleRemindersWorker.enqueueImmediate(context)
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
        const val MODE_HABIT_SNOOZE = "HABIT_SNOOZE"
        const val MODE_MIDNIGHT_RESET = "MIDNIGHT_RESET"
        const val MODE_AWARENESS_REPEAT = "AWARENESS_REPEAT"
        const val MODE_EVENING_SMART = "EVENING_SMART"
        const val MODE_WEEKLY_SUMMARY = "WEEKLY_SUMMARY"
    }
}
