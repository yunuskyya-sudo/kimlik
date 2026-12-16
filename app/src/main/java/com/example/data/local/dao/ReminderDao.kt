package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.ReminderMode
import com.example.data.local.entity.ReminderScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminder_schedules ORDER BY id ASC")
    fun observeAllSchedules(): Flow<List<ReminderScheduleEntity>>

    @Query("SELECT * FROM reminder_schedules WHERE isEnabled = 1")
    suspend fun getEnabledSchedulesOnce(): List<ReminderScheduleEntity>

    @Query("SELECT * FROM reminder_schedules WHERE habitId IS NULL AND mode NOT IN ('HABIT', 'FIXED') ORDER BY id ASC LIMIT 1")
    fun observePrimaryAwarenessSchedule(): Flow<ReminderScheduleEntity?>

    @Query("SELECT * FROM reminder_schedules WHERE habitId IS NOT NULL ORDER BY id ASC")
    fun observeHabitSchedules(): Flow<List<ReminderScheduleEntity>>

    @Query("SELECT * FROM reminder_schedules WHERE habitId = :habitId LIMIT 1")
    suspend fun getScheduleForHabit(habitId: Long): ReminderScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(schedule: ReminderScheduleEntity): Long

    @Query("DELETE FROM reminder_schedules WHERE habitId = :habitId")
    suspend fun deleteScheduleForHabit(habitId: Long)

    @Query("DELETE FROM reminder_schedules WHERE mode != :keepMode AND habitId IS NULL")
    suspend fun clearOtherAwarenessSchedules(keepMode: ReminderMode)

    @Query("SELECT * FROM reminder_schedules ORDER BY id ASC")
    suspend fun getAllSchedulesOnce(): List<ReminderScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedulesReplace(items: List<ReminderScheduleEntity>)

    @Query("DELETE FROM reminder_schedules")
    suspend fun clearAllSchedules()
}
