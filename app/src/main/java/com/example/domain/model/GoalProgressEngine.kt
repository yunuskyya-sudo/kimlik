package com.example.domain.model

import com.example.data.local.GoalMetricMode
import com.example.data.local.GoalTimeframe
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import kotlin.math.roundToInt

data class GoalProgressItem(
    val goal: GoalEntity,
    val linkedHabit: HabitEntity?,
    val progressFraction: Float,
    val progressPercent: Int,
    val currentDisplayValue: Double,
    val metricSummaryText: String,
    val secondaryHintText: String,
    val daysRemaining: Int,
    val isOverdue: Boolean,
    val isAutoAchieved: Boolean
) {
    val isEffectivelyCompleted: Boolean get() = goal.isCompleted || isAutoAchieved
}

/**
 * Aliskanlik kayitlarindan (HabitLogEntity) ve manuel ilerlemeden hedeflerin
 * canli durumunu hesaplayan saf domain motoru.
 */
object GoalProgressEngine {

    fun defaultPeriodBounds(
        timeframe: GoalTimeframe,
        todayEpochDay: Long = LocalDayHelper.todayEpochDay()
    ): Pair<Long, Long> {
        val duration = (timeframe.defaultDays - 1).coerceAtLeast(1).toLong()
        return todayEpochDay to (todayEpochDay + duration)
    }

