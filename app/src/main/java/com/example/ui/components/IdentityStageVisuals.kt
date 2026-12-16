package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Asama 6: Kimlik evresi (I - VII) ilerledikce renk yogunlugu, isik, derinlik ve hareketi artiran
 * tema uyumlu (MaterialTheme.colorScheme tabanli, sifir sabit hex) gorsel katman.
 *
 * Kritik kurallar:
 * - Kart duzeni, boyutlari, metin sayisi ve dugmeleri HIC DEGISMEZ.
 * - Her zaman mevcut evreye (currentStage.level) gore hesaplanir, peakStage'e gore degil.
 * - Evre yukseldiginde 800 ms gecis; dustugunde anlik (snap) sessiz gecis.
 * - Animasyonlar yalnizca RESUMED + sistem animasyonlari acikken (guc tasarrufu kapali) calisir.
 */
data class IdentityStageVisualSpec(
    val stageLevel: Int,
    val containerBase: Color,
    val containerAccent: Color,
    val primaryContent: Color,
    val secondaryContent: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val borderStart: Color,
    val borderEnd: Color,
    val borderWidthDp: Float,
    val glowColor: Color,
    val glowMaxAlpha: Float,
    val hasInnerHalo: Boolean,
    val hasBreathingGlow: Boolean,
    val breathingDurationMs: Int,
    val hasSheenSweep: Boolean,
    val sheenDurationMs: Int,
    val hasStarEmblem: Boolean,
    val avatarRingWidthDp: Float,
    val avatarHasGlow: Boolean,
    val avatarHasOrbitingLight: Boolean,
    val avatarHasShimmer: Boolean
)

fun resolveIdentityStageVisualSpec(
    stageLevel: Int,
    colorScheme: ColorScheme
): IdentityStageVisualSpec {
    val level = stageLevel.coerceIn(1, 7)
    val isDark = MotionAndColorUtils.isDarkScheme(colorScheme)
    val baseSurface = colorScheme.surfaceContainerLow

    val (containerBase, containerAccent, borderStart, borderEnd, borderWidth) = when (level) {
        1 -> StageColors(
            base = baseSurface,
            accent = baseSurface,
            borderStart = colorScheme.outlineVariant,
            borderEnd = colorScheme.outlineVariant,
            borderWidth = 1f
        )
        2 -> StageColors(
            base = MotionAndColorUtils.blend(baseSurface, colorScheme.primary, if (isDark) 0.08f else 0.06f),
            accent = MotionAndColorUtils.blend(baseSurface, colorScheme.primary, if (isDark) 0.12f else 0.09f),
            borderStart = colorScheme.primary.copy(alpha = 0.62f),
            borderEnd = colorScheme.primary.copy(alpha = 0.45f),
            borderWidth = 1.5f
        )
        3 -> StageColors(
            base = MotionAndColorUtils.blend(baseSurface, colorScheme.primary, if (isDark) 0.12f else 0.08f),
            accent = MotionAndColorUtils.blend(baseSurface, colorScheme.secondary, if (isDark) 0.14f else 0.09f),
            borderStart = colorScheme.primary.copy(alpha = 0.72f),
            borderEnd = colorScheme.secondary.copy(alpha = 0.62f),
            borderWidth = 1.5f
        )
        4 -> StageColors(
            base = MotionAndColorUtils.blend(baseSurface, colorScheme.primary, if (isDark) 0.16f else 0.11f),
            accent = MotionAndColorUtils.blend(baseSurface, colorScheme.tertiary, if (isDark) 0.14f else 0.10f),
            borderStart = colorScheme.primary,
            borderEnd = colorScheme.tertiary,
            borderWidth = 2f
        )
        5 -> StageColors(
            base = MotionAndColorUtils.blend(baseSurface, colorScheme.primaryContainer, if (isDark) 0.55f else 0.48f),
            accent = MotionAndColorUtils.blend(baseSurface, colorScheme.secondaryContainer, if (isDark) 0.48f else 0.42f),
            borderStart = colorScheme.primary,
            borderEnd = colorScheme.tertiary,
            borderWidth = 2f
        )
        6 -> StageColors(
            base = MotionAndColorUtils.blend(colorScheme.primaryContainer, baseSurface, if (isDark) 0.28f else 0.34f),
            accent = MotionAndColorUtils.blend(colorScheme.secondaryContainer, baseSurface, if (isDark) 0.22f else 0.28f),
            borderStart = colorScheme.primary,
            borderEnd = colorScheme.secondary,
            borderWidth = 2.2f
        )
        else -> StageColors(
            base = MotionAndColorUtils.blend(colorScheme.primaryContainer, colorScheme.tertiaryContainer, 0.35f),
            accent = MotionAndColorUtils.blend(colorScheme.secondaryContainer, colorScheme.primaryContainer, 0.42f),
            borderStart = colorScheme.primary,
            borderEnd = colorScheme.tertiary,
            borderWidth = 2.5f
        )
    }

    val effectiveBg = MotionAndColorUtils.blend(containerBase, containerAccent, 0.5f)
    val primaryContent = MotionAndColorUtils.ensureReadableForeground(
        preferred = colorScheme.onSurface,
        background = effectiveBg,
        colorScheme = colorScheme,
        minRatio = 4.5f
    )
    val secondaryPreferred = MotionAndColorUtils.blend(primaryContent, colorScheme.onSurfaceVariant, 0.4f)
    val secondaryContent = MotionAndColorUtils.ensureReadableForeground(
        preferred = secondaryPreferred,
        background = effectiveBg,
        colorScheme = colorScheme,
        minRatio = 4.5f
    )

    val badgeBg = when {
        level >= 6 -> colorScheme.primary
        level >= 4 -> MotionAndColorUtils.blend(colorScheme.primaryContainer, colorScheme.primary, 0.25f)
        level >= 2 -> colorScheme.primaryContainer
        else -> colorScheme.surfaceContainerHigh
    }
    val badgeFg = MotionAndColorUtils.ensureReadableForeground(
        preferred = if (level >= 6) colorScheme.onPrimary else colorScheme.onPrimaryContainer,
        background = badgeBg,
        colorScheme = colorScheme,
        minRatio = 4.5f
    )

    return IdentityStageVisualSpec(
        stageLevel = level,
        containerBase = containerBase,
        containerAccent = containerAccent,
        primaryContent = primaryContent,
        secondaryContent = secondaryContent,
        badgeBg = badgeBg,
        badgeFg = badgeFg,
        borderStart = borderStart,
        borderEnd = borderEnd,
        borderWidthDp = borderWidth,
        glowColor = if (level >= 6) colorScheme.tertiary else colorScheme.primary,
        glowMaxAlpha = when (level) {
            3 -> 0.12f
            4 -> 0.16f
            5 -> 0.18f
            6 -> 0.22f
            7 -> 0.26f
            else -> 0f
        },
        hasInnerHalo = level >= 3,
        hasBreathingGlow = level in listOf(4, 6, 7),
        breathingDurationMs = when (level) {
            4 -> 4000
            6 -> 5000
            7 -> 8000
            else -> 4000
        },
        hasSheenSweep = level >= 5,
        sheenDurationMs = when (level) {
            5 -> 6000
            6 -> 5000
            7 -> 8000
            else -> 6000
        },
        hasStarEmblem = level >= 7,
        avatarRingWidthDp = when (level) {
            1 -> 0f
            2, 3 -> 1.5f
            4, 5 -> 2.5f
            6, 7 -> 2.8f
            else -> 0f
        },
        avatarHasGlow = level >= 3,
        avatarHasOrbitingLight = level == 5,
        avatarHasShimmer = level >= 6
    )
}

