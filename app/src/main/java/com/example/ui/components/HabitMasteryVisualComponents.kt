package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ChainCellState
import com.example.domain.model.ChainDayCell
import com.example.domain.model.HabitMasteryInfo
import com.example.domain.model.HabitMasteryTier
import kotlin.math.ceil

/**
 * 40dp ozel aliskanlik ustalik amblemi:
 * - Sv.1 Tohum: tohum/nokta
 * - Sv.2 Filiz: iki yaprakli filiz
 * - Sv.3 Kok: koklu filiz
 * - Sv.4 Govde: dalli govde
 * - Sv.5 Kimlik: tac/yaprakli amblem + ustte kucuk yildiz + 20 sn/tur yavas sweep-gradient hale
 * - Etrafinda 2.5dp yuvarlak uclu animasyonlu ilerleme halkasi
 * - Seviye artisinda 700 ms olcek (0.85 -> 1.08 -> 1.0) + crossfade gecisi
 * - En az 48dp dokunma alani; dokunma -> kademe onizleme, uzun basma -> Seviye Vitrini
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitMasteryEmblem(
    mastery: HabitMasteryInfo,
    palette: HabitMasteryCardPalette,
    isCompletedToday: Boolean,
    modifier: Modifier = Modifier,
    visualSize: Dp = 40.dp,
    allowContinuousAnimation: Boolean = true,
    overrideAnimationsAllowed: Boolean? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val animationsAllowed = rememberAnimationsAllowed(overrideAllowed = overrideAnimationsAllowed)
    val colorScheme = MaterialTheme.colorScheme

    // Seviye atlama olcek gecisi (700 ms: 0.85 -> 1.08 -> 1.0)
    var previousTierLevel by remember { mutableIntStateOf(mastery.tier.level) }
    val levelUpScale = remember { Animatable(1f) }
    LaunchedEffect(mastery.tier.level) {
        if (mastery.tier.level > previousTierLevel && animationsAllowed) {
            levelUpScale.snapTo(0.85f)
            levelUpScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 700
                    0.85f at 0
                    1.08f at 360
                    1.0f at 700
                }
            )
        } else {
            levelUpScale.snapTo(1f)
        }
        previousTierLevel = mastery.tier.level
    }

    val targetProgress = if (mastery.tier == HabitMasteryTier.IDENTITY) {
        1f
    } else {
        mastery.progressToNext.coerceIn(0.06f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = if (animationsAllowed) 520 else 0),
        label = "emblem_progress"
    )

    // Sv.5 yavas 20 sn/tur sweep-gradient hale (cizim fazinda okunur)
    val runHalo = animationsAllowed && allowContinuousAnimation && mastery.tier == HabitMasteryTier.IDENTITY
    val haloTransition = if (runHalo) {
        rememberInfiniteTransition(label = "sv5_emblem_halo")
    } else {
        null
    }
    val haloAngleState = if (haloTransition != null) {
        haloTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 20_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sv5_halo_angle"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val innerBg = when (mastery.tier) {
        HabitMasteryTier.SEED -> colorScheme.surfaceContainerHigh
        HabitMasteryTier.SPROUT -> MotionAndColorUtils.blend(colorScheme.surfaceContainerHigh, palette.accentBarColor, 0.14f)
        HabitMasteryTier.ROOT -> colorScheme.primaryContainer.copy(alpha = 0.78f)
        HabitMasteryTier.TRUNK -> MotionAndColorUtils.blend(colorScheme.primaryContainer, palette.accentBarColor, 0.24f)
        HabitMasteryTier.IDENTITY -> palette.accentBarColor
    }
    val emblemStrokeColor = MotionAndColorUtils.ensureReadableForeground(
        preferred = if (mastery.tier == HabitMasteryTier.IDENTITY) {
            colorScheme.onPrimary
        } else {
            palette.accentBarColor
        },
        background = innerBg,
        colorScheme = colorScheme,
        minRatio = 4.5f
    )
    val ringColor = if (isCompletedToday || mastery.tier.level >= HabitMasteryTier.ROOT.level) {
        palette.accentBarColor
    } else {
        colorScheme.primary
    }
    val ringTrackColor = colorScheme.outlineVariant.copy(alpha = 0.55f)
    val haloColors = remember(colorScheme) {
        listOf(
            colorScheme.primary.copy(alpha = 0.10f),
            colorScheme.tertiary.copy(alpha = 0.45f),
            colorScheme.primary.copy(alpha = 0.65f),
            colorScheme.tertiary.copy(alpha = 0.20f),
            colorScheme.primary.copy(alpha = 0.10f)
        )
    }

    val interactiveMod = if (onClick != null || onLongClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .combinedClickable(
                onClickLabel = "Kademe önizlemesini aç",
                onLongClickLabel = "Seviye Vitrini ekranını aç",
                onClick = { onClick?.invoke() },
                onLongClick = onLongClick
            )
    } else {
        Modifier
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(interactiveMod)
            .semantics {
                contentDescription = "Sv.${mastery.tier.level} ${mastery.tier.title} amblemi"
            }
            .testTag("habit_mastery_emblem_${mastery.tier.level}")
    ) {
        val safeVisualSize = visualSize.coerceAtLeast(0.dp)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(safeVisualSize)
                .graphicsLayer {
                    val s = levelUpScale.value
                    scaleX = s
                    scaleY = s
                }
        ) {
            // Halka + Sv.5 sweep-gradient hale
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val ringStroke = 2.5.dp.toPx()
                val inset = ringStroke / 2f + 1.dp.toPx()
                val arcSize = Size(
                    (size.width - inset * 2f).coerceAtLeast(1f),
                    (size.height - inset * 2f).coerceAtLeast(1f)
                )
                val arcTopLeft = Offset(inset, inset)

                // Sv.5 yavas donen sweep-gradient hale
                if (mastery.tier == HabitMasteryTier.IDENTITY) {
                    val angle = haloAngleState.value
                    rotate(degrees = angle) {
                        drawCircle(
                            brush = Brush.sweepGradient(colors = haloColors),
                            radius = (size.minDimension / 2f).coerceAtLeast(1f),
                            style = Stroke(width = 3.2.dp.toPx())
                        )
                    }
                }

                // Ic dairesel zemin
                val innerRadius = ((size.minDimension / 2f) - ringStroke - 1.5.dp.toPx()).coerceAtLeast(1f)
                drawCircle(
                    color = innerBg,
                    radius = innerRadius
                )

                // Ilerleme halkasi arka izi
                drawArc(
                    color = ringTrackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                )

                // Ilerleme halkasi dolgusu
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                )
            }

            // Seviye ozel vektor amblem (crossfade gecisli)
            AnimatedContent(
                targetState = mastery.tier,
                transitionSpec = {
                    if (animationsAllowed) {
                        fadeIn(tween(320)) togetherWith fadeOut(tween(240))
                    } else {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    }
                },
                label = "emblem_tier_crossfade"
            ) { tier ->
                Canvas(
                    modifier = Modifier
                        .size((safeVisualSize * 0.56f).coerceAtLeast(0.dp))
                ) {
                    drawMasteryTierGlyph(
                        tier = tier,
                        color = emblemStrokeColor,
                        accent = if (tier == HabitMasteryTier.IDENTITY) colorScheme.onPrimary else colorScheme.tertiary
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawMasteryTierGlyph(
    tier: HabitMasteryTier,
    color: Color,
    accent: Color
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val strokeW = (w * 0.095f).coerceAtLeast(1.6.dp.toPx())
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (tier) {
        HabitMasteryTier.SEED -> {
            // Tohum: zarif damla/tohum formu + merkez nokta
            val seedPath = Path().apply {
                moveTo(cx, h * 0.16f)
                cubicTo(w * 0.78f, h * 0.42f, w * 0.78f, h * 0.78f, cx, h * 0.84f)
                cubicTo(w * 0.22f, h * 0.78f, w * 0.22f, h * 0.42f, cx, h * 0.16f)
                close()
            }
            drawPath(seedPath, color = color.copy(alpha = 0.22f))
            drawPath(seedPath, color = color, style = stroke)
            drawCircle(color = color, radius = w * 0.09f, center = Offset(cx, h * 0.58f))
        }

        HabitMasteryTier.SPROUT -> {
            // Filiz: govde + iki simetrik yukselen yaprak
            drawLine(
                color = color,
                start = Offset(cx, h * 0.84f),
                end = Offset(cx, h * 0.40f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            val leftLeaf = Path().apply {
                moveTo(cx, h * 0.56f)
                quadraticTo(w * 0.16f, h * 0.52f, w * 0.20f, h * 0.24f)
                quadraticTo(w * 0.46f, h * 0.26f, cx, h * 0.52f)
            }
            val rightLeaf = Path().apply {
                moveTo(cx, h * 0.48f)
                quadraticTo(w * 0.84f, h * 0.44f, w * 0.80f, h * 0.18f)
                quadraticTo(w * 0.54f, h * 0.20f, cx, h * 0.44f)
            }
            drawPath(leftLeaf, color = color.copy(alpha = 0.22f))
            drawPath(rightLeaf, color = color.copy(alpha = 0.22f))
            drawPath(leftLeaf, color = color, style = stroke)
            drawPath(rightLeaf, color = color, style = stroke)
        }

        HabitMasteryTier.ROOT -> {
            // Kok: yukarida yaprakli filiz, altta toprak cizgisi ve 3 dalli kok
            drawLine(
                color = color,
                start = Offset(cx, h * 0.58f),
                end = Offset(cx, h * 0.24f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            // Ust iki yaprak
            val lLeaf = Path().apply {
                moveTo(cx, h * 0.36f)
                quadraticTo(w * 0.22f, h * 0.34f, w * 0.24f, h * 0.14f)
                quadraticTo(w * 0.46f, h * 0.16f, cx, h * 0.32f)
            }
            val rLeaf = Path().apply {
                moveTo(cx, h * 0.36f)
                quadraticTo(w * 0.78f, h * 0.34f, w * 0.76f, h * 0.14f)
                quadraticTo(w * 0.54f, h * 0.16f, cx, h * 0.32f)
            }
            drawPath(lLeaf, color = color, style = stroke)
            drawPath(rLeaf, color = color, style = stroke)
            // Toprak cizgisi
            drawLine(
                color = color.copy(alpha = 0.55f),
                start = Offset(w * 0.18f, h * 0.58f),
                end = Offset(w * 0.82f, h * 0.58f),
                strokeWidth = strokeW * 0.8f,
                cap = StrokeCap.Round
            )
            // Uc kok dali
            drawLine(color, Offset(cx, h * 0.58f), Offset(cx, h * 0.88f), strokeW, StrokeCap.Round)
            drawLine(color, Offset(cx, h * 0.62f), Offset(w * 0.26f, h * 0.84f), strokeW * 0.9f, StrokeCap.Round)
            drawLine(color, Offset(cx, h * 0.62f), Offset(w * 0.74f, h * 0.84f), strokeW * 0.9f, StrokeCap.Round)
        }

        HabitMasteryTier.TRUNK -> {
            // Govde: guclu govde + yukari acilan 3 dal + tac yayi
            drawLine(color, Offset(cx, h * 0.86f), Offset(cx, h * 0.38f), strokeW * 1.25f, StrokeCap.Round)
            drawLine(color, Offset(cx, h * 0.56f), Offset(w * 0.28f, h * 0.32f), strokeW, StrokeCap.Round)
            drawLine(color, Offset(cx, h * 0.52f), Offset(w * 0.72f, h * 0.28f), strokeW, StrokeCap.Round)
            // Dallarin ucundaki dengeli kubbe/yaprak taci
            val canopy = Path().apply {
                moveTo(w * 0.18f, h * 0.42f)
                cubicTo(w * 0.16f, h * 0.12f, w * 0.84f, h * 0.12f, w * 0.82f, h * 0.42f)
            }
            drawPath(canopy, color = color.copy(alpha = 0.16f))
            drawPath(canopy, color = color, style = stroke)
            // Taban kok denge cizgisi
            drawLine(color, Offset(w * 0.34f, h * 0.86f), Offset(w * 0.66f, h * 0.86f), strokeW, StrokeCap.Round)
        }

        HabitMasteryTier.IDENTITY -> {
            // Kimlik: zarif tac / lotus yaprak amblemi + ustte kucuk 4 uclu yildiz
            val crown = Path().apply {
                moveTo(w * 0.18f, h * 0.76f)
                lineTo(w * 0.14f, h * 0.44f)
                lineTo(w * 0.36f, h * 0.58f)
                lineTo(cx, h * 0.34f)
                lineTo(w * 0.64f, h * 0.58f)
                lineTo(w * 0.86f, h * 0.44f)
                lineTo(w * 0.82f, h * 0.76f)
                close()
            }
            drawPath(crown, color = color.copy(alpha = 0.24f))
            drawPath(crown, color = color, style = stroke)

            // Taban cizgisi
            drawLine(color, Offset(w * 0.22f, h * 0.86f), Offset(w * 0.78f, h * 0.86f), strokeW, StrokeCap.Round)

            // Ustte kucuk 4 uclu yildiz
            val sy = h * 0.16f
            val sr = w * 0.11f
            val star = Path().apply {
                moveTo(cx, sy - sr)
                lineTo(cx + sr * 0.34f, sy - sr * 0.34f)
                lineTo(cx + sr, sy)
                lineTo(cx + sr * 0.34f, sy + sr * 0.34f)
                lineTo(cx, sy + sr)
                lineTo(cx - sr * 0.34f, sy + sr * 0.34f)
                lineTo(cx - sr, sy)
                lineTo(cx - sr * 0.34f, sy - sr * 0.34f)
                close()
            }
            drawPath(star, color = accent)
        }
    }
}

/**
 * 5 segmentli ustalik basamagi (4dp yukseklik, 3dp aralik) + yaninda kisa etiket
 * Orn: "Kök · Gövde'ye 7 gün" veya "Kimlik · Zirve"
 */
