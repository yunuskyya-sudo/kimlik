package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.preferences.LevelEffectsMode
import com.example.data.preferences.TodayCardStyle
import com.example.ui.components.rememberAnimationsAllowed
import com.example.ui.components.contentColorOn
import com.example.ui.components.HabitColor
import com.example.ui.components.resolve
import androidx.compose.ui.graphics.compositeOver
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.preferences.HabitVisualStyle
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.HabitMasteryTier
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitTierEmblemIcon

/**
 * Sade Bugun ekrani bilesenleri.
 *
 * Ilke: listede hareket yok. Seviye yalnizca kucuk amblem, ilerleme halkasi ve renkli seviye adiyla
 * gosterilir. Tek animasyon, isaretleme anindaki kisa onay "pop"udur.
 * Puanlama motorlarina ve veri modeline dokunmaz; yalnizca mevcut HabitDashboardItem alanlarini okur.
 */

enum class CalmDayPart(val title: String) {
    MORNING("Sabah"),
    DAYTIME("Gün içi"),
    EVENING("Akşam"),
    ANYTIME("Zamansız")
}

fun calmDayPartOf(item: HabitDashboardItem): CalmDayPart {
    val minute = item.effectiveReminderMinutes.minOrNull() ?: return CalmDayPart.ANYTIME
    return when {
        minute < 12 * 60 -> CalmDayPart.MORNING
        minute < 18 * 60 -> CalmDayPart.DAYTIME
        else -> CalmDayPart.EVENING
    }
}

/** Sayisal (sayac) alisanlik mi: hedef degeri olanlar - / + ile girilir. */
fun isCalmCounter(item: HabitDashboardItem): Boolean = item.habit.targetValue != null

/**
 * Tamamlananlar bolumune tasinir mi?
 * Sinirli (azaltma) sayaclar gun boyu degisebildigi icin listede kalir.
 */
fun isCalmDone(item: HabitDashboardItem): Boolean {
    if (isCalmCounter(item) && item.habit.type == HabitType.BAD) return false
    // Sayisal/sureli insa aliskanligi hedefe ulasinca tamamlanir; kismi deger listede kalir
    if (isCalmCounter(item)) return item.todayStatus == HabitLogStatus.FULL
    return item.todayStatus == HabitLogStatus.FULL ||
        item.todayStatus == HabitLogStatus.AVOIDED ||
        item.todayStatus == HabitLogStatus.TWO_MINUTE
}

@Immutable
data class CalmHabitGroup(
    val part: CalmDayPart,
    val items: List<HabitDashboardItem>
)

/**
 * @param keepOpenIds az once isaretlenen alisanliklar: onay animasyonu gorunsun diye
 * kisa bir sure grubunda kalir, sonra Tamamlananlar'a iner.
 */
fun buildCalmGroups(
    habits: List<HabitDashboardItem>,
    keepOpenIds: Set<Long> = emptySet()
): Pair<List<CalmHabitGroup>, List<HabitDashboardItem>> {
    val open = habits.filter { !isCalmDone(it) || it.habit.id in keepOpenIds }
    val done = habits.filter { isCalmDone(it) && it.habit.id !in keepOpenIds }
    val groups = CalmDayPart.values().mapNotNull { part ->
        val inPart = open.filter { calmDayPartOf(it) == part }
            .sortedBy { it.effectiveReminderMinutes.minOrNull() ?: Int.MAX_VALUE }
        if (inPart.isEmpty()) null else CalmHabitGroup(part, inPart)
    }
    return groups to done
}

private fun counterStep(target: Double?): Double = when {
    target == null -> 1.0
    target >= 5.0 -> 1.0
    target >= 1.0 -> 0.5
    else -> 0.1
}

@Composable
internal fun tierAccent(tier: HabitMasteryTier): Color {
    val cs = MaterialTheme.colorScheme
    return when (tier.level) {
        1 -> cs.onSurfaceVariant
        5 -> cs.tertiary
        else -> cs.primary
    }
}

// ---------------------------------------------------------------------------------------------
// Ozet karti: gunun ilerlemesi + siradaki + ince evre satiri
// ---------------------------------------------------------------------------------------------

