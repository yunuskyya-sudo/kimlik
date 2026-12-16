package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.HabitMasteryInfo
import com.example.domain.model.HabitMasteryTier
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * %100 MaterialTheme.colorScheme tabanli, sifir sabit hex renkli 5 kademeli
 * aliskanlik ustalik gorsel paleti (yalnizca beyaz pariltilar/sheen/twk haric).
 */
data class HabitMasteryCardPalette(
    val containerColor: Color,
    val containerAccentColor: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val borderColor: Color,
    val borderEndColor: Color,
    val borderWidthDp: Float,
    val accentBarColor: Color,
    val leftStripWidthDp: Float,
    val badgeBg: Color,
    val badgeFg: Color,
    val glowColor: Color,
    val hasInnerGlow: Boolean,
    val hasBreathingGlow: Boolean,
    val hasMetallicSheen: Boolean,
    val hasStarEmblem: Boolean,
    val isDarkSurface: Boolean,
    val badgeEndBg: Color = badgeBg,
    val nextTargetColor: Color = subtitleColor,
    val ringColor: Color = accentBarColor,
    val emblemBgStart: Color = badgeBg,
    val emblemBgEnd: Color = badgeBg,
    val emblemIconColor: Color = badgeFg,
    val ladderTrackColor: Color = subtitleColor.copy(alpha = 0.22f),
    val ladderStartColor: Color = accentBarColor,
    val ladderEndColor: Color = accentBarColor
)

/**
 * Test edilebilir saf fonksiyon: secili ColorScheme uzerinden 5 kademe paletini uretir.
 * Sabit hex kullanmaz; her tema ve acik/koyu modda >= 4.5:1 metin kontrasti saglar.
 */
