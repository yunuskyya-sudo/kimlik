package com.example.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.domain.model.AwarenessEntrySummary
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class GlobalSearchFilter(val label: String) {
    ALL("Tümü"),
    HABITS("Alışkanlıklar"),
    HABIT_NOTES("Günlük Notlar"),
    PERSONAL_NOTES("Kişisel Notlar"),
    AWARENESS("Farkındalık")
}

private sealed class GlobalSearchHit(
    val id: String,
    val filter: GlobalSearchFilter,
    val title: String,
    val snippet: String,
    val badge: String,
    val icon: ImageVector
) {
    class HabitHit(
        val habitId: Long,
        title: String,
        snippet: String,
        isArchived: Boolean
    ) : GlobalSearchHit(
        id = "habit_$habitId",
        filter = GlobalSearchFilter.HABITS,
        title = title,
        snippet = snippet,
        badge = if (isArchived) "Arşivde" else "Alışkanlık",
        icon = if (isArchived) Icons.Rounded.Archive else Icons.Rounded.WbSunny
    )

    class HabitDailyNoteHit(
        val habitId: Long,
        logId: Long,
        habitTitle: String,
        dateLabel: String,
        noteText: String
    ) : GlobalSearchHit(
        id = "hlog_$logId",
        filter = GlobalSearchFilter.HABIT_NOTES,
        title = "$habitTitle · $dateLabel",
        snippet = noteText,
        badge = "Günlük Not",
        icon = Icons.Rounded.EditNote
    )

    class PersonalNoteHit(
        val noteId: Long,
        title: String,
        snippet: String,
        category: String
    ) : GlobalSearchHit(
        id = "pnote_$noteId",
        filter = GlobalSearchFilter.PERSONAL_NOTES,
        title = title,
        snippet = snippet,
        badge = category.ifBlank { "Not" },
        icon = Icons.Rounded.Description
    )

    class ReflectionHit(
        dateEpochDay: Long,
        dateLabel: String,
        content: String
    ) : GlobalSearchHit(
        id = "refl_$dateEpochDay",
        filter = GlobalSearchFilter.PERSONAL_NOTES,
        title = "Gün Sonu Yansıması · $dateLabel",
        snippet = content,
        badge = "Yansıma",
        icon = Icons.Rounded.Description
    )

    class AwarenessHit(
        entryId: Long,
        title: String,
        snippet: String,
        dateLabel: String
    ) : GlobalSearchHit(
        id = "aware_$entryId",
        filter = GlobalSearchFilter.AWARENESS,
        title = title,
        snippet = snippet,
        badge = dateLabel,
        icon = Icons.Rounded.SelfImprovement
    )
}

