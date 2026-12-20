package com.example.ui.motivation

import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.IconButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.HabitEntity
import com.example.domain.model.MilestoneCategory
import com.example.ui.components.ProfileAvatar
import com.example.ui.settings.SettingsSectionTab
import com.example.ui.today.FourPillarsTabContent
import com.example.ui.today.HabitAuditSheet
import com.example.ui.today.LevelHeroSummaryCard
import com.example.ui.today.LevelPanelTab
import com.example.ui.today.LevelsRoadmapTabContent
import com.example.ui.today.RewardAndRulesTabContent
import com.example.ui.today.TodayViewModel

/**
 * Asama 3: "Ben" Profil Merkezi.
 * Yukaridan asagiya:
 * 1) Profil ust karti (72dp evre cerceveli avatar, ad, kimlik ifadeleri, "Profili duzenle")
 * 2) Evre karti + yol haritasi sekmeleri
 * 3) Rozetler ve oduller (kazanilanlar renkli, kilitliler soluk + kilit ikonu)
 * 4) Kazanimlar (tasarruf edilen para / kazanilan zaman + haftalik ozet)
 * 5) Istatistikler (aktif gun sayisi, en uzun seri, bu ay ortalama Gunluk Puan)
 * 6) Ayarlar listesi (Ayarlar, Bildirimler, Veri ve Yedek, Gizlilik)
 */
