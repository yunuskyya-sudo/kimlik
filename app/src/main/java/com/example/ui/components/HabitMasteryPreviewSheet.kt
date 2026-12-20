package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitType
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.HabitMasteryTier
import kotlin.math.ceil

/**
 * Seviye alt sayfasi (sade): ust kisimda mevcut seviye ve bir sonrakine ilerleme,
 * altinda 5 seviyelik dikey yol. Surekli animasyon yok; renkler temadan gelir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitMasteryPreviewSheet(
    item: HabitDashboardItem,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    val mastery = item.mastery
    val nextTier = mastery.nextTier
    val daysRemaining = if (nextTier != null) {
        mastery.daysToNextTier.coerceAtLeast(
            ceil((nextTier.minAccumulatedDays - mastery.accumulatedDays).coerceAtLeast(0.0)).toInt()
        ).coerceAtLeast(1)
    } else 0
    val progress = if (nextTier == null) 1f else mastery.progressToNext.coerceIn(0f, 1f)
    val streak = item.activeStreakDays.coerceAtLeast(mastery.activeStreakDays)
    val habitTint = HabitColor.fromKey(item.habit.colorKey).resolve()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("habit_mastery_preview_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Baslik
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            habitTint?.copy(alpha = 0.22f)?.compositeOver(cs.surface)
                                ?: if (mastery.tier.level == 5) cs.tertiaryContainer else cs.primaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${mastery.tier.level}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = habitTint ?: if (mastery.tier.level == 5) cs.onTertiaryContainer else cs.onPrimaryContainer
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.habit.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Seviye ${mastery.tier.level} · ${mastery.tier.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            // Ilerleme
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (nextTier != null) "${nextTier.title} seviyesine $daysRemaining gün" else "En üst seviyedesin",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mastery_preview_remaining_text")
                    )
                    Text(
                        text = "%${(progress * 100).toInt()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = habitTint ?: if (mastery.tier.level == 5) cs.tertiary else cs.primary,
                    trackColor = cs.surfaceContainerHighest
                )
            }

            // Uc net sayi
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.surfaceContainerLow)
            ) {
                SheetStat(label = "Seri", value = "$streak gün", modifier = Modifier.weight(1f))
                SheetStat(label = "Son 28 gün", value = "%${mastery.recent28RatePercent}", modifier = Modifier.weight(1f))
                SheetStat(label = "Toplam", value = "${mastery.accumulatedDaysRounded} gün", modifier = Modifier.weight(1f))
            }

            val twoMin = item.habit.twoMinuteVersion.trim()
            if (twoMin.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("2 dakikalık adım", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Text(twoMin, style = MaterialTheme.typography.bodyMedium)
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

            // 5 seviyelik dikey yol
            Text("Seviyeler", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Column {
                HabitMasteryTier.entries.forEachIndexed { index, tier ->
                    val reached = tier.level <= mastery.tier.level
                    val isCurrent = tier == mastery.tier
                    val dotColor = when {
                        isCurrent && tier.level == 5 -> cs.tertiary
                        reached -> cs.primary
                        else -> cs.outlineVariant
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mastery_preview_tier_${tier.level}"),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(24.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 22.dp else 18.dp)
                                    .clip(CircleShape)
                                    .background(if (reached) dotColor else cs.surface)
                                    .border(2.dp, dotColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (reached && !isCurrent) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(12.dp))
                                }
                            }
                            if (index < HabitMasteryTier.entries.size - 1) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(34.dp)
                                        .background(if (tier.level < mastery.tier.level) cs.primary else cs.outlineVariant.copy(alpha = 0.6f))
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f).padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${tier.level} · ${tier.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = if (reached) cs.onSurface else cs.onSurfaceVariant
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "Şu an",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onPrimaryContainer,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(cs.primaryContainer)
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                                if (!reached) {
                                    Icon(Icons.Rounded.Lock, contentDescription = "Kilitli", tint = cs.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                text = "${habitMasteryMeaning(tier)} · ${tier.shortHint}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

fun habitMasteryMeaning(tier: HabitMasteryTier): String = when (tier) {
    HabitMasteryTier.SEED -> "İlk adımlar atılıyor"
    HabitMasteryTier.SPROUT -> "Ritim yeşeriyor"
    HabitMasteryTier.ROOT -> "Alışkanlık kök salıyor"
    HabitMasteryTier.TRUNK -> "Güçlü ve istikrarlı gövde"
    HabitMasteryTier.IDENTITY -> "Artık senin kimliğinin parçası"
}
