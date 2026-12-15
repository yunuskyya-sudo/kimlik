package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.CookieJarEntryEntity
import com.example.data.local.entity.DailyPlanTaskEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitRoutineEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.data.local.entity.RewardVaultEntryEntity
import com.example.data.local.entity.WeeklyReviewEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanAndReviewDao {
    // --- Daily Plan Tasks ---
    @Query(
        """
        SELECT * FROM daily_plan_tasks
        WHERE dateEpochDay = :dateEpochDay
        ORDER BY isTopPriority DESC, isCompleted ASC, sortOrder ASC, createdAt ASC
        """
    )
    fun observeTasksForDay(dateEpochDay: Long): Flow<List<DailyPlanTaskEntity>>

    @Query("SELECT COUNT(*) FROM daily_plan_tasks WHERE dateEpochDay = :dateEpochDay")
    suspend fun countTasksForDay(dateEpochDay: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: DailyPlanTaskEntity): Long

    @Update
    suspend fun updateTask(task: DailyPlanTaskEntity)

    @Query("UPDATE daily_plan_tasks SET isCompleted = :completed WHERE id = :taskId")
    suspend fun setTaskCompleted(taskId: Long, completed: Boolean)

    @Query("DELETE FROM daily_plan_tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: Long)

    // --- Personal Notes ---
    @Query("SELECT * FROM personal_notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllNotes(): Flow<List<PersonalNoteEntity>>

    @Query("SELECT * FROM personal_notes")
    suspend fun getAllNotesOnce(): List<PersonalNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: PersonalNoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotesReplace(notes: List<PersonalNoteEntity>)

    @Query("UPDATE personal_notes SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setNotePinned(noteId: Long, pinned: Boolean, updatedAt: Long)

    @Query("DELETE FROM personal_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: Long)

    @Query("DELETE FROM personal_notes")
    suspend fun clearAllNotes()

    // --- Weekly Reviews ---
    @Query("SELECT * FROM weekly_reviews ORDER BY weekStartEpochDay DESC")
    fun observeAllWeeklyReviews(): Flow<List<WeeklyReviewEntity>>

    @Query("SELECT * FROM weekly_reviews WHERE weekStartEpochDay = :weekStartEpochDay LIMIT 1")
    fun observeWeeklyReview(weekStartEpochDay: Long): Flow<WeeklyReviewEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeeklyReview(review: WeeklyReviewEntity)

    // --- Cookie Jar (Kurabiye Kavanozu) ---
    @Query("SELECT * FROM cookie_jar_entries ORDER BY createdAt DESC")
    fun observeCookieJarEntries(): Flow<List<CookieJarEntryEntity>>

    @Query("SELECT COUNT(*) FROM cookie_jar_entries")
    suspend fun countCookieJarEntries(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCookieJarEntry(entry: CookieJarEntryEntity): Long

    @Query("DELETE FROM cookie_jar_entries WHERE id = :id")
    suspend fun deleteCookieJarEntry(id: Long)

    // --- Goals (Hedefler) ---
    @Query("SELECT * FROM goals ORDER BY isCompleted ASC, endEpochDay ASC, updatedAt DESC")
    fun observeAllGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY isCompleted ASC, endEpochDay ASC, updatedAt DESC")
    suspend fun getAllGoalsOnce(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: GoalEntity): Long

    @Query(
        """
        UPDATE goals
        SET currentManualValue = :value,
            isCompleted = :isCompleted,
            completedAt = :completedAt,
            updatedAt = :updatedAt
        WHERE id = :goalId
        """
    )
    suspend fun updateGoalManualProgress(
        goalId: Long,
        value: Double,
        isCompleted: Boolean,
        completedAt: Long?,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE goals
        SET isCompleted = :completed,
            completedAt = :completedAt,
            updatedAt = :updatedAt
        WHERE id = :goalId
        """
    )
    suspend fun setGoalCompleted(
        goalId: Long,
        completed: Boolean,
        completedAt: Long?,
        updatedAt: Long
    )

    @Query("DELETE FROM goals WHERE id = :goalId")
    suspend fun deleteGoal(goalId: Long)

    // --- Habit Routines (Rehberli Rutin Akislari) ---
    @Query("SELECT * FROM habit_routines ORDER BY updatedAt DESC, id ASC")
    fun observeAllRoutines(): Flow<List<HabitRoutineEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: HabitRoutineEntity): Long

    @Query("DELETE FROM habit_routines WHERE id = :routineId")
    suspend fun deleteRoutine(routineId: Long)

    // --- Reward Vault (Odul ve Basari Kutusu) ---
    @Query("SELECT * FROM reward_vault_entries ORDER BY isClaimed ASC, updatedAt DESC, id DESC")
    fun observeRewardVaultEntries(): Flow<List<RewardVaultEntryEntity>>

    @Query("SELECT * FROM reward_vault_entries WHERE sourceKey = :sourceKey LIMIT 1")
    suspend fun getRewardBySourceKey(sourceKey: String): RewardVaultEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRewardVaultEntry(entry: RewardVaultEntryEntity): Long

    @Query("DELETE FROM reward_vault_entries WHERE id = :entryId")
    suspend fun deleteRewardVaultEntry(entryId: Long)
}
