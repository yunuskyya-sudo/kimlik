package com.example.ui.components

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
 * Ustalik rozetine dokunuldugunda acilan 5 kademeli onizleme alt sayfasi.
 * Kilitli kademeler hafif soluk + kilit ikonu ile gosterilir; bir sonraki kademeye kalan gun ve 2 dk hatirlatmasi yer alir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitMasteryPreviewSheet(
    item: HabitDashboardItem,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val mastery = item.mastery
    val isBad = item.habit.type == HabitType.BAD
    val nextTier = mastery.nextTier
    val daysRemaining = if (nextTier != null) {
        ceil((nextTier.minAccumulatedDays - mastery.accumulatedDays).coerceAtLeast(0.0)).toInt()
    } else {
        0
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("habit_mastery_preview_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = item.habit.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (nextTier != null) {
                    "${nextTier.title} kademesine $daysRemaining gün kaldı · ${mastery.summaryLine}"
                } else {
                    "En üst kademe: ${mastery.tier.title} (${habitMasteryMeaning(mastery.tier)})"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("mastery_preview_remaining_text")
            )

            val twoMin = item.habit.twoMinuteVersion.trim()
            if (twoMin.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "2 dk adımı: $twoMin",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            HabitMasteryTier.entries.forEach { tier ->
                val isCurrent = tier == mastery.tier
                val isLocked = tier.level > mastery.tier.level
                val palette = resolveHabitMasteryPalette(
                    tier = tier,
                    isBad = isBad,
                    isNoToday = false,
                    cardStyle = CardDesignStyle.SOFT_ELEVATED,
                    isYesToday = !isLocked
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isLocked) 0.58f else 1f)
                        .habitMasteryCardSurface(
                            palette = palette,
                            tier = tier,
                            cornerRadius = 18.dp,
                            isHighlighted = isCurrent,
                            allowContinuousAnimation = !isLocked && isCurrent
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("mastery_preview_tier_${tier.level}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Sv.${tier.level} · ${tier.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor
                                )
                                if (isCurrent) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = palette.badgeBg
                                    ) {
                                        Text(
                                            text = "Mevcut",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.badgeFg,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${habitMasteryMeaning(tier)} · ${tier.shortHint}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.subtitleColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(8.dp))
                        if (isLocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Kilitli kademe",
                                tint = palette.subtitleColor,
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (tier == HabitMasteryTier.IDENTITY) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Zirve kademe",
                                tint = palette.accentBarColor,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Ulaşıldı",
                                tint = palette.accentBarColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

fun habitMasteryMeaning(tier: HabitMasteryTier): String = when (tier) {
    HabitMasteryTier.SEED -> "İlk adımlar atılıyor"
    HabitMasteryTier.SPROUT -> "Ritim yeşeriyor"
    HabitMasteryTier.ROOT -> "Alışkanlık kök salıyor"
    HabitMasteryTier.TRUNK -> "Güçlü ve istikrarlı gövde"
    HabitMasteryTier.IDENTITY -> "Artık senin kimliğinin parçası"
}