@Composable
fun CalmTodaySummaryCard(
    completedCount: Int,
    totalCount: Int,
    nextLine: String,
    stageRoman: String,
    stageTitle: String,
    stageProgress: Float,
    stageEtaText: String,
    onOpenRoadmap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val dayFraction = if (totalCount > 0) (completedCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
    val dayPercent = (dayFraction * 100).toInt()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("calm_summary_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .semantics { contentDescription = "Bugün yüzde $dayPercent tamam" },
                    contentAlignment = Alignment.Center
                ) {
                    val track = cs.outlineVariant.copy(alpha = 0.5f)
                    val accent = cs.primary
                    Canvas(modifier = Modifier.size(52.dp)) {
                        val stroke = 4.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(
                            (size.width - stroke).coerceAtLeast(0f),
                            (size.height - stroke).coerceAtLeast(0f)
                        )
                        drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                        drawArc(
                            accent, -90f, 360f * dayFraction, false, Offset(inset, inset), arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "%$dayPercent",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Bugün $completedCount/$totalCount tamam",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        maxLines = 1
                    )
                    if (nextLine.isNotBlank()) {
                        Text(
                            text = nextLine,
                            fontSize = 13.sp,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 14.dp),
                color = cs.outlineVariant.copy(alpha = 0.5f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = "Evre yol haritasını aç", onClick = onOpenRoadmap)
                    .padding(top = 10.dp)
                    .testTag("calm_stage_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(cs.primaryContainer.copy(alpha = 0.6f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = stageRoman,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onPrimaryContainer
                    )
                }
                Text(
                    text = stageTitle,
                    fontSize = 13.sp,
                    color = cs.onSurface,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(cs.outlineVariant.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(stageProgress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(cs.primary)
                    )
                }
                Text(
                    text = stageEtaText,
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Grup kutusu: Sabah / Gun ici / Aksam
// ---------------------------------------------------------------------------------------------

@Composable
fun CalmHabitGroupCard(
    group: CalmHabitGroup,
    visualStyle: HabitVisualStyle,
    onToggle: (HabitDashboardItem) -> Unit,
    onSetCounterValue: (HabitDashboardItem, Double) -> Unit,
    onOpenQuickModal: (HabitDashboardItem) -> Unit,
    onOpenDetail: (HabitDashboardItem) -> Unit,
    modifier: Modifier = Modifier,
    onOpenLevel: (HabitDashboardItem) -> Unit = {},
    levelEffects: LevelEffectsMode = LevelEffectsMode.SUBTLE,
    cardStyle: TodayCardStyle = TodayCardStyle.COMPACT,
    onTwoMinute: (HabitDashboardItem) -> Unit = onToggle,
    onSkip: (HabitDashboardItem) -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = group.part.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${group.items.size} kaldı",
                fontSize = 12.sp,
                color = cs.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
        if (cardStyle != TodayCardStyle.COMPACT) {
            Column(
                modifier = Modifier.testTag("calm_group_${group.part.name}"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                group.items.forEach { item ->
                    CalmStyledHabitCardFor(
                        item = item,
                        cardStyle = cardStyle,
                        visualStyle = visualStyle,
                        levelEffects = levelEffects,
                        onToggle = { onToggle(item) },
                        onTwoMinute = { onTwoMinute(item) },
                        onSetCounterValue = { v -> onSetCounterValue(item, v) },
                        onOpenQuickModal = { onOpenQuickModal(item) },
                        onOpenDetail = { onOpenDetail(item) },
                        onOpenLevel = { onOpenLevel(item) },
                        onSkip = { onSkip(item) }
                    )
                }
            }
            return@Column
        }
        CalmGroupSurface(modifier = Modifier.testTag("calm_group_${group.part.name}")) {
            group.items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                }
                CalmHabitRow(
                    item = item,
                    visualStyle = visualStyle,
                    levelEffects = levelEffects,
                    onToggle = { onToggle(item) },
                    onSetCounterValue = { v -> onSetCounterValue(item, v) },
                    onOpenQuickModal = { onOpenQuickModal(item) },
                    onOpenDetail = { onOpenDetail(item) },
                    onOpenLevel = { onOpenLevel(item) },
                    onSkip = { onSkip(item) }
                )
            }
        }
    }
}

/** Grup kutusu yuzeyi: sade, tek kenarlik. Gorunum onizlemesi de ayni yuzeyi kullanir. */
@Composable
fun CalmGroupSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column { content() }
    }
}

// ---------------------------------------------------------------------------------------------
// Tek satir
// ---------------------------------------------------------------------------------------------

@Composable
fun CalmHabitRow(
    item: HabitDashboardItem,
    visualStyle: HabitVisualStyle,
    onToggle: () -> Unit,
    onSetCounterValue: (Double) -> Unit,
    onOpenQuickModal: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLevel: () -> Unit = {},
    levelEffects: LevelEffectsMode = LevelEffectsMode.SUBTLE,
    onSkip: () -> Unit = {}
) {
    val mastery = item.mastery
    val isCounter = isCalmCounter(item)
    val isSkipped = item.todayStatus == HabitLogStatus.SKIPPED
    val isBad = item.habit.type == HabitType.BAD
    val streak = item.activeStreakDays.coerceAtLeast(mastery.activeStreakDays)
    val timeLabel = item.effectiveReminderMinutes.minOrNull()?.let { LocalDayHelper.formatMinuteOfDay(it) }
    val detail = buildList {
        when {
            isSkipped -> add("Bugün atlandı")
            streak > 0 -> add("$streak gün")
            else -> add("Yeniden başla")
        }
        if (isCounter && isBad) {
            add("sınır ${LocalDayHelper.formatDecimalCompact(item.habit.targetValue ?: 0.0)}")
        } else if (timeLabel != null) {
            add(timeLabel)
        }
    }.joinToString(" · ")

    CalmHabitRowContent(
        title = item.habit.title,
        tier = mastery.tier,
        levelProgress = if (mastery.nextTier == null) 1f else mastery.progressToNext,
        detail = detail,
        isCounter = isCounter,
        counterValue = item.todayMeasuredValue ?: 0.0,
        counterTarget = item.habit.targetValue ?: 0.0,
        isDone = isCalmDone(item),
        isSkipped = isSkipped,
        isBad = isBad,
        visualStyle = visualStyle,
        levelEffects = levelEffects,
        onToggle = onToggle,
        onSetCounterValue = onSetCounterValue,
        onOpenQuickModal = onOpenQuickModal,
        onOpenDetail = onOpenDetail,
        onOpenLevel = onOpenLevel,
        modifier = modifier.testTag("calm_habit_${item.habit.id}"),
        tint = HabitColor.fromKey(item.habit.colorKey).resolve(),
        onSkip = onSkip,
        unit = item.habit.targetUnit
    )
}

/**
 * Satirin yalnizca gorunumu: veri modelinden bagimsiz, ilkel degerlerle calisir.
 * Bugun listesi ve Gorunum ekranindaki canli onizleme ayni bileseni kullanir.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalmHabitRowContent(
    title: String,
    tier: HabitMasteryTier,
    levelProgress: Float,
    detail: String,
    isCounter: Boolean,
    counterValue: Double,
    counterTarget: Double,
    isDone: Boolean,
    isSkipped: Boolean,
    isBad: Boolean,
    visualStyle: HabitVisualStyle,
    levelEffects: LevelEffectsMode,
    onToggle: () -> Unit,
    onSetCounterValue: (Double) -> Unit,
    onOpenQuickModal: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenLevel: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    onSkip: () -> Unit = {},
    unit: String = ""
) {
    val cs = MaterialTheme.colorScheme
    val accent = tint ?: tierAccent(tier)
    val motionAllowed = rememberAnimationsAllowed()
    val vivid = levelEffects == LevelEffectsMode.VIVID && motionAllowed

    val subtitle = buildAnnotatedString {
        withStyle(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold)) { append(tier.title) }
        withStyle(SpanStyle(color = if (isSkipped) cs.error else cs.onSurfaceVariant)) { append(" · $detail") }
    }

    // Canli modda en ust seviyede cok hafif bir zemin tonu
    val rowBg = if (levelEffects == LevelEffectsMode.VIVID && tier.level == 5) {
        cs.tertiary.copy(alpha = 0.06f)
    } else Color.Transparent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
            .heightIn(min = 64.dp)
            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(onClickLabel = "Seviye ayrıntısını aç", onClick = onOpenLevel),
            contentAlignment = Alignment.Center
        ) {
            CalmTierEmblem(
                tier = tier,
                progress = levelProgress,
                visualStyle = visualStyle,
                vivid = vivid,
                tint = tint
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .combinedClickable(
                    onClickLabel = "Ayrıntılı giriş",
                    onLongClickLabel = "Alışkanlık detayını aç",
                    onClick = onOpenQuickModal,
                    onLongClick = onOpenDetail
                ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isCounter) {
                CalmValueProgressLine(value = counterValue, target = counterTarget, tint = tint, isBad = isBad)
            }
        }

        CalmEntryControl(
            kind = calmEntryKindOf(isCounter, unit),
            title = title,
            isBad = isBad,
            isDone = isDone,
            isSkipped = isSkipped,
            value = counterValue,
            target = counterTarget,
            unit = unit,
            tint = tint,
            tierLevel = tier.level,
            levelEffects = if (motionAllowed) levelEffects else LevelEffectsMode.OFF,
            onCheck = onToggle,
            onSkip = onSkip,
            onSetValue = onSetCounterValue
        )
    }
}

@Composable
internal fun CalmTierEmblem(
    tier: HabitMasteryTier,
    progress: Float,
    visualStyle: HabitVisualStyle,
    vivid: Boolean = false,
    tint: Color? = null
) {
    val cs = MaterialTheme.colorScheme
    val ringColor = tint ?: if (tier.level == 5) cs.tertiary else cs.primary
    val track = cs.outlineVariant.copy(alpha = 0.45f)
    // Alisanliga ozel renk: seviye arttikca zemin tonu koyulasir (Tohum %12 ... Kimlik %32)
    val innerBg = if (tint != null) {
        tint.copy(alpha = 0.10f + 0.055f * tier.level).compositeOver(cs.surfaceContainerLow)
    } else when (tier.level) {
        1 -> cs.surfaceContainerHigh
        5 -> cs.tertiaryContainer
        else -> cs.primaryContainer.copy(alpha = 0.55f)
    }
    val iconColor = tint ?: when (tier.level) {
        1 -> cs.onSurfaceVariant
        5 -> cs.onTertiaryContainer
        else -> cs.onPrimaryContainer
    }
    // Canli mod: Govde ve Kimlik'te halkada yavas donen bir isik (yalnizca amblem uzerinde, kucuk alan)
    val showSweep = vivid && tier.level >= 4
    val sweepAngle = if (showSweep) {
        val transition = rememberInfiniteTransition(label = "calm_emblem_sweep")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (tier.level == 5) 5200 else 7000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "calm_emblem_sweep_angle"
        ).value
    } else 0f
    val glowColor = ringColor.copy(alpha = if (tier.level == 5) 0.30f else 0.20f)

    Box(
        modifier = Modifier
            .size(40.dp)
            .semantics { contentDescription = "Seviye ${tier.level}: ${tier.title}" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(40.dp)) {
            val stroke = 2.5.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(
                (size.width - stroke).coerceAtLeast(0f),
                (size.height - stroke).coerceAtLeast(0f)
            )
            if (vivid && tier.level >= 4) {
                drawCircle(glowColor, radius = size.minDimension / 2f)
            }
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(
                ringColor, -90f, 360f * progress.coerceIn(0f, 1f), false, Offset(inset, inset), arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            if (showSweep) {
                drawArc(
                    Color.White.copy(alpha = 0.75f), sweepAngle - 90f, 28f, false, Offset(inset, inset), arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(innerBg),
            contentAlignment = Alignment.Center
        ) {
            HabitTierEmblemIcon(
                style = visualStyle,
                tier = tier,
                iconColor = iconColor,
                animationsEnabled = false,
                iconSize = 16.dp
            )
        }
    }
}

@Composable
internal fun CalmCheckButton(
    isDone: Boolean,
    isSkipped: Boolean,
    title: String,
    isBad: Boolean,
    tierLevel: Int,
    levelEffects: LevelEffectsMode,
    onClick: () -> Unit,
    tint: Color? = null
) {
    val cs = MaterialTheme.colorScheme
    val fill = tint ?: cs.primary
    val onFill = if (tint != null) contentColorOn(tint) else cs.onPrimary
    val label = when {
        isDone -> "$title işaretini kaldır"
        isBad -> "$title korundu olarak işaretle"
        else -> "$title yapıldı olarak işaretle"
    }
    // Kiviclim patlamasi yalnizca kullanici isaretledigi anda (ilk kompozisyonda degil)
    var burstKey by remember { mutableIntStateOf(0) }
    var lastDone by remember { mutableStateOf(isDone) }
    LaunchedEffect(isDone) {
        if (isDone && !lastDone) burstKey++
        lastDone = isDone
    }
    val sparkCount = if (levelEffects == LevelEffectsMode.VIVID) {
        when (tierLevel) { 1 -> 4; 2 -> 6; 3 -> 8; 4 -> 10; else -> 14 }
    } else 0
    val sparkColor = tint ?: if (tierLevel == 5) cs.tertiary else cs.primary

    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        if (sparkCount > 0 && burstKey > 0) {
            key(burstKey) {
                CalmSparkBurst(count = sparkCount, color = sparkColor)
            }
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (isDone) fill else Color.Transparent)
                .border(
                    width = 2.dp,
                    color = when {
                        isDone -> fill
                        tint != null && !isSkipped -> tint.copy(alpha = 0.55f)
                        isSkipped -> cs.error.copy(alpha = 0.7f)
                        else -> cs.outline.copy(alpha = 0.7f)
                    },
                    shape = CircleShape
                )
                .clickable(onClickLabel = label, onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center
        ) {
            if (levelEffects == LevelEffectsMode.OFF) {
                if (isDone) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = onFill, modifier = Modifier.size(22.dp))
                }
            } else {
                AnimatedVisibility(
                    visible = isDone,
                    enter = scaleIn(
                        initialScale = 0.6f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                    ) + fadeIn(tween(120)),
                    exit = fadeOut(tween(100))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = onFill,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/** Isaretleme aninda dugmeden disa acilan kisa kivilcimlar (0.7 sn, bir kez). */
@Composable
private fun CalmSparkBurst(count: Int, color: Color) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(700, easing = LinearOutSlowInEasing))
    }
    val p = progress.value
    if (p >= 1f) return
    Canvas(modifier = Modifier.size(96.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val startR = 22.dp.toPx()
        val travel = 22.dp.toPx()
        val alpha = (1f - p).coerceIn(0f, 1f)
        // Halka dalgasi
        drawCircle(
            color = color.copy(alpha = 0.5f * alpha),
            radius = startR + travel * 0.6f * p,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
        for (i in 0 until count) {
            val angle = (i.toFloat() / count) * 2f * PI.toFloat() + 0.35f
            val r = startR + travel * p
            val pos = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
            drawCircle(color = color.copy(alpha = alpha), radius = 2.4.dp.toPx() * (1f - 0.5f * p), center = pos)
        }
    }
}

@Composable
internal fun CalmCounter(
    value: Double,
    target: Double,
    title: String,
    onSetValue: (Double) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val step = counterStep(target)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CalmStepButton(
            add = false,
            label = "$title bir azalt",
            enabled = value > 0.0,
            onClick = { onSetValue((value - step).coerceAtLeast(0.0)) }
        )
        Row(
            modifier = Modifier.widthIn(min = 40.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = LocalDayHelper.formatDecimalCompact(value),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )
            Text(
                text = "/" + LocalDayHelper.formatDecimalCompact(target),
                fontSize = 12.sp,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 1.dp)
            )
        }
        CalmStepButton(
            add = true,
            label = "$title bir artır",
            enabled = true,
            onClick = { onSetValue(value + step) }
        )
    }
}

