package com.example.ui.today

import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.HabitLayoutStyle
import com.example.domain.backup.ProfilePhotoStorage
import com.example.domain.model.ChainCellState
import com.example.domain.model.GoldilocksSuggestion
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import com.example.domain.model.NowCardState
import com.example.ui.components.HabitChainCalendar
import com.example.ui.components.HabitIconBadge
import com.example.ui.components.HabitIconCatalog
import com.example.ui.components.HabitMasteryBadge
import com.example.ui.components.HabitMasteryPreviewSheet
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.VotePulseBanner
import com.example.ui.components.habitMasteryMeaning
import com.example.ui.components.resolveHabitMasteryPalette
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
    var numericDialogHabit by remember { mutableStateOf<HabitDashboardItem?>(null) }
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

    // Ayni anda en fazla 3 ekranda gorunen kart surekli animasyon calistirir
    val animatedHabitIds by remember(state.habits) {
        derivedStateOf {
            val visibleKeys = listState.layoutInfo.visibleItemsInfo.mapTo(HashSet()) { it.key }
            val visibleHabits = state.habits.filter { it.habit.id in visibleKeys }
            val pool = visibleHabits.ifEmpty { state.habits }
            pool.sortedByDescending { it.mastery.tier.level }
                .take(3)
                .map { it.habit.id }
                .toSet()
        }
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
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("today_past_day_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .padding(horizontal = 18.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${LocalDayHelper.formatEpochDayShort(state.selectedDateEpochDay)} düzenleniyor",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { viewModel.returnToToday() },
                                modifier = Modifier.testTag("today_return_to_today_btn")
                            ) {
                                Text("Bugüne dön", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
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
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { masteryPreviewHabitId = leveledItem.habit.id }
                                    .testTag("habit_mastery_level_up_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "${leveledItem.habit.title} artık ${leveledItem.mastery.tier.title}: ${habitMasteryMeaning(leveledItem.mastery.tier)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            viewModel.markHabitMasteryCelebrated(
                                                leveledItem.habit.id,
                                                leveledItem.mastery.tier.level
                                            )
                                        },
                                        modifier = Modifier.testTag("habit_mastery_level_up_dismiss")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Bildirimi kapat",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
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
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("root_promotion_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${prompt.rootHabit.title} oturmaya başladı",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Sıradaki alışkanlığı açmak ister misin: ${prompt.nextQueuedHabit.title}?",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.acceptRootQueuePromotion() },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("root_promotion_accept_btn")
                                        ) {
                                            Text("Onayla")
                                        }
                                        TextButton(
                                            onClick = { viewModel.dismissRootQueuePromotion() },
                                            modifier = Modifier.testTag("root_promotion_dismiss_btn")
                                        ) {
                                            Text("Sonra")
                                        }
                                    }
                                }
                            }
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
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Sıralama Modu",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Tutamaçtan sürükle veya oklarla yerini değiştir.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { isReorderMode = false },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("today_reorder_done_btn")
                                    ) {
                                        Text("Bitti")
                                    }
                                }
                            }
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
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showArchivedHabitsSheet = true
                                }
                                .testTag("today_archived_habits_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Archive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Arşivlenen Alışkanlıklar (${state.archivedHabits.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Geçmişini incele veya tek dokunuşla geri aktif et",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Arşivlenen alışkanlıkları aç",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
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

    numericDialogHabit?.let { targetItem ->
        QuickNumericInputDialog(
            item = targetItem,
            onDismiss = { numericDialogHabit = null },
            onAutoSave = { value, note ->
                viewModel.saveTodayNumericValue(targetItem, value, note)
            }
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
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPastDaysSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Gün Seç (Son 14 Gün)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Geçmiş bir günü seçip alışkanlık kayıtlarını aynı listede düzenleyebilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(state.selectableRecentDays, key = { it }) { day ->
                        val isToday = day == state.todayEpochDay
                        val isSelected = day == state.selectedDateEpochDay
                        val label = when {
                            isToday -> "Bugün · ${LocalDayHelper.formatEpochDayFull(day)}"
                            day == state.todayEpochDay - 1L -> "Dün · ${LocalDayHelper.formatEpochDayFull(day)}"
                            else -> LocalDayHelper.formatEpochDayFull(day)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    viewModel.selectEditingDate(day)
                                    showPastDaysSheet = false
                                }
                                .testTag("past_day_option_$day")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Seçili",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TodayCollapsibleTopBar(
    greetingLabel: String,
    dateLabel: String,
    displayName: String,
    stageLevel: Int,
    photoPath: String,
    photoVersion: Long,
    scrollBehavior: TopAppBarScrollBehavior,
    advancedFeaturesEnabled: Boolean,
    isEditingPastDay: Boolean,
    currentLayoutStyle: HabitLayoutStyle,
    archivedCount: Int,
    canReorder: Boolean,
    isReorderMode: Boolean,
    onAvatarClick: () -> Unit,
    onOpenPastDaysPicker: () -> Unit,
    onOpenArchivedHabits: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenUrge: () -> Unit,
    onSelectLayoutStyle: (HabitLayoutStyle) -> Unit,
    onToggleReorder: () -> Unit
) {
    var showOverflowMenu by remember { mutableStateOf(false) }

    TopAppBar(
        expandedHeight = 64.dp,
        scrollBehavior = scrollBehavior,
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        navigationIcon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .minimumInteractiveComponentSize()
            ) {
                ProfileAvatar(
                    displayName = displayName,
                    photoPath = photoPath,
                    stageLevel = stageLevel,
                    photoVersion = photoVersion,
                    size = 36.dp,
                    onClick = onAvatarClick,
                    modifier = Modifier.testTag("today_header_avatar")
                )
            }
        },
        title = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = greetingLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .graphicsLayer {
                            val f = scrollBehavior.state.collapsedFraction
                                .takeIf { it.isFinite() }
                                ?.coerceIn(0f, 1f) ?: 0f
                            alpha = (1f - f * 1.6f).coerceIn(0f, 1f)
                            translationY = -f * 6.dp.toPx()
                        }
                        .testTag("today_header_greeting")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .graphicsLayer {
                            val f = scrollBehavior.state.collapsedFraction
                                .takeIf { it.isFinite() }
                                ?.coerceIn(0f, 1f) ?: 0f
                            translationY = -f * 4.dp.toPx()
                            alpha = (1f - f * 0.25f).coerceIn(0.75f, 1f)
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenPastDaysPicker)
                        .padding(vertical = 2.dp)
                        .testTag("today_date_picker_btn")
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (isEditingPastDay) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = "Geçmiş gün seç",
                        tint = if (isEditingPastDay) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        },
        actions = {
            FilledTonalButton(
                onClick = onOpenUrge,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(36.dp)
                    .testTag("today_header_urge_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SelfImprovement,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Dürtü",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Box {
                IconButton(
                    onClick = { showOverflowMenu = true },
                    modifier = Modifier.testTag("today_overflow_menu_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Diğer işlemler",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }

                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Ara", fontWeight = FontWeight.Medium) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showOverflowMenu = false
                            onOpenGlobalSearch()
                        },
                        modifier = Modifier.testTag("today_menu_search")
                    )

                    if (canReorder) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isReorderMode) "Sıralamayı bitir" else "Sırala",
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isReorderMode) Icons.Rounded.Check else Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showOverflowMenu = false
                                onToggleReorder()
                            },
                            modifier = Modifier.testTag("today_menu_reorder")
                        )
                    }

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Düzenle (Rutinler)",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showOverflowMenu = false
                            onOpenRoutines()
                        },
                        modifier = Modifier.testTag("today_menu_routines")
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Geçmiş günü düzenle",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showOverflowMenu = false
                            onOpenPastDaysPicker()
                        },
                        modifier = Modifier.testTag("today_menu_past_days")
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (archivedCount > 0) "Arşivlenenler ($archivedCount)" else "Arşivlenenler",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Archive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showOverflowMenu = false
                            onOpenArchivedHabits()
                        },
                        modifier = Modifier.testTag("today_menu_archived_habits")
                    )

                    if (advancedFeaturesEnabled) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        HabitLayoutStyle.entries.forEach { style ->
                            val selected = style == currentLayoutStyle
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = style.displayName,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                trailingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Seçili",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    showOverflowMenu = false
                                    onSelectLayoutStyle(style)
                                },
                                modifier = Modifier.testTag("today_layout_item_${style.name.lowercase()}")
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Yıllık İz Haritası", fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Insights,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showOverflowMenu = false
                                onOpenInsights()
                            },
                            modifier = Modifier.testTag("today_menu_insights")
                        )
                    }
                }
            }
        },
        modifier = Modifier.testTag("today_collapsible_top_bar")
    )
}

