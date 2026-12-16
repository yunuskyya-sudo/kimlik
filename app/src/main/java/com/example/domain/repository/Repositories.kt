package com.example.domain.repository

import com.example.data.local.HabitLogStatus
import com.example.data.local.ScorecardRating
import com.example.data.local.entity.ActivityTagEntity
import com.example.data.local.entity.AutomaticThoughtEntity
import com.example.data.local.entity.EmotionEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.data.local.entity.ScorecardItemEntity
import com.example.data.local.entity.ThoughtCategoryEntity
import com.example.domain.model.AwarenessEntrySummary
import com.example.domain.model.CreateHabitDraft
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.HabitDetailData
import com.example.domain.model.HabitEditDraft
import kotlinx.coroutines.flow.Flow

/**
 * Soyutlanmis Repository arayuzleri:
 * Su an tamamen yerel Room ile calisir; ileride bulut senkronizasyonu eklenmeye hazirdir.
 */
interface HabitRepository {
    fun observeIdentities(): Flow<List<IdentityEntity>>
    fun observeTotalVotes(): Flow<Int>
    fun observeDashboardHabits(): Flow<List<HabitDashboardItem>>
    fun observeHabitDetail(habitId: Long): Flow<HabitDetailData?>
    fun observeAllHabitLogsForExport(): Flow<List<com.example.domain.model.HabitLogExportRow>>
    fun observeScorecardItems(): Flow<List<ScorecardItemEntity>>
    suspend fun getHabitById(habitId: Long): HabitEntity?
    suspend fun addIdentity(title: String, subtitle: String = "", iconKey: String = "spa"): Long
    suspend fun addScorecardItem(behavior: String, rating: ScorecardRating): Long
    suspend fun deleteScorecardItem(id: Long)
    suspend fun createHabit(draft: CreateHabitDraft): Long
    suspend fun updateHabitDetails(habitId: Long, draft: HabitEditDraft)
    suspend fun toggleHabitCompletion(
        habitId: Long,
        status: HabitLogStatus,
        dateEpochDay: Long
    ): Boolean
    suspend fun logHabitWithValue(
        habitId: Long,
        status: HabitLogStatus,
        dateEpochDay: Long,
        measuredValue: Double?,
        note: String = ""
    ): Boolean
    suspend fun saveDailyLogNote(
        habitId: Long,
        dateEpochDay: Long,
        note: String
    )
    suspend fun clearHabitLogForDay(
        habitId: Long,
        dateEpochDay: Long
    )
    suspend fun completeHabitFromNotification(habitId: Long, status: HabitLogStatus): Boolean
    suspend fun incrementReduceHabitFromNotification(habitId: Long): Double?
    suspend fun saveHabitReminderSchedule(
        habitId: Long,
        enabled: Boolean,
        minutes: List<Int>,
        activeDaysMask: Int
    )
    suspend fun adjustHabitStage(habitId: Long, newStageIndex: Int)
    suspend fun archiveHabit(habitId: Long)
    fun observeArchivedHabits(): Flow<List<HabitEntity>>
    suspend fun restoreHabit(habitId: Long)
    suspend fun pauseHabit(habitId: Long, startEpochDay: Long, endEpochDay: Long?)
    suspend fun resumeHabit(habitId: Long)
    suspend fun deleteHabitPermanently(habitId: Long)
    fun observeQueuedHabits(): Flow<List<HabitEntity>>
    suspend fun activateQueuedHabit(habitId: Long)
    suspend fun moveHabitsToQueue(habitIds: List<Long>)
}

interface AwarenessRepository {
    fun observeActivities(): Flow<List<ActivityTagEntity>>
    fun observeEmotions(): Flow<List<EmotionEntity>>
    fun observeThoughtCategories(): Flow<List<ThoughtCategoryEntity>>
    fun observeAutomaticThoughts(): Flow<List<AutomaticThoughtEntity>>
    fun observeAllEntries(): Flow<List<AwarenessEntrySummary>>
    fun observeRecentEntries(limit: Int = 40): Flow<List<AwarenessEntrySummary>>
    fun observeEntriesForHabit(habitId: Long): Flow<List<AwarenessEntrySummary>>
    fun searchEntries(query: String): Flow<List<AwarenessEntrySummary>>
    fun observeReflectionForToday(): Flow<ReflectionNoteEntity?>
    fun observeRecentReflections(limit: Int = 30): Flow<List<ReflectionNoteEntity>>
    suspend fun addActivityTag(name: String): Long
    suspend fun addEmotionTag(name: String, valence: Int = 0): Long
    suspend fun addAutomaticThought(text: String, categoryId: Long?): Long
    suspend fun saveAwarenessEntry(
        activityId: Long?,
        activityCustomText: String,
        selectedEmotions: Map<Long, Int>,
        overallIntensity: Int,
        emotionNote: String,
        thoughtId: Long?,
        thoughtCustomText: String,
        thoughtCategoryId: Long?,
        thoughtNote: String,
        linkedHabitId: Long?,
        linkedIdentityId: Long?,
        isUrgeTriggered: Boolean
    ): Long
    suspend fun deleteAwarenessEntry(entryId: Long)
    suspend fun saveDailyReflection(content: String)
}

interface ReminderRepository {
    fun observeAllSchedules(): Flow<List<ReminderScheduleEntity>>
    fun observePrimaryAwarenessSchedule(): Flow<ReminderScheduleEntity?>
    suspend fun getEnabledSchedulesOnce(): List<ReminderScheduleEntity>
    suspend fun saveSchedule(schedule: ReminderScheduleEntity): Long
    suspend fun deleteHabitSchedule(habitId: Long)
}
