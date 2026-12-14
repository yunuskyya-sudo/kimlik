package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.local.entity.ActivityTagEntity
import com.example.data.local.entity.AutomaticThoughtEntity
import com.example.data.local.entity.AwarenessEntryEntity
import com.example.data.local.entity.EmotionEntity
import com.example.data.local.entity.EntryEmotionCrossRef
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.data.local.entity.ThoughtCategoryEntity
import kotlinx.coroutines.flow.Flow

data class EmotionWithIntensityRow(
    val entryId: Long,
    val emotionId: Long,
    val emotionName: String,
    val intensity: Int,
    val valence: Int = 0
)

@Dao
interface AwarenessDao {
    // --- Awareness Entries ---
    @Query("SELECT * FROM awareness_entries ORDER BY createdAt DESC")
    fun observeAllEntries(): Flow<List<AwarenessEntryEntity>>

    @Query("SELECT * FROM awareness_entries ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecentEntries(limit: Int = 50): Flow<List<AwarenessEntryEntity>>

    @Query("SELECT * FROM awareness_entries WHERE linkedHabitId = :habitId ORDER BY createdAt DESC")
    fun observeEntriesForHabit(habitId: Long): Flow<List<AwarenessEntryEntity>>

    @Query(
        """
        SELECT awareness_entries.* FROM awareness_entries
        JOIN awareness_entries_fts ON awareness_entries.id = awareness_entries_fts.rowid
        WHERE awareness_entries_fts MATCH :ftsQuery
        ORDER BY awareness_entries.createdAt DESC
        """
    )
    fun searchEntriesFullText(ftsQuery: String): Flow<List<AwarenessEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: AwarenessEntryEntity): Long