private data class StageColors(
    val base: Color,
    val accent: Color,
    val borderStart: Color,
    val borderEnd: Color,
    val borderWidth: Float
)

/**
 * Evre degisiminde yukseliste 800 ms animasyonlu, dususte anlik (snap) sessiz gecis dondurur.
 */
@Composable
fun rememberAnimatedStageVisualSpec(
    stageLevel: Int,
    animationsAllowed: Boolean = rememberAnimationsAllowed()
): IdentityStageVisualSpec {
    val colorScheme = MaterialTheme.colorScheme
    val rawSpec = remember(stageLevel, colorScheme) {
        resolveIdentityStageVisualSpec(stageLevel, colorScheme)
    }

    var previousLevel by remember { mutableIntStateOf(stageLevel) }
    val isRising = stageLevel > previousLevel
    SideEffect {
        previousLevel = stageLevel
    }

    val colorAnimSpec = if (isRising && animationsAllowed) {
        tween<Color>(durationMillis = 800)
    } else {
        snap()
    }
    val floatAnimSpec = if (isRising && animationsAllowed) {
        tween<Float>(durationMillis = 800)
    } else {
        snap()
    }

    val animBase by animateColorAsState(rawSpec.containerBase, colorAnimSpec, label = "stage_base")
    val animAccent by animateColorAsState(rawSpec.containerAccent, colorAnimSpec, label = "stage_accent")
    val animBorderStart by animateColorAsState(rawSpec.borderStart, colorAnimSpec, label = "stage_b_start")
    val animBorderEnd by animateColorAsState(rawSpec.borderEnd, colorAnimSpec, label = "stage_b_end")
    val animBorderWidth by animateFloatAsState(rawSpec.borderWidthDp, floatAnimSpec, label = "stage_b_width")

    return rawSpec.copy(
        containerBase = animBase,
        containerAccent = animAccent,
        borderStart = animBorderStart,
        borderEnd = animBorderEnd,
        borderWidthDp = animBorderWidth.coerceAtLeast(0f)
    )
}

/**
 * Kart yuzeyini (duzen veya boyut degistirmeden) mevcut evrenin gorsel derinligiyle boyar:
 * - Evre I: duz surface + ince kenarlik
 * - Evre II: hafif primary ton + 1.5dp kenarlik
 * - Evre III: yatay primary->secondary degrade + yumusak ic hale
 * - Evre IV: 2dp degrade kenarlik + 4 sn nefes alan isilti
 * - Evre V: katmanli isik + 6 sn yavas parlama gecisi
 * - Evre VI: derin tonal degrade + 5 sn kayan kenarlik ve parlama
 * - Evre VII: zengin tonal metalik sheen + 8 sn senkron nefes ve yansima
 */
