package com.example.ui.urge

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.HabitDashboardItem
import kotlinx.coroutines.delay

enum class UrgeBreathMode(
    val chipLabel: String,
    val description: String,
    val totalCycles: Int
) {
    QUICK_10S("10 sn", "Hızlı 10 saniye duraklama", 1),
    BOX_4444("Kutu 4-4-4-4", "4 al · 4 tut · 4 ver · 4 bekle", 4),
    CALM_478("4-7-8", "4 al · 7 tut · 8 yavaşça ver", 3)
}

private data class BreathPhaseSpec(
    val label: String,
    val durationSec: Int,
    val targetScale: Float
)

private fun phasesForMode(mode: UrgeBreathMode): List<BreathPhaseSpec> = when (mode) {
    UrgeBreathMode.QUICK_10S -> listOf(
        BreathPhaseSpec("Derin nefes al", 5, 1.0f),
        BreathPhaseSpec("Yavaşça bırak", 5, 0.72f)
    )
    UrgeBreathMode.BOX_4444 -> listOf(
        BreathPhaseSpec("Nefes Al", 4, 1.0f),
        BreathPhaseSpec("Tut", 4, 1.0f),
        BreathPhaseSpec("Yavaşça Ver", 4, 0.62f),
        BreathPhaseSpec("Bekle", 4, 0.62f)
    )
    UrgeBreathMode.CALM_478 -> listOf(
        BreathPhaseSpec("Burundan Al", 4, 1.0f),
        BreathPhaseSpec("Tut", 7, 1.0f),
        BreathPhaseSpec("Yavaşça Ver", 8, 0.58f)
    )
}

