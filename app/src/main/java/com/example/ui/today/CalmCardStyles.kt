package com.example.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.preferences.HabitVisualStyle
import com.example.data.preferences.LevelEffectsMode
import com.example.data.preferences.TodayCardStyle
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.HabitMasteryTier
import com.example.domain.model.ChainCellState
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitColor
import com.example.ui.components.contentColorOn
import com.example.ui.components.resolve

/**
 * Bugun ekraninin uc kart gorunumu icin ortak veri.
 * Veri modelinden bagimsizdir; Gorunum ekranindaki onizleme ornek degerlerle doldurur.
 */
@Immutable
data class CalmCardData(
    val title: String,
    val tier: HabitMasteryTier,
    val levelProgress: Float,
    val detail: String,
    val step: String,
    val streakDays: Int,
    val rate28Percent: Int,
    val nextShort: String,
    val nextLong: String,
    val timeLabel: String?,
    val isCounter: Boolean,
    val counterValue: Double,
    val counterTarget: Double,
    val isDone: Boolean,
    val isSkipped: Boolean,
    val isBad: Boolean,
    val unit: String = "",
    /** En eskiden bugune; son eleman bugundur. */
    val chain: List<ChainCellState> = emptyList(),
    /** Zincirin son gunu (gosterilen gun). */
    val dayEpoch: Long = 0L,
    /** O gun isaretlendiyse saati (orn. 07:20). */
    val doneTime: String? = null
)

/** Kayit gosterilen gunun icinde girildiyse saatini verir; sonradan girilen kayitta bos kalir. */
private fun doneTimeOf(item: HabitDashboardItem, day: Long): String? {
    val completedAt = item.allLogs.firstOrNull { it.dateEpochDay == day }?.completedAt ?: return null
    if (LocalDayHelper.todayEpochDay(completedAt) != day) return null
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = completedAt }
    return LocalDayHelper.formatMinuteOfDay(
        cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
    )
}

private fun tierDative(tier: HabitMasteryTier): String = when (tier.level) {
    2 -> "${tier.title}’e"
    3 -> "${tier.title}’e"
    4 -> "${tier.title}’ye"
    5 -> "${tier.title}’e"
    else -> tier.title
}

fun calmCardDataOf(item: HabitDashboardItem): CalmCardData {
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
    val next = mastery.nextTier
    val days = mastery.daysToNextTier.coerceAtLeast(1)
    val day = item.chainCells.lastOrNull()?.epochDay ?: LocalDayHelper.todayEpochDay()
    val isDone = isCalmDone(item)
    val step = when {
        isBad && isCounter -> "Sınır: günde en fazla ${LocalDayHelper.formatDecimalCompact(item.habit.targetValue ?: 0.0)} ${item.habit.targetUnit}".trim()
        isBad -> item.habit.avoidanceBenefitLabel.ifBlank { "Bugün de uzak dur" }
        else -> item.habit.twoMinuteVersion.takeIf { it.isNotBlank() }?.let { "2 dk: $it" } ?: "2 dakikalık adımla başla"
    }
    return CalmCardData(
        title = item.habit.title,
        tier = mastery.tier,
        levelProgress = if (next == null) 1f else mastery.progressToNext,
        detail = detail,
        step = step,
        streakDays = streak,
        rate28Percent = mastery.recent28RatePercent,
        nextShort = if (next == null) "Zirve" else "$days gün",
        nextLong = if (next == null) "En üst seviye" else "${tierDative(next)} $days gün",
        timeLabel = timeLabel,
        isCounter = isCounter,
        counterValue = item.todayMeasuredValue ?: 0.0,
        counterTarget = item.habit.targetValue ?: 0.0,
        isDone = isDone,
        isSkipped = isSkipped,
        isBad = isBad,
        unit = item.habit.targetUnit,
        chain = item.chainCells.map { it.state },
        dayEpoch = day,
        doneTime = if (isDone) doneTimeOf(item, day) else null
    )
}

