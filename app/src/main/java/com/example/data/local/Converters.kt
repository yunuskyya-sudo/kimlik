package com.example.data.local

import androidx.room.TypeConverter

enum class HabitType { GOOD, BAD }

enum class HabitLogStatus { FULL, TWO_MINUTE, SKIPPED, AVOIDED }

enum class ScorecardRating { POSITIVE, NEGATIVE, NEUTRAL }

enum class ReminderMode { HABIT, AWARENESS_INTERVAL, AWARENESS_FIXED, AWARENESS_RANDOM }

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
}
