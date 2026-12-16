package com.example.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitIconBadge
import com.example.ui.components.HabitIconPickerSection
import com.example.ui.components.HabitMasteryBadge
import com.example.ui.components.HabitReminderTimesSection
import com.example.ui.components.PauseHabitDialog
import com.example.ui.components.WeekdaySchedulePicker
import com.example.ui.components.resolveHabitMasteryPalette

/**
 * Aliskanlik uzerine dokunuldugunda acilan kompakt modal:
 * - Varsayilan Mod: Evet / Hayir secimi, gunluk not ve kilitsiz sayisal deger girisi (-1 / +1)
 * - Duzenle Modu (modal icinde): Detay sayfasina gitmeden aliskanlik adi, ikonu, hedefi, sikligi ve
 *   2 dk/getiri notunu aninda duzenleme veya arsivleme
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitQuickCheckInModal(
    item: HabitDashboardItem,
    onDismiss: () -> Unit,
    onOpenDetail: () -> Unit,
    onSave: (selectedStatus: HabitLogStatus?, newMeasuredValue: Double?, note: String) -> Unit,
    onAutoSave: ((selectedStatus: HabitLogStatus?, newMeasuredValue: Double?, note: String) -> Unit)? = null,
    onUrgeClick: (() -> Unit)? = null,
    onSaveHabitEdit: (
        title: String,
        iconKey: String,
        targetValue: Double?,
        targetUnit: String,
        activeDaysMask: Int,
        twoMinuteOrBenefit: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    onSaveHabitReminder: (
        enabled: Boolean,
        timesMinutes: List<Int>,
        daysMask: Int
    ) -> Unit = { _, _, _ -> },
    onArchiveHabit: () -> Unit = {},
    onPauseHabit: (days: Int?) -> Unit = {},
    onResumeHabit: () -> Unit = {}
) {
    val isBad = item.habit.type == HabitType.BAD
    val unit = item.habit.targetUnit.ifBlank { "adet" }
    val target = item.habit.targetValue
    val todayEpochDay = remember { LocalDayHelper.todayEpochDay() }
    val isPausedToday = item.habit.isPausedOnEpochDay(todayEpochDay)

    var isEditMode by remember(item.habit.id) { mutableStateOf(false) }
    var confirmArchive by remember(item.habit.id) { mutableStateOf(false) }
    var showPauseDialog by remember(item.habit.id) { mutableStateOf(false) }

    // --- Check-in Modu State (habit.id'ye bagli: canli otomatik kayit yazarken imleci bozmaz) ---
    val primaryYesStatus = if (isBad) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
    var selectedStatus by remember(item.habit.id) {
        mutableStateOf(item.todayStatus)
    }
    var valueText by remember(item.habit.id) {
        mutableStateOf(
            item.todayMeasuredValue?.let { LocalDayHelper.formatDecimalCompact(it) }.orEmpty()
        )
    }
    var noteText by remember(item.habit.id) {
        mutableStateOf(item.todayNote)
    }
    var hasAutoSavedOnce by remember(item.habit.id) { mutableStateOf(false) }
    var lastPersistedTriple by remember(item.habit.id) {
        mutableStateOf(Triple(item.todayStatus, item.todayMeasuredValue, item.todayNote.trim()))
    }

    fun computeNumericStatus(value: Double): HabitLogStatus = when {
        target != null && isBad -> if (value <= target) HabitLogStatus.AVOIDED else HabitLogStatus.SKIPPED
        target != null && value >= target -> HabitLogStatus.FULL
        value > 0.0 -> HabitLogStatus.TWO_MINUTE
        else -> HabitLogStatus.SKIPPED
    }

    fun persistNow(
        status: HabitLogStatus?,
        measuredVal: Double?,
        note: String,
        isExplicitClose: Boolean = false
    ) {
        val cleanNote = note.trim()
        val currentTriple = Triple(status, measuredVal, cleanNote)
        val changed = currentTriple != lastPersistedTriple
        if (changed) {
            lastPersistedTriple = currentTriple
            hasAutoSavedOnce = true
            val autoHandler = onAutoSave ?: onSave
            autoHandler(status, measuredVal, cleanNote)
        } else if (isExplicitClose && onAutoSave == null && !hasAutoSavedOnce) {
            onSave(status, measuredVal, cleanNote)
        }
    }

    fun flushAndDismiss() {
        if (!isEditMode) {
            val parsedVal = valueText.replace(",", ".").toDoubleOrNull()
            val effectiveStatus = if (target != null) {
                parsedVal?.let { computeNumericStatus(it) }
            } else {
                selectedStatus
            }
            persistNow(effectiveStatus, parsedVal, noteText, isExplicitClose = true)
        }
        onDismiss()
    }

    // Deger yazildiginda veya not degistiginde ekstra Kaydet tusuna gerek kalmadan aninda otomatik kaydet
    LaunchedEffect(valueText, noteText, isEditMode) {
        if (isEditMode) return@LaunchedEffect
        val parsedVal = valueText.replace(",", ".").toDoubleOrNull()
        val cleanNote = noteText.trim()
        val effectiveStatus = if (target != null) {
            parsedVal?.let { computeNumericStatus(it) }
        } else {
            selectedStatus
        }
        if (Triple(effectiveStatus, parsedVal, cleanNote) == lastPersistedTriple) return@LaunchedEffect
        // Sayisal alanda gecici gecersiz giris (ornegin "12.") varken bekle
        if (target != null && valueText.isNotBlank() && parsedVal == null) return@LaunchedEffect
        delay(280)
        persistNow(effectiveStatus, parsedVal, noteText)
    }

    // --- Duzenle Modu State ---
    var editTitle by remember(item.habit.id, item.habit.title) { mutableStateOf(item.habit.title) }
    var editIconKey by remember(item.habit.id, item.habit.iconKey) { mutableStateOf(item.habit.iconKey) }
    var editHasTarget by remember(item.habit.id, item.habit.targetValue) {
        mutableStateOf(item.habit.targetValue != null)
    }
    var editTargetValueText by remember(item.habit.id, item.habit.targetValue) {
        mutableStateOf(item.habit.targetValue?.let { LocalDayHelper.formatDecimalCompact(it) }.orEmpty())
    }
    var editTargetUnit by remember(item.habit.id, item.habit.targetUnit) {
        mutableStateOf(item.habit.targetUnit.ifBlank { "dk" })
    }
    var editDaysMask by remember(item.habit.id, item.habit.activeDaysMask) {
        mutableIntStateOf(
            item.habit.activeDaysMask.takeIf { (it and com.example.data.local.entity.HabitEntity.ALL_DAYS_MASK) != 0 }
                ?: com.example.data.local.entity.HabitEntity.ALL_DAYS_MASK
        )
    }
    var editTwoMinOrBenefit by remember(item.habit.id, item.habit.twoMinuteVersion, item.habit.avoidanceBenefitLabel) {
        mutableStateOf(if (isBad) item.habit.avoidanceBenefitLabel else item.habit.twoMinuteVersion)
    }
    var editReminderEnabled by remember(item.habit.id, item.reminderEnabled) {
        mutableStateOf(item.reminderEnabled)
    }
    var editReminderTimes by remember(item.habit.id, item.reminderMinutes) {
        mutableStateOf(item.reminderMinutes)
    }

    val isYesSelected = selectedStatus == HabitLogStatus.FULL ||
        selectedStatus == HabitLogStatus.AVOIDED ||
        selectedStatus == HabitLogStatus.TWO_MINUTE
    val isNoSelected = selectedStatus == HabitLogStatus.SKIPPED
    val isTwoMinSelected = selectedStatus == HabitLogStatus.TWO_MINUTE

    val quickPresets = remember { listOf(5.0, 15.0, 30.0) }
    val unitPresets = remember { listOf("dk", "sayfa", "adet", "bardak", "km") }

    Dialog(
        onDismissRequest = ::flushAndDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("habit_quick_checkin_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Ust Baslik Cubugu (Duzenle + Detay kisayollari)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isEditMode) {
                        IconButton(
                            onClick = {
                                isEditMode = false
                                confirmArchive = false
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("modal_edit_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Geri"
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Alışkanlığı Düzenle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Değişiklikler anında kaydedilir",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        HabitIconBadge(
                            iconKey = item.habit.iconKey,
                            habitTitle = item.habit.title,
                            habitType = item.habit.type,
                            isCompleted = isYesSelected,
                            size = 42.dp,
                            iconSize = 21.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.habit.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val masteryPalette = resolveHabitMasteryPalette(
                                tier = item.mastery.tier,
                                isBad = isBad,
                                isNoToday = false,
                                cardStyle = CardDesignStyle.SOFT_ELEVATED
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HabitMasteryBadge(
                                    mastery = item.mastery,
                                    badgeBg = masteryPalette.badgeBg,
                                    badgeFg = masteryPalette.badgeFg,
                                    showMeter = false
                                )
                                val meta = buildString {
                                    if (target != null) {
                                        val sign = if (isBad) "≤" else "≥"
                                        append("$sign ${LocalDayHelper.formatDecimalCompact(target)} $unit")
                                    } else {
                                        append(if (isBad) "${item.totalAvoidanceDays}g koruma" else "${item.activeStreakDays}g seri")
                                    }
                                }
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = item.mastery.summaryLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            item.mastery.primaryCoachingMessage?.let { notice ->
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.mastery.isEroding) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Modal ici Duzenle butonu
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { isEditMode = true }
                                .testTag("modal_edit_habit_toggle_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Alışkanlığı düzenle",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Detay kisayolu
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenDetail)
                                .testTag("modal_open_habit_detail_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Detay",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Detay sayfasına git",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // 2. Kaydirilabilir Orta Icerik (Bugun Kaydi <-> Modal Ici Duzenleme)
                AnimatedContent(
                    targetState = isEditMode,
                    label = "modal_mode_switch",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) { editing ->
                    if (!editing) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Bugun Durumu: Sadece sayisal hedefi OLMAYAN aliskanliklarda Evet / Hayir secimi gosterilir
                            if (target == null) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Bugün nasıl geçti?",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val yesBg by animateColorAsState(
                                        targetValue = when {
                                            isYesSelected && isBad -> MaterialTheme.colorScheme.secondary
                                            isYesSelected -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        label = "modal_yes_bg"
                                    )
                                    val yesFg by animateColorAsState(
                                        targetValue = when {
                                            isYesSelected && isBad -> MaterialTheme.colorScheme.onSecondary
                                            isYesSelected -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        label = "modal_yes_fg"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(yesBg)
                                            .border(
                                                width = if (isYesSelected) 1.8.dp else 1.dp,
                                                color = if (isYesSelected) yesBg else MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .alpha(if (isNoSelected) 0.52f else 1f)
                                            .clickable {
                                                val next = if (selectedStatus == primaryYesStatus) null else primaryYesStatus
                                                selectedStatus = next
                                                persistNow(next, null, noteText)
                                            }
                                            .testTag("modal_choice_yes"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = yesFg,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = if (isBad) "Korundu (Evet)" else "Evet",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = yesFg
                                            )
                                        }
                                    }

                                    val noBg by animateColorAsState(
                                        targetValue = if (isNoSelected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceContainerLow,
                                        label = "modal_no_bg"
                                    )
                                    val noFg by animateColorAsState(
                                        targetValue = if (isNoSelected) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurface,
                                        label = "modal_no_fg"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(noBg)
                                            .border(
                                                width = if (isNoSelected) 1.8.dp else 1.dp,
                                                color = if (isNoSelected) noBg else MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .alpha(if (isYesSelected) 0.52f else 1f)
                                            .clickable {
                                                val next = if (isNoSelected) null else HabitLogStatus.SKIPPED
                                                selectedStatus = next
                                                persistNow(next, null, noteText)
                                            }
                                            .testTag("modal_choice_no"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                tint = noFg,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "Hayır",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = noFg
                                            )
                                        }
                                    }
                                }

                                if (!isBad) {
                                    val twoMinHint = item.habit.twoMinuteVersion.ifBlank { "2 dk başlangıç versiyonu" }
                                    FilterChip(
                                        selected = isTwoMinSelected,
                                        onClick = {
                                            val next = if (isTwoMinSelected) null else HabitLogStatus.TWO_MINUTE
                                            selectedStatus = next
                                            persistNow(next, null, noteText)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Bolt,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = "2 dk: $twoMinHint",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("modal_choice_two_min")
                                    )
                                }
                            }
                            }

                            // Sayisal Deger Bolumu (kilitsiz + otomatik kayitli: yazinca veya +/-/5-15-30 dokununca aninda kaydeder)
                            if (target != null) {
                                fun applyNumericValue(newVal: Double) {
                                    val clamped = newVal.coerceAtLeast(0.0)
                                    val nextStatus = computeNumericStatus(clamped)
                                    valueText = LocalDayHelper.formatDecimalCompact(clamped)
                                    selectedStatus = nextStatus
                                    persistNow(nextStatus, clamped, noteText)
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalIconButton(
                                            onClick = {
                                                val current = valueText.replace(",", ".").toDoubleOrNull() ?: 0.0
                                                applyNumericValue((current - 1.0).coerceAtLeast(0.0))
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("modal_numeric_minus_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Remove,
                                                contentDescription = "1 azalt"
                                            )
                                        }

                                        OutlinedTextField(
                                            value = valueText,
                                            onValueChange = { raw ->
                                                valueText = raw
                                                val parsed = raw.replace(",", ".").toDoubleOrNull()
                                                if (parsed != null) {
                                                    selectedStatus = computeNumericStatus(parsed)
                                                } else if (raw.isBlank()) {
                                                    selectedStatus = null
                                                }
                                            },
                                            label = { Text("Bugünkü değer ($unit)") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Decimal,
                                                imeAction = ImeAction.Done
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = { flushAndDismiss() }
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("modal_numeric_input")
                                        )

                                        FilledTonalIconButton(
                                            onClick = {
                                                val current = valueText.replace(",", ".").toDoubleOrNull() ?: 0.0
                                                applyNumericValue(current + 1.0)
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("modal_numeric_plus_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = "1 artır"
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        quickPresets.forEach { preset ->
                                            val label = "${LocalDayHelper.formatDecimalCompact(preset)} $unit"
                                            FilterChip(
                                                selected = valueText.replace(",", ".").toDoubleOrNull() == preset,
                                                onClick = { applyNumericValue(preset) },
                                                label = { Text(label) }
                                            )
                                        }
                                    }

                                    val parsedPreview = valueText.replace(",", ".").toDoubleOrNull()
                                    if (parsedPreview != null) {
                                        val targetLabel = LocalDayHelper.formatDecimalCompact(target)
                                        val (statusText, statusColor) = when {
                                            isBad && parsedPreview <= target ->
                                                "Hedef içinde (≤ $targetLabel $unit)" to MaterialTheme.colorScheme.secondary
                                            isBad ->
                                                "Limit aşıldı (≤ $targetLabel $unit)" to MaterialTheme.colorScheme.error
                                            parsedPreview >= target ->
                                                "Hedef tamamlandı (≥ $targetLabel $unit)" to MaterialTheme.colorScheme.primary
                                            parsedPreview > 0.0 ->
                                                "Devam ediyor (hedef: $targetLabel $unit)" to MaterialTheme.colorScheme.onSurfaceVariant
                                            else ->
                                                "Henüz başlanmadı" to MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = statusColor,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.testTag("modal_numeric_auto_status")
                                        )
                                    }
                                }
                            }

                            if (isBad && onUrgeClick != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            val parsedVal = valueText.replace(",", ".").toDoubleOrNull()
                                            val effectiveStatus = if (target != null) {
                                                parsedVal?.let { computeNumericStatus(it) }
                                            } else {
                                                selectedStatus
                                            }
                                            persistNow(effectiveStatus, parsedVal, noteText)
                                            onUrgeClick()
                                        }
                                        .testTag("modal_urge_btn")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SelfImprovement,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Dürtü geldi",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                text = "10 sn nefes geciktirici & dürtü kaydı aç",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Gunluk Not Alani
                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                label = { Text("Bugünkü notun (isteğe bağlı)") },
                                placeholder = { Text("Kısa bir not veya neden ekle...") },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("modal_daily_note_input")
                            )

                            // Hizli Tatil/Ara Modu ve Arsivle kisayollari (gecmis veriler korunur)
                            if (!confirmArchive) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { showPauseDialog = true },
                                        modifier = Modifier.testTag("modal_quick_pause_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BeachAccess,
                                            contentDescription = null,
                                            tint = if (isPausedToday) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (isPausedToday) "Ara Modunda" else "Ara / Tatil",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isPausedToday) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    TextButton(
                                        onClick = { confirmArchive = true },
                                        modifier = Modifier.testTag("modal_quick_archive_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Archive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Arşivle",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Arşivlensin mi? Geçmişin korunur.",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(onClick = { confirmArchive = false }) {
                                                Text("Vazgeç")
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    confirmArchive = false
                                                    onArchiveHabit()
                                                },
                                                modifier = Modifier.testTag("modal_quick_archive_confirm_btn")
                                            ) {
                                                Text("Arşivle")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // --- INLINE DUZENLEME FORMU (Detay sayfasina gitmeden) ---
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = editTitle,
                                onValueChange = { editTitle = it },
                                label = { Text("Alışkanlık adı") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("modal_edit_title_input")
                            )

                            HabitIconPickerSection(
                                selectedKey = editIconKey,
                                habitTitle = editTitle,
                                habitType = item.habit.type,
                                onSelectKey = { editIconKey = it }
                            )

                            // Belirli gun programi secici (Pzt..Paz)
                            WeekdaySchedulePicker(
                                activeDaysMask = editDaysMask,
                                onMaskChanged = { editDaysMask = it }
                            )

                            // Sayisal hedef anahtari + Hedef & Birim
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Sayısal hedef",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Switch(
                                    checked = editHasTarget,
                                    onCheckedChange = { editHasTarget = it },
                                    modifier = Modifier.testTag("modal_edit_target_toggle")
                                )
                            }

                            AnimatedVisibility(visible = editHasTarget) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = editTargetValueText,
                                            onValueChange = { editTargetValueText = it },
                                            label = { Text(if (isBad) "Üst sınır" else "Hedef") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("modal_edit_target_value")
                                        )
                                        OutlinedTextField(
                                            value = editTargetUnit,
                                            onValueChange = { editTargetUnit = it },
                                            label = { Text("Birim") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("modal_edit_target_unit")
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        unitPresets.forEach { u ->
                                            FilterChip(
                                                selected = editTargetUnit == u,
                                                onClick = { editTargetUnit = u },
                                                label = { Text(u) }
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = editTwoMinOrBenefit,
                                onValueChange = { editTwoMinOrBenefit = it },
                                label = {
                                    Text(if (isBad) "Kaçınma getirisi (isteğe bağlı)" else "2 dk başlangıç (isteğe bağlı)")
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("modal_edit_two_min_input")
                            )

                            if (!isBad || editHasTarget) {
                                HabitReminderTimesSection(
                                    enabled = editReminderEnabled,
                                    selectedMinutes = editReminderTimes,
                                    activeDaysMask = editDaysMask,
                                    onEnabledChange = { editReminderEnabled = it },
                                    onTimesChange = { editReminderTimes = it },
                                    onDaysMaskChange = { editDaysMask = it },
                                    showWeekdayPicker = false
                                )
                            }

                            // Arsivleme secenegi (tek adim onayli)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!confirmArchive) {
                                    TextButton(
                                        onClick = { confirmArchive = true },
                                        modifier = Modifier.testTag("modal_edit_archive_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Archive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text("Alışkanlığı Arşivle", color = MaterialTheme.colorScheme.error)
                                    }
                                } else {
                                    TextButton(
                                        onClick = {
                                            confirmArchive = false
                                            onArchiveHabit()
                                        },
                                        modifier = Modifier.testTag("modal_edit_archive_confirm_btn")
                                    ) {
                                        Text(
                                            text = "Emin misin? Arşivle",
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    TextButton(onClick = { confirmArchive = false }) {
                                        Text("İptal")
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Sabit Alt Aksiyon Cubugu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isEditMode) {
                        TextButton(
                            onClick = {
                                isEditMode = false
                                confirmArchive = false
                            },
                            modifier = Modifier.testTag("modal_cancel_btn")
                        ) {
                            Text("Geri")
                        }
                        Button(
                            onClick = {
                                val parsedTarget = if (editHasTarget) {
                                    editTargetValueText.replace(",", ".").toDoubleOrNull()?.takeIf { it >= 0.0 }
                                } else {
                                    null
                                }
                                onSaveHabitEdit(
                                    editTitle.trim().ifBlank { item.habit.title },
                                    editIconKey,
                                    parsedTarget,
                                    if (parsedTarget != null) editTargetUnit.trim() else "",
                                    editDaysMask,
                                    editTwoMinOrBenefit.trim()
                                )
                                val canRemind = !isBad || parsedTarget != null
                                onSaveHabitReminder(
                                    canRemind && editReminderEnabled && editReminderTimes.isNotEmpty(),
                                    if (canRemind && editReminderEnabled) editReminderTimes else emptyList(),
                                    editDaysMask
                                )
                                isEditMode = false
                            },
                            enabled = editTitle.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("modal_edit_save_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Güncelle")
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.testTag("modal_autosave_indicator")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (hasAutoSavedOnce) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (hasAutoSavedOnce) "Otomatik kaydedildi" else "Değer girince otomatik kaydedilir",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (hasAutoSavedOnce) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        FilledTonalButton(
                            onClick = ::flushAndDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("modal_save_btn")
                        ) {
                            Text("Tamam")
                        }
                    }
                }
            }
        }
    }

    if (showPauseDialog) {
        PauseHabitDialog(
            habit = item.habit,
            todayEpochDay = todayEpochDay,
            onPauseDays = { days ->
                showPauseDialog = false
                onPauseHabit(days)
            },
            onResume = {
                showPauseDialog = false
                onResumeHabit()
            },
            onDismiss = { showPauseDialog = false }
        )
    }
}
