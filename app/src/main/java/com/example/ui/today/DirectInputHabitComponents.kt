package com.example.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitCheckInBurstOverlay
import com.example.ui.components.HabitLast7DaysMiniDots
import com.example.ui.components.HabitMasteryEmblem
import com.example.ui.components.HabitMasteryLadderRow
import com.example.ui.components.RecoveryRiskDot
import com.example.ui.components.habitMasteryCardSurface
import com.example.ui.components.resolveHabitMasteryPalette
import java.util.Calendar
import kotlinx.coroutines.delay

/**
 * "Ad & Girdi" duzeni icin temiz ust sutun etiketi:
 * Solda Aliskanlik, sagda Bugunku Girdi hizasini netlestirir.
 */
@Composable
fun DirectInputListHeader(
    completedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
    onOpenRoutines: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "ALIŞKANLIK ($completedCount/$totalCount)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onOpenRoutines != null) {
                Text(
                    text = "▶ Rutin",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .clickable(onClick = onOpenRoutines)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("today_quick_routine_pill")
                )
            }
        }
        Text(
            text = "BUGÜNKÜ GİRDİ",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * PROFESYONEL "AD & GIRDI" SATIRI:
 * - Solda ferah, okunakli aliskanlik adi + ince hedef/seri bilgisi (dokununca detay/not modali acilir)
 * - Sagda dogrudan satirda aninda kaydeden girdi alani:
 *   * Sayisal aliskanliklarda: [ - | dogrudan yazilabilen sayi alani | + ] (Evet/Hayir yok, otomatik kayit)
 *   * Evet/Hayir aliskanliklarinda: zarif [ ✓ Evet | ✕ Hayir ] veya [ ✓ Temiz | ✕ Hayir ] kapsulu
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DirectInputHabitRow(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    isHighlighted: Boolean,
    onOpenQuickModal: () -> Unit,
    onCompletePrimary: () -> Unit,
    onMarkNo: () -> Unit,
    onAutoSaveNumericValue: (Double) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDetail: () -> Unit = {},
    allowContinuousAnimation: Boolean = true,
    onOpenMasteryPreview: (() -> Unit)? = null,
    onOpenLevelShowcase: (() -> Unit)? = null,
    overrideAnimationsAllowed: Boolean? = null,
    externalBurstToken: Long = 0L
) {
    val isBad = item.habit.type == HabitType.BAD
    val isNumeric = item.habit.targetValue != null
    val isYesToday = item.todayStatus == HabitLogStatus.FULL ||
        item.todayStatus == HabitLogStatus.AVOIDED ||
        item.todayStatus == HabitLogStatus.TWO_MINUTE
    val isNoToday = item.todayStatus == HabitLogStatus.SKIPPED

    val todayEpochDay = remember { LocalDayHelper.todayEpochDay() }
    val mastery = item.mastery
    val masteryPalette = resolveHabitMasteryPalette(
        tier = mastery.tier,
        isBad = isBad,
        isNoToday = isNoToday,
        cardStyle = cardStyle,
        isYesToday = isYesToday
    )

    // Check-in patlama efekti: pozitif tamamlamaya gecildiginde veya Vitrin'den tetiklendiginde
    var wasYesToday by remember(item.habit.id) { mutableStateOf(isYesToday) }
    var burstToken by remember(item.habit.id) { mutableLongStateOf(0L) }
    LaunchedEffect(isYesToday) {
        if (isYesToday && !wasYesToday) {
            burstToken += 1L
        }
        wasYesToday = isYesToday
    }
    LaunchedEffect(externalBurstToken) {
        if (externalBurstToken > 0L) {
            burstToken += 1L
        }
    }

    // Asama 1: Hatirlatma/ipucu saati (Insa ve sayili Azaltma icin kucuk 12sp saat)
    val nowMinuteOfDay = remember(item.todayStatus) {
        val cal = Calendar.getInstance()
        cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }
    val cueMinutes = item.effectiveReminderMinutes
    val nextOrOverdueCueMinute = remember(cueMinutes, nowMinuteOfDay) {
        if (cueMinutes.isEmpty()) null
        else cueMinutes.firstOrNull { it >= nowMinuteOfDay } ?: cueMinutes.last()
    }
    val isCuePastDue = nextOrOverdueCueMinute != null &&
        !isYesToday &&
        !isNoToday &&
        cueMinutes.any { it <= nowMinuteOfDay }

    // Tek satir ek bilgi: seri + son 28 gun % (+ dar ekranda tasma olursa yalnizca seri)
    val streakDays = item.activeStreakDays.coerceAtLeast(mastery.activeStreakDays)
    val streakOnlyLabel = remember(streakDays, mastery.accumulatedDaysRounded) {
        if (streakDays > 0) "\uD83D\uDD25 $streakDays gün" else "${mastery.accumulatedDaysRounded} gün"
    }
    val fullStatsLabel = remember(streakOnlyLabel, mastery.recent28RatePercent, item.habit, isBad, todayEpochDay) {
        val parts = mutableListOf(streakOnlyLabel)
        if (mastery.recent28RatePercent > 0) {
            parts += "%${mastery.recent28RatePercent}"
        }
        if (item.habit.targetValue != null) {
            val targetStr = LocalDayHelper.formatDecimalCompact(item.habit.targetValue)
            val prefix = if (isBad) "≤" else ""
            parts += "$prefix$targetStr ${item.habit.targetUnit}".trim()
        } else if (item.habit.isPausedOnEpochDay(todayEpochDay)) {
            parts += "Ara"
        }
        parts.joinToString(" · ")
    }
    var useCompactStats by remember(fullStatsLabel) { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("direct_input_habit_${item.habit.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (cardStyle == CardDesignStyle.SOFT_ELEVATED) 1.5.dp else 0.dp
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .habitMasteryCardSurface(
                    palette = masteryPalette,
                    tier = mastery.tier,
                    cornerRadius = 16.dp,
                    isHighlighted = isHighlighted,
                    allowContinuousAnimation = allowContinuousAnimation,
                    overrideAnimationsAllowed = overrideAnimationsAllowed
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Sol bolge: 40dp seviye amblemi + aliskanlik adi + 5 segmentli basamak + tek satir ek bilgi
                val haptic = LocalHapticFeedback.current
                HabitMasteryEmblem(
                    mastery = mastery,
                    palette = masteryPalette,
                    isCompletedToday = isYesToday,
                    visualSize = 40.dp,
                    allowContinuousAnimation = allowContinuousAnimation,
                    overrideAnimationsAllowed = overrideAnimationsAllowed,
                    onClick = onOpenMasteryPreview,
                    onLongClick = onOpenLevelShowcase?.let { openShowcase ->
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            openShowcase()
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .combinedClickable(
                            onClick = onOpenQuickModal,
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenDetail()
                            }
                        )
                        .padding(vertical = 2.dp)
                        .testTag("direct_habit_info_${item.habit.id}"),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = item.habit.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = masteryPalette.titleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.isInRecoveryMode && !isYesToday) {
                            RecoveryRiskDot(habitTitle = item.habit.title)
                        }
                        if (nextOrOverdueCueMinute != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.testTag("habit_cue_time_${item.habit.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = "Hatırlatma saati",
                                    tint = if (isCuePastDue) MaterialTheme.colorScheme.primary else masteryPalette.subtitleColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = LocalDayHelper.formatMinuteOfDay(nextOrOverdueCueMinute),
                                    fontSize = 12.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = if (isCuePastDue) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCuePastDue) MaterialTheme.colorScheme.primary else masteryPalette.subtitleColor,
                                    maxLines = 1
                                )
                            }
                        }
                        if (item.todayNote.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Bugün not var",
                                tint = masteryPalette.badgeFg,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // 5 segmentli ustalik basamagi + kisa sonraki seviye etiketi
                    HabitMasteryLadderRow(
                        mastery = mastery,
                        palette = masteryPalette
                    )

                    // Tek satir ek bilgi: seri + son 28 gun % + son 7 gun mini nokta seridi (tasarsa yalnizca seri)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (useCompactStats) streakOnlyLabel else fullStatsLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = masteryPalette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { result ->
                                if (!useCompactStats && result.hasVisualOverflow) {
                                    useCompactStats = true
                                }
                            },
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!useCompactStats && item.chainCells.isNotEmpty()) {
                            HabitLast7DaysMiniDots(
                                chainCells = item.chainCells,
                                accentColor = masteryPalette.accentBarColor,
                                emptyStrokeColor = masteryPalette.subtitleColor.copy(alpha = 0.45f)
                            )
                        }
                    }
                }

                // Sag bolge: dogrudan aninda girdi alani
                if (isNumeric) {
                    DirectInlineNumericField(
                        habitId = item.habit.id,
                        measuredValue = item.todayMeasuredValue,
                        targetValue = item.habit.targetValue,
                        targetUnit = item.habit.targetUnit,
                        isBad = isBad,
                        onAutoSave = onAutoSaveNumericValue
                    )
                } else {
                    DirectInlineBinaryToggle(
                        habitId = item.habit.id,
                        isBad = isBad,
                        isYes = isYesToday,
                        isNo = isNoToday,
                        onYes = onCompletePrimary,
                        onNo = onMarkNo
                    )
                }
            }

            HabitCheckInBurstOverlay(
                triggerToken = burstToken,
                tier = mastery.tier,
                overrideAnimationsAllowed = overrideAnimationsAllowed,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

/**
 * Sayisal aliskanliklar icin satir ici birlesik [ - | deger alani | + ] girdi kapsulu.
 * Kullanici sayi yazdiginda veya -/+ bastiginda Kaydet butonuna gerek olmadan otomatik kaydeder.
 */
@Composable
private fun DirectInlineNumericField(
    habitId: Long,
    measuredValue: Double?,
    targetValue: Double?,
    targetUnit: String,
    isBad: Boolean,
    onAutoSave: (Double) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    var isFocused by remember(habitId) { mutableStateOf(false) }
    var textValue by remember(habitId) {
        mutableStateOf(measuredValue?.let { LocalDayHelper.formatDecimalCompact(it) }.orEmpty())
    }
    var lastCommittedValue by remember(habitId) { mutableStateOf(measuredValue) }

    // Disaridan (modal veya +/- ile) guncellenince input metnini senkronize et
    LaunchedEffect(measuredValue, isFocused) {
        if (!isFocused) {
            lastCommittedValue = measuredValue
            val formatted = measuredValue?.let { LocalDayHelper.formatDecimalCompact(it) }.orEmpty()
            if (textValue != formatted) {
                textValue = formatted
            }
        }
    }

    fun commitValue(rawText: String) {
        val parsed = rawText.replace(",", ".").trim().toDoubleOrNull() ?: return
        val clamped = parsed.coerceAtLeast(0.0)
        if (lastCommittedValue != clamped) {
            lastCommittedValue = clamped
            onAutoSave(clamped)
        }
    }

    // Yazarken 320ms sonra otomatik kaydet
    LaunchedEffect(textValue) {
        val parsed = textValue.replace(",", ".").trim().toDoubleOrNull() ?: return@LaunchedEffect
        val clamped = parsed.coerceAtLeast(0.0)
        if (clamped == lastCommittedValue) return@LaunchedEffect
        delay(320)
        commitValue(textValue)
    }

    val numericNow = textValue.replace(",", ".").trim().toDoubleOrNull()
    val meetsTarget = when {
        numericNow == null -> false
        targetValue == null -> numericNow > 0.0
        isBad -> numericNow <= targetValue
        else -> numericNow >= targetValue
    }
    val overBadLimit = numericNow != null && isBad && targetValue != null && numericNow > targetValue

    val capsuleBorder by animateColorAsState(
        targetValue = when {
            isFocused -> MaterialTheme.colorScheme.primary
            overBadLimit -> MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
            meetsTarget && isBad -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
            meetsTarget -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "direct_num_border"
    )
    val centerBg by animateColorAsState(
        targetValue = when {
            isFocused -> MaterialTheme.colorScheme.surface
            overBadLimit -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            meetsTarget && isBad -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            meetsTarget -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
        },
        label = "direct_num_bg"
    )
    val valueTextColor = when {
        overBadLimit -> MaterialTheme.colorScheme.error
        meetsTarget && isBad -> MaterialTheme.colorScheme.secondary
        meetsTarget -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .height(44.dp)
            .width(142.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
            .border(
                width = if (isFocused) 1.6.dp else 1.dp,
                color = capsuleBorder,
                shape = RoundedCornerShape(12.dp)
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Azalt (-)
        Box(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val base = textValue.replace(",", ".").trim().toDoubleOrNull() ?: (measuredValue ?: 0.0)
                    val next = (base - 1.0).coerceAtLeast(0.0)
                    textValue = LocalDayHelper.formatDecimalCompact(next)
                    lastCommittedValue = next
                    onAutoSave(next)
                }
                .testTag("direct_num_minus_$habitId"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "1 azalt",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }

        // Orta dogrudan yazilabilir deger kutusu
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(centerBg)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                BasicTextField(
                    value = textValue,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(7)
                        textValue = filtered
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = valueTextColor,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            commitValue(textValue)
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { state ->
                            val wasFocused = isFocused
                            isFocused = state.isFocused
                            if (wasFocused && !state.isFocused) {
                                commitValue(textValue)
                            }
                        }
                        .testTag("direct_num_input_$habitId"),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (textValue.isEmpty()) {
                                Text(
                                    text = targetUnit.ifBlank { "Gir" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                )
                if (textValue.isNotEmpty() && targetUnit.isNotBlank()) {
                    Text(
                        text = targetUnit,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Artir (+)
        Box(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val base = textValue.replace(",", ".").trim().toDoubleOrNull() ?: (measuredValue ?: 0.0)
                    val next = base + 1.0
                    textValue = LocalDayHelper.formatDecimalCompact(next)
                    lastCommittedValue = next
                    onAutoSave(next)
                }
                .testTag("direct_num_plus_$habitId"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "1 artır",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Sayisal olmayan aliskanliklar icin satir ici zarif 2'li segmente secim kapsulu:
 * [ ✓ Evet | ✕ Hayır ] veya kotu aliskanlikta [ ✓ Temiz | ✕ Hayır ].
 */
@Composable
private fun DirectInlineBinaryToggle(
    habitId: Long,
    isBad: Boolean,
    isYes: Boolean,
    isNo: Boolean,
    onYes: () -> Unit,
    onNo: () -> Unit
) {
    val yesScale by animateFloatAsState(
        targetValue = if (isYes) 1.04f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "direct_yes_scale"
    )
    val yesBg by animateColorAsState(
        targetValue = when {
            isYes && isBad -> MaterialTheme.colorScheme.secondary
            isYes -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(durationMillis = 300),
        label = "direct_yes_bg"
    )
    val yesFg by animateColorAsState(
        targetValue = when {
            isYes && isBad -> MaterialTheme.colorScheme.onSecondary
            isYes -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 300),
        label = "direct_yes_fg"
    )
    val noBg by animateColorAsState(
        targetValue = if (isNo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(durationMillis = 300),
        label = "direct_no_bg"
    )
    val noFg by animateColorAsState(
        targetValue = if (isNo) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 300),
        label = "direct_no_fg"
    )

    Row(
        modifier = Modifier
            .height(44.dp)
            .width(142.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .scale(yesScale)
                .clip(RoundedCornerShape(9.dp))
                .background(yesBg)
                .clickable(onClick = onYes)
                .testTag("direct_yes_$habitId"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = if (isBad) "Korundu" else "Evet",
                    tint = yesFg,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (isBad) "Temiz" else "Evet",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isYes) FontWeight.Bold else FontWeight.Medium,
                    color = yesFg,
                    maxLines = 1
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(9.dp))
                .background(noBg)
                .clickable(onClick = onNo)
                .testTag("direct_no_$habitId"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Hayır",
                    tint = noFg,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Hayır",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isNo) FontWeight.Bold else FontWeight.Medium,
                    color = noFg,
                    maxLines = 1
                )
            }
        }
    }
}
