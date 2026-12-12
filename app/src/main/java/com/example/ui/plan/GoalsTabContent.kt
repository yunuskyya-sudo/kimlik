package com.example.ui.plan

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GoalMetricMode
import com.example.data.local.GoalTimeframe
import com.example.data.local.HabitType
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.domain.model.GoalProgressEngine
import com.example.domain.model.GoalProgressItem
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitIconBadge
import java.util.Locale

data class QuickGoalTemplate(
    val title: String,
    val motivation: String,
    val timeframe: GoalTimeframe,
    val metricMode: GoalMetricMode,
    val linkedHabitId: Long?,
    val targetValue: Double,
    val unit: String
)

@Composable
fun GoalsTabContent(
    state: PlanNotesUiState,
    onSelectTimeframeFilter: (GoalTimeframeFilter) -> Unit,
    onSetShowCompleted: (Boolean) -> Unit,
    onOpenNewGoal: () -> Unit,
    onEditGoal: (GoalEntity) -> Unit,
    onApplyQuickTemplate: (QuickGoalTemplate) -> Unit,
    onAdjustManualProgress: (GoalEntity, Double) -> Unit,
    onToggleGoalCompleted: (GoalEntity) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val nearestActive = remember(state.allGoals) {
        state.allGoals
            .filter { !it.goal.isCompleted }
            .minByOrNull { it.daysRemaining }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .testTag("goals_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "goals_hero") {
            GoalsOverviewHeroCard(
                activeCount = state.activeGoalsCount,
                completedCount = state.completedGoalsCount,
                averagePercent = state.averageActiveGoalPercent,
                nearestGoal = nearestActive
            )
        }

        item(key = "goals_status_toggle") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !state.showCompletedGoals,
                    onClick = { onSetShowCompleted(false) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Aktif (${state.activeGoalsCount})") },
                    modifier = Modifier.testTag("goals_filter_active")
                )
                FilterChip(
                    selected = state.showCompletedGoals,
                    onClick = { onSetShowCompleted(true) },
                    leadingIcon = {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Tamamlanan (${state.completedGoalsCount})") },
                    modifier = Modifier.testTag("goals_filter_completed")
                )
            }
        }

        item(key = "goals_timeframe_filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GoalTimeframeFilter.entries, key = { it.name }) { filter ->
                    FilterChip(
                        selected = state.goalTimeframeFilter == filter,
                        onClick = { onSelectTimeframeFilter(filter) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("goals_tf_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (state.filteredGoals.isEmpty()) {
            item(key = "goals_empty") {
                GoalsEmptyStateCard(
                    hasAnyGoals = state.allGoals.isNotEmpty(),
                    showCompleted = state.showCompletedGoals,
                    activeHabits = state.activeHabitsForGoals,
                    onOpenNewGoal = onOpenNewGoal,
                    onApplyTemplate = onApplyQuickTemplate
                )
            }
        } else {
            items(state.filteredGoals, key = { it.goal.id }) { item ->
                GoalProgressCard(
                    item = item,
                    onEdit = { onEditGoal(item.goal) },
                    onAdjustManual = { delta ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAdjustManualProgress(item.goal, delta)
                    },
                    onToggleCompleted = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleGoalCompleted(item.goal)
                    },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun GoalsOverviewHeroCard(
    activeCount: Int,
    completedCount: Int,
    averagePercent: Int,
    nearestGoal: GoalProgressItem?
) {
    val animatedAvg by animateFloatAsState(
        targetValue = (averagePercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320),
        label = "goals_avg_progress"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("goals_overview_hero"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Toplu Hedef Görünümü",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (activeCount == 0) "Yeni bir hedef belirle"
                        else "$activeCount aktif hedef · %$averagePercent ilerleme",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$completedCount bitti",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (activeCount > 0) {
                LinearProgressIndicator(
                    progress = { animatedAvg },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    strokeCap = StrokeCap.Round
                )
            }

            nearestGoal?.let { next ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "En yakın bitiş: ${next.goal.title} (${next.secondaryHintText.substringBefore(" •")})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalProgressCard(
    item: GoalProgressItem,
    onEdit: () -> Unit,
    onAdjustManual: (Double) -> Unit,
    onToggleCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goal = item.goal
    val linkedHabit = item.linkedHabit
    val isBadLinked = linkedHabit?.type == HabitType.BAD ||
        goal.metricMode == GoalMetricMode.QUIT_CLEAN_DAYS ||
        goal.metricMode == GoalMetricMode.REDUCE_AVG_UNDER
    val isManualNumeric = goal.metricMode == GoalMetricMode.MANUAL_PROGRESS &&
        (goal.targetValue > 1.0 || goal.unit.isNotBlank())
    val isManualChecklist = goal.metricMode == GoalMetricMode.MANUAL_PROGRESS && !isManualNumeric

    val accentColor = when {
        goal.isCompleted -> MaterialTheme.colorScheme.primary
        item.isOverdue -> MaterialTheme.colorScheme.error
        isBadLinked -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    val animatedProgress by animateFloatAsState(
        targetValue = item.progressFraction,
        animationSpec = tween(durationMillis = 300),
        label = "goal_progress_${goal.id}"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("goal_card_${goal.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (goal.isCompleted) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
        ),
        border = BorderStroke(
            width = if (item.isAutoAchieved || goal.isCompleted) 1.3.dp else 1.dp,
            color = if (item.isAutoAchieved || goal.isCompleted) {
                accentColor.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Ust etiket satiri: Zaman dilimi + Bagli Aliskanlik / Serbest + Duzenle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = goal.timeframe.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (linkedHabit != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        HabitIconBadge(
                            iconKey = linkedHabit.iconKey,
                            habitTitle = linkedHabit.title,
                            habitType = linkedHabit.type,
                            isCompleted = item.isEffectivelyCompleted,
                            size = 24.dp,
                            iconSize = 14.dp
                        )
                        Text(
                            text = linkedHabit.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = "Serbest Hedef",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("goal_edit_${goal.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Hedefi düzenle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Baslik ve neden notu
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (goal.motivationNote.isNotBlank()) {
                    Text(
                        text = goal.motivationNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Canli Ilerleme Cubugu & Metrik
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.metricSummaryText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "%${item.progressPercent}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round
                )

                Text(
                    text = item.secondaryHintText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Alt aksiyon satiri (Serbest hedefte aninda otomatik kaydeden -/+ veya Tamamla; bagli hedefte otomatik bilgi)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    isManualNumeric -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { onAdjustManual(-1.0) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("goal_minus_${goal.id}")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "1 azalt", modifier = Modifier.size(18.dp))
                            }
                            FilledTonalIconButton(
                                onClick = { onAdjustManual(1.0) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("goal_plus_${goal.id}")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "1 artır", modifier = Modifier.size(18.dp))
                            }
                        }

                        if (goal.isCompleted) {
                            OutlinedButton(
                                onClick = onToggleCompleted,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("goal_complete_${goal.id}")
                            ) {
                                Text("Aktif Yap", style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            FilledTonalButton(
                                onClick = onToggleCompleted,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("goal_complete_${goal.id}")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tamamla", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    isManualChecklist -> {
                        Text(
                            text = "Dokununca anında kaydedilir",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = onToggleCompleted,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("goal_complete_${goal.id}")
                        ) {
                            Icon(
                                imageVector = if (goal.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (goal.isCompleted) "Tamamlandı ✓" else "Tamamlandı İşaretle",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    else -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Alışkanlık kayıtlarından otomatik güncellenir",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (goal.isCompleted) {
                            OutlinedButton(
                                onClick = onToggleCompleted,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("goal_complete_${goal.id}")
                            ) {
                                Text("Aktif Yap", style = MaterialTheme.typography.labelMedium)
                            }
                        } else if (item.isAutoAchieved) {
                            Button(
                                onClick = onToggleCompleted,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("goal_complete_${goal.id}")
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Bitir ✓", style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onToggleCompleted,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("goal_complete_${goal.id}")
                            ) {
                                Text("Bitir", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsEmptyStateCard(
    hasAnyGoals: Boolean,
    showCompleted: Boolean,
    activeHabits: List<HabitEntity>,
    onOpenNewGoal: () -> Unit,
    onApplyTemplate: (QuickGoalTemplate) -> Unit
) {
    val tr = remember { Locale.forLanguageTag("tr-TR") }
    val templates = remember(activeHabits) {
        val oyunHabit = activeHabits.firstOrNull { it.title.lowercase(tr).contains("oyun") }
        val sigaraHabit = activeHabits.firstOrNull { it.title.lowercase(tr).contains("sigara") }
        val kitapHabit = activeHabits.firstOrNull { it.title.lowercase(tr).contains("kitap") }
        val firstBad = oyunHabit ?: activeHabits.firstOrNull { it.type == HabitType.BAD && it.targetValue == null }

        buildList {
            if (firstBad != null) {
                add(
                    QuickGoalTemplate(
                        title = "Bu ay ${firstBad.title} alışkanlığından kurtulacağım",
                        motivation = "Zamanımı ve zihinsel enerjimi geri kazanıyorum.",
                        timeframe = GoalTimeframe.MONTHLY,
                        metricMode = GoalMetricMode.QUIT_CLEAN_DAYS,
                        linkedHabitId = firstBad.id,
                        targetValue = 30.0,
                        unit = "temiz gün"
                    )
                )
            }
            if (sigaraHabit != null) {
                val targetLimit = (sigaraHabit.targetValue ?: 10.0)
                add(
                    QuickGoalTemplate(
                        title = "Bu ay sigarayı günde ≤ ${LocalDayHelper.formatDecimalCompact(targetLimit)} adete indireceğim",
                        motivation = "Nefesim, sağlığım ve iradem güçleniyor.",
                        timeframe = GoalTimeframe.MONTHLY,
                        metricMode = GoalMetricMode.REDUCE_AVG_UNDER,
                        linkedHabitId = sigaraHabit.id,
                        targetValue = targetLimit,
                        unit = sigaraHabit.targetUnit.ifBlank { "adet" }
                    )
                )
            }
            if (kitapHabit != null) {
                add(
                    QuickGoalTemplate(
                        title = "Bu ay 300 sayfa kitap okuyacağım",
                        motivation = "Her gün 10 sayfa bile ayda bir kitap demek.",
                        timeframe = GoalTimeframe.MONTHLY,
                        metricMode = GoalMetricMode.HABIT_TOTAL_SUM,
                        linkedHabitId = kitapHabit.id,
                        targetValue = 300.0,
                        unit = kitapHabit.targetUnit.ifBlank { "sayfa" }
                    )
                )
            }
            add(
                QuickGoalTemplate(
                    title = "90 günde yeni bir disiplin rutini kuracağım",
                    motivation = "Süreklilik mükemmeliyetten önemlidir.",
                    timeframe = GoalTimeframe.QUARTER_90,
                    metricMode = GoalMetricMode.MANUAL_PROGRESS,
                    linkedHabitId = null,
                    targetValue = 1.0,
                    unit = ""
                )
            )
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("goals_empty_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (showCompleted) Icons.Rounded.EmojiEvents else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = when {
                        showCompleted -> "Henüz tamamlanan hedef yok"
                        hasAnyGoals -> "Bu zaman diliminde aktif hedef yok"
                        else -> "İlk hedefini belirle"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = if (showCompleted) {
                    "Aktif hedeflerini tamamladıkça burada zafer arşivin olarak birikecek."
                } else {
                    "Alışkanlıklarına bağlı otomatik ilerleyen hedefler veya serbest kişisel hedefler ekleyebilirsin."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!showCompleted && !hasAnyGoals) {
                Text(
                    text = "Tek dokunuşla hızlı başlangıç:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    templates.forEachIndexed { idx, tpl ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onApplyTemplate(tpl) }
                                .testTag("goal_quick_template_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tpl.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${tpl.timeframe.label} • ${tpl.metricMode.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!showCompleted) {
                Button(
                    onClick = onOpenNewGoal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goals_empty_add_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Yeni Hedef Oluştur")
                }
            }
        }
    }
}
