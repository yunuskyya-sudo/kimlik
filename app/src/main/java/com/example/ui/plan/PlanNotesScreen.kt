package com.example.ui.plan

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.DailyPlanTaskEntity
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.domain.model.GoalProgressEngine
import com.example.domain.model.LocalDayHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NOTE_CATEGORIES = listOf(
    "Kriz & Kontrol",
    "Rahip Modu",
    "Zihin & Dopamin",
    "Alışkanlık & Sistem",
    "Karakter & Çerçeve",
    "Saha & İletişim",
    "Kişisel Teşhis",
    "Plan",
    "Kitap",
    "Fikir",
    "Kişisel",
    "Genel"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanNotesScreen(
    viewModel: PlanNotesViewModel,
    advancedFeaturesEnabled: Boolean = false,
    onOpenAwareness: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val effectiveTab = if (advancedFeaturesEnabled) state.activeTab else PlanNotesTab.NOTES
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val exportNotesCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportNotesExcelToUri(context, uri)
        }
    }
    val importNotesDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importNotesExcelFromUri(context, uri)
    }
    val importNotesGetContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.importNotesExcelFromUri(context, uri)
    }
    val importNotesChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = com.example.ui.settings.SafeFilePickerHelper.extractUriFromResult(result.data)
        if (uri != null) {
            viewModel.importNotesExcelFromUri(context, uri)
        }
    }

    var showPasteNotesCsvDialog by remember { mutableStateOf(false) }
    var readingNote by remember { mutableStateOf<PersonalNoteEntity?>(null) }
    var editingNote by remember { mutableStateOf<PersonalNoteEntity?>(null) }
    var showNoteSheet by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var showGoalSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeFeedback()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            when (effectiveTab) {
                PlanNotesTab.NOTES -> {
                    FloatingActionButton(
                        onClick = {
                            editingNote = null
                            showNoteSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("plan_new_note_fab")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Yeni not oluştur")
                    }
                }

                PlanNotesTab.GOALS -> {
                    FloatingActionButton(
                        onClick = {
                            editingGoal = null
                            showGoalSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("plan_new_goal_fab")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Yeni hedef oluştur")
                    }
                }

                else -> Unit
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (advancedFeaturesEnabled) "Çevrimdışı Çalışma Alanın" else "Notlar ve Farkındalık",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (advancedFeaturesEnabled) "Plan & Not" else "Notlar",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = if (advancedFeaturesEnabled) {
                                when (effectiveTab) {
                                    PlanNotesTab.DAILY_PLAN -> "${state.completedTasksCount}/${state.totalTasksCount} Görev · ${state.completedBlocksCount}/5 Blok"
                                    PlanNotesTab.GOALS -> "${state.activeGoalsCount} Aktif Hedef"
                                    PlanNotesTab.NOTES -> "${state.allNotes.size} Not"
                                }
                            } else {
                                "${state.allNotes.size} Not · ${state.awarenessEntries.size} Kayıt"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                if (advancedFeaturesEnabled) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = state.activeTab == PlanNotesTab.DAILY_PLAN,
                            onClick = { viewModel.selectTab(PlanNotesTab.DAILY_PLAN) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                            icon = {},
                            modifier = Modifier.testTag("tab_daily_plan")
                        ) {
                            Text(
                                text = "Plan",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SegmentedButton(
                            selected = state.activeTab == PlanNotesTab.GOALS,
                            onClick = { viewModel.selectTab(PlanNotesTab.GOALS) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                            icon = {},
                            modifier = Modifier.testTag("tab_goals")
                        ) {
                            Text(
                                text = "Hedefler",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SegmentedButton(
                            selected = state.activeTab == PlanNotesTab.NOTES,
                            onClick = { viewModel.selectTab(PlanNotesTab.NOTES) },
                            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                            icon = {},
                            modifier = Modifier.testTag("tab_personal_notes")
                        ) {
                            Text(
                                text = "Notlar",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            when (effectiveTab) {
                PlanNotesTab.DAILY_PLAN -> {
                    DailyPlanContent(
                        state = state,
                        onSelectDayOffset = viewModel::selectDayOffset,
                        onAddTask = { title, isTop ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.addTask(title, isTop)
                        },
                        onToggleTask = { task ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleTask(task)
                        },
                        onDeleteTask = viewModel::deleteTask,
                        onMarkDayPlanned = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.markDayPlannedHabit()
                        },
                        onToggleDailyBlock = { bitIndex ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.toggleDailyBlock(bitIndex)
                        }
                    )
                }

                PlanNotesTab.GOALS -> {
                    GoalsTabContent(
                        state = state,
                        onSelectTimeframeFilter = viewModel::selectGoalTimeframeFilter,
                        onSetShowCompleted = viewModel::setShowCompletedGoals,
                        onOpenNewGoal = {
                            editingGoal = null
                            showGoalSheet = true
                        },
                        onEditGoal = { goal ->
                            editingGoal = goal
                            showGoalSheet = true
                        },
                        onApplyQuickTemplate = { tpl ->
                            val (startDay, endDay) = GoalProgressEngine.defaultPeriodBounds(tpl.timeframe)
                            viewModel.saveGoal(
                                existing = null,
                                title = tpl.title,
                                motivationNote = tpl.motivation,
                                timeframe = tpl.timeframe,
                                metricMode = tpl.metricMode,
                                linkedHabitId = tpl.linkedHabitId,
                                targetValue = tpl.targetValue,
                                unit = tpl.unit,
                                startEpochDay = startDay,
                                endEpochDay = endDay
                            )
                        },
                        onAdjustManualProgress = viewModel::adjustManualGoalProgress,
                        onToggleGoalCompleted = viewModel::toggleGoalCompleted
                    )
                }

                PlanNotesTab.NOTES -> {
                    PersonalNotesContent(
                        state = state,
                        advancedFeaturesEnabled = advancedFeaturesEnabled,
                        onSelectUnifiedFilter = viewModel::selectUnifiedNotesFilter,
                        onOpenAwareness = onOpenAwareness,
                        onDeleteAwareness = viewModel::deleteAwarenessEntry,
                        onSearchChanged = viewModel::updateSearchQuery,
                        onSelectCategory = viewModel::selectCategory,
                        onOpenNote = { note ->
                            readingNote = note
                        },
                        onCreateNote = {
                            editingNote = null
                            showNoteSheet = true
                        },
                        onTogglePin = viewModel::toggleNotePinned,
                        onDeleteNote = viewModel::deleteNote,
                        onExportNotesExcel = {
                            com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
                            val saveErr = runCatching {
                                exportNotesCsvLauncher.launch(
                                    com.example.domain.export.NotesExcelManager.suggestedFileName()
                                )
                            }.exceptionOrNull()
                            if (saveErr != null) {
                                android.util.Log.e(
                                    com.example.ui.settings.SafeFilePickerHelper.LOG_TAG,
                                    "[PlanNotesScreen] CreateDocument basarisiz: ${saveErr.javaClass.simpleName}: ${saveErr.message}",
                                    saveErr
                                )
                                viewModel.shareNotesExcel(context)
                            }
                        },
                        onImportNotesExcel = {
                            com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
                            val errorMsg = com.example.ui.settings.SafeFilePickerHelper.launchThreeStepPicker(
                                openDocumentLauncher = { importNotesDocumentLauncher.launch(arrayOf("*/*")) },
                                getContentLauncher = { importNotesGetContentLauncher.launch("*/*") },
                                chooserLauncher = {
                                    importNotesChooserLauncher.launch(
                                        com.example.ui.settings.SafeFilePickerHelper.buildChooserIntent("Dosya seç")
                                    )
                                },
                                sourceName = "PlanNotesScreen"
                            )
                            if (errorMsg != null) {
                                scope.launch { snackbarHostState.showSnackbar(errorMsg) }
                                showPasteNotesCsvDialog = true
                            }
                        },
                        onShareNotesExcel = {
                            com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
                            viewModel.shareNotesExcel(context)
                        }
                    )
                }
            }
        }
    }

    if (showPasteNotesCsvDialog) {
        var pastedCsv by remember { mutableStateOf("") }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showPasteNotesCsvDialog = false },
            title = { Text("Notları Metin / CSV Olarak Yükle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Dosya penceresi bu ortamda açılmadı. Notlarını aşağıdaki alana CSV biçiminde (Başlık;İçerik) veya panodan yapıştırarak hemen yükleyebilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                            val clip = cm?.primaryClip?.takeIf { it.itemCount > 0 }
                                ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (clip.isNotBlank()) pastedCsv = clip
                        }
                    ) {
                        Text("Panodan Yapıştır")
                    }
                    OutlinedTextField(
                        value = pastedCsv,
                        onValueChange = { pastedCsv = it },
                        placeholder = { Text("Başlık;İçerik\nSabah İlkem;Güne sakin başla.") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.importNotesFromPastedCsv(pastedCsv)
                        showPasteNotesCsvDialog = false
                    },
                    enabled = pastedCsv.isNotBlank()
                ) {
                    Text("Notları Yükle")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteNotesCsvDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    readingNote?.let { activeNote ->
        // Veritabanindan canli guncel halini al (sabitleme / duzenleme aninda yansisin)
        val latest = state.allNotes.firstOrNull { it.id == activeNote.id } ?: activeNote
        NoteReaderBottomSheet(
            note = latest,
            onDismiss = { readingNote = null },
            onTogglePin = { viewModel.toggleNotePinned(latest) },
            onEdit = {
                readingNote = null
                editingNote = latest
                showNoteSheet = true
            },
            onDelete = {
                viewModel.deleteNote(latest.id)
                readingNote = null
            }
        )
    }

    if (showNoteSheet) {
        NoteEditorBottomSheet(
            existing = editingNote,
            onDismiss = { showNoteSheet = false },
            onSave = { title, content, category, isPinned ->
                viewModel.saveNote(editingNote, title, content, category, isPinned)
                showNoteSheet = false
            },
            onDelete = editingNote?.let { note ->
                {
                    viewModel.deleteNote(note.id)
                    showNoteSheet = false
                }
            }
        )
    }

    if (showGoalSheet) {
        GoalEditorBottomSheet(
            existing = editingGoal,
            activeHabits = state.activeHabitsForGoals,
            onDismiss = { showGoalSheet = false },
            onSave = { title, motivationNote, timeframe, metricMode, linkedHabitId, targetValue, unit, startEpochDay, endEpochDay ->
                viewModel.saveGoal(
                    existing = editingGoal,
                    title = title,
                    motivationNote = motivationNote,
                    timeframe = timeframe,
                    metricMode = metricMode,
                    linkedHabitId = linkedHabitId,
                    targetValue = targetValue,
                    unit = unit,
                    startEpochDay = startEpochDay,
                    endEpochDay = endEpochDay
                )
                showGoalSheet = false
            },
            onDelete = editingGoal?.let { goal ->
                {
                    viewModel.deleteGoal(goal.id)
                    showGoalSheet = false
                }
            }
        )
    }
}

@Composable
private fun DailyPlanContent(
    state: PlanNotesUiState,
    onSelectDayOffset: (Int) -> Unit,
    onAddTask: (String, Boolean) -> Unit,
    onToggleTask: (DailyPlanTaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onMarkDayPlanned: () -> Unit,
    onToggleDailyBlock: (Int) -> Unit
) {
    var priorityInput by remember { mutableStateOf("") }
    var extraTaskInput by remember { mutableStateOf("") }

    val progress = if (state.totalTasksCount > 0) {
        state.completedTasksCount.toFloat() / state.totalTasksCount.toFloat()
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Gun secici: Dun / Bugun / Yarin
        item(key = "day_selector") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(-1 to "Dün", 0 to "Bugün", 1 to "Yarın").forEach { (offset, label) ->
                    FilterChip(
                        selected = state.selectedDayOffset == offset,
                        onClick = { onSelectDayOffset(offset) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("plan_day_chip_$offset")
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = LocalDayHelper.formatEpochDayShort(state.selectedEpochDay),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Gunluk ilerleme & Günü Planladim Aliskanlik Senkronizasyon Karti
        item(key = "plan_progress_banner") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Günün Net Planı",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (state.totalTasksCount == 0) {
                                    "En önemli 3 önceliğini yaz; zihinsel dağınıklığı sabah bitir."
                                } else {
                                    "${state.completedTasksCount} / ${state.totalTasksCount} görev tamamlandı"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (state.selectedDayOffset == 0) {
                            FilledTonalButton(
                                onClick = onMarkDayPlanned,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("mark_day_planned_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TaskAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Planladım ✓", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    if (state.totalTasksCount > 0) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    }
                }
            }
        }

        // BOLUM 1: GUNUN 3 ANA ONCELIGI
        item(key = "top_3_card") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Günün 3 Ana Önceliği",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${state.topPriorities.size}/3",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (state.topPriorities.isEmpty()) {
                        Text(
                            text = "Bugün mutlaka bitirmek istediğin en önemli 3 işi ekle.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.topPriorities.forEachIndexed { idx, task ->
                            PlanTaskRow(
                                task = task,
                                indexBadge = idx + 1,
                                onToggle = { onToggleTask(task) },
                                onDelete = { onDeleteTask(task.id) }
                            )
                            if (idx < state.topPriorities.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }

                    if (state.topPriorities.size < 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = priorityInput,
                                onValueChange = { priorityInput = it },
                                placeholder = { Text("${state.topPriorities.size + 1}. ana önceliğin...") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (priorityInput.isNotBlank()) {
                                            onAddTask(priorityInput, true)
                                            priorityInput = ""
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("top_priority_input")
                            )
                            FilledTonalIconButton(
                                onClick = {
                                    if (priorityInput.isNotBlank()) {
                                        onAddTask(priorityInput, true)
                                        priorityInput = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("add_top_priority_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Ana öncelik ekle")
                            }
                        }
                    }
                }
            }
        }

        // BOLUM 2: GUNLUK SAATLIK BLOK SABLONU (Plan icinde canli takip)
        item(key = "daily_time_blocks_card") {
            DailyTimeBlocksCard(
                blocksMask = state.todayDailyBlocksMask,
                completedCount = state.completedBlocksCount,
                onToggleBlock = onToggleDailyBlock
            )
        }

        // BOLUM 3: DIGER GOREVLER & KONTROL LISTESI
        item(key = "other_tasks_card") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Diğer Görevler & Kontrol Listesi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (state.otherTasks.isEmpty()) {
                        Text(
                            text = "Küçük işleri, hatırlatmaları veya gün içi yapılacakları buraya ekle.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.otherTasks.forEachIndexed { idx, task ->
                            PlanTaskRow(
                                task = task,
                                indexBadge = null,
                                onToggle = { onToggleTask(task) },
                                onDelete = { onDeleteTask(task.id) }
                            )
                            if (idx < state.otherTasks.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = extraTaskInput,
                            onValueChange = { extraTaskInput = it },
                            placeholder = { Text("Yeni görev ekle...") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (extraTaskInput.isNotBlank()) {
                                        onAddTask(extraTaskInput, false)
                                        extraTaskInput = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("extra_task_input")
                        )
                        FilledTonalIconButton(
                            onClick = {
                                if (extraTaskInput.isNotBlank()) {
                                    onAddTask(extraTaskInput, false)
                                    extraTaskInput = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("add_extra_task_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Görev ekle")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanTaskRow(
    task: DailyPlanTaskEntity,
    indexBadge: Int?,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(
            onClick = onToggle,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (task.isCompleted) "Tamamlandı" else "Tamamla",
                tint = if (task.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (indexBadge != null) {
            Surface(
                shape = CircleShape,
                color = if (task.isCompleted) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$indexBadge",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (task.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }
            }
        }

        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyLarge,
            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Görevi sil",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun PersonalNotesContent(
    state: PlanNotesUiState,
    advancedFeaturesEnabled: Boolean,
    onSelectUnifiedFilter: (UnifiedNotesFilter) -> Unit,
    onOpenAwareness: () -> Unit,
    onDeleteAwareness: (Long) -> Unit,
    onSearchChanged: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenNote: (PersonalNoteEntity) -> Unit,
    onCreateNote: () -> Unit,
    onTogglePin: (PersonalNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onExportNotesExcel: () -> Unit,
    onImportNotesExcel: () -> Unit,
    onShareNotesExcel: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("d MMM, HH:mm", Locale("tr", "TR")) }
    val showNotesSection = advancedFeaturesEnabled || state.unifiedFilter != UnifiedNotesFilter.AWARENESS
    val showAwarenessSection = !advancedFeaturesEnabled && state.unifiedFilter != UnifiedNotesFilter.NOTES

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (advancedFeaturesEnabled) {
            item(key = "notes_excel_bar") {
                NotesExcelActionBar(
                    notesCount = state.allNotes.size,
                    onExportExcel = onExportNotesExcel,
                    onImportExcel = onImportNotesExcel,
                    onShareExcel = onShareNotesExcel
                )
            }
        } else {
            item(key = "unified_notes_filter_row") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        UnifiedNotesFilter.entries.forEachIndexed { idx, filter ->
                            SegmentedButton(
                                selected = state.unifiedFilter == filter,
                                onClick = { onSelectUnifiedFilter(filter) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = UnifiedNotesFilter.entries.size
                                ),
                                icon = {},
                                modifier = Modifier.testTag("unified_notes_filter_${filter.name.lowercase()}")
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    FilledTonalButton(
                        onClick = onOpenAwareness,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notes_add_awareness_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Farkındalık Kaydı Ekle (3 Soru)")
                    }
                }
            }
        }

        item(key = "notes_search") {
            OutlinedTextField(
                value = state.noteSearchQuery,
                onValueChange = onSearchChanged,
                placeholder = { Text(if (advancedFeaturesEnabled) "Notlarda ara..." else "Notlar ve farkındalıkta ara...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.noteSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChanged("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notes_search_input")
            )
        }

        if (showNotesSection) {
            item(key = "notes_categories") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val cats = listOf("Tümü") + NOTE_CATEGORIES
                    items(cats, key = { it }) { cat ->
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            if (state.filteredNotes.isEmpty() && (!showAwarenessSection || state.unifiedFilter == UnifiedNotesFilter.NOTES)) {
                item(key = "empty_notes") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (state.allNotes.isEmpty()) "Henüz notun yok" else "Aramaya uygun not bulunamadı",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Kitap alıntılarını, fikirlerini, çalışma özetlerini veya kişisel planlarını tamamen çevrimdışı sakla.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (state.allNotes.isEmpty()) {
                                Button(onClick = onCreateNote, modifier = Modifier.testTag("empty_create_note_btn")) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("İlk Notunu Yaz")
                                }
                            }
                        }
                    }
                }
            } else {
                items(state.filteredNotes, key = { "note_${it.id}" }) { note ->
                    PersonalNoteCard(
                        note = note,
                        updatedLabel = dateFormatter.format(Date(note.updatedAt)),
                        onClick = { onOpenNote(note) },
                        onTogglePin = { onTogglePin(note) },
                        onDelete = { onDeleteNote(note.id) }
                    )
                }
            }
        }

        if (showAwarenessSection) {
            if (state.filteredAwarenessEntries.isEmpty() && state.unifiedFilter == UnifiedNotesFilter.AWARENESS) {
                item(key = "empty_awareness_entries") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Henüz farkındalık kaydın yok",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Gün içinde ne yaptığını, hissettiğini ve aklından geçen düşünceyi tek dokunuşla kaydet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = onOpenAwareness) {
                                Text("İlk Kaydı Ekle")
                            }
                        }
                    }
                }
            } else {
                items(state.filteredAwarenessEntries, key = { "awareness_${it.id}" }) { entry ->
                    AwarenessUnifiedCard(
                        entry = entry,
                        dateLabel = dateFormatter.format(Date(entry.createdAt)),
                        onDelete = { onDeleteAwareness(entry.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AwarenessUnifiedCard(
    entry: com.example.domain.model.AwarenessEntrySummary,
    dateLabel: String,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("awareness_unified_card_${entry.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (entry.isUrgeTriggered) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = if (entry.isUrgeTriggered) "Dürtü & Farkındalık" else "Farkındalık",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (entry.isUrgeTriggered) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Kaydı sil",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (entry.activityLabel.isNotBlank()) {
                Text(
                    text = entry.activityLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (entry.emotions.isNotEmpty()) {
                Text(
                    text = entry.emotions.joinToString(", ") { "${it.name} (${it.intensity}/5)" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (entry.thoughtLabel.isNotBlank()) {
                Text(
                    text = entry.thoughtLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!entry.linkedHabitTitle.isNullOrBlank()) {
                Text(
                    text = "Bağlı alışkanlık: ${entry.linkedHabitTitle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditorBottomSheet(
    existing: PersonalNoteEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, category: String, isPinned: Boolean) -> Unit,
    onDelete: (() -> Unit)?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var content by remember(existing?.id) { mutableStateOf(existing?.content.orEmpty()) }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "Genel") }
    var isPinned by remember(existing?.id) { mutableStateOf(existing?.isPinned ?: false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (existing == null) "Yeni Not" else "Notu Düzenle",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FilterChip(
                    selected = isPinned,
                    onClick = { isPinned = !isPinned },
                    label = { Text(if (isPinned) "Sabitli" else "Sabitle") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(NOTE_CATEGORIES, key = { it }) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Başlık") },
                placeholder = { Text("Not başlığı...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_editor_title")
            )

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("İçerik") },
                placeholder = { Text("Düşüncelerini, kitap özetini veya planını buraya yaz...") },
                minLines = 6,
                maxLines = 14,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_editor_content")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onDelete != null) {
                    OutlinedButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sil")
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("İptal")
                }
                Button(
                    onClick = { onSave(title, content, category, isPinned) },
                    enabled = title.isNotBlank() || content.isNotBlank(),
                    modifier = Modifier.testTag("note_editor_save_btn")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kaydet")
                }
            }
        }
    }
}

/**
 * Rahat okuma deneyimi sunan, alt basliklari ve madde isaretlerini ayristiran Okuma Modu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteReaderBottomSheet(
    note: PersonalNoteEntity,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFormatter = remember { SimpleDateFormat("d MMMM yyyy, HH:mm", Locale("tr", "TR")) }
    val lines = remember(note.content) { note.content.lines() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = note.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = dateFormatter.format(Date(note.updatedAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector = if (note.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (note.isPinned) "Sabitlemeyi kaldır" else "Üste sabitle",
                        tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = note.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                lines.forEach { rawLine ->
                    val trimmed = rawLine.trim()
                    when {
                        trimmed.isEmpty() -> Spacer(Modifier.height(4.dp))
                        // Tum buyuk harfli kisa bolum basliklari (orn. KAVRAM, CEKIRDEK ILKE, EYLEM ADIMI)
                        trimmed.length <= 58 &&
                            trimmed.any { it.isLetter() } &&
                            trimmed == trimmed.uppercase(Locale("tr", "TR")) -> {
                            Text(
                                text = trimmed,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        trimmed.startsWith("•") || trimmed.startsWith("-") -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = trimmed.removePrefix("•").removePrefix("-").trim(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        else -> {
                            Text(
                                text = trimmed,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sil")
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Kapat")
                }
                Button(
                    onClick = onEdit,
                    modifier = Modifier.testTag("note_reader_edit_btn")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Düzenle")
                }
            }
        }
    }
}
