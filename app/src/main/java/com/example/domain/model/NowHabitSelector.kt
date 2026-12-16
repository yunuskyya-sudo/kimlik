package com.example.domain.model

import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import java.util.Calendar
import kotlin.math.ceil

sealed interface NowCardState {
    data class Actionable(
        val item: HabitDashboardItem,
        val isMissed: Boolean,
        val cueTimeLabel: String?,
        val stepHint: String,
        val partialNumericValue: Double?
    ) : NowCardState

    data class AllDone(
        val completedCount: Int,
        val totalCount: Int
    ) : NowCardState

    data object NoBuildHabits : NowCardState
}

/**
 * Asama 4: "Simdi" karti secicisi.
 * - Yalnizca insa (GOOD) aliskanliklarini gosterir; birakma (BAD) aliskanliklari Durtu dugmesiyle yonetilir.
 * - Bugun icin planli ve henuz isaretlenmemis aliskanliklar arasindan:
 *   1) Hatirlatma saati gecmis en erken kacirilan aliskanlik ("Kacirdigin: 07:15 Meditasyon")
 *   2) Su anki saatten sonraki / esit en yakin hatirlatmali aliskanlik
 *   3) Hatirlatma saati olmayan ilk yapilmamis aliskanlik
 * - Tum insa aliskanliklari yapildiysa AllDone doner.
 */
object NowHabitSelector {

    fun currentMinuteOfDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun select(
        habits: List<HabitDashboardItem>,
        todayEpochDay: Long = LocalDayHelper.todayEpochDay(),
        nowMinuteOfDay: Int = currentMinuteOfDay()
    ): NowCardState {
        val scheduledBuild = habits.filter {
            it.habit.type == HabitType.GOOD && it.habit.isScheduledOnEpochDay(todayEpochDay)
        }
        if (scheduledBuild.isEmpty()) return NowCardState.NoBuildHabits

        val unlogged = scheduledBuild.filter { it.todayStatus == null }
        if (unlogged.isEmpty()) {
            val doneCount = scheduledBuild.count {
                it.todayStatus == HabitLogStatus.FULL ||
                    it.todayStatus == HabitLogStatus.TWO_MINUTE ||
                    it.todayStatus == HabitLogStatus.AVOIDED
            }
            return NowCardState.AllDone(
                completedCount = doneCount,
                totalCount = scheduledBuild.size
            )
        }

        val missedWithCue = unlogged
            .mapNotNull { item ->
                val missedMinute = item.effectiveReminderMinutes.filter { it < nowMinuteOfDay }.minOrNull()
                if (missedMinute != null) item to missedMinute else null
            }
            .minByOrNull { it.second }

        val chosen: HabitDashboardItem
        val chosenCueMinute: Int?
        val isMissed: Boolean
        if (missedWithCue != null) {
            chosen = missedWithCue.first
            chosenCueMinute = missedWithCue.second
            isMissed = true
        } else {
            val upcomingWithCue = unlogged
                .mapNotNull { item ->
                    val nextMinute = item.effectiveReminderMinutes.filter { it >= nowMinuteOfDay }.minOrNull()
                    if (nextMinute != null) item to nextMinute else null
                }
                .minByOrNull { it.second }
            if (upcomingWithCue != null) {
                chosen = upcomingWithCue.first
                chosenCueMinute = upcomingWithCue.second
            } else {
                chosen = unlogged.first()
                chosenCueMinute = chosen.effectiveReminderMinutes.firstOrNull()
            }
            isMissed = false
        }

        val cueLabel = chosenCueMinute?.let { LocalDayHelper.formatMinuteOfDay(it) }
        val stepHint = extractFirstSentence(
            chosen.habit.twoMinuteVersion,
            chosen.habit.drivingReasons,
            chosen.habit.commitmentNote,
            chosen.habit.promptQuestion
        )
        val partialNumeric = computePartialNumericValue(chosen.habit.targetValue)

        return NowCardState.Actionable(
            item = chosen,
            isMissed = isMissed,
            cueTimeLabel = cueLabel,
            stepHint = stepHint,
            partialNumericValue = partialNumeric
        )
    }

    fun computePartialNumericValue(targetValue: Double?): Double? {
        val target = targetValue?.takeIf { it > 0.0 } ?: return null
        val quarter = ceil(target * 0.25).coerceAtLeast(1.0)
        return quarter.coerceAtMost(target)
    }

    fun extractFirstSentence(vararg candidates: String): String {
        val raw = candidates.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        val firstLine = raw.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val endIdx = firstLine.indexOfAny(charArrayOf('.', '!', '?'))
        return if (endIdx in 1 until firstLine.length) {
            firstLine.substring(0, endIdx + 1).trim()
        } else {
            firstLine.take(110).trim()
        }
    }
}