@Composable
private fun cardContainerColor(
    cardStyle: CardDesignStyle,
    isDoneToday: Boolean,
    isNoToday: Boolean = false
) = when {
    cardStyle == CardDesignStyle.SOFT_ELEVATED ->
        if (isDoneToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surfaceContainerLowest
    cardStyle == CardDesignStyle.CRISP_OUTLINED -> MaterialTheme.colorScheme.surface
    cardStyle == CardDesignStyle.TONAL_LAYERED ->
        if (isDoneToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surfaceContainer
    else -> MaterialTheme.colorScheme.surfaceContainerLowest
}

@Composable
private fun cardBorder(
    cardStyle: CardDesignStyle,
    isHighlighted: Boolean,
    isDoneToday: Boolean = false,
    isNoToday: Boolean = false
): BorderStroke? = when {
    isHighlighted -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    isDoneToday -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f))
    cardStyle == CardDesignStyle.CRISP_OUTLINED -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
    cardStyle == CardDesignStyle.SOFT_ELEVATED -> BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    else -> null
}

@Composable
private fun cardElevation(cardStyle: CardDesignStyle) = CardDefaults.cardElevation(
    defaultElevation = if (cardStyle == CardDesignStyle.SOFT_ELEVATED) 2.dp else 0.dp
)