/**
 * 3. Yasa (Ters - Zorlastirin / Baglilik Araci):
 * Durtusel anlarda devreye giren nefes geciktirici (10 sn / Kutu 4-4-4-4 / 4-7-8),
 * Kisisel Manifesto ("Neden Basladim?") ve taahhut notu ekrani.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UrgeDelaySheet(
    habitTitle: String,
    commitmentNote: String,
    avoidanceBenefit: String,
    onDismiss: () -> Unit,
    onOvercameUrge: () -> Unit,
    onLogUrgeAwareness: () -> Unit,
    selectableHabits: List<HabitDashboardItem> = emptyList(),
    selectedHabitId: Long? = null,
    onSelectHabit: ((Long) -> Unit)? = null,
    personalManifesto: String = "",
    onSavePersonalManifesto: ((String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current

    var selectedMode by remember { mutableStateOf(UrgeBreathMode.QUICK_10S) }
    var elapsedTotalSeconds by remember { mutableIntStateOf(0) }
    var quickSecondsLeft by remember { mutableIntStateOf(10) }

    // Structured breathing state (Box 4-4-4-4 & 4-7-8)
    var currentCycle by remember { mutableIntStateOf(1) }
    var phaseIndex by remember { mutableIntStateOf(0) }
    var phaseSecondsLeft by remember { mutableIntStateOf(4) }
    var structuredFinished by remember { mutableStateOf(false) }

    var showManifestoEditDialog by remember { mutableStateOf(false) }

    // Elapsed tracker across modes so user unlocks "Durtu Gecti" after 10s regardless of mode switch
    LaunchedEffect(Unit) {
        while (elapsedTotalSeconds < 10) {
            delay(1000)
            elapsedTotalSeconds++
        }
    }

    // Active mode timer & phase transitions
    LaunchedEffect(selectedMode) {
        if (selectedMode == UrgeBreathMode.QUICK_10S) {
            quickSecondsLeft = (10 - elapsedTotalSeconds).coerceAtLeast(0)
            while (quickSecondsLeft > 0) {
                delay(1000)
                quickSecondsLeft--
            }
        } else {
            val phases = phasesForMode(selectedMode)
            currentCycle = 1
            phaseIndex = 0
            structuredFinished = false
            phaseSecondsLeft = phases.first().durationSec
            for (cycle in 1..selectedMode.totalCycles) {
                currentCycle = cycle
                for (pIdx in phases.indices) {
                    phaseIndex = pIdx
                    val spec = phases[pIdx]
                    if (cycle > 1 || pIdx > 0) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    for (sec in spec.durationSec downTo 1) {
                        phaseSecondsLeft = sec
                        delay(1000)
                    }
                }
            }
            structuredFinished = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val phases = remember(selectedMode) { phasesForMode(selectedMode) }
    val activePhase = phases[phaseIndex.coerceIn(phases.indices)]

    val infiniteTransition = rememberInfiniteTransition(label = "urge_breath")
    val quickBreathScale by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "quick_breath_scale"
    )

    val structuredScale by animateFloatAsState(
        targetValue = if (structuredFinished) 0.86f else activePhase.targetScale,
        animationSpec = tween(
            durationMillis = (activePhase.durationSec * 900).coerceAtLeast(600),
            easing = FastOutSlowInEasing
        ),
        label = "structured_breath_scale"
    )

    val activeScale = if (selectedMode == UrgeBreathMode.QUICK_10S) quickBreathScale else structuredScale
    val canClaimOvercome = elapsedTotalSeconds >= 10
    val unlockRemaining = (10 - elapsedTotalSeconds).coerceAtLeast(0)

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("urge_delay_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectableHabits.size > 1 && onSelectHabit != null) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(selectableHabits, key = { it.habit.id }) { candidate ->
                        FilterChip(
                            selected = candidate.habit.id == selectedHabitId,
                            onClick = { onSelectHabit(candidate.habit.id) },
                            label = { Text(candidate.habit.title) }
                        )
                    }
                }
            } else {
                Text(
                    text = habitTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Text(
                text = stringResource(R.string.urge_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.urge_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // Nefes teknigi secici: 10 sn / Kutu 4-4-4-4 / 4-7-8
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UrgeBreathMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedMode = mode
                        },
                        leadingIcon = if (selectedMode == mode) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Air,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = {
                            Text(
                                text = mode.chipLabel,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("urge_mode_${mode.name.lowercase()}")
                    )
                }
            }

            // Animasyonlu nefes dairesi + faz gostergesi
            Box(
                modifier = Modifier
                    .size(152.dp)
                    .testTag("urge_breath_ring"),
                contentAlignment = Alignment.Center
            ) {
                val progressSweep = if (selectedMode == UrgeBreathMode.QUICK_10S) {
                    ((10 - quickSecondsLeft) / 10f).coerceIn(0f, 1f) * 360f
                } else if (structuredFinished) {
                    360f
                } else {
                    val phaseProgress = 1f - (phaseSecondsLeft.toFloat() / activePhase.durationSec.coerceAtLeast(1))
                    ((phaseIndex + phaseProgress) / phases.size.toFloat()).coerceIn(0f, 1f) * 360f
                }

                Canvas(modifier = Modifier.size(152.dp)) {
                    val strokePx = 6.dp.toPx()
                    val baseRadius = (size.minDimension / 2f) - strokePx
                    // Dis rehber halkasi
                    drawCircle(
                        color = trackColor,
                        radius = baseRadius,
                        style = Stroke(width = strokePx)
                    )
                    // Ilerleme yayi
                    drawArc(
                        color = primaryColor.copy(alpha = 0.72f),
                        startAngle = -90f,
                        sweepAngle = progressSweep,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    // Nefesle genisleyip daralan ic daireler
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.14f),
                        radius = baseRadius * activeScale
                    )
                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.24f),
                        radius = baseRadius * 0.68f * activeScale
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (selectedMode == UrgeBreathMode.QUICK_10S) {
                        Text(
                            text = if (quickSecondsLeft > 0) "${quickSecondsLeft}s" else "Hazırsın",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                quickSecondsLeft > 5 -> "Derin nefes al"
                                quickSecondsLeft > 0 -> "Yavaşça bırak"
                                else -> "Seçim senin"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (structuredFinished) {
                        Text(
                            text = "Tamamlandı",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Zihnin şimdi daha sakin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "${phaseSecondsLeft}s",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = activePhase.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Tur $currentCycle/${selectedMode.totalCycles}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (selectedMode != UrgeBreathMode.QUICK_10S) {
                Text(
                    text = selectedMode.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Kisisel Manifesto ("Neden Basladim?") Karti
            if (personalManifesto.isNotBlank() || onSavePersonalManifesto != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("urge_manifesto_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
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
                                    text = "Neden Başladım? · Manifeston",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (onSavePersonalManifesto != null) {
                                IconButton(
                                    onClick = { showManifestoEditDialog = true },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("urge_edit_manifesto_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Manifestoyu düzenle",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (personalManifesto.isNotBlank()) {
                            Text(
                                text = "\"$personalManifesto\"",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = "Zor anlarda kendine hatırlatmak istediğin kişisel sözünü ekle.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (commitmentNote.isNotBlank() || avoidanceBenefit.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.urge_commitment_header),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (commitmentNote.isNotBlank()) {
                            Text(
                                text = "\"$commitmentNote\"",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (avoidanceBenefit.isNotBlank()) {
                            Text(
                                text = "Kazanımın: $avoidanceBenefit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            Button(
                onClick = onLogUrgeAwareness,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("urge_log_awareness_btn")
            ) {
                Text(stringResource(R.string.urge_log_awareness))
            }

            FilledTonalButton(
                onClick = onOvercameUrge,
                enabled = canClaimOvercome,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("urge_overcame_btn")
            ) {
                Text(
                    if (!canClaimOvercome) "Nefes tamamlanıyor (${unlockRemaining}s)..."
                    else stringResource(R.string.urge_overcame)
                )
            }

            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    }

    if (showManifestoEditDialog && onSavePersonalManifesto != null) {
        var draft by remember(personalManifesto) { mutableStateOf(personalManifesto) }
        AlertDialog(
            onDismissRequest = { showManifestoEditDialog = false },
            title = { Text("Kişisel Manifesto · Neden Başladım?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Dürtü ve zorlanma anlarında kendini hatırlamak için kısa bir manifesto yaz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 400) draft = it },
                        placeholder = { Text("Örn: Ben sözünü tutan, özgür ve dinç biriyim...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("urge_manifesto_dialog_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePersonalManifesto(draft.trim())
                        showManifestoEditDialog = false
                    },
                    modifier = Modifier.testTag("urge_manifesto_dialog_save_btn")
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManifestoEditDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}
