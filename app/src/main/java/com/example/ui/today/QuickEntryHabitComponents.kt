package com.example.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.ChainCellState
import com.example.domain.model.ChainDayCell
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitIconBadge
import com.example.ui.components.HabitMasteryBadge
import com.example.ui.components.resolveHabitMasteryPalette

/**
 * BASIT SIRALI LISTE SATIRI:
 * - Alt alta sakin ve temiz siralama
 * - Solda ikon, baslik ve son 6 gunun mini izi; sagda belirgin ve daha buyuk BUGUN durum kutusu
 * - Uzerine dokunuldugunda Evet/Hayir, deger ve not girilebilen kucuk modali acar
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickEntryHabitRow(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    isHighlighted: Boolean,
    onOpenQuickModal: () -> Unit,
    modifier: Modifier = Modifier,
    onCompletePrimary: () -> Unit = onOpenQuickModal,
    onOpenDetail: () -> Unit = onOpenQuickModal
) {
    val isBad = item.habit.type == HabitType.BAD
    val isYesToday = item.todayStatus == HabitLogStatus.FULL ||
        item.todayStatus == HabitLogStatus.AVOIDED ||
        item.todayStatus == HabitLogStatus.TWO_MINUTE
    val isNoToday = item.todayStatus == HabitLogStatus.SKIPPED

    val mastery = item.mastery
    val palette = resolveHabitMasteryPalette(
        tier = mastery.tier,
        isBad = isBad,
        isNoToday = isNoToday,
        cardStyle = cardStyle,
        isYesToday = isYesToday
    )

    val border = if (isHighlighted) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(palette.borderWidthDp.dp, palette.borderColor)
    }

    val todayBg by animateColorAsState(
        targetValue = when {
            isYesToday && isBad -> MaterialTheme.colorScheme.secondary
            isYesToday -> MaterialTheme.colorScheme.primary
            isNoToday -> MaterialTheme.colorScheme.error
            palette.isDarkSurface -> MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "simple_today_bg"
    )
    val todayFg by animateColorAsState(
        targetValue = when {
            isYesToday && isBad -> MaterialTheme.colorScheme.onSecondary
            isYesToday -> MaterialTheme.colorScheme.onPrimary
            isNoToday -> MaterialTheme.colorScheme.onError
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "simple_today_fg"
    )
    val todayBorder by animateColorAsState(
        targetValue = when {
            isYesToday && isBad -> MaterialTheme.colorScheme.secondary
            isYesToday -> MaterialTheme.colorScheme.primary
            isNoToday -> MaterialTheme.colorScheme.error
            palette.isDarkSurface -> MaterialTheme.colorScheme.surface
            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        },
        label = "simple_today_border"
    )

    val isNumericHabit = item.habit.targetValue != null
    val todayStatusLabel = when {
        item.todayMeasuredValue != null -> {
            val v = LocalDayHelper.formatDecimalCompact(item.todayMeasuredValue)
            if (item.habit.targetUnit.isNotBlank()) "$v ${item.habit.targetUnit}" else v
        }
        isNumericHabit -> "Değer gir"
        item.todayStatus == HabitLogStatus.TWO_MINUTE -> "2 dk"
        isYesToday && isBad -> "Korundu"
        isYesToday -> "Evet"
        isNoToday -> "Hayır"
        else -> "Seç"
    }

    val past6 = remember(item.chainCells) { item.chainCells.filter { !it.isToday }.takeLast(6) }

    val haptic = LocalHapticFeedback.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(
                onClick = onOpenQuickModal,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onOpenDetail()
                }
            )
            .testTag("quick_entry_habit_${item.habit.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = palette.containerColor),
        border = border,
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (cardStyle == CardDesignStyle.SOFT_ELEVATED) 1.5.dp else 0.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Seviye derinlik seridi: yeni aliskanlikta ince/acik, koklesmis aliskanlikta koyu/belirgin
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.accentBarColor)
            )

            HabitIconBadge(
                iconKey = item.habit.iconKey,
                habitTitle = item.habit.title,
                habitType = item.habit.type,
                isCompleted = isYesToday,
                size = 38.dp,
                iconSize = 19.dp
            )

            // Orta bolge: Baslik + Seviye rozeti + son 6 gunun mini izi
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = item.habit.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.todayNote.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = "Bugün not var",
                            tint = palette.badgeFg,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HabitMasteryBadge(
                        mastery = mastery,
                        badgeBg = palette.badgeBg,
                        badgeFg = palette.badgeFg,
                        showMeter = false
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        past6.forEach { cell ->
                            val dotColor = when (cell.state) {
                                ChainCellState.COMPLETED_FULL ->
                                    if (palette.isDarkSurface) palette.titleColor.copy(alpha = 0.90f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                ChainCellState.COMPLETED_TWO_MIN ->
                                    if (palette.isDarkSurface) palette.titleColor.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                ChainCellState.AVOIDED ->
                                    if (palette.isDarkSurface) palette.titleColor.copy(alpha = 0.90f)
                                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
                                ChainCellState.SKIPPED -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                                ChainCellState.RECOVERY_PROTECTED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.60f)
                                ChainCellState.EMPTY ->
                                    if (palette.isDarkSurface) palette.titleColor.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(2.5.dp))
                                    .background(dotColor)
                            )
                        }
                    }

                    val subtleMeta = buildList {
                        if (item.habit.isWeekdaysOnly) add("Hafta içi")
                        when {
                            item.habit.targetValue != null -> {
                                val t = LocalDayHelper.formatDecimalCompact(item.habit.targetValue)
                                val u = item.habit.targetUnit
                                add("${if (isBad) "≤" else ""}$t $u".trim())
                            }
                            isBad && item.totalAvoidanceDays > 0 -> add("${item.totalAvoidanceDays}g")
                            !isBad && item.activeStreakDays > 0 -> add("${item.activeStreakDays}g")
                        }
                    }.joinToString(" · ")
                    if (subtleMeta.isNotBlank()) {
                        Text(
                            text = subtleMeta,
                            fontSize = 10.sp,
                            color = palette.subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Sag bolge: Diger gunlerden belirgin bicimde daha buyuk, profesyonel BUGUN kutusu
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = todayBg,
                border = BorderStroke(1.4.dp, todayBorder),
                modifier = Modifier
                    .widthIn(min = 78.dp, max = 104.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (isNumericHabit) onOpenQuickModal() else onCompletePrimary()
                    }
                    .testTag("quick_today_box_${item.habit.id}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "BUGÜN",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = todayFg.copy(alpha = if (isYesToday || isNoToday) 0.85f else 0.65f),
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isYesToday) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = todayFg,
                                modifier = Modifier.size(13.dp)
                            )
                        } else if (isNoToday) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = todayFg,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = todayStatusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = todayFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * PROFESYONEL SIRALAMA SATIRI:
 * - On yuzde surukle-birak (DragHandle) ve tek dokunusla Yukari / Asagi ok tuslariyla aliskanlik yerlerini degistirir
 */