fun Modifier.identityStageSurface(
    spec: IdentityStageVisualSpec,
    cornerRadius: Dp = 20.dp,
    animationsAllowed: Boolean = true
): Modifier = composed {
    val runContinuous = animationsAllowed && (spec.hasBreathingGlow || spec.hasSheenSweep)
    val transition = if (runContinuous) {
        rememberInfiniteTransition(label = "stage_surface_${spec.stageLevel}")
    } else {
        null
    }

    val breathPhaseState = if (transition != null && spec.hasBreathingGlow) {
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(spec.breathingDurationMs / 2, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "stage_breath"
        )
    } else {
        remember { mutableStateOf(0.55f) }
    }

    val sheenPhaseState = if (transition != null && spec.hasSheenSweep) {
        transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(spec.sheenDurationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "stage_sheen"
        )
    } else {
        remember { mutableStateOf(0.35f) }
    }

    val isDark = MotionAndColorUtils.isDarkScheme(MaterialTheme.colorScheme)
    val colorScheme = MaterialTheme.colorScheme

    this.drawWithCache {
        val radiusPx = cornerRadius.toPx().coerceAtLeast(0f)
        val cr = CornerRadius(radiusPx, radiusPx)
        val strokePx = spec.borderWidthDp.coerceAtLeast(0f).dp.toPx().coerceAtLeast(0f)

        val bgBrush = Brush.horizontalGradient(
            colors = listOf(spec.containerBase, spec.containerAccent)
        )
        val sheenStops = MotionAndColorUtils.metallicSheenStops(
            primary = colorScheme.primary,
            tertiary = colorScheme.tertiary,
            surface = colorScheme.surface,
            isDark = isDark
        )

        onDrawBehind {
            if (size.width <= 1f || size.height <= 1f) return@onDrawBehind
            val breathPhase = breathPhaseState.value
            val sheenPhase = sheenPhaseState.value
            drawRoundRect(
                brush = bgBrush,
                cornerRadius = cr
            )

            // Evre III+: Yumusak ic radyal hale
            if (spec.hasInnerHalo && spec.glowMaxAlpha > 0f) {
                val effectiveAlpha = spec.glowMaxAlpha * if (spec.hasBreathingGlow) breathPhase else 0.7f
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            spec.glowColor.copy(alpha = effectiveAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.32f),
                        radius = (size.maxDimension * 0.72f).coerceAtLeast(1f)
                    ),
                    cornerRadius = cr
                )
            }

            // Evre V - VII: Yavas parlama / metalik isik gecisi
            if (spec.hasSheenSweep) {
                val sweepCenterX = size.width * sheenPhase
                val bandWidth = size.width * 0.42f
                val sheenAlpha = when (spec.stageLevel) {
                    5 -> 0.08f
                    6 -> 0.11f
                    else -> 0.15f * (0.75f + 0.25f * breathPhase)
                }
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            sheenStops[1].copy(alpha = sheenAlpha),
                            sheenStops[2].copy(alpha = sheenAlpha * 0.7f),
                            Color.Transparent
                        ),
                        start = Offset(sweepCenterX - bandWidth, 0f),
                        end = Offset(sweepCenterX + bandWidth, size.height)
                    ),
                    cornerRadius = cr
                )
            }

            // Kenarlik (Evre IV+ degrade; Evre VI-VII kayan degrade)
            val borderBrush = if (spec.stageLevel >= 6 && runContinuous) {
                val shift = sheenPhase.coerceIn(0f, 1f)
                Brush.linearGradient(
                    colors = listOf(spec.borderStart, spec.borderEnd, spec.borderStart),
                    start = Offset(size.width * (shift - 0.5f), 0f),
                    end = Offset(size.width * (shift + 0.5f), size.height)
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(spec.borderStart, spec.borderEnd),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            }

            drawRoundRect(
                brush = borderBrush,
                cornerRadius = cr,
                style = Stroke(width = strokePx)
            )
        }
    }
}

/**
 * Evre rozeti: Evre VII'de yaninda tema uyumlu yildiz amblemi gorunur.
 */
@Composable
fun IdentityStageBadgeChip(
    romanNumeral: String,
    stageTitle: String,
    stageLevel: Int,
    modifier: Modifier = Modifier
) {
    val spec = rememberAnimatedStageVisualSpec(stageLevel = stageLevel)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = spec.badgeBg,
        modifier = modifier.testTag("identity_stage_badge_$stageLevel")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (spec.hasStarEmblem) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Bütünlük yıldızı",
                    tint = spec.badgeFg,
                    modifier = Modifier
                        .size(13.dp)
                        .testTag("identity_stage_vii_star")
                )
            }
            Text(
                text = "Evre $romanNumeral · $stageTitle",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = spec.badgeFg
            )
        }
    }
}