fun computeHabitMasteryPalette(
    tier: HabitMasteryTier,
    isBad: Boolean,
    isNoToday: Boolean,
    cardStyle: CardDesignStyle,
    colorScheme: ColorScheme,
    isYesToday: Boolean = false
): HabitMasteryCardPalette {
    val isDark = MotionAndColorUtils.isDarkScheme(colorScheme)
    val baseSurface = when (cardStyle) {
        CardDesignStyle.CRISP_OUTLINED -> colorScheme.surfaceContainerLowest
        CardDesignStyle.TONAL_LAYERED -> colorScheme.surfaceContainer
        else -> colorScheme.surfaceContainer
    }
    val primaryRole = if (isBad) colorScheme.secondary else colorScheme.primary
    val tertiaryRole = colorScheme.tertiary

    val (containerBase, containerAccent) = when (tier) {
        HabitMasteryTier.SEED -> {
            val base = if (isYesToday) {
                MotionAndColorUtils.blend(baseSurface, primaryRole, 0.03f)
            } else {
                baseSurface
            }
            base to base
        }
        HabitMasteryTier.SPROUT -> {
            val base = MotionAndColorUtils.blend(baseSurface, primaryRole, 0.06f)
            base to base
        }
        HabitMasteryTier.ROOT -> {
            val base = MotionAndColorUtils.blend(baseSurface, primaryRole, 0.10f)
            base to MotionAndColorUtils.blend(baseSurface, primaryRole, 0.07f)
        }
        HabitMasteryTier.TRUNK -> {
            val base = MotionAndColorUtils.blend(baseSurface, primaryRole, 0.14f)
            base to MotionAndColorUtils.blend(baseSurface, tertiaryRole, 0.09f)
        }
        HabitMasteryTier.IDENTITY -> MotionAndColorUtils.metallicSurfaceStops(
            primary = primaryRole,
            tertiary = tertiaryRole,
            surface = baseSurface,
            isDark = isDark
        )
    }

    fun ensureReadableOnBoth(preferred: Color): Color {
        val minPreferred = minOf(
            MotionAndColorUtils.contrastRatio(preferred, containerBase),
            MotionAndColorUtils.contrastRatio(preferred, containerAccent)
        )
        if (minPreferred >= 4.5f) return preferred

        val candidates = listOf(
            colorScheme.onSurface,
            colorScheme.onPrimaryContainer,
            colorScheme.inverseOnSurface,
            Color.Black,
            Color.White
        )
        val passing = candidates.firstOrNull { candidate ->
            MotionAndColorUtils.contrastRatio(candidate, containerBase) >= 4.5f &&
                MotionAndColorUtils.contrastRatio(candidate, containerAccent) >= 4.5f
        }
        return passing ?: candidates.maxBy { candidate ->
            minOf(
                MotionAndColorUtils.contrastRatio(candidate, containerBase),
                MotionAndColorUtils.contrastRatio(candidate, containerAccent)
            )
        }
    }

    fun ensureReadableOnPair(preferred: Color, bgA: Color, bgB: Color): Color {
        val candidates = listOf(
            preferred,
            colorScheme.onPrimary,
            colorScheme.onPrimaryContainer,
            colorScheme.onSurface,
            colorScheme.inverseOnSurface,
            Color.Black,
            Color.White
        )
        val passing = candidates.firstOrNull { c ->
            MotionAndColorUtils.contrastRatio(c, bgA) >= 4.5f &&
                MotionAndColorUtils.contrastRatio(c, bgB) >= 4.5f
        }
        return passing ?: candidates.maxBy { c ->
            minOf(
                MotionAndColorUtils.contrastRatio(c, bgA),
                MotionAndColorUtils.contrastRatio(c, bgB)
            )
        }
    }

    val titleColor = ensureReadableOnBoth(colorScheme.onSurface)
    val subtitleColor = ensureReadableOnBoth(colorScheme.onSurfaceVariant)
    val nextTargetColor = if (tier == HabitMasteryTier.IDENTITY) {
        ensureReadableOnBoth(MotionAndColorUtils.blend(tertiaryRole, colorScheme.onSurface, if (isDark) 0.55f else 0.72f))
    } else {
        subtitleColor
    }

    val borderStart = when (tier) {
        HabitMasteryTier.SEED -> colorScheme.outlineVariant
        HabitMasteryTier.SPROUT -> primaryRole.copy(alpha = 0.55f)
        HabitMasteryTier.ROOT -> primaryRole.copy(alpha = 0.78f)
        HabitMasteryTier.TRUNK -> primaryRole
        HabitMasteryTier.IDENTITY -> primaryRole
    }
    val borderEnd = when (tier) {
        HabitMasteryTier.SPROUT, HabitMasteryTier.ROOT,
        HabitMasteryTier.TRUNK, HabitMasteryTier.IDENTITY -> tertiaryRole
        else -> borderStart
    }
    val borderWidth = if (tier.level >= HabitMasteryTier.TRUNK.level) 2f else 1.5f

    val chipNeutral = colorScheme.surfaceContainerHigh
    val badgeBg = when (tier) {
        HabitMasteryTier.SEED -> chipNeutral
        HabitMasteryTier.SPROUT -> MotionAndColorUtils.blend(chipNeutral, primaryRole, 0.16f)
        HabitMasteryTier.ROOT -> MotionAndColorUtils.blend(baseSurface, primaryRole, 0.42f)
        HabitMasteryTier.TRUNK -> MotionAndColorUtils.blend(baseSurface, primaryRole, 0.58f)
        HabitMasteryTier.IDENTITY -> if (isDark) {
            MotionAndColorUtils.blend(primaryRole, Color.White, 0.35f)
        } else {
            MotionAndColorUtils.shiftLightness(primaryRole, -0.14f)
        }
    }
    val badgeEndBg = if (tier == HabitMasteryTier.IDENTITY) {
        if (isDark) {
            MotionAndColorUtils.blend(tertiaryRole, Color.White, 0.40f)
        } else {
            MotionAndColorUtils.shiftLightness(tertiaryRole, -0.16f)
        }
    } else {
        badgeBg
    }
    val preferredBadgeFg = when (tier) {
        HabitMasteryTier.SEED -> colorScheme.onSurfaceVariant
        HabitMasteryTier.SPROUT -> colorScheme.onSurface
        HabitMasteryTier.ROOT, HabitMasteryTier.TRUNK -> colorScheme.onPrimary
        HabitMasteryTier.IDENTITY -> if (isDark) colorScheme.surface else Color.White
    }
    val badgeFg = ensureReadableOnPair(preferredBadgeFg, badgeBg, badgeEndBg)

    val emblemNeutral = colorScheme.surfaceContainerHigh
    val emblemBgStart = when (tier) {
        HabitMasteryTier.SEED -> emblemNeutral
        HabitMasteryTier.SPROUT -> MotionAndColorUtils.blend(emblemNeutral, primaryRole, 0.22f)
        HabitMasteryTier.ROOT -> MotionAndColorUtils.blend(emblemNeutral, primaryRole, 0.32f)
        HabitMasteryTier.TRUNK -> MotionAndColorUtils.blend(emblemNeutral, primaryRole, 0.45f)
        HabitMasteryTier.IDENTITY -> if (isDark) {
            MotionAndColorUtils.blend(primaryRole, Color.White, 0.38f)
        } else {
            MotionAndColorUtils.shiftLightness(primaryRole, -0.05f)
        }
    }
    val emblemBgEnd = if (tier == HabitMasteryTier.IDENTITY) {
        if (isDark) {
            MotionAndColorUtils.blend(primaryRole, Color.White, 0.16f)
        } else {
            MotionAndColorUtils.shiftLightness(primaryRole, -0.22f)
        }
    } else {
        emblemBgStart
    }
    val preferredEmblemFg = when (tier) {
        HabitMasteryTier.SEED -> colorScheme.onSurfaceVariant
        HabitMasteryTier.IDENTITY -> if (isDark) colorScheme.surface else Color.White
        else -> colorScheme.onSurface
    }
    val emblemIconColor = ensureReadableOnPair(preferredEmblemFg, emblemBgStart, emblemBgEnd)

    // Not: isNoToday kartin tamamini asla kirmiziya boyamaz
    val accentBar = when {
        tier == HabitMasteryTier.SEED && isYesToday -> primaryRole
        tier == HabitMasteryTier.SEED -> colorScheme.outlineVariant
        else -> primaryRole
    }

    return HabitMasteryCardPalette(
        containerColor = containerBase,
        containerAccentColor = containerAccent,
        titleColor = titleColor,
        subtitleColor = subtitleColor,
        borderColor = borderStart,
        borderEndColor = borderEnd,
        borderWidthDp = borderWidth,
        accentBarColor = accentBar,
        leftStripWidthDp = 0f,
        badgeBg = badgeBg,
        badgeFg = badgeFg,
        glowColor = primaryRole,
        hasInnerGlow = tier.level >= HabitMasteryTier.ROOT.level,
        hasBreathingGlow = tier.level >= HabitMasteryTier.ROOT.level,
        hasMetallicSheen = tier == HabitMasteryTier.IDENTITY,
        hasStarEmblem = tier == HabitMasteryTier.IDENTITY,
        isDarkSurface = isDark,
        badgeEndBg = badgeEndBg,
        nextTargetColor = nextTargetColor,
        ringColor = if (tier == HabitMasteryTier.IDENTITY) tertiaryRole else primaryRole,
        emblemBgStart = emblemBgStart,
        emblemBgEnd = emblemBgEnd,
        emblemIconColor = emblemIconColor,
        ladderTrackColor = colorScheme.outlineVariant.copy(alpha = 0.36f),
        ladderStartColor = primaryRole,
        ladderEndColor = if (tier == HabitMasteryTier.IDENTITY) tertiaryRole else primaryRole
    )
}

