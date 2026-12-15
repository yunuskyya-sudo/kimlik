package com.example.ui.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.WeeklyReviewEntity
import com.example.data.repository.CorrelationInsight
import com.example.data.repository.CorrelationKind
import com.example.data.repository.SmokingSavingsSummary
import com.example.data.repository.WeeklyReportData
import com.example.domain.model.LocalDayHelper
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    viewModel: InsightsViewModel,
    onNavigateBack: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    advancedFeaturesEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSmokingConfigDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeFeedback()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Analiz & Haftalık Rapor",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Korelasyonlar, Pazar Raporu & Tasarruf",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("insights_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri dön"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        val summary = state.summary
        if (!state.isLoaded || summary == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Analiz hesaplanıyor...", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. HAFTALIK PAZAR DEGERLENDIRME RAPORU
                    item(key = "weekly_report") {
                        WeeklyReportCard(
                            report = summary.weeklyReport,
                            onOpenHabitDetail = onOpenHabitDetail
                        )
                    }

                    // 1B. YILLIK KIMLIK IZ HARITASI (Gelismis)
                    if (advancedFeaturesEnabled && summary.yearlyHeatmap.isNotEmpty()) {
                        item(key = "yearly_heatmap") {
                            YearlyIdentityHeatmapCard(days = summary.yearlyHeatmap)
                        }
                    }

                    // 1C. AYLIK OZET & PAYLASILABILIR KART
                    if (summary.monthlySummaries.isNotEmpty()) {
                        item(key = "monthly_summary_card") {
                            MonthlySummarySectionCard(summaries = summary.monthlySummaries)
                        }
                    }

                    // 2. GELECEK HAFTANIN 1 ODAK CUMLESI
                    item(key = "weekly_focus_editor") {
                        WeeklyFocusReviewCard(
                            weekStartEpochDay = summary.weeklyReport.weekStartEpochDay,
                            currentReview = summary.currentWeekReview,
                            pastReviews = summary.pastReviews,
                            onSave = { focus, win, obstacle ->
                                viewModel.saveWeeklyReview(
                                    weekStartEpochDay = summary.weeklyReport.weekStartEpochDay,
                                    focusSentence = focus,
                                    winNote = win,
                                    obstacleNote = obstacle
                                )
                            }
                        )
                    }

                    // 3. SIGARA & BIRAKMA KAZANIM SAYACI
                    summary.smokingSavings?.let { savings ->
                        item(key = "smoking_savings") {
                            SmokingSavingsSectionCard(
                                savings = savings,
                                onEditConfig = { showSmokingConfigDialog = true },
                                onOpenHabit = { onOpenHabitDetail(savings.habitId) }
                            )
                        }
                    }

                    // 4. CAPRAZ ANALIZLER (RUH HALI, UYKU, FARKINDALIK GRAFIKLERI - Gelismis)
                    if (advancedFeaturesEnabled) {
                        item(key = "cross_metric_analytics") {
                            CrossMetricCorrelationCard(
                                crossMetrics = summary.crossMetrics
                            )
                        }
                    }

                    // 5. ALISKANLIKLAR ARASI KORELASYON & TETIKLEYICILER
                    item(key = "correlations") {
                        CorrelationsSectionCard(
                            correlations = summary.correlations
                        )
                    }
                }
            }

            if (showSmokingConfigDialog && summary.smokingSavings != null) {
                SmokingConfigDialog(
                    current = summary.smokingSavings,
                    onDismiss = { showSmokingConfigDialog = false },
                    onSave = { price, perPack, baseline ->
                        viewModel.updateSmokingConfig(price, perPack, baseline)
                        showSmokingConfigDialog = false
                    }
                )
            }
        }
    }
}

