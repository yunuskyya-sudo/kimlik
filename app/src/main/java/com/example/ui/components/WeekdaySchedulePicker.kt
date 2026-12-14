package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.HabitEntity
import com.example.domain.model.LocalDayHelper

/**
 * Belirli Gun Programi Secici (Pzt..Paz):
 * Kullanici ister "Her gun", "Hafta ici", "Pzt-Car-Cum", "Hafta sonu" hazir seceneklerini,
 * isterse tek tek gunleri secebilir. En az 1 gun daima secili kalir.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeekdaySchedulePicker(
    activeDaysMask: Int,
    onMaskChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Hangi günler yapılacak?"
) {
    val effectiveMask = activeDaysMask.takeIf { (it and HabitEntity.ALL_DAYS_MASK) != 0 }
        ?: HabitEntity.ALL_DAYS_MASK
    val dayShortLabels = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
    val dayCount = Integer.bitCount(effectiveMask and HabitEntity.ALL_DAYS_MASK).coerceIn(1, 7)

    val presets = listOf(
        "Her gün" to HabitEntity.ALL_DAYS_MASK,
        "Hafta içi" to HabitEntity.WEEKDAYS_MASK,
        "Pzt-Çar-Cum" to HabitEntity.MON_WED_FRI_MASK,
        "Hafta sonu" to HabitEntity.WEEKEND_MASK
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$dayCount gün / hafta",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Hizli program hazir secenekleri
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            presets.forEach { (label, mask) ->
                FilterChip(
                    selected = (effectiveMask and HabitEntity.ALL_DAYS_MASK) == mask,
                    onClick = { onMaskChanged(mask) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("weekday_preset_$mask")
                )
            }
        }

        // Tek tek 7 gun secim satiri (en az 48dp yukseklik -> erisilebilir dokunma alani)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            dayShortLabels.forEachIndexed { dayIndex, label ->
                val bit = 1 shl dayIndex
                val selected = (effectiveMask and bit) != 0
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .clickable {
                            val toggled = effectiveMask xor bit
                            // En az 1 gun secili kalmali
                            if ((toggled and HabitEntity.ALL_DAYS_MASK) != 0) {
                                onMaskChanged(toggled and HabitEntity.ALL_DAYS_MASK)
                            }
                        }
                        .testTag("weekday_pill_$dayIndex"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Tatil / Hastalik / Gecici Ara Modu Secim Penceresi.
 * Secilen gun araliginda aliskanlik planlanmamis sayilir; puan, tutarlilik ve seri dusmez.
 */
@Composable
fun PauseHabitDialog(
    habit: HabitEntity,
    todayEpochDay: Long = LocalDayHelper.todayEpochDay(),
    onPauseDays: (days: Int?) -> Unit,
    onResume: () -> Unit,
    onDismiss: () -> Unit
) {
    val isCurrentlyPaused = habit.isPausedOnEpochDay(todayEpochDay)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.BeachAccess,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (isCurrentlyPaused) "Tatil / Ara Modu Aktif" else "Tatil / Ara Modu",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isCurrentlyPaused) {
                        val endLabel = habit.pauseEndEpochDay?.let {
                            "${LocalDayHelper.formatEpochDayShort(it)} tarihine kadar"
                        } ?: "süresiz olarak"
                        "\"${habit.title}\" $endLabel ara modunda. Bu günlerde puanın, tutarlılığın ve serin korunur."
                    } else {
                        "Hastalık, seyahat veya mola dönemlerinde \"${habit.title}\" için geçici ara verebilirsin. Ara verilen günlerde puanın ve serin düşmez."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val options = listOf(
                    "3 Gün Ara Ver" to 3,
                    "7 Gün (1 Hafta)" to 7,
                    "14 Gün (2 Hafta)" to 14,
                    "Süresiz Duraklat (İstediğimde açarım)" to null
                )

                options.forEach { (label, days) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPauseDays(days) }
                            .testTag("pause_option_${days ?: "indefinite"}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val untilText = days?.let {
                                LocalDayHelper.formatEpochDayShort(todayEpochDay + it.toLong() - 1L)
                            } ?: "Açık uçlu"
                            Text(
                                text = untilText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (isCurrentlyPaused) {
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = onResume,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pause_dialog_resume_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Ara Modunu Bitir ve Devam Et")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    )
}
