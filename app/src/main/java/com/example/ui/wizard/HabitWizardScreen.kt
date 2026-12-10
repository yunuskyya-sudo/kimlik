package com.example.ui.wizard

import android.content.Intent
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.HabitType
import com.example.data.local.entity.IdentityEntity
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitIconPickerSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitWizardScreen(
    viewModel: HabitWizardViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val identities by viewModel.identities.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.wizard_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("wizard_close_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.background) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (state.stepIndex > 0) {
                        OutlinedButton(
                            onClick = viewModel::previousStep,
                            modifier = Modifier.testTag("wizard_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Önceki Yasa")
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    if (state.stepIndex < 3) {
                        Button(
                            onClick = viewModel::nextStep,
                            modifier = Modifier.testTag("wizard_next_btn")
                        ) {
                            Text("Sonraki Yasa")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = { viewModel.saveHabit(onNavigateBack) },
                            enabled = !state.isSaving,
                            modifier = Modifier.testTag("wizard_save_btn")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.wizard_save))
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
                val lawTitle = when (state.stepIndex) {
                    0 -> stringResource(if (state.type == HabitType.GOOD) R.string.wizard_law1_good else R.string.wizard_law1_bad)
                    1 -> stringResource(if (state.type == HabitType.GOOD) R.string.wizard_law2_good else R.string.wizard_law2_bad)
                    2 -> stringResource(if (state.type == HabitType.GOOD) R.string.wizard_law3_good else R.string.wizard_law3_bad)
                    else -> stringResource(if (state.type == HabitType.GOOD) R.string.wizard_law4_good else R.string.wizard_law4_bad)
                }

                Text(
                    text = lawTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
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
                    label = "wizard_step"
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (step) {
                            0 -> Law1Step(state, identities, viewModel)
                            1 -> Law2Step(state, viewModel)
                            2 -> Law3Step(state, viewModel)
                            else -> Law4Step(
                                state = state,
                                viewModel = viewModel,
                                onShareContract = {
                                    val shareText = viewModel.buildShareContractText()
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Alışkanlık Sözleşmem")
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Sözleşmeyi Paylaş"))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun Law1Step(
    state: HabitWizardUiState,
    identities: List<IdentityEntity>,
    viewModel: HabitWizardViewModel
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = state.type == HabitType.GOOD,
            onClick = { viewModel.setHabitType(HabitType.GOOD) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
        ) {
            Text(stringResource(R.string.wizard_mode_good))
        }
        SegmentedButton(
            selected = state.type == HabitType.BAD,
            onClick = { viewModel.setHabitType(HabitType.BAD) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
        ) {
            Text(stringResource(R.string.wizard_mode_bad))
        }
    }

    if (identities.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Hangi kimliğine oy verecek?",
                style = MaterialTheme.typography.titleSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                identities.forEach { identity ->
                    val chosen = (state.selectedIdentityId ?: identities.first().id) == identity.id
                    FilterChip(
                        selected = chosen,
                        onClick = { viewModel.selectIdentity(identity.id) },
                        label = { Text(identity.title) }
                    )
                }
            }
        }
    }

    OutlinedTextField(
        value = state.title,
        onValueChange = viewModel::updateTitle,
        label = {
            Text(
                if (state.type == HabitType.GOOD) "Hedef davranış (örn. Her gün kitap oku)"
                else "Bırakmak istediğin alışkanlık (örn. Yatakta telefon kaydırmak)"
            )
        },
        isError = state.validationError != null,
        supportingText = state.validationError?.let { err -> { Text(err) } },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wizard_habit_title_input")
    )

    HabitIconPickerSection(
        selectedKey = state.iconKey,
        habitTitle = state.title,
        habitType = state.type,
        onSelectKey = viewModel::updateIconKey
    )

    if (state.type == HabitType.GOOD) {
        // Uygulamaya Koyma Niyeti: [DAVRANIS] [ZAMAN] [YER]
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Uygulamaya Koyma Niyeti", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Saat: ${LocalDayHelper.formatMinuteOfDay(state.cueHour * 60 + state.cueMinute)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Hatırlat", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = state.enableReminder,
                            onCheckedChange = viewModel::setEnableReminder
                        )
                    }
                }
                Slider(
                    value = state.cueHour.toFloat(),
                    onValueChange = { viewModel.updateCueTime(it.toInt(), state.cueMinute) },
                    valueRange = 5f..23f
                )
                OutlinedTextField(
                    value = state.cueLocation,
                    onValueChange = viewModel::updateCueLocation,
                    label = { Text("Yer (örn. Çalışma masamda / Oturma odasında)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.anchorHabitText,
                    onValueChange = viewModel::updateAnchorHabit,
                    label = { Text("Alışkanlık İstifleme: Mevcut alışkanlık sonrası") },
                    placeholder = { Text("Örn. Sabah kahvemi koyduktan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.anchorHabitText.isNotBlank() && state.title.isNotBlank()) {
                    Text(
                        text = "\"${state.anchorHabitText} sonra ${state.title}.\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    } else {
        OutlinedTextField(
            value = state.triggerEnvironmentNote,
            onValueChange = viewModel::updateTriggerEnvironment,
            label = { Text("Tetikleyici ortam/zaman ve görünmez kılma planı") },
            placeholder = { Text("Örn. Telefonu yatak odası dışına şarj etmek") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Law2Step(
    state: HabitWizardUiState,
    viewModel: HabitWizardViewModel
) {
    if (state.type == HabitType.GOOD) {
        Text(
            text = "Gereken alışkanlığı sevdiğin bir keyif unsuruyla eşleştir.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = state.temptationBundle,
            onValueChange = viewModel::updateTemptationBundle,
            label = { Text("Cazip Eşleştirme (Sevilen aktivite)") },
            placeholder = { Text("Örn. Sadece koşarken favori podcast'imi dinleyeceğim") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.motivationRitual,
            onValueChange = viewModel::updateMotivationRitual,
            label = { Text("Motivasyon Ritüeli (Hemen öncesi)") },
            placeholder = { Text("Örn. Sıcak bitki çayı demleyip 3 derin nefes almak") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        Text(
            text = "Kaçındığın her gün sana somut olarak ne kazandıracak?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = state.avoidanceBenefitLabel,
            onValueChange = viewModel::updateAvoidanceBenefit,
            label = { Text("Kaçınma Getirisi (Zaman / Para / Sağlık)") },
            placeholder = { Text("Örn. Günde +45 dk sakin uyku ve zihinsel berraklık") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Law3Step(
    state: HabitWizardUiState,
    viewModel: HabitWizardViewModel
) {
    if (state.type == HabitType.GOOD) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "İki Dakika Kuralı Dönüştürücüsü",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Yeni bir alışkanlık başlarken 2 dakikadan kısa sürmeli. Önce kapıdan gir, sonra büyüt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                FilledTonalButton(
                    onClick = viewModel::applyTwoMinuteAutoSuggestion,
                    modifier = Modifier.testTag("wizard_two_min_suggest_btn")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("2 Dakikaya Otomatik Dönüştür")
                }
            }
        }

        OutlinedTextField(
            value = state.twoMinuteVersion,
            onValueChange = viewModel::updateTwoMinuteVersion,
            label = { Text("2 Dakikalık Başlangıç Versiyonu") },
            placeholder = { Text("Örn. Kitabı aç ve 1 sayfa oku") },
            modifier = Modifier.fillMaxWidth()
        )

        Text("Alışkanlık Şekillendirme Safhaları", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = state.stage1Text,
            onValueChange = viewModel::updateStage1,
            label = { Text("1. Safha (Çok Kolay)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.stage2Text,
            onValueChange = viewModel::updateStage2,
            label = { Text("2. Safha (Kolay)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.stage3Text,
            onValueChange = viewModel::updateStage3,
            label = { Text("3. Safha (Orta)") },
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        Text(
            text = "Dürtü geldiğinde 10 saniyelik nefes ekranında kendine göstermek istediğin şefkatli ama net taahhüt notunu yaz.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = state.commitmentNote,
            onValueChange = viewModel::updateCommitmentNote,
            label = { Text("Dürtü Anı Taahhüt Notun") },
            placeholder = { Text("Örn. Bu dürtü 10 saniye sonra hafifleyecek. Yarın sabah dinç uyanmayı seçiyorum.") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Law4Step(
    state: HabitWizardUiState,
    viewModel: HabitWizardViewModel,
    onShareContract: () -> Unit
) {
    if (state.type == HabitType.GOOD) {
        OutlinedTextField(
            value = state.microRewardText,
            onValueChange = viewModel::updateMicroReward,
            label = { Text("Hızlı Pekiştirme / Mikro-Ödül Hatırlatması") },
            placeholder = { Text("Örn. Kendine gülümse ve bir yudum taze kahvenin tadını çıkar") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Dijital Alışkanlık Sözleşmesi (İsteğe Bağlı)",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Bir arkadaşını veya mentorunu sorumluluk ortağı olarak yazıp sözleşmeni paylaşabilirsin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = state.contractPartnerName,
                onValueChange = viewModel::updateContractPartner,
                label = { Text("Sorumluluk Ortağı Adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.contractConsequence,
                onValueChange = viewModel::updateContractConsequence,
                label = { Text("Aksatma durumunda paylaşım / söz") },
                placeholder = { Text("Örn. 2 gün üst üste atlarsam sana kahve ısmarlayacağım") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = onShareContract,
                modifier = Modifier.testTag("wizard_share_contract_btn")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.wizard_share_contract))
            }
        }
    }
}