@Composable
fun resolveHabitMasteryPalette(
    tier: HabitMasteryTier,
    isBad: Boolean,
    isNoToday: Boolean,
    cardStyle: CardDesignStyle,
    isYesToday: Boolean = false
): HabitMasteryCardPalette {
    val scheme = MaterialTheme.colorScheme
    return remember(tier, isBad, isNoToday, cardStyle, scheme, isYesToday) {
        computeHabitMasteryPalette(
            tier = tier,
            isBad = isBad,
            isNoToday = isNoToday,
            cardStyle = cardStyle,
            colorScheme = scheme,
            isYesToday = isYesToday
        )
    }
}

/**
 * 5 kademeli dis donen sweep-gradient cerceve + ic kart yuzeyi + kademe efektleri (nefes, parcacik, sheen, yildiz).
 * - Dis cerceve kalinligi Sv.1-3: 1.5dp, Sv.4-5: 2dp; tur sureleri: 14s, 10s, 8s, 7s, 9s.
 * - "Animasyonlari azalt" / guc tasarrufu / arka plan / >3 kart durumunda surekli animasyonlar durur ve statik kalir.
 */
fun Modifier.habitMasteryCardSurface(
    palette: HabitMasteryCardPalette,
    tier: HabitMasteryTier,
    cornerRadius: Dp = 22.dp,
    isHighlighted: Boolean = false,
    allowContinuousAnimation: Boolean = true,
    overrideAnimationsAllowed: Boolean? = null
): Modifier = composed {
    val systemAnimAllowed = rememberAnimationsAllowed(overrideAllowed = overrideAnimationsAllowed)
    val shouldAnimate = systemAnimAllowed && allowContinuousAnimation

    val transition = if (shouldAnimate) {
        rememberInfiniteTransition(label = "habit_mastery_${tier.level}")
    } else {
        null
    }

    val spinDurationMs = when (tier) {
        HabitMasteryTier.SEED -> 14_000
        HabitMasteryTier.SPROUT -> 10_000
        HabitMasteryTier.ROOT -> 8_000
        HabitMasteryTier.TRUNK -> 7_000
        HabitMasteryTier.IDENTITY -> 9_000
    }
    val spinAngleState = if (transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = spinDurationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "border_spin"
        )
    } else {
        remember { mutableStateOf(42f) }
    }

    // Kok+: 4.5 sn nefes alan ust-sol isilti
    val breathState = if (transition != null && palette.hasBreathingGlow) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2250, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mastery_breath"
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }

    // Filiz & Govde: yukselip kaybolan kucuk 4dp parcaciklar (6 sn dongu)
    val motePhaseState = if (transition != null && (tier == HabitMasteryTier.SPROUT || tier == HabitMasteryTier.TRUNK)) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "mastery_motes"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    // Kimlik: 5.5 sn capraz beyaz parlama + 2.8 sn 4-uclu yildizlar
    val sheenPhaseState = if (transition != null && palette.hasMetallicSheen) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "mastery_sheen"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val starTwkState = if (transition != null && palette.hasStarEmblem) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "mastery_twk"
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = palette.isDarkSurface

    val outerShadowMod = when {
        tier == HabitMasteryTier.IDENTITY -> Modifier.shadow(
            elevation = 22.dp,
            shape = RoundedCornerShape(cornerRadius),
            clip = false,
            ambientColor = palette.glowColor.copy(alpha = 0.35f),
            spotColor = palette.glowColor.copy(alpha = 0.35f)
        )
        tier == HabitMasteryTier.TRUNK -> Modifier.shadow(
            elevation = 14.dp,
            shape = RoundedCornerShape(cornerRadius),
            clip = false,
            ambientColor = palette.glowColor.copy(alpha = 0.22f),
            spotColor = palette.glowColor.copy(alpha = 0.22f)
        )
        else -> Modifier
    }

    this
        .then(outerShadowMod)
        .clip(RoundedCornerShape(cornerRadius))
        .drawWithCache {
            val outerRadiusPx = cornerRadius.toPx().coerceAtLeast(0f)
            val outerCr = CornerRadius(outerRadiusPx, outerRadiusPx)
            val strokePx = (if (isHighlighted) 2.2.dp.toPx() else palette.borderWidthDp.dp.toPx()).coerceAtLeast(0f)
            val innerW = (size.width - strokePx * 2f).coerceAtLeast(0f)
            val innerH = (size.height - strokePx * 2f).coerceAtLeast(0f)
            val innerRadiusPx = (outerRadiusPx - strokePx).coerceAtLeast(0f)
            val innerCr = CornerRadius(innerRadiusPx, innerRadiusPx)
            val innerClipPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = strokePx,
                        top = strokePx,
                        right = strokePx + innerW,
                        bottom = strokePx + innerH,
                        cornerRadius = innerCr
                    )
                )
            }

            val bgBrush = if (tier == HabitMasteryTier.IDENTITY) {
                Brush.linearGradient(
                    colors = listOf(palette.containerColor, palette.containerAccentColor),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            } else {
                Brush.horizontalGradient(
                    colors = listOf(palette.containerColor, palette.containerAccentColor)
                )
            }

            val p = colorScheme.primary
            val t = colorScheme.tertiary
            val baseTrack = colorScheme.outlineVariant
            val dim = MotionAndColorUtils.blend(colorScheme.surfaceContainerHighest, p, 0.18f)
            val deepBg = MotionAndColorUtils.blend(colorScheme.surfaceContainer, p, 0.30f)
            val brightP = MotionAndColorUtils.blend(p, Color.White, if (isDark) 0.45f else 0.28f)
            val brightT = MotionAndColorUtils.blend(t, Color.White, if (isDark) 0.30f else 0.15f)
            val deepIdentity = MotionAndColorUtils.blend(colorScheme.surfaceContainer, p, 0.45f)

            val spinStops: Array<Pair<Float, Color>> = when (tier) {
                HabitMasteryTier.SEED -> arrayOf(
                    0.00f to baseTrack,
                    0.80f to baseTrack,
                    0.92f to MotionAndColorUtils.blend(baseTrack, p, 0.55f),
                    1.00f to baseTrack
                )
                HabitMasteryTier.SPROUT -> arrayOf(
                    0.00f to dim,
                    0.70f to dim,
                    0.88f to p,
                    0.91f to brightT,
                    0.94f to dim,
                    1.00f to dim
                )
                HabitMasteryTier.ROOT -> arrayOf(
                    0.00f to dim,
                    0.30f to dim,
                    0.44f to p,
                    0.47f to t,
                    0.52f to dim,
                    0.80f to dim,
                    0.94f to p,
                    0.97f to t,
                    1.00f to dim
                )
                HabitMasteryTier.TRUNK -> arrayOf(
                    0.00f to p,
                    0.20f to t,
                    0.40f to deepBg,
                    0.60f to p,
                    0.66f to Color.White,
                    0.72f to t,
                    1.00f to p
                )
                HabitMasteryTier.IDENTITY -> arrayOf(
                    0.00f to brightP,
                    0.06f to p,
                    0.12f to Color.White,
                    0.20f to t,
                    0.45f to deepIdentity,
                    0.70f to p,
                    0.76f to Color.White,
                    0.84f to t,
                    1.00f to brightP
                )
            }
            val spinBrush = if (isHighlighted) {
                Brush.linearGradient(listOf(p, t))
            } else {
                Brush.sweepGradient(
                    colorStops = spinStops,
                    center = Offset(size.width * 0.5f, size.height * 0.5f)
                )
            }
            val starPath = parseSvgPath("M5 0 L6 4 L10 5 L6 6 L5 10 L4 6 L0 5 L4 4 Z")

            onDrawBehind {
                if (size.width <= 1f || size.height <= 1f) return@onDrawBehind

                // 1. Dis donen sweep-gradient cerceve (tam dis kart)
                rotate(degrees = spinAngleState.value, pivot = center) {
                    drawRoundRect(brush = spinBrush, cornerRadius = outerCr)
                }

                // 2. Ic kart arka plani
                drawRoundRect(
                    brush = bgBrush,
                    topLeft = Offset(strokePx, strokePx),
                    size = Size(innerW, innerH),
                    cornerRadius = innerCr
                )

                // 3. Ic efektler (ic karta kirpilir)
                clipPath(innerClipPath) {
                    if (palette.hasBreathingGlow) {
                        val breathAlpha = 0.25f + 0.65f * breathState.value
                        val tintAlpha = (if (isDark) 0.36f else 0.18f) * breathAlpha
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(p.copy(alpha = tintAlpha), Color.Transparent),
                                center = Offset(strokePx, strokePx),
                                radius = (size.maxDimension * 0.78f).coerceAtLeast(1f)
                            )
                        )
                    }

                    // Filiz (5) ve Govde (6) ykselen parcaciklar
                    if (shouldAnimate && (tier == HabitMasteryTier.SPROUT || tier == HabitMasteryTier.TRUNK)) {
                        val count = if (tier == HabitMasteryTier.SPROUT) 5 else 6
                        val basePhase = motePhaseState.value
                        val moteR = 2.dp.toPx()
                        for (k in 0 until count) {
                            val offsetFrac = (k * 1.1f) / 6f
                            val localT = (basePhase + offsetFrac) % 1f
                            val alpha = when {
                                localT < 0.15f -> (localT / 0.15f) * 0.8f
                                else -> ((1f - localT) / 0.85f) * 0.8f
                            }.coerceIn(0f, 0.8f)
                            val xNorm = if (tier == HabitMasteryTier.SPROUT) {
                                (40f + k * 64f) / 358f
                            } else {
                                (30f + k * 56f) / 358f
                            }
                            val mx = size.width * xNorm
                            val my = size.height + 6.dp.toPx() - localT * 150.dp.toPx()
                            drawCircle(
                                color = t.copy(alpha = alpha),
                                radius = moteR,
                                center = Offset(mx, my)
                            )
                        }
                    }

                    // Kimlik: capraz beyaz parlama (5.5s, ilk %55 bekleme, %55-100 gecis)
                    if (shouldAnimate && palette.hasMetallicSheen) {
                        val sp = sheenPhaseState.value
                        if (sp >= 0.55f) {
                            val tSheen = (sp - 0.55f) / 0.45f
                            val leftFrac = -0.60f + tSheen * 1.90f
                            val bandW = size.width * 0.42f
                            val x0 = size.width * leftFrac
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.14f),
                                        Color.White.copy(alpha = 0.28f),
                                        Color.White.copy(alpha = 0.14f),
                                        Color.Transparent
                                    ),
                                    start = Offset(x0, 0f),
                                    end = Offset(x0 + bandW, size.height * 0.35f)
                                )
                            )
                        }
                    }

                    // Kimlik: 4 parildayan 4-uclu beyaz yildiz
                    if (palette.hasStarEmblem) {
                        val stars = listOf(
                            Triple(300f / 358f, 14f / 132f, 0f),
                            Triple(250f / 358f, 96f / 132f, 0.39f),
                            Triple(92f / 358f, 12f / 132f, 0.68f),
                            Triple(336f / 358f, 70f / 132f, 0.21f)
                        )
                        val iconPx = 10.dp.toPx()
                        val sFactor = iconPx / 10f
                        stars.forEach { (nx, ny, delayFrac) ->
                            val phase = if (shouldAnimate) ((starTwkState.value + delayFrac) % 1f) else 0.5f
                            val wave = if (shouldAnimate) (0.5f - 0.5f * cos(phase * 2f * PI.toFloat())) else 0.45f
                            val alpha = 0.1f + 0.9f * wave
                            val sc = 0.6f + 0.4f * wave
                            val cx = size.width * nx
                            val cy = size.height * ny
                            translate(left = cx - iconPx * 0.5f, top = cy - iconPx * 0.5f) {
                                scale(scale = sFactor * sc, pivot = Offset(iconPx * 0.5f, iconPx * 0.5f)) {
                                    drawPath(starPath, Color.White.copy(alpha = alpha))
                                }
                            }
                        }
                    }
                }
            }
        }
}

