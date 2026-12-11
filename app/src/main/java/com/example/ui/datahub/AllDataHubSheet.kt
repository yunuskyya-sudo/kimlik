package com.example.ui.datahub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitLogStatus
import com.example.data.local.entity.PersonalNoteEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.domain.model.AwarenessEntrySummary
import com.example.domain.model.HabitLogExportRow
import com.example.domain.model.LocalDayHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DataHubFilter(val label: String, val tag: String) {
    ALL("Tümü", "all_data_filter_all"),
    HABITS("Alışkanlık", "all_data_filter_habits"),
    NOTES("Notlar", "all_data_filter_notes"),
    AWARENESS("Farkındalık", "all_data_filter_awareness")
}

private data class UnifiedDataRow(
    val id: String,
    val filterType: DataHubFilter,
    val timestampMillis: Long,
    val badgeLabel: String,
    val title: String,
    val valueHighlight: String,
    val subtitle: String,
    val dateLabel: String
)

/**
 * Tek dokunusla Aliskanlik + Not + Farkindalik verilerinin tamamini bir arada gosteren
 * birlesik veri merkezi penceresi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllDataHubSheet(
    habitLogs: List<HabitLogExportRow>,
    personalNotes: List<PersonalNoteEntity>,
    reflections: List<ReflectionNoteEntity>,
    awarenessEntries: List<AwarenessEntrySummary>,
    onExportAllExcel: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFilter by remember { mutableStateOf(DataHubFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val dateTimeFmt = remember(trLocale) { SimpleDateFormat("dd MMM · HH:mm", trLocale) }
    val dateOnlyFmt = remember(trLocale) { SimpleDateFormat("dd MMM yyyy", trLocale) }

    val totalNotesCount = personalNotes.size + reflections.size

    val unifiedRows = remember(habitLogs, personalNotes, reflections, awarenessEntries) {
        buildList {
            habitLogs.forEachIndexed { idx, row ->
                val ts = row.completedAt.takeIf { it > 0L }
                    ?: LocalDayHelper.epochDayToNoonMillis(row.dateEpochDay)
                val statusLabel = when (row.status) {
                    HabitLogStatus.FULL -> "Evet"
                    HabitLogStatus.TWO_MINUTE -> "2 dk"
                    HabitLogStatus.AVOIDED -> "Korundu"
                    HabitLogStatus.SKIPPED -> "Hayır"
                }
                add(
                    UnifiedDataRow(
                        id = "habit_${row.dateEpochDay}_${row.habitTitle}_$idx",
                        filterType = DataHubFilter.HABITS,
                        timestampMillis = ts,
                        badgeLabel = "Alışkanlık",
                        title = row.habitTitle,
                        valueHighlight = statusLabel,
                        subtitle = listOf(row.identityTitle, row.twoMinuteVersion)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        dateLabel = dateOnlyFmt.format(Date(LocalDayHelper.epochDayToNoonMillis(row.dateEpochDay)))
                    )
                )
            }

            personalNotes.forEach { note ->
                add(
                    UnifiedDataRow(
                        id = "note_${note.id}",
                        filterType = DataHubFilter.NOTES,
                        timestampMillis = note.updatedAt,
                        badgeLabel = "Not · ${note.category}",
                        title = note.title.ifBlank { "Kişisel Not" },
                        valueHighlight = if (note.isPinned) "Sabitli" else "",
                        subtitle = note.content,
                        dateLabel = dateTimeFmt.format(Date(note.updatedAt))
                    )
                )
            }

            reflections.forEach { ref ->
                val ts = ref.updatedAt.takeIf { it > 0L }
                    ?: LocalDayHelper.epochDayToNoonMillis(ref.dateEpochDay)
                add(
                    UnifiedDataRow(
                        id = "ref_${ref.dateEpochDay}",
                        filterType = DataHubFilter.NOTES,
                        timestampMillis = ts,
                        badgeLabel = "Yansıma",
                        title = "Gün Sonu Yansıması",
                        valueHighlight = "",
                        subtitle = ref.content,
                        dateLabel = dateOnlyFmt.format(Date(LocalDayHelper.epochDayToNoonMillis(ref.dateEpochDay)))
                    )
                )
            }

            awarenessEntries.forEach { entry ->
                val emotionsSummary = entry.emotions.joinToString(", ") { "${it.name} (${it.intensity}/10)" }
                val details = listOf(entry.thoughtLabel, entry.emotionNote, entry.thoughtNote)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                add(
                    UnifiedDataRow(
                        id = "aware_${entry.id}",
                        filterType = DataHubFilter.AWARENESS,
                        timestampMillis = entry.createdAt,
                        badgeLabel = if (entry.isUrgeTriggered) "Farkındalık · Dürtü" else "Farkındalık",
                        title = entry.activityLabel.ifBlank { "Şimdiki An Kaydı" },
                        valueHighlight = emotionsSummary,
                        subtitle = details,
                        dateLabel = dateTimeFmt.format(Date(entry.createdAt))
                    )
                )
            }
        }.sortedByDescending { it.timestampMillis }
    }

    val filteredRows = remember(unifiedRows, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase(trLocale)
        unifiedRows.filter { row ->
            val matchesTab = selectedFilter == DataHubFilter.ALL || row.filterType == selectedFilter
            val matchesQuery = q.isEmpty() ||
                row.title.lowercase(trLocale).contains(q) ||
                row.subtitle.lowercase(trLocale).contains(q) ||
                row.valueHighlight.lowercase(trLocale).contains(q) ||
                row.badgeLabel.lowercase(trLocale).contains(q)
            matchesTab && matchesQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .testTag("all_data_hub_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Ust Baslik + Tek Buton Disa Aktar (Sabit)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tüm Verilerim",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Alışkanlık, not ve farkındalık tek yerde",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onExportAllExcel,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("all_data_export_excel_btn")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Dışa Aktar", style = MaterialTheme.typography.labelMedium)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            // 2. Kaydirilabilir Ozet + Arama + Filtre + Birlesik Kayit Listesi
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("all_data_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item(key = "counters") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HubCountPill(
                            icon = Icons.Rounded.WbSunny,
                            label = "Alışkanlık",
                            count = habitLogs.size,
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        HubCountPill(
                            icon = Icons.Rounded.Description,
                            label = "Not",
                            count = totalNotesCount,
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        HubCountPill(
                            icon = Icons.Rounded.SelfImprovement,
                            label = "Farkındalık",
                            count = awarenessEntries.size,
                            accent = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item(key = "search_bar") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Alışkanlık, not veya farkındalık ara...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("all_data_search_input")
                    )
                }

                item(key = "filter_chips") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(DataHubFilter.entries, key = { it.name }) { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = {
                                    Text(
                                        text = filter.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(filter.tag)
                            )
                        }
                    }
                }

                if (filteredRows.isEmpty()) {
                    item(key = "empty_state") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Henüz kayıt bulunamadı",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Alışkanlık işaretlediğinde, not yazdığında veya farkındalık kaydı eklediğinde tümü burada listelenir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredRows, key = { it.id }) { row ->
                        UnifiedDataRowCard(row = row)
                    }
                }
            }
        }
    }
}

@Composable
private fun HubCountPill(
    icon: ImageVector,
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UnifiedDataRowCard(row: UnifiedDataRow) {
    val accent = when (row.filterType) {
        DataHubFilter.HABITS -> MaterialTheme.colorScheme.primary
        DataHubFilter.NOTES -> MaterialTheme.colorScheme.secondary
        DataHubFilter.AWARENESS -> MaterialTheme.colorScheme.tertiary
        DataHubFilter.ALL -> MaterialTheme.colorScheme.primary
    }
    val icon = when (row.filterType) {
        DataHubFilter.HABITS -> Icons.Rounded.CheckCircle
        DataHubFilter.NOTES -> Icons.Rounded.Description
        DataHubFilter.AWARENESS -> Icons.Rounded.SelfImprovement
        DataHubFilter.ALL -> Icons.Rounded.CheckCircle
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                        Text(
                            text = row.badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                }
                Text(
                    text = row.dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (row.valueHighlight.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = row.valueHighlight,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (row.subtitle.isNotBlank()) {
                Text(
                    text = row.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