/**
 * Genel Arama Alt Sayfasi:
 * Aktif/arsivli aliskanliklar, gunluk aliskanlik notlari, kisisel notlar,
 * gun sonu yansimalari ve farkindalik kayitlarinda aninda Turkce uyumlu kelime aramasi yapar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
    activeHabits: List<HabitDashboardItem>,
    archivedHabits: List<HabitEntity>,
    personalNotes: List<PersonalNoteEntity>,
    reflections: List<ReflectionNoteEntity>,
    awarenessEntries: List<AwarenessEntrySummary>,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenNotesTab: () -> Unit,
    onOpenAwarenessTab: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(GlobalSearchFilter.ALL) }
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val dateFormat = remember { SimpleDateFormat("d MMM HH:mm", Locale.forLanguageTag("tr-TR")) }

    val allHits = remember(query, activeHabits, archivedHabits, personalNotes, reflections, awarenessEntries) {
        val q = query.trim().lowercase(trLocale)
        if (q.isEmpty()) {
            emptyList()
        } else {
            buildList {
                // 1. Aktif aliskanliklar + gunluk log notlari
                activeHabits.forEach { item ->
                    val h = item.habit
                    val habitMatches = h.title.lowercase(trLocale).contains(q) ||
                        (item.identity?.title?.lowercase(trLocale)?.contains(q) == true) ||
                        h.twoMinuteVersion.lowercase(trLocale).contains(q) ||
                        h.drivingReasons.lowercase(trLocale).contains(q) ||
                        h.obstaclePlan.lowercase(trLocale).contains(q) ||
                        h.promptQuestion.lowercase(trLocale).contains(q)
                    if (habitMatches) {
                        val snippet = listOf(
                            item.identity?.title,
                            h.formattedScheduleLabel(),
                            h.twoMinuteVersion.takeIf { it.isNotBlank() }
                        ).filterNotNull().joinToString(" · ")
                        add(
                            GlobalSearchHit.HabitHit(
                                habitId = h.id,
                                title = h.title,
                                snippet = snippet.ifBlank { h.formattedScheduleLabel() },
                                isArchived = false
                            )
                        )
                    }

                    // Aliskanlik gunluk notlari
                    item.allLogs
                        .filter { it.note.isNotBlank() && it.note.lowercase(trLocale).contains(q) }
                        .sortedByDescending { it.dateEpochDay }
                        .take(15)
                        .forEach { log ->
                            add(
                                GlobalSearchHit.HabitDailyNoteHit(
                                    habitId = h.id,
                                    logId = log.id,
                                    habitTitle = h.title,
                                    dateLabel = LocalDayHelper.formatEpochDayShort(log.dateEpochDay),
                                    noteText = log.note
                                )
                            )
                        }
                }

                // 2. Arsivlenmis aliskanliklar
                archivedHabits.forEach { h ->
                    val matches = h.title.lowercase(trLocale).contains(q) ||
                        h.twoMinuteVersion.lowercase(trLocale).contains(q) ||
                        h.drivingReasons.lowercase(trLocale).contains(q)
                    if (matches) {
                        add(
                            GlobalSearchHit.HabitHit(
                                habitId = h.id,
                                title = h.title,
                                snippet = "Arşivlenmiş alışkanlık · ${h.formattedScheduleLabel()}",
                                isArchived = true
                            )
                        )
                    }
                }

                // 3. Kisisel notlar
                personalNotes.forEach { note ->
                    val matches = note.title.lowercase(trLocale).contains(q) ||
                        note.content.lowercase(trLocale).contains(q) ||
                        note.category.lowercase(trLocale).contains(q)
                    if (matches) {
                        add(
                            GlobalSearchHit.PersonalNoteHit(
                                noteId = note.id,
                                title = note.title,
                                snippet = note.content.ifBlank { note.category },
                                category = note.category
                            )
                        )
                    }
                }

                // 4. Gun sonu yansima notlari
                reflections.forEach { refl ->
                    if (refl.content.lowercase(trLocale).contains(q)) {
                        add(
                            GlobalSearchHit.ReflectionHit(
                                dateEpochDay = refl.dateEpochDay,
                                dateLabel = LocalDayHelper.formatEpochDayShort(refl.dateEpochDay),
                                content = refl.content
                            )
                        )
                    }
                }

                // 5. Farkindalik kayitlari
                awarenessEntries.forEach { entry ->
                    val emotionText = entry.emotions.joinToString(", ") { it.name }
                    val searchable = listOfNotNull(
                        entry.activityLabel,
                        emotionText,
                        entry.emotionNote,
                        entry.thoughtLabel,
                        entry.thoughtCategoryName,
                        entry.thoughtNote,
                        entry.linkedHabitTitle,
                        entry.linkedIdentityTitle
                    ).joinToString(" ").lowercase(trLocale)

                    if (searchable.contains(q)) {
                        val title = listOf(
                            entry.activityLabel.takeIf { it.isNotBlank() },
                            emotionText.takeIf { it.isNotBlank() }
                        ).filterNotNull().joinToString(" · ").ifBlank { "Farkındalık Kaydı" }
                        val snippet = listOf(
                            entry.thoughtLabel.takeIf { it.isNotBlank() },
                            entry.thoughtNote.takeIf { it.isNotBlank() },
                            entry.emotionNote.takeIf { it.isNotBlank() }
                        ).filterNotNull().joinToString(" — ").ifBlank { "Farkındalık gözlemi" }
                        add(
                            GlobalSearchHit.AwarenessHit(
                                entryId = entry.id,
                                title = title,
                                snippet = snippet,
                                dateLabel = dateFormat.format(Date(entry.createdAt))
                            )
                        )
                    }
                }
            }
        }
    }

    val filteredHits = remember(allHits, selectedFilter) {
        if (selectedFilter == GlobalSearchFilter.ALL) allHits
        else allHits.filter { it.filter == selectedFilter }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("global_search_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Genel Arama",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Alışkanlık, günlük not, kişisel not veya farkındalık ara...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.testTag("global_search_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Aramayı temizle"
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(GlobalSearchFilter.entries) { filter ->
                    val count = if (query.isBlank()) {
                        null
                    } else if (filter == GlobalSearchFilter.ALL) {
                        allHits.size
                    } else {
                        allHits.count { it.filter == filter }
                    }
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = if (count != null) "${filter.label} ($count)" else filter.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("global_search_filter_${filter.name.lowercase()}")
                    )
                }
            }

            if (query.isBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Tüm kayıtlarında anında ara",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Aktif ve arşivli alışkanlıklar (${activeHabits.size + archivedHabits.size}), kişisel notlar & yansımalar (${personalNotes.size + reflections.size}) ve farkındalık kayıtları (${awarenessEntries.size}) içinde tek seferde arama yapabilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (filteredHits.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"$query\" ile eşleşen kayıt bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(filteredHits, key = { it.id }) { hit ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onDismiss()
                                    when (hit) {
                                        is GlobalSearchHit.HabitHit -> onOpenHabitDetail(hit.habitId)
                                        is GlobalSearchHit.HabitDailyNoteHit -> onOpenHabitDetail(hit.habitId)
                                        is GlobalSearchHit.PersonalNoteHit,
                                        is GlobalSearchHit.ReflectionHit -> onOpenNotesTab()
                                        is GlobalSearchHit.AwarenessHit -> onOpenAwarenessTab()
                                    }
                                }
                                .testTag("global_search_hit_${hit.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = hit.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = hit.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = hit.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = hit.snippet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Aç",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
