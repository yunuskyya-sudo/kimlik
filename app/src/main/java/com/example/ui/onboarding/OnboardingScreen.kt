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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.BatteryChecklistCard
import com.example.ui.components.PermissionAndSettingsController
import com.example.ui.components.rememberPermissionAndSettingsController
import kotlinx.coroutines.launch

/**
 * Sade 3 adimli onboarding:
 * 1) Kimlik sec (coklu)
 * 2) Onerilen hazir aliskanliklar (en fazla 5 secili baslar)
 * 3) Hatirlatma saatleri onayi (etik sinirlar ile)
 * "Atla" dugmesi HER adimda gorunur.
 */
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onCompleted: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val permissionController = rememberPermissionAndSettingsController(
        onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
    )

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                        Spacer(Modifier.width(8.dp))
                    }

                    if (state.stepIndex < OnboardingUiState.TOTAL_STEPS - 1) {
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
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Adım ${state.stepIndex + 1} / ${OnboardingUiState.TOTAL_STEPS}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    // "Atla" HER adimda erisilebilir
                    TextButton(
                        onClick = { viewModel.skipOnboarding(onCompleted) },
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(stringResource(R.string.onboarding_skip))
                    }
                }
                LinearProgressIndicator(
                    progress = { (state.stepIndex + 1) / OnboardingUiState.TOTAL_STEPS.toFloat() },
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
                            1 -> StarterHabitsStep(state, viewModel)
                            else -> ReminderConfirmationStep(state, viewModel, permissionController)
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
            .height(144.dp)
            .clip(MaterialTheme.shapes.large)
    )
    Spacer(Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.onboarding_title_identity),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Birden fazla kimlik seçebilir veya kendi kimliğini ekleyebilirsin.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(14.dp))

    viewModel.suggestedIdentities.forEach { item ->
        val selected = state.selectedIdentities.contains(item.title)
        SelectableOptionCard(
            title = item.title,
            subtitle = item.subtitle,
            selected = selected,
            onClick = { viewModel.toggleIdentity(item.title) }
        )
        Spacer(Modifier.height(10.dp))
    }

    state.customIdentities.forEach { title ->
        val selected = state.selectedIdentities.contains(title)
        SelectableOptionCard(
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
private fun StarterHabitsStep(
    state: OnboardingUiState,
    viewModel: OnboardingViewModel
) {
    Text(
        text = "Önerilen Hazır Alışkanlıklar",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Sade başlangıç için en fazla 5 alışkanlık seçili gelir (${state.selectedStarterHabitIds.size} seçili). İstediğini açıp kapatabilirsin.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(16.dp))

    viewModel.starterHabits.forEach { habit ->
        val selected = habit.id in state.selectedStarterHabitIds
        SelectableOptionCard(
            title = habit.title,
            subtitle = habit.subtitle,
            selected = selected,
            onClick = { viewModel.toggleStarterHabit(habit.id) },
            modifier = Modifier.testTag("onboarding_habit_${habit.id}")
        )
        Spacer(Modifier.height(10.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderConfirmationStep(
    state: OnboardingUiState,
    viewModel: OnboardingViewModel,
    permissionController: PermissionAndSettingsController
) {
    Text(
        text = "Hatırlatma Saatleri",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "Sadece gerçekten gerektiğinde, baskısız ve olumlu hatırlatmalar alırsın.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(16.dp))

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Akşam Akıllı Hatırlatma",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Yalnızca bugün işaretlenmemiş alışkanlığın varsa gönderilir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.smartEveningReminderEnabled,
                    onCheckedChange = viewModel::setSmartEveningReminderEnabled,
                    modifier = Modifier.testTag("onboarding_smart_evening_switch")
                )
            }

            if (state.smartEveningReminderEnabled) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(20 * 60, 20 * 60 + 30, 21 * 60, 21 * 60 + 30).forEach { minute ->
                        FilterChip(
                            selected = state.smartEveningReminderMinute == minute,
                            onClick = { viewModel.setSmartEveningReminderMinute(minute) },
                            label = { Text(LocalDayHelper.formatMinuteOfDay(minute)) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Haftalık Özet (Pazar 20:00)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Haftanın puan grafiği, en iyi gün ve gelecek hafta tek odak önerisi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.weeklySummaryEnabled,
                    onCheckedChange = viewModel::setWeeklySummaryEnabled,
                    modifier = Modifier.testTag("onboarding_weekly_summary_switch")
                )
            }
        }
    }

    Spacer(Modifier.height(14.dp))

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Column {
                Text(
                    text = "Etik Bildirim Sınırları",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Günde en fazla 3 bildirim • 23:00–07:00 arası kesin sessiz • Suçlayıcı metin yok.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.NotificationsNone,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "Tüm bildirimleri Ayarlar'dan dilediğin an ayrı ayrı kapatabilirsin.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Spacer(Modifier.height(14.dp))
    BatteryChecklistCard(controller = permissionController)
}

@Composable
private fun SelectableOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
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
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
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