@Composable
private fun WeeklyReportCard(
    report: WeeklyReportData,
    onOpenHabitDetail: (Long) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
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
                        text = "HAFTALIK PAZAR RAPORU",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = report.weekRangeLabel,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "%${report.overallCompletionPercent}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (report.overallCompletionPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniKpiBox(
                    label = "Haftalık Oy",
                    value = "+${report.totalVotesEarned}",
                    modifier = Modifier.weight(1f)
                )
                MiniKpiBox(
                    label = "Aktif Alışkanlık",
                    value = "${report.activeHabitCount}",
                    modifier = Modifier.weight(1f)
                )
            }

            if (report.topStrongest.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Bu Haftanın En Güçlü 3 Alışkanlığı",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.topStrongest.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onOpenHabitDetail(item.habitId) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${item.completedDays}/${item.targetDays} gün • %${item.percent}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            report.needsAttention?.let { weak ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenHabitDetail(weak.habitId) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PriorityHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Destek Bekleyen 1 Alışkanlık",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "${weak.title} (${weak.completedDays}/${weak.targetDays} gün • %${weak.percent})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (report.numericHighlights.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = "7 Günlük Sayısal Ortalamalar",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.numericHighlights.forEach { item ->
                        val avg = item.averageNumeric ?: return@forEach
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${LocalDayHelper.formatDecimalCompact(avg)} ${item.unit}/gün",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyFocusReviewCard(
    weekStartEpochDay: Long,
    currentReview: WeeklyReviewEntity?,
    pastReviews: List<WeeklyReviewEntity>,
    onSave: (focus: String, win: String, obstacle: String) -> Unit
) {
    var focusText by remember(weekStartEpochDay, currentReview?.updatedAt) {
        mutableStateOf(currentReview?.focusSentence.orEmpty())
    }
    var winText by remember(weekStartEpochDay, currentReview?.updatedAt) {
        mutableStateOf(currentReview?.winNote.orEmpty())
    }
    var obstacleText by remember(weekStartEpochDay, currentReview?.updatedAt) {
        mutableStateOf(currentReview?.obstacleNote.orEmpty())
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Gelecek Haftanın 1 Odak Cümlesi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Pazar değerlendirmesi: Kendine gelecek hafta için tek bir net prensip belirle.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = focusText,
                onValueChange = { focusText = it },
                label = { Text("Gelecek haftanın odak cümlesi") },
                placeholder = { Text("Örn. 00:30'da telefonu bırakıp 01:00 öncesi uykuda olacağım") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weekly_focus_input")
            )

            OutlinedTextField(
                value = winText,
                onValueChange = { winText = it },
                label = { Text("Bu haftanın en iyi kazanımı (isteğe bağlı)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = obstacleText,
                onValueChange = { obstacleText = it },
                label = { Text("En çok zorlayan tetikleyici (isteğe bağlı)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSave(focusText, winText, obstacleText) },
                enabled = focusText.isNotBlank() || winText.isNotBlank() || obstacleText.isNotBlank(),
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("weekly_review_save_btn")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Değerlendirmeyi Kaydet")
            }

            if (pastReviews.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = "Geçmiş Hafta Odakların",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                pastReviews.take(4).forEach { past ->
                    if (past.focusSentence.isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${LocalDayHelper.formatEpochDayShort(past.weekStartEpochDay)} haftası",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = past.focusSentence,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmokingSavingsSectionCard(
    savings: SmokingSavingsSummary,
    onEditConfig: () -> Unit,
    onOpenHabit: () -> Unit
) {
    val tlFormat = remember {
        { amount: Double ->
            String.format(Locale("tr", "TR"), "%,.0f TL", amount.coerceAtLeast(0.0))
        }
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Sigara & Bırakma Kazanımı",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Baz: ${savings.baselinePerDay} adet/gün • Paket: ${savings.packPriceTl.roundToInt()} TL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onEditConfig,
                    modifier = Modifier.testTag("edit_smoking_config_btn")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Paket fiyatını düzenle")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniKpiBox(
                    label = "İçilmeyen Sigara",
                    value = "${savings.totalCigarettesAvoided} adet",
                    modifier = Modifier.weight(1f),
                    highlight = true
                )
                MiniKpiBox(
                    label = "Cebinde Kalan",
                    value = tlFormat(savings.totalMoneySavedTl),
                    modifier = Modifier.weight(1f),
                    highlight = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniKpiBox(
                    label = "Aylık Tahmini Tasarruf",
                    value = tlFormat(savings.projectedMonthlySavingsTl),
                    modifier = Modifier.weight(1f)
                )
                MiniKpiBox(
                    label = "Yıllık Tahmini Tasarruf",
                    value = tlFormat(savings.projectedYearlySavingsTl),
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Son 7 gün ort.: ${savings.recent7DayAverage?.let { LocalDayHelper.formatDecimalCompact(it) } ?: "—"} adet/gün",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Genel ort.: ${LocalDayHelper.formatDecimalCompact(savings.overallAverage)} adet • ${savings.daysUnderTarget} gün hedef altında",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onOpenHabit) {
                        Text("Detay")
                    }
                }
            }

            // Saglik kazanimi esikleri
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Sağlık Kazanım Eşikleri",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                savings.milestones.forEach { m ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (m.achieved) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (m.achieved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = m.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (m.achieved) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (m.achieved) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = m.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CorrelationsSectionCard(
    correlations: List<CorrelationInsight>
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Insights,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Korelasyon & Tetikleyici Analizi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Son 90 günlük kendi verilerinden cihaz içi keşfedilen zincir etkiler",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (correlations.isEmpty()) {
                Text(
                    text = "Alışkanlıklarını kaydetmeye devam et. Yeterli gün biriktiğinde (örn. uyku → ertesi gün okuma, spor → sigara adedi) gerçek bağlantılar burada otomatik görünecek.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                correlations.forEach { insight ->
                    CorrelationItemCard(insight = insight)
                }
            }
        }
    }
}

@Composable
private fun CorrelationItemCard(insight: CorrelationInsight) {
    val icon = when (insight.kind) {
        CorrelationKind.NEXT_DAY -> Icons.Rounded.NightlightRound
        CorrelationKind.SYNERGY -> Icons.Rounded.AutoGraph
        CorrelationKind.TRIGGER -> Icons.Rounded.WarningAmber
    }
    val accent = when (insight.kind) {
        CorrelationKind.TRIGGER -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = insight.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = accent.copy(alpha = 0.14f)
                ) {
                    val sign = if (insight.deltaPercent > 0) "+" else ""
                    Text(
                        text = "$sign%${insight.deltaPercent}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = insight.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Karsilastirma cubuklari
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Koşul sağlandığında", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("%${insight.withConditionPercent}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = accent)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((insight.withConditionPercent / 100f).coerceIn(0.03f, 1f))
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Diğer günlerde", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("%${insight.withoutConditionPercent}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((insight.withoutConditionPercent / 100f).coerceIn(0.03f, 1f))
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniKpiBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SmokingConfigDialog(
    current: SmokingSavingsSummary,
    onDismiss: () -> Unit,
    onSave: (packPriceTl: Double, perPack: Int, baselinePerDay: Int) -> Unit
) {
    var packPrice by remember { mutableStateOf(current.packPriceTl.roundToInt().toString()) }
    var perPack by remember { mutableStateOf(current.cigarettesPerPack.toString()) }
    var baseline by remember { mutableStateOf(current.baselinePerDay.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tasarruf Ayarları") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Güncel paket fiyatını ve azaltmaya başlamadan önceki günlük adedini gir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = packPrice,
                    onValueChange = { packPrice = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("1 Paket Fiyatı (TL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = perPack,
                    onValueChange = { perPack = it.filter { c -> c.isDigit() } },
                    label = { Text("Paketteki Adet") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseline,
                    onValueChange = { baseline = it.filter { c -> c.isDigit() } },
                    label = { Text("Önceki Günlük Ortalama (Adet)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    val p = packPrice.toDoubleOrNull() ?: current.packPriceTl
                    val c = perPack.toIntOrNull() ?: current.cigarettesPerPack
                    val b = baseline.toIntOrNull() ?: current.baselinePerDay
                    onSave(p, c, b)
                }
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