@Composable
fun ReorderableHabitRow(
    index: Int,
    totalCount: Int,
    item: HabitDashboardItem,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rowSwapThresholdPx = remember(density) { with(density) { 58.dp.toPx() } }

    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val latestIndex by rememberUpdatedState(index)
    val latestTotal by rememberUpdatedState(totalCount)
    val latestMoveUp by rememberUpdatedState(onMoveUp)
    val latestMoveDown by rememberUpdatedState(onMoveDown)

    val canMoveUp = index > 0
    val canMoveDown = index < totalCount - 1

    Card(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 2f else 0f)
            .graphicsLayer {
                translationY = dragOffsetY
                val scale = if (isDragging) 1.02f else 1f
                scaleX = scale
                scaleY = scale
            }
            .testTag("reorder_habit_${item.habit.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
        ),
        border = BorderStroke(
            width = if (isDragging) 1.6.dp else 1.dp,
            color = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDragging) 6.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Surukleme tutamaci + sira numarasi
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .pointerInput(item.habit.id) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                isDragging = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDragEnd = {
                                isDragging = false
                                dragOffsetY = 0f
                            },
                            onDragCancel = {
                                isDragging = false
                                dragOffsetY = 0f
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetY += dragAmount
                                if (dragOffsetY < -rowSwapThresholdPx && latestIndex > 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestMoveUp()
                                    dragOffsetY += rowSwapThresholdPx
                                } else if (dragOffsetY > rowSwapThresholdPx && latestIndex < latestTotal - 1) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestMoveDown()
                                    dragOffsetY -= rowSwapThresholdPx
                                }
                            }
                        )
                    }
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("reorder_drag_handle_${item.habit.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "Sürükleyerek sırayı değiştir",
                    tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HabitIconBadge(
                iconKey = item.habit.iconKey,
                habitTitle = item.habit.title,
                habitType = item.habit.type,
                isCompleted = item.todayStatus != null && item.todayStatus != HabitLogStatus.SKIPPED,
                size = 34.dp,
                iconSize = 18.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.habit.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                item.identity?.let { identity ->
                    Text(
                        text = identity.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Tek dokunusla Yukari / Asagi yer degistirme butonlari
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (canMoveUp) MaterialTheme.colorScheme.surfaceContainerHigh
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                        .alpha(if (canMoveUp) 1f else 0.35f)
                        .clickable(enabled = canMoveUp) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMoveUp()
                        }
                        .testTag("reorder_up_${item.habit.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Yukarı taşı",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (canMoveDown) MaterialTheme.colorScheme.surfaceContainerHigh
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                        .alpha(if (canMoveDown) 1f else 0.35f)
                        .clickable(enabled = canMoveDown) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMoveDown()
                        }
                        .testTag("reorder_down_${item.habit.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Aşağı taşı",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * 6 kucuk gecmis gun karesi + digerlerinden belirgin bicimde daha buyuk, profesyonel "BUGUN" kutusu.
 */
@Composable
fun WeekWithTodayBoxStrip(
    chainCells: List<ChainDayCell>,
    todayStatus: HabitLogStatus?,
    todayMeasuredValue: Double?,
    targetUnit: String,
    isBad: Boolean,
    modifier: Modifier = Modifier
) {
    val isYes = todayStatus == HabitLogStatus.FULL ||
        todayStatus == HabitLogStatus.AVOIDED ||
        todayStatus == HabitLogStatus.TWO_MINUTE
    val isNo = todayStatus == HabitLogStatus.SKIPPED

    val past6 = chainCells.filter { !it.isToday }.takeLast(6)

    val todayBg = when {
        isYes && isBad -> MaterialTheme.colorScheme.secondary
        isYes -> MaterialTheme.colorScheme.primary
        isNo -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val todayFg = when {
        isYes && isBad -> MaterialTheme.colorScheme.onSecondary
        isYes -> MaterialTheme.colorScheme.onPrimary
        isNo -> MaterialTheme.colorScheme.onError
        else -> MaterialTheme.colorScheme.onSurface
    }
    val todayBorder = when {
        isYes && isBad -> MaterialTheme.colorScheme.secondary
        isYes -> MaterialTheme.colorScheme.primary
        isNo -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    }

    val todayLabel = when {
        todayMeasuredValue != null -> {
            val v = LocalDayHelper.formatDecimalCompact(todayMeasuredValue)
            if (targetUnit.isNotBlank()) "$v $targetUnit" else v
        }
        isYes && todayStatus == HabitLogStatus.TWO_MINUTE -> "2 dk"
        isYes && isBad -> "Korundu"
        isYes -> "Evet"
        isNo -> "Hayır"
        else -> "BUGÜN"
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Gecmis 6 gun: kucuk, sakin kareler
        past6.forEach { cell ->
            val dotColor = when (cell.state) {
                ChainCellState.COMPLETED_FULL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.80f)
                ChainCellState.COMPLETED_TWO_MIN -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                ChainCellState.AVOIDED -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.80f)
                ChainCellState.SKIPPED -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                ChainCellState.RECOVERY_PROTECTED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.50f)
                ChainCellState.EMPTY -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(dotColor)
            )
        }

        Spacer(Modifier.width(3.dp))

        // 7. Gun: Belirgin bicimde daha buyuk, cerceveli BUGUN kutusu
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = todayBg,
            border = BorderStroke(1.3.dp, todayBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (isYes) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = todayFg,
                        modifier = Modifier.size(11.dp)
                    )
                } else if (isNo) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = todayFg,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Text(
                    text = todayLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = todayFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Net Evet / Hayir butonlari:
 * Secilen durum canli renkle vurgulanir, secilmeyen hafifce geri cekilir; o anda yapilip yapilmadigi %100 bellidir.
 */
@Composable
fun DirectYesNoButtons(
    habitId: Long,
    isBad: Boolean,
    isYes: Boolean,
    isNo: Boolean,
    onYes: () -> Unit,
    onNo: () -> Unit,
    showLabels: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hasDecision = isYes || isNo

    val yesBg by animateColorAsState(
        targetValue = when {
            isYes && isBad -> MaterialTheme.colorScheme.secondary
            isYes -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "yes_bg"
    )
    val yesFg by animateColorAsState(
        targetValue = when {
            isYes && isBad -> MaterialTheme.colorScheme.onSecondary
            isYes -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "yes_fg"
    )

    val noBg by animateColorAsState(
        targetValue = if (isNo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "no_bg"
    )
    val noFg by animateColorAsState(
        targetValue = if (isNo) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "no_fg"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // EVET (✓)
        Box(
            modifier = Modifier
                .height(40.dp)
                .then(if (showLabels) Modifier else Modifier.width(42.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(yesBg)
                .border(
                    width = if (isYes) 1.5.dp else 1.dp,
                    color = if (isYes) yesBg else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp)
                )
                .alpha(if (hasDecision && !isYes) 0.42f else 1f)
                .clickable(onClick = onYes)
                .padding(horizontal = if (showLabels) 12.dp else 0.dp)
                .testTag("quick_yes_$habitId"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Evet",
                    tint = yesFg,
                    modifier = Modifier.size(19.dp)
                )
                if (showLabels) {
                    Text(
                        text = if (isBad) "Korundu" else "Evet",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isYes) FontWeight.Bold else FontWeight.Medium,
                        color = yesFg
                    )
                }
            }
        }

        // HAYIR (✕)
        Box(
            modifier = Modifier
                .height(40.dp)
                .then(if (showLabels) Modifier else Modifier.width(42.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(noBg)
                .border(
                    width = if (isNo) 1.5.dp else 1.dp,
                    color = if (isNo) noBg else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp)
                )
                .alpha(if (hasDecision && !isNo) 0.42f else 1f)
                .clickable(onClick = onNo)
                .padding(horizontal = if (showLabels) 12.dp else 0.dp)
                .testTag("quick_no_$habitId"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Hayır",
                    tint = noFg,
                    modifier = Modifier.size(18.dp)
                )
                if (showLabels) {
                    Text(
                        text = "Hayır",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isNo) FontWeight.Bold else FontWeight.Medium,
                        color = noFg
                    )
                }
            }
        }
    }
}

/**
 * Sayisal aliskanliklar icin sade, Evet/Hayir olmadan dogrudan deger kontrolu:
 * - Deger girildiyse: aninda kaydeden - / + adimlayici ve dokununca hizli modal acan deger rozeti
 * - Deger henuz girilmediyse: sadece net "Deger Gir" butonu (Evet / Hayir / Korundu gosterilmez)
 */
@Composable
fun NumericHabitTodayControl(
    item: HabitDashboardItem,
    onQuickAdjustValue: (Double) -> Unit,
    onOpenNumericDialog: () -> Unit,
    showLabels: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isBad = item.habit.type == HabitType.BAD
    val hasValue = item.todayMeasuredValue != null
    val isNo = item.todayStatus == HabitLogStatus.SKIPPED
    val unit = item.habit.targetUnit.ifBlank { "adet" }

    if (hasValue) {
        val currentVal = item.todayMeasuredValue ?: 0.0
        val target = item.habit.targetValue
        val meetsTarget = when {
            target == null -> currentVal > 0.0
            isBad -> currentVal <= target
            else -> currentVal >= target
        }

        val pillBg = when {
            isNo -> MaterialTheme.colorScheme.errorContainer
            meetsTarget && isBad -> MaterialTheme.colorScheme.secondaryContainer
            meetsTarget -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val pillFg = when {
            isNo -> MaterialTheme.colorScheme.onErrorContainer
            meetsTarget && isBad -> MaterialTheme.colorScheme.onSecondaryContainer
            meetsTarget -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        }
        val pillBorder = when {
            isNo -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            meetsTarget -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else -> MaterialTheme.colorScheme.outlineVariant
        }

        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onQuickAdjustValue((currentVal - 1.0).coerceAtLeast(0.0)) }
                    .testTag("quick_num_minus_${item.habit.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "1 azalt",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = pillBg,
                border = BorderStroke(1.3.dp, pillBorder),
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenNumericDialog)
                    .testTag("quick_num_value_${item.habit.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = buildString {
                            append(LocalDayHelper.formatDecimalCompact(currentVal))
                            if (showLabels && item.habit.targetUnit.isNotBlank()) {
                                append(" ${item.habit.targetUnit}")
                            }
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = pillFg,
                        maxLines = 1
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onQuickAdjustValue(currentVal + 1.0) }
                    .testTag("quick_num_plus_${item.habit.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "1 artır",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    } else {
        // Sayisal aliskanlikta Evet / Hayir yok — sadece temiz "Deger Gir" butonu
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = modifier
                .height(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenNumericDialog)
                .testTag("quick_num_value_${item.habit.id}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Değer gir",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (showLabels) "Değer Gir ($unit)" else "Değer Gir",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickNumericInputDialog(
    item: HabitDashboardItem,
    onDismiss: () -> Unit,
    onAutoSave: (value: Double, note: String) -> Unit
) {
    val unit = item.habit.targetUnit.ifBlank { "adet" }
    val target = item.habit.targetValue
    var valueText by remember(item.habit.id) {
        mutableStateOf(
            item.todayMeasuredValue?.let { LocalDayHelper.formatDecimalCompact(it) }.orEmpty()
        )
    }
    var noteText by remember(item.habit.id) { mutableStateOf(item.todayNote) }
    var lastSavedPair by remember(item.habit.id) {
        mutableStateOf(item.todayMeasuredValue to item.todayNote.trim())
    }
    var autoSavedOnce by remember(item.habit.id) { mutableStateOf(false) }

    val quickPresets = remember { listOf(5.0, 15.0, 30.0) }

    fun persistNumericNow(value: Double, note: String) {
        val clamped = value.coerceAtLeast(0.0)
        val cleanNote = note.trim()
        val pair = clamped to cleanNote
        if (pair != lastSavedPair) {
            lastSavedPair = pair
            autoSavedOnce = true
            onAutoSave(clamped, cleanNote)
        }
    }

    fun flushAndDismiss() {
        val parsed = valueText.replace(",", ".").toDoubleOrNull()
        if (parsed != null) {
            persistNumericNow(parsed, noteText)
        }
        onDismiss()
    }

    LaunchedEffect(valueText, noteText) {
        val parsed = valueText.replace(",", ".").toDoubleOrNull() ?: return@LaunchedEffect
        if ((parsed.coerceAtLeast(0.0) to noteText.trim()) == lastSavedPair) return@LaunchedEffect
        delay(280)
        persistNumericNow(parsed, noteText)
    }

    AlertDialog(
        onDismissRequest = ::flushAndDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.habit.title, style = MaterialTheme.typography.titleLarge)
                if (target != null) {
                    val sign = if (item.habit.type == HabitType.BAD) "≤" else "≥"
                    Text(
                        text = "Günlük hedef: $sign ${LocalDayHelper.formatDecimalCompact(target)} $unit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            val current = valueText.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val next = (current - 1.0).coerceAtLeast(0.0)
                            valueText = LocalDayHelper.formatDecimalCompact(next)
                            persistNumericNow(next, noteText)
                        },
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "1 azalt")
                    }

                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { valueText = it },
                        label = { Text("Bugünkü değer ($unit)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { flushAndDismiss() }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_numeric_value_input")
                    )

                    FilledTonalIconButton(
                        onClick = {
                            val current = valueText.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val next = current + 1.0
                            valueText = LocalDayHelper.formatDecimalCompact(next)
                            persistNumericNow(next, noteText)
                        },
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "1 artır")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPresets.forEach { preset ->
                        val label = "${LocalDayHelper.formatDecimalCompact(preset)} $unit"
                        FilterChip(
                            selected = valueText.replace(",", ".").toDoubleOrNull() == preset,
                            onClick = {
                                valueText = LocalDayHelper.formatDecimalCompact(preset)
                                persistNumericNow(preset, noteText)
                            },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Günlük not (isteğe bağlı)") },
                    placeholder = { Text("Bugün nasıl geçti?") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_numeric_note_input")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (autoSavedOnce) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (autoSavedOnce) "Otomatik kaydedildi" else "Değer girince otomatik kaydedilir",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (autoSavedOnce) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = ::flushAndDismiss,
                modifier = Modifier.testTag("dialog_numeric_save_btn")
            ) {
                Text("Tamam")
            }
        }
    )
}