/** Gorunume gore dogru karti cizer. COMPACT burada tek basina kart olarak cizilir (onizleme icin). */
@Composable
fun CalmStyledHabitCard(
    data: CalmCardData,
    cardStyle: TodayCardStyle,
    visualStyle: HabitVisualStyle,
    levelEffects: LevelEffectsMode,
    tint: Color?,
    onToggle: () -> Unit,
    onTwoMinute: () -> Unit,
    onSetCounterValue: (Double) -> Unit,
    onOpenQuickModal: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenLevel: () -> Unit,
    modifier: Modifier = Modifier,
    onSkip: () -> Unit = {}
) {
    when (cardStyle) {
        TodayCardStyle.COMPACT -> CalmGroupSurface(modifier = modifier) {
            CalmHabitRowContent(
                title = data.title, tier = data.tier, levelProgress = data.levelProgress, detail = data.detail,
                isCounter = data.isCounter, counterValue = data.counterValue, counterTarget = data.counterTarget,
                isDone = data.isDone, isSkipped = data.isSkipped, isBad = data.isBad,
                visualStyle = visualStyle, levelEffects = levelEffects,
                onToggle = onToggle, onSetCounterValue = onSetCounterValue,
                onOpenQuickModal = onOpenQuickModal, onOpenDetail = onOpenDetail, onOpenLevel = onOpenLevel,
                tint = tint, onSkip = onSkip, unit = data.unit
            )
        }
        TodayCardStyle.DETAILED -> CalmDetailedCard(
            data, visualStyle, levelEffects, tint, onToggle, onTwoMinute, onSetCounterValue,
            onOpenQuickModal, onOpenDetail, onOpenLevel, modifier
        )
        TodayCardStyle.LEVEL -> CalmLevelCard(
            data, visualStyle, levelEffects, tint, onToggle, onSetCounterValue,
            onOpenQuickModal, onOpenDetail, onOpenLevel, modifier, onSkip
        )
        TodayCardStyle.GRID, TodayCardStyle.RINGS, TodayCardStyle.FILL, TodayCardStyle.WEEK,
        TodayCardStyle.TIMELINE, TodayCardStyle.FOCUS -> error("$cardStyle toplu görünümdür; CalmListStyles çizer")
        TodayCardStyle.CHAIN -> CalmChainCard(
            data, visualStyle, levelEffects, tint, onToggle, onSkip, onSetCounterValue,
            onOpenQuickModal, onOpenDetail, onOpenLevel, modifier
        )
    }
}

