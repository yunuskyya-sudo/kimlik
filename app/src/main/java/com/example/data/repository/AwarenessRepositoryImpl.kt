package com.example.data.repository

import com.example.data.local.dao.AwarenessDao
import com.example.data.local.dao.HabitDao
import com.example.data.local.entity.ActivityTagEntity
import com.example.data.local.entity.AutomaticThoughtEntity
import com.example.data.local.entity.AwarenessEntryEntity
import com.example.data.local.entity.EmotionEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.data.local.entity.ThoughtCategoryEntity
import com.example.domain.model.AwarenessEntrySummary
import com.example.domain.model.EmotionIntensityBadge
import com.example.domain.model.LocalDayHelper
import com.example.domain.repository.AwarenessRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class AwarenessRepositoryImpl(
    private val awarenessDao: AwarenessDao,
    private val habitDao: HabitDao,
    private val onAwarenessLogged: () -> Unit = {}
) : AwarenessRepository {

    override fun observeActivities(): Flow<List<ActivityTagEntity>> =
        awarenessDao.observeActivitiesByRecency()

    override fun observeEmotions(): Flow<List<EmotionEntity>> =
        awarenessDao.observeEmotionsByRecency()

    override fun observeThoughtCategories(): Flow<List<ThoughtCategoryEntity>> =
        awarenessDao.observeThoughtCategories()

    override fun observeAutomaticThoughts(): Flow<List<AutomaticThoughtEntity>> =
        awarenessDao.observeThoughtsByRecency()

    override fun observeAllEntries(): Flow<List<AwarenessEntrySummary>> =
        mapEntriesToSummary(awarenessDao.observeAllEntries())

    override fun observeRecentEntries(limit: Int): Flow<List<AwarenessEntrySummary>> =
        mapEntriesToSummary(awarenessDao.observeRecentEntries(limit))

    override fun observeEntriesForHabit(habitId: Long): Flow<List<AwarenessEntrySummary>> =
        mapEntriesToSummary(awarenessDao.observeEntriesForHabit(habitId))

    override fun searchEntries(query: String): Flow<List<AwarenessEntrySummary>> {
        val cleaned = query.trim().replace("\"", "")
        if (cleaned.isEmpty()) return observeRecentEntries(50)
        return mapEntriesToSummary(awarenessDao.searchEntriesFullText("$cleaned*"))
    }

    private fun mapEntriesToSummary(
        source: Flow<List<AwarenessEntryEntity>>
    ): Flow<List<AwarenessEntrySummary>> {
        val tagsCombine = combine(
            awarenessDao.observeActivitiesByRecency(),
            awarenessDao.observeAllEntryEmotions(),
            awarenessDao.observeThoughtsByRecency(),
            awarenessDao.observeThoughtCategories()
        ) { activities, entryEmotions, thoughts, categories ->
            Quadruple(
                activities.associateBy { it.id },
                entryEmotions.groupBy { it.entryId },
                thoughts.associateBy { it.id },
                categories.associateBy { it.id }
            )
        }

        return combine(
            source,
            tagsCombine,
            habitDao.observeActiveHabits(),
            habitDao.observeIdentities()
        ) { entries, tags, habits, identities ->
            val habitMap = habits.associateBy { it.id }
            val identityMap = identities.associateBy { it.id }
            entries.map { entry ->
                val activityName = entry.activityId?.let { tags.first[it]?.name }
                val activityCombined = listOfNotNull(
                    activityName,
                    entry.activityCustomText.takeIf { it.isNotBlank() }
                ).joinToString(" • ")

                val thoughtObj = entry.thoughtId?.let { tags.third[it] }
                val thoughtCombined = listOfNotNull(
                    thoughtObj?.text,
                    entry.thoughtCustomText.takeIf { it.isNotBlank() }
                ).joinToString(" • ")

                val categoryId = entry.thoughtCategoryId ?: thoughtObj?.categoryId
                val categoryName = categoryId?.let { tags.fourth[it]?.name }

                val emotions = tags.second[entry.id].orEmpty().map { row ->
                    EmotionIntensityBadge(
                        emotionId = row.emotionId,
                        name = row.emotionName,
                        intensity = row.intensity
                    )
                }

                AwarenessEntrySummary(
                    id = entry.id,
                    createdAt = entry.createdAt,
                    activityLabel = activityCombined,
                    emotions = emotions,
                    emotionNote = entry.emotionNote,
                    thoughtLabel = thoughtCombined,
                    thoughtCategoryName = categoryName,
                    thoughtNote = entry.thoughtNote,
                    linkedHabitTitle = entry.linkedHabitId?.let { habitMap[it]?.title },
                    linkedIdentityTitle = entry.linkedIdentityId?.let { identityMap[it]?.title },
                    isUrgeTriggered = entry.isUrgeTriggered
                )
            }
        }
    }

    override fun observeReflectionForToday(): Flow<ReflectionNoteEntity?> =
        awarenessDao.observeReflectionForDay(LocalDayHelper.todayEpochDay())

    override fun observeRecentReflections(limit: Int): Flow<List<ReflectionNoteEntity>> =
        awarenessDao.observeRecentReflections(limit)

    override suspend fun addActivityTag(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return awarenessDao.insertActivity(
            ActivityTagEntity(name = trimmed, usageCount = 1, lastUsedAt = System.currentTimeMillis())
        )
    }

    override suspend fun addEmotionTag(name: String, valence: Int): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return awarenessDao.insertEmotion(
            EmotionEntity(
                name = trimmed,
                valence = valence,
                isDefault = false,
                usageCount = 1,
                lastUsedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun addAutomaticThought(text: String, categoryId: Long?): Long {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return -1L
        return awarenessDao.insertAutomaticThought(
            AutomaticThoughtEntity(
                text = trimmed,
                categoryId = categoryId,
                usageCount = 1,
                lastUsedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun saveAwarenessEntry(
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
    ): Long {
        val now = System.currentTimeMillis()
        val entry = AwarenessEntryEntity(
            createdAt = now,
            activityId = activityId,
            activityCustomText = activityCustomText.trim(),
            emotionNote = emotionNote.trim(),
            overallIntensity = overallIntensity.coerceIn(1, 10),
            thoughtId = thoughtId,
            thoughtCustomText = thoughtCustomText.trim(),
            thoughtCategoryId = thoughtCategoryId,
            thoughtNote = thoughtNote.trim(),
            linkedHabitId = linkedHabitId,
            linkedIdentityId = linkedIdentityId,
            isUrgeTriggered = isUrgeTriggered
        )
        val entryId = awarenessDao.saveFullAwarenessEntry(entry, selectedEmotions, now)
        onAwarenessLogged()
        return entryId
    }

    override suspend fun deleteAwarenessEntry(entryId: Long) {
        awarenessDao.deleteEntryById(entryId)
    }

    override suspend fun saveDailyReflection(content: String) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return
        awarenessDao.upsertReflectionNote(
            ReflectionNoteEntity(
                dateEpochDay = LocalDayHelper.todayEpochDay(),
                content = trimmed,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
