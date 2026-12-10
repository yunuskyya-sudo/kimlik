package com.example.ui.plan

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CookieJarEntryEntity
import com.example.domain.model.LocalDayHelper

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

private val CIRCADIAN_RECOVERY_STEPS = listOf(
    "Yüzüne ve ensene 4–5 kez soğuk su çarp (anlık uyanma sinyali).",
    "Büyük bir bardak su iç (dehidrasyonu ve uyku sersemliği sisini kır).",
    "5 dakika pencere veya balkonda temiz hava + derin nefes al."
)

private val CRISIS_CHECK_QUESTIONS = listOf(
    "Biyolojik Kontrol" to "Şu an hissettiğim şey gerçek bir kriz mi, yoksa yorgunluk / dopamin düşüşü mü?",
    "%40 Kuralı" to "Zihnim konfor için erken alarm mı veriyor? Sadece %5–10 daha ileri itebilir miyim?",
    "Çerçeve Kontrolü" to "Bu tepkiyi kendi merkezimden ve sakinliğimden mi veriyorum, yoksa onay arayışıyla mı?",
    "SAMR / DEER Filtresi" to "Gereksiz açıklama, savunma veya tartışma tuzağına düşüyor muyum?",
    "Ana Yemek vs. Tatlı" to "Bugün önce kendi krallığımı ve ana hedeflerimi (iş, spor, gelişim) korudum mu?"
)

@Composable
fun ProtocolToolsContent(
    state: PlanNotesUiState,
    onStartMonkMode: () -> Unit,
    onResetMonkMode: () -> Unit,
    onToggleDailyBlock: (Int) -> Unit,
    onAddCookieJarEntry: (title: String, detail: String) -> Unit,
    onDeleteCookieJarEntry: (Long) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showAddCookieDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 21 GUNLUK RAHIP MODU TAKIBI (Kart 8)
        item(key = "protocol_monk_mode") {
            MonkMode21Card(
                startEpochDay = state.monkModeStartEpochDay,
                onStart = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStartMonkMode()
                },
                onReset = onResetMonkMode
            )
        }

        // 2. GUNLUK 5 SAATLIK BLOK SABLONU (Kart 7)
        item(key = "protocol_daily_blocks") {
            DailyTimeBlocksCard(
                blocksMask = state.todayDailyBlocksMask,
                completedCount = state.completedBlocksCount,
                onToggleBlock = { bitIndex ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleDailyBlock(bitIndex)
                }
            )
        }

        // 3. KURABIYE KAVANOZU / COOKIE JAR (Kart 3)
        item(key = "protocol_cookie_jar") {
            CookieJarCard(
                entries = state.cookieJarEntries,
                onOpenAddDialog = { showAddCookieDialog = true },
                onDeleteEntry = onDeleteCookieJarEntry
            )
        }

        // 4. 15 DK SIRKADIYEN TOPARLANMA PROTOKOLU (Kart 2)
        item(key = "protocol_circadian_recovery") {
            CircadianRecoveryCard()
        }

        // 5. 5 SORULUK HIZLI KRIZ & SAHA KONTROLU (Bolum 5)
        item(key = "protocol_crisis_checklist") {
            CrisisFivePointCheckCard()
        }
    }

    if (showAddCookieDialog) {
        AddCookieJarDialog(
            onDismiss = { showAddCookieDialog = false },
            onSave = { title, detail ->
                onAddCookieJarEntry(title, detail)
                showAddCookieDialog = false
            }
        )
    }
}