/**
 * Ince dairesel ilerleme halkali aliskanlik ustalik rozeti.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitMasteryBadge(
    mastery: HabitMasteryInfo,
    badgeBg: Color,
    badgeFg: Color,
    modifier: Modifier = Modifier,
    showMeter: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val clickableModifier = if (onClick != null || onLongClick != null) {
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClickLabel = "Kademe önizlemesini aç",
                onLongClickLabel = "Seviye Vitrini ekranını aç",
                onClick = { onClick?.invoke() },
                onLongClick = onLongClick
            )
            .testTag("habit_mastery_badge_${mastery.tier.level}")
    } else {
        Modifier
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = badgeBg,
        border = BorderStroke(0.8.dp, badgeFg.copy(alpha = 0.28f)),
        modifier = modifier.then(clickableModifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val progress = mastery.progressToNext.coerceIn(0f, 1f)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(14.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.width <= 1f || size.height <= 1f) return@Canvas
                    val strokePx = 1.6.dp.toPx()
                    drawArc(
                        color = badgeFg.copy(alpha = 0.22f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = badgeFg,
                        startAngle = -90f,
                        sweepAngle = 360f * if (mastery.tier == HabitMasteryTier.IDENTITY) 1f else progress,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                if (mastery.tier == HabitMasteryTier.IDENTITY) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Kimlik yıldızı",
                        tint = badgeFg,
                        modifier = Modifier.size(8.dp)
                    )
                }
            }

            Text(
                text = "Sv.${mastery.tier.level} · ${mastery.tier.title}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.1.sp,
                color = badgeFg,
                maxLines = 1
            )

            if (showMeter) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { idx ->
                        val active = idx < mastery.tier.level
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(if (active) 7.dp else 4.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(if (active) badgeFg else badgeFg.copy(alpha = 0.25f))
                        )
                    }
                }
            }
        }
    }
}

/**
 * "Asla iki kez kacirma" risk gostergesi (8dp error noktasi, 48dp dokunma alani).
 */