@Composable
fun HabitMasteryLadderRow(
    mastery: HabitMasteryInfo,
    palette: HabitMasteryCardPalette,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val fillColor = palette.accentBarColor
    val ladderLabel = remember(mastery.tier, mastery.nextTier, mastery.accumulatedDays, mastery.daysToNextTier) {
        val next = mastery.nextTier
        if (next == null) {
            "${mastery.tier.title} · Zirve"
        } else {
            val remaining = if (mastery.daysToNextTier > 0) {
                mastery.daysToNextTier
            } else {
                ceil((next.minAccumulatedDays - mastery.accumulatedDays).coerceAtLeast(1.0)).toInt()
            }
            "${mastery.tier.title} · ${nextTierDativeLabel(next)} $remaining gün"
        }
    }

    Row(
        modifier = modifier.testTag("habit_mastery_ladder_${mastery.tier.level}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val currentIdx = mastery.tier.level - 1
            repeat(5) { idx ->
                val fillFraction = when {
                    mastery.tier == HabitMasteryTier.IDENTITY -> 1f
                    idx < currentIdx -> 1f
                    idx == currentIdx -> mastery.progressToNext.coerceIn(0.18f, 1f)
                    else -> 0f
                }
                Canvas(
                    modifier = Modifier
                        .width(10.dp)
                        .height(4.dp)
                ) {
                    val cr = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = trackColor,
                        cornerRadius = cr
                    )
                    if (fillFraction > 0f && size.width > 0f && size.height > 0f) {
                        drawRoundRect(
                            color = fillColor,
                            size = Size(
                                (size.width * fillFraction).coerceAtLeast(0f),
                                size.height.coerceAtLeast(0f)
                            ),
                            cornerRadius = cr
                        )
                    }
                }
            }
        }

        Text(
            text = ladderLabel,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

fun nextTierDativeLabel(tier: HabitMasteryTier): String = when (tier) {
    HabitMasteryTier.SEED -> "Tohum'a"
    HabitMasteryTier.SPROUT -> "Filiz'e"
    HabitMasteryTier.ROOT -> "Kök'e"
    HabitMasteryTier.TRUNK -> "Gövde'ye"
    HabitMasteryTier.IDENTITY -> "Kimlik'e"
}

/**
 * Son 7 gunun mini nokta seridi:
 * - FULL / AVOIDED: dolu tema rengi
 * - TWO_MINUTE: yari dolu (alt yarim daire)
 * - bos / kacirilan: ici bos halka
 */
@Composable
fun HabitLast7DaysMiniDots(
    chainCells: List<ChainDayCell>,
    accentColor: Color,
    emptyStrokeColor: Color,
    modifier: Modifier = Modifier
) {
    val last7 = remember(chainCells) {
        val tail = chainCells.takeLast(7)
        if (tail.size >= 7) tail
        else List(7 - tail.size) { null } + tail
    }
    Row(
        modifier = modifier.testTag("habit_last7_mini_dots"),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        last7.forEach { cell ->
            val state = cell?.state ?: ChainCellState.EMPTY
            Canvas(modifier = Modifier.size(6.dp)) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val r = (size.minDimension / 2f).coerceAtLeast(1f)
                when (state) {
                    ChainCellState.COMPLETED_FULL, ChainCellState.AVOIDED -> {
                        drawCircle(color = accentColor, radius = r)
                    }
                    ChainCellState.COMPLETED_TWO_MIN -> {
                        drawCircle(
                            color = accentColor,
                            radius = (r - 0.6.dp.toPx()).coerceAtLeast(0.5f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = 90f,
                            sweepAngle = 180f,
                            useCenter = true
                        )
                    }
                    else -> {
                        drawCircle(
                            color = emptyStrokeColor,
                            radius = (r - 0.6.dp.toPx()).coerceAtLeast(0.5f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}