@Composable
private fun CalmCardSurface(
    modifier: Modifier,
    tint: Color?,
    tier: HabitMasteryTier,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val accent = tint ?: if (tier.level == 5) cs.tertiary else cs.primary
    // Seviye yukseldikce kenarlik belirginlesir (hareketsiz)
    val borderColor = when (tier.level) {
        1 -> cs.outlineVariant.copy(alpha = 0.6f)
        2 -> accent.copy(alpha = 0.30f)
        3 -> accent.copy(alpha = 0.45f)
        4 -> accent.copy(alpha = 0.60f)
        else -> accent.copy(alpha = 0.80f)
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(if (tier.level >= 4) 1.5.dp else 1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) { content() }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalmDetailedCard(
    data: CalmCardData,
    visualStyle: HabitVisualStyle,
    levelEffects: LevelEffectsMode,
    tint: Color?,
    onToggle: () -> Unit,
    onTwoMinute: () -> Unit,
    onSetCounterValue: (Double) -> Unit,
    onOpenQuickModal: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenLevel: () -> Unit,
    modifier: Modifier
) {
    val cs = MaterialTheme.colorScheme
    val accent = tint ?: tierAccent(data.tier)
    val fill = tint ?: cs.primary
    CalmCardSurface(modifier.testTag("calm_card_detailed"), tint, data.tier) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Seviye ayrıntısını aç", onClick = onOpenLevel),
                    contentAlignment = Alignment.Center
                ) {
                    CalmTierEmblem(tier = data.tier, progress = data.levelProgress, visualStyle = visualStyle, tint = tint)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .combinedClickable(onClick = onOpenQuickModal, onLongClick = onOpenDetail),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(data.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        data.step, fontSize = 12.5.sp, color = cs.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "SV.${data.tier.level} · ${data.tier.title.uppercase()}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.onSurface.copy(alpha = 0.05f))
            ) {
                DetailStat("SERİ", "${data.streakDays} gün", null, Modifier.weight(1f))
                StatDivider()
                DetailStat("28 GÜN", "%${data.rate28Percent}", null, Modifier.weight(1f))
                StatDivider()
                DetailStat("SONRAKİ", data.nextShort, accent, Modifier.weight(1f))
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (data.isSkipped) "Bugün atlandı" else data.timeLabel.orEmpty(),
                    fontSize = 12.sp,
                    color = if (data.isSkipped) cs.error else cs.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                when {
                    data.isCounter -> CalmCounter(
                        value = data.counterValue, target = data.counterTarget,
                        title = data.title, onSetValue = onSetCounterValue
                    )
                    data.isDone -> OutlinedButton(
                        onClick = onToggle,
                        border = BorderStroke(1.dp, fill.copy(alpha = 0.6f)),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = fill, modifier = Modifier.size(16.dp))
                        Text("  Yapıldı", color = fill, fontWeight = FontWeight.SemiBold)
                    }
                    else -> {
                        if (!data.isBad) {
                            OutlinedButton(onClick = onTwoMinute, modifier = Modifier.heightIn(min = 44.dp)) {
                                Text("2 dk")
                            }
                        }
                        Button(
                            onClick = onToggle,
                            colors = ButtonDefaults.buttonColors(containerColor = fill, contentColor = contentColorOn(fill)),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(if (data.isBad) "  Korundu" else "  Yaptım", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStat(label: String, value: String, valueColor: Color?, modifier: Modifier) {
    Column(modifier = modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface, maxLines = 1
        )
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalmLevelCard(
    data: CalmCardData,
    visualStyle: HabitVisualStyle,
    levelEffects: LevelEffectsMode,
    tint: Color?,
    onToggle: () -> Unit,
    onSetCounterValue: (Double) -> Unit,
    onOpenQuickModal: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenLevel: () -> Unit,
    modifier: Modifier,
    onSkip: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val accent = tint ?: if (data.tier.level == 5) cs.tertiary else cs.primary
    CalmCardSurface(modifier.testTag("calm_card_level"), tint, data.tier) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Sol seviye sutunu: seviye yukseldikce zemin tonu koyulasir
            Column(
                modifier = Modifier
                    .width(78.dp)
                    .fillMaxHeight()
                    .background(accent.copy(alpha = 0.04f + 0.035f * data.tier.level).compositeOver(cs.surfaceContainerLow))
                    .clickable(onClickLabel = "Seviye ayrıntısını aç", onClick = onOpenLevel)
                    .padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
            ) {
                CalmTierEmblem(tier = data.tier, progress = data.levelProgress, visualStyle = visualStyle, tint = tint)
                Text(
                    data.tier.title.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp, color = accent, maxLines = 1
                )
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(5) { i ->
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (i < data.tier.level) accent else cs.outlineVariant.copy(alpha = 0.6f))
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .combinedClickable(onClick = onOpenQuickModal, onLongClick = onOpenDetail),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(data.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(data.step, fontSize = 12.5.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    CalmEntryControl(
                        kind = calmEntryKindOf(data.isCounter, data.unit),
                        title = data.title, isBad = data.isBad, isDone = data.isDone, isSkipped = data.isSkipped,
                        value = data.counterValue, target = data.counterTarget, unit = data.unit,
                        tint = tint, tierLevel = data.tier.level, levelEffects = levelEffects,
                        onCheck = onToggle, onSkip = onSkip, onSetValue = onSetCounterValue
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row {
                        Text(data.nextLong, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text("%${(data.levelProgress * 100).toInt()}", fontSize = 12.sp, color = cs.onSurfaceVariant)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(cs.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(data.levelProgress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(accent)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${data.streakDays} gün seri", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (data.isCounter) "" else "%${data.rate28Percent} · 28g",
                        fontSize = 12.5.sp, color = cs.onSurfaceVariant, maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    if (data.isSkipped) {
                        Text("Bugün atlandı", fontSize = 12.sp, color = cs.error)
                    } else if (data.timeLabel != null) {
                        Text(data.timeLabel, fontSize = 12.sp, color = cs.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Liste icin: veri modelinden karti cizer. */
@Composable
fun CalmStyledHabitCardFor(
    item: HabitDashboardItem,
    cardStyle: TodayCardStyle,
    visualStyle: HabitVisualStyle,
    levelEffects: LevelEffectsMode,
    onToggle: () -> Unit,
    onTwoMinute: () -> Unit,
    onSetCounterValue: (Double) -> Unit,
    onOpenQuickModal: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenLevel: () -> Unit,
    modifier: Modifier = Modifier,
    onSkip: () -> Unit = {}
) {
    CalmStyledHabitCard(
        data = calmCardDataOf(item),
        cardStyle = cardStyle,
        visualStyle = visualStyle,
        levelEffects = levelEffects,
        tint = HabitColor.fromKey(item.habit.colorKey).resolve(),
        onToggle = onToggle,
        onTwoMinute = onTwoMinute,
        onSetCounterValue = onSetCounterValue,
        onOpenQuickModal = onOpenQuickModal,
        onOpenDetail = onOpenDetail,
        onOpenLevel = onOpenLevel,
        modifier = modifier.testTag("calm_habit_${item.habit.id}"),
        onSkip = onSkip
    )
}


// ---------------------------------------------------------------------------------------------
// Zinciri kirma gorunumu
// ---------------------------------------------------------------------------------------------

private fun ChainCellState.keepsChain(): Boolean = when (this) {
    ChainCellState.COMPLETED_FULL, ChainCellState.COMPLETED_TWO_MIN,
    ChainCellState.AVOIDED, ChainCellState.RECOVERY_PROTECTED -> true
    else -> false
}

/** Bugunden geriye kesintisiz zincir uzunlugu (bugun henuz isaretlenmediyse dunden sayar). */
fun chainLength(chain: List<ChainCellState>): Int {
    if (chain.isEmpty()) return 0
    var i = chain.lastIndex
    if (!chain[i].keepsChain()) i-- // bugun bos olabilir; zincir dunden devam eder
    var n = 0
    while (i >= 0 && chain[i].keepsChain()) { n++; i-- }
    return n
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalmChainCard(
    data: CalmCardData,
    visualStyle: HabitVisualStyle,
    levelEffects: LevelEffectsMode,
    tint: Color?,
    onToggle: () -> Unit,
    onSkip: () -> Unit,
    onSetCounterValue: (Double) -> Unit,
    onOpenQuickModal: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenLevel: () -> Unit,
    modifier: Modifier
) {
    val cs = MaterialTheme.colorScheme
    val accent = tint ?: if (data.tier.level == 5) cs.tertiary else cs.primary
    // Bugunun hucresi canli durumdan gelir
    val baseChain = data.chain.ifEmpty { List(14) { ChainCellState.EMPTY } }
    val todayState = when {
        data.isDone -> if (data.isBad) ChainCellState.AVOIDED else ChainCellState.COMPLETED_FULL
        data.isSkipped -> ChainCellState.SKIPPED
        else -> ChainCellState.EMPTY
    }
    val fullChain = baseChain.dropLast(1) + todayState
    val chain = fullChain.takeLast(14)
    // Zincir 28 gunluk pencerenin tamamini kapliyorsa gercek seri daha uzundur
    val windowLength = chainLength(fullChain)
    val length = if (windowLength >= fullChain.size - 1) maxOf(windowLength, data.streakDays) else windowLength

    CalmCardSurface(modifier.testTag("calm_card_chain"), tint, data.tier) {
        Column(
            modifier = Modifier.padding(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Seviye ayrıntısını aç", onClick = onOpenLevel),
                    contentAlignment = Alignment.Center
                ) {
                    CalmTierEmblem(tier = data.tier, progress = data.levelProgress, visualStyle = visualStyle, tint = tint)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .combinedClickable(onClick = onOpenQuickModal, onLongClick = onOpenDetail),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(data.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = if (length > 0) accent else cs.onSurfaceVariant, fontWeight = FontWeight.SemiBold)) {
                                append("$length gün")
                            }
                            withStyle(SpanStyle(color = cs.onSurfaceVariant)) {
                                append(listOfNotNull(" zincir", data.timeLabel).joinToString(" · "))
                            }
                        },
                        fontSize = 12.5.sp,
                        maxLines = 1
                    )
                }
                CalmEntryControl(
                    kind = calmEntryKindOf(data.isCounter, data.unit),
                    title = data.title, isBad = data.isBad, isDone = data.isDone, isSkipped = data.isSkipped,
                    value = data.counterValue, target = data.counterTarget, unit = data.unit,
                    tint = tint, tierLevel = data.tier.level, levelEffects = levelEffects,
                    onCheck = onToggle, onSkip = onSkip, onSetValue = onSetCounterValue
                )
            }
            ChainStrip(chain = chain, accent = accent)
        }
    }
}

/** 14 halkalik zincir: dolu halkalar birbirine bagli, kacirilan gunde zincir kopuk gorunur. */
@Composable
private fun ChainStrip(chain: List<ChainCellState>, accent: Color) {
    val cs = MaterialTheme.colorScheme
    val emptyRing = cs.outlineVariant
    val errorColor = cs.error
    val surface = cs.surfaceContainerLow
    androidx.compose.foundation.Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .semantics { contentDescription = "Son 14 gün zinciri" }
    ) {
        val n = chain.size.coerceAtLeast(1)
        val todayR = 10.dp.toPx()
        val r = 7.dp.toPx()
        val usable = (size.width - todayR * 2).coerceAtLeast(0f)
        val stepX = if (n > 1) usable / (n - 1) else 0f
        val cy = size.height / 2f
        fun cx(i: Int) = todayR + stepX * i
        // Baglantilar
        for (i in 1 until n) {
            val a = chain[i - 1]; val b = chain[i]
            val linked = a.keepsChain() && b.keepsChain()
            drawLine(
                color = if (linked) accent else emptyRing.copy(alpha = 0.6f),
                start = androidx.compose.ui.geometry.Offset(cx(i - 1), cy),
                end = androidx.compose.ui.geometry.Offset(cx(i), cy),
                strokeWidth = if (linked) 3.dp.toPx() else 1.5.dp.toPx(),
                pathEffect = if (linked) null else androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 5f))
            )
        }
        // Halkalar
        chain.forEachIndexed { i, state ->
            val isToday = i == chain.lastIndex
            val radius = if (isToday) todayR else r
            val c = androidx.compose.ui.geometry.Offset(cx(i), cy)
            // Arka plan: baglanti cizgisini halkanin icinde gizle
            drawCircle(surface, radius, c)
            when (state) {
                ChainCellState.COMPLETED_FULL, ChainCellState.AVOIDED -> drawCircle(accent, radius, c)
                ChainCellState.COMPLETED_TWO_MIN -> {
                    drawCircle(accent.copy(alpha = 0.35f), radius, c)
                    drawArc(
                        accent, 90f, 180f, true,
                        topLeft = androidx.compose.ui.geometry.Offset(c.x - radius, c.y - radius),
                        size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
                    )
                }
                ChainCellState.RECOVERY_PROTECTED -> {
                    drawCircle(accent, radius, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                    drawCircle(accent, radius * 0.35f, c)
                }
                ChainCellState.SKIPPED -> {
                    drawCircle(errorColor, radius, c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.8.dp.toPx()))
                    val d = radius * 0.45f
                    drawLine(errorColor, androidx.compose.ui.geometry.Offset(c.x - d, c.y - d), androidx.compose.ui.geometry.Offset(c.x + d, c.y + d), 1.8.dp.toPx())
                    drawLine(errorColor, androidx.compose.ui.geometry.Offset(c.x - d, c.y + d), androidx.compose.ui.geometry.Offset(c.x + d, c.y - d), 1.8.dp.toPx())
                }
                ChainCellState.EMPTY -> drawCircle(
                    if (isToday) accent else emptyRing, radius, c,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = if (isToday) 2.dp.toPx() else 1.5.dp.toPx(),
                        pathEffect = if (isToday) androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5f, 4f)) else null
                    )
                )
            }
            if (isToday && state != ChainCellState.EMPTY && state != ChainCellState.SKIPPED) {
                drawCircle(accent.copy(alpha = 0.35f), radius + 3.dp.toPx(), c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
            }
        }
    }
}
