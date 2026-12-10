package com.example.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ReminderMode
import com.example.data.local.ScorecardRating
import com.example.data.local.entity.ScorecardItemEntity
import com.example.ui.components.BatteryChecklistCard

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onCompleted: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scorecardItems by viewModel.scorecardItems.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.stepIndex > 0) {
                        OutlinedButton(
                            onClick = viewModel::previousStep,
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.onboarding_back))
                        }
                    } else {
                        TextButton(
                            onClick = { viewModel.finishOnboarding(onCompleted) },
                            modifier = Modifier.testTag("onboarding_skip_button")
                        ) {
                            Text(stringResource(R.string.onboarding_skip))
                        }
                    }

                    if (state.stepIndex < 3) {
                        Button(
                            onClick = viewModel::nextStep,
                            modifier = Modifier.testTag("onboarding_next_button")
                        ) {
                            Text(stringResource(R.string.onboarding_next))
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Button(
                            onClick = { viewModel.finishOnboarding(onCompleted) },
                            enabled = !state.isFinishing,
                            modifier = Modifier.testTag("onboarding_finish_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.onboarding_finish))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kimlik & İz",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Adım ${state.stepIndex + 1} / 4",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (state.stepIndex + 1) / 4f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.small)
                )
                Spacer(Modifier.height(16.dp))

                AnimatedContent(
                    targetState = state.stepIndex,
                    label = "onboarding_step",
                    modifier = Modifier.weight(1f, fill = false)
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp)
                    ) {
                        when (step) {
                            0 -> IdentitySelectionStep(state, viewModel)
                            1 -> ScorecardStep(state, scorecardItems, viewModel)
                            2 -> AwarenessRhythmStep(state, viewModel)
                            else -> BatteryGuideStep()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdentitySelectionStep(
    state: OnboardingUiState,
    viewModel: OnboardingViewModel
) {
    Image(
        painter = painterResource(id = R.drawable.img_onboarding_calm_1796914823174),
        contentDescription = "Sakin taşlar ve adımlar illüstrasyonu",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(MaterialTheme.shapes.large)
    )
    Spacer(Modifier.height(18.dp))
    Text(
        text = stringResource(R.string.onboarding_title_identity),
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.onboarding_subtitle_identity),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(16.dp))

    viewModel.suggestedIdentities.forEach { item ->
        val selected = state.selectedIdentities.contains(item.title)
        IdentityChoiceCard(
            title = item.title,
            subtitle = item.subtitle,
            selected = selected,
            onClick = { viewModel.toggleIdentity(item.title) }
        )
        Spacer(Modifier.height(10.dp))
    }

    state.customIdentities.forEach { title ->
        val selected = state.selectedIdentities.contains(title)
        IdentityChoiceCard(
            title = title,
            subtitle = "Senin tanımladığın kimlik",
            selected = selected,
            onClick = { viewModel.toggleIdentity(title) }
        )
        Spacer(Modifier.height(10.dp))
    }

    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = state.customIdentityDraft,
            onValueChange = viewModel::updateCustomIdentityDraft,
            placeholder = { Text(stringResource(R.string.onboarding_custom_identity_hint)) },
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .testTag("onboarding_custom_identity_input")
        )
        Button(
            onClick = viewModel::addCustomIdentity,
            enabled = state.customIdentityDraft.isNotBlank(),
            modifier = Modifier.testTag("onboarding_add_identity_btn")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Kimlik ekle")
        }
    }
}

@Composable
private fun IdentityChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Seçili",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScorecardStep(
    state: OnboardingUiState,
    items: List<ScorecardItemEntity>,
    viewModel: OnboardingViewModel
) {
    Text(
        text = stringResource(R.string.onboarding_title_scorecard),
        style = MaterialTheme.typography.headlineLarge
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.onboarding_subtitle_scorecard),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(16.dp))

    Text(
        text = "Hızlı ekle (dokunarak skor kartına aktar):",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        viewModel.starterScorecardSuggestions.forEach { (behavior, defaultRating) ->
            val symbol = ratingSymbol(defaultRating)
            FilterChip(
                selected = items.any { it.behavior == behavior },
                onClick = { viewModel.addScorecardEntry(behavior, defaultRating) },
                label = { Text("$symbol  $behavior") }
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    OutlinedTextField(
        value = state.scorecardDraft,
        onValueChange = viewModel::updateScorecardDraft,
        placeholder = { Text(stringResource(R.string.onboarding_scorecard_hint)) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scorecard_input")
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(
            ScorecardRating.POSITIVE to "+ Destekleyici",
            ScorecardRating.NEUTRAL to "= Nötr",
            ScorecardRating.NEGATIVE to "- Zorlayıcı"
        ).forEach { (rating, label) ->
            FilterChip(
                selected = state.scorecardRatingDraft == rating,
                onClick = { viewModel.updateScorecardRating(rating) },
                label = { Text(label) }
            )
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = { viewModel.addScorecardEntry() },
            enabled = state.scorecardDraft.isNotBlank(),
            modifier = Modifier.testTag("scorecard_add_btn")
        ) {
            Text("Ekle")
        }
    }

    if (items.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Skor Kartın (${items.size})",
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(Modifier.height(8.dp))
        items.forEach { item ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = when (item.rating) {
                            ScorecardRating.POSITIVE -> MaterialTheme.colorScheme.primaryContainer
                            ScorecardRating.NEGATIVE -> MaterialTheme.colorScheme.secondaryContainer
                            ScorecardRating.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = ratingSymbol(item.rating),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = item.behavior,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.removeScorecardEntry(item.id) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kaldır", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AwarenessRhythmStep(
    state: OnboardingUiState,
    viewModel: OnboardingViewModel
) {
    Text(
        text = stringResource(R.string.onboarding_title_awareness),
        style = MaterialTheme.typography.headlineLarge
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.onboarding_subtitle_awareness),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(16.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Farkındalık Hatırlatıcıları", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "22:30 – 08:00 arası sessiz saatler korunur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.reminderEnabled,
                    onCheckedChange = viewModel::setReminderEnabled,
                    modifier = Modifier.testTag("onboarding_reminder_switch")
                )
            }

            if (state.reminderEnabled) {
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.reminderMode == ReminderMode.AWARENESS_INTERVAL,
                        onClick = { viewModel.setReminderMode(ReminderMode.AWARENESS_INTERVAL) },
                        label = { Text("Aralıklı") }
                    )
                    FilterChip(
                        selected = state.reminderMode == ReminderMode.AWARENESS_FIXED,
                        onClick = { viewModel.setReminderMode(ReminderMode.AWARENESS_FIXED) },
                        label = { Text("Sabit Saatler") }
                    )
                    FilterChip(
                        selected = state.reminderMode == ReminderMode.AWARENESS_RANDOM,
                        onClick = { viewModel.setReminderMode(ReminderMode.AWARENESS_RANDOM) },
                        label = { Text("Rastgele Aralık") }
                    )
                }

                Spacer(Modifier.height(12.dp))
                when (state.reminderMode) {
                    ReminderMode.AWARENESS_INTERVAL -> {
                        Text(
                            text = "09:00 – 21:30 arası her ${state.intervalHours} saatte bir",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = state.intervalHours.toFloat(),
                            onValueChange = { viewModel.setIntervalHours(it.toInt()) },
                            valueRange = 1f..6f,
                            steps = 4
                        )
                    }
                    ReminderMode.AWARENESS_FIXED -> {
                        Text(
                            text = "Seçili saatler: ${state.fixedSlotsLabel} (Ayarlar'dan özelleştirilebilir)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    ReminderMode.AWARENESS_RANDOM -> {
                        Text(
                            text = "Günde ${state.randomCountPerDay} kez rastgele (en az 60 dk arayla)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = state.randomCountPerDay.toFloat(),
                            onValueChange = { viewModel.setRandomCount(it.toInt()) },
                            valueRange = 2f..8f,
                            steps = 5
                        )
                    }
                    else -> Unit
                }
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    Text(
        text = "İsteğe bağlı: Kişisel duygu veya düşünce etiketi ekle",
        style = MaterialTheme.typography.titleSmall
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = state.customEmotionDraft,
            onValueChange = viewModel::updateCustomEmotionDraft,
            placeholder = { Text("Yeni duygu (örn. Gerginlik)") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(
            onClick = viewModel::addCustomEmotion,
            enabled = state.customEmotionDraft.isNotBlank()
        ) {
            Text("Ekle")
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = state.customThoughtDraft,
            onValueChange = viewModel::updateCustomThoughtDraft,
            placeholder = { Text("Sık gelen düşünce (örn. Geç kaldım)") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(
            onClick = viewModel::addCustomThought,
            enabled = state.customThoughtDraft.isNotBlank()
        ) {
            Text("Ekle")
        }
    }
}

@Composable
private fun BatteryGuideStep() {
    Text(
        text = stringResource(R.string.onboarding_title_battery),
        style = MaterialTheme.typography.headlineLarge
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.onboarding_subtitle_battery),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(16.dp))
    BatteryChecklistCard()
}

private fun ratingSymbol(rating: ScorecardRating): String = when (rating) {
    ScorecardRating.POSITIVE -> "+"
    ScorecardRating.NEGATIVE -> "-"
    ScorecardRating.NEUTRAL -> "="
}