/**
 * GORUNUM 1: Detayli Editorial Kart (28 gunluk zincir + buyuk BUGUN kutusu, toparlanma kalkani, Goldilocks)
 */
@Composable
private fun EditorialHabitCard(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    isHighlighted: Boolean,
    onOpenQuickModal: () -> Unit,
    onOpenDetail: () -> Unit,
    onCompletePrimary: () -> Unit,
    onMarkNo: () -> Unit,
    onQuickAdjustNumericValue: (Double) -> Unit,
    onOpenNumericDialog: () -> Unit,
    onCompleteTwoMinute: () -> Unit,
    onUrgeClick: () -> Unit,
    onApplyGoldilocks: (Int) -> Unit
) {
    val isDoneToday = item.todayStatus != null && item.todayStatus != HabitLogStatus.SKIPPED
    val isNoToday = item.todayStatus == HabitLogStatus.SKIPPED
    val isBad = item.habit.type == HabitType.BAD

    val checkBgColor by animateColorAsState(
        targetValue = when {
            isDoneToday && isBad -> MaterialTheme.colorScheme.secondary
            isDoneToday -> MaterialTheme.colorScheme.primary
            isNoToday -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "check_bg"
    )
    val checkIconColor by animateColorAsState(
        targetValue = when {
            isDoneToday && isBad -> MaterialTheme.colorScheme.onSecondary
            isDoneToday -> MaterialTheme.colorScheme.onPrimary
            isNoToday -> MaterialTheme.colorScheme.onError
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "check_icon"
    )

    val mastery = item.mastery
    val palette = resolveHabitMasteryPalette(
        tier = mastery.tier,
        isBad = isBad,
        isNoToday = isNoToday,
        cardStyle = cardStyle
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenQuickModal)
            .testTag("habit_card_${item.habit.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = palette.containerColor),
        border = if (isHighlighted) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(palette.borderWidthDp.dp, palette.borderColor),
        elevation = cardElevation(cardStyle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(checkBgColor)
                        .clickable(onClick = onCompletePrimary)
                        .testTag("habit_toggle_${item.habit.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isDoneToday -> Icons.Rounded.Check
                            isNoToday -> Icons.Rounded.Close
                            else -> HabitIconCatalog.resolveIcon(item.habit.iconKey, item.habit.title, item.habit.type)
                        },
                        contentDescription = when {
                            isDoneToday -> "Tamamlandı"
                            isNoToday -> "Yapılmadı"
                            else -> "Tamamla"
                        },
                        tint = checkIconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (item.identity != null) {
                            Text(
                                text = item.identity.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (item.habit.cueTimeMinute != null) {
                            Text(
                                text = "• ${LocalDayHelper.formatMinuteOfDay(item.habit.cueTimeMinute)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = item.habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val subline = buildString {
                        if (item.habit.targetValue != null) {
                            val t = LocalDayHelper.formatDecimalCompact(item.habit.targetValue)
                            val unit = item.habit.targetUnit
                            if (item.todayMeasuredValue != null) {
                                append("Bugün: ${LocalDayHelper.formatDecimalCompact(item.todayMeasuredValue)} / $t $unit")
                            } else {
                                append("Hedef: ${if (isBad) "≤ " else ""}$t $unit")
                            }
                        } else if (item.stack != null) {
                            append("${item.stack.anchorDescription} sonra")
                        } else if (item.habit.cueLocation.isNotBlank()) {
                            append(item.habit.cueLocation)
                        } else if (isBad && item.habit.avoidanceBenefitLabel.isNotBlank()) {
                            append("Getiri: ${item.habit.avoidanceBenefitLabel}")
                        }
                    }
                    if (subline.isNotBlank()) {
                        Text(
                            text = subline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onOpenDetail)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isBad) Icons.Rounded.Shield else Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Seri",
                            tint = if (isBad) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (isBad) "${item.totalAvoidanceDays}g" else "${item.activeStreakDays}g",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Detayları aç",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (item.todayStatus == HabitLogStatus.TWO_MINUTE && item.todayMeasuredValue == null) {
                        Text(
                            text = "2 dk ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = "Detay & Grafik",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Aliskanlik kademe ozeti: "Su an: X | Zirve: Y | Birikim: Z gun"
            Text(
                text = mastery.summaryLine,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = palette.subtitleColor,
                modifier = Modifier.padding(top = 8.dp)
            )

            // Erime, onarim veya yeniden baslama mesaji (varsa)
            val masteryNotice = mastery.primaryCoachingMessage
            if (masteryNotice != null) {
                Surface(
                    color = if (mastery.isEroding) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = masteryNotice,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (mastery.isEroding) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            AnimatedVisibility(visible = item.isInRecoveryMode) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.today_recovery_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.today_recovery_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = item.goldilocksSuggestion != GoldilocksSuggestion.NONE) {
                val isLevelUp = item.goldilocksSuggestion == GoldilocksSuggestion.LEVEL_UP_4_PERCENT
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isLevelUp) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (isLevelUp) R.string.today_goldilocks_up else R.string.today_goldilocks_down
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                val nextStage = if (isLevelUp) item.habit.currentStageIndex + 1 else 1
                                onApplyGoldilocks(nextStage)
                            }
                        ) {
                            Text(if (isLevelUp) "Artır" else "Kolaylaştır")
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HabitChainCalendar(
                cells = item.chainCells,
                showLegend = true,
                todayStatus = item.todayStatus,
                todayMeasuredValue = item.todayMeasuredValue,
                targetUnit = item.habit.targetUnit,
                isBad = isBad,
                onTodayBoxClick = {
                    if (item.habit.targetValue != null) {
                        onOpenNumericDialog()
                    } else {
                        onCompletePrimary()
                    }
                }
            )

            Spacer(Modifier.height(10.dp))
            if (item.habit.targetValue != null) {
                // Sayisal aliskanliklarda Evet/Hayir yok — dogrudan aninda kaydeden deger kontrolu + kotu aliskanlikta Durtu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isBad) {
                        OutlinedButton(
                            onClick = onUrgeClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("habit_urge_${item.habit.id}")
                        ) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Dürtü", style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        Text(
                            text = if (item.todayMeasuredValue != null) "Bugünkü kayıt:" else "Bugün:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    NumericHabitTodayControl(
                        item = item,
                        onQuickAdjustValue = onQuickAdjustNumericValue,
                        onOpenNumericDialog = onOpenNumericDialog,
                        showLabels = true
                    )
                }
            } else {
                // Evet / Hayir net secimi + 2 dk / Durtu kisayolu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isBad && !isDoneToday && !isNoToday) {
                        val twoMinText = item.habit.twoMinuteVersion.ifBlank {
                            stringResource(R.string.today_two_min_action)
                        }
                        OutlinedButton(
                            onClick = onCompleteTwoMinute,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("habit_two_min_${item.habit.id}"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "2 dk: $twoMinText",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    } else if (isBad) {
                        OutlinedButton(
                            onClick = onUrgeClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("habit_urge_${item.habit.id}"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.today_urge_action))
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }

                    DirectYesNoButtons(
                        habitId = item.habit.id,
                        isBad = isBad,
                        isYes = isDoneToday,
                        isNo = isNoToday,
                        onYes = onCompletePrimary,
                        onNo = onMarkNo,
                        showLabels = true
                    )
                }
            }
        }
    }
}

/**
 * GORUNUM 2: Kompakt Liste (Tek satirda hizli odak + direkt deger veya Evet/Hayir girisi)
 */
@Composable
private fun CompactHabitRow(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    isHighlighted: Boolean,
    onOpenQuickModal: () -> Unit,
    onOpenDetail: () -> Unit,
    onCompletePrimary: () -> Unit,
    onMarkNo: () -> Unit,
    onQuickAdjustNumericValue: (Double) -> Unit,
    onOpenNumericDialog: () -> Unit,
    onCompleteTwoMinute: () -> Unit,
    onUrgeClick: () -> Unit
) {
    val isDoneToday = item.todayStatus != null && item.todayStatus != HabitLogStatus.SKIPPED
    val isNoToday = item.todayStatus == HabitLogStatus.SKIPPED
    val isBad = item.habit.type == HabitType.BAD
    val isNumeric = item.habit.targetValue != null

    val mastery = item.mastery
    val palette = resolveHabitMasteryPalette(
        tier = mastery.tier,
        isBad = isBad,
        isNoToday = isNoToday,
        cardStyle = cardStyle
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenQuickModal)
            .testTag("compact_habit_${item.habit.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = palette.containerColor),
        border = if (isHighlighted) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(palette.borderWidthDp.dp, palette.borderColor),
        elevation = cardElevation(cardStyle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HabitIconBadge(
                iconKey = item.habit.iconKey,
                habitTitle = item.habit.title,
                habitType = item.habit.type,
                isCompleted = isDoneToday,
                size = 36.dp,
                iconSize = 19.dp
            )
            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = item.habit.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                WeekWithTodayBoxStrip(
                    chainCells = item.chainCells,
                    todayStatus = item.todayStatus,
                    todayMeasuredValue = item.todayMeasuredValue,
                    targetUnit = item.habit.targetUnit,
                    isBad = isBad
                )
            }

            Spacer(Modifier.width(8.dp))

            if (isNumeric) {
                NumericHabitTodayControl(
                    item = item,
                    onQuickAdjustValue = onQuickAdjustNumericValue,
                    onOpenNumericDialog = onOpenNumericDialog
                )
            } else {
                DirectYesNoButtons(
                    habitId = item.habit.id,
                    isBad = isBad,
                    isYes = isDoneToday,
                    isNo = isNoToday,
                    onYes = onCompletePrimary,
                    onNo = onMarkNo
                )
            }
        }
    }
}

/**
 * GORUNUM 3: Vitrin Izgara (2 sutunlu Bento kartlari, belirgin BUGUN cubugu ve net durum rozeti)
 */
@Composable
private fun BentoHabitTile(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    onOpenQuickModal: () -> Unit,
    onCompletePrimary: () -> Unit,
    onCompleteTwoMinute: () -> Unit,
    onUrgeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDoneToday = item.todayStatus != null && item.todayStatus != HabitLogStatus.SKIPPED
    val isNoToday = item.todayStatus == HabitLogStatus.SKIPPED
    val isBad = item.habit.type == HabitType.BAD

    val mastery = item.mastery
    val palette = resolveHabitMasteryPalette(
        tier = mastery.tier,
        isBad = isBad,
        isNoToday = isNoToday,
        cardStyle = cardStyle
    )

    Card(
        modifier = modifier
            .clickable(onClick = onOpenQuickModal)
            .testTag("bento_habit_${item.habit.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = palette.containerColor),
        border = BorderStroke(palette.borderWidthDp.dp, palette.borderColor),
        elevation = cardElevation(cardStyle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDoneToday && isBad -> MaterialTheme.colorScheme.secondary
                                isDoneToday -> MaterialTheme.colorScheme.primary
                                isNoToday -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        )
                        .clickable(onClick = onCompletePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isDoneToday -> Icons.Rounded.Check
                            isNoToday -> Icons.Rounded.Close
                            else -> HabitIconCatalog.resolveIcon(item.habit.iconKey, item.habit.title, item.habit.type)
                        },
                        contentDescription = "Tamamla",
                        tint = when {
                            isDoneToday -> MaterialTheme.colorScheme.onPrimary
                            isNoToday -> MaterialTheme.colorScheme.onError
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isBad) "${item.totalAvoidanceDays}g" else "${item.activeStreakDays}g",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isBad) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isBad) "kaçınma" else "seri",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.habit.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.identity?.title ?: (if (isBad) "Kaçınma" else "Kimlik oyu"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 9 gecmis gun kucuk cubuk + 10. gun (BUGUN) daha yuksek ve genis odak kutusu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item.chainCells.takeLast(10).forEach { cell ->
                    val fill = when (cell.state) {
                        ChainCellState.COMPLETED_FULL -> MaterialTheme.colorScheme.primary
                        ChainCellState.COMPLETED_TWO_MIN -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        ChainCellState.AVOIDED -> MaterialTheme.colorScheme.secondary
                        ChainCellState.SKIPPED -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                        ChainCellState.RECOVERY_PROTECTED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                        ChainCellState.EMPTY -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    Box(
                        modifier = Modifier
                            .weight(if (cell.isToday) 2.2f else 1f)
                            .height(if (cell.isToday) 12.dp else 6.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(fill)
                    )
                }
            }

            when {
                item.todayMeasuredValue != null -> {
                    Text(
                        text = "Bugün: ${LocalDayHelper.formatDecimalCompact(item.todayMeasuredValue)} ${item.habit.targetUnit} ✓".trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                item.habit.targetValue != null -> {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenQuickModal)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Değer gir",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                isDoneToday -> {
                    Text(
                        text = if (item.todayStatus == HabitLogStatus.TWO_MINUTE) "Bugün: 2 dk ✓" else "Bugün: Evet ✓",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                isNoToday -> {
                    Text(
                        text = "Bugün: Hayır ✕",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                else -> {
                    Surface(
                        color = if (isBad) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = if (isBad) onUrgeClick else onCompleteTwoMinute)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isBad) Icons.Rounded.SelfImprovement else Icons.Rounded.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (isBad) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isBad) "Dürtü geldi" else "2 dk yap",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isBad) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHabitsCard(
    onCreateHabit: () -> Unit,
    onLoadSampleData: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.today_empty_habits_title),
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "İlk alışkanlığını oluşturarak başla veya örnek verileri yükle.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onLoadSampleData,
                    modifier = Modifier.testTag("empty_load_sample_habits_btn")
                ) {
                    Text("Örnek Veri Yükle")
                }
                Button(
                    onClick = onCreateHabit,
                    modifier = Modifier.testTag("empty_create_habit_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.today_add_habit))
                }
            }
        }
    }
}
