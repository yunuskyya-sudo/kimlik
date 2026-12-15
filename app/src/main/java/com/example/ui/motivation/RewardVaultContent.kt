package com.example.ui.motivation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.RewardVaultEntryEntity
import com.example.domain.model.IdentityEvolutionEngine

private data class DisplayRewardItem(
    val sourceKey: String,
    val title: String,
    val rewardText: String,
    val category: String,
    val isUnlocked: Boolean,
    val isClaimed: Boolean,
    val memoryNote: String,
    val isCustom: Boolean,
    val persisted: RewardVaultEntryEntity?
)

/**
 * Odul ve Basari Kutusu icerigi:
 * - Ulasilan ve yaklasan Kimlik Evresi odullerini "Bekliyor / Alindi" durumuyla listeler
 * - Her odul icin kisisel ani notu ekleme ve odul metnini ozellestirme imkani verir
 * - Kullanicinin kendi kisisel odullerini eklemesine izin verir
 */
@Composable
fun RewardVaultTabContent(
    currentPeakStageLevel: Int,
    rewardEntries: List<RewardVaultEntryEntity>,
    onUpsertReward: (sourceKey: String, title: String, rewardText: String, category: String, isClaimed: Boolean, memoryNote: String) -> Unit,
    onUpdateReward: (entry: RewardVaultEntryEntity, rewardText: String, memoryNote: String, isClaimed: Boolean) -> Unit,
    onDeleteReward: (Long) -> Unit,
    inline: Boolean = false
) {
    val persistedByKey = remember(rewardEntries) { rewardEntries.associateBy { it.sourceKey } }

    val stageItems = remember(currentPeakStageLevel, persistedByKey) {
        IdentityEvolutionEngine.stages.map { stage ->
            val key = "stage_${stage.level}"
            val saved = persistedByKey[key]
            DisplayRewardItem(
                sourceKey = key,
                title = "Evre ${stage.romanNumeral} · ${stage.title}",
                rewardText = saved?.rewardText?.takeIf { it.isNotBlank() } ?: stage.defaultReward,
                category = "EVRE",
                isUnlocked = stage.level <= currentPeakStageLevel || saved != null,
                isClaimed = saved?.isClaimed == true,
                memoryNote = saved?.memoryNote.orEmpty(),
                isCustom = false,
                persisted = saved
            )
        }
    }

    val customItems = remember(rewardEntries) {
        rewardEntries
            .filter { !it.sourceKey.startsWith("stage_") }
            .map { entry ->
                DisplayRewardItem(
                    sourceKey = entry.sourceKey,
                    title = entry.title,
                    rewardText = entry.rewardText,
                    category = entry.category,
                    isUnlocked = true,
                    isClaimed = entry.isClaimed,
                    memoryNote = entry.memoryNote,
                    isCustom = true,
                    persisted = entry
                )
            }
    }

    val allItems = remember(stageItems, customItems) { customItems + stageItems }
    val claimedCount = remember(allItems) { allItems.count { it.isClaimed } }
    val pendingCount = remember(allItems) { allItems.count { it.isUnlocked && !it.isClaimed } }

    var editingItem by remember { mutableStateOf<DisplayRewardItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val onToggleItemClaimed: (DisplayRewardItem) -> Unit = { item ->
        val nextClaimed = !item.isClaimed
        if (item.persisted != null) {
            onUpdateReward(item.persisted, item.rewardText, item.memoryNote, nextClaimed)
        } else {
            onUpsertReward(
                item.sourceKey,
                item.title,
                item.rewardText,
                item.category,
                nextClaimed,
                item.memoryNote
            )
        }
    }

    if (inline) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reward_vault_list"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VaultStatPill(label = "Alındı", value = "$claimedCount", highlight = true, modifier = Modifier.weight(1f))
                VaultStatPill(label = "Bekliyor", value = "$pendingCount", highlight = false, modifier = Modifier.weight(1f))
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("reward_vault_add_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ekle")
                }
            }
            allItems.forEach { item ->
                RewardVaultCard(
                    item = item,
                    onToggleClaimed = { onToggleItemClaimed(item) },
                    onEdit = { editingItem = item },
                    onDelete = item.persisted?.takeIf { item.isCustom }?.let { entry ->
                        { onDeleteReward(entry.id) }
                    }
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("reward_vault_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VaultStatPill(label = "Alındı", value = "$claimedCount", highlight = true, modifier = Modifier.weight(1f))
                    VaultStatPill(label = "Bekliyor", value = "$pendingCount", highlight = false, modifier = Modifier.weight(1f))
                    FilledTonalButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("reward_vault_add_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ekle")
                    }
                }
            }

            items(allItems, key = { it.sourceKey }) { item ->
                RewardVaultCard(
                    item = item,
                    onToggleClaimed = { onToggleItemClaimed(item) },
                    onEdit = { editingItem = item },
                    onDelete = item.persisted?.takeIf { item.isCustom }?.let { entry ->
                        { onDeleteReward(entry.id) }
                    }
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    editingItem?.let { target ->
        RewardEditDialog(
            item = target,
            onDismiss = { editingItem = null },
            onSave = { newRewardText, newMemory, claimed ->
                if (target.persisted != null) {
                    onUpdateReward(target.persisted, newRewardText, newMemory, claimed)
                } else {
                    onUpsertReward(
                        target.sourceKey,
                        target.title,
                        newRewardText,
                        target.category,
                        claimed,
                        newMemory
                    )
                }
                editingItem = null
            }
        )
    }

    if (showAddDialog) {
        AddCustomRewardDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, rewardText, memoryNote ->
                val key = "custom_${System.currentTimeMillis()}"
                onUpsertReward(key, title, rewardText, "KISISEL", false, memoryNote)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun VaultStatPill(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RewardVaultCard(
    item: DisplayRewardItem,
    onToggleClaimed: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val containerColor = when {
        item.isClaimed -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        item.isUnlocked -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val borderColor = when {
        item.isClaimed -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        item.isUnlocked -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reward_vault_item_${item.sourceKey}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        item.isClaimed -> MaterialTheme.colorScheme.primary
                        item.isUnlocked -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                item.isClaimed -> Icons.Rounded.CheckCircle
                                item.isUnlocked -> Icons.Rounded.CardGiftcard
                                else -> Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            tint = when {
                                item.isClaimed -> MaterialTheme.colorScheme.onPrimary
                                item.isUnlocked -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (item.isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = item.rewardText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (item.isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (item.isUnlocked) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (item.isClaimed) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleClaimed)
                            .testTag("reward_toggle_${item.sourceKey}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isClaimed) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (item.isClaimed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (item.isClaimed) "Alındı" else "Bekliyor",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isClaimed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            if (item.memoryNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Anı notu: ${item.memoryNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            if (item.isUnlocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("reward_edit_${item.sourceKey}")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (item.memoryNote.isBlank()) "Anı Ekle / Düzenle" else "Düzenle")
                    }
                    if (onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Ödülü sil",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardEditDialog(
    item: DisplayRewardItem,
    onDismiss: () -> Unit,
    onSave: (rewardText: String, memoryNote: String, isClaimed: Boolean) -> Unit
) {
    var rewardText by remember(item.sourceKey) { mutableStateOf(item.rewardText) }
    var memoryNote by remember(item.sourceKey) { mutableStateOf(item.memoryNote) }
    var isClaimed by remember(item.sourceKey) { mutableStateOf(item.isClaimed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = rewardText,
                    onValueChange = { rewardText = it },
                    label = { Text("Ödülün") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memoryNote,
                    onValueChange = { memoryNote = it },
                    label = { Text("Anı / Dönüm Noktası Notu") },
                    placeholder = { Text("Bu aşamaya ulaştığında ne hissettin?") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ödül alındı olarak işaretle", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isClaimed, onCheckedChange = { isClaimed = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(rewardText, memoryNote, isClaimed) },
                enabled = rewardText.isNotBlank()
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
private fun AddCustomRewardDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, rewardText: String, memoryNote: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var rewardText by remember { mutableStateOf("") }
    var memoryNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kişisel Ödül Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Dönüm Noktası (Örn. 30 Gün Spor)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rewardText,
                    onValueChange = { rewardText = it },
                    label = { Text("Kendine Vereceğin Ödül") },
                    placeholder = { Text("Örn. Yeni koşu ayakkabısı veya güzel bir kahve") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memoryNote,
                    onValueChange = { memoryNote = it },
                    label = { Text("Not (isteğe bağlı)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, rewardText, memoryNote) },
                enabled = title.isNotBlank() && rewardText.isNotBlank()
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}
