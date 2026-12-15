package com.example.ui.awareness

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.HabitType
import com.example.domain.export.AwarenessExcelExporter
import com.example.domain.model.AwarenessEntrySummary
import com.example.ui.urge.UrgeDelaySheet
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Farkindalik Alani:
 * Gunde 2, 20 veya 100+ kez simdiki ana donmek icin sinirsiz kayit akisi:
 * 1) Yeni Kayit: 1 saniyelik "Simdiki An Capasi" + derin 3 Soru formu
 * 2) Gunluk Verilerim: Gun gun katlanabilir gruplar, Kompakt/Detayli zaman cizelgesi ve Excel (CSV) disari aktarim
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AwarenessScreen(
    viewModel: AwarenessViewModel,
    prelinkedHabitId: Long? = null,
    isUrgeContext: Boolean = false,
    personalManifesto: String = "",
    onSavePersonalManifesto: ((String) -> Unit)? = null,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val form by viewModel.formState.collectAsStateWithLifecycle()
    val journal by viewModel.journalState.collectAsStateWithLifecycle()
    val plannedDailyCount by viewModel.plannedDailyReminderCount.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(prelinkedHabitId, isUrgeContext) {
        viewModel.applyPrelink(prelinkedHabitId, isUrgeContext)
    }

    LaunchedEffect(form.lastSavedMessage) {
        form.lastSavedMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSavedMessage()
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SnackbarHost(hostState = snackbarHostState)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onNavigateBack != null) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("awareness_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri dön"
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.awareness_title),
                        style = MaterialTheme.typography.headlineLarge
                    )
                    val rhythmText = buildString {
                        append("Bugün: ${journal.todayTotalCount} şimdiki an kaydı")
                        if (plannedDailyCount > 0) append(" • Plan: ~$plannedDailyCount/gün")
                    }
                    Text(
                        text = rhythmText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (journal.totalFilteredCount > 0) {
                    FilledTonalButton(
                        onClick = {
                            com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
                            val result = AwarenessExcelExporter.exportAndShareCsv(
                                context = context,
                                entries = journal.filteredEntries,
                                scopeLabel = journal.dateRange.name
                            )
                            scope.launch {
                                result.onSuccess { file ->
                                    snackbarHostState.showSnackbar("Excel (CSV) hazır: ${file.name}")
                                }.onFailure {
                                    snackbarHostState.showSnackbar("Dışa aktarma sırasında bir hata oluştu.")
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("awareness_excel_export_top_btn")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Excel", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AwarenessTab.entries.forEachIndexed { index, tab ->
                    val countSuffix = if (tab == AwarenessTab.DAILY_LOG && journal.totalFilteredCount > 0) {
                        " (${journal.totalFilteredCount})"
                    } else {
                        ""
                    }
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = AwarenessTab.entries.size),
                        modifier = Modifier.testTag("awareness_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.label + countSuffix,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        when (activeTab) {
            AwarenessTab.NEW_ENTRY -> {
                AwarenessNewEntryPane(
                    viewModel = viewModel,
                    form = form,
                    personalManifesto = personalManifesto,
                    onSavePersonalManifesto = onSavePersonalManifesto,
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            AwarenessTab.DAILY_LOG -> {
                AwarenessDailyJournalPane(
                    viewModel = viewModel,
                    journal = journal,
                    onExportEntries = { entries, scopeName ->
                        val result = AwarenessExcelExporter.exportAndShareCsv(context, entries, scopeName)
                        scope.launch {
                            result.onSuccess { file ->
                                snackbarHostState.showSnackbar("Excel (CSV) paylaşıma hazır: ${file.name}")
                            }.onFailure {
                                snackbarHostState.showSnackbar("Excel dışa aktarma başarısız oldu.")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private enum class VoiceTargetField(val prompt: String) {
    Q1_ACTIVITY("Şu an ne yapıyorsun? Konuş..."),
    Q2_EMOTION_NOTE("Bedeninde nerede ve nasıl hissediyorsun?"),
    Q3_THOUGHT("Aklından geçen otomatik cümleyi söyle..."),
    Q3_THOUGHT_NOTE("Detaylı notunu veya alternatif bakışını söyle...")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AwarenessNewEntryPane(
    viewModel: AwarenessViewModel,
    form: AwarenessFormState,
    personalManifesto: String = "",
    onSavePersonalManifesto: ((String) -> Unit)? = null,
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activities by viewModel.activities.collectAsStateWithLifecycle()
    val emotions by viewModel.emotions.collectAsStateWithLifecycle()
    val thoughts by viewModel.thoughts.collectAsStateWithLifecycle()
    val categories by viewModel.thoughtCategories.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val identities by viewModel.identities.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var showOptionalLinks by remember(form.linkedHabitId) { mutableStateOf(form.linkedHabitId != null) }
    var showUrgeDelaySheet by remember { mutableStateOf(false) }
    var activeVoiceTarget by remember { mutableStateOf<VoiceTargetField?>(null) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val target = activeVoiceTarget
        activeVoiceTarget = null
        if (result.resultCode == Activity.RESULT_OK && target != null) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotBlank()) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                when (target) {
                    VoiceTargetField.Q1_ACTIVITY -> {
                        val merged = if (form.activityCustomText.isBlank()) spoken else "${form.activityCustomText.trim()} $spoken"
                        viewModel.updateActivityCustomText(merged)
                    }
                    VoiceTargetField.Q2_EMOTION_NOTE -> {
                        val merged = if (form.emotionNote.isBlank()) spoken else "${form.emotionNote.trim()} $spoken"
                        viewModel.updateEmotionNote(merged)
                    }
                    VoiceTargetField.Q3_THOUGHT -> {
                        val merged = if (form.thoughtCustomText.isBlank()) spoken else "${form.thoughtCustomText.trim()} $spoken"
                        viewModel.updateThoughtCustomText(merged)
                    }
                    VoiceTargetField.Q3_THOUGHT_NOTE -> {
                        val merged = if (form.thoughtNote.isBlank()) spoken else "${form.thoughtNote.trim()} $spoken"
                        viewModel.updateThoughtNote(merged)
                    }
                }
            }
        }
    }

    fun launchVoiceInput(target: VoiceTargetField) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        activeVoiceTarget = target
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, target.prompt)
        }
        runCatching {
            voiceLauncher.launch(intent)
        }.onFailure {
            activeVoiceTarget = null
            onShowMessage("Bu cihazda sesli konuşma tanıma servisi bulunamadı.")
        }
    }

    val quickAnchors = remember {
        listOf(
            "Şu an buradayım",
            "Nefesimi fark ettim",
            "Bedenimi gevşettim",
            "Düşünceye kapıldığımı yakaladım",
            "Tam odaktayım"
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1-saniyelik Simdiki An Capasi (Gunde 20-100 kez bilinci tazelemek icin)
        item(key = "quick_present_anchor") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Tek Dokunuşla Şimdiki An Çapası",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = "Gün içinde 20 veya 100 kez bile olsa bilincini anında şimdiki ana çekip kaydet:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickAnchors) { anchor ->
                            AssistChip(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.logQuickPresentAnchor(anchor)
                                },
                                label = { Text(anchor) }
                            )
                        }
                    }
                }
            }
        }

        // Durtu Ani Modu & 10 sn Nefes Geciktirici (Her zaman erisilebilir)
        item(key = "urge_mode_card") {
            Surface(
                color = if (form.isUrgeTriggered) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(
                    width = if (form.isUrgeTriggered) 1.4.dp else 1.dp,
                    color = if (form.isUrgeTriggered) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = form.isUrgeTriggered,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.toggleUrgeTriggered()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (form.isUrgeTriggered) "Dürtü Anı ✓" else "Dürtü Anı",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("awareness_urge_toggle")
                    )

                    Spacer(Modifier.weight(1f))

                    FilledTonalButton(
                        onClick = { showUrgeDelaySheet = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("awareness_open_urge_delay_btn")
                    ) {
                        Text("10 sn Nefes", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // SORU 1: Su an ne yapiyorum?
        item(key = "q1_activity") {
            QuestionCard(title = stringResource(R.string.awareness_q1)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activities.take(10).forEach { tag ->
                        FilterChip(
                            selected = form.selectedActivityId == tag.id,
                            onClick = { viewModel.selectActivity(tag.id) },
                            label = { Text(tag.name) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = form.activityCustomText,
                    onValueChange = viewModel::updateActivityCustomText,
                    placeholder = { Text("Kısa serbest not yaz veya konuş...") },
                    trailingIcon = {
                        IconButton(
                            onClick = { launchVoiceInput(VoiceTargetField.Q1_ACTIVITY) },
                            modifier = Modifier.testTag("awareness_voice_q1_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Konuşarak aktivite ekle",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("awareness_activity_input")
                )
            }
        }

        // SORU 2: Su an ne hissediyorum?
        item(key = "q2_emotion") {
            QuestionCard(title = stringResource(R.string.awareness_q2)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    emotions.take(12).forEach { emotion ->
                        val selected = form.selectedEmotions.containsKey(emotion.id)
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.toggleEmotion(emotion.id) },
                            label = { Text(emotion.name) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.awareness_intensity_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "${form.overallIntensity} / 10",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Slider(
                    value = form.overallIntensity.toFloat(),
                    onValueChange = { viewModel.updateOverallIntensity(it.toInt()) },
                    valueRange = 1f..10f,
                    steps = 8,
                    modifier = Modifier.testTag("awareness_intensity_slider")
                )
                OutlinedTextField(
                    value = form.emotionNote,
                    onValueChange = viewModel::updateEmotionNote,
                    placeholder = { Text("Bedeninde nerede hissediyorsun? (yaz veya konuş)") },
                    trailingIcon = {
                        IconButton(
                            onClick = { launchVoiceInput(VoiceTargetField.Q2_EMOTION_NOTE) },
                            modifier = Modifier.testTag("awareness_voice_q2_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Konuşarak duygu notu ekle",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // SORU 3: Hangi otomatik dusuncenin icindeyim?
        item(key = "q3_thought") {
            QuestionCard(title = stringResource(R.string.awareness_q3)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    thoughts.take(8).forEach { thought ->
                        FilterChip(
                            selected = form.selectedThoughtId == thought.id,
                            onClick = { viewModel.selectThought(thought) },
                            label = { Text(thought.text) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = form.thoughtCustomText,
                    onValueChange = viewModel::updateThoughtCustomText,
                    placeholder = { Text("Aklından geçen cümleyi yaz veya konuş...") },
                    trailingIcon = {
                        IconButton(
                            onClick = { launchVoiceInput(VoiceTargetField.Q3_THOUGHT) },
                            modifier = Modifier.testTag("awareness_voice_q3_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Konuşarak düşünce ekle",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("awareness_thought_input")
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Düşünce kalıbı / kategori (isteğe bağlı):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = form.selectedCategoryId == category.id,
                            onClick = { viewModel.selectCategory(category.id) },
                            label = { Text(category.name) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = form.thoughtNote,
                    onValueChange = viewModel::updateThoughtNote,
                    placeholder = { Text("Detaylı not veya şefkatli alternatif bakış...") },
                    trailingIcon = {
                        IconButton(
                            onClick = { launchVoiceInput(VoiceTargetField.Q3_THOUGHT_NOTE) },
                            modifier = Modifier.testTag("awareness_voice_q3_note_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Konuşarak detaylı not ekle",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Istege bagli Aliskanlik / Kimlik baglantisi
        item(key = "optional_link") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.awareness_link_label),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        TextButton(onClick = { showOptionalLinks = !showOptionalLinks }) {
                            Icon(
                                imageVector = if (showOptionalLinks) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showOptionalLinks) "Gizle" else "Göster"
                            )
                        }
                    }

                    if (showOptionalLinks) {
                        if (habits.isNotEmpty()) {
                            Text("Alışkanlıklar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                habits.forEach { h ->
                                    FilterChip(
                                        selected = form.linkedHabitId == h.habit.id,
                                        onClick = { viewModel.selectLinkedHabit(h.habit.id) },
                                        label = { Text(h.habit.title) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        if (identities.isNotEmpty()) {
                            Text("Kimlikler", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                identities.forEach { idItem ->
                                    FilterChip(
                                        selected = form.linkedIdentityId == idItem.id,
                                        onClick = { viewModel.selectLinkedIdentity(idItem.id) },
                                        label = { Text(idItem.title) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "save_cta") {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.saveEntry()
                },
                enabled = form.hasAnyInput && !form.isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("awareness_save_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.awareness_save), style = MaterialTheme.typography.titleSmall)
            }
        }
    }

    if (showUrgeDelaySheet) {
        val badHabits = remember(habits) { habits.filter { it.habit.type == HabitType.BAD } }
        val activeHabit = remember(badHabits, form.linkedHabitId) {
            badHabits.firstOrNull { it.habit.id == form.linkedHabitId } ?: badHabits.firstOrNull()
        }
        UrgeDelaySheet(
            habitTitle = activeHabit?.habit?.title ?: "Dürtü Anı",
            commitmentNote = activeHabit?.habit?.commitmentNote.orEmpty(),
            avoidanceBenefit = activeHabit?.habit?.avoidanceBenefitLabel.orEmpty(),
            selectableHabits = badHabits,
            selectedHabitId = activeHabit?.habit?.id,
            onSelectHabit = { habitId -> viewModel.selectLinkedHabit(habitId) },
            onDismiss = { showUrgeDelaySheet = false },
            onOvercameUrge = {
                showUrgeDelaySheet = false
                viewModel.logQuickPresentAnchor("Dürtüyü 10 saniye nefesle atlattım")
            },
            onLogUrgeAwareness = {
                showUrgeDelaySheet = false
                if (!form.isUrgeTriggered) {
                    viewModel.toggleUrgeTriggered()
                }
            },
            personalManifesto = personalManifesto,
            onSavePersonalManifesto = onSavePersonalManifesto
        )
    }
}

/**
 * Gunluk Gruplanmis Farkindalik Verileri:
 * 20 veya 100 notluk gunlerde bile rahat tarama icin Katlanabilir Gun Basliklari +
 * Kompakt/Detayli gorunum gecisi + Excel (CSV) disari aktarim.
 */
@Composable
private fun AwarenessDailyJournalPane(
    viewModel: AwarenessViewModel,
    journal: AwarenessJournalState,
    onExportEntries: (List<AwarenessEntrySummary>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val emotions by viewModel.emotions.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Ozet + Excel Disari Aktarim + Kompakt/Detayli gorunum gecisi
        item(key = "journal_summary_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Günlük Farkındalık Arşivin",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${journal.dailyGroups.size} gün • ${journal.totalFilteredCount} kayıt" +
                                    (journal.overallAvgIntensity?.let {
                                        " • Ort. ${String.format(Locale("tr", "TR"), "%.1f", it)}/10"
                                    }.orEmpty()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = viewModel::toggleCompactTimelineMode,
                            modifier = Modifier.testTag("journal_toggle_density_btn")
                        ) {
                            Icon(
                                imageVector = if (journal.compactTimelineMode) Icons.Rounded.ViewAgenda else Icons.Rounded.ViewStream,
                                contentDescription = if (journal.compactTimelineMode) "Detaylı görünüme geç" else "Kompakt zaman çizelgesine geç",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Button(
                        onClick = { onExportEntries(journal.filteredEntries, journal.dateRange.name) },
                        enabled = journal.filteredEntries.isNotEmpty(),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("journal_export_excel_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Excel (UTF-8 CSV) Dışa Aktar (${journal.totalFilteredCount} kayıt)")
                    }
                }
            }
        }

        // Arama + Tarih ve Duygu Filtreleri
        item(key = "journal_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = journal.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = { Text("Düşünce, duygu, aktivite veya not ara...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (journal.searchQuery.isNotBlank()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(JournalDateRange.entries) { range ->
                        FilterChip(
                            selected = journal.dateRange == range,
                            onClick = { viewModel.selectDateRange(range) },
                            label = { Text(range.label) }
                        )
                    }
                }

                if (emotions.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = journal.selectedEmotionFilterId == null,
                                onClick = { viewModel.toggleEmotionFilter(null) },
                                label = { Text("Tüm Duygular") }
                            )
                        }
                        items(emotions.take(10), key = { it.id }) { emo ->
                            FilterChip(
                                selected = journal.selectedEmotionFilterId == emo.id,
                                onClick = { viewModel.toggleEmotionFilter(emo.id) },
                                label = { Text(emo.name) }
                            )
                        }
                    }
                }
            }
        }

        if (journal.dailyGroups.isEmpty()) {
            item(key = "journal_empty") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelfImprovement,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text("Bu filtrede henüz kayıt yok", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Yeni Kayıt sekmesinden günde dilediğin kadar (2, 20 veya 100+) farkındalık kaydı ekleyebilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(onClick = { viewModel.selectTab(AwarenessTab.NEW_ENTRY) }) {
                            Text("Yeni Kayıt Ekle")
                        }
                    }
                }
            }
        } else {
            journal.dailyGroups.forEach { group ->
                val isCollapsed = journal.collapsedDays.contains(group.epochDay)

                item(key = "day_header_${group.epochDay}") {
                    DailyGroupHeader(
                        group = group,
                        isCollapsed = isCollapsed,
                        onToggleCollapse = { viewModel.toggleDayCollapsed(group.epochDay) },
                        onExportDay = {
                            onExportEntries(group.entries, group.subDateLabel)
                        }
                    )
                }

                if (!isCollapsed) {
                    val totalInDay = group.entries.size
                    items(
                        items = group.entries.withIndex().toList(),
                        key = { indexed -> indexed.value.id }
                    ) { indexed ->
                        // En eski #1, en yeni #N seklinde gun ici kronolojik sira
                        val daySeqNumber = totalInDay - indexed.index
                        if (journal.compactTimelineMode) {
                            CompactTimelineEntryRow(
                                seqNumber = daySeqNumber,
                                entry = indexed.value,
                                onDelete = { viewModel.deleteEntry(indexed.value.id) }
                            )
                        } else {
                            DetailedAwarenessEntryCard(
                                seqNumber = daySeqNumber,
                                entry = indexed.value,
                                onDelete = { viewModel.deleteEntry(indexed.value.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyGroupHeader(
    group: DailyAwarenessGroup,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onExportDay: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clickable(onClick = onToggleCollapse)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "${group.headerLabel} • ${group.subDateLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    val meta = buildString {
                        append("${group.entries.size} kayıt")
                        group.topEmotionName?.let { append(" • Baskın: $it") }
                        group.averageIntensity?.let {
                            append(" • Ort. ${String.format(Locale("tr", "TR"), "%.1f", it)}/10")
                        }
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onExportDay,
                    modifier = Modifier.testTag("export_day_${group.epochDay}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TableChart,
                        contentDescription = "Bu günü Excel olarak dışa aktar",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Icon(
                    imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = if (isCollapsed) "Günü aç" else "Günü daralt",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun CompactTimelineEntryRow(
    seqNumber: Int,
    entry: AwarenessEntrySummary,
    onDelete: () -> Unit
) {
    val timeText = remember(entry.createdAt) {
        SimpleDateFormat("HH:mm", Locale("tr", "TR")).format(Date(entry.createdAt))
    }
    val headline = entry.thoughtLabel.ifBlank {
        entry.activityLabel.ifBlank { entry.thoughtNote.ifBlank { "Farkındalık kaydı" } }
    }
    val sub = buildString {
        if (entry.emotions.isNotEmpty()) {
            append(entry.emotions.joinToString(", ") { "${it.name} (${it.intensity})" })
        }
        if (entry.activityLabel.isNotBlank() && headline != entry.activityLabel) {
            if (isNotEmpty()) append(" • ")
            append(entry.activityLabel)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("#$seqNumber", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(timeText, style = MaterialTheme.typography.labelMedium)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Sil",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailedAwarenessEntryCard(
    seqNumber: Int,
    entry: AwarenessEntrySummary,
    onDelete: () -> Unit
) {
    val timeText = remember(entry.createdAt) {
        SimpleDateFormat("HH:mm", Locale("tr", "TR")).format(Date(entry.createdAt))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "#$seqNumber",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (entry.isUrgeTriggered) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "Dürtü Anı",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Kaydı sil",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (entry.activityLabel.isNotBlank()) {
                AnswerSection(label = "1. Ne yapıyordum?") {
                    Text(
                        text = entry.activityLabel,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (entry.emotions.isNotEmpty() || entry.emotionNote.isNotBlank()) {
                AnswerSection(label = "2. Ne hissettim?") {
                    if (entry.emotions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            entry.emotions.forEach { badge ->
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "${badge.name} • ${badge.intensity}/10",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (entry.emotionNote.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = entry.emotionNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (entry.thoughtLabel.isNotBlank() || entry.thoughtNote.isNotBlank()) {
                AnswerSection(label = "3. Otomatik Düşünce") {
                    if (entry.thoughtLabel.isNotBlank()) {
                        Text(
                            text = "“${entry.thoughtLabel}”",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (!entry.thoughtCategoryName.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = entry.thoughtCategoryName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (entry.thoughtNote.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = entry.thoughtNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!entry.linkedHabitTitle.isNullOrBlank() || !entry.linkedIdentityTitle.isNullOrBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    val links = listOfNotNull(
                        entry.linkedHabitTitle?.let { "Alışkanlık: $it" },
                        entry.linkedIdentityTitle?.let { "Kimlik: $it" }
                    ).joinToString("  •  ")
                    Text(
                        text = links,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun AnswerSection(
    label: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        content()
    }
}

@Composable
private fun QuestionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
