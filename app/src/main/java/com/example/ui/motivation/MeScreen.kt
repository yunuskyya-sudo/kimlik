package com.example.ui.motivation

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.local.entity.HabitEntity
import com.example.domain.model.MilestoneCategory
import com.example.ui.today.FourPillarsTabContent
import com.example.ui.today.HabitAuditSheet
import com.example.ui.today.LevelHeroSummaryCard
import com.example.ui.today.LevelPanelTab
import com.example.ui.today.LevelsRoadmapTabContent
import com.example.ui.today.RewardAndRulesTabContent
import com.example.ui.today.TodayViewModel

/**
 * Asama 2: "Ben" sekmesi.
 * Seviye paneli (tam sayfa), haftalik ozet, sira bekleyen aliskanliklar,
 * kilometre taslari ve odul kutusunu tek temiz akista birlestirir.
 */
@Composable
fun MeScreen(
    todayViewModel: TodayViewModel,
    onOpenSettings: () -> Unit,
    onOpenWeeklySummary: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenAllDataHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by todayViewModel.uiState.collectAsStateWithLifecycle()
    val rewardVaultEntries by todayViewModel.rewardVaultEntries.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val advanced = state.preferences.advancedFeaturesEnabled

    var selectedLevelTab by remember { mutableStateOf(LevelPanelTab.LEVELS) }
    var selectedAchievementsTab by remember { mutableIntStateOf(0) } // 0: Kilometre Taslari, 1: Odul Kutusu
    var rewardInput by remember(state.preferences.nextRankRewardText) {
        mutableStateOf(state.preferences.nextRankRewardText)
    }
    var showHabitAudit by remember { mutableStateOf(false) }

    val groupedMilestones = remember(state.milestones) {
        MilestoneCategory.entries
            .map { category -> category to state.milestones.allBadges.filter { it.category == category } }
            .filter { it.second.isNotEmpty() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("me_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Ust Baslik + Ayarlar Butonu
            item(key = "me_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ben",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Kimlik seviyen, kazanımların ve ayarların",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenSettings,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("me_open_settings_btn")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ayarlar")
                    }
                }
            }

            // 2. Asama 3: Eski sifre kullanicilari icin tek seferlik kilit kaldirma hatirlatmasi
            if (state.preferences.isLegacyPasswordLock && !state.preferences.legacyLockPromptDismissed) {
                item(key = "me_legacy_lock_prompt") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("me_legacy_lock_prompt_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Kilidi kapatmak ister misin?",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Uygulama artık giriş şifresiz de açılıyor. İstersen mevcut kilidi şimdi kapatabilirsin; verilerin güvende kalır.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = todayViewModel::disableAppLockFromPrompt,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("me_disable_legacy_lock_btn")
                                ) {
                                    Text("Kilidi Kapat")
                                }
                                OutlinedButton(
                                    onClick = todayViewModel::dismissLegacyLockPrompt,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("me_keep_legacy_lock_btn")
                                ) {
                                    Text("Açık Kalsın")
                                }
                            }
                        }
                    }
                }
            }

            // 3. Asama 5: 7'den fazla aktif aliskanligi olan eski kullanicilara tek seferlik sadeleştirme onerisi
            if (state.suggestedHabitsToQueue.isNotEmpty()) {
                item(key = "me_over_seven_suggestion") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("me_over_seven_suggestion_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = "7 Aktif Odak Önerisi",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "En zorlandığın ${state.suggestedHabitsToQueue.size} alışkanlığı Sıradaki listesine taşıyıp günlük listeyi 7'ye indirmek ister misin? (${state.suggestedHabitsToQueue.joinToString { it.habit.title }})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        todayViewModel.moveSuggestedHabitsToQueue(
                                            state.suggestedHabitsToQueue.map { it.habit.id }
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("me_move_over_seven_btn")
                                ) {
                                    Text("Sıradakine Al")
                                }
                                OutlinedButton(
                                    onClick = todayViewModel::dismissOverSevenSuggestion,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("me_dismiss_over_seven_btn")
                                ) {
                                    Text("Aktif Kalsın")
                                }
                            }
                        }
                    }
                }
            }

            // 4. Tam Sayfa Kimlik Seviye Paneli
            item(key = "me_level_hero") {
                LevelHeroSummaryCard(evolution = state.evolution)
            }

            item(key = "me_level_tabs") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        LevelPanelTab.entries.forEachIndexed { index, tab ->
                            SegmentedButton(
                                selected = selectedLevelTab == tab,
                                onClick = { selectedLevelTab = tab },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = LevelPanelTab.entries.size
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = selectedLevelTab,
                        label = "me_level_tab_content"
                    ) { tab ->
                        when (tab) {
                            LevelPanelTab.LEVELS -> LevelsRoadmapTabContent(evolution = state.evolution)
                            LevelPanelTab.BALANCE -> FourPillarsTabContent(
                                evolution = state.evolution,
                                onOpenHabitAudit = { showHabitAudit = true },
                                showAuditButton = advanced
                            )
                            LevelPanelTab.REWARD -> RewardAndRulesTabContent(
                                evolution = state.evolution,
                                rewardInput = rewardInput,
                                onRewardInputChange = { rewardInput = it },
                                onSaveCustomReward = todayViewModel::setNextRankRewardText,
                                onToggleTodayRestDay = todayViewModel::toggleTodayRestDay
                            )
                        }
                    }
                }
            }

            // 5. Haftalik Ozet Karti
            item(key = "me_weekly_summary") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Haftalık Özet & Kazanımlar",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Bu hafta ortalama %${state.weeklySummary.averageScore} · +${state.weeklySummary.totalVotesThisWeek} oy",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        FilledTonalButton(
                            onClick = onOpenWeeklySummary,
                            modifier = Modifier.testTag("me_open_weekly_summary_btn")
                        ) {
                            Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Özeti Gör")
                        }
                    }
                }
            }

            // 6. Asama 5: Siradaki (Kuyruktaki) Aliskanliklar
            if (state.queuedHabits.isNotEmpty()) {
                item(key = "me_queued_habits") {
                    QueuedHabitsSectionCard(
                        queuedHabits = state.queuedHabits,
                        onActivateNow = todayViewModel::activateQueuedHabitNow
                    )
                }
            }

            // 7. Rozetler ve Odul Kutusu (Tek alanda birlestirilmis)
            item(key = "me_achievements_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Rozetler & Ödüller",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${state.milestones.unlockedCount}/${state.milestones.allBadges.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedAchievementsTab == 0,
                            onClick = { selectedAchievementsTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("me_tab_badges")
                        ) {
                            Text("Kilometre Taşları", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        SegmentedButton(
                            selected = selectedAchievementsTab == 1,
                            onClick = { selectedAchievementsTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("me_tab_rewards")
                        ) {
                            Text("Ödül Kutusu", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (selectedAchievementsTab == 1) {
                item(key = "me_reward_vault_inline") {
                    RewardVaultTabContent(
                        currentPeakStageLevel = state.evolution.peakStage.level,
                        rewardEntries = rewardVaultEntries,
                        onUpsertReward = todayViewModel::upsertRewardVaultEntry,
                        onUpdateReward = todayViewModel::updateRewardVaultDetails,
                        onDeleteReward = todayViewModel::deleteRewardVaultEntry,
                        inline = true
                    )
                }
            } else {
                groupedMilestones.forEach { (category, itemsInCategory) ->
                    item(key = "me_milestone_cat_${category.name}") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            itemsInCategory.forEach { badge ->
                                MilestoneBadgeCard(badge = badge)
                            }
                        }
                    }
                }
            }

            // 8. Gelismis Mod Aciksa Analiz & Tum Verilerim kisayollari
            if (advanced) {
                item(key = "me_advanced_shortcuts") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Gelişmiş Araçlar",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedButton(
                                onClick = onOpenInsights,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("me_open_insights_btn")
                            ) {
                                Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Haftalık Rapor & Analizler")
                            }
                            OutlinedButton(
                                onClick = onOpenAllDataHub,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("me_open_all_data_btn")
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Tüm Verilerimi Gör")
                            }
                        }
                    }
                }
            }

            item(key = "me_bottom_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showHabitAudit) {
        HabitAuditSheet(
            allActiveHabits = state.allActiveHabits,
            onAddRecommended = { spec ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                todayViewModel.addRecommendedHabit(spec)
            },
            onArchiveHabit = { habitId ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                todayViewModel.archiveHabit(habitId)
            },
            onDismiss = { showHabitAudit = false }
        )
    }
}

@Composable
private fun QueuedHabitsSectionCard(
    queuedHabits: List<HabitEntity>,
    onActivateNow: (HabitEntity) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("me_queued_habits_card")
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
                    imageVector = Icons.Rounded.HourglassTop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sıradaki Alışkanlıklar (${queuedHabits.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Bir alışkanlığın Kök kademesine ulaşınca sıradaki otomatik önerilir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            queuedHabits.forEachIndexed { idx, habit ->
                if (idx > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${idx + 1}. ${habit.title}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onActivateNow(habit) },
                        modifier = Modifier.testTag("me_activate_queued_${habit.id}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Şimdi Aç")
                    }
                }
            }
        }
    }
}
