package com.example.data.repository

import com.example.data.local.GoalMetricMode
import com.example.data.local.GoalTimeframe
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.dao.AwarenessDao
import com.example.data.local.dao.HabitDao
import com.example.data.local.dao.PlanAndReviewDao
import com.example.data.local.entity.CookieJarEntryEntity
import com.example.data.local.entity.DailyPlanTaskEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.data.local.entity.WeeklyReviewEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesStore
import com.example.domain.model.GoalProgressEngine
import com.example.domain.model.GoalProgressItem
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class CorrelationKind {
    SYNERGY,    // Pozitif zincirleme etki (A yapildiginda B artiyor)
    NEXT_DAY,   // Ertesi gun etkisi (Orn. Uyku -> ertesi gun Kitap/Meditasyon)
    TRIGGER     // Tetikleyici / uyari (Orn. Zor duygular -> sigara artisi)
}

data class CorrelationInsight(
    val id: String,
    val title: String,
    val detail: String,
    val withConditionPercent: Int,
    val withoutConditionPercent: Int,
    val deltaPercent: Int,
    val sampleDays: Int,
    val kind: CorrelationKind
)

data class HabitWeeklyScoreItem(
    val habitId: Long,
    val title: String,
    val completedDays: Int,
    val targetDays: Int,
    val percent: Int,
    val averageNumeric: Double?,
    val unit: String,
    val isBad: Boolean
)

data class WeeklyReportData(
    val weekStartEpochDay: Long,
    val weekRangeLabel: String,
    val overallCompletionPercent: Int,
    val totalVotesEarned: Int,
    val activeHabitCount: Int,
    val topStrongest: List<HabitWeeklyScoreItem>,
    val needsAttention: HabitWeeklyScoreItem?,
    val numericHighlights: List<HabitWeeklyScoreItem>
)

data class HealthMilestone(
    val label: String,
    val description: String,
    val achieved: Boolean
)

data class SmokingSavingsSummary(
    val habitId: Long,
    val habitTitle: String,
    val loggedDaysCount: Int,
    val baselinePerDay: Int,
    val packPriceTl: Double,
    val cigarettesPerPack: Int,
    val recent7DayAverage: Double?,
    val overallAverage: Double,
    val todayCount: Double?,
    val totalCigarettesAvoided: Int,
    val totalMoneySavedTl: Double,
    val projectedMonthlySavingsTl: Double,
    val projectedYearlySavingsTl: Double,
    val targetPerDay: Double?,
    val daysUnderTarget: Int,
    val milestones: List<HealthMilestone>
)

data class InsightsSummaryData(
    val weeklyReport: WeeklyReportData,
    val currentWeekReview: WeeklyReviewEntity?,
    val pastReviews: List<WeeklyReviewEntity>,
    val correlations: List<CorrelationInsight>,
    val smokingSavings: SmokingSavingsSummary?
)

