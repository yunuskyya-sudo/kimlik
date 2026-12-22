package com.example.ui.today

import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.preferences.HabitLayoutStyle
import com.example.domain.model.LocalDayHelper
import com.example.domain.model.NowCardState
import com.example.ui.components.HabitMasteryPreviewSheet
import com.example.ui.components.VotePulseBanner
import com.example.ui.motivation.MilestonesBadgesSheet
import com.example.ui.motivation.StageCelebrationOverlay
import com.example.ui.motivation.StageComebackBanner
import com.example.ui.motivation.StageShareCardGenerator
import com.example.ui.routine.GuidedRoutineSheet
import com.example.ui.urge.UrgeDelaySheet
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onOpenHabitWizard: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenQuickAwareness: (linkedHabitId: Long?, isUrge: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onOpenWeeklySummary: () -> Unit = {},
    onOpenGlobalSearch: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onNavigateToMe: () -> Unit = {},
    onOpenLevelShowcase: () -> Unit = {},
    externalOpenRoutineTrigger: Int = 0
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val rewardVaultEntries by viewModel.rewardVaultEntries.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val advanced = state.preferences.advancedFeaturesEnabled
    var showRankRoadmap by remember { mutableStateOf(false) }
    var showHabitAudit by remember { mutableStateOf(false) }
    var showMilestonesSheet by remember { mutableStateOf(false) }
    var showArchivedHabitsSheet by remember { mutableStateOf(false) }
    var showRoutineSheet by remember { mutableStateOf(false) }
    var showPastDaysSheet by remember { mutableStateOf(false) }
    var quickCheckInHabitId by remember { mutableStateOf<Long?>(null) }
    var masteryPreviewHabitId by remember { mutableStateOf<Long?>(null) }
    var isReorderMode by remember { mutableStateOf(false) }
    var showCalmCompleted by remember { mutableStateOf(false) }
    var calmRecentlyDoneIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val calmScope = androidx.compose.runtime.rememberCoroutineScope()
    // Sade Bugun duzeni: varsayilan (DIRECT_INPUT) yerlesimde ozet kart + saat gruplari kullanilir
    val calmLayout = (if (advanced) state.preferences.habitLayoutStyle else HabitLayoutStyle.DIRECT_INPUT) == HabitLayoutStyle.DIRECT_INPUT

    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    androidx.compose.runtime.LaunchedEffect(externalOpenRoutineTrigger) {
        if (externalOpenRoutineTrigger > 0) {
            showRoutineSheet = true
        }
    }

    val headerDateLabel = remember(state.selectedDateEpochDay, state.todayEpochDay) {
        val trLocale = Locale.forLanguageTag("tr-TR")
        val targetDate = if (state.selectedDateEpochDay == state.todayEpochDay) {
            Date()
        } else {
            Date(LocalDayHelper.epochDayToNoonMillis(state.selectedDateEpochDay))
        }
        val raw = SimpleDateFormat("EEEE, d MMMM", trLocale).format(targetDate)
        raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(trLocale) else it.toString() }
    }

    val greetingLabel = remember(state.preferences.displayName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val base = when (hour) {
            in 5..11 -> "Günaydın"
            in 12..17 -> "İyi günler"
            else -> "İyi akşamlar"
        }
        val cleanName = state.preferences.displayName.trim()
        if (cleanName.isNotEmpty()) "$base, $cleanName" else base
    }

    // Asama 4: Tek seferlik aliskanlik kademe atladi banneri
    val uncelebratedMasteryItem = remember(state.habits, state.preferences.celebratedHabitMasteryKeys) {
        state.habits.firstOrNull { item ->
            val level = item.mastery.tier.level
            level >= 2 && "${item.habit.id}_$level" !in state.preferences.celebratedHabitMasteryKeys
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) {
        val compactHero = maxHeight < 760.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TodayCollapsibleTopBar(
                    greetingLabel = greetingLabel,
                    dateLabel = headerDateLabel,
                    displayName = state.preferences.displayName,
                    stageLevel = state.evolution.currentStage.level,
                    photoPath = state.preferences.profilePhotoPath.orEmpty(),
                    photoVersion = state.photoVersion,
                    scrollBehavior = scrollBehavior,
                    advancedFeaturesEnabled = advanced,
                    isEditingPastDay = state.isEditingPastDay,
                    currentLayoutStyle = state.preferences.habitLayoutStyle,
                    archivedCount = state.archivedHabits.size,
                    canReorder = state.habits.size > 1,
                    isReorderMode = isReorderMode,
                    onAvatarClick = onNavigateToMe,
                    onOpenPastDaysPicker = { showPastDaysSheet = true },
                    onOpenArchivedHabits = { showArchivedHabitsSheet = true },
                    onOpenGlobalSearch = onOpenGlobalSearch,
                    onOpenRoutines = { showRoutineSheet = true },
                    onOpenInsights = onOpenInsights,
                    onOpenUrge = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.openGeneralUrgeDelay()
                    },
                    onSelectLayoutStyle = { style ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.setHabitLayoutStyle(style)
                    },
                    onToggleReorder = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isReorderMode = !isReorderMode
                    }
                )

                if (state.isEditingPastDay) {
                    PastDayBanner(
                        selectedDateEpochDay = state.selectedDateEpochDay,
                        onReturnToToday = { viewModel.returnToToday() }
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("today_lazy_list"),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Asama 4: Tek seferlik aliskanlik ustalik kademesi yukselis banneri
                    uncelebratedMasteryItem?.let { leveledItem ->
                        item(key = "habit_mastery_level_up_${leveledItem.habit.id}_${leveledItem.mastery.tier.level}") {
                            MasteryLevelUpBanner(
                                item = leveledItem,
                                onOpen = { masteryPreviewHabitId = leveledItem.habit.id },
                                onDismiss = {
                                    viewModel.markHabitMasteryCelebrated(
                                        leveledItem.habit.id,
                                        leveledItem.mastery.tier.level
                                    )
                                }
                            )
                        }
                    }

                    // Dusup yeniden yukselince gosterilen sade "Geri dondun" banner'i
                    state.comebackBannerStageTitle?.let { stageTitle ->
                        item(key = "stage_comeback_banner") {
                            StageComebackBanner(
                                stageTitle = stageTitle,
                                onDismiss = viewModel::dismissComebackBanner
                            )
                        }
                    }

                    // Asama 5: Kok kademesine ulasan ilk aliskanlik icin Siradaki terfi karti
                    state.pendingRootPromotion?.let { prompt ->
                        item(key = "root_promotion_card") {
                            RootPromotionCard(
                                rootTitle = prompt.rootHabit.title,
                                nextTitle = prompt.nextQueuedHabit.title,
                                onAccept = { viewModel.acceptRootQueuePromotion() },
                                onDismiss = { viewModel.dismissRootQueuePromotion() }
                            )
                        }
                    }

                    // Asama 4: "Simdi" karti (gecmis gun duzenlenmiyorsa ve insa aliskanligi varsa)
                    if (calmLayout && state.habits.isNotEmpty()) {
                        item(key = "calm_summary_card") {
                            val evo = state.evolution
                            val nextStage = evo.nextStage
                            val stageProgress = if (nextStage != null) {
                                val accP = (evo.accumulationDays / nextStage.minAccumulationDays.coerceAtLeast(1).toDouble())
                                    .toFloat().coerceIn(0f, 1f)
                                val consP = (evo.consistencyPercent / nextStage.minConsistencyPercent.coerceAtLeast(1).toFloat())
                                    .coerceIn(0f, 1f)
                                minOf(accP, consP)
                            } else 1f
                            val etaText = if (nextStage != null) {
                                val days = state.nextStageForecast.estimatedDaysRemaining
                                if (days != null && days > 0) "${nextStage.title} · $days gün" else nextStage.title
                            } else "Zirve evre"
                            val nextLine = when (val now = state.nowCardState) {
                                is NowCardState.Actionable -> {
                                    val prefix = if (now.isMissed) "Kaçırdığın" else "Sıradaki"
                                    val time = now.cueTimeLabel?.let { "$it " }.orEmpty()
                                    "$prefix · $time${now.item.habit.title}"
                                }
                                is NowCardState.AllDone -> "Bugünü tamamladın"
                                NowCardState.NoBuildHabits -> ""
                            }
                            CalmTodaySummaryCard(
                                completedCount = state.completedTodayCount,
                                totalCount = state.totalHabitsCount,
                                nextLine = nextLine,
                                stageRoman = evo.currentStage.romanNumeral,
                                stageTitle = evo.currentStage.title,
                                stageProgress = stageProgress,
                                stageEtaText = etaText,
                                onOpenRoadmap = { showRankRoadmap = true }
                            )
                        }
                    }

                    if (!calmLayout && !state.isEditingPastDay && state.nowCardState !is NowCardState.NoBuildHabits) {
                        item(key = "now_habit_card") {
                            NowHabitCard(
                                nowCardState = state.nowCardState,
                                todaySuccessPercent = state.evolution.todaySuccessPercent,
                                onDone = viewModel::completeNowHabitFull,
                                onTwoMinute = viewModel::completeNowHabitTwoMinute
                            )
                        }
                    }

                    // Tek odakli "Bir sonraki evre" karti (dokununca IdentityLevelPanelSheet acilir)
                    if (!calmLayout || state.habits.isEmpty()) item(key = "identity_hero") {
                        NextStageHeroCard(
                            evolution = state.evolution,
                            forecast = state.nextStageForecast,
                            showFullDayBadge = state.showFullDayBadgeToday,
                            onOpenRoadmap = { showRankRoadmap = true },
                            compact = compactHero
                        )
                    }

                    if (state.habits.isEmpty()) {
                        item(key = "empty_habits") {
                            EmptyHabitsCard(
                                onCreateHabit = onOpenHabitWizard,
                                onLoadSampleData = viewModel::loadSampleData
                            )
                        }
                    } else if (isReorderMode) {
                        item(key = "reorder_mode_banner") {
                            ReorderModeBanner(onDone = { isReorderMode = false })
                        }

                        itemsIndexed(
                            items = state.habits,
                            key = { _, item -> item.habit.id }
                        ) { index, item ->
                            ReorderableHabitRow(
                                index = index,
                                totalCount = state.habits.size,
                                item = item,
                                onMoveUp = { viewModel.moveHabitOrder(item.habit.id, -1) },
                                onMoveDown = { viewModel.moveHabitOrder(item.habit.id, 1) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    } else {
                        val effectiveLayoutStyle = if (advanced) state.preferences.habitLayoutStyle else HabitLayoutStyle.DIRECT_INPUT
                        when (effectiveLayoutStyle) {
                        HabitLayoutStyle.DIRECT_INPUT -> {
                            val (calmGroups, calmDone) = buildCalmGroups(state.habits, calmRecentlyDoneIds)
                            calmGroups.forEach { group ->
                                item(key = "calm_group_${group.part.name}") {
                                    CalmHabitGroupCard(
                                        group = group,
                                        visualStyle = state.preferences.habitVisualStyle,
                                        onToggle = { item ->
                                            if (state.preferences.hapticFeedbackEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            val alreadyDone = isCalmDone(item)
                                            // Isaretliyse ayni durumla tekrar cagirmak isareti kaldirir
                                            val status = when {
                                                alreadyDone -> item.todayStatus ?: HabitLogStatus.FULL
                                                item.habit.type == HabitType.BAD -> HabitLogStatus.AVOIDED
                                                else -> HabitLogStatus.FULL
                                            }
                                            val willBeDone = !alreadyDone
                                            viewModel.toggleHabit(item, status)
                                            if (willBeDone) {
                                                val id = item.habit.id
                                                calmRecentlyDoneIds = calmRecentlyDoneIds + id
                                                calmScope.launch {
                                                    kotlinx.coroutines.delay(1100)
                                                    calmRecentlyDoneIds = calmRecentlyDoneIds - id
                                                }
                                            }
                                        },
                                        onSetCounterValue = { item, newVal ->
                                            if (state.preferences.hapticFeedbackEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            viewModel.saveTodayNumericValue(item, newVal)
                                        },
                                        onOpenQuickModal = { item -> quickCheckInHabitId = item.habit.id },
                                        onOpenDetail = { item -> onOpenHabitDetail(item.habit.id) },
                                        onOpenLevel = { item -> masteryPreviewHabitId = item.habit.id },
                                        levelEffects = state.preferences.levelEffects,
                                        cardStyle = state.preferences.todayCardStyle,
                                        onSkip = { item ->
                                            if (state.preferences.hapticFeedbackEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            viewModel.toggleHabit(item, HabitLogStatus.SKIPPED)
                                        },
                                        onTwoMinute = { item ->
                                            if (state.preferences.hapticFeedbackEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            viewModel.toggleHabit(item, HabitLogStatus.TWO_MINUTE)
                                        },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                            if (calmDone.isNotEmpty()) {
                                item(key = "calm_completed_section") {
                                    CalmCompletedSection(
                                        items = calmDone,
                                        expanded = showCalmCompleted,
                                        onToggleExpanded = { showCalmCompleted = !showCalmCompleted },
                                        onUndo = { item ->
                                            val status = item.todayStatus ?: HabitLogStatus.FULL
                                            viewModel.toggleHabit(item, status)
                                        },
                                        visualStyle = state.preferences.habitVisualStyle,
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }

                        HabitLayoutStyle.QUICK_ENTRY -> {
                            items(state.habits, key = { it.habit.id }) { item ->
                                QuickEntryHabitRow(
                                    item = item,
                                    cardStyle = state.preferences.cardDesignStyle,
                                    isHighlighted = state.highlightedHabitId == item.habit.id,
                                    onOpenQuickModal = { quickCheckInHabitId = item.habit.id },
                                    onCompletePrimary = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val status = if (item.habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
                                        viewModel.toggleHabit(item, status)
                                    },
                                    onOpenDetail = { onOpenHabitDetail(item.habit.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        HabitLayoutStyle.EDITORIAL_CARD -> {
                            items(state.habits, key = { it.habit.id }) { item ->
                                EditorialHabitCard(
                                    item = item,
                                    cardStyle = state.preferences.cardDesignStyle,
                                    isHighlighted = state.highlightedHabitId == item.habit.id,
                                    onOpenQuickModal = { quickCheckInHabitId = item.habit.id },
                                    onOpenDetail = { onOpenHabitDetail(item.habit.id) },
                                    onCompletePrimary = {
                                        if (item.habit.targetValue != null) {
                                            quickCheckInHabitId = item.habit.id
                                        } else {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            val status = if (item.habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
                                            viewModel.toggleHabit(item, status)
                                        }
                                    },
                                    onMarkNo = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleHabitNo(item)
                                    },
                                    onQuickAdjustNumericValue = { newVal ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.saveTodayNumericValue(item, newVal)
                                    },
                                    onOpenNumericDialog = {
                                        quickCheckInHabitId = item.habit.id
                                    },
                                    onCompleteTwoMinute = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleHabit(item, HabitLogStatus.TWO_MINUTE)
                                    },
                                    onUrgeClick = { viewModel.openUrgeDelay(item.habit.id) },
                                    onApplyGoldilocks = { nextStage ->
                                        viewModel.applyGoldilocksStage(item.habit.id, nextStage)
                                    }
                                )
                            }
                        }

                        HabitLayoutStyle.COMPACT_LIST -> {
                            items(state.habits, key = { it.habit.id }) { item ->
                                CompactHabitRow(
                                    item = item,
                                    cardStyle = state.preferences.cardDesignStyle,
                                    isHighlighted = state.highlightedHabitId == item.habit.id,
                                    onOpenQuickModal = { quickCheckInHabitId = item.habit.id },
                                    onOpenDetail = { onOpenHabitDetail(item.habit.id) },
                                    onCompletePrimary = {
                                        if (item.habit.targetValue != null) {
                                            quickCheckInHabitId = item.habit.id
                                        } else {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            val status = if (item.habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
                                            viewModel.toggleHabit(item, status)
                                        }
                                    },
                                    onMarkNo = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleHabitNo(item)
                                    },
                                    onQuickAdjustNumericValue = { newVal ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.saveTodayNumericValue(item, newVal)
                                    },
                                    onOpenNumericDialog = {
                                        quickCheckInHabitId = item.habit.id
                                    },
                                    onCompleteTwoMinute = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleHabit(item, HabitLogStatus.TWO_MINUTE)
                                    },
                                    onUrgeClick = { viewModel.openUrgeDelay(item.habit.id) }
                                )
                            }
                        }

                        HabitLayoutStyle.BENTO_GRID -> {
                            val rows = state.habits.chunked(2)
                            items(rows, key = { pair -> pair.joinToString("_") { it.habit.id.toString() } }) { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { item ->
                                        BentoHabitTile(
                                            item = item,
                                            cardStyle = state.preferences.cardDesignStyle,
                                            onOpenQuickModal = { quickCheckInHabitId = item.habit.id },
                                            onCompletePrimary = {
                                                if (item.habit.targetValue != null) {
                                                    quickCheckInHabitId = item.habit.id
                                                } else {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    val status = if (item.habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
                                                    viewModel.toggleHabit(item, status)
                                                }
                                            },
                                            onCompleteTwoMinute = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.toggleHabit(item, HabitLogStatus.TWO_MINUTE)
                                            },
                                            onUrgeClick = { viewModel.openUrgeDelay(item.habit.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.archivedHabits.isNotEmpty()) {
                    item(key = "archived_habits_bar") {
                        ArchivedHabitsBar(
                            archivedCount = state.archivedHabits.size,
                            onOpen = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showArchivedHabitsSheet = true
                            }
                        )
                    }
                }
            }
        }

        VotePulseBanner(
            visible = state.votePulseEvent != null,
            identityName = state.votePulseEvent?.identityName,
            rewardHint = state.votePulseEvent?.rewardHint,
            customMessage = state.votePulseEvent?.customMessage,
            isPositive = state.votePulseEvent?.isPositive ?: true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        )

        // Kompakt ve erisilebilir Yeni Aliskanlik butonu
        FloatingActionButton(
            onClick = onOpenHabitWizard,
            shape = RoundedCornerShape(14.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 3.dp,
                pressedElevation = 6.dp
            ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .size(48.dp)
                    .testTag("today_add_habit_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.today_add_habit),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }

    val quickCheckInTarget = remember(quickCheckInHabitId, state.allActiveHabits) {
        quickCheckInHabitId?.let { id -> state.allActiveHabits.firstOrNull { it.habit.id == id } }
    }
    quickCheckInTarget?.let { targetItem ->
        HabitQuickCheckInModal(
            item = targetItem,
            onDismiss = { quickCheckInHabitId = null },
            onOpenDetail = {
                val id = targetItem.habit.id
                quickCheckInHabitId = null
                onOpenHabitDetail(id)
            },
            onAutoSave = { selectedStatus, newMeasuredValue, note ->
                viewModel.saveQuickCheckIn(
                    item = targetItem,
                    selectedStatus = selectedStatus,
                    newMeasuredValue = newMeasuredValue,
                    note = note
                )
            },
            onUrgeClick = {
                val id = targetItem.habit.id
                quickCheckInHabitId = null
                viewModel.openUrgeDelay(id)
            },
            onSave = { selectedStatus, newMeasuredValue, note ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.saveQuickCheckIn(
                    item = targetItem,
                    selectedStatus = selectedStatus,
                    newMeasuredValue = newMeasuredValue,
                    note = note
                )
                quickCheckInHabitId = null
            },
            onSaveHabitEdit = { title, iconKey, targetValue, targetUnit, activeDaysMask, twoMinOrBenefit ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.updateHabitQuick(
                    item = targetItem,
                    title = title,
                    iconKey = iconKey,
                    targetValue = targetValue,
                    targetUnit = targetUnit,
                    activeDaysMask = activeDaysMask,
                    twoMinuteOrBenefit = twoMinOrBenefit
                )
            },
            onArchiveHabit = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.archiveHabit(targetItem.habit.id)
                quickCheckInHabitId = null
            },
            onPauseHabit = { days ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.pauseHabit(targetItem.habit.id, days)
            },
            onResumeHabit = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.resumeHabit(targetItem.habit.id)
            },
            onSaveHabitReminder = { enabled, minutes, mask ->
                viewModel.saveHabitReminderSchedule(
                    habitId = targetItem.habit.id,
                    enabled = enabled,
                    timesMinutes = minutes,
                    daysMask = mask
                )
            }
        )
    }

    val masteryPreviewTarget = remember(masteryPreviewHabitId, state.allActiveHabits) {
        masteryPreviewHabitId?.let { id -> state.allActiveHabits.firstOrNull { it.habit.id == id } }
    }
    masteryPreviewTarget?.let { previewItem ->
        HabitMasteryPreviewSheet(
            item = previewItem,
            onDismiss = { masteryPreviewHabitId = null }
        )
    }

    if (showRankRoadmap) {
        IdentityRankRoadmapSheet(
            evolution = state.evolution,
            customNextReward = state.preferences.nextRankRewardText,
            onSaveCustomReward = { rewardText ->
                viewModel.setNextRankRewardText(rewardText)
                showRankRoadmap = false
            },
            onToggleTodayRestDay = viewModel::toggleTodayRestDay,
            onOpenHabitAudit = {
                showRankRoadmap = false
                showHabitAudit = true
            },
            onOpenMilestones = {
                showRankRoadmap = false
                showMilestonesSheet = true
            },
            onOpenWeeklySummary = {
                showRankRoadmap = false
                onOpenWeeklySummary()
            },
            onDismiss = { showRankRoadmap = false }
        )
    }

    if (showMilestonesSheet) {
        MilestonesBadgesSheet(
            result = state.milestones,
            onDismiss = { showMilestonesSheet = false },
            currentPeakStageLevel = state.evolution.peakStage.level,
            rewardEntries = rewardVaultEntries,
            onUpsertReward = viewModel::upsertRewardVaultEntry,
            onUpdateReward = viewModel::updateRewardVaultDetails,
            onDeleteReward = viewModel::deleteRewardVaultEntry
        )
    }

    if (showRoutineSheet) {
        GuidedRoutineSheet(
            routines = routines,
            activeHabits = state.allActiveHabits,
            onSaveRoutine = viewModel::saveRoutine,
            onDeleteRoutine = viewModel::deleteRoutine,
            onCompleteHabit = { item ->
                val primaryStatus = if (item.habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
                if (item.todayStatus != primaryStatus) {
                    viewModel.toggleHabit(item, primaryStatus)
                }
            },
            onDismiss = { showRoutineSheet = false }
        )
    }

    state.pendingStageCelebration?.let { stageToCelebrate ->
        StageCelebrationOverlay(
            stage = stageToCelebrate,
            accumulationDays = state.evolution.accumulationDaysRounded,
            customRewardText = state.preferences.nextRankRewardText,
            hapticEnabled = true,
            onSaveCustomReward = viewModel::setNextRankRewardText,
            onShareCard = {
                StageShareCardGenerator.shareStageCard(
                    context = context,
                    stage = stageToCelebrate,
                    accumulationDays = state.evolution.accumulationDaysRounded
                )
            },
            onClaimRewardAndDismiss = {
                viewModel.claimStageCelebration(stageToCelebrate.level)
            }
        )
    }

    if (showHabitAudit && advanced) {
        HabitAuditSheet(
            allActiveHabits = state.allActiveHabits,
            onAddRecommended = { spec ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.addRecommendedHabit(spec)
            },
            onArchiveHabit = { habitId ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.archiveHabit(habitId)
            },
            onDismiss = { showHabitAudit = false }
        )
    }

    if (showArchivedHabitsSheet) {
        ArchivedHabitsSheet(
            archivedHabits = state.archivedHabits,
            onOpenHabitDetail = { habitId ->
                showArchivedHabitsSheet = false
                onOpenHabitDetail(habitId)
            },
            onRestoreHabit = { habit ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.restoreHabit(habit.id)
            },
            onDeleteHabitPermanently = { habit ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.deleteHabitPermanently(habit.id)
            },
            onDismiss = { showArchivedHabitsSheet = false }
        )
    }

    if (state.isUrgeSheetOpen) {
        val badHabits = remember(state.allActiveHabits) {
            state.allActiveHabits.filter { it.habit.type == HabitType.BAD }
        }
        val urgeItem = state.activeUrgeHabit
        UrgeDelaySheet(
            habitTitle = urgeItem?.habit?.title ?: "Dürtü Anı",
            commitmentNote = urgeItem?.habit?.commitmentNote.orEmpty(),
            avoidanceBenefit = urgeItem?.habit?.avoidanceBenefitLabel.orEmpty(),
            selectableHabits = badHabits,
            selectedHabitId = urgeItem?.habit?.id,
            onSelectHabit = { selectedId -> viewModel.openUrgeDelay(selectedId) },
            onDismiss = viewModel::dismissUrgeDelay,
            onOvercameUrge = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.recordUrgeOvercome(urgeItem)
            },
            onLogUrgeAwareness = {
                val linkedId = urgeItem?.habit?.id
                viewModel.dismissUrgeDelay()
                onOpenQuickAwareness(linkedId, true)
            },
            personalManifesto = state.preferences.personalManifesto,
            onSavePersonalManifesto = viewModel::setPersonalManifesto
        )
    }
    if (showPastDaysSheet) {
        PastDaysSheet(
            selectableDays = state.selectableRecentDays,
            todayEpochDay = state.todayEpochDay,
            selectedEpochDay = state.selectedDateEpochDay,
            onSelectDay = { day ->
                viewModel.selectEditingDate(day)
                showPastDaysSheet = false
            },
            onDismiss = { showPastDaysSheet = false }
        )
    }
}
