package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.ContractEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.HabitStackEntity
import com.example.data.local.entity.HabitStageEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.ScorecardItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    // --- Identities ---
    @Query("SELECT * FROM identities ORDER BY totalVotes DESC, createdAt ASC")
    fun observeIdentities(): Flow<List<IdentityEntity>>

    @Query("SELECT * FROM identities WHERE id = :id")
    suspend fun getIdentityById(id: Long): IdentityEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIdentity(identity: IdentityEntity): Long

    @Query("UPDATE identities SET totalVotes = MAX(0, totalVotes + :delta) WHERE id = :identityId")
    suspend fun adjustIdentityVotes(identityId: Long, delta: Int)

    @Query("SELECT COALESCE(SUM(totalVotes), 0) FROM identities")
    fun observeTotalVotes(): Flow<Int>

    @Query("SELECT COUNT(*) FROM identities")
    suspend fun countIdentities(): Int

    @Query("SELECT * FROM identities WHERE title = :title LIMIT 1")
    suspend fun findIdentityByTitle(title: String): IdentityEntity?

    // --- Habits ---
    @Query("SELECT COUNT(*) FROM habits WHERE isArchived = 0 AND queuePosition IS NULL")
    suspend fun countActiveHabits(): Int

    @Query("SELECT * FROM habits WHERE title = :title AND isArchived = 0 LIMIT 1")
    suspend fun findActiveHabitByTitle(title: String): HabitEntity?

    @Query("SELECT * FROM habits WHERE isArchived = 0 AND queuePosition IS NULL ORDER BY createdAt ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE isArchived = 0 AND queuePosition IS NOT NULL ORDER BY queuePosition ASC, createdAt ASC")
    fun observeQueuedHabits(): Flow<List<HabitEntity>>

    @Query("SELECT COALESCE(MAX(queuePosition), 0) FROM habits WHERE isArchived = 0 AND queuePosition IS NOT NULL")
    suspend fun getMaxQueuePosition(): Int

    @Query("UPDATE habits SET queuePosition = NULL, createdAt = :activatedAt WHERE id = :habitId")
    suspend fun activateQueuedHabit(habitId: Long, activatedAt: Long)

    @Query("UPDATE habits SET queuePosition = :queuePosition WHERE id = :habitId")
    suspend fun setHabitQueuePosition(habitId: Long, queuePosition: Int?)

    @Query("SELECT * FROM habits WHERE isArchived = 1 ORDER BY createdAt DESC")
    fun observeArchivedHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :habitId")
    suspend fun getHabitById(habitId: Long): HabitEntity?

    @Query("SELECT * FROM habits WHERE id = :habitId LIMIT 1")
    fun observeHabitById(habitId: Long): Flow<HabitEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("UPDATE habits SET currentStageIndex = :stageIndex WHERE id = :habitId")
    suspend fun updateHabitStageIndex(habitId: Long, stageIndex: Int)

    @Query("UPDATE habits SET isArchived = 1, queuePosition = NULL WHERE id = :habitId")
    suspend fun archiveHabit(habitId: Long)

    @Query("UPDATE habits SET isArchived = 0 WHERE id = :habitId")
    suspend fun restoreHabit(habitId: Long)

    @Query("UPDATE habits SET pauseStartEpochDay = :startEpochDay, pauseEndEpochDay = :endEpochDay WHERE id = :habitId")
    suspend fun pauseHabit(habitId: Long, startEpochDay: Long, endEpochDay: Long?)

    @Query("UPDATE habits SET pauseStartEpochDay = NULL, pauseEndEpochDay = NULL WHERE id = :habitId")
    suspend fun resumeHabit(habitId: Long)

    @Query("DELETE FROM habits WHERE id = :habitId")
    suspend fun deleteHabitById(habitId: Long)

    // --- Habit Stacks ---
    @Query("SELECT * FROM habit_stacks")
    fun observeAllStacks(): Flow<List<HabitStackEntity>>

    @Query("SELECT * FROM habit_stacks WHERE newHabitId = :habitId LIMIT 1")
    fun observeStackForHabit(habitId: Long): Flow<HabitStackEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStack(stack: HabitStackEntity): Long

    // --- Habit Stages ---
    @Query("SELECT * FROM habit_stages ORDER BY habitId, stageOrder ASC")
    fun observeAllStages(): Flow<List<HabitStageEntity>>

    @Query("SELECT * FROM habit_stages WHERE habitId = :habitId ORDER BY stageOrder ASC")
    fun observeStagesForHabit(habitId: Long): Flow<List<HabitStageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStages(stages: List<HabitStageEntity>)

    // --- Habit Logs ---
    @Query("SELECT * FROM habit_logs ORDER BY dateEpochDay DESC, completedAt DESC")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY dateEpochDay DESC")
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE dateEpochDay >= :sinceEpochDay ORDER BY dateEpochDay DESC")
    fun observeLogsSince(sinceEpochDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun getLogForDate(habitId: Long, dateEpochDay: Long): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity): Long

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay")
    suspend fun deleteLogForDate(habitId: Long, dateEpochDay: Long)

    @Transaction
    suspend fun recordCompletionAndVote(log: HabitLogEntity, identityId: Long?): Boolean {
        val existing = getLogForDate(log.habitId, log.dateEpochDay)
        val previousVotes = existing?.votesEarned ?: 0
        val delta = log.votesEarned - previousVotes
        upsertLog(log)
        if (identityId != null && delta != 0) {
            adjustIdentityVotes(identityId, delta)
        }
        return delta > 0
    }

    @Transaction
    suspend fun removeCompletionAndVote(habitId: Long, dateEpochDay: Long, identityId: Long?) {
        val existing = getLogForDate(habitId, dateEpochDay) ?: return
        deleteLogForDate(habitId, dateEpochDay)
        if (identityId != null && existing.votesEarned > 0) {
            adjustIdentityVotes(identityId, -existing.votesEarned)
        }
    }

    // --- Contracts ---
    @Query("SELECT * FROM contracts ORDER BY signedAt DESC")
    fun observeContracts(): Flow<List<ContractEntity>>

    @Query("SELECT * FROM contracts WHERE habitId = :habitId ORDER BY signedAt DESC LIMIT 1")
    fun observeContractForHabit(habitId: Long): Flow<ContractEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContract(contract: ContractEntity): Long

    // --- Scorecard ---
    @Query("SELECT * FROM scorecard_items ORDER BY createdAt DESC")
    fun observeScorecardItems(): Flow<List<ScorecardItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScorecardItem(item: ScorecardItemEntity): Long

    @Query("DELETE FROM scorecard_items WHERE id = :id")
    suspend fun deleteScorecardItem(id: Long)

    // --- Backup, Restore & Sample Cleanup Helpers ---
    @Query("SELECT * FROM identities ORDER BY id ASC")
    suspend fun getAllIdentitiesOnce(): List<IdentityEntity>

    @Query("SELECT * FROM habits ORDER BY id ASC")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Query("SELECT * FROM habit_stacks ORDER BY id ASC")
    suspend fun getAllStacksOnce(): List<HabitStackEntity>

    @Query("SELECT * FROM habit_stages ORDER BY id ASC")
    suspend fun getAllStagesOnce(): List<HabitStageEntity>

    @Query("SELECT * FROM habit_logs ORDER BY id ASC")
    suspend fun getAllLogsOnce(): List<HabitLogEntity>

    @Query("SELECT * FROM contracts ORDER BY id ASC")
    suspend fun getAllContractsOnce(): List<ContractEntity>

    @Query("SELECT * FROM scorecard_items ORDER BY id ASC")
    suspend fun getAllScorecardItemsOnce(): List<ScorecardItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIdentitiesReplace(items: List<IdentityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitsReplace(items: List<HabitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStacksReplace(items: List<HabitStackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogsReplace(items: List<HabitLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContractsReplace(items: List<ContractEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScorecardItemsReplace(items: List<ScorecardItemEntity>)

    @Query("DELETE FROM habits WHERE title = :title")
    suspend fun deleteHabitsByTitle(title: String): Int

    @Query("SELECT COUNT(*) FROM habits WHERE identityId = :identityId")
    suspend fun countHabitsForIdentity(identityId: Long): Int

    @Query("DELETE FROM identities WHERE id = :identityId")
    suspend fun deleteIdentityById(identityId: Long): Int

    @Query("DELETE FROM scorecard_items WHERE behavior = :behavior")
    suspend fun deleteScorecardItemsByBehavior(behavior: String): Int

    @Query("DELETE FROM contracts")
    suspend fun clearAllContracts()

    @Query("DELETE FROM habit_logs")
    suspend fun clearAllHabitLogs()

    @Query("DELETE FROM habit_stages")
    suspend fun clearAllHabitStages()

    @Query("DELETE FROM habit_stacks")
    suspend fun clearAllHabitStacks()

    @Query("DELETE FROM habits")
    suspend fun clearAllHabits()

    @Query("DELETE FROM identities")
    suspend fun clearAllIdentities()

    @Query("DELETE FROM scorecard_items")
    suspend fun clearAllScorecardItems()
}
