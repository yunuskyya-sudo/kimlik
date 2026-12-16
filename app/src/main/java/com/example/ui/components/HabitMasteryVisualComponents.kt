package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.preferences.HabitVisualStyle
import com.example.domain.model.ChainCellState
import com.example.domain.model.ChainDayCell
import com.example.domain.model.HabitMasteryInfo
import com.example.domain.model.HabitMasteryTier
import kotlin.math.PI
import kotlin.math.cos

private val RingEase = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/**
 * 60dp ozel aliskanlik ustalik amblemi:
 * - r = 25dp, 3dp kalinliginda yuvarlak uclu ilerleme halkasi (1.2 sn'de dolar)
 * - Ortada 42dp dairesel zemin ve 24dp tarza+seviyeye ozel SVG amblem simgesi
 * - Sv.5 Kimlik kademesinde disarida 6 sn donen sweep-gradient hale
 * - En az 48dp dokunma alani; dokunma -> kademe onizleme, uzun basma -> Seviye Vitrini
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitMasteryEmblem(
    mastery: HabitMasteryInfo,
    palette: HabitMasteryCardPalette,
    isCompletedToday: Boolean,
    modifier: Modifier = Modifier,
    visualStyle: HabitVisualStyle = HabitVisualStyle.TREE,
    visualSize: Dp = 60.dp,
    allowContinuousAnimation: Boolean = true,
    overrideAnimationsAllowed: Boolean? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val animationsAllowed = rememberAnimationsAllowed(overrideAllowed = overrideAnimationsAllowed)
    val colorScheme = MaterialTheme.colorScheme

    // Seviye atlama olcek gecisi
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
        mastery.progressToNext.coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(
            durationMillis = if (animationsAllowed) 1200 else 0,
            easing = RingEase
        ),
        label = "emblem_progress"
    )

    // Sv.5 6 sn/tur sweep-gradient hale
    val runContinuous = animationsAllowed && allowContinuousAnimation
    val haloTransition = if (runContinuous && (mastery.tier == HabitMasteryTier.IDENTITY || mastery.tier == HabitMasteryTier.SEED)) {
        rememberInfiniteTransition(label = "emblem_anim_${mastery.tier.level}")
    } else {
        null
    }
    val haloAngleState = if (haloTransition != null && mastery.tier == HabitMasteryTier.IDENTITY) {
        haloTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sv5_halo_angle"
        )
    } else {
        remember { mutableStateOf(0f) }
    }
    val pulsePhaseState = if (haloTransition != null && mastery.tier == HabitMasteryTier.SEED) {
        haloTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sv1_pulse"
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }

    val ringTrackColor = colorScheme.outlineVariant.copy(alpha = 0.28f)
    val haloStops = remember(colorScheme) {
        arrayOf(
            0.00f to Color.Transparent,
            0.18f to colorScheme.tertiary,
            0.35f to Color.Transparent,
            0.55f to colorScheme.primary,
            0.70f to Color.Transparent,
            1.00f to Color.Transparent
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
                contentDescription = "${mastery.tier.title} amblemi"
            }
            .testTag("habit_mastery_emblem_${mastery.tier.level}")
    ) {
        val safeVisualSize = visualSize.coerceAtLeast(0.dp)
        val scaleRatio = if (safeVisualSize.value > 0f) (safeVisualSize.value / 60f) else 0f
        val innerCircleSize = (42.dp * scaleRatio).coerceAtLeast(0.dp)
        val innerShadowElevation = when {
            mastery.tier.level >= 4 -> 9.dp
            mastery.tier.level == 3 -> 5.dp
            else -> 0.dp
        }
        val seedPulseScale = if (runContinuous && mastery.tier == HabitMasteryTier.SEED) {
            1f + 0.06f * (0.5f - 0.5f * cos(pulsePhaseState.value * 2f * PI.toFloat()))
        } else {
            1f
        }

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
            // Halka + Sv.5 sweep-gradient hale + 42dp ic daire zemini
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val s = (size.minDimension / 60f).coerceAtLeast(0f)
                val ringStroke = (3f * s).coerceAtLeast(1f)
                val ringRadius = (25f * s).coerceAtLeast(1f)
                val arcSize = Size((ringRadius * 2f).coerceAtLeast(1f), (ringRadius * 2f).coerceAtLeast(1f))
                val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)

                // Sv.5 dis donen hale (r ~ 29.5dp)
                if (mastery.tier == HabitMasteryTier.IDENTITY) {
                    val haloRadius = (29.5f * s).coerceAtLeast(1f)
                    val haloStroke = (3.5f * s).coerceAtLeast(1f)
                    rotate(degrees = haloAngleState.value, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(colorStops = haloStops, center = center),
                            radius = haloRadius,
                            style = Stroke(width = haloStroke)
                        )
                    }
                }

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
                if (animatedProgress > 0f) {
                    drawArc(
                        color = palette.ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                    )
                }
            }

            // Ortada 42dp dairesel amblem kapsulu + 24dp SVG simge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(innerCircleSize)
                    .graphicsLayer {
                        scaleX = seedPulseScale
                        scaleY = seedPulseScale
                    }
                    .then(
                        if (innerShadowElevation > 0.dp) {
                            Modifier.shadow(
                                elevation = innerShadowElevation,
                                shape = CircleShape,
                                clip = false,
                                ambientColor = palette.glowColor.copy(alpha = 0.45f),
                                spotColor = palette.glowColor.copy(alpha = 0.45f)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(CircleShape)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.width <= 1f || size.height <= 1f) return@Canvas
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(palette.emblemBgStart, palette.emblemBgEnd),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                }

                AnimatedContent(
                    targetState = mastery.tier to visualStyle,
                    transitionSpec = {
                        if (animationsAllowed) {
                            fadeIn(tween(260)) togetherWith fadeOut(tween(200))
                        } else {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        }
                    },
                    label = "emblem_tier_crossfade"
                ) { (tier, style) ->
                    HabitTierEmblemIcon(
                        style = style,
                        tier = tier,
                        iconColor = palette.emblemIconColor,
                        animationsEnabled = runContinuous,
                        iconSize = (24.dp * scaleRatio).coerceAtLeast(0.dp)
                    )
                }
            }
        }
    }
}

/**
 * 5 segmentli seviye merdiveni: 4 dp yukseklik, 3 dp bosluk, tam genislik.
 */
