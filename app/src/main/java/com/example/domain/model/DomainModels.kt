package com.example.domain.model

import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitStackEntity
import com.example.data.local.entity.HabitStageEntity
import com.example.data.local.entity.IdentityEntity
import java.util.Calendar
import java.util.TimeZone

/**
 * minSdk 24 uyumlu yerel gun hesaplayicisi (java.time desugaring gerektirmez).
 */
object LocalDayHelper {
    fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val tz = TimeZone.getDefault()
        val localMillis = nowMillis + tz.getOffset(nowMillis)
        return Math.floorDiv(localMillis, 86_400_000L)
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val clamped = ((minuteOfDay % 1440) + 1440) % 1440
        val h = clamped / 60
        val m = clamped % 60
        return "%02d:%02d".format(h, m)
    }

    fun currentDayOfWeekBit(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        // Calendar.MONDAY = 2 .. SUNDAY = 1 -> Bit 0=Pzt .. Bit 6=Paz
        val zeroBased = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
        return 1 shl zeroBased
    }

    /**
     * "YYYY-MM-DD" tarihini yerel epochDay degerine cevirir (minSdk 24 uyumlu).
     */
    fun parseIsoDateToEpochDay(isoDate: String): Long? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return Math.floorDiv(cal.timeInMillis, 86_400_000L)
    }

    fun epochDayToNoonMillis(epochDay: Long): Long {
        val utcMidnight = epochDay * 86_400_000L
        val calUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMidnight
        }
        val localCal = Calendar.getInstance().apply {
            clear()
            set(
                calUtc.get(Calendar.YEAR),
                calUtc.get(Calendar.MONTH),
                calUtc.get(Calendar.DAY_OF_MONTH),
                12,
                0,
                0
            )
        }
        return localCal.timeInMillis
    }

    /**
     * 0 = Pazartesi .. 6 = Pazar
     */
    fun dayOfWeekIndexFromEpochDay(epochDay: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * 86_400_000L
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
    }

    fun formatEpochDayShort(epochDay: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * 86_400_000L
        }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthShort = when (cal.get(Calendar.MONTH)) {
            0 -> "Oca"
            1 -> "Şub"
            2 -> "Mar"
            3 -> "Nis"
            4 -> "May"
            5 -> "Haz"
            6 -> "Tem"
            7 -> "Ağu"
            8 -> "Eyl"
            9 -> "Eki"
            10 -> "Kas"
            else -> "Ara"
        }
        return "$day $monthShort"
    }

    fun formatDecimalCompact(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.forLanguageTag("tr-TR"), "%.1f", value)
        }
    }

    fun yearMonthFromEpochDay(epochDay: Long): Pair<Int, Int> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * 86_400_000L
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun epochDayOf(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }
        return cal.timeInMillis / 86_400_000L
    }

    fun formatMonthYearTurkish(year: Int, monthZeroBased: Int): String {
        val monthFull = when (monthZeroBased) {
            0 -> "Ocak"
            1 -> "Şubat"
            2 -> "Mart"
            3 -> "Nisan"
            4 -> "Mayıs"
            5 -> "Haziran"
            6 -> "Temmuz"
            7 -> "Ağustos"
            8 -> "Eylül"
            9 -> "Ekim"
            10 -> "Kasım"
            else -> "Aralık"
        }
        return "$monthFull $year"
    }

    fun formatEpochDayFull(epochDay: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * 86_400_000L
        }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = formatMonthYearTurkish(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
        val weekday = when (dayOfWeekIndexFromEpochDay(epochDay)) {
            0 -> "Pazartesi"
            1 -> "Salı"
            2 -> "Çarşamba"
            3 -> "Perşembe"
            4 -> "Cuma"
            5 -> "Cumartesi"
            else -> "Pazar"
        }
        return "$day $month • $weekday"
    }
}

enum class GoldilocksSuggestion {
    NONE,
    LEVEL_UP_4_PERCENT, // Ust uste kolayca tamamlandi -> +%4 zorluk artisi oner
    STEP_DOWN_TWO_MIN   // Ust uste aksatildi -> 2 dakikalik safhaya donus oner
}

enum class ChainCellState {
    EMPTY,
    COMPLETED_FULL,
    COMPLETED_TWO_MIN,
    AVOIDED,
    SKIPPED,
    RECOVERY_PROTECTED // Asla Iki Kez Atlama kalkani ile korunan tek kacirilmis gun
}

data class ChainDayCell(
    val epochDay: Long,
    val state: ChainCellState,
    val isToday: Boolean
)

data class HabitDashboardItem(
    val habit: HabitEntity,
    val identity: IdentityEntity?,
    val stack: HabitStackEntity?,
    val stages: List<HabitStageEntity>,
    val todayStatus: HabitLogStatus?,
    val todayMeasuredValue: Double? = null,
    val todayNote: String = "",
    val activeStreakDays: Int,
    val isInRecoveryMode: Boolean, // Dun kacirildi ama onceki gun yapildi: "Asla Iki Kez Atlama" aktif!
    val goldilocksSuggestion: GoldilocksSuggestion,
    val chainCells: List<ChainDayCell>, // Son 28 gun GitHub tarzi zincir
    val totalAvoidanceDays: Int,
    val allLogs: List<com.example.data.local.entity.HabitLogEntity> = emptyList(),
    val mastery: HabitMasteryInfo = if (allLogs.isNotEmpty()) {
        HabitMasteryEngine.evaluateHistory(habit, allLogs)
    } else {
        HabitMasteryEngine.evaluateSnapshot(
            accumulatedDays = activeStreakDays.toDouble(),
            activeStreakDays = activeStreakDays
        )
    },
    val reminderEnabled: Boolean = false,
    val reminderMinutes: List<Int> = emptyList(),
    val reminderActiveDaysMask: Int = habit.activeDaysMask
) {
    val effectiveReminderMinutes: List<Int>
        get() = when {
            reminderEnabled && reminderMinutes.isNotEmpty() -> reminderMinutes
            habit.cueTimeMinute != null && (habit.type == HabitType.GOOD || habit.targetValue != null) -> listOf(habit.cueTimeMinute)
            else -> emptyList()
        }
}

