package com.example.ui.today

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.HabitVisualStyle
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.HabitMasteryTier
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitCheckInBurstOverlay
import com.example.ui.components.HabitLast7DaysMiniDots
import com.example.ui.components.HabitMasteryEmblem
import com.example.ui.components.HabitMasteryLadderRow
import com.example.ui.components.HabitTierScene
import com.example.ui.components.MotionAndColorUtils
import com.example.ui.components.RecoveryRiskDot
import com.example.ui.components.habitMasteryCardSurface
import com.example.ui.components.nextTierDativeLabel
import com.example.ui.components.rememberAnimationsAllowed
import com.example.ui.components.resolveHabitMasteryPalette
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private val CheckPopEase = CubicBezierEasing(0.3f, 1.6f, 0.5f, 1f)
private val TurkishLocale = Locale.forLanguageTag("tr-TR")

/**
 * Liste ust basligi.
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
            text = "BUGÜNKÜ İŞARET",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Ortak aliskanlik seviye karti (5 tarzda ayni iskelet):
 * Soldan saga: Amblem (60dp) | Metin sutunu (6dp aralik) | Yuvarlak isaret dugmesi (48dp).
 * Arka planda 170x132 dp sahne gorseli, dis cercevede seviyeyle guclenen sweep-gradient isik cercevesi.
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
    visualStyle: HabitVisualStyle = HabitVisualStyle.TREE,
    onOpenDetail: () -> Unit = {},
    allowContinuousAnimation: Boolean = true,
    onOpenMasteryPreview: (() -> Unit)? = null,
    onOpenLevelShowcase: (() -> Unit)? = null,
    overrideAnimationsAllowed: Boolean? = null,
    externalBurstToken: Long = 0L
) {
    val isBad = item.habit.type == HabitType.BAD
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

    val systemAnimAllowed = rememberAnimationsAllowed(overrideAllowed = overrideAnimationsAllowed)
    val runSceneMotion = systemAnimAllowed && allowContinuousAnimation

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

    val streakDays = item.activeStreakDays.coerceAtLeast(mastery.activeStreakDays)
    val nextGoalText = remember(item.habit, item.todayMeasuredValue, mastery, todayEpochDay) {
        val next = mastery.nextTier
        if (item.habit.targetValue != null) {
            val todayVal = LocalDayHelper.formatDecimalCompact(item.todayMeasuredValue ?: 0.0)
            val targetVal = LocalDayHelper.formatDecimalCompact(item.habit.targetValue)
            val unitSuffix = item.habit.targetUnit.trim().let { if (it.isNotEmpty()) " $it" else "" }
            val nextPart = if (next != null) {
                val rem = mastery.daysToNextTier.coerceAtLeast(1)
                "${nextTierDativeLabel(next)} $rem gün"
            } else {
                "Kimlik zirvesi"
            }
            "Bugün $todayVal/$targetVal$unitSuffix · $nextPart"
        } else if (next == null) {
            "Zirve · artık kimliğinin parçası"
        } else {
            val rem = mastery.daysToNextTier.coerceAtLeast(1)
            if (next == HabitMasteryTier.TRUNK) {
                "${nextTierDativeLabel(next)} $rem gün · %70 gerekli"
            } else {
                "${nextTierDativeLabel(next)} $rem gün"
            }
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val primaryRole = if (isBad) colorScheme.secondary else colorScheme.primary
    val tertiaryRole = colorScheme.tertiary

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("direct_input_habit_${item.habit.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .habitMasteryCardSurface(
                    palette = masteryPalette,
                    tier = mastery.tier,
                    cornerRadius = 22.dp,
                    isHighlighted = isHighlighted,
                    allowContinuousAnimation = allowContinuousAnimation,
                    overrideAnimationsAllowed = overrideAnimationsAllowed
                )
        ) {
            // 170x132 dp arka plan sahne gorseli: left = 186dp (dar ekranda orantili)
            val innerBorderInset = if (mastery.tier.level >= 4) 2.dp else 1.5.dp
            val sceneOffsetX = (maxWidth * (186f / 358f)).coerceAtLeast(0.dp)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(innerBorderInset)
                    .clip(RoundedCornerShape(20.5.dp))
            ) {
                HabitTierScene(
                    style = visualStyle,
                    tier = mastery.tier,
                    primaryColor = primaryRole,
                    tertiaryColor = tertiaryRole,
                    animationsEnabled = runSceneMotion,
                    modifier = Modifier.offset(x = sceneOffsetX, y = 0.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 14.dp, top = 16.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val haptic = LocalHapticFeedback.current

                // 1) 60 dp amblem + 3 dp halka + 42 dp ic daire + 24 dp ozel simge
                HabitMasteryEmblem(
                    mastery = mastery,
                    palette = masteryPalette,
                    isCompletedToday = isYesToday,
                    visualStyle = visualStyle,
                    visualSize = 60.dp,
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

                // 2) Metin sutunu (6 dp dikey aralik)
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
                        .testTag("direct_habit_info_${item.habit.id}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. "SV.n · SEVİYE" cipi + varsa uyari/saat/not gostergeleri
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val chipBgBrush = remember(masteryPalette.badgeBg, masteryPalette.badgeEndBg) {
                            Brush.horizontalGradient(
                                listOf(masteryPalette.badgeBg, masteryPalette.badgeEndBg)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(chipBgBrush)
                                .combinedClickable(
                                    onClickLabel = "Kademe önizlemesini aç",
                                    onLongClickLabel = "Seviye Vitrini ekranını aç",
                                    onClick = { onOpenMasteryPreview?.invoke() ?: onOpenQuickModal() },
                                    onLongClick = onOpenLevelShowcase
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("habit_mastery_badge_${mastery.tier.level}")
                        ) {
                            Text(
                                text = "Sv.${mastery.tier.level} · ${mastery.tier.title}".uppercase(TurkishLocale),
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = masteryPalette.badgeFg,
                                maxLines = 1
                            )
                        }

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
                                    tint = if (isCuePastDue) primaryRole else masteryPalette.subtitleColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = LocalDayHelper.formatMinuteOfDay(nextOrOverdueCueMinute),
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = if (isCuePastDue) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCuePastDue) primaryRole else masteryPalette.subtitleColor,
                                    maxLines = 1
                                )
                            }
                        }
                        if (item.todayNote.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Bugün not var",
                                tint = masteryPalette.subtitleColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // 2. Aliskanlik adi: 16 sp, yari kalin, tek satir
                    Text(
                        text = item.habit.title,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = masteryPalette.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // 3. 5 segmentli seviye merdiveni
                    HabitMasteryLadderRow(
                        mastery = mastery,
                        palette = masteryPalette
                    )

                    // 4. Veri satiri: alev + "N gün", "%oran · 28g", son 7 gun noktalari
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            FlameVectorIcon(
                                strokeColor = tertiaryRole,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$streakDays gün",
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = masteryPalette.titleColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Text(
                            text = "%${mastery.recent28RatePercent} · 28g",
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            color = masteryPalette.subtitleColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        if (item.chainCells.isNotEmpty()) {
                            HabitLast7DaysMiniDots(
                                chainCells = item.chainCells,
                                accentColor = primaryRole,
                                emptyStrokeColor = masteryPalette.subtitleColor.copy(alpha = 0.45f)
                            )
                        }
                    }

                    // 5. Hedef satiri: 11.5 sp
                    Text(
                        text = nextGoalText,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = masteryPalette.nextTargetColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 3) 48 dp yuvarlak isaret dugmesi
                HabitCheckRoundButton(
                    habitId = item.habit.id,
                    habitTitle = item.habit.title,
                    tier = mastery.tier,
                    isBad = isBad,
                    isDone = isYesToday,
                    isSkipped = isNoToday,
                    primaryColor = primaryRole,
                    tertiaryColor = tertiaryRole,
                    animationsAllowed = systemAnimAllowed,
                    onClick = onCompletePrimary
                )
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

@Composable
private fun FlameVectorIcon(
    strokeColor: Color,
    modifier: Modifier = Modifier
) {
    val flamePath = remember {
        PathParser().parsePathString(
            "M12 22 C 7 22, 5 18.5, 5 15.5 C 5 11, 9 9, 9 4 C 12 6, 13 8.5, 12.5 11 C 14 10, 15 8.5, 15 7 C 18 9.5, 19 12.5, 19 15.5 C 19 18.5, 17 22, 12 22 Z"
        ).toPath()
    }
    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val sx = (size.width / 24f).coerceAtLeast(0f)
        val sy = (size.height / 24f).coerceAtLeast(0f)
        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            drawPath(
                path = flamePath,
                color = strokeColor,
                style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
private fun HabitCheckRoundButton(
    habitId: Long,
    habitTitle: String,
    tier: HabitMasteryTier,
    isBad: Boolean,
    isDone: Boolean,
    isSkipped: Boolean,
    primaryColor: Color,
    tertiaryColor: Color,
    animationsAllowed: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val doneCheckColor = remember(primaryColor, colorScheme) {
        MotionAndColorUtils.ensureReadableForeground(
            preferred = Color.White,
            background = primaryColor,
            colorScheme = colorScheme,
            minRatio = 4.5f
        )
    }

    val outlineStrokeColor = if (isSkipped) {
        colorScheme.error.copy(alpha = 0.7f)
    } else {
        colorScheme.outline.copy(alpha = 0.85f)
    }

    // 0.5s pop scale (0.7 -> 1.0) & 0.45s checkmark path draw when checked
    val popScale = remember(habitId) { Animatable(1f) }
    val checkTrim = remember(habitId) { Animatable(if (isDone) 1f else 0f) }
    var previousDone by remember(habitId) { mutableStateOf(isDone) }

    LaunchedEffect(isDone) {
        if (isDone && !previousDone) {
            if (animationsAllowed) {
                popScale.snapTo(0.7f)
                checkTrim.snapTo(0f)
                coroutineScope {
                    launch {
                        popScale.animateTo(1f, animationSpec = tween(durationMillis = 500, easing = CheckPopEase))
                    }
                    launch {
                        checkTrim.animateTo(1f, animationSpec = tween(durationMillis = 450, easing = LinearEasing))
                    }
                }
            } else {
                popScale.snapTo(1f)
                checkTrim.snapTo(1f)
            }
        } else if (isDone) {
            popScale.snapTo(1f)
            checkTrim.snapTo(1f)
        } else {
            popScale.snapTo(1f)
            checkTrim.snapTo(0f)
        }
        previousDone = isDone
    }

    val buttonShadowElevation = if (isDone && tier.level >= 3) 8.dp else 0.dp
    val actionDesc = if (isDone) {
        "$habitTitle işaretini kaldır"
    } else if (isBad) {
        "$habitTitle korundu olarak işaretle"
    } else {
        "$habitTitle yapıldı olarak işaretle"
    }

    val checkPath = remember {
        Path().apply {
            moveTo(5f, 12.5f)
            lineTo(10f, 17f)
            lineTo(19f, 7.5f)
        }
    }
    val fillAlpha by animateFloatAsState(
        targetValue = if (isDone) 1f else 0f,
        animationSpec = tween(durationMillis = if (animationsAllowed) 220 else 0),
        label = "check_btn_fill"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .then(
                if (buttonShadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = buttonShadowElevation,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = primaryColor.copy(alpha = 0.6f),
                        spotColor = primaryColor.copy(alpha = 0.6f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = actionDesc,
                onClick = onClick
            )
            .semantics { contentDescription = actionDesc }
            .testTag("direct_yes_$habitId")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas
            val radius = (size.minDimension / 2f).coerceAtLeast(1f)
            val borderPx = 2.dp.toPx()

            if (fillAlpha > 0f) {
                if (tier == HabitMasteryTier.IDENTITY) {
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(primaryColor.copy(alpha = fillAlpha), tertiaryColor.copy(alpha = fillAlpha)),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        ),
                        radius = radius
                    )
                } else {
                    drawCircle(color = primaryColor.copy(alpha = fillAlpha), radius = radius)
                }
            }
            if (fillAlpha < 1f) {
                drawCircle(
                    color = outlineStrokeColor.copy(alpha = outlineStrokeColor.alpha * (1f - fillAlpha)),
                    radius = (radius - borderPx * 0.5f).coerceAtLeast(1f),
                    style = Stroke(width = borderPx)
                )
            }
        }

        if (isDone) {
            Canvas(
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        val s = popScale.value
                        scaleX = s
                        scaleY = s
                    }
            ) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val sx = (size.width / 24f).coerceAtLeast(0f)
                val sy = (size.height / 24f).coerceAtLeast(0f)
                val measure = PathMeasure()
                measure.setPath(checkPath, false)
                val trimmed = Path()
                measure.getSegment(0f, measure.length * checkTrim.value.coerceIn(0f, 1f), trimmed, true)
                scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                    drawPath(
                        path = trimmed,
                        color = doneCheckColor,
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}
