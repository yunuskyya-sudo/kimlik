package com.example.data.repository

import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.ReminderMode
import com.example.data.local.ScorecardRating
import com.example.data.local.dao.HabitDao
import com.example.data.local.dao.ReminderDao
import com.example.data.local.entity.ContractEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.HabitStackEntity
import com.example.data.local.entity.HabitStageEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.data.local.entity.ScorecardItemEntity
import com.example.domain.model.ChainCellState
import com.example.domain.model.ChainDayCell
import com.example.domain.model.CreateHabitDraft
import com.example.domain.model.GoldilocksSuggestion
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.HabitDetailData
import com.example.domain.model.HabitEditDraft
import com.example.domain.model.HabitMasteryEngine
import com.example.domain.model.LocalDayHelper
import com.example.domain.model.NumericLogPoint
import com.example.domain.model.ScorePoint
import com.example.domain.model.WeekdayStat
import com.example.domain.model.WeeklyBarStat
import com.example.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.math.pow
import kotlin.math.roundToInt

class HabitRepositoryImpl(
    private val habitDao: HabitDao,
    private val reminderDao: ReminderDao,
    private val onRescheduleRequested: () -> Unit,
    private val onHabitsChanged: () -> Unit = {},
    private val onHabitLogged: (Long) -> Unit = {}
) : HabitRepository {

    override fun observeIdentities(): Flow<List<IdentityEntity>> = habitDao.observeIdentities()

    override fun observeTotalVotes(): Flow<Int> = habitDao.observeTotalVotes()

    override fun observeScorecardItems(): Flow<List<ScorecardItemEntity>> =
        habitDao.observeScorecardItems()

    override fun observeAllHabitLogsForExport(): Flow<List<com.example.domain.model.HabitLogExportRow>> {
        return combine(
            habitDao.observeAllLogs(),
            habitDao.observeActiveHabits(),
            habitDao.observeIdentities()
        ) { logs, habits, identities ->
            val habitMap = habits.associateBy { it.id }
            val identityMap = identities.associateBy { it.id }
            logs.mapNotNull { log ->
                val habit = habitMap[log.habitId] ?: return@mapNotNull null
                com.example.domain.model.HabitLogExportRow(
                    dateEpochDay = log.dateEpochDay,
                    completedAt = log.completedAt,
                    habitTitle = habit.title,
                    habitType = habit.type,
                    identityTitle = habit.identityId?.let { identityMap[it]?.title }.orEmpty(),
                    status = log.status,
                    votesEarned = log.votesEarned,
                    twoMinuteVersion = habit.twoMinuteVersion
                )
            }
        }
    }

    override fun observeDashboardHabits(): Flow<List<HabitDashboardItem>> {
        val logsAndSchedulesFlow = combine(
            habitDao.observeAllLogs(),
            reminderDao.observeHabitSchedules()
        ) { logs, schedules -> logs to schedules }

        return combine(
            habitDao.observeActiveHabits(),
            habitDao.observeIdentities(),
            habitDao.observeAllStacks(),
            habitDao.observeAllStages(),
            logsAndSchedulesFlow
        ) { habits, identities, stacks, stages, (logs, schedules) ->
            val today = LocalDayHelper.todayEpochDay()
            val identityMap = identities.associateBy { it.id }
            val stackMap = stacks.associateBy { it.newHabitId }
            val stageMap = stages.groupBy { it.habitId }
            val logsByHabit = logs.groupBy { it.habitId }
            val scheduleByHabit = schedules.mapNotNull { s -> s.habitId?.let { it to s } }.toMap()

            habits.map { habit ->
                val habitLogs = logsByHabit[habit.id].orEmpty()
                val logByDay = habitLogs.associateBy { it.dateEpochDay }
                val todayLog = logByDay[today]
                val habitSchedule = scheduleByHabit[habit.id]
                val parsedReminderMinutes = habitSchedule?.let { parseScheduleMinutes(it) }.orEmpty()

                val isCompletedOn = { day: Long ->
                    HabitMasteryEngine.isDoneOnDay(habit, logByDay[day])
                }

                // Asla Iki Kez Atlama (Never Miss Twice) kalkan mantigi:
                val yesterdayDone = isCompletedOn(today - 1)
                val twoDaysAgoDone = isCompletedOn(today - 2)
                val isInRecoveryMode = todayLog == null && !yesterdayDone && twoDaysAgoDone

                // Tum gecmis uzerinden Aliskanlik Ustalik Kademesi, Birikim, Seri ve Erime/Onarim
                val mastery = HabitMasteryEngine.evaluateHistory(
                    habit = habit,
                    logs = habitLogs,
                    todayEpochDay = today
                )

                // Goldilocks Alani kontrolu:
                val last5Full = (0L..4L).count { logByDay[today - it]?.status == HabitLogStatus.FULL }
                val last4Missed = (1L..4L).count { !isCompletedOn(today - it) }
                val goldilocks = when {
                    habit.type == HabitType.GOOD && last5Full >= 5 && habit.currentStageIndex < 3 ->
                        GoldilocksSuggestion.LEVEL_UP_4_PERCENT
                    habit.type == HabitType.GOOD && last4Missed >= 3 && habit.currentStageIndex > 1 && habitLogs.isNotEmpty() ->
                        GoldilocksSuggestion.STEP_DOWN_TWO_MIN
                    else -> GoldilocksSuggestion.NONE
                }

                // 28 gunluk GitHub tarzi zincir hucreleri
                val chainCells = (27 downTo 0).map { offset ->
                    val day = today - offset
                    val log = logByDay[day]
                    val state = when (log?.status) {
                        HabitLogStatus.FULL -> ChainCellState.COMPLETED_FULL
                        HabitLogStatus.TWO_MINUTE -> ChainCellState.COMPLETED_TWO_MIN
                        HabitLogStatus.AVOIDED -> ChainCellState.AVOIDED
                        HabitLogStatus.SKIPPED -> ChainCellState.SKIPPED
                        else -> {
                            val prevDone = isCompletedOn(day - 1)
                            val nextDone = day < today && isCompletedOn(day + 1)
                            if (prevDone && (nextDone || day == today - 1)) {
                                ChainCellState.RECOVERY_PROTECTED
                            } else {
                                ChainCellState.EMPTY
                            }
                        }
                    }
                    ChainDayCell(epochDay = day, state = state, isToday = day == today)
                }

                val avoidanceCount = habitLogs.count { HabitMasteryEngine.isDoneOnDay(habit, it) && habit.type == HabitType.BAD }

                HabitDashboardItem(
                    habit = habit,
                    identity = habit.identityId?.let { identityMap[it] },
                    stack = stackMap[habit.id],
                    stages = stageMap[habit.id].orEmpty().sortedBy { it.stageOrder },
                    todayStatus = todayLog?.status,
                    todayMeasuredValue = todayLog?.measuredValue,
                    todayNote = todayLog?.note.orEmpty(),
                    activeStreakDays = mastery.activeStreakDays,
                    isInRecoveryMode = isInRecoveryMode,
                    goldilocksSuggestion = goldilocks,
                    chainCells = chainCells,
                    totalAvoidanceDays = avoidanceCount,
                    allLogs = habitLogs,
                    mastery = mastery,
                    reminderEnabled = habitSchedule?.isEnabled == true && parsedReminderMinutes.isNotEmpty(),
                    reminderMinutes = parsedReminderMinutes,
                    reminderActiveDaysMask = habitSchedule?.activeDaysMask ?: habit.activeDaysMask
                )
            }
        }
    }

    override fun observeHabitDetail(habitId: Long): Flow<HabitDetailData?> {
        val metaFlow = combine(
            habitDao.observeHabitById(habitId),
            habitDao.observeIdentities(),
            habitDao.observeStackForHabit(habitId),
            habitDao.observeStagesForHabit(habitId),
            habitDao.observeContractForHabit(habitId)
        ) { habit, identities, stack, stages, contract ->
            DetailMetaBundle(
                habit = habit,
                identity = habit?.identityId?.let { id -> identities.firstOrNull { it.id == id } },
                stack = stack,
                stages = stages.sortedBy { it.stageOrder },
                contract = contract
            )
        }

        return combine(
            metaFlow,
            habitDao.observeLogsForHabit(habitId),
            reminderDao.observeHabitSchedules()
        ) { meta, logs, allHabitSchedules ->
            val habit = meta.habit ?: return@combine null
            val habitSchedule = allHabitSchedules.firstOrNull { it.habitId == habitId }
            val today = LocalDayHelper.todayEpochDay()
            val logByDay = logs.associateBy { it.dateEpochDay }
            val todayLog = logByDay[today]

            fun isDone(day: Long): Boolean {
                val st = logByDay[day]?.status
                return st == HabitLogStatus.FULL || st == HabitLogStatus.TWO_MINUTE || st == HabitLogStatus.AVOIDED
            }

            val earliestLogDay = logs.minOfOrNull { it.dateEpochDay } ?: (today - 29L)
            val startDay = minOf(earliestLogDay, today - 29L)
            val totalSpanDays = (today - startDay + 1L).coerceAtLeast(1L)

            // 1. Loop-uyumlu ustel Aliskanlik Gucu (0..100%) zaman serisi
            val freq = habit.frequencyPerWeek.coerceIn(1, 7) / 7.0
            val multiplier = 0.5.pow(1.0 / (13.0 * freq))
            var runningScore = 0.0
            val scoreHistory = ArrayList<ScorePoint>(totalSpanDays.toInt().coerceAtMost(400))
            val isBad = habit.type == HabitType.BAD
            val targetVal = habit.targetValue?.takeIf { it > 0.0 }

            for (day in startDay..today) {
                val log = logByDay[day]
                val dayCredit = when {
                    log == null || log.status == HabitLogStatus.SKIPPED -> 0.0
                    targetVal != null && log.measuredValue != null -> {
                        if (isBad) {
                            if (log.measuredValue <= targetVal) 1.0
                            else (targetVal / log.measuredValue).coerceIn(0.0, 0.75)
                        } else {
                            (log.measuredValue / targetVal).coerceIn(0.0, 1.0)
                        }
                    }
                    log.status == HabitLogStatus.FULL || log.status == HabitLogStatus.AVOIDED -> 1.0
                    log.status == HabitLogStatus.TWO_MINUTE -> 0.65
                    else -> 0.0
                }
                runningScore = runningScore * multiplier + dayCredit * (1.0 - multiplier)
                scoreHistory.add(ScorePoint(epochDay = day, scorePercent = (runningScore * 100.0).toFloat()))
            }

            val currentStrengthPercent = scoreHistory.lastOrNull()?.scorePercent?.roundToInt()?.coerceIn(0, 100) ?: 0

            // 2. Mevcut seri (Asla Iki Kez Atlama korumali) ve en uzun seri
            val yesterdayDone = isDone(today - 1)
            val twoDaysAgoDone = isDone(today - 2)
            val isInRecoveryMode = todayLog == null && !yesterdayDone && twoDaysAgoDone

            var currentStreak = 0
            var misses = 0
            var cursor = if (isDone(today)) today else today - 1
            while (cursor >= startDay - 1) {
                if (isDone(cursor)) {
                    currentStreak++
                    misses = 0
                } else {
                    misses++
                    if (misses >= 2 || (currentStreak == 0 && !isInRecoveryMode)) break
                }
                cursor--
            }

            var longestStreak = 0
            var tempStreak = 0
            for (day in startDay..today) {
                if (isDone(day)) {
                    tempStreak++
                    if (tempStreak > longestStreak) longestStreak = tempStreak
                } else {
                    tempStreak = 0
                }
            }
            if (currentStreak > longestStreak) longestStreak = currentStreak

            // 3. Genel KPI metrikleri
            val totalCompletions = logs.count {
                it.status == HabitLogStatus.FULL || it.status == HabitLogStatus.TWO_MINUTE || it.status == HabitLogStatus.AVOIDED
            }
            val totalVotes = logs.sumOf { it.votesEarned }
            val last30Done = (0L..29L).count { isDone(today - it) }
            val expected30 = ((habit.frequencyPerWeek.coerceIn(1, 7) / 7.0) * 30.0).coerceAtLeast(1.0)
            val last30Percent = ((last30Done / expected30) * 100.0).roundToInt().coerceIn(0, 100)

            // 4. Haftanin gunlerine gore performans (Pzt..Paz)
            val dayNames = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
            val dayDoneCounts = IntArray(7)
            val dayTotalCounts = IntArray(7)
            val weekdayLookbackStart = maxOf(startDay, today - 89L)
            for (day in weekdayLookbackStart..today) {
                val dow = LocalDayHelper.dayOfWeekIndexFromEpochDay(day)
                dayTotalCounts[dow]++
                if (isDone(day)) dayDoneCounts[dow]++
            }
            val weekdayStats = (0..6).map { idx ->
                val opp = dayTotalCounts[idx].coerceAtLeast(1)
                val pct = ((dayDoneCounts[idx].toDouble() / opp) * 100.0).roundToInt().coerceIn(0, 100)
                WeekdayStat(
                    dayIndex = idx,
                    shortLabel = dayNames[idx],
                    completedCount = dayDoneCounts[idx],
                    totalOpportunities = dayTotalCounts[idx],
                    successPercent = pct
                )
            }
            val hasAnyDone = weekdayStats.any { it.completedCount > 0 }
            val strongestWeekday = if (hasAnyDone) weekdayStats.maxByOrNull { it.successPercent } else null
            val weakestWeekday = if (hasAnyDone) weekdayStats.minByOrNull { it.successPercent } else null

            // 5. Son 12 haftalik momentum cubuklari
            val todayDow = LocalDayHelper.dayOfWeekIndexFromEpochDay(today)
            val currentWeekMonday = today - todayDow.toLong()
            val weeklyMomentum = (11 downTo 0).map { weeksAgo ->
                val weekStart = currentWeekMonday - (weeksAgo * 7L)
                val weekEnd = minOf(weekStart + 6L, today)
                var done = 0
                for (d in weekStart..weekEnd) {
                    if (isDone(d)) done++
                }
                WeeklyBarStat(
                    weekStartEpochDay = weekStart,
                    label = LocalDayHelper.formatEpochDayShort(weekStart),
                    completedDays = done,
                    targetDays = habit.frequencyPerWeek.coerceIn(1, 7)
                )
            }

            // 6. Sayisal olcum gecmisi (Sigara adedi, Kitap suresi, Dis fircalama vb.)
            val numericLogs = logs
                .filter { it.measuredValue != null }
                .sortedBy { it.dateEpochDay }
            val numericHistory = numericLogs.map { log ->
                val v = log.measuredValue ?: 0.0
                val meets = when {
                    targetVal == null -> v > 0.0
                    isBad -> v <= targetVal
                    else -> v >= targetVal
                }
                NumericLogPoint(epochDay = log.dateEpochDay, value = v, meetsTarget = meets)
            }
            val numericAverage = numericHistory.takeLast(30)
                .takeIf { it.isNotEmpty() }
                ?.map { it.value }
                ?.average()
            val numericBest = numericHistory.takeIf { it.isNotEmpty() }?.let { list ->
                if (isBad) list.minOf { it.value } else list.maxOf { it.value }
            }

            // 7. 91 gunluk (13 hafta) isi haritasi
            val heatmap91 = (90 downTo 0).map { offset ->
                val day = today - offset
                val log = logByDay[day]
                val state = when (log?.status) {
                    HabitLogStatus.FULL -> ChainCellState.COMPLETED_FULL
                    HabitLogStatus.TWO_MINUTE -> ChainCellState.COMPLETED_TWO_MIN
                    HabitLogStatus.AVOIDED -> ChainCellState.AVOIDED
                    HabitLogStatus.SKIPPED -> ChainCellState.SKIPPED
                    else -> {
                        val prevDone = isDone(day - 1)
                        val nextDone = day < today && isDone(day + 1)
                        if (prevDone && (nextDone || day == today - 1)) {
                            ChainCellState.RECOVERY_PROTECTED
                        } else {
                            ChainCellState.EMPTY
                        }
                    }
                }
                ChainDayCell(epochDay = day, state = state, isToday = day == today)
            }

            val mastery = HabitMasteryEngine.evaluateHistory(
                habit = habit,
                logs = logs,
                todayEpochDay = today
            )

            HabitDetailData(
                habit = habit,
                identity = meta.identity,
                stack = meta.stack,
                stages = meta.stages,
                contract = meta.contract,
                todayLog = todayLog,
                strengthScorePercent = currentStrengthPercent,
                currentStreakDays = mastery.activeStreakDays,
                longestStreakDays = maxOf(longestStreak, mastery.bestStreakDays),
                totalCompletions = totalCompletions,
                last30DaysSuccessPercent = last30Percent,
                totalIdentityVotes = totalVotes,
                isInRecoveryMode = isInRecoveryMode,
                scoreHistory = scoreHistory,
                weekdayStats = weekdayStats,
                strongestWeekday = strongestWeekday,
                weakestWeekday = weakestWeekday,
                weeklyMomentum = weeklyMomentum,
                numericHistory = numericHistory,
                numericAverage = numericAverage,
                numericBest = numericBest,
                heatmap91Days = heatmap91,
                recentLogs = logs.take(45),
                allLogsByDay = logByDay,
                mastery = mastery,
                reminderSchedule = habitSchedule
            )
        }
    }

    private data class DetailMetaBundle(
        val habit: HabitEntity?,
        val identity: IdentityEntity?,
        val stack: HabitStackEntity?,
        val stages: List<HabitStageEntity>,
        val contract: ContractEntity?
    )

    override suspend fun getHabitById(habitId: Long): HabitEntity? = habitDao.getHabitById(habitId)

    override suspend fun addIdentity(title: String, subtitle: String, iconKey: String): Long {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return -1L
        return habitDao.insertIdentity(
            IdentityEntity(title = trimmed, subtitle = subtitle.trim(), iconKey = iconKey)
        )
    }

    override suspend fun addScorecardItem(behavior: String, rating: ScorecardRating): Long {
        val trimmed = behavior.trim()
        if (trimmed.isEmpty()) return -1L
        return habitDao.insertScorecardItem(ScorecardItemEntity(behavior = trimmed, rating = rating))
    }

    override suspend fun deleteScorecardItem(id: Long) {
        habitDao.deleteScorecardItem(id)
    }

    override suspend fun createHabit(draft: CreateHabitDraft): Long {
        val activeCount = habitDao.countActiveHabits()
        val assignedQueuePosition = if (activeCount >= MAX_ACTIVE_HABITS) {
            habitDao.getMaxQueuePosition() + 1
        } else {
            null
        }
        val supportsTimedReminder = draft.type == HabitType.GOOD || draft.targetValue != null
        val normalizedReminderTimes = if (supportsTimedReminder && draft.enableReminder) {
            (draft.reminderTimesMinutes.ifEmpty { listOfNotNull(draft.cueTimeMinute) })
                .filter { it in 0..1439 }
                .distinct()
                .sorted()
        } else {
            emptyList()
        }
        val effectiveCueMinute = normalizedReminderTimes.firstOrNull()
            ?: if (supportsTimedReminder) draft.cueTimeMinute else null
        val habitId = habitDao.insertHabit(
            HabitEntity(
                identityId = draft.identityId,
                type = draft.type,
                title = draft.title.trim(),
                cueTimeMinute = effectiveCueMinute,
                cueLocation = draft.cueLocation.trim(),
                triggerEnvironmentNote = draft.triggerEnvironmentNote.trim(),
                temptationBundle = draft.temptationBundle.trim(),
                motivationRitual = draft.motivationRitual.trim(),
                avoidanceBenefitLabel = draft.avoidanceBenefitLabel.trim(),
                twoMinuteVersion = draft.twoMinuteVersion.trim(),
                currentStageIndex = 1,
                commitmentNote = draft.commitmentNote.trim(),
                microRewardText = draft.microRewardText.trim(),
                iconKey = draft.iconKey.trim(),
                colorKey = draft.colorKey.trim(),
                targetValue = draft.targetValue,
                targetUnit = draft.targetUnit.trim(),
                activeDaysMask = draft.activeDaysMask.takeIf { (it and HabitEntity.ALL_DAYS_MASK) != 0 } ?: HabitEntity.ALL_DAYS_MASK,
                frequencyPerWeek = Integer.bitCount(
                    draft.activeDaysMask.takeIf { (it and HabitEntity.ALL_DAYS_MASK) != 0 } ?: HabitEntity.ALL_DAYS_MASK
                ).coerceIn(1, 7),
                queuePosition = assignedQueuePosition
            )
        )

        if (draft.anchorHabitText.isNotBlank()) {
            habitDao.insertStack(
                HabitStackEntity(
                    newHabitId = habitId,
                    anchorDescription = draft.anchorHabitText.trim()
                )
            )
        }

        val stages = listOfNotNull(
            draft.stage1Text.takeIf { it.isNotBlank() }?.let {
                HabitStageEntity(habitId = habitId, stageOrder = 1, label = "1. Safha (Çok Kolay)", actionDescription = it.trim())
            },
            draft.stage2Text.takeIf { it.isNotBlank() }?.let {
                HabitStageEntity(habitId = habitId, stageOrder = 2, label = "2. Safha (Kolay)", actionDescription = it.trim())
            },
            draft.stage3Text.takeIf { it.isNotBlank() }?.let {
                HabitStageEntity(habitId = habitId, stageOrder = 3, label = "3. Safha (Orta)", actionDescription = it.trim())
            }
        )
        if (stages.isNotEmpty()) {
            habitDao.insertStages(stages)
        }

        if (draft.contractPartnerName.isNotBlank() || draft.commitmentNote.isNotBlank()) {
            habitDao.insertContract(
                ContractEntity(
                    habitId = habitId,
                    partnerName = draft.contractPartnerName.trim(),
                    commitmentStatement = draft.commitmentNote.trim().ifBlank { draft.title.trim() },
                    consequenceNote = draft.contractConsequence.trim()
                )
            )
        }

        if (supportsTimedReminder && draft.enableReminder && normalizedReminderTimes.isNotEmpty()) {
            val effectiveMask = draft.activeDaysMask.takeIf { (it and HabitEntity.ALL_DAYS_MASK) != 0 }
                ?: HabitEntity.ALL_DAYS_MASK
            reminderDao.upsertSchedule(
                ReminderScheduleEntity(
                    mode = ReminderMode.FIXED,
                    habitId = habitId,
                    label = draft.title.trim(),
                    startMinute = normalizedReminderTimes.first(),
                    endMinute = normalizedReminderTimes.last(),
                    fixedMinutesCsv = normalizedReminderTimes.joinToString(","),
                    activeDaysMask = effectiveMask,
                    isEnabled = assignedQueuePosition == null
                )
            )
            if (assignedQueuePosition == null) {
                onRescheduleRequested()
            }
        }

        onHabitsChanged()
        return habitId
    }

    override suspend fun updateHabitDetails(habitId: Long, draft: HabitEditDraft) {
        val existing = habitDao.getHabitById(habitId) ?: return
        val supportsTimedReminder = existing.type == HabitType.GOOD || draft.targetValue != null
        val sanitizedMask = draft.activeDaysMask.takeIf { (it and HabitEntity.ALL_DAYS_MASK) != 0 }
            ?: HabitEntity.ALL_DAYS_MASK
        val normalizedTimes = draft.reminderTimesMinutes
            ?.filter { it in 0..1439 }
            ?.distinct()
            ?.sorted()
        val updatedCueMinute = when {
            !supportsTimedReminder -> null
            draft.reminderEnabled == false -> null
            !normalizedTimes.isNullOrEmpty() -> normalizedTimes.first()
            else -> existing.cueTimeMinute
        }
        val cleanTitle = draft.title.trim().ifBlank { existing.title }
        habitDao.updateHabit(
            existing.copy(
                title = cleanTitle,
                cueTimeMinute = updatedCueMinute,
                promptQuestion = draft.promptQuestion.trim(),
                drivingReasons = draft.drivingReasons.trim(),
                obstaclePlan = draft.obstaclePlan.trim(),
                cueLocation = draft.cueLocation.trim(),
                triggerEnvironmentNote = draft.triggerEnvironmentNote.trim(),
                temptationBundle = draft.temptationBundle.trim(),
                motivationRitual = draft.motivationRitual.trim(),
                avoidanceBenefitLabel = draft.avoidanceBenefitLabel.trim(),
                twoMinuteVersion = draft.twoMinuteVersion.trim(),
                commitmentNote = draft.commitmentNote.trim(),
                microRewardText = draft.microRewardText.trim(),
                targetValue = draft.targetValue,
                targetUnit = draft.targetUnit.trim(),
                activeDaysMask = sanitizedMask,
                frequencyPerWeek = Integer.bitCount(sanitizedMask).coerceIn(1, 7),
                iconKey = draft.iconKey.trim(),
                colorKey = draft.colorKey.trim()
            )
        )
        if (!supportsTimedReminder) {
            reminderDao.deleteScheduleForHabit(habitId)
            onRescheduleRequested()
        } else if (draft.reminderEnabled != null || normalizedTimes != null || draft.reminderDaysMask != null) {
            val existingSchedule = reminderDao.getScheduleForHabit(habitId)
            val enabled = draft.reminderEnabled ?: (existingSchedule?.isEnabled == true)
            val times = normalizedTimes
                ?: existingSchedule?.let { parseScheduleMinutes(it) }
                ?: listOfNotNull(updatedCueMinute)
            val mask = (draft.reminderDaysMask ?: sanitizedMask)
                .takeIf { (it and HabitEntity.ALL_DAYS_MASK) != 0 }
                ?: HabitEntity.ALL_DAYS_MASK
            saveHabitReminderSchedule(
                habitId = habitId,
                enabled = enabled && times.isNotEmpty(),
                minutes = times,
                activeDaysMask = mask
            )
        }
        onHabitsChanged()
    }

    override suspend fun toggleHabitCompletion(
        habitId: Long,
        status: HabitLogStatus,
        dateEpochDay: Long
    ): Boolean {
        val habit = habitDao.getHabitById(habitId) ?: return false
        val existing = habitDao.getLogForDate(habitId, dateEpochDay)
        val result = if (existing != null && existing.status == status) {
            habitDao.removeCompletionAndVote(habitId, dateEpochDay, habit.identityId)
            false
        } else {
            val votes = if (status == HabitLogStatus.SKIPPED) 0 else 1
            habitDao.recordCompletionAndVote(
                log = HabitLogEntity(
                    habitId = habitId,
                    dateEpochDay = dateEpochDay,
                    status = status,
                    votesEarned = votes,
                    measuredValue = existing?.measuredValue,
                    note = existing?.note.orEmpty()
                ),
                identityId = habit.identityId
            )
        }
        onHabitsChanged()
        if (existing == null || existing.status != status) {
            onHabitLogged(habitId)
        }
        return result
    }

    override suspend fun logHabitWithValue(
        habitId: Long,
        status: HabitLogStatus,
        dateEpochDay: Long,
        measuredValue: Double?,
        note: String
    ): Boolean {
        val habit = habitDao.getHabitById(habitId) ?: return false
        val votes = if (status == HabitLogStatus.SKIPPED) 0 else 1
        val completedAtMillis = if (dateEpochDay == LocalDayHelper.todayEpochDay()) {
            System.currentTimeMillis()
        } else {
            LocalDayHelper.epochDayToNoonMillis(dateEpochDay)
        }
        val result = habitDao.recordCompletionAndVote(
            log = HabitLogEntity(
                habitId = habitId,
                dateEpochDay = dateEpochDay,
                status = status,
                votesEarned = votes,
                measuredValue = measuredValue,
                note = note.trim(),
                completedAt = completedAtMillis
            ),
            identityId = habit.identityId
        )
        onHabitsChanged()
        onHabitLogged(habitId)
        return result
    }

    override suspend fun saveDailyLogNote(
        habitId: Long,
        dateEpochDay: Long,
        note: String
    ) {
        val existing = habitDao.getLogForDate(habitId, dateEpochDay)
        val trimmed = note.trim()
        if (existing != null) {
            habitDao.upsertLog(existing.copy(note = trimmed))
        } else if (trimmed.isNotEmpty()) {
            habitDao.upsertLog(
                HabitLogEntity(
                    habitId = habitId,
                    dateEpochDay = dateEpochDay,
                    status = HabitLogStatus.SKIPPED,
                    votesEarned = 0,
                    note = trimmed,
                    completedAt = LocalDayHelper.epochDayToNoonMillis(dateEpochDay)
                )
            )
        }
    }

    override suspend fun clearHabitLogForDay(
        habitId: Long,
        dateEpochDay: Long
    ) {
        val habit = habitDao.getHabitById(habitId) ?: return
        habitDao.removeCompletionAndVote(habitId, dateEpochDay, habit.identityId)
        onHabitsChanged()
    }

    override suspend fun completeHabitFromNotification(
        habitId: Long,
        status: HabitLogStatus
    ): Boolean {
        val habit = habitDao.getHabitById(habitId) ?: return false
        val today = LocalDayHelper.todayEpochDay()
        val measuredValue: Double? = when {
            habit.type == HabitType.GOOD && habit.targetValue != null && status == HabitLogStatus.FULL ->
                habit.targetValue
            habit.type == HabitType.GOOD && habit.targetValue != null && status == HabitLogStatus.TWO_MINUTE ->
                com.example.domain.model.NowHabitSelector.computePartialNumericValue(habit.targetValue)
            else -> null
        }
        val result = habitDao.recordCompletionAndVote(
            log = HabitLogEntity(
                habitId = habitId,
                dateEpochDay = today,
                status = status,
                votesEarned = if (status == HabitLogStatus.SKIPPED) 0 else 1,
                measuredValue = measuredValue
            ),
            identityId = habit.identityId
        )
        onHabitsChanged()
        onHabitLogged(habitId)
        return result
    }

    override suspend fun incrementReduceHabitFromNotification(habitId: Long): Double? {
        val habit = habitDao.getHabitById(habitId) ?: return null
        val today = LocalDayHelper.todayEpochDay()
        val existing = habitDao.getLogForDate(habitId, today)
        val newValue = (existing?.measuredValue ?: 0.0) + 1.0
        val target = habit.targetValue
        val status = when {
            target != null && habit.type == HabitType.BAD ->
                if (newValue <= target) HabitLogStatus.AVOIDED else HabitLogStatus.SKIPPED
            target != null ->
                if (newValue >= target) HabitLogStatus.FULL else HabitLogStatus.TWO_MINUTE
            else -> HabitLogStatus.AVOIDED
        }
        habitDao.recordCompletionAndVote(
            log = HabitLogEntity(
                habitId = habitId,
                dateEpochDay = today,
                status = status,
                votesEarned = if (status == HabitLogStatus.SKIPPED) 0 else 1,
                measuredValue = newValue,
                note = existing?.note.orEmpty()
            ),
            identityId = habit.identityId
        )
        onHabitsChanged()
        onHabitLogged(habitId)
        return newValue
    }

    override suspend fun saveHabitReminderSchedule(
        habitId: Long,
        enabled: Boolean,
        minutes: List<Int>,
        activeDaysMask: Int
    ) {
        val habit = habitDao.getHabitById(habitId) ?: return
        val supportsTimedReminder = habit.type == HabitType.GOOD || habit.targetValue != null
        val sortedMinutes = minutes.filter { it in 0..1439 }.distinct().sorted()
        val sanitizedMask = activeDaysMask.takeIf { (it and HabitEntity.ALL_DAYS_MASK) != 0 }
            ?: HabitEntity.ALL_DAYS_MASK
        val existing = reminderDao.getScheduleForHabit(habitId)
        if (!supportsTimedReminder || !enabled || sortedMinutes.isEmpty()) {
            if (existing != null) {
                reminderDao.upsertSchedule(
                    existing.copy(
                        mode = ReminderMode.FIXED,
                        fixedMinutesCsv = sortedMinutes.joinToString(","),
                        activeDaysMask = sanitizedMask,
                        isEnabled = false
                    )
                )
            }
            habitDao.updateHabit(habit.copy(cueTimeMinute = if (enabled) sortedMinutes.firstOrNull() else null))
            onHabitLogged(habitId) // cancels any active notification for disabled habit
        } else {
            reminderDao.upsertSchedule(
                ReminderScheduleEntity(
                    id = existing?.id ?: 0L,
                    mode = ReminderMode.FIXED,
                    habitId = habitId,
                    label = habit.title,
                    startMinute = sortedMinutes.first(),
                    endMinute = sortedMinutes.last(),
                    fixedMinutesCsv = sortedMinutes.joinToString(","),
                    activeDaysMask = sanitizedMask,
                    isEnabled = habit.queuePosition == null && !habit.isArchived
                )
            )
            habitDao.updateHabit(habit.copy(cueTimeMinute = sortedMinutes.first()))
        }
        onRescheduleRequested()
        onHabitsChanged()
    }

    private fun parseScheduleMinutes(schedule: ReminderScheduleEntity): List<Int> {
        val fromCsv = schedule.fixedMinutesCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..1439 }
            .distinct()
            .sorted()
        return if (fromCsv.isNotEmpty()) {
            fromCsv
        } else {
            listOf(schedule.startMinute.coerceIn(0, 1439))
        }
    }

    override suspend fun adjustHabitStage(habitId: Long, newStageIndex: Int) {
        habitDao.updateHabitStageIndex(habitId, newStageIndex.coerceIn(1, 3))
    }

    override suspend fun archiveHabit(habitId: Long) {
        habitDao.archiveHabit(habitId)
        reminderDao.deleteScheduleForHabit(habitId)
        onRescheduleRequested()
        onHabitsChanged()
    }

    override fun observeArchivedHabits(): Flow<List<HabitEntity>> =
        habitDao.observeArchivedHabits()

    override suspend fun restoreHabit(habitId: Long) {
        habitDao.restoreHabit(habitId)
        onHabitsChanged()
    }

    override suspend fun pauseHabit(habitId: Long, startEpochDay: Long, endEpochDay: Long?) {
        habitDao.pauseHabit(habitId, startEpochDay, endEpochDay)
        onHabitsChanged()
    }

    override suspend fun resumeHabit(habitId: Long) {
        habitDao.resumeHabit(habitId)
        onHabitsChanged()
    }

    override suspend fun deleteHabitPermanently(habitId: Long) {
        reminderDao.deleteScheduleForHabit(habitId)
        habitDao.deleteHabitById(habitId)
        onRescheduleRequested()
        onHabitsChanged()
    }

    override fun observeQueuedHabits(): Flow<List<HabitEntity>> = habitDao.observeQueuedHabits()

    override suspend fun activateQueuedHabit(habitId: Long) {
        habitDao.activateQueuedHabit(habitId, System.currentTimeMillis())
        onRescheduleRequested()
        onHabitsChanged()
    }

    override suspend fun moveHabitsToQueue(habitIds: List<Long>) {
        if (habitIds.isEmpty()) return
        var nextPos = habitDao.getMaxQueuePosition()
        habitIds.forEach { id ->
            nextPos += 1
            habitDao.setHabitQueuePosition(id, nextPos)
        }
        onRescheduleRequested()
        onHabitsChanged()
    }

    companion object {
        const val MAX_ACTIVE_HABITS = 7
    }
}
