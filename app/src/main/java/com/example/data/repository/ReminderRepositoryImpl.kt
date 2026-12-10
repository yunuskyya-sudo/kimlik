package com.example.data.repository

import com.example.data.local.dao.ReminderDao
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow

class ReminderRepositoryImpl(
    private val reminderDao: ReminderDao,
    private val onRescheduleRequested: () -> Unit
) : ReminderRepository {

    override fun observeAllSchedules(): Flow<List<ReminderScheduleEntity>> =
        reminderDao.observeAllSchedules()

    override fun observePrimaryAwarenessSchedule(): Flow<ReminderScheduleEntity?> =
        reminderDao.observePrimaryAwarenessSchedule()

    override suspend fun getEnabledSchedulesOnce(): List<ReminderScheduleEntity> =
        reminderDao.getEnabledSchedulesOnce()

    override suspend fun saveSchedule(schedule: ReminderScheduleEntity): Long {
        val id = reminderDao.upsertSchedule(schedule)
        onRescheduleRequested()
        return id
    }

    override suspend fun deleteHabitSchedule(habitId: Long) {
        reminderDao.deleteScheduleForHabit(habitId)
        onRescheduleRequested()
    }
}