@Composable
private fun MonkMode21Card(
    startEpochDay: Long,
    onStart: () -> Unit,
    onReset: () -> Unit
) {
    val today = LocalDayHelper.todayEpochDay()
    val isActive = startEpochDay > 0L
    val currentDay = if (isActive) ((today - startEpochDay).toInt() + 1).coerceIn(1, 21) else 0
    val isCompleted = isActive && (today - startEpochDay).toInt() + 1 >= 21
    val progress = if (isActive) currentDay.toFloat() / 21f else 0f

    val (phaseTitle, phaseGuidance) = when {
        !isActive -> "Hazırlık" to "21 günlük odak dönemini başlat; 3 fazda dikkatini ve iradeni yeniden inşa et."
        currentDay <= 7 -> "Faz 1 · Zaman Denetimi (Gün 1–7)" to "Zaman kaçaklarını tespit et, akşam 17:30 ekran çıkışını kilitle ve günlük 5 bloku takip et."
        currentDay <= 14 -> "Faz 2 · Bloklama & İzolasyon (Gün 8–14)" to "Dikkat dağıtıcıları izole et, derin odak bloklarını koru ve sürtünmeyi tamamen kaldır."
        else -> "Faz 3 · Zirve Efor & Tam Dinlenme (Gün 15–21)" to "Zirve üretim + suçluluksuz kaliteli dinlenme dengesiyle yeni kimliğini kalıcılaştır."
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "21 Günlük Rahip Modu",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = phaseTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (isActive) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Text(
                            text = if (isCompleted) "21/21 ✓" else "Gün $currentDay/21",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (isActive) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(MaterialTheme.shapes.small),
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                )
            }

            Text(
                text = phaseGuidance,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isActive) {
                    Button(
                        onClick = onStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("monk_mode_start_btn")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("21 Günlük Periyodu Başlat")
                    }
                } else {
                    OutlinedButton(
                        onClick = onStart,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("monk_mode_restart_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Baştan Al")
                    }
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("monk_mode_reset_btn")
                    ) {
                        Text("Durdur")
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTimeBlocksCard(
    blocksMask: Int,
    completedCount: Int,
    onToggleBlock: (Int) -> Unit
) {
    Card(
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                Text(
                    text = "$completedCount / ${DAILY_BLOCKS.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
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
                        .testTag("protocol_block_${block.bitIndex}"),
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

@Composable
private fun CookieJarCard(
    entries: List<CookieJarEntryEntity>,
    onOpenAddDialog: () -> Unit,
    onDeleteEntry: (Long) -> Unit
) {
    var pulledEntry by remember(entries) { mutableStateOf<CookieJarEntryEntity?>(null) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Kurabiye Kavanozu (%40 Kuralı)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Zorlandığında geçmişte aştığın bir zaferi çek.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onOpenAddDialog,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("cookie_jar_add_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ekle", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (entries.isNotEmpty()) {
                Button(
                    onClick = {
                        pulledEntry = if (entries.size == 1) {
                            entries.first()
                        } else {
                            entries.filter { it.id != pulledEntry?.id }.randomOrNull() ?: entries.random()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cookie_jar_draw_btn")
                ) {
                    Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Rastgele Zafer Çek (${entries.size} kayıt)")
                }
            }

            AnimatedVisibility(visible = pulledEntry != null) {
                pulledEntry?.let { victory ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "HATIRLA — BUNU DAHA ÖNCE BAŞARDIN",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = victory.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (victory.detail.isNotBlank()) {
                                Text(
                                    text = victory.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            if (entries.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Kavanoz boş. Aştığın zorlukları ekle (örn. \"Soğukta bile dışarı çıkıp yürüyüş yaptım\", \"Dürtü anında 10 saniye durup çerçevemi korudum\").",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                entries.take(6).forEachIndexed { idx, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            if (entry.detail.isNotBlank()) {
                                Text(
                                    text = entry.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDeleteEntry(entry.id) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Zaferi sil",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < entries.take(6).lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CircadianRecoveryCard() {
    val checkedSteps = remember { mutableStateListOf(false, false, false) }
    val doneCount = checkedSteps.count { it }

    Card(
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
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "15 Dk Sirkadiyen Toparlanma",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Akşam çöküşü veya uyku sersemliğinde hemen uygula.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (doneCount > 0) {
                    TextButton(onClick = {
                        for (i in checkedSteps.indices) checkedSteps[i] = false
                    }) {
                        Text("Sıfırla")
                    }
                }
            }

            CIRCADIAN_RECOVERY_STEPS.forEachIndexed { index, stepText ->
                val done = checkedSteps[index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { checkedSteps[index] = !done }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .testTag("circadian_step_$index"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "${index + 1}. $stepText",
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (doneCount == CIRCADIAN_RECOVERY_STEPS.size) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Biyolojik sis dağıldı — şimdi suçluluk duymadan tek bir küçük adımla devam et.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CrisisFivePointCheckCard() {
    val checks = remember { mutableStateListOf(false, false, false, false, false) }
    val doneCount = checks.count { it }

    Card(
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
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "5 Soruluk Kriz & Saha Kontrolü",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tepki vermeden veya mesaj atmadan önce 30 saniyede kontrol et.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (doneCount > 0) {
                    TextButton(onClick = {
                        for (i in checks.indices) checks[i] = false
                    }) {
                        Text("Temizle")
                    }
                }
            }

            CRISIS_CHECK_QUESTIONS.forEachIndexed { index, (label, question) ->
                val checked = checks[index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { checks[index] = !checked }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .testTag("crisis_check_$index"),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = question,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (index < CRISIS_CHECK_QUESTIONS.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                }
            }

            if (doneCount == CRISIS_CHECK_QUESTIONS.size) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Çerçeve net ve sakin — şimdi bilinçli karar verebilirsin.",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddCookieJarDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, detail: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kurabiye Kavanozuna Zafer Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Zorlandığın bir anda kendine kanıt olarak göstereceğin gerçek bir başarın.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Zafer başlığı") },
                    placeholder = { Text("Örn. Soğukta bile dışarı çıkıp yürüdüm") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cookie_jar_title_input")
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = { Text("Kısa not (opsiyonel)") },
                    placeholder = { Text("Ne hissettin, nasıl aştın?") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cookie_jar_detail_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, detail) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("cookie_jar_save_btn")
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
