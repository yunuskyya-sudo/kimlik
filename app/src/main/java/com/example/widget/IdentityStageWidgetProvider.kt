package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.entity.HabitLogEntity
import com.example.data.preferences.UserPreferencesStore
import com.example.domain.model.AwarenessDayBonusInfo
import com.example.domain.model.IdentityEvolutionEngine
import com.example.domain.model.LocalDayHelper
import com.example.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Zengin Etkilesimli Evre & Gunluk Aliskanlik Widget'i:
 * - Mevcut Kimlik Evresi (Roma rakami + ad) ve gunluk tamamlama rozeti
 * - Birikim ve Tutarlilik ilerleme cubuklari (IdentityEvolutionEngine'den canli)
 * - Bugun kalan planli aliskanliklardan ilk 3'u icin tek dokunusla isaretleme
 * - Farkindalik kaydi hizli kisayolu
 */
class IdentityStageWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_STAGE_WIDGET_TOGGLE_HABIT) {
            val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
            if (habitId <= 0L) return
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    handleQuickToggle(context, habitId)
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(context, IdentityStageWidgetProvider::class.java)
                    )
                    updateAllWidgets(context, manager, ids)
                    HabitWidgetUpdater.requestUpdate(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private suspend fun handleQuickToggle(context: Context, habitId: Long) {
        val db = KimlikIzDatabase.getInstance(context)
        val dao = db.habitDao()
        val habit = dao.getHabitById(habitId) ?: return
        val today = LocalDayHelper.todayEpochDay()
        val existing = dao.getLogForDate(habitId, today)

        if (habit.targetValue != null) {
            val step = if (habit.targetValue >= 15.0 && habit.type == HabitType.GOOD) 5.0 else 1.0
            val nextVal = (existing?.measuredValue ?: 0.0) + step
            val isBad = habit.type == HabitType.BAD
            val status = when {
                isBad -> if (nextVal <= habit.targetValue) HabitLogStatus.AVOIDED else HabitLogStatus.TWO_MINUTE
                nextVal >= habit.targetValue -> HabitLogStatus.FULL
                else -> HabitLogStatus.TWO_MINUTE
            }
            dao.recordCompletionAndVote(
                log = HabitLogEntity(
                    habitId = habitId,
                    dateEpochDay = today,
                    status = status,
                    votesEarned = 1,
                    measuredValue = nextVal,
                    note = existing?.note.orEmpty()
                ),
                identityId = habit.identityId
            )
        } else {
            val primaryStatus = if (habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
            if (existing != null && existing.status == primaryStatus) {
                dao.removeCompletionAndVote(habitId, today, habit.identityId)
            } else {
                dao.recordCompletionAndVote(
                    log = HabitLogEntity(
                        habitId = habitId,
                        dateEpochDay = today,
                        status = primaryStatus,
                        votesEarned = 1,
                        note = existing?.note.orEmpty()
                    ),
                    identityId = habit.identityId
                )
            }
        }
    }

    private suspend fun updateAllWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return

        val db = KimlikIzDatabase.getInstance(context)
        val habitDao = db.habitDao()
        val awarenessDao = db.awarenessDao()
        val prefs = UserPreferencesStore(context.applicationContext).preferencesFlow.first()

        val today = LocalDayHelper.todayEpochDay()
        val activeHabits = habitDao.getAllHabitsOnce().filter { !it.isArchived }
        val allLogs = habitDao.getAllLogsOnce()
        val logsByHabitId = allLogs.groupBy { it.habitId }
        val awarenessByDay = awarenessDao.getAllEntriesOnce()
            .groupBy { LocalDayHelper.todayEpochDay(it.createdAt) }
            .mapValues { (_, entries) ->
                AwarenessDayBonusInfo(
                    hasEntry = entries.isNotEmpty(),
                    hasUrge = entries.any { it.isUrgeTriggered }
                )
            }

        val snapshot = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = activeHabits,
            logsByHabitId = logsByHabitId,
            awarenessByDay = awarenessByDay,
            restDayEpochDays = prefs.restDayEpochDays,
            todayEpochDay = today
        )

        val todayLogs = allLogs
            .filter { it.dateEpochDay == today }
            .associateBy { it.habitId }

        val scheduledToday = activeHabits.filter { habit ->
            habit.isScheduledOnEpochDay(today) || todayLogs.containsKey(habit.id)
        }

        val completedTodayCount = scheduledToday.count { habit ->
            val st = todayLogs[habit.id]?.status
            st == HabitLogStatus.FULL || st == HabitLogStatus.TWO_MINUTE || st == HabitLogStatus.AVOIDED
        }

        val remainingHabits = scheduledToday
            .filter { habit ->
                val st = todayLogs[habit.id]?.status
                st != HabitLogStatus.FULL && st != HabitLogStatus.AVOIDED
            }
            .sortedWith(
                compareBy<com.example.data.local.entity.HabitEntity> { if (it.targetValue != null) 0 else 1 }
                    .thenBy { it.createdAt }
            )
            .take(3)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPending = PendingIntent.getActivity(
            context,
            7001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAwarenessIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NotificationHelper.EXTRA_DEEP_LINK_DEST, NotificationHelper.DEST_AWARENESS)
        }
        val openAwarenessPending = PendingIntent.getActivity(
            context,
            7002,
            openAwarenessIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val rowContainerIds = intArrayOf(
            R.id.stage_widget_row_0,
            R.id.stage_widget_row_1,
            R.id.stage_widget_row_2
        )
        val rowTitleIds = intArrayOf(
            R.id.stage_widget_row_0_title,
            R.id.stage_widget_row_1_title,
            R.id.stage_widget_row_2_title
        )
        val rowActionIds = intArrayOf(
            R.id.stage_widget_row_0_action,
            R.id.stage_widget_row_1_action,
            R.id.stage_widget_row_2_action
        )

        val stageTitleText = "${snapshot.currentStage.romanNumeral} · ${snapshot.currentStage.title}"
        val nextStageText = snapshot.nextStage?.let { "Sonraki: ${it.title}" } ?: "Zirve Evre"
        val accProgress = (snapshot.accumulationProgressToNext * 100f).roundToInt().coerceIn(0, 100)
        val consProgress = (snapshot.consistencyProgressToNext * 100f).roundToInt().coerceIn(0, 100)
        val badgeText = if (scheduledToday.isNotEmpty()) {
            "$completedTodayCount/${scheduledToday.size} • %${snapshot.todaySuccessPercent}"
        } else {
            "%${snapshot.todaySuccessPercent}"
        }

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_identity_stage)
            views.setOnClickPendingIntent(R.id.stage_widget_header, openAppPending)
            views.setOnClickPendingIntent(R.id.stage_widget_progress_block, openAppPending)
            views.setOnClickPendingIntent(R.id.stage_widget_awareness_btn, openAwarenessPending)

            views.setTextViewText(R.id.stage_widget_title, stageTitleText)
            views.setTextViewText(R.id.stage_widget_subtitle, nextStageText)
            views.setTextViewText(R.id.stage_widget_badge, badgeText)

            views.setTextViewText(R.id.stage_widget_acc_label, snapshot.accumulationProgressLabel)
            views.setProgressBar(R.id.stage_widget_acc_bar, 100, accProgress, false)

            views.setTextViewText(R.id.stage_widget_cons_label, snapshot.consistencyProgressLabel)
            views.setProgressBar(R.id.stage_widget_cons_bar, 100, consProgress, false)

            if (remainingHabits.isEmpty()) {
                rowContainerIds.forEach { views.setViewVisibility(it, View.GONE) }
                views.setViewVisibility(R.id.stage_widget_done_text, View.VISIBLE)
                val emptyMsg = if (scheduledToday.isEmpty()) {
                    "Bugün planlı alışkanlık yok • Dinlenme"
                } else {
                    "Bugünkü tüm alışkanlıklar tamam ✓"
                }
                views.setTextViewText(R.id.stage_widget_done_text, emptyMsg)
                views.setOnClickPendingIntent(R.id.stage_widget_done_text, openAppPending)
            } else {
                views.setViewVisibility(R.id.stage_widget_done_text, View.GONE)
                for (i in 0 until 3) {
                    if (i < remainingHabits.size) {
                        val habit = remainingHabits[i]
                        val log = todayLogs[habit.id]
                        views.setViewVisibility(rowContainerIds[i], View.VISIBLE)
                        views.setTextViewText(rowTitleIds[i], habit.title)

                        val actionLabel = if (habit.targetValue != null) {
                            val currentVal = log?.measuredValue
                            if (currentVal != null) {
                                "${LocalDayHelper.formatDecimalCompact(currentVal)} +"
                            } else {
                                "+1"
                            }
                        } else {
                            "Yap"
                        }
                        views.setTextViewText(rowActionIds[i], actionLabel)

                        val toggleIntent = Intent(context, IdentityStageWidgetProvider::class.java).apply {
                            action = ACTION_STAGE_WIDGET_TOGGLE_HABIT
                            putExtra(EXTRA_HABIT_ID, habit.id)
                        }
                        val togglePending = PendingIntent.getBroadcast(
                            context,
                            (habit.id % Int.MAX_VALUE).toInt() + 8000 + i,
                            toggleIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(rowActionIds[i], togglePending)
                        views.setOnClickPendingIntent(rowTitleIds[i], openAppPending)
                    } else {
                        views.setViewVisibility(rowContainerIds[i], View.GONE)
                    }
                }
            }

            manager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        const val ACTION_STAGE_WIDGET_TOGGLE_HABIT = "com.example.widget.ACTION_STAGE_WIDGET_TOGGLE_HABIT"
        const val EXTRA_HABIT_ID = "extra_stage_widget_habit_id"
    }
}
