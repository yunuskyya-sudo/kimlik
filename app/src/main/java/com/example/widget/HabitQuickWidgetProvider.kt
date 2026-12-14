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
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Android Ana Ekran Hizli Aliskanlik Widget'i.
 * Uygulamayi acmadan tek dokunusla gunluk aliskanlik isaretleme ve sayisal (+1) artirma destekler.
 */
class HabitQuickWidgetProvider : AppWidgetProvider() {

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
        if (intent.action == ACTION_QUICK_TOGGLE_HABIT) {
            val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
            if (habitId <= 0L) return
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    handleQuickToggle(context, habitId)
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(context, HabitQuickWidgetProvider::class.java)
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
            // Sayisal aliskanlik (orn. Sigara +1 adet veya Kitap +5 dk)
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
        val dao = db.habitDao()
        val today = LocalDayHelper.todayEpochDay()
        val todayLogs = dao.getAllLogsOnce()
            .filter { it.dateEpochDay == today }
            .associateBy { it.habitId }
        val habits = dao.getAllHabitsOnce().filter { habit ->
            !habit.isArchived && (habit.isScheduledOnEpochDay(today) || todayLogs.containsKey(habit.id))
        }

        val completedCount = habits.count { habit ->
            val st = todayLogs[habit.id]?.status
            st == HabitLogStatus.FULL || st == HabitLogStatus.TWO_MINUTE || st == HabitLogStatus.AVOIDED
        }

        // Oncelikli olarak henuz tamamlanmamis ve sayisal aliskanliklari ustte goster
        val prioritized = habits.sortedWith(
            compareBy<com.example.data.local.entity.HabitEntity> { habit ->
                val st = todayLogs[habit.id]?.status
                val done = st == HabitLogStatus.FULL || st == HabitLogStatus.AVOIDED
                if (done) 1 else 0
            }.thenBy { if (it.targetValue != null) 0 else 1 }
                .thenBy { it.createdAt }
        ).take(5)

        val rowContainerIds = intArrayOf(
            R.id.widget_row_0, R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3, R.id.widget_row_4
        )
        val rowTitleIds = intArrayOf(
            R.id.widget_row_0_title, R.id.widget_row_1_title, R.id.widget_row_2_title, R.id.widget_row_3_title, R.id.widget_row_4_title
        )
        val rowActionIds = intArrayOf(
            R.id.widget_row_0_action, R.id.widget_row_1_action, R.id.widget_row_2_action, R.id.widget_row_3_action, R.id.widget_row_4_action
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPending = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_habits_quick)
            views.setOnClickPendingIntent(R.id.widget_header, openAppPending)
            views.setTextViewText(R.id.widget_progress_badge, "$completedCount / ${habits.size}")

            if (prioritized.isEmpty()) {
                views.setViewVisibility(R.id.widget_empty_text, View.VISIBLE)
                views.setOnClickPendingIntent(R.id.widget_empty_text, openAppPending)
                rowContainerIds.forEach { views.setViewVisibility(it, View.GONE) }
            } else {
                views.setViewVisibility(R.id.widget_empty_text, View.GONE)
                for (i in 0 until 5) {
                    if (i < prioritized.size) {
                        val habit = prioritized[i]
                        val log = todayLogs[habit.id]
                        val isDone = log?.status == HabitLogStatus.FULL || log?.status == HabitLogStatus.AVOIDED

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
                            if (isDone) "✓" else "Yap"
                        }
                        views.setTextViewText(rowActionIds[i], actionLabel)

                        val toggleIntent = Intent(context, HabitQuickWidgetProvider::class.java).apply {
                            action = ACTION_QUICK_TOGGLE_HABIT
                            putExtra(EXTRA_HABIT_ID, habit.id)
                        }
                        val togglePending = PendingIntent.getBroadcast(
                            context,
                            (habit.id % Int.MAX_VALUE).toInt() + 5000 + i,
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
        const val ACTION_QUICK_TOGGLE_HABIT = "com.example.widget.ACTION_QUICK_TOGGLE_HABIT"
        const val EXTRA_HABIT_ID = "extra_habit_id"
    }
}
