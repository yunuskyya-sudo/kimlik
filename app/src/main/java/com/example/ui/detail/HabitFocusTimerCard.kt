package com.example.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.repository.SmokingSavingsSummary
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Aliskanlik ici Odak, Okuma & Nefes Zamanlayicisi.
 * Sure bittiginde veya "Bitir & Kaydet"e basildiginda gecen sureyi aliskanliga otomatik isler.
 */
@Composable
fun HabitFocusTimerCard(
    habit: HabitEntity,
    onCompleteTimerSession: (elapsedMinutes: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val titleLower = remember(habit.title) { habit.title.lowercase(Locale("tr", "TR")) }
    val unitLower = remember(habit.targetUnit) { habit.targetUnit.lowercase(Locale("tr", "TR")) }
    val isMinuteHabit = unitLower.contains("dk") || unitLower.contains("dakika")
    val isMeditationOrBreath = titleLower.contains("meditasyon") || titleLower.contains("nefes")
    val isSuggestedOpen = isMinuteHabit || isMeditationOrBreath ||
        titleLower.contains("kitap") || titleLower.contains("diksiyon")

    val defaultMinutes = remember(habit.id, habit.targetValue) {
        when {
            isMinuteHabit && habit.targetValue != null -> habit.targetValue.roundToInt().coerceIn(2, 60)
            isMeditationOrBreath || titleLower.contains("diksiyon") -> 10
            titleLower.contains("kitap") -> 30
            else -> 5
        }
    }

    var expanded by remember(habit.id) { mutableStateOf(isSuggestedOpen) }
    var selectedMinutes by remember(habit.id) { mutableIntStateOf(defaultMinutes) }
    var remainingSeconds by remember(habit.id) { mutableIntStateOf(defaultMinutes * 60) }
    var elapsedSeconds by remember(habit.id) { mutableIntStateOf(0) }
    var isRunning by remember(habit.id) { mutableStateOf(false) }
    var breathingGuideOn by remember(habit.id) { mutableStateOf(isMeditationOrBreath) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            elapsedSeconds += 1
        } else if (isRunning && remainingSeconds == 0) {
            isRunning = false
        }
    }

    val totalSeconds = (selectedMinutes * 60).coerceAtLeast(1)
    val progress = ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val timeLabel = String.format(Locale.US, "%02d:%02d", mins, secs)

    // 4-4-6 nefes ritmi (14 saniyelik dongu)
    val breathLabel = remember(elapsedSeconds, isRunning) {
        if (!isRunning) "Başlatıldığında 4-4-6 nefes ritmi rehberlik eder"
        else when (elapsedSeconds % 14) {
            in 0..3 -> "Derin nefes al... (4 sn)"
            in 4..7 -> "Nazikçe tut... (4 sn)"
            else -> "Yavaşça nefesi ver... (6 sn)"
        }
    }

    val presets = remember(defaultMinutes) {
        listOf(2, 5, 10, 15, 30, defaultMinutes).distinct().sorted()
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = if (isMeditationOrBreath) "Nefes & Meditasyon Sayacı" else "Odak Zamanlayıcısı",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isMinuteHabit) {
                                "Bitirdiğinde süre otomatik ${habit.targetUnit} olarak eklenir"
                            } else {
                                "Seansı tamamla ve alışkanlığını tek dokunuşla işaretle"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("focus_timer_expand_btn")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Zamanlayıcıyı gizle" else "Zamanlayıcıyı aç"
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Sure presetleri
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(presets, key = { it }) { preset ->
                            FilterChip(
                                selected = selectedMinutes == preset,
                                onClick = {
                                    isRunning = false
                                    selectedMinutes = preset
                                    remainingSeconds = preset * 60
                                    elapsedSeconds = 0
                                },
                                label = { Text("$preset dk") }
                            )
                        }
                    }

                    // Dairesel geri sayim halkasi
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    val ringColor = MaterialTheme.colorScheme.primary

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(148.dp)
                    ) {
                        Canvas(modifier = Modifier.size(148.dp)) {
                            val strokePx = 10.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = progress * 360f,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (remainingSeconds == 0) "Tamamlandı!" else if (isRunning) "Odakta" else "Hazır",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Nefes rehberi secenegi
                    if (isMeditationOrBreath || breathingGuideOn) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Air,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = breathLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        TextButton(onClick = { breathingGuideOn = true }) {
                            Icon(Icons.Rounded.Air, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("4-4-6 Nefes Rehberini Aç", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Kontrol butonlari
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (remainingSeconds == 0) {
                                    remainingSeconds = selectedMinutes * 60
                                    elapsedSeconds = 0
                                }
                                isRunning = !isRunning
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("focus_timer_play_pause_btn")
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRunning) "Duraklat" else if (elapsedSeconds > 0) "Devam Et" else "Başlat")
                        }

                        OutlinedButton(
                            onClick = {
                                isRunning = false
                                remainingSeconds = selectedMinutes * 60
                                elapsedSeconds = 0
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Sıfırla",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (elapsedSeconds >= 5 || remainingSeconds == 0) {
                        val loggedMinutes = ceil(elapsedSeconds / 60.0).toInt().coerceAtLeast(1)
                        FilledTonalButton(
                            onClick = {
                                isRunning = false
                                onCompleteTimerSession(loggedMinutes)
                                elapsedSeconds = 0
                                remainingSeconds = selectedMinutes * 60
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("focus_timer_save_btn")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isMinuteHabit) {
                                    "Bitir & +$loggedMinutes ${habit.targetUnit} Kaydet"
                                } else if (habit.type == HabitType.BAD) {
                                    "Dürtüyü Atlat & Kaydet"
                                } else {
                                    "Bitir & Bugünü Tamamla"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sigara aliskanligi detay ekraninda gosterilen hizli tasarruf & kazanilan saglik ozeti.
 */
@Composable
fun HabitSmokingSavingsMiniCard(
    savings: SmokingSavingsSummary,
    onOpenFullInsights: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tlFormat = remember {
        { amount: Double ->
            String.format(Locale("tr", "TR"), "%,.0f TL", amount.coerceAtLeast(0.0))
        }
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Bırakma & Tasarruf Sayacı",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(onClick = onOpenFullInsights) {
                    Text("Tüm Rapor")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "İçilmeyen Sigara",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${savings.totalCigarettesAvoided} adet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Cebinde Kalan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = tlFormat(savings.totalMoneySavedTl),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Text(
                text = "Bu tempoyla yıllık tahmini tasarruf: ${tlFormat(savings.projectedYearlySavingsTl)} • Paket ayarını Analiz ekranından düzenleyebilirsin.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
