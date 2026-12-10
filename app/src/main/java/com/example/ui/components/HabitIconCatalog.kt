package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleanHands
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmokeFree
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitType
import java.util.Locale

data class HabitIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Aliskanliklar icin profesyonel Material Symbols simge katalogu ve akilli otomatik eslestirici.
 */
object HabitIconCatalog {

    val options: List<HabitIconOption> = listOf(
        HabitIconOption("smoke_free", "Sigara", Icons.Rounded.SmokeFree),
        HabitIconOption("bedtime", "Uyku", Icons.Rounded.Bedtime),
        HabitIconOption("fitness", "Spor", Icons.Rounded.FitnessCenter),
        HabitIconOption("book", "Kitap", Icons.Rounded.MenuBook),
        HabitIconOption("record_voice", "Diksiyon", Icons.Rounded.RecordVoiceOver),
        HabitIconOption("meditation", "Meditasyon", Icons.Rounded.SelfImprovement),
        HabitIconOption("event_note", "Plan", Icons.Rounded.EventNote),
        HabitIconOption("shield", "İrade", Icons.Rounded.Shield),
        HabitIconOption("esports", "Oyun", Icons.Rounded.SportsEsports),
        HabitIconOption("live_tv", "Dizi/Anime", Icons.Rounded.LiveTv),
        HabitIconOption("clean_hands", "Bakım", Icons.Rounded.CleanHands),
        HabitIconOption("face", "Yüz Bakımı", Icons.Rounded.FaceRetouchingNatural),
        HabitIconOption("run", "Yürüyüş", Icons.Rounded.DirectionsRun),
        HabitIconOption("water", "Su", Icons.Rounded.WaterDrop),
        HabitIconOption("work", "Odak/İş", Icons.Rounded.WorkOutline),
        HabitIconOption("school", "Öğrenme", Icons.Rounded.School),
        HabitIconOption("savings", "Tasarruf", Icons.Rounded.Savings),
        HabitIconOption("music", "Müzik", Icons.Rounded.MusicNote),
        HabitIconOption("bolt", "Enerji", Icons.Rounded.Bolt),
        HabitIconOption("star", "Kimlik", Icons.Rounded.AutoAwesome)
    )

    private val byKey: Map<String, HabitIconOption> = options.associateBy { it.key }

    fun resolveKey(iconKey: String, habitTitle: String, habitType: HabitType): String {
        if (iconKey.isNotBlank() && byKey.containsKey(iconKey)) {
            return iconKey
        }
        val t = habitTitle.lowercase(Locale("tr", "TR"))
        return when {
            t.contains("sigara") || t.contains("nikotin") || t.contains("tütün") -> "smoke_free"
            t.contains("uyku") || t.contains("uyu") || t.contains("yat") -> "bedtime"
            t.contains("spor") || t.contains("ağırlık") || t.contains("gym") || t.contains("antrenman") -> "fitness"
            t.contains("kitap") || t.contains("oku") -> "book"
            t.contains("diksiyon") || t.contains("konuş") || t.contains("ses") -> "record_voice"
            t.contains("meditasyon") || t.contains("nefes") || t.contains("farkındalık") -> "meditation"
            t.contains("plan") || t.contains("görev") || t.contains("not") -> "event_note"
            t.contains("oyun") || t.contains("game") -> "esports"
            t.contains("anime") || t.contains("dizi") || t.contains("film") -> "live_tv"
            t.contains("diş") || t.contains("fırça") || t.contains("duş") || t.contains("temiz") -> "clean_hands"
            t.contains("yüz") || t.contains("cilt") || t.contains("bakım") -> "face"
            t.contains("yürü") || t.contains("koş") || t.contains("sahil") -> "run"
            t.contains("su") || t.contains("iç") -> "water"
            t.contains("testosteron") || t.contains("irade") || t.contains("pmo") || t.contains("bırak") -> "shield"
            t.contains("çalış") || t.contains("odak") || t.contains("iş") -> "work"
            t.contains("ders") || t.contains("öğren") || t.contains("dil") -> "school"
            t.contains("para") || t.contains("birik") || t.contains("tasarruf") -> "savings"
            habitType == HabitType.BAD -> "shield"
            else -> "star"
        }
    }

    fun resolveIcon(iconKey: String, habitTitle: String, habitType: HabitType): ImageVector {
        val key = resolveKey(iconKey, habitTitle, habitType)
        return byKey[key]?.icon ?: if (habitType == HabitType.BAD) Icons.Rounded.Shield else Icons.Rounded.AutoAwesome
    }
}

/**
 * Aliskanlik listeleri ve detay basligi icin dengeli, goz yormayan profesyonel simge rozeti.
 */
@Composable
fun HabitIconBadge(
    iconKey: String,
    habitTitle: String,
    habitType: HabitType,
    isCompleted: Boolean = false,
    size: Dp = 38.dp,
    iconSize: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val isBad = habitType == HabitType.BAD
    val vector = HabitIconCatalog.resolveIcon(iconKey, habitTitle, habitType)

    val containerColor: Color = when {
        isCompleted && isBad -> MaterialTheme.colorScheme.secondaryContainer
        isCompleted -> MaterialTheme.colorScheme.primaryContainer
        isBad -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor: Color = when {
        isCompleted && isBad -> MaterialTheme.colorScheme.onSecondaryContainer
        isCompleted -> MaterialTheme.colorScheme.primary
        isBad -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = vector,
            contentDescription = habitTitle,
            tint = contentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Aliskanlik olusturma ve duzenleme ekranlari icin yatay profesyonel simge secici.
 */
@Composable
fun HabitIconPickerSection(
    selectedKey: String,
    habitTitle: String,
    habitType: HabitType,
    onSelectKey: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveKey = HabitIconCatalog.resolveKey(selectedKey, habitTitle, habitType)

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
                text = "Alışkanlık Simgesi",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = HabitIconCatalog.options.firstOrNull { it.key == effectiveKey }?.label ?: "Otomatik",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        LazyRow(
            contentPadding = PaddingValues(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HabitIconCatalog.options, key = { it.key }) { option ->
                val isSelected = option.key == effectiveKey
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectKey(option.key) }
                        .testTag("habit_icon_option_${option.key}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = option.label,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}
