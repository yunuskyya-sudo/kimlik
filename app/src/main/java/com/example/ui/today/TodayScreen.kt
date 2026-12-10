package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.HabitLayoutStyle
import com.example.domain.model.ChainCellState
import com.example.domain.model.GoldilocksSuggestion
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.AppearanceStudioSheet
import com.example.ui.components.HabitChainCalendar
import com.example.ui.components.VotePulseBanner
import com.example.ui.urge.UrgeDelaySheet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onOpenHabitWizard: () -> Unit,
    onOpenQuickAwareness: (linkedHabitId: Long?, isUrge: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var showAppearanceStudio by remember { mutableStateOf(false) }

    val todayFormatted = remember {
        SimpleDateFormat("d MMMM, EEEE", Locale("tr", "TR")).format(Date())
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Ust Baslik + Anlik Gorunum Degistirici & Tema Studyosu
                item(key = "editorial_header") {
                    TodayEditorialHeader(
                        dateLabel = todayFormatted,
                        currentLayout = state.preferences.habitLayoutStyle,
                        onSelectLayout = viewModel::setHabitLayoutStyle,
                        onOpenStudio = { showAppearanceStudio = true }
                    )
                }

                item(key = "identity_hero") {
                    IdentityVotesHeroCard(
                        totalVotes = state.totalVotes,
                        completedToday = state.completedTodayCount,
                        totalHabits = state.habits.size,
                        primaryIdentity = state.identities.firstOrNull()?.title,
                        cardStyle = state.preferences.cardDesignStyle
                    )
                }

                if (state.identities.isNotEmpty()) {
                    item(key = "identity_filters") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = state.selectedIdentityFilterId == null,
                                    onClick = { viewModel.selectIdentityFilter(null) },
                                    label = { Text("Tümü") }
                                )
                            }
                            items(state.identities, key = { it.id }) { identity ->
                                FilterChip(
                                    selected = state.selectedIdentityFilterId == identity.id,
                                    onClick = { viewModel.selectIdentityFilter(identity.id) },
                                    label = { Text("${identity.title} (${identity.totalVotes})") }
                                )
                            }
                        }
                    }
                }

                if (state.habits.isEmpty()) {
                    item(key = "empty_habits") {
                        EmptyHabitsCard(
                            onCreateHabit = onOpenHabitWizard,
                            onLoadSampleData = viewModel::loadSampleData
                        )
                    }
                } else {
                    when (state.preferences.habitLayoutStyle) {
                        HabitLayoutStyle.EDITORIAL_CARD -> {
                            items(state.habits, key = { it.habit.id }) { item ->
                                EditorialHabitCard(
                                    item = item,
                                    cardStyle = state.preferences.cardDesignStyle,
                                    isHighlighted = state.highlightedHabitId == item.habit.id,
                                    onCompletePrimary = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val status = if (item.habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
                                        viewModel.toggleHabit(item, status)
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
                                    onCompletePrimary = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val status = if (item.habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
                                        viewModel.toggleHabit(item, status)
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
                                            onCompletePrimary = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                val status = if (item.habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
                                                viewModel.toggleHabit(item, status)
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
            }
        }

        VotePulseBanner(
            visible = state.votePulseEvent != null,
            identityName = state.votePulseEvent?.identityName,
            rewardHint = state.votePulseEvent?.rewardHint,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        )

        // Tek elle kullanim icin alt yarida hizli farkindalik + yeni aliskanlik cubugu
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { onOpenQuickAwareness(null, false) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("today_quick_awareness_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SelfImprovement,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.today_quick_awareness_cta),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = onOpenHabitWizard,
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier.testTag("today_add_habit_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.today_add_habit),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showAppearanceStudio) {
        AppearanceStudioSheet(
            preferences = state.preferences,
            onSelectLayout = viewModel::setHabitLayoutStyle,
            onSelectPalette = viewModel::setColorPalette,
            onSelectCardStyle = viewModel::setCardDesignStyle,
            onSelectThemeMode = viewModel::setThemePreference,
            onToggleDynamicColor = viewModel::setDynamicColor,
            onDismiss = { showAppearanceStudio = false }
        )
    }

    state.activeUrgeHabit?.let { urgeItem ->
        UrgeDelaySheet(
            habitTitle = urgeItem.habit.title,
            commitmentNote = urgeItem.habit.commitmentNote,
            avoidanceBenefit = urgeItem.habit.avoidanceBenefitLabel,
            onDismiss = viewModel::dismissUrgeDelay,
            onOvercameUrge = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.recordUrgeOvercome(urgeItem)
            },
            onLogUrgeAwareness = {
                viewModel.dismissUrgeDelay()
                onOpenQuickAwareness(urgeItem.habit.id, true)
            }
        )
    }
}

@Composable
private fun TodayEditorialHeader(
    dateLabel: String,
    currentLayout: HabitLayoutStyle,
    onSelectLayout: (HabitLayoutStyle) -> Unit,
    onOpenStudio: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Bugün",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Hizli 3'lu Gorunum Degistirici + Tema Studyosu butonu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val items = listOf(
                        HabitLayoutStyle.EDITORIAL_CARD to Icons.Rounded.ViewAgenda,
                        HabitLayoutStyle.COMPACT_LIST to Icons.Rounded.ViewStream,
                        HabitLayoutStyle.BENTO_GRID to Icons.Rounded.GridView
                    )
                    items.forEach { (style, icon) ->
                        val active = currentLayout == style
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { onSelectLayout(style) }
                                .testTag("today_quick_layout_${style.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = style.displayName,
                                tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            FilledTonalIconButton(
                onClick = onOpenStudio,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("today_open_appearance_studio_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = "Görünüm ve Tema Stüdyosu",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun IdentityVotesHeroCard(
    totalVotes: Int,
    completedToday: Int,
    totalHabits: Int,
    primaryIdentity: String?,
    cardStyle: CardDesignStyle
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
    val progress = if (totalHabits > 0) completedToday.toFloat() / totalHabits.toFloat() else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = if (cardStyle == CardDesignStyle.CRISP_OUTLINED) BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline) else null,
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (cardStyle == CardDesignStyle.SOFT_ELEVATED) 2.dp else 0.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.today_identity_votes_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = primaryIdentity ?: "Her adım kimliğine bir oydur",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = totalVotes.toString(),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "oy",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(MaterialTheme.shapes.small),
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (totalHabits == 0) {
                    "Bugün ilk 2 dakikalık alışkanlığını ekleyerek başla."
                } else {
                    "Bugün $completedToday / $totalHabits alışkanlıkla kimliğine oy verdin."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun cardContainerColor(cardStyle: CardDesignStyle, isDoneToday: Boolean) = when (cardStyle) {
    CardDesignStyle.SOFT_ELEVATED -> if (isDoneToday) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerLowest
    CardDesignStyle.CRISP_OUTLINED -> MaterialTheme.colorScheme.surface
    CardDesignStyle.TONAL_LAYERED -> if (isDoneToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainer
}

@Composable
private fun cardBorder(cardStyle: CardDesignStyle, isHighlighted: Boolean): BorderStroke? = when {
    isHighlighted -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    cardStyle == CardDesignStyle.CRISP_OUTLINED -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
    cardStyle == CardDesignStyle.SOFT_ELEVATED -> BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    else -> null
}

@Composable
private fun cardElevation(cardStyle: CardDesignStyle) = CardDefaults.cardElevation(
    defaultElevation = if (cardStyle == CardDesignStyle.SOFT_ELEVATED) 2.dp else 0.dp
)

/**
 * GORUNUM 1: Detayli Editorial Kart (28 gunluk zincir, toparlanma kalkani, Goldilocks)
 */
@Composable
private fun EditorialHabitCard(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    isHighlighted: Boolean,
    onCompletePrimary: () -> Unit,
    onCompleteTwoMinute: () -> Unit,
    onUrgeClick: () -> Unit,
    onApplyGoldilocks: (Int) -> Unit
) {
    val isDoneToday = item.todayStatus != null && item.todayStatus != HabitLogStatus.SKIPPED
    val isBad = item.habit.type == HabitType.BAD

    val checkBgColor by animateColorAsState(
        targetValue = when {
            isDoneToday && isBad -> MaterialTheme.colorScheme.secondary
            isDoneToday -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "check_bg"
    )
    val checkIconColor by animateColorAsState(
        targetValue = when {
            isDoneToday && isBad -> MaterialTheme.colorScheme.onSecondary
            isDoneToday -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "check_icon"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_card_${item.habit.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = cardContainerColor(cardStyle, isDoneToday)),
        border = cardBorder(cardStyle, isHighlighted),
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
                        imageVector = if (isDoneToday) Icons.Rounded.Check else if (isBad) Icons.Rounded.Shield else Icons.Rounded.Spa,
                        contentDescription = if (isDoneToday) "Tamamlandı" else "Tamamla",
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
                        if (item.stack != null) {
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

                Column(horizontalAlignment = Alignment.End) {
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
                    }
                    if (item.todayStatus == HabitLogStatus.TWO_MINUTE) {
                        Text(
                            text = "2 dk ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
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
            HabitChainCalendar(cells = item.chainCells, showLegend = true)

            if (!isDoneToday) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isBad) {
                        val twoMinText = item.habit.twoMinuteVersion.ifBlank {
                            stringResource(R.string.today_two_min_action)
                        }
                        OutlinedButton(
                            onClick = onCompleteTwoMinute,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("habit_two_min_${item.habit.id}"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "2 dk: $twoMinText",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onUrgeClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("habit_urge_${item.habit.id}")
                        ) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.today_urge_action))
                        }
                        FilledTonalButton(
                            onClick = onCompletePrimary,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.today_avoided_action))
                        }
                    }
                }
            }
        }
    }
}

/**
 * GORUNUM 2: Kompakt Liste (Tek satirda hizli odak, 7 gunluk nokta seridi ve tek dokunusla aksiyon)
 */
@Composable
private fun CompactHabitRow(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    isHighlighted: Boolean,
    onCompletePrimary: () -> Unit,
    onCompleteTwoMinute: () -> Unit,
    onUrgeClick: () -> Unit
) {
    val isDoneToday = item.todayStatus != null && item.todayStatus != HabitLogStatus.SKIPPED
    val isBad = item.habit.type == HabitType.BAD

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("compact_habit_${item.habit.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = cardContainerColor(cardStyle, isDoneToday)),
        border = cardBorder(cardStyle, isHighlighted),
        elevation = cardElevation(cardStyle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isDoneToday && isBad -> MaterialTheme.colorScheme.secondary
                            isDoneToday -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    )
                    .clickable(onClick = onCompletePrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDoneToday) Icons.Rounded.Check else if (isBad) Icons.Rounded.Shield else Icons.Rounded.Spa,
                    contentDescription = "Tamamla",
                    tint = if (isDoneToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.habit.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Son 7 gun mini nokta seridi
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        item.chainCells.takeLast(7).forEach { cell ->
                            val dotColor = when (cell.state) {
                                ChainCellState.COMPLETED_FULL -> MaterialTheme.colorScheme.primary
                                ChainCellState.COMPLETED_TWO_MIN -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                ChainCellState.AVOIDED -> MaterialTheme.colorScheme.secondary
                                ChainCellState.RECOVERY_PROTECTED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                                ChainCellState.EMPTY -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                    Text(
                        text = if (isBad) "${item.totalAvoidanceDays}g kaçınma" else "${item.activeStreakDays}g seri",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.isInRecoveryMode) {
                        Text(
                            text = "• Toparlanma",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            if (!isDoneToday) {
                IconButton(
                    onClick = if (isBad) onUrgeClick else onCompleteTwoMinute,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = if (isBad) Icons.Rounded.SelfImprovement else Icons.Rounded.Bolt,
                        contentDescription = if (isBad) "Dürtü geldi" else "2 dk versiyonu yap",
                        tint = if (isBad) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

/**
 * GORUNUM 3: Vitrin Izgara (2 sutunlu Bento kartlari, buyuk Fraunces seri sayaci)
 */
@Composable
private fun BentoHabitTile(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    onCompletePrimary: () -> Unit,
    onCompleteTwoMinute: () -> Unit,
    onUrgeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDoneToday = item.todayStatus != null && item.todayStatus != HabitLogStatus.SKIPPED
    val isBad = item.habit.type == HabitType.BAD

    Card(
        modifier = modifier
            .clickable(onClick = onCompletePrimary)
            .testTag("bento_habit_${item.habit.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = cardContainerColor(cardStyle, isDoneToday)),
        border = cardBorder(cardStyle, false),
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
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDoneToday) Icons.Rounded.Check else if (isBad) Icons.Rounded.Shield else Icons.Rounded.Spa,
                        contentDescription = "Tamamla",
                        tint = if (isDoneToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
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

            // 10 gunluk mini cubuk seridi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                item.chainCells.takeLast(10).forEach { cell ->
                    val fill = when (cell.state) {
                        ChainCellState.COMPLETED_FULL -> MaterialTheme.colorScheme.primary
                        ChainCellState.COMPLETED_TWO_MIN -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        ChainCellState.AVOIDED -> MaterialTheme.colorScheme.secondary
                        ChainCellState.RECOVERY_PROTECTED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                        ChainCellState.EMPTY -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(fill)
                    )
                }
            }

            if (!isDoneToday) {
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
            } else {
                Text(
                    text = if (item.todayStatus == HabitLogStatus.TWO_MINUTE) "2 dk ile tamamlandı ✓" else "Bugün tamamlandı ✓",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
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
                text = stringResource(R.string.today_empty_habits_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onCreateHabit,
                modifier = Modifier.testTag("empty_create_habit_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.today_add_habit))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onLoadSampleData,
                modifier = Modifier.testTag("empty_load_sample_btn")
            ) {
                Text("Örnek Verilerle Keşfet")
            }
        }
    }
}