@Composable
fun MeScreen(
    todayViewModel: TodayViewModel,
    onOpenSettings: () -> Unit,
    onOpenWeeklySummary: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenAllDataHub: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettingsTab: (SettingsSectionTab) -> Unit = { onOpenSettings() },
    onOpenAppearance: () -> Unit = {},
    profileMode: Boolean = false,
    onOpenProfile: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null
) {
    val state by todayViewModel.uiState.collectAsStateWithLifecycle()
    val rewardVaultEntries by todayViewModel.rewardVaultEntries.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val advanced = state.preferences.advancedFeaturesEnabled

    var selectedLevelTab by remember { mutableStateOf(LevelPanelTab.LEVELS) }
    var selectedAchievementsTab by remember { mutableIntStateOf(0) } // 0: Rozetler, 1: Odul Kutusu
    var rewardInput by remember(state.preferences.nextRankRewardText) {
        mutableStateOf(state.preferences.nextRankRewardText)
    }
    var showHabitAudit by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    // Android Photo Picker (sifir depolama izni)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            todayViewModel.updateProfilePhoto(context, uri)
        }
    }

    val groupedMilestones = remember(state.milestones) {
        MilestoneCategory.entries
            .map { category -> category to state.milestones.allBadges.filter { it.category == category } }
            .filter { it.second.isNotEmpty() }
    }

    val identityStatementLine = remember(state.identities) {
        state.identities.map { it.title.trim() }.filter { it.isNotEmpty() }.joinToString(" · ")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("me_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (profileMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onNavigateBack != null) {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("profile_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri dön")
                    }
                }
                Text(
                    text = "Profil",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = if (onNavigateBack == null) 16.dp else 0.dp)
                )
            }
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Profil Ust Karti (72dp Evre Cerceveli Avatar + Ad + Kimlik ifadeleri + Profili Duzenle)
            item(key = "me_profile_header") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (profileMode) Modifier else Modifier.clickable(
                                onClickLabel = "Profili aç",
                                onClick = onOpenProfile
                            )
                        )
                        .testTag("me_profile_header_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ProfileAvatar(
                            displayName = state.preferences.displayName,
                            photoPath = state.preferences.profilePhotoPath.orEmpty(),
                            stageLevel = state.evolution.currentStage.level,
                            size = 72.dp,
                            photoVersion = state.photoVersion,
                            onClick = { if (profileMode) showEditProfileDialog = true else onOpenProfile() },
                            contentDescription = if (profileMode) "Profil fotoğrafını düzenle" else "Profili aç",
                            modifier = Modifier.testTag("me_profile_avatar")
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = state.preferences.displayName.ifBlank { "Profilini oluştur" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("me_profile_display_name")
                            )
                            Text(
                                text = identityStatementLine.ifBlank {
                                    "Evre ${state.evolution.currentStage.romanNumeral} · ${state.evolution.currentStage.title}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            if (!profileMode) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Profilini gör",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else OutlinedButton(
                                onClick = { showEditProfileDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("me_edit_profile_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Profili düzenle",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Eski sifre kullanicilari icin tek seferlik kilit kaldirma hatirlatmasi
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

            // 7'den fazla aktif aliskanligi olan eski kullanicilara sadeleştirme onerisi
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

            if (profileMode) {
            // 2. Evre Karti + Yol Haritasi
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

            // Siradaki (Kuyruktaki) Aliskanliklar
            if (state.queuedHabits.isNotEmpty()) {
                item(key = "me_queued_habits") {
                    QueuedHabitsSectionCard(
                        queuedHabits = state.queuedHabits,
                        onActivateNow = todayViewModel::activateQueuedHabitNow
                    )
                }
            }

            // 3. Rozetler ve Oduller (Tek alanda; kazanilanlar renkli, kilitliler soluk + kilit ikonu)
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
                            Text("Rozetler", maxLines = 1, overflow = TextOverflow.Ellipsis)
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

            // 4. Kazanimlar (Tasarruf edilen para, kazanilan zaman + Haftalik ozet)
            item(key = "me_gains_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("me_gains_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Kazanımlar",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Bu hafta ortalama %${state.weeklySummary.averageScore} · +${state.weeklySummary.totalVotesThisWeek} oy",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = onOpenWeeklySummary,
                                modifier = Modifier.testTag("me_open_weekly_summary_btn")
                            ) {
                                Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Özet")
                            }
                        }

                        state.smokingSavings?.let { savings ->
                            if (savings.totalMoneySavedTl > 0.0 || savings.totalCigarettesAvoided > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ProfileMetricBox(
                                        value = "${savings.totalMoneySavedTl.toInt()} ₺",
                                        label = "Tasarruf",
                                        modifier = Modifier.weight(1f)
                                    )
                                    val reclaimedMinutes = savings.totalCigarettesAvoided * 7
                                    val hours = reclaimedMinutes / 60
                                    val mins = reclaimedMinutes % 60
                                    val timeStr = if (hours > 0) "${hours}sa ${mins}dk" else "${mins} dk"
                                    ProfileMetricBox(
                                        value = timeStr,
                                        label = "Kazanılan zaman",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Istatistikler Karti (Aktif gun, En uzun seri, Bu ay ortalama Gunluk Puan)
            item(key = "me_stats_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("me_stats_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "İstatistikler",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProfileMetricBox(
                                value = "${state.activeDaysCount}",
                                label = "Aktif gün",
                                modifier = Modifier.weight(1f)
                            )
                            ProfileMetricBox(
                                value = "${state.longestStreakAllHabits}g",
                                label = "En uzun seri",
                                modifier = Modifier.weight(1f)
                            )
                            ProfileMetricBox(
                                value = "%${state.thisMonthAverageDailyScore}",
                                label = "Bu ay ort.",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            }

            if (!profileMode) {
            // 6. Ayarlar Listesi (Ayarlar, Bildirimler, Veri ve Yedek, Gizlilik)
            item(key = "me_settings_list") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("me_settings_list_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        MeSettingsListRow(
                            icon = Icons.Rounded.Palette,
                            title = "Görünüm",
                            subtitle = "Kart görünümü, tema, renk ve animasyonlar",
                            onClick = onOpenAppearance,
                            testTag = "me_open_appearance_btn"
                        )
                        SettingsSectionTab.entries.forEach { section ->
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            MeSettingsListRow(
                                icon = section.meIcon(),
                                title = section.label,
                                subtitle = section.subtitle,
                                onClick = { onOpenSettingsTab(section) },
                                testTag = "me_open_settings_${section.name.lowercase()}"
                            )
                        }
                    }
                }
            }

            // Gelismis Mod Aciksa Analiz & Tum Verilerim kisayollari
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

            }

            item(key = "me_bottom_spacer") {
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            currentName = state.preferences.displayName,
            photoPath = state.preferences.profilePhotoPath.orEmpty(),
            stageLevel = state.evolution.currentStage.level,
            photoVersion = state.photoVersion,
            onPickPhoto = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemovePhoto = {
                todayViewModel.removeProfilePhoto(context)
            },
            onSaveName = { newName ->
                todayViewModel.updateDisplayName(newName)
                showEditProfileDialog = false
            },
            onDismiss = { showEditProfileDialog = false }
        )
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
private fun EditProfileDialog(
    currentName: String,
    photoPath: String,
    stageLevel: Int,
    photoVersion: Long,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSaveName: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameDraft by remember(currentName) { mutableStateOf(currentName) }
    val hasPhoto = photoPath.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Profili düzenle",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileAvatar(
                    displayName = nameDraft,
                    photoPath = photoPath,
                    stageLevel = stageLevel,
                    size = 72.dp,
                    photoVersion = photoVersion,
                    onClick = onPickPhoto
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onPickPhoto,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_change_photo_btn")
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Fotoğrafı değiştir", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (hasPhoto) {
                        OutlinedButton(
                            onClick = onRemovePhoto,
                            modifier = Modifier.testTag("profile_remove_photo_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Fotoğrafı kaldır",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Kaldır")
                        }
                    }
                }

                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { if (it.length <= 40) nameDraft = it },
                    label = { Text("Görünen adın") },
                    placeholder = { Text("Örn. Ahmet") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_display_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveName(nameDraft) },
                modifier = Modifier.testTag("profile_save_btn")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        }
    )
}

@Composable
private fun ProfileMetricBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MeSettingsListRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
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


private fun SettingsSectionTab.meIcon(): androidx.compose.ui.graphics.vector.ImageVector = when (this) {
    SettingsSectionTab.NOTIFICATIONS -> Icons.Rounded.NotificationsActive
    SettingsSectionTab.DATA -> Icons.Rounded.Backup
    SettingsSectionTab.ACCOUNT -> Icons.Rounded.Security
    SettingsSectionTab.HABITS -> Icons.Rounded.Inventory2
    SettingsSectionTab.THEME -> Icons.Rounded.Tune
    SettingsSectionTab.ABOUT -> Icons.Rounded.Info
}