@Composable
fun HabitMasteryLadderRow(
    mastery: HabitMasteryInfo,
    palette: HabitMasteryCardPalette,
    modifier: Modifier = Modifier
) {
    val currentLevel = mastery.tier.level
    val fillBrush = remember(palette.ladderStartColor, palette.ladderEndColor) {
        Brush.horizontalGradient(listOf(palette.ladderStartColor, palette.ladderEndColor))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("habit_mastery_ladder_${mastery.tier.level}"),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (segment in 1..5) {
            val fillFraction = when {
                segment < currentLevel -> 1f
                segment == currentLevel -> {
                    if (currentLevel == 5) 1f else mastery.progressToNext.coerceIn(0f, 1f)
                }
                else -> 0f
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
            ) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                val cr = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = palette.ladderTrackColor,
                    cornerRadius = cr
                )
                if (fillFraction > 0f) {
                    drawRoundRect(
                        brush = fillBrush,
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
}

/**
 * Son 7 gunun 7 dp noktali mini seridi:
 * - yapildi (FULL / AVOIDED): dolu
 * - 2 dk (TWO_MINUTE): yari dolu
 * - kacirildi / bos: ici bos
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
            Canvas(modifier = Modifier.size(7.dp)) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val r = (size.minDimension / 2f).coerceAtLeast(1f)
                val strokePx = 1.5.dp.toPx()
                when (state) {
                    ChainCellState.COMPLETED_FULL, ChainCellState.AVOIDED -> {
                        drawCircle(color = accentColor, radius = r)
                    }
                    ChainCellState.COMPLETED_TWO_MIN -> {
                        drawCircle(
                            color = accentColor,
                            radius = (r - strokePx * 0.5f).coerceAtLeast(0.5f),
                            style = Stroke(width = strokePx)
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
                            radius = (r - strokePx * 0.5f).coerceAtLeast(0.5f),
                            style = Stroke(width = strokePx)
                        )
                    }
                }
            }
        }
    }
}

fun nextTierDativeLabel(tier: HabitMasteryTier): String = when (tier) {
    HabitMasteryTier.SEED -> "Tohum'a"
    HabitMasteryTier.SPROUT -> "Filiz'e"
    HabitMasteryTier.ROOT -> "Kök'e"
    HabitMasteryTier.TRUNK -> "Gövde'ye"
    HabitMasteryTier.IDENTITY -> "Kimlik'e"
}
