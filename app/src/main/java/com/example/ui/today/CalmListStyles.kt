package com.example.ui.today

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.HabitVisualStyle
import com.example.data.preferences.LevelEffectsMode
import com.example.data.preferences.TodayCardStyle
import com.example.domain.model.ChainCellState
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.HabitColor
import com.example.ui.components.HabitTierEmblemIcon
import com.example.ui.components.contentColorOn
import com.example.ui.components.rememberAnimationsAllowed
import com.example.ui.components.resolve

/*
 * Bugun listesinin toplu gorunumleri: Izgara, Halkalar, Dolan satir, Hafta tablosu, Gun akisi ve Odak.
 *
 * Telefon uyumu: sabit genislik yoktur. Sutun sayisi kullanilabilir genislige ve telefonun yazi
 * boyutuna gore degisir; dar ekranda ya da buyuk yazida kutular tek sutuna iner.
 */

/** Listedeki bir alisanlikla yapilabilecekler. */
@Immutable
class CalmHabitActions(
    val onToggle: (HabitDashboardItem) -> Unit,
    val onTwoMinute: (HabitDashboardItem) -> Unit,
    val onSkip: (HabitDashboardItem) -> Unit,
    val onSetCounterValue: (HabitDashboardItem, Double) -> Unit,
    val onOpenQuickModal: (HabitDashboardItem) -> Unit,
    val onOpenDetail: (HabitDashboardItem) -> Unit,
    val onOpenLevel: (HabitDashboardItem) -> Unit
)

/** Cizime hazir tek alisanlik. Gorunum onizlemesi ornek verilerle ayni sinifi kullanir. */
@Immutable
class CalmListEntry(
    val id: Long,
    val data: CalmCardData,
    val tint: Color? = null,
    val onToggle: () -> Unit = {},
    val onTwoMinute: () -> Unit = {},
    val onSkip: () -> Unit = {},
    val onSetCounterValue: (Double) -> Unit = {},
    val onOpenQuickModal: () -> Unit = {},
    val onOpenDetail: () -> Unit = {},
    val onOpenLevel: () -> Unit = {}
) {
    /** Tek dokunus: isaretle; sayisal alisanlikta deger girisini ac. */
    val onPrimary: () -> Unit get() = if (data.isCounter) onOpenQuickModal else onToggle
}

@Composable
fun calmEntryOf(item: HabitDashboardItem, actions: CalmHabitActions): CalmListEntry = CalmListEntry(
    id = item.habit.id,
    data = calmCardDataOf(item),
    tint = HabitColor.fromKey(item.habit.colorKey).resolve(),
    onToggle = { actions.onToggle(item) },
    onTwoMinute = { actions.onTwoMinute(item) },
    onSkip = { actions.onSkip(item) },
    onSetCounterValue = { actions.onSetCounterValue(item, it) },
    onOpenQuickModal = { actions.onOpenQuickModal(item) },
    onOpenDetail = { actions.onOpenDetail(item) },
    onOpenLevel = { actions.onOpenLevel(item) }
)

/** Bu gorunum, alisanliklari tek tek kart yerine topluca mi cizer? */
val TodayCardStyle.isCollection: Boolean
    get() = this == TodayCardStyle.GRID || this == TodayCardStyle.RINGS ||
        this == TodayCardStyle.FILL || this == TodayCardStyle.WEEK

