package com.example.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitIconBadge

/**
 * Aliskanliklar ekranindan dogrudan acilan Arsivlenen Aliskanliklar alt sayfasi.
 * Kullanici arsivledigi aliskanliklari istedigi zaman gorebilir, gecmis istatistiklerini
 * incelemek icin detayina girebilir, tek dokunusla geri aktif edebilir veya kalici silebilir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchivedHabitsSheet(
    archivedHabits: List<HabitEntity>,
    onOpenHabitDetail: (Long) -> Unit,
    onRestoreHabit: (HabitEntity) -> Unit,
    onDeleteHabitPermanently: (HabitEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingDeleteHabit by remember { mutableStateOf<HabitEntity?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("archived_habits_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Archive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(9.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Arşivlenen Alışkanlıklar (${archivedHabits.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Geçmiş kayıtların ve kimlik oyların güvenle korunur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (archivedHabits.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Henüz arşivlenmiş alışkanlığın yok",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Bir alışkanlığı ara vermek için üzerine dokunup Arşivle seçeneğini veya detay sayfasının sağ üstündeki Arşiv simgesini kullanabilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    text = "Geçmiş takvimini görmek için üzerine dokun, geri almak için Geri Al'a veya kalıcı silmek için çöp kutusuna bas.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(archivedHabits, key = { it.id }) { habit ->
                        ArchivedHabitSheetRow(
                            habit = habit,
                            onOpenDetail = { onOpenHabitDetail(habit.id) },
                            onRestore = { onRestoreHabit(habit) },
                            onRequestDelete = { pendingDeleteHabit = habit }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }

    pendingDeleteHabit?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteHabit = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Kalıcı Olarak Silinsin mi?") },
            text = {
                Text(
                    "\"${target.title}\" ve bu alışkanlığa ait tüm geçmiş gün kayıtları kalıcı olarak silinir. Bu işlem geri alınamaz."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteHabit = null
                        onDeleteHabitPermanently(target)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("sheet_confirm_delete_archived_habit")
                ) {
                    Text("Kalıcı Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteHabit = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun ArchivedHabitSheetRow(
    habit: HabitEntity,
    onOpenDetail: () -> Unit,
    onRestore: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val subtitle = buildString {
        append(if (habit.type == HabitType.BAD) "Bırakma / Koruma" else "İnşa")
        habit.targetValue?.let { target ->
            append(" · ")
            append(LocalDayHelper.formatDecimalCompact(target))
            if (habit.targetUnit.isNotBlank()) {
                append(" ")
                append(habit.targetUnit)
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("archived_habit_open_${habit.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HabitIconBadge(
                iconKey = habit.iconKey,
                habitTitle = habit.title,
                habitType = habit.type,
                isCompleted = false,
                size = 38.dp,
                iconSize = 19.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Detayları incele",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            FilledTonalButton(
                onClick = onRestore,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .testTag("sheet_restore_archived_habit_${habit.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = "Geri Aktif Et",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Geri Al",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            IconButton(
                onClick = onRequestDelete,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("sheet_delete_archived_habit_${habit.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Kalıcı olarak sil",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
