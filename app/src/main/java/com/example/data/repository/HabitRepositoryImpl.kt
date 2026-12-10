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
import com.example.domain.model.LocalDayHelper
import com.example.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class HabitRepositoryImpl(
    private val habitDao: HabitDao,
    private val reminderDao: ReminderDao,
    private val onRescheduleRequested: () -> Unit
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
        val today = LocalDayHelper.todayEpochDay()
        val lookbackStart = today - 35L
        return combine(
            habitDao.observeActiveHabits(),
            habitDao.observeIdentities(),
            habitDao.observeAllStacks(),
            habitDao.observeAllStages(),
            habitDao.observeLogsSince(lookbackStart)
        ) { habits, identities, stacks, stages, logs ->
            val identityMap = identities.associateBy { it.id }
            val stackMap = stacks.associateBy { it.newHabitId }
            val stageMap = stages.groupBy { it.habitId }
            val logsByHabit = logs.groupBy { it.habitId }

            habits.map { habit ->
                val habitLogs = logsByHabit[habit.id].orEmpty()
                val logByDay = habitLogs.associateBy { it.dateEpochDay }
                val todayLog = logByDay[today]

                val isCompletedOn = { day: Long ->
                    val st = logByDay[day]?.status
                    st == HabitLogStatus.FULL || st == HabitLogStatus.TWO_MINUTE || st == HabitLogStatus.AVOIDED
                }

                // Asla Iki Kez Atlama (Never Miss Twice) kalkan mantigi:
                // Dun kacirilmissa ama ondan onceki gun tamamlandiysa seri sifirlanmaz, Toparlanma Moduna girer!
                val yesterdayDone = isCompletedOn(today - 1)
                val twoDaysAgoDone = isCompletedOn(today - 2)
                val isInRecoveryMode = todayLog == null && !yesterdayDone && twoDaysAgoDone

                // Seri hesaplama (1 gunluk tekil boslugu kalkanla tolere eder, 2 ardisik boslukta durur)
                var streak = 0
                var consecutiveMisses = 0
                var cursor = if (isCompletedOn(today)) today else today - 1
                var steps = 0
                while (steps < 35) {
                    if (isCompletedOn(cursor)) {
                        streak++
                        consecutiveMisses = 0
                    } else {
                        consecutiveMisses++
                        if (consecutiveMisses >= 2 || (streak == 0 && !isInRecoveryMode)) {
                            break
                        }
                    }
                    cursor--
                    steps++
                }

                // Goldilocks Alani kontrolu:
                // Son 5 gunun 5'inde tam tamamlandiysa ve henuz 3. safhada degilse -> +%4 artis oner
                // Son 4 gunde 3+ kez aksadiysa ve 1. safhadan yukaridysa -> 2 dk kolaylastirma oner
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

                val avoidanceCount = habitLogs.count { it.status == HabitLogStatus.AVOIDED }

                HabitDashboardItem(
                    habit = habit,
                    identity = habit.identityId?.let { identityMap[it] },
                    stack = stackMap[habit.id],
                    stages = stageMap[habit.id].orEmpty().sortedBy { it.stageOrder },
                    todayStatus = todayLog?.status,
                    activeStreakDays = streak,
                    isInRecoveryMode = isInRecoveryMode,
                    goldilocksSuggestion = goldilocks,
                    chainCells = chainCells,
                    totalAvoidanceDays = avoidanceCount
                )
            }
        }
    }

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
        val habitId = habitDao.insertHabit(
            HabitEntity(
                identityId = draft.identityId,
                type = draft.type,
                title = draft.title.trim(),
                cueTimeMinute = draft.cueTimeMinute,
                cueLocation = draft.cueLocation.trim(),
                triggerEnvironmentNote = draft.triggerEnvironmentNote.trim(),
                temptationBundle = draft.temptationBundle.trim(),
                motivationRitual = draft.motivationRitual.trim(),
                avoidanceBenefitLabel = draft.avoidanceBenefitLabel.trim(),
                twoMinuteVersion = draft.twoMinuteVersion.trim(),
                currentStageIndex = 1,
                commitmentNote = draft.commitmentNote.trim(),
                microRewardText = draft.microRewardText.trim()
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

        if (draft.enableReminder && draft.cueTimeMinute != null) {
            reminderDao.upsertSchedule(
                ReminderScheduleEntity(
                    mode = ReminderMode.HABIT,
                    habitId = habitId,
                    label = draft.title.trim(),
                    startMinute = draft.cueTimeMinute,
                    endMinute = draft.cueTimeMinute,
                    isEnabled = true
                )
            )
            onRescheduleRequested()
        }

        return habitId
    }

    override suspend fun toggleHabitCompletion(
        habitId: Long,
        status: HabitLogStatus,
        dateEpochDay: Long
    ): Boolean {
        val habit = habitDao.getHabitById(habitId) ?: return false
        val existing = habitDao.getLogForDate(habitId, dateEpochDay)
        return if (existing != null && existing.status == status) {
            habitDao.removeCompletionAndVote(habitId, dateEpochDay, habit.identityId)
            false
        } else {
            habitDao.recordCompletionAndVote(
                log = HabitLogEntity(
                    habitId = habitId,
                    dateEpochDay = dateEpochDay,
                    status = status,
                    votesEarned = 1
                ),
                identityId = habit.identityId
            )
        }
    }

    override suspend fun completeHabitFromNotification(
        habitId: Long,
        status: HabitLogStatus
    ): Boolean {
        val habit = habitDao.getHabitById(habitId) ?: return false
        val today = LocalDayHelper.todayEpochDay()
        return habitDao.recordCompletionAndVote(
            log = HabitLogEntity(
                habitId = habitId,
                dateEpochDay = today,
                status = status,
                votesEarned = 1
            ),
            identityId = habit.identityId
        )
    }

    override suspend fun adjustHabitStage(habitId: Long, newStageIndex: Int) {
        habitDao.updateHabitStageIndex(habitId, newStageIndex.coerceIn(1, 3))
    }

    override suspend fun archiveHabit(habitId: Long) {
        habitDao.archiveHabit(habitId)
        reminderDao.deleteScheduleForHabit(habitId)
        onRescheduleRequested()
    }
}