/** Bugun ekraninin sade listesi: secilen gorunume gore gruplar ve "Bugun yaptiklarin". */
fun LazyListScope.calmTodayItems(
    groups: List<CalmHabitGroup>,
    done: List<HabitDashboardItem>,
    cardStyle: TodayCardStyle,
    visualStyle: HabitVisualStyle,
    levelEffects: LevelEffectsMode,
    actions: CalmHabitActions,
    doneTitle: String,
    doneExpanded: Boolean,
    onToggleDone: () -> Unit,
    nowMinute: Int?,
    focusHabitId: Long? = null
) {
    if (cardStyle == TodayCardStyle.TIMELINE) {
        item(key = "calm_timeline") {
            CalmTimeline(
                entries = (done + groups.flatMap { it.items }).map { calmEntryOf(it, actions) },
                nowMinute = nowMinute,
                levelEffects = levelEffects,
                modifier = Modifier.animateItem()
            )
        }
        return
    }

    val hero = if (cardStyle == TodayCardStyle.FOCUS) {
        val waiting = groups.flatMap { it.items }.filter { it.todayStatus == null }
        waiting.firstOrNull { it.habit.id == focusHabitId } ?: waiting.firstOrNull()
    } else null
    if (hero != null) {
        item(key = "calm_focus") {
            CalmFocusCard(calmEntryOf(hero, actions), visualStyle, levelEffects, Modifier.animateItem())
        }
    }
    val rest = groups
        .map { group -> group.copy(items = group.items.filter { it.habit.id != hero?.habit?.id }) }
        .filter { it.items.isNotEmpty() }
    rest.forEach { group ->
        item(key = "calm_group_${group.part.name}") {
            CalmHabitGroupCard(
                group = group,
                visualStyle = visualStyle,
                actions = actions,
                levelEffects = levelEffects,
                cardStyle = if (cardStyle == TodayCardStyle.FOCUS) TodayCardStyle.COMPACT else cardStyle,
                modifier = Modifier.animateItem()
            )
        }
    }
    if (done.isNotEmpty()) {
        item(key = "calm_completed_section") {
            CalmCompletedSection(
                items = done,
                expanded = doneExpanded,
                onToggleExpanded = onToggleDone,
                actions = actions,
                visualStyle = visualStyle,
                levelEffects = levelEffects,
                cardStyle = cardStyle,
                title = doneTitle,
                modifier = Modifier.animateItem()
            )
        }
    }
}

/** Izgara, Halkalar, Dolan satir ve Hafta tablosu icin ortak giris. */
@Composable
fun CalmHabitCollection(
    entries: List<CalmListEntry>,
    cardStyle: TodayCardStyle,
    visualStyle: HabitVisualStyle,
    levelEffects: LevelEffectsMode,
    modifier: Modifier = Modifier
) {
    when (cardStyle) {
        TodayCardStyle.GRID -> CalmGrid(entries, visualStyle, modifier)
        TodayCardStyle.RINGS -> CalmRings(entries, visualStyle, modifier)
        TodayCardStyle.FILL -> CalmFillRows(entries, visualStyle, levelEffects, modifier)
        else -> CalmWeekTable(entries, modifier)
    }
}

@Composable
private fun CalmListEntry.accent(): Color =
    tint ?: if (data.tier.level == 5) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary

private fun CalmCardData.stateText(): String = when {
    isDone -> "Yapıldı"
    isSkipped -> "Atlandı"
    isCounter -> "${LocalDayHelper.formatDecimalCompact(counterValue)}/${LocalDayHelper.formatDecimalCompact(counterTarget)}"
    else -> "Yapılmadı"
}

private fun CalmCardData.streakText(): String = if (streakDays > 0) "$streakDays gün seri" else "Yeniden başla"

/** Genislik ve yazi boyutuna gore sutun sayisi. */
@Composable
private fun columnsFor(maxWidth: Dp, minCell: Dp, max: Int): Int {
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    return (maxWidth.value / (minCell.value * scale)).toInt().coerceIn(1, max)
}

