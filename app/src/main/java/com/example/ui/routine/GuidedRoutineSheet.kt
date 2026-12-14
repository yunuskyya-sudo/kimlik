package com.example.ui.routine

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitLogStatus
import com.example.data.local.entity.HabitRoutineEntity
import com.example.domain.model.HabitDashboardItem
import com.example.ui.components.HabitIconBadge
import kotlinx.coroutines.delay

private sealed interface RoutineSheetMode {
    data object List : RoutineSheetMode
    data class Edit(val existing: HabitRoutineEntity?) : RoutineSheetMode
    data class Run(val routine: HabitRoutineEntity) : RoutineSheetMode
}

/**
 * Rehberli Rutin Akisi (Sabah / Aksam Aliskanlik Istifleme Yurutucusu):
 * - Kullanici mevcut aliskanliklarini sirali bir rutin zincirine baglar
 * - Tek dokunusla adim adim sayacli odak akisini baslatir ve aliskanliklari peş peşe tamamlar
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuidedRoutineSheet(
    routines: List<HabitRoutineEntity>,
    activeHabits: List<HabitDashboardItem>,
    onSaveRoutine: (id: Long, name: String, slot: String, habitIds: List<Long>, stepMinutes: List<Int>, createdAt: Long) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onCompleteHabit: (HabitDashboardItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val habitById = remember(activeHabits) { activeHabits.associateBy { it.habit.id } }
    var mode by remember { mutableStateOf<RoutineSheetMode>(RoutineSheetMode.List) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("guided_routine_sheet")
    ) {
        when (val current = mode) {
            is RoutineSheetMode.List -> {
                RoutineListContent(
                    routines = routines,
                    activeHabits = activeHabits,
                    habitById = habitById,
                    onStartRoutine = { routine -> mode = RoutineSheetMode.Run(routine) },
                    onCreateNew = { mode = RoutineSheetMode.Edit(null) },
                    onEditRoutine = { routine -> mode = RoutineSheetMode.Edit(routine) },
                    onDeleteRoutine = onDeleteRoutine,
                    onQuickCreateTemplate = { name, slot, ids ->
                        val minutes = ids.map { 2 }
                        onSaveRoutine(0L, name, slot, ids, minutes, System.currentTimeMillis())
                    }
                )
            }

            is RoutineSheetMode.Edit -> {
                RoutineEditorContent(
                    existing = current.existing,
                    activeHabits = activeHabits,
                    onCancel = { mode = RoutineSheetMode.List },
                    onSave = { name, slot, ids, minutes ->
                        onSaveRoutine(
                            current.existing?.id ?: 0L,
                            name,
                            slot,
                            ids,
                            minutes,
                            current.existing?.createdAt ?: System.currentTimeMillis()
                        )
                        mode = RoutineSheetMode.List
                    }
                )
            }

            is RoutineSheetMode.Run -> {
                RoutineRunnerContent(
                    routine = current.routine,
                    habitById = habitById,
                    onCompleteHabit = onCompleteHabit,
                    onExit = { mode = RoutineSheetMode.List }
                )
            }
        }
    }
}

@Composable
private fun RoutineListContent(
    routines: List<HabitRoutineEntity>,
    activeHabits: List<HabitDashboardItem>,
    habitById: Map<Long, HabitDashboardItem>,
    onStartRoutine: (HabitRoutineEntity) -> Unit,
    onCreateNew: () -> Unit,
    onEditRoutine: (HabitRoutineEntity) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onQuickCreateTemplate: (name: String, slot: String, habitIds: List<Long>) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rehberli Rutin Akışı",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Alışkanlıklarını sırayla ve sayaçla tek akışta tamamla",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onCreateNew,
                    enabled = activeHabits.isNotEmpty(),
                    modifier = Modifier.testTag("routine_create_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Yeni")
                }
            }
        }

        if (routines.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "İlk Rutin Zincirini Kur",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Alışkanlık istifleme (Habit Stacking) ile bir davranışı diğerine bağlayıp karar yorgunluğunu sıfırla.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (activeHabits.isNotEmpty()) {
                            val quickIds = activeHabits.take(3).map { it.habit.id }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onQuickCreateTemplate("Sabah Rutini", "SABAH", quickIds) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("routine_template_morning_btn")
                                ) {
                                    Icon(Icons.Rounded.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sabah", maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = { onQuickCreateTemplate("Akşam Rutini", "AKSAM", quickIds) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("routine_template_evening_btn")
                                ) {
                                    Icon(Icons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Akşam", maxLines = 1)
                                }
                            }
                        } else {
                            Text(
                                text = "Önce en az bir alışkanlık ekledikten sonra rutin oluşturabilirsin.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        } else {
            items(routines, key = { it.id }) { routine ->
                val steps = routine.parsedHabitIds().mapNotNull { habitById[it] }
                val stepMinutes = routine.parsedStepMinutes()
                val totalMin = steps.indices.sumOf { idx -> stepMinutes.getOrNull(idx) ?: 2 }
                val doneSteps = steps.count { item ->
                    item.todayStatus == HabitLogStatus.FULL ||
                        item.todayStatus == HabitLogStatus.TWO_MINUTE ||
                        item.todayStatus == HabitLogStatus.AVOIDED
                }
                val slotIcon = when (routine.slot) {
                    "SABAH" -> Icons.Rounded.WbSunny
                    "AKSAM" -> Icons.Rounded.Bedtime
                    else -> Icons.Rounded.Schedule
                }

                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_card_${routine.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = slotIcon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = routine.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${steps.size} adım • ~$totalMin dk • Bugün $doneSteps/${steps.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onEditRoutine(routine) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Rutini düzenle",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteRoutine(routine.id) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Rutini sil",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (steps.isNotEmpty()) {
                            Text(
                                text = steps.joinToString(" → ") { it.habit.title },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = { onStartRoutine(routine) },
                            enabled = steps.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("routine_start_btn_${routine.id}")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (doneSteps == steps.size && steps.isNotEmpty()) "Tekrar Çalıştır" else "Rutini Başlat")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineEditorContent(
    existing: HabitRoutineEntity?,
    activeHabits: List<HabitDashboardItem>,
    onCancel: () -> Unit,
    onSave: (name: String, slot: String, habitIds: List<Long>, stepMinutes: List<Int>) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "Sabah Rutini") }
    var slot by remember(existing?.id) { mutableStateOf(existing?.slot ?: "SABAH") }
    var selectedSteps by remember(existing?.id) {
        val ids = existing?.parsedHabitIds().orEmpty()
        val mins = existing?.parsedStepMinutes().orEmpty()
        mutableStateOf(
            ids.mapIndexed { idx, id -> id to (mins.getOrNull(idx) ?: 2) }
        )
    }
    val habitById = remember(activeHabits) { activeHabits.associateBy { it.habit.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Yeni Rutin Oluştur" else "Rutini Düzenle",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onCancel) {
                    Text("Vazgeç")
                }
            }
        }

        item {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Rutin Adı") },
                placeholder = { Text("Örn. Sabah Başlangıç Zinciri") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("routine_name_input")
            )
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("SABAH" to "Sabah", "AKSAM" to "Akşam", "GENEL" to "Genel").forEach { (key, label) ->
                    FilterChip(
                        selected = slot == key,
                        onClick = { slot = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (selectedSteps.isNotEmpty()) {
            item {
                Text(
                    text = "Seçili Sıra ve Süre (${selectedSteps.size} adım)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(selectedSteps.indices.toList(), key = { idx -> "step_${selectedSteps[idx].first}" }) { idx ->
                val (habitId, minutes) = selectedSteps[idx]
                val item = habitById[habitId]
                if (item != null) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = item.habit.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            // Sure dongusu (2 -> 5 -> 10 -> 15 -> 25 -> 1)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val nextMin = when (minutes) {
                                            1 -> 2
                                            2 -> 5
                                            5 -> 10
                                            10 -> 15
                                            15 -> 25
                                            else -> 1
                                        }
                                        selectedSteps = selectedSteps.toMutableList().also {
                                            it[idx] = habitId to nextMin
                                        }
                                    }
                            ) {
                                Text(
                                    text = "$minutes dk",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                            if (idx > 0) {
                                IconButton(
                                    onClick = {
                                        selectedSteps = selectedSteps.toMutableList().also { list ->
                                            val tmp = list[idx - 1]
                                            list[idx - 1] = list[idx]
                                            list[idx] = tmp
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Yukarı taşı", modifier = Modifier.size(16.dp))
                                }
                            }
                            if (idx < selectedSteps.lastIndex) {
                                IconButton(
                                    onClick = {
                                        selectedSteps = selectedSteps.toMutableList().also { list ->
                                            val tmp = list[idx + 1]
                                            list[idx + 1] = list[idx]
                                            list[idx] = tmp
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Aşağı taşı", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text(
                text = "Alışkanlıkları Ekle / Çıkar",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(activeHabits, key = { "pick_${it.habit.id}" }) { item ->
            val isPicked = selectedSteps.any { it.first == item.habit.id }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable {
                        selectedSteps = if (isPicked) {
                            selectedSteps.filterNot { it.first == item.habit.id }
                        } else {
                            selectedSteps + (item.habit.id to 2)
                        }
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = isPicked,
                    onCheckedChange = { checked ->
                        selectedSteps = if (!checked) {
                            selectedSteps.filterNot { it.first == item.habit.id }
                        } else {
                            selectedSteps + (item.habit.id to 2)
                        }
                    }
                )
                HabitIconBadge(
                    iconKey = item.habit.iconKey,
                    habitTitle = item.habit.title,
                    habitType = item.habit.type,
                    size = 30.dp,
                    iconSize = 16.dp
                )
                Text(
                    text = item.habit.title,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        item {
            Button(
                onClick = {
                    onSave(
                        name,
                        slot,
                        selectedSteps.map { it.first },
                        selectedSteps.map { it.second }
                    )
                },
                enabled = name.isNotBlank() && selectedSteps.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("routine_save_btn")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Rutini Kaydet")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RoutineRunnerContent(
    routine: HabitRoutineEntity,
    habitById: Map<Long, HabitDashboardItem>,
    onCompleteHabit: (HabitDashboardItem) -> Unit,
    onExit: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val steps = remember(routine.id, habitById) {
        val mins = routine.parsedStepMinutes()
        routine.parsedHabitIds().mapIndexedNotNull { idx, id ->
            habitById[id]?.let { it to (mins.getOrNull(idx) ?: 2) }
        }
    }

    var currentIndex by remember(routine.id) { mutableIntStateOf(0) }
    var completedInSession by remember(routine.id) { mutableIntStateOf(0) }
    var isTimerRunning by remember(currentIndex) { mutableStateOf(false) }

    val currentStep = steps.getOrNull(currentIndex)
    val initialSeconds = (currentStep?.second ?: 2) * 60
    var remainingSeconds by remember(currentIndex, initialSeconds) { mutableIntStateOf(initialSeconds) }

    LaunchedEffect(isTimerRunning, currentIndex) {
        while (isTimerRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                isTimerRunning = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (currentStep == null || currentIndex >= steps.size) {
            // Tamamlanma Ozeti
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Tamamlandı",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Text(
                    text = "${routine.name} Tamamlandı",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "$completedInSession / ${steps.size} adım tamamlandı. Harika bir ritim oluşturdun.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onExit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_finish_close_btn")
                ) {
                    Text("Rutinlere Dön")
                }
            }
        } else {
            val (item, durationMin) = currentStep
            val progress = ((currentIndex + 1).toFloat() / steps.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = routine.name.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Adım ${currentIndex + 1} / ${steps.size}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(onClick = onExit) {
                    Text("Çık")
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
            )

            // Aktif Aliskanlik Odak Karti
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HabitIconBadge(
                        iconKey = item.habit.iconKey,
                        habitTitle = item.habit.title,
                        habitType = item.habit.type,
                        isCompleted = true,
                        size = 54.dp,
                        iconSize = 28.dp
                    )
                    Text(
                        text = item.habit.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    val hint = item.habit.twoMinuteVersion.ifBlank { item.habit.avoidanceBenefitLabel }
                    if (hint.isNotBlank()) {
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Sayac Gosterimi
                    val mm = remainingSeconds / 60
                    val ss = remainingSeconds % 60
                    val timeLabel = "%02d:%02d".format(mm, ss)

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (remainingSeconds == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            FilledTonalIconButton(
                                onClick = { isTimerRunning = !isTimerRunning },
                                modifier = Modifier.testTag("routine_timer_toggle_btn")
                            ) {
                                Icon(
                                    imageVector = if (isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isTimerRunning) "Duraklat" else "Sayacı başlat"
                                )
                            }
                            IconButton(
                                onClick = {
                                    isTimerRunning = false
                                    remainingSeconds = durationMin * 60
                                }
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Sayacı sıfırla")
                            }
                        }
                    }
                }
            }

            // Aksiyon Butonlari
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        isTimerRunning = false
                        currentIndex += 1
                    },
                    modifier = Modifier
                        .weight(0.38f)
                        .testTag("routine_skip_step_btn")
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Atla")
                }
                Button(
                    onClick = {
                        isTimerRunning = false
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCompleteHabit(item)
                        completedInSession += 1
                        currentIndex += 1
                    },
                    modifier = Modifier
                        .weight(0.62f)
                        .testTag("routine_complete_step_btn")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (currentIndex == steps.lastIndex) "Tamamla & Bitir" else "Tamamla & Sonraki")
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
