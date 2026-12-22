package com.example.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitIconBadge
import com.example.ui.components.PauseHabitDialog
import com.example.ui.urge.UrgeDelaySheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(
    viewModel: HabitDetailViewModel,
    onNavigateBack: () -> Unit,
    onOpenAwarenessForHabit: (habitId: Long, isUrge: Boolean) -> Unit,
    onOpenInsights: () -> Unit = {},
    personalManifesto: String = "",
    onSavePersonalManifesto: ((String) -> Unit)? = null,
    advancedFeaturesEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    var showEditSheet by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showPermanentDeleteDialog by remember { mutableStateOf(false) }
    var showPauseDialog by remember { mutableStateOf(false) }
    var showUrgeDelaySheet by remember { mutableStateOf(false) }
    var noteEditorTarget by remember { mutableStateOf<Pair<Long, String>?>(null) }
    var pastDayEditorEpochDay by remember { mutableStateOf<Long?>(null) }
    var selectedDetailTab by remember { mutableIntStateOf(0) } // 0: Ozet, 1: Grafikler, 2: Sistem

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeFeedback()
    }

    val detail = state.detail

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (detail != null) {
                            HabitIconBadge(
                                iconKey = detail.habit.iconKey,
                                habitTitle = detail.habit.title,
                                habitType = detail.habit.type,
                                isCompleted = detail.todayLog?.status != null && detail.todayLog.status != HabitLogStatus.SKIPPED,
                                size = 36.dp,
                                iconSize = 19.dp
                            )
                        }
                        Column {
                            Text(
                                text = detail?.habit?.title ?: "Alışkanlık Detayı",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (detail?.identity != null) {
                                Text(
                                    text = detail.identity.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("habit_detail_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri dön"
                        )
                    }
                },
                actions = {
                    if (detail != null) {
                        if (!detail.habit.isArchived) {
                            IconButton(
                                onClick = { showPauseDialog = true },
                                modifier = Modifier.testTag("habit_detail_pause_btn")
                            ) {
                                val paused = detail.habit.isPausedOnEpochDay(LocalDayHelper.todayEpochDay())
                                Icon(
                                    imageVector = Icons.Rounded.BeachAccess,
                                    contentDescription = "Tatil / Ara Modu",
                                    tint = if (paused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { showEditSheet = true },
                            modifier = Modifier.testTag("habit_detail_edit_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Alışkanlığı ve nedenleri düzenle"
                            )
                        }
                        if (detail.habit.isArchived) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.restoreHabit()
                                },
                                modifier = Modifier.testTag("habit_detail_restore_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = "Alışkanlığı arşivden çıkar",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { showPermanentDeleteDialog = true },
                                modifier = Modifier.testTag("habit_detail_delete_permanent_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Alışkanlığı kalıcı olarak sil",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { showArchiveDialog = true },
                                modifier = Modifier.testTag("habit_detail_archive_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Archive,
                                    contentDescription = "Alışkanlığı arşivle"
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (!state.isLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Yükleniyor...", style = MaterialTheme.typography.bodyMedium)
            }
        } else if (detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Bu alışkanlık bulunamadı.", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onNavigateBack) { Text("Geri Dön") }
                }
            }
        } else {
            val isBad = detail.habit.type == HabitType.BAD
            val isNumeric = detail.habit.targetValue != null || detail.numericHistory.isNotEmpty()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (detail.habit.isArchived) {
                        item(key = "archived_banner") {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("habit_detail_archived_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Archive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Bu alışkanlık arşivde",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "Tüm geçmiş kayıtların ve istatistiklerin korunuyor.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f)
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.restoreHabit()
                                        },
                                        modifier = Modifier.testTag("habit_detail_banner_restore_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Restore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Aktif Et")
                                    }
                                }
                            }
                        }
                    }

                    val todayDay = LocalDayHelper.todayEpochDay()
                    if (!detail.habit.isArchived && detail.habit.isPausedOnEpochDay(todayDay)) {
                        item(key = "paused_banner") {
                            val endLabel = detail.habit.pauseEndEpochDay?.let {
                                "${LocalDayHelper.formatEpochDayShort(it)} tarihine kadar"
                            } ?: "süresiz"
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("habit_detail_paused_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BeachAccess,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Tatil / Ara Modunda ($endLabel)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            text = "Bu günlerde puanın, tutarlılığın ve serin korunur.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f)
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.resumeHabit()
                                        },
                                        modifier = Modifier.testTag("habit_detail_resume_btn")
                                    ) {
                                        Text("Devam Et")
                                    }
                                }
                            }
                        }
                    }

                    // 1. SEVIYE, GUC HALKASI & TEMEL KPI OZETI
                    item(key = "hero_kpis") {
                        HabitStrengthHeroCard(detail = detail)
                    }

                    // 2. SADE 3'LU SEKME CUBUGU (Ozet / Grafikler / Sistem)
                    item(key = "detail_tabs") {
                        val tabs = listOf("Özet", "Grafikler", "Sistem")
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("habit_detail_tab_row")
                        ) {
                            tabs.forEachIndexed { idx, label ->
                                SegmentedButton(
                                    selected = selectedDetailTab == idx,
                                    onClick = { selectedDetailTab = idx },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                                    modifier = Modifier.testTag("habit_detail_tab_$idx")
                                ) {
                                    Text(label)
                                }
                            }
                        }
                    }

                    when (selectedDetailTab) {
                        0 -> {
                            // OZET: Bugunku kayit/guncelleme + sigara sayaci + notlar + son kayitlar
                            item(key = "today_quick_log") {
                                TodayQuickLogCard(
                                    detail = detail,
                                    isNumeric = isNumeric,
                                    onTogglePrimary = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.toggleTodayPrimary()
                                    },
                                    onToggleNo = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleTodayNo()
                                    },
                                    onToggleTwoMinute = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleTodayTwoMinute()
                                    },
                                    onSaveNumeric = { value, note ->
                                        viewModel.saveTodayNumericLog(value, note, silent = true)
                                    },
                                    onSaveTodayNote = { note ->
                                        viewModel.saveNoteForDay(LocalDayHelper.todayEpochDay(), note, silent = true)
                                    },
                                    onOpenUrgeAwareness = { showUrgeDelaySheet = true }
                                )
                            }

                            item(key = "past_days_calendar") {
                                InteractiveMonthlyHistoryCard(
                                    habit = detail.habit,
                                    logsByDay = detail.allLogsByDay,
                                    isNumeric = isNumeric,
                                    onSelectDay = { epochDay ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        pastDayEditorEpochDay = epochDay
                                    }
                                )
                            }

                            state.smokingSavings?.let { savings ->
                                item(key = "smoking_savings_mini") {
                                    HabitSmokingSavingsMiniCard(
                                        savings = savings,
                                        onOpenFullInsights = onOpenInsights
                                    )
                                }
                            }

                            item(key = "daily_notes") {
                                DailyNotesSectionCard(
                                    habitLogs = detail.recentLogs,
                                    reflections = state.recentReflections,
                                    unit = detail.habit.targetUnit,
                                    onAddTodayNote = {
                                        noteEditorTarget = LocalDayHelper.todayEpochDay() to (detail.todayLog?.note.orEmpty())
                                    },
                                    onEditDayNote = { epochDay, existingNote ->
                                        noteEditorTarget = epochDay to existingNote
                                    }
                                )
                            }

                            item(key = "recent_logs") {
                                RecentLogsCard(
                                    logs = detail.recentLogs,
                                    unit = detail.habit.targetUnit,
                                    isBadHabit = isBad,
                                    onClickLogForNote = { log ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        pastDayEditorEpochDay = log.dateEpochDay
                                    }
                                )
                            }
                        }

                        1 -> {
                            // GRAFIKLER: Isi haritasi + Guc egrisi + Sayisal grafik + Haftalik ivme + Gun performansi
                            item(key = "heatmap_91") {
                                NinetyDayHeatmapCard(
                                    cells = detail.heatmap91Days,
                                    onClickDay = { epochDay ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        pastDayEditorEpochDay = epochDay
                                    }
                                )
                            }

                            item(key = "score_chart") {
                                HabitScoreTrendChart(
                                    scoreHistory = detail.scoreHistory,
                                    isBadHabit = isBad
                                )
                            }

                            if (detail.numericHistory.isNotEmpty()) {
                                item(key = "numeric_chart") {
                                    NumericProgressChart(
                                        points = detail.numericHistory,
                                        targetValue = detail.habit.targetValue,
                                        unit = detail.habit.targetUnit,
                                        average = detail.numericAverage,
                                        bestValue = detail.numericBest,
                                        isBadHabit = isBad
                                    )
                                }
                            }

                            item(key = "weekly_momentum") {
                                WeeklyMomentumChart(
                                    weeks = detail.weeklyMomentum,
                                    isBadHabit = isBad
                                )
                            }

                            item(key = "weekday_chart") {
                                WeekdayPerformanceChart(
                                    stats = detail.weekdayStats,
                                    strongest = detail.strongestWeekday,
                                    weakest = detail.weakestWeekday,
                                    isBadHabit = isBad
                                )
                            }
                        }

                        else -> {
                            // SISTEM: Odak zamanlayici (Gelismis) + Itici nedenler + 4 Yasa + Farkindalik kayitlari
                            if (advancedFeaturesEnabled) {
                                item(key = "focus_timer") {
                                    HabitFocusTimerCard(
                                        habit = detail.habit,
                                        onCompleteTimerSession = { elapsedMinutes ->
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.logFocusTimerSession(elapsedMinutes)
                                        }
                                    )
                                }
                            }

                            item(key = "driving_reasons") {
                                DrivingReasonsCard(
                                    detail = detail,
                                    onEditClick = { showEditSheet = true }
                                )
                            }

                            item(key = "four_laws_system") {
                                FourLawsSystemCard(
                                    detail = detail,
                                    onSelectStage = viewModel::selectStage,
                                    onEditClick = { showEditSheet = true }
                                )
                            }

                            item(key = "linked_awareness") {
                                LinkedAwarenessCard(
                                    entries = state.linkedAwarenessEntries,
                                    isBadHabit = isBad,
                                    onAddEntry = { onOpenAwarenessForHabit(detail.habit.id, isBad) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    noteEditorTarget?.let { (epochDay, initialNote) ->
        DailyNoteEditorDialog(
            epochDay = epochDay,
            initialNote = initialNote,
            onDismiss = { noteEditorTarget = null },
            onSave = { updatedNote ->
                viewModel.saveNoteForDay(epochDay, updatedNote)
                noteEditorTarget = null
            }
        )
    }

    pastDayEditorEpochDay?.let { targetEpochDay ->
        if (detail != null) {
            val isNumericHabit = detail.habit.targetValue != null || detail.numericHistory.isNotEmpty()
            PastDayEditBottomSheet(
                habit = detail.habit,
                epochDay = targetEpochDay,
                existingLog = detail.allLogsByDay[targetEpochDay],
                isNumeric = isNumericHabit,
                onDismiss = { pastDayEditorEpochDay = null },
                onSaveStatus = { status, note ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.saveDayStatus(targetEpochDay, status, note)
                    pastDayEditorEpochDay = null
                },
                onSaveNumeric = { value, note ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.saveDayNumericLog(targetEpochDay, value, note)
                    pastDayEditorEpochDay = null
                },
                onClearDay = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.clearDayLog(targetEpochDay)
                    pastDayEditorEpochDay = null
                }
            )
        }
    }

    if (showEditSheet && detail != null) {
        HabitEditBottomSheet(
            detail = detail,
            onDismiss = { showEditSheet = false },
            onSave = { draft ->
                viewModel.saveHabitEdits(draft)
                showEditSheet = false
            }
        )
    }

    if (showArchiveDialog && detail != null) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text("Alışkanlığı Arşivle?") },
            text = {
                Text("\"${detail.habit.title}\" aktif bugünkü listeden kaldırılır. Geçmiş verilerin korunur ve Arşivlenen Alışkanlıklar bölümünden istediğin zaman tekrar görüp aktif edebilirsin.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showArchiveDialog = false
                        viewModel.archiveHabit(onNavigateBack)
                    }
                ) {
                    Text("Arşivle")
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showPermanentDeleteDialog && detail != null) {
        AlertDialog(
            onDismissRequest = { showPermanentDeleteDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Kalıcı Olarak Silinsin mi?") },
            text = {
                Text("\"${detail.habit.title}\" ve bu alışkanlığa ait tüm geçmiş kayıtlar kalıcı olarak silinir. Bu işlem geri alınamaz.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPermanentDeleteDialog = false
                        viewModel.deleteHabitPermanently(onNavigateBack)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("habit_detail_confirm_delete_permanent_btn")
                ) {
                    Text("Kalıcı Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermanentDeleteDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showPauseDialog && detail != null) {
        PauseHabitDialog(
            habit = detail.habit,
            onPauseDays = { days ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showPauseDialog = false
                viewModel.pauseHabit(days)
            },
            onResume = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showPauseDialog = false
                viewModel.resumeHabit()
            },
            onDismiss = { showPauseDialog = false }
        )
    }

    if (showUrgeDelaySheet && detail != null) {
        UrgeDelaySheet(
            habitTitle = detail.habit.title,
            commitmentNote = detail.habit.commitmentNote,
            avoidanceBenefit = detail.habit.avoidanceBenefitLabel,
            onDismiss = { showUrgeDelaySheet = false },
            onOvercameUrge = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showUrgeDelaySheet = false
                if (detail.habit.targetValue == null) {
                    viewModel.toggleTodayPrimary()
                }
            },
            onLogUrgeAwareness = {
                showUrgeDelaySheet = false
                onOpenAwarenessForHabit(detail.habit.id, true)
            },
            personalManifesto = personalManifesto,
            onSavePersonalManifesto = onSavePersonalManifesto
        )
    }
}