    @Query("DELETE FROM awareness_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: Long)

    // --- Entry Emotions ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntryEmotions(refs: List<EntryEmotionCrossRef>)

    @Query(
        """
        SELECT ee.entryId, ee.emotionId, e.name AS emotionName, ee.intensity, e.valence AS valence
        FROM entry_emotions ee
        INNER JOIN emotions e ON e.id = ee.emotionId
        """
    )
    fun observeAllEntryEmotions(): Flow<List<EmotionWithIntensityRow>>

    @Transaction
    suspend fun saveFullAwarenessEntry(
        entry: AwarenessEntryEntity,
        selectedEmotions: Map<Long, Int>,
        nowMillis: Long
    ): Long {
        val entryId = insertEntry(entry)
        if (selectedEmotions.isNotEmpty()) {
            val refs = selectedEmotions.map { (emotionId, intensity) ->
                EntryEmotionCrossRef(entryId = entryId, emotionId = emotionId, intensity = intensity)
            }
            insertEntryEmotions(refs)
            selectedEmotions.keys.forEach { touchEmotion(it, nowMillis) }
        }
        entry.activityId?.let { touchActivity(it, nowMillis) }
        entry.thoughtId?.let { touchThought(it, nowMillis) }
        return entryId
    }

    // --- Activities (Recent First) ---
    @Query("SELECT * FROM activities ORDER BY lastUsedAt DESC, usageCount DESC, name ASC")
    fun observeActivitiesByRecency(): Flow<List<ActivityTagEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertActivity(activity: ActivityTagEntity): Long

    @Query("UPDATE activities SET usageCount = usageCount + 1, lastUsedAt = :nowMillis WHERE id = :id")
    suspend fun touchActivity(id: Long, nowMillis: Long)

    // --- Emotions (Recent First) ---
    @Query("SELECT * FROM emotions ORDER BY lastUsedAt DESC, usageCount DESC, name ASC")
    fun observeEmotionsByRecency(): Flow<List<EmotionEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEmotion(emotion: EmotionEntity): Long

    @Query("UPDATE emotions SET usageCount = usageCount + 1, lastUsedAt = :nowMillis WHERE id = :id")
    suspend fun touchEmotion(id: Long, nowMillis: Long)

    // --- Thought Categories ---
    @Query("SELECT * FROM thought_categories ORDER BY id ASC")
    fun observeThoughtCategories(): Flow<List<ThoughtCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertThoughtCategories(categories: List<ThoughtCategoryEntity>)

    // --- Automatic Thoughts (Recent First) ---
    @Query("SELECT * FROM automatic_thoughts ORDER BY lastUsedAt DESC, usageCount DESC, text ASC")
    fun observeThoughtsByRecency(): Flow<List<AutomaticThoughtEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAutomaticThought(thought: AutomaticThoughtEntity): Long

    @Query("UPDATE automatic_thoughts SET usageCount = usageCount + 1, lastUsedAt = :nowMillis WHERE id = :id")
    suspend fun touchThought(id: Long, nowMillis: Long)

    // --- Reflection Notes ("Gunde Bir Satir") ---
    @Query("SELECT * FROM reflection_notes WHERE dateEpochDay = :epochDay LIMIT 1")
    fun observeReflectionForDay(epochDay: Long): Flow<ReflectionNoteEntity?>

    @Query("SELECT * FROM reflection_notes ORDER BY dateEpochDay DESC LIMIT :limit")
    fun observeRecentReflections(limit: Int = 30): Flow<List<ReflectionNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReflectionNote(note: ReflectionNoteEntity): Long

    // --- Bulk Seed Helpers ---
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertActivitiesBulk(items: List<ActivityTagEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEmotionsBulk(items: List<EmotionEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertThoughtsBulk(items: List<AutomaticThoughtEntity>)

    @Query("SELECT COUNT(*) FROM awareness_entries")
    suspend fun countEntries(): Int

    @Query("SELECT id FROM activities WHERE name = :name LIMIT 1")
    suspend fun findActivityIdByName(name: String): Long?

    @Query("SELECT id FROM emotions WHERE name = :name LIMIT 1")
    suspend fun findEmotionIdByName(name: String): Long?

    @Query("SELECT id FROM automatic_thoughts WHERE text = :text LIMIT 1")
    suspend fun findThoughtIdByText(text: String): Long?

    // --- Backup, Restore & Sample Cleanup Helpers ---
    @Query("SELECT * FROM awareness_entries ORDER BY id ASC")
    suspend fun getAllEntriesOnce(): List<AwarenessEntryEntity>

    @Query("SELECT * FROM entry_emotions")
    suspend fun getAllEntryEmotionsOnce(): List<EntryEmotionCrossRef>

    @Query("SELECT * FROM emotions ORDER BY id ASC")
    suspend fun getAllEmotionsOnce(): List<EmotionEntity>

    @Query("SELECT * FROM activities ORDER BY id ASC")
    suspend fun getAllActivitiesOnce(): List<ActivityTagEntity>

    @Query("SELECT * FROM thought_categories ORDER BY id ASC")
    suspend fun getAllThoughtCategoriesOnce(): List<ThoughtCategoryEntity>

    @Query("SELECT * FROM automatic_thoughts ORDER BY id ASC")
    suspend fun getAllThoughtsOnce(): List<AutomaticThoughtEntity>

    @Query("SELECT * FROM reflection_notes ORDER BY id ASC")
    suspend fun getAllReflectionsOnce(): List<ReflectionNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntriesReplace(items: List<AwarenessEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmotionsReplace(items: List<EmotionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivitiesReplace(items: List<ActivityTagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThoughtCategoriesReplace(items: List<ThoughtCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThoughtsReplace(items: List<AutomaticThoughtEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReflectionsReplace(items: List<ReflectionNoteEntity>)

    @Query("DELETE FROM awareness_entries WHERE activityCustomText = :activityText AND emotionNote = :emotionNote")
    suspend fun deleteEntriesMatchingSample(activityText: String, emotionNote: String): Int

    @Query("DELETE FROM reflection_notes WHERE content = :content")
    suspend fun deleteReflectionsMatchingContent(content: String): Int

    @Query("DELETE FROM entry_emotions")
    suspend fun clearAllEntryEmotions()

    @Query("DELETE FROM awareness_entries")
    suspend fun clearAllAwarenessEntries()

    @Query("DELETE FROM reflection_notes")
    suspend fun clearAllReflections()

    @Query("DELETE FROM automatic_thoughts")
    suspend fun clearAllThoughts()

    @Query("DELETE FROM thought_categories")
    suspend fun clearAllThoughtCategories()

    @Query("DELETE FROM emotions")
    suspend fun clearAllEmotions()

    @Query("DELETE FROM activities")
    suspend fun clearAllActivities()
}
