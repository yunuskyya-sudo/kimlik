package com.example.ui.wizard

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HabitType
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitIconPickerSection
import com.example.ui.components.WeekdaySchedulePicker

/**
 * SADE VE PROFESYONEL ALISKANLIK EKLEME EKRANI:
 * - Tek ekranda 10 saniyede alişkanlik ekleme (Tur -> Ad -> Ikon -> Istege bagli Hedef/Hatirlatici -> Kaydet)
 * - 4 Yasa, 2 Dakika Kurali ve Sozlesme gibi derin ayarlar varsayilan olarak kapali "Gelismis Ayarlar" altinda durur.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitWizardScreen(
    viewModel: HabitWizardViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val identities by viewModel.identities.collectAsStateWithLifecycle()
    val activeHabitCount by viewModel.activeHabitCount.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showAdvanced by remember { mutableStateOf(false) }

    val quickTitleSuggestions = remember(state.type) {
        if (state.type == HabitType.GOOD) {
            listOf("Kitap oku", "Su iç", "20 dk yürüyüş", "Meditasyon", "İngilizce çalış")
        } else {
            listOf("Şekeri bırak", "Gece telefonu bırak", "Sigarayı bırak", "Gereksiz harcama yok")
        }
    }
    val unitPresets = remember { listOf("dk", "sayfa", "adet", "bardak", "km") }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Yeni Alışkanlık",
                        fontWeight = FontWeight.SemiBold
                    )
                },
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
            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Button(
                        onClick = { viewModel.saveHabit(onNavigateBack) },
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .testTag("wizard_save_btn")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.isSaving) "Kaydediliyor..." else "Alışkanlığı Kaydet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (activeHabitCount >= com.example.data.repository.HabitRepositoryImpl.MAX_ACTIVE_HABITS) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.38f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wizard_queue_full_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Sıradaki listesine eklenecek (${activeHabitCount}/7 aktif)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Bir alışkanlığın Kök kademesine ulaşınca bu açılır.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                // 1. Aliskanlik Turu: Iyi / Birakmak Istedigim
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = state.type == HabitType.GOOD,
                        onClick = { viewModel.setHabitType(HabitType.GOOD) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("wizard_type_good")
                    ) {
                        Text("İyi Alışkanlık")
                    }
                    SegmentedButton(
                        selected = state.type == HabitType.BAD,
                        onClick = { viewModel.setHabitType(HabitType.BAD) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("wizard_type_bad")
                    ) {
                        Text("Bırakmak İstediğim")
                    }
                }

                // 2. Aliskanlik Adi + Hizli Oneriler
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.title,
                        onValueChange = viewModel::updateTitle,
                        label = {
                            Text(
                                if (state.type == HabitType.GOOD) "Alışkanlık adı"
                                else "Bırakmak istediğin alışkanlık"
                            )
                        },
                        placeholder = {
                            Text(
                                if (state.type == HabitType.GOOD) "Örn. Her gün 10 sayfa kitap oku"
                                else "Örn. Gece yatakta telefon kaydırma"
                            )
                        },
                        isError = state.validationError != null,
                        supportingText = state.validationError?.let { err -> { Text(err) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wizard_habit_title_input")
                    )

                    if (state.title.isBlank()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            quickTitleSuggestions.forEach { suggestion ->
                                FilterChip(
                                    selected = false,
                                    onClick = { viewModel.updateTitle(suggestion) },
                                    label = { Text(suggestion, style = MaterialTheme.typography.labelMedium) }
                                )
                            }
                        }
                    }
                }

                // 3. Ikon Secici
                HabitIconPickerSection(
                    selectedKey = state.iconKey,
                    habitTitle = state.title,
                    habitType = state.type,
                    onSelectKey = viewModel::updateIconKey
                )

                // 4. Kimlik Baglantisi (Kompakt tek satir/akiskan chip grubu)
                if (identities.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Kimlik",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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

                // 4.5. Belirli Gun Programi (Pzt..Paz secimi)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WeekdaySchedulePicker(
                        activeDaysMask = state.activeDaysMask,
                        onMaskChanged = viewModel::updateActiveDaysMask,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                // 5. Istege Bagli Sayisal Hedef & Hatirlatici (Tek sade kartta)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Sayisal hedef anahtari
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
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text("Sayısal hedef ekle", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Örn. 15 dk, 10 sayfa, 2 adet (isteğe bağlı)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = state.hasNumericTarget,
                                onCheckedChange = viewModel::setHasNumericTarget,
                                modifier = Modifier.testTag("wizard_numeric_toggle")
                            )
                        }

                        AnimatedVisibility(visible = state.hasNumericTarget) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = state.targetValueText,
                                        onValueChange = viewModel::updateTargetValueText,
                                        label = { Text(if (state.type == HabitType.BAD) "Üst sınır" else "Hedef") },
                                        placeholder = { Text("15") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("wizard_target_value_input")
                                    )
                                    OutlinedTextField(
                                        value = state.targetUnit,
                                        onValueChange = viewModel::updateTargetUnit,
                                        label = { Text("Birim") },
                                        placeholder = { Text("dk") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("wizard_target_unit_input")
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    unitPresets.forEach { unit ->
                                        FilterChip(
                                            selected = state.targetUnit == unit,
                                            onClick = { viewModel.updateTargetUnit(unit) },
                                            label = { Text(unit) }
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Gunluk hatirlatici anahtari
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
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text("Günlük hatırlatıcı", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (state.enableReminder) {
                                            "Her gün ${LocalDayHelper.formatMinuteOfDay(state.cueHour * 60 + state.cueMinute)}"
                                        } else {
                                            "Kapalı — istersen saat seç"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = state.enableReminder,
                                onCheckedChange = viewModel::setEnableReminder,
                                modifier = Modifier.testTag("wizard_reminder_toggle")
                            )
                        }

                        AnimatedVisibility(visible = state.enableReminder) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Hatırlatma saati: ${LocalDayHelper.formatMinuteOfDay(state.cueHour * 60 + state.cueMinute)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Slider(
                                    value = state.cueHour.toFloat(),
                                    onValueChange = { viewModel.updateCueTime(it.toInt(), state.cueMinute) },
                                    valueRange = 5f..23f
                                )
                            }
                        }
                    }
                }

                // 6. Kapali "Gelismis Ayarlar (4 Yasa & 2 Dk)" Akordeon Karti
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { showAdvanced = !showAdvanced }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("wizard_advanced_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Gelişmiş Sistem Ayarları",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "2 dk kuralı, rutin bağlantısı, ödül ve sözleşme (isteğe bağlı)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showAdvanced) "Daralt" else "Genişlet",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = showAdvanced) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                if (state.type == HabitType.GOOD) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "2 Dakikalık Başlangıç",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        FilledTonalButton(
                                            onClick = viewModel::applyTwoMinuteAutoSuggestion,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("wizard_two_min_suggest_btn")
                                        ) {
                                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Öner", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }

                                    OutlinedTextField(
                                        value = state.twoMinuteVersion,
                                        onValueChange = viewModel::updateTwoMinuteVersion,
                                        label = { Text("En küçük başlangıç adımı") },
                                        placeholder = { Text("Örn. Kitabı aç ve 1 sayfa oku") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = state.anchorHabitText,
                                        onValueChange = viewModel::updateAnchorHabit,
                                        label = { Text("Hangi mevcut alışkanlıktan sonra?") },
                                        placeholder = { Text("Örn. Sabah kahvemi koyduktan sonra") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = state.cueLocation,
                                        onValueChange = viewModel::updateCueLocation,
                                        label = { Text("Yer (isteğe bağlı)") },
                                        placeholder = { Text("Örn. Çalışma masamda") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = state.microRewardText,
                                        onValueChange = viewModel::updateMicroReward,
                                        label = { Text("Hemen sonrası mikro-ödül") },
                                        placeholder = { Text("Örn. Kendime taze kahve demlemek") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    OutlinedTextField(
                                        value = state.triggerEnvironmentNote,
                                        onValueChange = viewModel::updateTriggerEnvironment,
                                        label = { Text("Tetikleyiciyi görünmez kılma planı") },
                                        placeholder = { Text("Örn. Telefonu yatak odası dışında şarj etmek") },
                                        minLines = 2,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = state.avoidanceBenefitLabel,
                                        onValueChange = viewModel::updateAvoidanceBenefit,
                                        label = { Text("Kaçınma getirisi") },
                                        placeholder = { Text("Örn. +45 dk derin uyku ve zihinsel berraklık") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = state.commitmentNote,
                                        onValueChange = viewModel::updateCommitmentNote,
                                        label = { Text("Dürtü anı kendine notun") },
                                        placeholder = { Text("Örn. 10 saniye nefes al; yarın dinç uyanmayı seçiyorum") },
                                        minLines = 2,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                OutlinedTextField(
                                    value = state.contractPartnerName,
                                    onValueChange = viewModel::updateContractPartner,
                                    label = { Text("Sorumluluk ortağı (isteğe bağlı)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (state.contractPartnerName.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            val shareText = viewModel.buildShareContractText()
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "Alışkanlık Sözleşmem")
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Sözleşmeyi Paylaş"))
                                        },
                                        modifier = Modifier.testTag("wizard_share_contract_btn")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Sözleşmeyi Paylaş")
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
