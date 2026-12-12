package com.example.ui.plan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

private data class DailyTimeBlockSpec(
    val bitIndex: Int,
    val timeRange: String,
    val title: String,
    val detail: String,
    val isCritical: Boolean = false
)

private val DAILY_BLOCKS = listOf(
    DailyTimeBlockSpec(
        bitIndex = 0,
        timeRange = "07:00 – 08:00",
        title = "Sabah Hazırlık & Niyet",
        detail = "Ekransız uyanış, soğuk su, su tüketimi ve günün 3 önceliği."
    ),
    DailyTimeBlockSpec(
        bitIndex = 1,
        timeRange = "08:00 – 17:30",
        title = "Ana Yemek: İş & Üretim",
        detail = "Derin odak blokları, ana misyon ve profesyonel disiplin."
    ),
    DailyTimeBlockSpec(
        bitIndex = 2,
        timeRange = "17:30 – 19:30",
        title = "Kritik Alan Değişimi",
        detail = "Bilgisayarı kapat, ekranı terk et; yürüyüş, spor veya fiziksel hareket.",
        isCritical = true
    ),
    DailyTimeBlockSpec(
        bitIndex = 3,
        timeRange = "19:30 – 22:00",
        title = "Gelişim & Sosyal Alan",
        detail = "Kitap, kişisel proje, sağlıklı sosyal temas — pasif kaydırma yok."
    ),
    DailyTimeBlockSpec(
        bitIndex = 4,
        timeRange = "22:00 – 23:00",
        title = "Dijital Kapanış & Ayna",
        detail = "Telefonu odadan çıkar, hesap verebilirlik aynası ve uyku hazırlığı.",
        isCritical = true
    )
)

/**
 * Plan sekmesinin bir parcasi olarak gunun 5 saatlik blok sablonunu sunar.
 * Her blok tek dokunusla tamamlanir ve gunluk olarak yerel bellekte saklanir.
 */
@Composable
fun DailyTimeBlocksCard(
    blocksMask: Int,
    completedCount: Int,
    onToggleBlock: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_time_blocks_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Günlük Saatlik Blok Şablonu",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "$completedCount / ${DAILY_BLOCKS.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { completedCount.toFloat() / DAILY_BLOCKS.size.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(MaterialTheme.shapes.small),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            DAILY_BLOCKS.forEachIndexed { idx, block ->
                val checked = (blocksMask and (1 shl block.bitIndex)) != 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onToggleBlock(block.bitIndex) }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .testTag("plan_block_${block.bitIndex}"),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (checked) "Tamamlandı" else "Tamamla",
                        tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(22.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (block.isCritical) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                }
                            ) {
                                Text(
                                    text = block.timeRange,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (block.isCritical) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = block.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = block.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (idx < DAILY_BLOCKS.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}
