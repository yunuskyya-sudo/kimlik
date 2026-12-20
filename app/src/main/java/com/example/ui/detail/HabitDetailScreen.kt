package com.example.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.domain.model.AwarenessEntrySummary
import com.example.domain.model.HabitDetailData
import com.example.domain.model.HabitEditDraft
import com.example.domain.model.LocalDayHelper
import com.example.data.preferences.CardDesignStyle
import com.example.ui.components.HabitIconBadge
import com.example.ui.components.HabitIconPickerSection
import com.example.ui.components.HabitMasteryBadge
import com.example.ui.components.HabitReminderTimesSection
import com.example.ui.components.PauseHabitDialog
import com.example.ui.components.WeekdaySchedulePicker
import com.example.ui.components.resolveHabitMasteryPalette
import com.example.ui.urge.UrgeDelaySheet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

@Composable
private fun HabitStrengthHeroCard(detail: HabitDetailData) {
    val isBad = detail.habit.type == HabitType.BAD
    val mastery = detail.mastery
    val palette = resolveHabitMasteryPalette(
        tier = mastery.tier,
        isBad = isBad,
        isNoToday = false,
        cardStyle = CardDesignStyle.SOFT_ELEVATED
    )
    val ringColor = if (palette.isDarkSurface) {
        palette.titleColor
    } else if (isBad) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val trackColor = if (palette.isDarkSurface) {
        palette.titleColor.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = palette.containerColor),
        border = BorderStroke(palette.borderWidthDp.dp, palette.borderColor)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Dairesel Aliskanlik Gucu Gostergesi
                Box(
                    modifier = Modifier.size(82.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 8.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * (detail.strengthScorePercent / 100f).coerceIn(0f, 1f),
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "%${detail.strengthScorePercent}",
                            style = MaterialTheme.typography.titleLarge,
                            color = ringColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Güç",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtitleColor
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HabitMasteryBadge(
                            mastery = mastery,
                            badgeBg = palette.badgeBg,
                            badgeFg = palette.badgeFg
                        )
                        Text(
                            text = if (isBad) "Bırakma" else "İyi",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.subtitleColor
                        )
                    }

                    Text(
                        text = mastery.summaryLine,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.titleColor
                    )

                    Text(
                        text = if (mastery.nextTier != null) {
                            "${mastery.tier.shortHint} • ${mastery.nextTier.title} için ${mastery.daysToNextTier} gün"
                        } else {
                            "Otomatikleşmiş kimlik alışkanlığı!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.subtitleColor
                    )

                    if (detail.habit.targetValue != null) {
                        Text(
                            text = "Hedef: ${if (isBad) "≤ " else ""}${LocalDayHelper.formatDecimalCompact(detail.habit.targetValue)} ${detail.habit.targetUnit}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.subtitleColor
                        )
                    }

                    mastery.primaryCoachingMessage?.let { notice ->
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (mastery.isEroding) {
                                MaterialTheme.colorScheme.error
                            } else {
                                palette.titleColor
                            }
                        )
                    }

                    if (detail.isInRecoveryMode && mastery.primaryCoachingMessage == null) {
                        Text(
                            text = "Toparlanma Kalkanı aktif: Bugün yaparsan serin korunur!",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            // 4'lu KPI Izgarasi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiBox(
                    icon = if (isBad) Icons.Rounded.Shield else Icons.Rounded.LocalFireDepartment,
                    label = "Mevcut Seri",
                    value = "${detail.currentStreakDays}g",
                    modifier = Modifier.weight(1f)
                )
                KpiBox(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "En Uzun",
                    value = "${detail.longestStreakDays}g",
                    modifier = Modifier.weight(1f)
                )
                KpiBox(
                    icon = Icons.Rounded.CheckCircle,
                    label = "Toplam",
                    value = "${detail.totalCompletions}",
                    modifier = Modifier.weight(1f)
                )
                KpiBox(
                    icon = Icons.Rounded.VerifiedUser,
                    label = "Son 30g",
                    value = "%${detail.last30DaysSuccessPercent}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun KpiBox(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayQuickLogCard(
    detail: HabitDetailData,
    isNumeric: Boolean,
    onTogglePrimary: () -> Unit,
    onToggleNo: () -> Unit,
    onToggleTwoMinute: () -> Unit,
    onSaveNumeric: (Double, String) -> Unit,
    onSaveTodayNote: (String) -> Unit,
    onOpenUrgeAwareness: () -> Unit
) {
    val habit = detail.habit
    val isBad = habit.type == HabitType.BAD
    val todayLog = detail.todayLog
    val isDoneToday = todayLog != null && todayLog.status != HabitLogStatus.SKIPPED
    val isSkippedToday = todayLog?.status == HabitLogStatus.SKIPPED
    val haptic = LocalHapticFeedback.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bugünkü Durum",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = when {
                        isNumeric && todayLog?.measuredValue != null && isSkippedToday -> MaterialTheme.colorScheme.errorContainer
                        isNumeric && todayLog?.measuredValue != null -> MaterialTheme.colorScheme.primaryContainer
                        isDoneToday -> MaterialTheme.colorScheme.primaryContainer
                        isSkippedToday -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = when {
                            isNumeric && todayLog?.measuredValue != null ->
                                "${LocalDayHelper.formatDecimalCompact(todayLog.measuredValue)} ${habit.targetUnit}".trim()
                            isNumeric -> "Değer bekleniyor"
                            todayLog?.status == HabitLogStatus.FULL -> "Tamamlandı"
                            todayLog?.status == HabitLogStatus.AVOIDED -> "Başarıyla Kaçınıldı"
                            todayLog?.status == HabitLogStatus.TWO_MINUTE -> "2 dk Yapıldı"
                            todayLog?.status == HabitLogStatus.SKIPPED -> "Hayır / Yapılmadı"
                            else -> "Bekliyor"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isNumeric && todayLog?.measuredValue != null && isSkippedToday -> MaterialTheme.colorScheme.onErrorContainer
                            isNumeric && todayLog?.measuredValue != null -> MaterialTheme.colorScheme.onPrimaryContainer
                            isDoneToday -> MaterialTheme.colorScheme.onPrimaryContainer
                            isSkippedToday -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (isNumeric) {
                val unit = habit.targetUnit.ifBlank { "adet" }
                val step = if (habit.targetUnit.contains("dakika", ignoreCase = true)) 5.0 else 1.0
                val quickPresets = remember { listOf(5.0, 15.0, 30.0) }

                var valueText by remember(habit.id) {
                    mutableStateOf(
                        todayLog?.measuredValue?.let { LocalDayHelper.formatDecimalCompact(it) }.orEmpty()
                    )
                }
                var noteText by remember(habit.id) { mutableStateOf(todayLog?.note.orEmpty()) }
                var lastSavedPair by remember(habit.id) {
                    mutableStateOf(todayLog?.measuredValue to todayLog?.note.orEmpty().trim())
                }
                var autoSavedIndicator by remember(habit.id) {
                    mutableStateOf(todayLog?.measuredValue != null)
                }

                // Odak zamanlayicisi gibi disaridan guncelleme gelirse esitle
                LaunchedEffect(todayLog?.measuredValue) {
                    val externalVal = todayLog?.measuredValue
                    if (externalVal != null && externalVal != lastSavedPair.first) {
                        valueText = LocalDayHelper.formatDecimalCompact(externalVal)
                        lastSavedPair = externalVal to lastSavedPair.second
                        autoSavedIndicator = true
                    }
                }

                fun persistNumericNow(value: Double, note: String) {
                    val clamped = value.coerceAtLeast(0.0)
                    val cleanNote = note.trim()
                    val pair = clamped to cleanNote
                    if (pair != lastSavedPair) {
                        lastSavedPair = pair
                        autoSavedIndicator = true
                        onSaveNumeric(clamped, cleanNote)
                    }
                }

                // Yazdikca otomatik kaydet (kaydet butonuna gerek yok)
                LaunchedEffect(valueText, noteText) {
                    val parsed = valueText.replace(",", ".").toDoubleOrNull() ?: return@LaunchedEffect
                    val candidate = parsed.coerceAtLeast(0.0) to noteText.trim()
                    if (candidate == lastSavedPair) return@LaunchedEffect
                    delay(280)
                    persistNumericNow(parsed, noteText)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            val current = valueText.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val next = (current - step).coerceAtLeast(0.0)
                            valueText = LocalDayHelper.formatDecimalCompact(next)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            persistNumericNow(next, noteText)
                        },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("habit_detail_numeric_minus_btn")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Azalt")
                    }

                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { valueText = it },
                        label = { Text("Bugünkü değer ($unit)") },
                        placeholder = {
                            habit.targetValue?.let {
                                Text("Hedef: ${if (isBad) "≤ " else ""}${LocalDayHelper.formatDecimalCompact(it)}")
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                valueText.replace(",", ".").toDoubleOrNull()?.let { parsed ->
                                    persistNumericNow(parsed, noteText)
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("habit_detail_numeric_input")
                    )

                    FilledTonalButton(
                        onClick = {
                            val current = valueText.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val next = current + step
                            valueText = LocalDayHelper.formatDecimalCompact(next)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            persistNumericNow(next, noteText)
                        },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("habit_detail_numeric_plus_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Artır")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPresets.forEach { preset ->
                        val label = "${LocalDayHelper.formatDecimalCompact(preset)} $unit"
                        FilterChip(
                            selected = valueText.replace(",", ".").toDoubleOrNull() == preset,
                            onClick = {
                                valueText = LocalDayHelper.formatDecimalCompact(preset)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                persistNumericNow(preset, noteText)
                            },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Bugünkü notun (isteğe bağlı)") },
                    placeholder = { Text("Bugün nasıl geçti?") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_detail_numeric_note_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.testTag("habit_detail_autosave_indicator")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (autoSavedIndicator) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (autoSavedIndicator) "Otomatik kaydedildi" else "Değer girdiğinde otomatik kaydedilir",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (autoSavedIndicator) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isBad) {
                        OutlinedButton(
                            onClick = onOpenUrgeAwareness,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Dürtü")
                        }
                    }
                }
            } else {
                var quickNote by remember(habit.id) { mutableStateOf(todayLog?.note.orEmpty()) }
                var lastSavedNote by remember(habit.id) { mutableStateOf(todayLog?.note.orEmpty().trim()) }
                var noteAutoSaved by remember(habit.id) { mutableStateOf(false) }

                LaunchedEffect(todayLog?.note) {
                    val external = todayLog?.note.orEmpty().trim()
                    if (external != lastSavedNote) {
                        quickNote = todayLog?.note.orEmpty()
                        lastSavedNote = external
                    }
                }

                LaunchedEffect(quickNote) {
                    val clean = quickNote.trim()
                    if (clean == lastSavedNote) return@LaunchedEffect
                    delay(400)
                    lastSavedNote = clean
                    noteAutoSaved = true
                    onSaveTodayNote(clean)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTogglePrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("habit_detail_primary_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDoneToday) Icons.Rounded.Check else if (isBad) Icons.Rounded.Shield else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                isDoneToday -> "Evet ✓"
                                isBad -> "Kaçındım"
                                else -> "Evet"
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleNo,
                        modifier = Modifier.testTag("habit_detail_no_toggle")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hayır")
                    }

                    if (!isBad && !isDoneToday) {
                        OutlinedButton(
                            onClick = onToggleTwoMinute,
                            modifier = Modifier.testTag("habit_detail_two_min_toggle")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("2dk")
                        }
                    } else if (isBad) {
                        OutlinedButton(onClick = onOpenUrgeAwareness) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Evet/Hayir aliskanliklari icin otomatik kaydedilen gunluk not alani
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = quickNote,
                        onValueChange = { quickNote = it },
                        label = { Text("Bugünkü günlük notun") },
                        placeholder = { Text("Bugün nasıl hissettin, ne kolaylaştırdı?") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val clean = quickNote.trim()
                                if (clean != lastSavedNote) {
                                    lastSavedNote = clean
                                    noteAutoSaved = true
                                    onSaveTodayNote(clean)
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("habit_detail_yesno_note_input")
                    )
                    Text(
                        text = if (noteAutoSaved) "✓ Not otomatik kaydedildi" else "Yazdıkça otomatik kaydedilir",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (noteAutoSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DrivingReasonsCard(
    detail: HabitDetailData,
    onEditClick: () -> Unit
) {
    val habit = detail.habit

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_detail_driving_reasons_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Beni Bu Alışkanlığa İten Şeyler",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(onClick = onEditClick) {
                    Text("Düzenle")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Neden Yapıyorum? (Temel İtici Güç)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = habit.drivingReasons.ifBlank {
                            "Bu alışkanlığı neden istediğini, sana ne kazandıracağını buraya yaz. Zor anlarda bu not seni yeniden harekete geçirir."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Zorlandığımda / Engel Çıktığında Planım",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = habit.obstaclePlan.ifBlank {
                            "Yorgun, stresli veya isteksiz olduğunda uygulayacağın acil B planını ekle."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (habit.avoidanceBenefitLabel.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Kazanım: ${habit.avoidanceBenefitLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FourLawsSystemCard(
    detail: HabitDetailData,
    onSelectStage: (Int) -> Unit,
    onEditClick: () -> Unit
) {
    val habit = detail.habit

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_detail_four_laws_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Atomik 4 Yasa Sistemi",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onEditClick) { Text("Düzenle") }
            }

            LawDetailRow(
                number = "1",
                title = "Görünür Kıl (Tetikleyici & Ortam)",
                body = listOfNotNull(
                    habit.cueTimeMinute?.let { "Saat: ${LocalDayHelper.formatMinuteOfDay(it)}" },
                    habit.cueLocation.takeIf { it.isNotBlank() },
                    detail.stack?.anchorDescription?.let { "Zincir: $it sonra" },
                    habit.triggerEnvironmentNote.takeIf { it.isNotBlank() }
                ).joinToString(" • ").ifBlank { "Henüz tetikleyici konum/zaman eklenmedi." }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            LawDetailRow(
                number = "2",
                title = "Çekici Kıl (Cazibe & Ritüel)",
                body = listOfNotNull(
                    habit.temptationBundle.takeIf { it.isNotBlank() },
                    habit.motivationRitual.takeIf { it.isNotBlank() }
                ).joinToString(" • ").ifBlank { "Sevdiğin bir şeyle eşleştirerek alışkanlığı cazip hale getir." }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            LawDetailRow(
                number = "3",
                title = "Kolaylaştır (2 Dakika Kuralı)",
                body = habit.twoMinuteVersion.ifBlank { "Sadece 2 dakikalık en küçük başlangıç adımını tanımla." }
            )

            if (detail.stages.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Şekillendirme Safhası (Aktif: ${habit.currentStageIndex}. Safha)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    detail.stages.forEach { stage ->
                        val active = stage.stageOrder == habit.currentStageIndex
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium,
                            border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectStage(stage.stageOrder) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${stage.stageOrder}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stage.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stage.actionDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            LawDetailRow(
                number = "4",
                title = "Tatmin Edici Kıl (Ödül & Taahhüt)",
                body = listOfNotNull(
                    habit.microRewardText.takeIf { it.isNotBlank() }?.let { "Ödül: $it" },
                    habit.commitmentNote.takeIf { it.isNotBlank() }?.let { "Taahhüt: $it" },
                    detail.contract?.partnerName?.takeIf { it.isNotBlank() }?.let { "Sorumluluk Ortağı: $it" }
                ).joinToString("\n").ifBlank { "Tamamladıktan sonra kendine vereceğin küçük ödülü belirle." }
            )
        }
    }
}

@Composable
private fun LawDetailRow(number: String, title: String, body: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkedAwarenessCard(
    entries: List<AwarenessEntrySummary>,
    isBadHabit: Boolean,
    onAddEntry: () -> Unit
) {
    val timeFormatter = remember { SimpleDateFormat("d MMM, HH:mm", Locale("tr", "TR")) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_detail_awareness_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Bağlı Farkındalık & Tetikleyiciler",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (entries.isEmpty()) {
                Text(
                    text = if (isBadHabit) {
                        "Bu alışkanlığa dair dürtü veya tetikleyici anları kaydettiğinde, seni neyin tetiklediğini burada netçe görebileceksin."
                    } else {
                        "Bu alışkanlık sırasında veya öncesinde ne hissettiğini kaydetmek için farkındalık notu ekleyebilirsin."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                entries.take(5).forEach { entry ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = timeFormatter.format(Date(entry.createdAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (entry.isUrgeTriggered) {
                                    Text(
                                        text = "Dürtü Anı",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            if (entry.activityLabel.isNotBlank()) {
                                Text(
                                    text = "Ne yapıyordum: ${entry.activityLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (entry.emotions.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    entry.emotions.forEach { em ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = MaterialTheme.shapes.small
                                        ) {
                                            Text(
                                                text = "${em.name} ${em.intensity}/10",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (entry.thoughtLabel.isNotBlank()) {
                                Text(
                                    text = "Düşünce: ${entry.thoughtLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = onAddEntry,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_detail_add_awareness_btn")
            ) {
                Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isBadHabit) "Tetikleyici / Dürtü Farkındalık Kaydı Ekle" else "Bu Alışkanlık İçin Farkındalık Kaydı Ekle")
            }
        }
    }
}

@Composable
private fun DailyNotesSectionCard(
    habitLogs: List<HabitLogEntity>,
    reflections: List<ReflectionNoteEntity>,
    unit: String,
    onAddTodayNote: () -> Unit,
    onEditDayNote: (epochDay: Long, existingNote: String) -> Unit
) {
    val notedLogs = remember(habitLogs) { habitLogs.filter { it.note.isNotBlank() } }
    var showGeneralReflections by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_detail_daily_notes_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Günlük Notlarım",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(
                    onClick = onAddTodayNote,
                    modifier = Modifier.testTag("habit_detail_add_today_note_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Not Ekle")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showGeneralReflections,
                    onClick = { showGeneralReflections = false },
                    label = { Text("Bu Alışkanlık (${notedLogs.size})") }
                )
                FilterChip(
                    selected = showGeneralReflections,
                    onClick = { showGeneralReflections = true },
                    label = { Text("Günün Genel Notları (${reflections.size})") }
                )
            }

            if (!showGeneralReflections) {
                if (notedLogs.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Bu alışkanlık için henüz günlük not eklemedin. Bugüne not eklemek veya geçmiş bir güne tıklayıp not düşmek için yukarıdaki 'Not Ekle' butonunu kullanabilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    notedLogs.take(15).forEach { log ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditDayNote(log.dateEpochDay, log.note) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = LocalDayHelper.formatEpochDayShort(log.dateEpochDay),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val statusChip = when {
                                        log.measuredValue != null -> "${LocalDayHelper.formatDecimalCompact(log.measuredValue)} ${unit.ifBlank { "" }}".trim()
                                        log.status == HabitLogStatus.FULL -> "Tamamlandı"
                                        log.status == HabitLogStatus.AVOIDED -> "Kaçınıldı"
                                        log.status == HabitLogStatus.TWO_MINUTE -> "2 dk"
                                        else -> "Not"
                                    }
                                    Text(
                                        text = statusChip,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = log.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
                if (reflections.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Farkındalık sekmesinde 'Günde Bir Satır' yansıma notu yazdığında tüm gün notların burada da görünür.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    reflections.take(15).forEach { ref ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = LocalDayHelper.formatEpochDayShort(ref.dateEpochDay),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = ref.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyNoteEditorDialog(
    epochDay: Long,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember(epochDay, initialNote) { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${LocalDayHelper.formatEpochDayShort(epochDay)} • Günlük Not",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Günlük notun") },
                placeholder = { Text("Bugün seni ne etkiledi, neyi fark ettin?") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_note_editor_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                modifier = Modifier.testTag("daily_note_editor_save_btn")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@Composable
private fun RecentLogsCard(
    logs: List<HabitLogEntity>,
    unit: String,
    isBadHabit: Boolean,
    onClickLogForNote: (HabitLogEntity) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val shown = if (expanded) logs else logs.take(10)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_detail_recent_logs"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Geçmiş Günlük Kayıtlar (${logs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Herhangi bir güne dokunarak durumu, değeri veya günlük notu düzenleyebilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (shown.isEmpty()) {
                Text(
                    text = "Henüz kayıtlı geçmiş bulunmuyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                shown.forEachIndexed { idx, log ->
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onClickLogForNote(log) }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = LocalDayHelper.formatEpochDayShort(log.dateEpochDay),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (log.note.isNotBlank()) {
                                Text(
                                    text = log.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "+ Not ekle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                )
                            }
                        }

                        val badgeText = when {
                            log.measuredValue != null -> "${LocalDayHelper.formatDecimalCompact(log.measuredValue)} ${unit.ifBlank { "" }}".trim()
                            log.status == HabitLogStatus.FULL -> "Tamamlandı"
                            log.status == HabitLogStatus.AVOIDED -> "Kaçınıldı"
                            log.status == HabitLogStatus.TWO_MINUTE -> "2 dk"
                            else -> "Yapılmadı"
                        }
                        val positive = log.status == HabitLogStatus.FULL || log.status == HabitLogStatus.AVOIDED
                        val partial = log.status == HabitLogStatus.TWO_MINUTE
                        Surface(
                            color = when {
                                positive -> MaterialTheme.colorScheme.primaryContainer
                                partial -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    positive -> MaterialTheme.colorScheme.onPrimaryContainer
                                    partial -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (logs.size > 10) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(if (expanded) "Daha az göster" else "Tümünü göster (${logs.size})")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitEditBottomSheet(
    detail: HabitDetailData,
    onDismiss: () -> Unit,
    onSave: (HabitEditDraft) -> Unit
) {
    val habit = detail.habit
    var title by remember { mutableStateOf(habit.title) }
    var promptQuestion by remember { mutableStateOf(habit.promptQuestion) }
    var drivingReasons by remember { mutableStateOf(habit.drivingReasons) }
    var obstaclePlan by remember { mutableStateOf(habit.obstaclePlan) }
    var cueLocation by remember { mutableStateOf(habit.cueLocation) }
    var triggerEnv by remember { mutableStateOf(habit.triggerEnvironmentNote) }
    var temptationBundle by remember { mutableStateOf(habit.temptationBundle) }
    var motivationRitual by remember { mutableStateOf(habit.motivationRitual) }
    var avoidanceBenefit by remember { mutableStateOf(habit.avoidanceBenefitLabel) }
    var twoMinute by remember { mutableStateOf(habit.twoMinuteVersion) }
    var commitmentNote by remember { mutableStateOf(habit.commitmentNote) }
    var microReward by remember { mutableStateOf(habit.microRewardText) }
    var targetValStr by remember { mutableStateOf(habit.targetValue?.let { LocalDayHelper.formatDecimalCompact(it) }.orEmpty()) }
    var targetUnit by remember { mutableStateOf(habit.targetUnit) }
    var activeDaysMask by remember {
        mutableIntStateOf(
            habit.activeDaysMask.takeIf { (it and com.example.data.local.entity.HabitEntity.ALL_DAYS_MASK) != 0 }
                ?: com.example.data.local.entity.HabitEntity.ALL_DAYS_MASK
        )
    }
    var selectedIconKey by remember { mutableStateOf(habit.iconKey) }
    var selectedColorKey by remember { mutableStateOf(habit.colorKey) }
    val initialReminderMinutes = remember(detail.reminderSchedule) {
        detail.reminderSchedule?.fixedMinutesCsv
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it in 0..1439 }
            ?.distinct()
            ?.sorted()
            ?: listOfNotNull(habit.cueTimeMinute)
    }
    var reminderEnabled by remember(detail.reminderSchedule) {
        mutableStateOf(detail.reminderSchedule?.isEnabled == true && initialReminderMinutes.isNotEmpty())
    }
    var reminderMinutes by remember(detail.reminderSchedule) {
        mutableStateOf(initialReminderMinutes)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Alışkanlık Detaylarını Düzenle",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            HabitIconPickerSection(
                selectedKey = selectedIconKey,
                habitTitle = title,
                habitType = habit.type,
                onSelectKey = { selectedIconKey = it }
            )

            com.example.ui.components.HabitColorPickerSection(
                selectedKey = selectedColorKey,
                onSelectKey = { selectedColorKey = it }
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Alışkanlık Adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = promptQuestion,
                onValueChange = { promptQuestion = it },
                label = { Text("Kendine Sorduğun Günlük Soru") },
                placeholder = { Text("Örn. Bugün kitap okudun mu?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = drivingReasons,
                onValueChange = { drivingReasons = it },
                label = { Text("Beni Bu Alışkanlığa İten Şeyler (Nedenlerim)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = obstaclePlan,
                onValueChange = { obstaclePlan = it },
                label = { Text("Zorlandığımda B Planım (Engel Planı)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = targetValStr,
                    onValueChange = { targetValStr = it },
                    label = { Text("Sayısal Hedef") },
                    placeholder = { Text("Örn. 30") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetUnit,
                    onValueChange = { targetUnit = it },
                    label = { Text("Birim") },
                    placeholder = { Text("dk / adet") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            WeekdaySchedulePicker(
                activeDaysMask = activeDaysMask,
                onMaskChanged = { activeDaysMask = it }
            )

            val parsedTargetLive = targetValStr.replace(",", ".").toDoubleOrNull()?.takeIf { it >= 0.0 }
            if (habit.type == HabitType.GOOD || parsedTargetLive != null) {
                HabitReminderTimesSection(
                    enabled = reminderEnabled,
                    selectedMinutes = reminderMinutes,
                    activeDaysMask = activeDaysMask,
                    onEnabledChange = { reminderEnabled = it },
                    onTimesChange = { reminderMinutes = it },
                    onDaysMaskChange = { activeDaysMask = it },
                    showWeekdayPicker = false
                )
            }

            OutlinedTextField(
                value = cueLocation,
                onValueChange = { cueLocation = it },
                label = { Text("1. Yasa • Tetikleyici Konum / Zaman") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = temptationBundle,
                onValueChange = { temptationBundle = it },
                label = { Text("2. Yasa • Cazibe Paketi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = twoMinute,
                onValueChange = { twoMinute = it },
                label = { Text("3. Yasa • 2 Dakikalık Kolay Versiyon") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = microReward,
                onValueChange = { microReward = it },
                label = { Text("4. Yasa • Mikro Ödül") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = commitmentNote,
                onValueChange = { commitmentNote = it },
                label = { Text("Taahhüt / Dürtü Notu") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) { Text("Vazgeç") }
                Button(
                    onClick = {
                        val parsedTarget = targetValStr.replace(",", ".").toDoubleOrNull()?.takeIf { it >= 0.0 }
                        val canRemind = habit.type == HabitType.GOOD || parsedTarget != null
                        onSave(
                            HabitEditDraft(
                                title = title,
                                promptQuestion = promptQuestion,
                                drivingReasons = drivingReasons,
                                obstaclePlan = obstaclePlan,
                                cueLocation = cueLocation,
                                triggerEnvironmentNote = triggerEnv,
                                temptationBundle = temptationBundle,
                                motivationRitual = motivationRitual,
                                avoidanceBenefitLabel = avoidanceBenefit,
                                twoMinuteVersion = twoMinute,
                                commitmentNote = commitmentNote,
                                microRewardText = microReward,
                                targetValue = parsedTarget,
                                targetUnit = targetUnit,
                                frequencyPerWeek = Integer.bitCount(activeDaysMask and com.example.data.local.entity.HabitEntity.ALL_DAYS_MASK).coerceIn(1, 7),
                                iconKey = selectedIconKey,
                                colorKey = selectedColorKey,
                                activeDaysMask = activeDaysMask,
                                reminderEnabled = canRemind && reminderEnabled && reminderMinutes.isNotEmpty(),
                                reminderTimesMinutes = if (canRemind && reminderEnabled) reminderMinutes else emptyList(),
                                reminderDaysMask = activeDaysMask
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("habit_edit_save_btn")
                ) { Text("Kaydet") }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
