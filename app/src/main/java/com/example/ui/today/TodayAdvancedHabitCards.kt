package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.ChainCellState
import com.example.domain.model.GoldilocksSuggestion
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitChainCalendar
import com.example.ui.components.HabitIconBadge
import com.example.ui.components.HabitIconCatalog
import com.example.ui.components.resolveHabitMasteryPalette

// Gelismis yerlesimlerin (kart, kompakt, bento) aliskanlik satirlari.
}
}

@Composable
internal fun cardElevation(cardStyle: CardDesignStyle) = CardDefaults.cardElevation(
    defaultElevation = if (cardStyle == CardDesignStyle.SOFT_ELEVATED) 2.dp else 0.dp
)

/**
 * GORUNUM 1: Detayli Editorial Kart (28 gunluk zincir + buyuk BUGUN kutusu, toparlanma kalkani, Goldilocks)
 */
@Composable
internal fun EditorialHabitCard(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    isHighlighted: Boolean,
    onOpenQuickModal: () -> Unit,
    onOpenDetail: () -> Unit,
    onCompletePrimary: () -> Unit,
    onMarkNo: () -> Unit,
    onQuickAdjustNumericValue: (Double) -> Unit,
    onOpenNumericDialog: () -> Unit,
    onCompleteTwoMinute: () -> Unit,
    onUrgeClick: () -> Unit,
    onApplyGoldilocks: (Int) -> Unit
) {
    val isDoneToday = item.todayStatus != null && item.todayStatus != HabitLogStatus.SKIPPED
    val isNoToday = item.todayStatus == HabitLogStatus.SKIPPED
    val isBad = item.habit.type == HabitType.BAD

    val checkBgColor by animateColorAsState(
        targetValue = when {
            isDoneToday && isBad -> MaterialTheme.colorScheme.secondary
            isDoneToday -> MaterialTheme.colorScheme.primary
            isNoToday -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "check_bg"
    )
    val checkIconColor by animateColorAsState(
        targetValue = when {
            isDoneToday && isBad -> MaterialTheme.colorScheme.onSecondary
            isDoneToday -> MaterialTheme.colorScheme.onPrimary
            isNoToday -> MaterialTheme.colorScheme.onError
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "check_icon"
    )

    val mastery = item.mastery
    val palette = resolveHabitMasteryPalette(
        tier = mastery.tier,
        isBad = isBad,
        isNoToday = isNoToday,
        cardStyle = cardStyle
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenQuickModal)
            .testTag("habit_card_${item.habit.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = palette.containerColor),
        border = if (isHighlighted) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(palette.borderWidthDp.dp, palette.borderColor),
        elevation = cardElevation(cardStyle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(checkBgColor)
                        .clickable(onClick = onCompletePrimary)
                        .testTag("habit_toggle_${item.habit.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isDoneToday -> Icons.Rounded.Check
                            isNoToday -> Icons.Rounded.Close
                            else -> HabitIconCatalog.resolveIcon(item.habit.iconKey, item.habit.title, item.habit.type)
                        },
                        contentDescription = when {
                            isDoneToday -> "Tamamlandı"
                            isNoToday -> "Yapılmadı"
                            else -> "Tamamla"
                        },
                        tint = checkIconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (item.identity != null) {
                            Text(
                                text = item.identity.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (item.habit.cueTimeMinute != null) {
                            Text(
                                text = "• ${LocalDayHelper.formatMinuteOfDay(item.habit.cueTimeMinute)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = item.habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val subline = buildString {
                        if (item.habit.targetValue != null) {
                            val t = LocalDayHelper.formatDecimalCompact(item.habit.targetValue)
                            val unit = item.habit.targetUnit
                            if (item.todayMeasuredValue != null) {
                                append("Bugün: ${LocalDayHelper.formatDecimalCompact(item.todayMeasuredValue)} / $t $unit")
                            } else {
                                append("Hedef: ${if (isBad) "≤ " else ""}$t $unit")
                            }
                        } else if (item.stack != null) {
                            append("${item.stack.anchorDescription} sonra")
                        } else if (item.habit.cueLocation.isNotBlank()) {
                            append(item.habit.cueLocation)
                        } else if (isBad && item.habit.avoidanceBenefitLabel.isNotBlank()) {
                            append("Getiri: ${item.habit.avoidanceBenefitLabel}")
                        }
                    }
                    if (subline.isNotBlank()) {
                        Text(
                            text = subline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onOpenDetail)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isBad) Icons.Rounded.Shield else Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Seri",
                            tint = if (isBad) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (isBad) "${item.totalAvoidanceDays}g" else "${item.activeStreakDays}g",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Detayları aç",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (item.todayStatus == HabitLogStatus.TWO_MINUTE && item.todayMeasuredValue == null) {
                        Text(
                            text = "2 dk ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = "Detay & Grafik",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Aliskanlik kademe ozeti: "Su an: X | Zirve: Y | Birikim: Z gun"
            Text(
                text = mastery.summaryLine,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = palette.subtitleColor,
                modifier = Modifier.padding(top = 8.dp)
            )

            // Erime, onarim veya yeniden baslama mesaji (varsa)
            val masteryNotice = mastery.primaryCoachingMessage
            if (masteryNotice != null) {
                Surface(
                    color = if (mastery.isEroding) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = masteryNotice,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (mastery.isEroding) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            AnimatedVisibility(visible = item.isInRecoveryMode) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.today_recovery_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.today_recovery_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = item.goldilocksSuggestion != GoldilocksSuggestion.NONE) {
                val isLevelUp = item.goldilocksSuggestion == GoldilocksSuggestion.LEVEL_UP_4_PERCENT
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isLevelUp) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (isLevelUp) R.string.today_goldilocks_up else R.string.today_goldilocks_down
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                val nextStage = if (isLevelUp) item.habit.currentStageIndex + 1 else 1
                                onApplyGoldilocks(nextStage)
                            }
                        ) {
                            Text(if (isLevelUp) "Artır" else "Kolaylaştır")
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HabitChainCalendar(
                cells = item.chainCells,
                showLegend = true,
                todayStatus = item.todayStatus,
                todayMeasuredValue = item.todayMeasuredValue,
                targetUnit = item.habit.targetUnit,
                isBad = isBad,
                onTodayBoxClick = {
                    if (item.habit.targetValue != null) {
                        onOpenNumericDialog()
                    } else {
                        onCompletePrimary()
                    }
                }
            )

            Spacer(Modifier.height(10.dp))
            if (item.habit.targetValue != null) {
                // Sayisal aliskanliklarda Evet/Hayir yok — dogrudan aninda kaydeden deger kontrolu + kotu aliskanlikta Durtu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isBad) {
                        OutlinedButton(
                            onClick = onUrgeClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("habit_urge_${item.habit.id}")
                        ) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Dürtü", style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        Text(
                            text = if (item.todayMeasuredValue != null) "Bugünkü kayıt:" else "Bugün:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    NumericHabitTodayControl(
                        item = item,
                        onQuickAdjustValue = onQuickAdjustNumericValue,
                        onOpenNumericDialog = onOpenNumericDialog,
                        showLabels = true
                    )
                }
            } else {
                // Evet / Hayir net secimi + 2 dk / Durtu kisayolu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isBad && !isDoneToday && !isNoToday) {
                        val twoMinText = item.habit.twoMinuteVersion.ifBlank {
                            stringResource(R.string.today_two_min_action)
                        }
                        OutlinedButton(
                            onClick = onCompleteTwoMinute,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("habit_two_min_${item.habit.id}"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "2 dk: $twoMinText",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    } else if (isBad) {
                        OutlinedButton(
                            onClick = onUrgeClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("habit_urge_${item.habit.id}"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.today_urge_action))
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }

                    DirectYesNoButtons(
                        habitId = item.habit.id,
                        isBad = isBad,
                        isYes = isDoneToday,
                        isNo = isNoToday,
                        onYes = onCompletePrimary,
                        onNo = onMarkNo,
                        showLabels = true
                    )
                }
            }
        }
    }
}

/**
 * GORUNUM 2: Kompakt Liste (Tek satirda hizli odak + direkt deger veya Evet/Hayir girisi)
 */
@Composable
internal fun CompactHabitRow(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    isHighlighted: Boolean,
    onOpenQuickModal: () -> Unit,
    onOpenDetail: () -> Unit,
    onCompletePrimary: () -> Unit,
    onMarkNo: () -> Unit,
    onQuickAdjustNumericValue: (Double) -> Unit,
    onOpenNumericDialog: () -> Unit,
    onCompleteTwoMinute: () -> Unit,
    onUrgeClick: () -> Unit
) {
    val isDoneToday = item.todayStatus != null && item.todayStatus != HabitLogStatus.SKIPPED
    val isNoToday = item.todayStatus == HabitLogStatus.SKIPPED
    val isBad = item.habit.type == HabitType.BAD
    val isNumeric = item.habit.targetValue != null

    val mastery = item.mastery
    val palette = resolveHabitMasteryPalette(
        tier = mastery.tier,
        isBad = isBad,
        isNoToday = isNoToday,
        cardStyle = cardStyle
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenQuickModal)
            .testTag("compact_habit_${item.habit.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = palette.containerColor),
        border = if (isHighlighted) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(palette.borderWidthDp.dp, palette.borderColor),
        elevation = cardElevation(cardStyle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HabitIconBadge(
                iconKey = item.habit.iconKey,
                habitTitle = item.habit.title,
                habitType = item.habit.type,
                isCompleted = isDoneToday,
                size = 36.dp,
                iconSize = 19.dp
            )
            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = item.habit.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                WeekWithTodayBoxStrip(
                    chainCells = item.chainCells,
                    todayStatus = item.todayStatus,
                    todayMeasuredValue = item.todayMeasuredValue,
                    targetUnit = item.habit.targetUnit,
                    isBad = isBad
                )
            }

            Spacer(Modifier.width(8.dp))

            if (isNumeric) {
                NumericHabitTodayControl(
                    item = item,
                    onQuickAdjustValue = onQuickAdjustNumericValue,
                    onOpenNumericDialog = onOpenNumericDialog
                )
            } else {
                DirectYesNoButtons(
                    habitId = item.habit.id,
                    isBad = isBad,
                    isYes = isDoneToday,
                    isNo = isNoToday,
                    onYes = onCompletePrimary,
                    onNo = onMarkNo
                )
            }
        }
    }
}

/**
 * GORUNUM 3: Vitrin Izgara (2 sutunlu Bento kartlari, belirgin BUGUN cubugu ve net durum rozeti)
 */
@Composable
internal fun BentoHabitTile(
    item: HabitDashboardItem,
    cardStyle: CardDesignStyle,
    onOpenQuickModal: () -> Unit,
    onCompletePrimary: () -> Unit,
    onCompleteTwoMinute: () -> Unit,
    onUrgeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDoneToday = item.todayStatus != null && item.todayStatus != HabitLogStatus.SKIPPED
    val isNoToday = item.todayStatus == HabitLogStatus.SKIPPED
    val isBad = item.habit.type == HabitType.BAD

    val mastery = item.mastery
    val palette = resolveHabitMasteryPalette(
        tier = mastery.tier,
        isBad = isBad,
        isNoToday = isNoToday,
        cardStyle = cardStyle
    )

    Card(
        modifier = modifier
            .clickable(onClick = onOpenQuickModal)
            .testTag("bento_habit_${item.habit.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = palette.containerColor),
        border = BorderStroke(palette.borderWidthDp.dp, palette.borderColor),
        elevation = cardElevation(cardStyle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDoneToday && isBad -> MaterialTheme.colorScheme.secondary
                                isDoneToday -> MaterialTheme.colorScheme.primary
                                isNoToday -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        )
                        .clickable(onClick = onCompletePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isDoneToday -> Icons.Rounded.Check
                            isNoToday -> Icons.Rounded.Close
                            else -> HabitIconCatalog.resolveIcon(item.habit.iconKey, item.habit.title, item.habit.type)
                        },
                        contentDescription = "Tamamla",
                        tint = when {
                            isDoneToday -> MaterialTheme.colorScheme.onPrimary
                            isNoToday -> MaterialTheme.colorScheme.onError
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isBad) "${item.totalAvoidanceDays}g" else "${item.activeStreakDays}g",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isBad) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isBad) "kaçınma" else "seri",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.habit.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.identity?.title ?: (if (isBad) "Kaçınma" else "Kimlik oyu"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 9 gecmis gun kucuk cubuk + 10. gun (BUGUN) daha yuksek ve genis odak kutusu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item.chainCells.takeLast(10).forEach { cell ->
                    val fill = when (cell.state) {
                        ChainCellState.COMPLETED_FULL -> MaterialTheme.colorScheme.primary
                        ChainCellState.COMPLETED_TWO_MIN -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        ChainCellState.AVOIDED -> MaterialTheme.colorScheme.secondary
                        ChainCellState.SKIPPED -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                        ChainCellState.RECOVERY_PROTECTED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                        ChainCellState.EMPTY -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    Box(
                        modifier = Modifier
                            .weight(if (cell.isToday) 2.2f else 1f)
                            .height(if (cell.isToday) 12.dp else 6.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(fill)
                    )
                }
            }

            when {
                item.todayMeasuredValue != null -> {
                    Text(
                        text = "Bugün: ${LocalDayHelper.formatDecimalCompact(item.todayMeasuredValue)} ${item.habit.targetUnit} ✓".trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                item.habit.targetValue != null -> {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenQuickModal)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Değer gir",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                isDoneToday -> {
                    Text(
                        text = if (item.todayStatus == HabitLogStatus.TWO_MINUTE) "Bugün: 2 dk ✓" else "Bugün: Evet ✓",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                isNoToday -> {
                    Text(
                        text = "Bugün: Hayır ✕",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                else -> {
                    Surface(
                        color = if (isBad) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = if (isBad) onUrgeClick else onCompleteTwoMinute)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isBad) Icons.Rounded.SelfImprovement else Icons.Rounded.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (isBad) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isBad) "Dürtü geldi" else "2 dk yap",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isBad) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}