@Composable
private fun CalmColumns(
    entries: List<CalmListEntry>,
    minCell: Dp,
    maxColumns: Int,
    gap: Dp,
    rowGap: Dp,
    modifier: Modifier,
    cell: @Composable (CalmListEntry, Modifier) -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = columnsFor(maxWidth, minCell, maxColumns)
        Column(verticalArrangement = Arrangement.spacedBy(rowGap)) {
            entries.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    row.forEach { entry ->
                        cell(
                            entry,
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("calm_habit_${entry.id}")
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Izgara
// ---------------------------------------------------------------------------------------------

@Composable
private fun CalmGrid(entries: List<CalmListEntry>, visualStyle: HabitVisualStyle, modifier: Modifier) {
    CalmColumns(entries, minCell = 148.dp, maxColumns = 4, gap = 10.dp, rowGap = 10.dp, modifier = modifier) { entry, m ->
        CalmGridTile(entry, visualStyle, m)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalmGridTile(entry: CalmListEntry, visualStyle: HabitVisualStyle, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val data = entry.data
    val accent = entry.accent()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (data.isDone) accent.copy(alpha = 0.16f).compositeOver(cs.surfaceContainerLow) else cs.surfaceContainerLow,
        border = BorderStroke(1.dp, if (data.isDone) accent.copy(alpha = 0.45f) else cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Seviye ayrıntısını aç", onClick = entry.onOpenLevel),
                    contentAlignment = Alignment.Center
                ) {
                    CalmTierEmblem(tier = data.tier, progress = data.levelProgress, visualStyle = visualStyle, tint = entry.tint)
                }
                Text(
                    text = data.doneTime ?: data.timeLabel.orEmpty(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        onClickLabel = "Ayrıntılı giriş",
                        onLongClickLabel = "Alışkanlık detayını aç",
                        onClick = entry.onOpenQuickModal,
                        onLongClick = entry.onOpenDetail
                    )
            ) {
                Text(
                    data.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (data.isSkipped) "Bugün atlandı" else data.streakText(),
                    fontSize = 13.sp, color = if (data.isSkipped) cs.error else cs.onSurfaceVariant, maxLines = 1
                )
            }
            Spacer(Modifier.weight(1f))
            if (data.isCounter && !data.isDone) {
                CalmInlineStepper(entry, Modifier.fillMaxWidth())
            } else {
                CalmDoneButton(entry, accent, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Yapilmamisken cerceveli "Yaptim", yapilinca renkli "Yapildi". */
@Composable
private fun CalmDoneButton(entry: CalmListEntry, accent: Color, modifier: Modifier) {
    val data = entry.data
    val label = if (data.isBad) "Korundu" else "Yaptım"
    if (data.isDone) {
        Button(
            onClick = entry.onToggle,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent.copy(alpha = 0.18f),
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = modifier
                .heightIn(min = 48.dp)
                .semantics { contentDescription = "${data.title} yapıldı, işaretini kaldır" }
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(" Yapıldı", fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    } else {
        OutlinedButton(
            onClick = entry.onPrimary,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = modifier
                .heightIn(min = 48.dp)
                .semantics { contentDescription = "${data.title}: $label" }
        ) { Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1) }
    }
}

/** Dar alanlar icin − deger + ; deger metni kalan yere sigar. */
@Composable
private fun CalmInlineStepper(entry: CalmListEntry, modifier: Modifier) {
    val data = entry.data
    val step = counterStep(data.counterTarget)
    val over = data.isBad && data.counterTarget > 0 && data.counterValue > data.counterTarget
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        StepperButton(add = false, label = "${data.title} azalt", enabled = data.counterValue > 0.0) {
            entry.onSetCounterValue((data.counterValue - step).coerceAtLeast(0.0))
        }
        Text(
            text = "${LocalDayHelper.formatDecimalCompact(data.counterValue)}/${LocalDayHelper.formatDecimalCompact(data.counterTarget)}",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .weight(1f, fill = true)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClickLabel = "Değer gir", onClick = entry.onOpenQuickModal)
                .padding(vertical = 12.dp)
        )
        StepperButton(add = true, label = "${data.title} artır", enabled = true) {
            entry.onSetCounterValue(data.counterValue + step)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Halkalar
// ---------------------------------------------------------------------------------------------

@Composable
private fun CalmRings(entries: List<CalmListEntry>, visualStyle: HabitVisualStyle, modifier: Modifier) {
    CalmColumns(entries, minCell = 92.dp, maxColumns = 6, gap = 8.dp, rowGap = 16.dp, modifier = modifier) { entry, m ->
        CalmRingCell(entry, visualStyle, m)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalmRingCell(entry: CalmListEntry, visualStyle: HabitVisualStyle, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val data = entry.data
    val accent = entry.accent()
    val fraction = when {
        data.isDone -> 1f
        data.isCounter && data.counterTarget > 0 -> (data.counterValue / data.counterTarget).toFloat().coerceIn(0f, 1f)
        else -> data.levelProgress.coerceIn(0f, 1f)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = "Ayrıntılı giriş",
                onClick = entry.onPrimary,
                onLongClick = entry.onOpenQuickModal
            )
            .semantics(mergeDescendants = true) { stateDescription = data.stateText() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
            CalmRing(fraction, accent, strokeWidth = 6.dp, filled = data.isDone, modifier = Modifier.size(84.dp))
            when {
                data.isDone -> Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
                data.isCounter -> Text(
                    text = LocalDayHelper.formatDecimalCompact(data.counterValue),
                    fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1
                )
                else -> HabitTierEmblemIcon(
                    style = visualStyle, tier = data.tier, iconColor = accent,
                    animationsEnabled = false, iconSize = 30.dp
                )
            }
        }
        Text(
            data.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        Text(
            text = when {
                data.isDone -> data.streakText()
                data.isSkipped -> "Atlandı"
                data.isCounter -> "${if (data.isBad) "sınır" else "hedef"} ${LocalDayHelper.formatDecimalCompact(data.counterTarget)}"
                else -> data.timeLabel.orEmpty()
            },
            fontSize = 13.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1
        )
    }
}

@Composable
private fun CalmRing(fraction: Float, accent: Color, strokeWidth: Dp, filled: Boolean, modifier: Modifier) {
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    Canvas(modifier = modifier) {
        val stroke = strokeWidth.toPx()
        val inset = stroke / 2f
        val arc = Size((size.width - stroke).coerceAtLeast(0f), (size.height - stroke).coerceAtLeast(0f))
        if (filled) drawCircle(accent.copy(alpha = 0.2f))
        drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
        drawArc(
            accent, -90f, 360f * fraction, false, Offset(inset, inset), arc,
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Dolan satir
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalmFillRows(
    entries: List<CalmListEntry>,
    visualStyle: HabitVisualStyle,
    levelEffects: LevelEffectsMode,
    modifier: Modifier
) {
    val cs = MaterialTheme.colorScheme
    val animate = rememberAnimationsAllowed() && levelEffects != LevelEffectsMode.OFF
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        entries.forEach { entry ->
            val data = entry.data
            val accent = entry.accent()
            val goal = when {
                data.isDone -> 1f
                data.isCounter && data.counterTarget > 0 -> (data.counterValue / data.counterTarget).toFloat().coerceIn(0f, 1f)
                else -> 0f
            }
            val fraction by animateFloatAsState(goal, if (animate) tween(280) else snap(), label = "calm_fill")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.surfaceContainerLow)
                    .border(
                        1.dp,
                        if (data.isDone) accent.copy(alpha = 0.5f) else cs.outlineVariant.copy(alpha = 0.6f),
                        RoundedCornerShape(16.dp)
                    )
                    .combinedClickable(
                        role = Role.Button,
                        onLongClickLabel = "Ayrıntılı giriş",
                        onClick = entry.onPrimary,
                        onLongClick = entry.onOpenQuickModal
                    )
                    .semantics { stateDescription = data.stateText() }
                    .testTag("calm_habit_${entry.id}")
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRect(accent.copy(alpha = 0.24f), size = Size(size.width * fraction, size.height))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(start = 16.dp, end = if (data.isCounter && !data.isDone) 4.dp else 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HabitTierEmblemIcon(
                        style = visualStyle, tier = data.tier, iconColor = accent,
                        animationsEnabled = false, iconSize = 22.dp
                    )
                    Text(
                        data.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                    )
                    if (data.isCounter && !data.isDone) {
                        CalmInlineStepper(entry, Modifier.width(148.dp))
                    } else {
                        Text(
                            text = when {
                                data.isDone -> if (data.streakDays > 0) "${data.streakDays} gün" else ""
                                data.isSkipped -> "Atlandı"
                                else -> data.timeLabel.orEmpty()
                            },
                            fontSize = 14.sp,
                            color = if (data.isDone) cs.onSurface else cs.onSurfaceVariant,
                            maxLines = 1
                        )
                        if (data.isDone) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Hafta tablosu
// ---------------------------------------------------------------------------------------------

private val shortDayNames = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
private val WeekCell = 26.dp
private val WeekTodayWidth = 48.dp
private val WeekGap = 3.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalmWeekTable(entries: List<CalmListEntry>, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // Dar ekranda ve buyuk yazida alisanlik adina yer kalsin diye 5 gun gosterilir
        val days = if (maxWidth < 300.dp || LocalDensity.current.fontScale > 1.25f) 5 else 7
        val lastDay = entries.maxOfOrNull { it.data.dayEpoch } ?: 0L
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(WeekGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.weight(1f))
                for (offset in days - 1 downTo 0) {
                    Text(
                        text = shortDayNames[LocalDayHelper.dayOfWeekIndexFromEpochDay(lastDay - offset)],
                        fontSize = 11.sp,
                        fontWeight = if (offset == 0) FontWeight.Bold else FontWeight.Medium,
                        color = if (offset == 0) cs.onSurface else cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(if (offset == 0) WeekTodayWidth else WeekCell)
                    )
                }
            }
            CalmGroupSurface {
                entries.forEachIndexed { index, entry ->
                    if (index > 0) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    val data = entry.data
                    val accent = entry.accent()
                    val past = data.chain.dropLast(1).takeLast(days - 1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .padding(start = 12.dp, end = 4.dp)
                            .testTag("calm_habit_${entry.id}"),
                        horizontalArrangement = Arrangement.spacedBy(WeekGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .combinedClickable(
                                    onClickLabel = "Ayrıntılı giriş",
                                    onLongClickLabel = "Alışkanlık detayını aç",
                                    onClick = entry.onOpenQuickModal,
                                    onLongClick = entry.onOpenDetail
                                )
                                .padding(vertical = 6.dp)
                        ) {
                            Text(
                                data.title, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 2, overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (data.streakDays > 0) "${data.streakDays} gün" else "Yeni",
                                fontSize = 13.sp, color = accent, maxLines = 1
                            )
                        }
                        repeat(days - 1 - past.size) { Spacer(Modifier.width(WeekCell)) }
                        past.forEach { state -> WeekPastCell(state, accent) }
                        WeekTodayCell(entry, accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekPastCell(state: ChainCellState, accent: Color) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    val done = state == ChainCellState.COMPLETED_FULL || state == ChainCellState.AVOIDED
    val small = state == ChainCellState.COMPLETED_TWO_MIN
    Box(
        modifier = Modifier
            .size(WeekCell)
            .clip(shape)
            .background(if (done) accent else if (small) accent.copy(alpha = 0.45f) else Color.Transparent)
            .border(1.5.dp, if (done || small) Color.Transparent else cs.outlineVariant.copy(alpha = 0.7f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (done || small) {
            Icon(
                Icons.Rounded.Check, contentDescription = null,
                tint = if (done) contentColorOn(accent) else cs.onSurface, modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun WeekTodayCell(entry: CalmListEntry, accent: Color) {
    val data = entry.data
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = Modifier
            .size(WeekTodayWidth)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = entry.onPrimary)
            .semantics {
                contentDescription = "${data.title}, bugün"
                stateDescription = data.stateText()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(shape)
                .background(if (data.isDone) accent else Color.Transparent)
                .border(2.dp, accent, shape),
            contentAlignment = Alignment.Center
        ) {
            when {
                data.isDone -> Icon(
                    Icons.Rounded.Check, contentDescription = null, tint = contentColorOn(accent), modifier = Modifier.size(18.dp)
                )
                data.isCounter -> Text(
                    LocalDayHelper.formatDecimalCompact(data.counterValue), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, softWrap = false
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Gun akisi
// ---------------------------------------------------------------------------------------------

/** Once yapilanlar (yapildigi saate gore), sonra "Simdi" cizgisi, sonra kalanlar (hatirlatma saatine gore). */
@Composable
fun CalmTimeline(
    entries: List<CalmListEntry>,
    nowMinute: Int?,
    levelEffects: LevelEffectsMode,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val done = entries.filter { it.data.isDone }.sortedBy { it.data.doneTime ?: it.data.timeLabel ?: "99" }
    val open = entries.filter { !it.data.isDone }.sortedBy { it.data.timeLabel ?: "99" }
    Column(modifier = modifier.fillMaxWidth().testTag("calm_timeline")) {
        Row(modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp)) {
            Text(
                "Günün akışı", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text("${done.size} yapıldı, ${open.size} kaldı", fontSize = 13.sp, color = cs.onSurfaceVariant)
        }
        done.forEach { CalmTimelineRow(it, highlighted = false, overdue = false, levelEffects = levelEffects) }
        if (nowMinute != null) {
            Row(
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Şimdi ${LocalDayHelper.formatMinuteOfDay(nowMinute)}",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cs.primary
                )
                HorizontalDivider(modifier = Modifier.weight(1f), thickness = 2.dp, color = cs.primary)
            }
        }
        val now = nowMinute?.let { LocalDayHelper.formatMinuteOfDay(it) }
        fun isOverdue(entry: CalmListEntry) =
            now != null && !entry.data.isSkipped && !entry.data.isCounter && entry.data.timeLabel.orEmpty().let { it.isNotEmpty() && it < now }
        val nextId = if (now == null) null else open.firstOrNull { !it.data.isSkipped && it.data.timeLabel.orEmpty() >= now }?.id
        open.forEach { entry ->
            CalmTimelineRow(entry, highlighted = entry.id == nextId, overdue = isOverdue(entry), levelEffects = levelEffects)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalmTimelineRow(entry: CalmListEntry, highlighted: Boolean, overdue: Boolean, levelEffects: LevelEffectsMode) {
    val cs = MaterialTheme.colorScheme
    val data = entry.data
    val accent = entry.accent()
    val rail = if (data.isDone) cs.tertiary else cs.outlineVariant
    val hole = cs.background
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag("calm_habit_${entry.id}"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = data.doneTime ?: data.timeLabel ?: "–",
            fontSize = 13.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            color = if (highlighted) cs.onSurface else cs.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .width(with(LocalDensity.current) { 46.sp.toDp() })
                .padding(top = 20.dp)
        )
        Canvas(
            modifier = Modifier
                .width(16.dp)
                .fillMaxHeight()
        ) {
            val x = size.width / 2f
            val y = 28.dp.toPx()
            val r = 7.dp.toPx()
            drawLine(rail, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
            drawCircle(if (data.isDone) accent else hole, radius = r, center = Offset(x, y))
            drawCircle(accent, radius = r, center = Offset(x, y), style = Stroke(2.5.dp.toPx()))
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(if (highlighted) 1.5.dp else 1.dp, if (highlighted) accent else cs.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 8.dp)
        ) {
            // Buyuk yazida giris alani adin altina iner; ad bolunmez
            val stacked = LocalDensity.current.fontScale > 1.25f && !data.isDone
            TimelineCardLayout(stacked) { textModifier ->
                Column(
                    modifier = textModifier
                        .clip(RoundedCornerShape(8.dp))
                        .combinedClickable(
                            onClickLabel = "Ayrıntılı giriş",
                            onLongClickLabel = "Alışkanlık detayını aç",
                            onClick = entry.onOpenQuickModal,
                            onLongClick = entry.onOpenDetail
                        )
                ) {
                    Text(
                        data.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            data.isDone -> "Yapıldı"
                            data.isSkipped -> "Bugün atlandı"
                            overdue -> "Saati geçti · ${data.step}"
                            else -> data.step
                        },
                        fontSize = 13.sp,
                        fontWeight = if (data.isDone) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (data.isDone) accent else if (data.isSkipped) cs.error else cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (data.isDone) {
                    CalmUndoCheck(entry, accent)
                } else {
                    CalmEntryControl(
                        kind = calmEntryKindOf(data.isCounter, data.unit),
                        title = data.title, isBad = data.isBad, isDone = false, isSkipped = data.isSkipped,
                        value = data.counterValue, target = data.counterTarget, unit = data.unit,
                        tint = entry.tint, tierLevel = data.tier.level, levelEffects = levelEffects,
                        onCheck = entry.onToggle, onSkip = entry.onSkip, onSetValue = entry.onSetCounterValue
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineCardLayout(stacked: Boolean, content: @Composable (Modifier) -> Unit) {
    val base = Modifier
        .heightIn(min = 56.dp)
        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
    if (stacked) {
        Column(modifier = base.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            content(Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier = base, verticalAlignment = Alignment.CenterVertically) {
            content(Modifier.weight(1f))
        }
    }
}

/** Yapilmis alisanligin renkli onay isareti; dokununca geri alir. */
@Composable
internal fun CalmUndoCheck(entry: CalmListEntry, accent: Color) {
    val label = "${entry.data.title} işaretini kaldır"
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = entry.onToggle)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Odak
// ---------------------------------------------------------------------------------------------

/** Siradaki tek alisanlik buyuk kartta; digerleri altta sade listede kalir. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalmFocusCard(
    entry: CalmListEntry,
    visualStyle: HabitVisualStyle,
    levelEffects: LevelEffectsMode,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val data = entry.data
    val accent = entry.accent()
    val ring = if (compact) 64.dp else 96.dp
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("calm_focus_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
        ) {
            Text(
                text = listOfNotNull("Sıradaki", data.timeLabel).joinToString(" · "),
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = accent
            )
            Box(
                modifier = Modifier
                    .size(ring)
                    .clip(CircleShape)
                    .clickable(onClickLabel = "Seviye ayrıntısını aç", onClick = entry.onOpenLevel)
                    .semantics { contentDescription = "Seviye ${data.tier.level}: ${data.tier.title}" },
                contentAlignment = Alignment.Center
            ) {
                CalmRing(data.levelProgress.coerceIn(0f, 1f), accent, strokeWidth = 5.dp, filled = false, modifier = Modifier.size(ring))
                HabitTierEmblemIcon(
                    style = visualStyle, tier = data.tier, iconColor = accent,
                    animationsEnabled = false, iconSize = ring * 0.42f
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        onClickLabel = "Ayrıntılı giriş",
                        onLongClickLabel = "Alışkanlık detayını aç",
                        onClick = entry.onOpenQuickModal,
                        onLongClick = entry.onOpenDetail
                    )
            ) {
                Text(
                    data.title, fontSize = if (compact) 22.sp else 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(
                    data.step, fontSize = 15.sp, color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            if (data.isCounter) {
                CalmEntryControl(
                    kind = calmEntryKindOf(true, data.unit),
                    title = data.title, isBad = data.isBad, isDone = data.isDone, isSkipped = data.isSkipped,
                    value = data.counterValue, target = data.counterTarget, unit = data.unit,
                    tint = entry.tint, tierLevel = data.tier.level, levelEffects = levelEffects,
                    onCheck = entry.onToggle, onSkip = entry.onSkip, onSetValue = entry.onSetCounterValue
                )
            } else {
                Button(
                    onClick = entry.onToggle,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("calm_focus_done")
                ) {
                    if (data.isDone) Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (data.isDone) " Yapıldı" else if (data.isBad) "Korundu" else "Yaptım",
                        fontSize = 16.sp, fontWeight = FontWeight.SemiBold
                    )
                }
                if (!compact) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!data.isBad) {
                            OutlinedButton(
                                onClick = entry.onTwoMinute,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) { Text("2 dk yaptım", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                        OutlinedButton(
                            onClick = entry.onSkip,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) { Text(if (data.isBad) "Kaydım" else "Bugün atla", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }
    }
}
