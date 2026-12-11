package com.example.ui.urge

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.HabitDashboardItem
import kotlinx.coroutines.delay

/**
 * 3. Yasa (Ters - Zorlastirin / Baglilik Araci):
 * Durtusel anlarda devreye giren 10 saniyelik nefes geciktirici ve taahhut notu ekrani.
 * Dogrudan 3 Soruluk Durtu Ani Farkindalik kaydina baglanir.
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
    onSelectHabit: ((Long) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var secondsLeft by remember { mutableIntStateOf(10) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "urge_breath")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("urge_delay_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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

            // 10 saniyelik nefes dairesi
            Box(
                modifier = Modifier.size(136.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(136.dp)) {
                    val baseRadius = size.minDimension / 2f
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.14f),
                        radius = baseRadius * breathScale
                    )
                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.24f),
                        radius = baseRadius * 0.68f * breathScale
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (secondsLeft > 0) "${secondsLeft}s" else "Hazırsın",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (secondsLeft > 5) "Derin nefes al" else if (secondsLeft > 0) "Yavaşça bırak" else "Seçim senin",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

            Spacer(Modifier.height(4.dp))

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
                enabled = secondsLeft == 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("urge_overcame_btn")
            ) {
                Text(
                    if (secondsLeft > 0) "Nefes tamamlanıyor (${secondsLeft}s)..."
                    else stringResource(R.string.urge_overcame)
                )
            }

            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    }
}