data class ScorePoint(
    val epochDay: Long,
    val scorePercent: Float // 0f..100f
)

data class WeekdayStat(
    val dayIndex: Int, // 0=Pzt .. 6=Paz
    val shortLabel: String,
    val completedCount: Int,
    val totalOpportunities: Int,
    val successPercent: Int
)

data class WeeklyBarStat(
    val weekStartEpochDay: Long,
    val label: String,
    val completedDays: Int,
    val targetDays: Int
)

data class NumericLogPoint(
    val epochDay: Long,
    val value: Double,
    val meetsTarget: Boolean
)

data class HabitDetailData(
    val habit: HabitEntity,
    val identity: IdentityEntity?,
    val stack: HabitStackEntity?,
    val stages: List<HabitStageEntity>,
    val contract: com.example.data.local.entity.ContractEntity?,
    val todayLog: com.example.data.local.entity.HabitLogEntity?,
    val strengthScorePercent: Int,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val totalCompletions: Int,
    val last30DaysSuccessPercent: Int,
    val totalIdentityVotes: Int,
    val isInRecoveryMode: Boolean,
    val scoreHistory: List<ScorePoint>,
    val weekdayStats: List<WeekdayStat>,
    val strongestWeekday: WeekdayStat?,
    val weakestWeekday: WeekdayStat?,
    val weeklyMomentum: List<WeeklyBarStat>,
    val numericHistory: List<NumericLogPoint>,
    val numericAverage: Double?,
    val numericBest: Double?,
    val heatmap91Days: List<ChainDayCell>,
    val recentLogs: List<com.example.data.local.entity.HabitLogEntity>,
    val allLogsByDay: Map<Long, com.example.data.local.entity.HabitLogEntity> = recentLogs.associateBy { it.dateEpochDay },
    val mastery: HabitMasteryInfo = HabitMasteryEngine.evaluateSnapshot(
        accumulatedDays = totalCompletions.toDouble(),
        recent14RatePercent = last30DaysSuccessPercent,
        recent28RatePercent = last30DaysSuccessPercent,
        activeStreakDays = currentStreakDays
    ),
    val reminderSchedule: com.example.data.local.entity.ReminderScheduleEntity? = null
)

data class HabitEditDraft(
    val title: String,
    val promptQuestion: String,
    val drivingReasons: String,
    val obstaclePlan: String,
    val cueLocation: String,
    val triggerEnvironmentNote: String,
    val temptationBundle: String,
    val motivationRitual: String,
    val avoidanceBenefitLabel: String,
    val twoMinuteVersion: String,
    val commitmentNote: String,
    val microRewardText: String,
    val targetValue: Double?,
    val targetUnit: String,
    val frequencyPerWeek: Int,
    val iconKey: String = "",
    val colorKey: String = "",
    val activeDaysMask: Int = HabitEntity.ALL_DAYS_MASK,
    val reminderEnabled: Boolean? = null,
    val reminderTimesMinutes: List<Int>? = null,
    val reminderDaysMask: Int? = null
)

data class EmotionIntensityBadge(
    val emotionId: Long,
    val name: String,
    val intensity: Int
)

data class AwarenessEntrySummary(
    val id: Long,
    val createdAt: Long,
    val activityLabel: String,
    val emotions: List<EmotionIntensityBadge>,
    val emotionNote: String,
    val thoughtLabel: String,
    val thoughtCategoryName: String?,
    val thoughtNote: String,
    val linkedHabitTitle: String?,
    val linkedIdentityTitle: String?,
    val isUrgeTriggered: Boolean
)

data class HabitLogExportRow(
    val dateEpochDay: Long,
    val completedAt: Long,
    val habitTitle: String,
    val habitType: HabitType,
    val identityTitle: String,
    val status: HabitLogStatus,
    val votesEarned: Int,
    val twoMinuteVersion: String
)

data class CreateHabitDraft(
    val identityId: Long?,
    val type: HabitType,
    val title: String,
    val cueTimeMinute: Int?,
    val cueLocation: String,
    val anchorHabitText: String,
    val triggerEnvironmentNote: String,
    val temptationBundle: String,
    val motivationRitual: String,
    val avoidanceBenefitLabel: String,
    val twoMinuteVersion: String,
    val stage1Text: String,
    val stage2Text: String,
    val stage3Text: String,
    val commitmentNote: String,
    val microRewardText: String,
    val contractPartnerName: String,
    val contractConsequence: String,
    val enableReminder: Boolean,
    val iconKey: String = "",
    val colorKey: String = "",
    val targetValue: Double? = null,
    val targetUnit: String = "",
    val activeDaysMask: Int = HabitEntity.ALL_DAYS_MASK,
    val reminderTimesMinutes: List<Int> = emptyList()
)