class PlanAndInsightsRepository(
    private val planAndReviewDao: PlanAndReviewDao,
    private val habitDao: HabitDao,
    private val awarenessDao: AwarenessDao,
    private val preferencesStore: UserPreferencesStore,
    private val onHabitsChanged: () -> Unit = {}
) {
    // --- Daily Plan ---
    fun observeTasksForDay(dateEpochDay: Long): Flow<List<DailyPlanTaskEntity>> =
        planAndReviewDao.observeTasksForDay(dateEpochDay)

    suspend fun addPlanTask(
        dateEpochDay: Long,
        title: String,
        isTopPriority: Boolean
    ): Long {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return -1L
        val count = planAndReviewDao.countTasksForDay(dateEpochDay)
        val id = planAndReviewDao.insertTask(
            DailyPlanTaskEntity(
                dateEpochDay = dateEpochDay,
                title = trimmed,
                isTopPriority = isTopPriority,
                isCompleted = false,
                sortOrder = count
            )
        )
        return id
    }

    suspend fun toggleTaskCompleted(task: DailyPlanTaskEntity) {
        planAndReviewDao.setTaskCompleted(task.id, !task.isCompleted)
    }

    suspend fun deletePlanTask(taskId: Long) {
        planAndReviewDao.deleteTask(taskId)
    }

    /**
     * Kullanicinin "GÜNÜ PLANLAMAK" (veya icinde "plan" gecen aktif) aliskanligini
     * bugun icin otomatik olarak TAMAMLANDI isaretler.
     */
    suspend fun markDailyPlanningHabitCompleted(dateEpochDay: Long = LocalDayHelper.todayEpochDay()): String? {
        val allHabits = habitDao.getAllHabitsOnce().filter { !it.isArchived }
        val planningHabit = allHabits.firstOrNull {
            it.title.lowercase(Locale("tr", "TR")).contains("plan")
        } ?: return null

        val existing = habitDao.getLogForDate(planningHabit.id, dateEpochDay)
        if (existing?.status == HabitLogStatus.FULL) {
            return planningHabit.title
        }
        habitDao.recordCompletionAndVote(
            log = HabitLogEntity(
                habitId = planningHabit.id,
                dateEpochDay = dateEpochDay,
                status = HabitLogStatus.FULL,
                votesEarned = 1,
                note = existing?.note.orEmpty().ifBlank { "Günlük plan oluşturuldu" }
            ),
            identityId = planningHabit.identityId
        )
        onHabitsChanged()
        return planningHabit.title
    }

    // --- Personal Notes ---
    fun observeAllNotes(): Flow<List<PersonalNoteEntity>> =
        planAndReviewDao.observeAllNotes()

    suspend fun savePersonalNote(
        id: Long = 0L,
        title: String,
        content: String,
        category: String,
        isPinned: Boolean,
        createdAt: Long = System.currentTimeMillis()
    ): Long {
        val cleanTitle = title.trim().ifBlank {
            content.trim().lineSequence().firstOrNull()?.take(42).orEmpty().ifBlank { "Başlıksız Not" }
        }
        val cleanContent = content.trim()
        val now = System.currentTimeMillis()
        return planAndReviewDao.upsertNote(
            PersonalNoteEntity(
                id = id,
                title = cleanTitle,
                content = cleanContent,
                category = category.ifBlank { "Genel" },
                isPinned = isPinned,
                updatedAt = now,
                createdAt = if (id == 0L) now else createdAt
            )
        )
    }

    suspend fun toggleNotePinned(note: PersonalNoteEntity) {
        planAndReviewDao.setNotePinned(
            noteId = note.id,
            pinned = !note.isPinned,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deletePersonalNote(noteId: Long) {
        planAndReviewDao.deleteNote(noteId)
    }

    suspend fun getAllNotesOnce(): List<PersonalNoteEntity> =
        planAndReviewDao.getAllNotesOnce()

    suspend fun importNotesExcelFromUri(
        context: android.content.Context,
        uri: android.net.Uri
    ): Result<com.example.domain.export.NotesExcelImportResult> =
        com.example.domain.export.NotesExcelManager.importNotesFromUri(
            context = context,
            uri = uri,
            planDao = planAndReviewDao
        )

    // --- Weekly Review ---
    suspend fun saveWeeklyReview(
        weekStartEpochDay: Long,
        focusSentence: String,
        winNote: String,
        obstacleNote: String
    ) {
        planAndReviewDao.upsertWeeklyReview(
            WeeklyReviewEntity(
                weekStartEpochDay = weekStartEpochDay,
                focusSentence = focusSentence.trim(),
                winNote = winNote.trim(),
                obstacleNote = obstacleNote.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    // --- Smoking Savings Preferences ---
    suspend fun updateSmokingConfig(
        packPriceTl: Double,
        cigarettesPerPack: Int,
        baselinePerDay: Int
    ) {
        preferencesStore.setSmokingSavingsConfig(
            packPriceTl = packPriceTl,
            cigarettesPerPack = cigarettesPerPack,
            baselinePerDay = baselinePerDay
        )
    }

    // --- 21-Day Monk Mode, Daily Time Blocks & Cookie Jar (Personal Handbook Protocols) ---
    fun observeUserPreferences(): Flow<UserPreferences> = preferencesStore.preferencesFlow

    suspend fun startMonkModeToday() {
        preferencesStore.setMonkModeStartEpochDay(LocalDayHelper.todayEpochDay())
    }

    suspend fun resetMonkMode() {
        preferencesStore.setMonkModeStartEpochDay(0L)
    }

    suspend fun toggleDailyBlock(blockBitIndex: Int) {
        preferencesStore.toggleDailyBlock(
            todayEpochDay = LocalDayHelper.todayEpochDay(),
            blockBitIndex = blockBitIndex
        )
    }

    // --- Goals (Hedefler) ---
    fun observeActiveHabitsForGoals(): Flow<List<HabitEntity>> = habitDao.observeActiveHabits()

    fun observeGoalProgressItems(): Flow<List<GoalProgressItem>> = combine(
        planAndReviewDao.observeAllGoals(),
        habitDao.observeActiveHabits(),
        habitDao.observeAllLogs()
    ) { goals, habits, logs ->
        val habitById = habits.associateBy { it.id }
        val today = LocalDayHelper.todayEpochDay()
        goals.map { goal ->
            GoalProgressEngine.evaluate(
                goal = goal,
                linkedHabit = goal.linkedHabitId?.let { habitById[it] },
                habitLogs = logs,
                todayEpochDay = today
            )
        }
    }

    suspend fun saveGoal(
        existing: GoalEntity?,
        title: String,
        motivationNote: String,
        timeframe: GoalTimeframe,
        metricMode: GoalMetricMode,
        linkedHabitId: Long?,
        targetValue: Double,
        unit: String,
        startEpochDay: Long,
        endEpochDay: Long
    ): Long {
        val now = System.currentTimeMillis()
        val cleanTarget = if (metricMode == GoalMetricMode.REDUCE_AVG_UNDER) {
            targetValue.coerceAtLeast(0.0)
        } else {
            targetValue.coerceAtLeast(1.0)
        }
        val cleanEnd = endEpochDay.coerceAtLeast(startEpochDay)
        return planAndReviewDao.upsertGoal(
            GoalEntity(
                id = existing?.id ?: 0L,
                title = title.trim(),
                motivationNote = motivationNote.trim(),
                timeframe = timeframe,
                metricMode = metricMode,
                linkedHabitId = if (metricMode == GoalMetricMode.MANUAL_PROGRESS) null else linkedHabitId,
                targetValue = cleanTarget,
                currentManualValue = existing?.currentManualValue ?: 0.0,
                unit = unit.trim(),
                startEpochDay = startEpochDay,
                endEpochDay = cleanEnd,
                isCompleted = existing?.isCompleted ?: false,
                completedAt = existing?.completedAt,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
    }

    suspend fun updateManualGoalProgress(goal: GoalEntity, newValue: Double) {
        val now = System.currentTimeMillis()
        val clamped = newValue.coerceAtLeast(0.0)
        val reached = goal.targetValue > 0.0 && clamped >= goal.targetValue
        planAndReviewDao.updateGoalManualProgress(
            goalId = goal.id,
            value = clamped,
            isCompleted = reached,
            completedAt = if (reached) (goal.completedAt ?: now) else null,
            updatedAt = now
        )
    }

    suspend fun toggleGoalCompleted(goal: GoalEntity) {
        val now = System.currentTimeMillis()
        val nextCompleted = !goal.isCompleted
        planAndReviewDao.setGoalCompleted(
            goalId = goal.id,
            completed = nextCompleted,
            completedAt = if (nextCompleted) now else null,
            updatedAt = now
        )
    }

    suspend fun deleteGoal(goalId: Long) {
        planAndReviewDao.deleteGoal(goalId)
    }

    fun observeCookieJarEntries(): Flow<List<CookieJarEntryEntity>> =
        planAndReviewDao.observeCookieJarEntries()

    suspend fun addCookieJarEntry(title: String, detail: String): Long {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return -1L
        return planAndReviewDao.insertCookieJarEntry(
            CookieJarEntryEntity(
                title = cleanTitle,
                detail = detail.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCookieJarEntry(id: Long) {
        planAndReviewDao.deleteCookieJarEntry(id)
    }

    // --- On-Device Analytics: Weekly Report + Correlation Engine + Smoking Savings ---
    fun observeInsightsSummary(): Flow<InsightsSummaryData> {
        val coreFlow = combine(
            habitDao.observeActiveHabits(),
            habitDao.observeAllLogs(),
            planAndReviewDao.observeAllWeeklyReviews(),
            preferencesStore.preferencesFlow
        ) { habits, logs, reviews, prefs ->
            CoreAnalyticsBundle(habits, logs, reviews, prefs)
        }

        return combine(
            coreFlow,
            awarenessDao.observeAllEntries(),
            awarenessDao.observeAllEntryEmotions()
        ) { core, awarenessEntries, entryEmotions ->
            val today = LocalDayHelper.todayEpochDay()
            val todayDow = LocalDayHelper.dayOfWeekIndexFromEpochDay(today)
            val currentWeekStart = today - todayDow.toLong()

            val logsByHabit = core.logs.groupBy { it.habitId }
            val weeklyReport = buildWeeklyReport(
                habits = core.habits,
                logsByHabit = logsByHabit,
                today = today,
                currentWeekStart = currentWeekStart
            )

            val smokingSavings = buildSmokingSavings(
                habits = core.habits,
                logsByHabit = logsByHabit,
                prefs = core.prefs,
                today = today
            )

            val correlations = buildCorrelationInsights(
                habits = core.habits,
                logsByHabit = logsByHabit,
                awarenessEntries = awarenessEntries,
                entryEmotions = entryEmotions,
                today = today
            )

            val currentReview = core.reviews.firstOrNull { it.weekStartEpochDay == currentWeekStart }
            val pastReviews = core.reviews.filter { it.weekStartEpochDay != currentWeekStart }.take(8)

            InsightsSummaryData(
                weeklyReport = weeklyReport,
                currentWeekReview = currentReview,
                pastReviews = pastReviews,
                correlations = correlations,
                smokingSavings = smokingSavings
            )
        }
    }

    /**
     * Tek bir aliskanlik detayi icin (ornegin Sigara detayi) canli tasarruf ozeti.
     */
    fun observeSmokingSavingsForHabit(habitId: Long): Flow<SmokingSavingsSummary?> {
        return combine(
            habitDao.observeHabitById(habitId),
            habitDao.observeLogsForHabit(habitId),
            preferencesStore.preferencesFlow
        ) { habit, logs, prefs ->
            if (habit == null || !isSmokingHabit(habit)) return@combine null
            buildSmokingSavingsForSingle(habit, logs, prefs, LocalDayHelper.todayEpochDay())
        }
    }

    private data class CoreAnalyticsBundle(
        val habits: List<HabitEntity>,
        val logs: List<HabitLogEntity>,
        val reviews: List<WeeklyReviewEntity>,
        val prefs: UserPreferences
    )

    private fun isSuccessStatus(status: HabitLogStatus?): Boolean {
        return status == HabitLogStatus.FULL ||
            status == HabitLogStatus.TWO_MINUTE ||
            status == HabitLogStatus.AVOIDED
    }

    private fun buildWeeklyReport(
        habits: List<HabitEntity>,
        logsByHabit: Map<Long, List<HabitLogEntity>>,
        today: Long,
        currentWeekStart: Long
    ): WeeklyReportData {
        val windowStart = today - 6L
        val rangeLabel = "${LocalDayHelper.formatEpochDayShort(windowStart)} – ${LocalDayHelper.formatEpochDayShort(today)}"

        var totalVotes = 0
        var totalCompletedWeight = 0.0
        var totalTargetWeight = 0.0

        val scoredItems = habits.map { habit ->
            val weekLogs = logsByHabit[habit.id].orEmpty().filter { it.dateEpochDay in windowStart..today }
            val doneDays = weekLogs.count { isSuccessStatus(it.status) }
            totalVotes += weekLogs.sumOf { it.votesEarned }
            val targetDays = habit.frequencyPerWeek.coerceIn(1, 7)
            val pct = ((doneDays.toDouble() / targetDays.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
            totalCompletedWeight += minOf(doneDays, targetDays).toDouble()
            totalTargetWeight += targetDays.toDouble()

            val numericVals = weekLogs.mapNotNull { it.measuredValue }
            val avgNum = numericVals.takeIf { it.isNotEmpty() }?.average()

            HabitWeeklyScoreItem(
                habitId = habit.id,
                title = habit.title,
                completedDays = doneDays,
                targetDays = targetDays,
                percent = pct,
                averageNumeric = avgNum,
                unit = habit.targetUnit,
                isBad = habit.type == HabitType.BAD
            )
        }

        val overallPercent = if (totalTargetWeight > 0.0) {
            ((totalCompletedWeight / totalTargetWeight) * 100.0).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        val topStrongest = scoredItems
            .sortedWith(compareByDescending<HabitWeeklyScoreItem> { it.percent }.thenByDescending { it.completedDays })
            .take(3)

        val needsAttention = scoredItems
            .filter { it.percent < 85 }
            .minByOrNull { it.percent }

        val numericHighlights = scoredItems.filter { it.averageNumeric != null }

        return WeeklyReportData(
            weekStartEpochDay = currentWeekStart,
            weekRangeLabel = rangeLabel,
            overallCompletionPercent = overallPercent,
            totalVotesEarned = totalVotes,
            activeHabitCount = habits.size,
            topStrongest = topStrongest,
            needsAttention = needsAttention,
            numericHighlights = numericHighlights
        )
    }

    private fun buildSmokingSavings(
        habits: List<HabitEntity>,
        logsByHabit: Map<Long, List<HabitLogEntity>>,
        prefs: UserPreferences,
        today: Long
    ): SmokingSavingsSummary? {
        val smokingHabit = habits.firstOrNull { isSmokingHabit(it) } ?: return null
        val logs = logsByHabit[smokingHabit.id].orEmpty()
        return buildSmokingSavingsForSingle(smokingHabit, logs, prefs, today)
    }

    private fun buildSmokingSavingsForSingle(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        prefs: UserPreferences,
        today: Long
    ): SmokingSavingsSummary {
        val baseline = prefs.smokingBaselinePerDay.coerceAtLeast(1)
        val pricePerCig = prefs.cigarettePackPriceTl / prefs.cigarettesPerPack.coerceAtLeast(1).toDouble()

        val numericLogs = logs.filter { it.measuredValue != null }
        val overallAvg = if (numericLogs.isNotEmpty()) {
            numericLogs.mapNotNull { it.measuredValue }.average()
        } else {
            baseline.toDouble()
        }

        val recent7 = numericLogs.filter { it.dateEpochDay >= today - 6L }.mapNotNull { it.measuredValue }
        val recent7Avg = recent7.takeIf { it.isNotEmpty() }?.average()
        val todayCount = logs.firstOrNull { it.dateEpochDay == today }?.measuredValue

        val avoidedDouble = numericLogs.sumOf { log ->
            val smoked = log.measuredValue ?: baseline.toDouble()
            (baseline.toDouble() - smoked).coerceAtLeast(0.0)
        }
        val totalAvoided = avoidedDouble.roundToInt()
        val totalSavedTl = avoidedDouble * pricePerCig

        val activeAvg = recent7Avg ?: overallAvg
        val dailyReduction = (baseline.toDouble() - activeAvg).coerceAtLeast(0.0)
        val projectedMonthlyTl = dailyReduction * 30.0 * pricePerCig
        val projectedYearlyTl = dailyReduction * 365.0 * pricePerCig

        val target = habit.targetValue
        val daysUnderTarget = if (target != null) {
            numericLogs.count { (it.measuredValue ?: Double.MAX_VALUE) <= target }
        } else {
            numericLogs.count { (it.measuredValue ?: Double.MAX_VALUE) < baseline.toDouble() }
        }

        val milestones = listOf(
            HealthMilestone(
                label = "İlk 20 Sigara (1 Paket) Azaltıldı",
                description = "Akciğerlere giren karbonmonoksit yükünde ilk net düşüş.",
                achieved = totalAvoided >= 20
            ),
            HealthMilestone(
                label = "100 Sigara (5 Paket) Azaltıldı",
                description = "Tat ve koku alma duyularında belirgin canlanma eşiği.",
                achieved = totalAvoided >= 100
            ),
            HealthMilestone(
                label = "300 Sigara (15 Paket) Azaltıldı",
                description = "Solunum kapasitesi ve egzersiz dayanıklılığında artış.",
                achieved = totalAvoided >= 300
            ),
            HealthMilestone(
                label = "10+ Hedef Altı Gün",
                description = "Yeni kimlik ritminin beyinde kalıcı yola dönüşme göstergesi.",
                achieved = daysUnderTarget >= 10
            )
        )

        return SmokingSavingsSummary(
            habitId = habit.id,
            habitTitle = habit.title,
            loggedDaysCount = numericLogs.size,
            baselinePerDay = baseline,
            packPriceTl = prefs.cigarettePackPriceTl,
            cigarettesPerPack = prefs.cigarettesPerPack,
            recent7DayAverage = recent7Avg,
            overallAverage = overallAvg,
            todayCount = todayCount,
            totalCigarettesAvoided = totalAvoided,
            totalMoneySavedTl = totalSavedTl,
            projectedMonthlySavingsTl = projectedMonthlyTl,
            projectedYearlySavingsTl = projectedYearlyTl,
            targetPerDay = target,
            daysUnderTarget = daysUnderTarget,
            milestones = milestones
        )
    }

    private fun buildCorrelationInsights(
        habits: List<HabitEntity>,
        logsByHabit: Map<Long, List<HabitLogEntity>>,
        awarenessEntries: List<com.example.data.local.entity.AwarenessEntryEntity>,
        entryEmotions: List<com.example.data.local.dao.EmotionWithIntensityRow>,
        today: Long
    ): List<CorrelationInsight> {
        if (habits.size < 2) return emptyList()

        val lookbackStart = today - 89L
        val allDays = (lookbackStart..today).toList()

        val doneMapByHabit: Map<Long, Set<Long>> = habits.associate { habit ->
            val set = logsByHabit[habit.id].orEmpty()
                .filter { it.dateEpochDay in lookbackStart..today && isSuccessStatus(it.status) }
                .map { it.dateEpochDay }
                .toSet()
            habit.id to set
        }

        val candidates = mutableListOf<CorrelationInsight>()

        // 1. Ayni gun ve Ertesi gun (ozellikle Uyku -> ertesi gun) korelasyonlari
        for (source in habits) {
            val sourceDone = doneMapByHabit[source.id].orEmpty()
            if (sourceDone.size < 5) continue
            val isSleepHabit = source.title.lowercase(Locale("tr", "TR")).let {
                it.contains("uyku") || it.contains("uyu")
            }

            for (target in habits) {
                if (source.id == target.id) continue
                val targetDone = doneMapByHabit[target.id].orEmpty()
                if (targetDone.size < 5) continue

                val dayOffset = if (isSleepHabit) 1L else 0L
                val withDays = mutableListOf<Boolean>()
                val withoutDays = mutableListOf<Boolean>()

                for (day in allDays) {
                    val evalDay = day + dayOffset
                    if (evalDay > today) continue
                    val targetOk = evalDay in targetDone
                    if (day in sourceDone) {
                        withDays.add(targetOk)
                    } else {
                        withoutDays.add(targetOk)
                    }
                }

                if (withDays.size < 5 || withoutDays.size < 5) continue

                val withPct = ((withDays.count { it }.toDouble() / withDays.size) * 100.0).roundToInt()
                val withoutPct = ((withoutDays.count { it }.toDouble() / withoutDays.size) * 100.0).roundToInt()
                val delta = withPct - withoutPct

                if (abs(delta) >= 14) {
                    val kind = when {
                        isSleepHabit && delta > 0 -> CorrelationKind.NEXT_DAY
                        delta > 0 -> CorrelationKind.SYNERGY
                        else -> CorrelationKind.TRIGGER
                    }
                    val detailText = when {
                        isSleepHabit && delta > 0 ->
                            "\"${source.title}\" tamamlandığında ertesi gün \"${target.title}\" oranı %$withPct (aksadığında %$withoutPct)."
                        delta > 0 ->
                            "\"${source.title}\" yapılan günlerde \"${target.title}\" tamamlama oranın %$withPct'e çıkıyor (yapılmadığında %$withoutPct)."
                        else ->
                            "\"${source.title}\" gerçekleştiğinde \"${target.title}\" oranın %$withPct'e düşüyor (diğer günlerde %$withoutPct)."
                    }
                    candidates.add(
                        CorrelationInsight(
                            id = "${source.id}_${target.id}_$dayOffset",
                            title = if (isSleepHabit) "${source.title} → Ertesi Gün ${target.title}" else "${source.title} ↔ ${target.title}",
                            detail = detailText,
                            withConditionPercent = withPct,
                            withoutConditionPercent = withoutPct,
                            deltaPercent = delta,
                            sampleDays = withDays.size + withoutDays.size,
                            kind = kind
                        )
                    )
                }
            }
        }

        // 2. Sigara adedi vs Spor / Uyku / Farkindalik iliskisi
        val smokingHabit = habits.firstOrNull { isSmokingHabit(it) }
        if (smokingHabit != null) {
            val smokeByDay = logsByHabit[smokingHabit.id].orEmpty()
                .filter { it.measuredValue != null && it.dateEpochDay in lookbackStart..today }
                .associate { it.dateEpochDay to (it.measuredValue ?: 0.0) }

            if (smokeByDay.size >= 8) {
                for (driver in habits) {
                    if (driver.id == smokingHabit.id) continue
                    val driverDone = doneMapByHabit[driver.id].orEmpty()
                    val onDone = smokeByDay.filterKeys { it in driverDone }.values
                    val onMiss = smokeByDay.filterKeys { it !in driverDone }.values
                    if (onDone.size >= 4 && onMiss.size >= 4) {
                        val avgOnDone = onDone.average()
                        val avgOnMiss = onMiss.average()
                        val diff = avgOnMiss - avgOnDone
                        if (abs(diff) >= 1.5) {
                            val pctDiff = ((diff / avgOnMiss.coerceAtLeast(1.0)) * 100.0).roundToInt()
                            val helpful = diff > 0
                            candidates.add(
                                CorrelationInsight(
                                    id = "smoke_${driver.id}",
                                    title = "${driver.title} & Sigara Ortalaması",
                                    detail = if (helpful) {
                                        "\"${driver.title}\" yaptığın günlerde ortalama ${LocalDayHelper.formatDecimalCompact(avgOnDone)} adet, yapmadığın günlerde ${LocalDayHelper.formatDecimalCompact(avgOnMiss)} adet içmişsin."
                                    } else {
                                        "\"${driver.title}\" günlerinde sigara ortalaman ${LocalDayHelper.formatDecimalCompact(avgOnDone)} adet (diğer günlerde ${LocalDayHelper.formatDecimalCompact(avgOnMiss)} adet)."
                                    },
                                    withConditionPercent = (100 - ((avgOnDone / (avgOnDone + avgOnMiss).coerceAtLeast(1.0)) * 100)).roundToInt().coerceIn(5, 95),
                                    withoutConditionPercent = (100 - ((avgOnMiss / (avgOnDone + avgOnMiss).coerceAtLeast(1.0)) * 100)).roundToInt().coerceIn(5, 95),
                                    deltaPercent = pctDiff,
                                    sampleDays = smokeByDay.size,
                                    kind = if (helpful) CorrelationKind.SYNERGY else CorrelationKind.TRIGGER
                                )
                            )
                        }
                    }
                }
            }
        }

        // 3. Farkindalik kayitlarindan en sik tetikleyici duygu
        if (awarenessEntries.size >= 3 && entryEmotions.isNotEmpty()) {
            val topEmotion = entryEmotions
                .groupBy { it.emotionName }
                .maxByOrNull { it.value.size }
            if (topEmotion != null && topEmotion.value.size >= 2) {
                val avgIntensity = topEmotion.value.map { it.intensity }.average()
                val pct = ((topEmotion.value.size.toDouble() / awarenessEntries.size) * 100.0).roundToInt().coerceIn(1, 100)
                candidates.add(
                    CorrelationInsight(
                        id = "awareness_top_emotion",
                        title = "En Sık Tetikleyici Duygu: ${topEmotion.key}",
                        detail = "Farkındalık kayıtlarının %$pct'inde \"${topEmotion.key}\" (ort. yoğunluk ${LocalDayHelper.formatDecimalCompact(avgIntensity)}/5) gözlemlendi.",
                        withConditionPercent = pct,
                        withoutConditionPercent = (100 - pct).coerceAtLeast(0),
                        deltaPercent = pct,
                        sampleDays = awarenessEntries.size,
                        kind = CorrelationKind.TRIGGER
                    )
                )
            }
        }

        // En anlamli ve birbirini tekrar etmeyen ilk 6 korelasyonu dondur
        val seenPairs = mutableSetOf<String>()
        return candidates
            .sortedByDescending { abs(it.deltaPercent) }
            .filter { item ->
                val key = item.id.split("_").sorted().joinToString("-")
                seenPairs.add(key)
            }
            .take(6)
    }

    companion object {
        fun isSmokingHabit(habit: HabitEntity): Boolean {
            val t = habit.title.lowercase(Locale("tr", "TR"))
            return t.contains("sigara") || t.contains("nikotin") || t.contains("tütün")
        }
    }
}
