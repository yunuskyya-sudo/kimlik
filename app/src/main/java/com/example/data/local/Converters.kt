package com.example.data.local

import androidx.room.TypeConverter

enum class HabitType { GOOD, BAD }

enum class HabitLogStatus { FULL, TWO_MINUTE, SKIPPED, AVOIDED }

enum class ScorecardRating { POSITIVE, NEGATIVE, NEUTRAL }

enum class ReminderMode { HABIT, FIXED, AWARENESS_INTERVAL, AWARENESS_FIXED, AWARENESS_RANDOM }

enum class GoalTimeframe(val label: String, val defaultDays: Int) {
    WEEKLY("Haftalık", 7),
    MONTHLY("Aylık", 30),
    QUARTER_90("90 Günlük", 90),
    YEARLY("Yıllık", 365)
}

enum class GoalMetricMode(val label: String, val shortHint: String) {
    QUIT_CLEAN_DAYS("Kurtulma / Temiz Gün", "Hedef süre boyunca temiz kalma günü"),
    REDUCE_AVG_UNDER("Günlük Ortalama Limiti", "Günlük ortalamayı hedefin altına indirme"),
    HABIT_TOTAL_SUM("Toplam Miktar", "Dönem içindeki toplam sayfa, dakika veya adet"),
    HABIT_COMPLETION_DAYS("Tamamlama Günü", "Dönem içinde alışkanlığı yapma günü"),
    MANUAL_PROGRESS("Serbest Hedef", "Kendi belirlediğin ilerleme veya onay")
}

class Converters {
    @TypeConverter
    fun fromHabitType(value: HabitType): String = value.name

    @TypeConverter
    fun toHabitType(value: String): HabitType = runCatching { HabitType.valueOf(value) }.getOrDefault(HabitType.GOOD)

    @TypeConverter
    fun fromHabitLogStatus(value: HabitLogStatus): String = value.name

    @TypeConverter
    fun toHabitLogStatus(value: String): HabitLogStatus = runCatching { HabitLogStatus.valueOf(value) }.getOrDefault(HabitLogStatus.FULL)

    @TypeConverter
    fun fromScorecardRating(value: ScorecardRating): String = value.name

    @TypeConverter
    fun toScorecardRating(value: String): ScorecardRating = runCatching { ScorecardRating.valueOf(value) }.getOrDefault(ScorecardRating.NEUTRAL)

    @TypeConverter
    fun fromReminderMode(value: ReminderMode): String = value.name

    @TypeConverter
    fun toReminderMode(value: String): ReminderMode = runCatching { ReminderMode.valueOf(value) }.getOrDefault(ReminderMode.AWARENESS_INTERVAL)

    @TypeConverter
    fun fromGoalTimeframe(value: GoalTimeframe): String = value.name

    @TypeConverter
    fun toGoalTimeframe(value: String): GoalTimeframe = runCatching { GoalTimeframe.valueOf(value) }.getOrDefault(GoalTimeframe.MONTHLY)

    @TypeConverter
    fun fromGoalMetricMode(value: GoalMetricMode): String = value.name

    @TypeConverter
    fun toGoalMetricMode(value: String): GoalMetricMode = runCatching { GoalMetricMode.valueOf(value) }.getOrDefault(GoalMetricMode.MANUAL_PROGRESS)
}