    fun evaluate(
        goal: GoalEntity,
        linkedHabit: HabitEntity?,
        habitLogs: List<HabitLogEntity>,
        todayEpochDay: Long = LocalDayHelper.todayEpochDay()
    ): GoalProgressItem {
        val safeTarget = goal.targetValue.coerceAtLeast(0.0001)
        val unitLabel = goal.unit.ifBlank {
            when (goal.metricMode) {
                GoalMetricMode.QUIT_CLEAN_DAYS -> "temiz gün"
                GoalMetricMode.REDUCE_AVG_UNDER -> linkedHabit?.targetUnit?.ifBlank { "adet" } ?: "adet"
                GoalMetricMode.HABIT_TOTAL_SUM -> linkedHabit?.targetUnit?.ifBlank { "birim" } ?: "birim"
                GoalMetricMode.HABIT_COMPLETION_DAYS -> "gün"
                GoalMetricMode.MANUAL_PROGRESS -> ""
            }
        }

        val logsInWindow = if (goal.linkedHabitId != null) {
            habitLogs.filter {
                it.habitId == goal.linkedHabitId &&
                    it.dateEpochDay in goal.startEpochDay..goal.endEpochDay
            }
        } else {
            emptyList()
        }

        val daysRemaining = (goal.endEpochDay - todayEpochDay).toInt()
        val isOverdue = !goal.isCompleted && daysRemaining < 0

        val fraction: Float
        val currentVal: Double
        val summary: String
        val autoAchieved: Boolean

        when (goal.metricMode) {
            GoalMetricMode.QUIT_CLEAN_DAYS -> {
                val habitLimit = linkedHabit?.targetValue
                val cleanDays = logsInWindow.count { log ->
                    when {
                        log.status == HabitLogStatus.AVOIDED -> true
                        linkedHabit?.type == HabitType.BAD && habitLimit != null && log.measuredValue != null ->
                            log.measuredValue <= habitLimit
                        else -> false
                    }
                }
                currentVal = cleanDays.toDouble()
                fraction = (currentVal / safeTarget).toFloat().coerceIn(0f, 1f)
                autoAchieved = cleanDays >= goal.targetValue.roundToInt().coerceAtLeast(1)
                summary = "$cleanDays / ${LocalDayHelper.formatDecimalCompact(goal.targetValue)} $unitLabel".trim()
            }

            GoalMetricMode.REDUCE_AVG_UNDER -> {
                val numericLogs = logsInWindow.filter { it.measuredValue != null }
                if (numericLogs.isEmpty()) {
                    currentVal = 0.0
                    fraction = 0f
                    autoAchieved = false
                    summary = "Henüz kayıt yok • Hedef: ≤ ${LocalDayHelper.formatDecimalCompact(goal.targetValue)} $unitLabel/gün".trim()
                } else {
                    val avg = numericLogs.mapNotNull { it.measuredValue }.average()
                    val daysUnder = numericLogs.count { (it.measuredValue ?: Double.MAX_VALUE) <= goal.targetValue }
                    currentVal = avg
                    val avgScore = when {
                        avg <= goal.targetValue -> 1f
                        goal.targetValue <= 0.0 -> (1.0 / (1.0 + avg)).toFloat().coerceIn(0f, 0.95f)
                        else -> (goal.targetValue / avg).toFloat().coerceIn(0f, 0.95f)
                    }
                    val totalWindowDays = (goal.endEpochDay - goal.startEpochDay + 1L).coerceAtLeast(1L).toInt()
                    val elapsedDays = (todayEpochDay - goal.startEpochDay + 1L).coerceIn(1L, totalWindowDays.toLong()).toInt()
                    val daysRatio = (daysUnder.toFloat() / elapsedDays.toFloat()).coerceIn(0f, 1f)
                    fraction = if (avg <= goal.targetValue) {
                        (0.6f + 0.4f * daysRatio).coerceIn(0f, 1f)
                    } else {
                        (avgScore * 0.7f + daysRatio * 0.3f).coerceIn(0f, 0.95f)
                    }
                    autoAchieved = avg <= goal.targetValue && numericLogs.size >= 3 && daysRemaining <= 0
                    val avgFormatted = LocalDayHelper.formatDecimalCompact(avg)
                    val targetFormatted = LocalDayHelper.formatDecimalCompact(goal.targetValue)
                    summary = "Ort: $avgFormatted $unitLabel (≤ $targetFormatted) • $daysUnder/${numericLogs.size}g hedefte"
                }
            }

            GoalMetricMode.HABIT_TOTAL_SUM -> {
                val total = logsInWindow.sumOf { log ->
                    log.measuredValue ?: if (log.status != HabitLogStatus.SKIPPED) 1.0 else 0.0
                }
                currentVal = total
                fraction = (total / safeTarget).toFloat().coerceIn(0f, 1f)
                autoAchieved = total >= goal.targetValue && goal.targetValue > 0.0
                summary = "${LocalDayHelper.formatDecimalCompact(total)} / ${LocalDayHelper.formatDecimalCompact(goal.targetValue)} $unitLabel".trim()
            }

            GoalMetricMode.HABIT_COMPLETION_DAYS -> {
                val doneDays = logsInWindow.count { log ->
                    log.status == HabitLogStatus.FULL ||
                        log.status == HabitLogStatus.TWO_MINUTE ||
                        log.status == HabitLogStatus.AVOIDED
                }
                currentVal = doneDays.toDouble()
                fraction = (currentVal / safeTarget).toFloat().coerceIn(0f, 1f)
                autoAchieved = doneDays >= goal.targetValue.roundToInt().coerceAtLeast(1)
                summary = "$doneDays / ${LocalDayHelper.formatDecimalCompact(goal.targetValue)} $unitLabel".trim()
            }

            GoalMetricMode.MANUAL_PROGRESS -> {
                val isChecklistGoal = goal.targetValue <= 1.0 && goal.unit.isBlank()
                if (isChecklistGoal) {
                    currentVal = if (goal.isCompleted) 1.0 else 0.0
                    fraction = if (goal.isCompleted) 1f else 0f
                    autoAchieved = goal.isCompleted
                    summary = if (goal.isCompleted) "Hedef tamamlandı ✓" else "Devam ediyor"
                } else {
                    currentVal = if (goal.isCompleted) goal.targetValue else goal.currentManualValue.coerceAtLeast(0.0)
                    fraction = (currentVal / safeTarget).toFloat().coerceIn(0f, 1f)
                    autoAchieved = currentVal >= goal.targetValue && goal.targetValue > 0.0
                    summary = "${LocalDayHelper.formatDecimalCompact(currentVal)} / ${LocalDayHelper.formatDecimalCompact(goal.targetValue)} $unitLabel".trim()
                }
            }
        }

        val effectiveFraction = if (goal.isCompleted) 1f else fraction
        val dateSpan = "${LocalDayHelper.formatEpochDayShort(goal.startEpochDay)} – ${LocalDayHelper.formatEpochDayShort(goal.endEpochDay)}"
        val remainingText = when {
            goal.isCompleted -> "Tamamlandı • $dateSpan"
            daysRemaining > 0 -> "$daysRemaining gün kaldı • $dateSpan"
            daysRemaining == 0 -> "Son gün • $dateSpan"
            else -> "${-daysRemaining} gün geçti • $dateSpan"
        }

        return GoalProgressItem(
            goal = goal,
            linkedHabit = linkedHabit,
            progressFraction = effectiveFraction,
            progressPercent = (effectiveFraction * 100f).roundToInt().coerceIn(0, 100),
            currentDisplayValue = currentVal,
            metricSummaryText = summary,
            secondaryHintText = remainingText,
            daysRemaining = daysRemaining,
            isOverdue = isOverdue,
            isAutoAchieved = autoAchieved
        )
    }
}
