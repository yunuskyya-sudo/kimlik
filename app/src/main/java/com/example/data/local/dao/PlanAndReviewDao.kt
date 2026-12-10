package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.CookieJarEntryEntity
import com.example.data.local.entity.DailyPlanTaskEntity
import com.example.data.local.entity.PersonalNoteEntity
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

    @Query("UPDATE personal_notes SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setNotePinned(noteId: Long, pinned: Boolean, updatedAt: Long)

    @Query("DELETE FROM personal_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: Long)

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
}