@Composable
private fun CalmStepButton(
    add: Boolean,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    // 36 dp gorunur daire, 44 dp dokunma alani
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .border(1.dp, cs.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (add) Icons.Rounded.Add else Icons.Rounded.Remove,
                contentDescription = null,
                tint = if (enabled) cs.onSurface else cs.onSurface.copy(alpha = 0.35f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tamamlananlar
// ---------------------------------------------------------------------------------------------

@Composable
fun CalmCompletedSection(
    items: List<HabitDashboardItem>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onUndo: (HabitDashboardItem) -> Unit,
    visualStyle: HabitVisualStyle,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                .clickable(
                    onClickLabel = if (expanded) "Tamamlananları gizle" else "Tamamlananları göster",
                    onClick = onToggleExpanded
                )
                .padding(horizontal = 14.dp)
                .testTag("calm_completed_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = cs.tertiary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Tamamlananlar (${items.size})",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = cs.onSurfaceVariant
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    items.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(start = 14.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                HabitTierEmblemIcon(
                                    style = visualStyle,
                                    tier = item.mastery.tier,
                                    iconColor = cs.onSurfaceVariant.copy(alpha = 0.7f),
                                    animationsEnabled = false,
                                    iconSize = 16.dp
                                )
                            }
                            Text(
                                text = item.habit.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            val label = "${item.habit.title} işaretini kaldır"
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(cs.primaryContainer.copy(alpha = 0.6f))
                                    .clickable(onClickLabel = label) { onUndo(item) }
                                    .semantics { contentDescription = label },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = cs.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