@Composable
fun RecoveryRiskDot(
    habitTitle: String,
    modifier: Modifier = Modifier
) {
    var showExplanation by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(16.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = "İki kez kaçırma uyarısı") { showExplanation = true }
            .testTag("habit_recovery_risk_dot")
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error)
        )
    }

    if (showExplanation) {
        AlertDialog(
            onDismissRequest = { showExplanation = false },
            title = { Text("Zinciri koru", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "\"$habitTitle\" dün atlandı. İki kez üst üste kaçırmamak için bugün 2 dakikalık küçük bir adım bile ritmini korur."
                )
            },
            confirmButton = {
                TextButton(onClick = { showExplanation = false }) {
                    Text("Anladım")
                }
            }
        )
    }
}

/**
 * Check-in onay ve kivilcim patlama efekti:
 * - Sagdaki 48dp dugmeden disa dogru genisleyen halka (0.7s)
 * - Kivilcimlar: Tohum 0, Filiz 0, Kok 5, Govde 8, Kimlik 14 (0.85s)
 * - Kimlik kademesinde tek titresim
 */
@Composable
fun HabitCheckInBurstOverlay(
    triggerToken: Long,
    tier: HabitMasteryTier,
    modifier: Modifier = Modifier,
    overrideAnimationsAllowed: Boolean? = null
) {
    val animationsAllowed = rememberAnimationsAllowed(overrideAllowed = overrideAnimationsAllowed)
    val haptic = LocalHapticFeedback.current
    var active by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerToken) {
        if (triggerToken <= 0L) return@LaunchedEffect
        active = true
        if (tier == HabitMasteryTier.IDENTITY) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        if (!animationsAllowed) {
            active = false
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 850, easing = LinearEasing))
        active = false
    }

    if (!active || !animationsAllowed) return

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val sparkCount = when (tier) {
        HabitMasteryTier.SEED, HabitMasteryTier.SPROUT -> 0
        HabitMasteryTier.ROOT -> 5
        HabitMasteryTier.TRUNK -> 8
        HabitMasteryTier.IDENTITY -> 14
    }

    val p = progress.value
    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        // 48dp dugmenin merkezi (padding end 14dp + 24dp = 38dp iceride)
        val center = Offset((size.width - 38.dp.toPx()).coerceAtLeast(size.width * 0.5f), size.height * 0.5f)

        // Genisleyen halka (0.7s -> p in 0..0.82)
        val waveT = (p / 0.82f).coerceIn(0f, 1f)
        if (waveT < 1f) {
            val baseR = 22.dp.toPx()
            val waveScale = 0.6f + 1.6f * waveT
            drawCircle(
                color = primary.copy(alpha = (1f - waveT) * 0.9f),
                radius = (baseR * waveScale).coerceAtLeast(1f),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Kivilcimlar (tertiary renginde, 0.85s)
        if (sparkCount > 0) {
            fun pseudoRand(a: Int, b: Int): Float {
                val x = sin((a + 1) * 12.9898 + b * 78.233) * 43758.5453
                return (x - kotlin.math.floor(x)).toFloat()
            }
            for (k in 0 until sparkCount) {
                val angle = (k.toFloat() / sparkCount) * (2f * PI.toFloat()) + pseudoRand(tier.level, k)
                val dist = (30f + pseudoRand(k, tier.level) * 20f).dp.toPx()
                val delayFrac = (pseudoRand(tier.level, k + 3) * 80f) / 850f
                val kT = ((p - delayFrac) / (1f - delayFrac)).coerceIn(0f, 1f)
                if (kT > 0f && kT < 1f) {
                    val ease = 1f - (1f - kT) * (1f - kT)
                    val cx = center.x + cos(angle) * dist * ease
                    val cy = center.y + sin(angle) * dist * ease
                    val dotR = (2.5.dp.toPx() * (1f - 0.8f * kT)).coerceAtLeast(0.8f)
                    drawCircle(
                        color = tertiary.copy(alpha = (1f - kT).coerceIn(0f, 1f)),
                        radius = dotR,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}
