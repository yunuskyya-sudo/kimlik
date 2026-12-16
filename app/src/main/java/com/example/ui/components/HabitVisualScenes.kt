package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.preferences.HabitVisualStyle
import com.example.domain.model.HabitMasteryTier
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Kart icindeki 170x132 dp sahne Canvas'i (veya dar onizleme kartlarinda olcekli boyutu).
 * 5 tarz (Agac, Kristal, Yildiz, Zirve, Yapi) ve 5 kademe icin kaynak HTML SVG'leri birebir cizer.
 */
@Composable
fun HabitTierScene(
    style: HabitVisualStyle,
    tier: HabitMasteryTier,
    primaryColor: Color,
    tertiaryColor: Color,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    sceneWidth: Dp = 170.dp,
    sceneHeight: Dp = 132.dp
) {
    val transition = if (animationsEnabled) {
        rememberInfiniteTransition(label = "scene_${style.name}_${tier.level}")
    } else {
        null
    }

    val flowPhaseState = if (transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = -104f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "scene_flow"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val pulseState = if (transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "scene_pulse"
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }

    val swayDurMs = when {
        style == HabitVisualStyle.TREE && tier == HabitMasteryTier.IDENTITY -> 5000
        style == HabitVisualStyle.SUMMIT && tier == HabitMasteryTier.TRUNK -> 7000
        else -> 3400
    }
    val swayState = if (transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = swayDurMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "scene_sway"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val twkState = if (transition != null && style == HabitVisualStyle.CRYSTAL && tier == HabitMasteryTier.ROOT) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "scene_twk"
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }

    val gearDurMs = when {
        style == HabitVisualStyle.CRYSTAL && tier == HabitMasteryTier.TRUNK -> 24_000
        style == HabitVisualStyle.CRYSTAL && tier == HabitMasteryTier.IDENTITY -> 26_000
        style == HabitVisualStyle.STAR && tier == HabitMasteryTier.TRUNK -> 9_000
        style == HabitVisualStyle.ARCHITECTURE && tier == HabitMasteryTier.IDENTITY -> 28_000
        else -> 30_000
    }
    val gearPrimaryState = if (transition != null && tier.level >= 4) {
        val targetDeg = if (style == HabitVisualStyle.CRYSTAL && tier == HabitMasteryTier.TRUNK) -360f else 360f
        transition.animateFloat(
            initialValue = 0f,
            targetValue = targetDeg,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = gearDurMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "scene_gear_primary"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val gearSecondaryState = if (transition != null && style == HabitVisualStyle.CRYSTAL && tier == HabitMasteryTier.IDENTITY) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = -360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 40_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "scene_gear_secondary"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val baseAlpha = when (tier) {
        HabitMasteryTier.SEED -> if (style == HabitVisualStyle.STAR) 0.60f else 0.55f
        HabitMasteryTier.SPROUT -> if (style == HabitVisualStyle.STAR) 0.62f else 0.60f
        HabitMasteryTier.ROOT -> when (style) {
            HabitVisualStyle.STAR -> 0.65f
            HabitVisualStyle.SUMMIT, HabitVisualStyle.ARCHITECTURE -> 0.62f
            else -> 0.60f
        }
        HabitMasteryTier.TRUNK -> when (style) {
            HabitVisualStyle.TREE -> 0.62f
            HabitVisualStyle.STAR -> 0.68f
            else -> 0.65f
        }
        HabitMasteryTier.IDENTITY -> if (style == HabitVisualStyle.TREE) 0.72f else 0.75f
    }

    val treePaths = remember(style, tier) {
        if (style == HabitVisualStyle.TREE) TreeScenePaths.forTier(tier) else null
    }
    val crystalStarPaths = remember(style, tier) {
        when (style) {
            HabitVisualStyle.CRYSTAL -> CrystalStarPaths.crystalForTier(tier)
            HabitVisualStyle.STAR -> CrystalStarPaths.starForTier(tier)
            else -> null
        }
    }
    val summitArchPaths = remember(style, tier) {
        when (style) {
            HabitVisualStyle.SUMMIT -> SummitArchPaths.summitForTier(tier)
            HabitVisualStyle.ARCHITECTURE -> SummitArchPaths.archForTier(tier)
            else -> null
        }
    }

    Canvas(
        modifier = modifier.size(
            width = sceneWidth.coerceAtLeast(0.dp),
            height = sceneHeight.coerceAtLeast(0.dp)
        )
    ) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val sx = (size.width / 170f).coerceAtLeast(0f)
        val sy = (size.height / 132f).coerceAtLeast(0f)

        val pulseFrac = if (animationsEnabled) (0.5f - 0.5f * cos(pulseState.value * 2f * PI.toFloat())) else 0.5f
        val swayDeg = if (animationsEnabled) sin(swayState.value * 2f * PI.toFloat()) * 5f else 0f
        val flowPhase = if (animationsEnabled) flowPhaseState.value else 0f
        val twkFrac = if (animationsEnabled) (0.5f - 0.5f * cos(twkState.value * 2f * PI.toFloat())) else 0.5f
        val gearPrimary = if (animationsEnabled) gearPrimaryState.value else 0f
        val gearSecondary = if (animationsEnabled) gearSecondaryState.value else 0f

        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            when (style) {
                HabitVisualStyle.TREE -> treePaths?.let { paths ->
                    drawTreeScene(
                        tier = tier,
                        paths = paths,
                        p = primaryColor,
                        t = tertiaryColor,
                        sceneAlpha = baseAlpha,
                        pulseFrac = pulseFrac,
                        swayDeg = swayDeg,
                        flowPhase = flowPhase,
                        gearDeg = gearPrimary
                    )
                }
                HabitVisualStyle.CRYSTAL -> crystalStarPaths?.let { paths ->
                    drawCrystalScene(
                        tier = tier,
                        paths = paths,
                        p = primaryColor,
                        t = tertiaryColor,
                        sceneAlpha = baseAlpha,
                        pulseFrac = pulseFrac,
                        flowPhase = flowPhase,
                        gear24RevDeg = gearPrimary,
                        gear26Deg = gearPrimary,
                        gear40RevDeg = gearSecondary,
                        twkFrac = twkFrac
                    )
                }
                HabitVisualStyle.STAR -> crystalStarPaths?.let { paths ->
                    drawStarScene(
                        tier = tier,
                        paths = paths,
                        p = primaryColor,
                        t = tertiaryColor,
                        sceneAlpha = baseAlpha,
                        pulseFrac = pulseFrac,
                        flowPhase = flowPhase,
                        gear9Deg = gearPrimary,
                        gear30Deg = gearPrimary
                    )
                }
                HabitVisualStyle.SUMMIT -> summitArchPaths?.let { paths ->
                    drawSummitScene(
                        tier = tier,
                        paths = paths,
                        p = primaryColor,
                        t = tertiaryColor,
                        sceneAlpha = baseAlpha,
                        pulseFrac = pulseFrac,
                        swayDeg = swayDeg,
                        sway7Deg = swayDeg,
                        flowPhase = flowPhase,
                        gear30Deg = gearPrimary
                    )
                }
                HabitVisualStyle.ARCHITECTURE -> summitArchPaths?.let { paths ->
                    drawArchitectureScene(
                        tier = tier,
                        paths = paths,
                        p = primaryColor,
                        t = tertiaryColor,
                        sceneAlpha = baseAlpha,
                        pulseFrac = pulseFrac,
                        flowPhase = flowPhase,
                        gear28Deg = gearPrimary
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawTreeScene(
    tier: HabitMasteryTier,
    paths: TreeScenePaths,
    p: Color,
    t: Color,
    sceneAlpha: Float,
    pulseFrac: Float,
    swayDeg: Float,
    flowPhase: Float,
    gearDeg: Float
) {
    when (tier) {
        HabitMasteryTier.SEED -> {
            drawPath(paths.groundLine, p.copy(alpha = 0.50f * sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.groundFill, p.copy(alpha = 0.06f * sceneAlpha))
            listOf(
                Triple(22f, 96f, 1.4f),
                Triple(46f, 118f, 1.2f),
                Triple(130f, 100f, 1.4f),
                Triple(150f, 122f, 1.1f),
                Triple(110f, 124f, 1.0f)
            ).forEach { (cx, cy, r) ->
                drawCircle(p.copy(alpha = 0.35f * sceneAlpha), radius = r, center = Offset(cx, cy))
            }
            val pulseScale = 1f + 0.12f * pulseFrac
            val pulseAlpha = (0.75f + 0.25f * pulseFrac) * 0.12f * sceneAlpha
            drawCircle(p.copy(alpha = pulseAlpha), radius = 20f * pulseScale, center = Offset(86f, 104f))
            rotate(degrees = -18f, pivot = Offset(86f, 104f)) {
                val oval = Path().apply { addOval(Rect(86f - 9f, 104f - 12f, 86f + 9f, 104f + 12f)) }
                drawPath(oval, p.copy(alpha = 0.28f * sceneAlpha))
                drawPath(oval, p.copy(alpha = sceneAlpha), style = Stroke(1.6f))
            }
            drawPath(paths.stem, t.copy(alpha = sceneAlpha), style = Stroke(1.4f, cap = StrokeCap.Round))
            drawPath(
                paths.flow1,
                t.copy(alpha = sceneAlpha),
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 7f), flowPhase))
            )
        }
        HabitMasteryTier.SPROUT -> {
            drawPath(paths.groundLine, p.copy(alpha = 0.50f * sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.groundFill, p.copy(alpha = 0.06f * sceneAlpha))
            drawPath(paths.roots, p.copy(alpha = 0.50f * sceneAlpha), style = Stroke(1.2f, cap = StrokeCap.Round))
            rotate(degrees = swayDeg, pivot = Offset(87f, 98f)) {
                drawPath(paths.stem, p.copy(alpha = sceneAlpha), style = Stroke(2f, cap = StrokeCap.Round))
                drawPath(paths.leaf1, p.copy(alpha = 0.25f * sceneAlpha))
                drawPath(paths.leaf1, p.copy(alpha = sceneAlpha), style = Stroke(1.6f))
                drawPath(paths.leaf2, t.copy(alpha = 0.22f * sceneAlpha))
                drawPath(paths.leaf2, t.copy(alpha = sceneAlpha), style = Stroke(1.6f))
            }
        }
        HabitMasteryTier.ROOT -> {
            drawPath(paths.groundLine, p.copy(alpha = 0.55f * sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.groundFill, p.copy(alpha = 0.07f * sceneAlpha))
            rotate(degrees = swayDeg, pivot = Offset(88f, 52f)) {
                drawPath(paths.stem, p.copy(alpha = sceneAlpha), style = Stroke(2f, cap = StrokeCap.Round))
                drawPath(paths.leaf1, p.copy(alpha = 0.25f * sceneAlpha))
                drawPath(paths.leaf1, p.copy(alpha = sceneAlpha), style = Stroke(1.5f))
                drawPath(paths.leaf2, t.copy(alpha = 0.22f * sceneAlpha))
                drawPath(paths.leaf2, t.copy(alpha = sceneAlpha), style = Stroke(1.5f))
            }
            drawPath(paths.roots, p.copy(alpha = 0.45f * sceneAlpha), style = Stroke(1.6f, cap = StrokeCap.Round))
            drawPath(paths.flow1, p.copy(alpha = sceneAlpha), style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 90f), flowPhase)))
            drawPath(paths.flow2, p.copy(alpha = sceneAlpha), style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 90f), flowPhase - 34.6f)))
            drawPath(paths.flow3, t.copy(alpha = sceneAlpha), style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 90f), flowPhase - 69.3f)))
        }
        HabitMasteryTier.TRUNK -> {
            drawPath(paths.groundLine, p.copy(alpha = 0.50f * sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.stem, p.copy(alpha = sceneAlpha), style = Stroke(2f, cap = StrokeCap.Round))
            drawPath(paths.roots, p.copy(alpha = 0.50f * sceneAlpha), style = Stroke(1.4f, cap = StrokeCap.Round))
            rotate(degrees = swayDeg, pivot = Offset(87f, 88f)) {
                drawPath(paths.branches, p.copy(alpha = sceneAlpha), style = Stroke(1.8f, cap = StrokeCap.Round))
                drawCircle(p.copy(alpha = 0.18f * sceneAlpha), radius = 15f, center = Offset(48f, 54f))
                drawCircle(p.copy(alpha = sceneAlpha), radius = 15f, center = Offset(48f, 54f), style = Stroke(1.4f))
                drawCircle(t.copy(alpha = 0.16f * sceneAlpha), radius = 16f, center = Offset(124f, 40f))
                drawCircle(t.copy(alpha = sceneAlpha), radius = 16f, center = Offset(124f, 40f), style = Stroke(1.4f))
                drawCircle(p.copy(alpha = 0.20f * sceneAlpha), radius = 19f, center = Offset(88f, 22f))
                drawCircle(p.copy(alpha = sceneAlpha), radius = 19f, center = Offset(88f, 22f), style = Stroke(1.4f))
            }
            drawCircle(p.copy(alpha = 0.35f * sceneAlpha), radius = 5f, center = Offset(86f, 112f), style = Stroke(1f))
            drawCircle(p.copy(alpha = 0.35f * sceneAlpha), radius = 9f, center = Offset(86f, 112f), style = Stroke(1f))
        }
        HabitMasteryTier.IDENTITY -> {
            rotate(degrees = gearDeg, pivot = Offset(88f, 46f)) {
                drawCircle(
                    color = t.copy(alpha = 0.55f * sceneAlpha),
                    radius = 52f,
                    center = Offset(88f, 46f),
                    style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 6f), 0f))
                )
            }
            drawCircle(p.copy(alpha = 0.30f * sceneAlpha), radius = 44f, center = Offset(88f, 46f), style = Stroke(1f))
            drawPath(paths.stem, t.copy(alpha = sceneAlpha), style = Stroke(2f, cap = StrokeCap.Round))
            drawPath(paths.roots, t.copy(alpha = 0.60f * sceneAlpha), style = Stroke(1.4f, cap = StrokeCap.Round))
            rotate(degrees = swayDeg, pivot = Offset(89f, 84f)) {
                drawPath(paths.branches, t.copy(alpha = sceneAlpha), style = Stroke(1.8f, cap = StrokeCap.Round))
                drawCircle(p.copy(alpha = 0.22f * sceneAlpha), radius = 20f, center = Offset(58f, 46f))
                drawCircle(t.copy(alpha = sceneAlpha), radius = 20f, center = Offset(58f, 46f), style = Stroke(1.3f))
                drawCircle(p.copy(alpha = 0.22f * sceneAlpha), radius = 21f, center = Offset(120f, 42f))
                drawCircle(t.copy(alpha = sceneAlpha), radius = 21f, center = Offset(120f, 42f), style = Stroke(1.3f))
                drawCircle(p.copy(alpha = 0.28f * sceneAlpha), radius = 26f, center = Offset(89f, 28f))
                drawCircle(t.copy(alpha = sceneAlpha), radius = 26f, center = Offset(89f, 28f), style = Stroke(1.4f))
                drawPath(paths.star, Color.White.copy(alpha = 0.85f * sceneAlpha))
            }
        }
    }
}

private class TreeScenePaths(
    val groundLine: Path = Path(),
    val groundFill: Path = Path(),
    val stem: Path = Path(),
    val leaf1: Path = Path(),
    val leaf2: Path = Path(),
    val roots: Path = Path(),
    val branches: Path = Path(),
    val flow1: Path = Path(),
    val flow2: Path = Path(),
    val flow3: Path = Path(),
    val star: Path = Path()
) {
    companion object {
        fun forTier(tier: HabitMasteryTier): TreeScenePaths = when (tier) {
            HabitMasteryTier.SEED -> TreeScenePaths(
                groundLine = parseSvgPath("M0 78 C 40 70, 80 84, 170 74"),
                groundFill = parseSvgPath("M0 78 C 40 70, 80 84, 170 74 L 170 132 L 0 132 Z"),
                stem = parseSvgPath("M88 92 C 90 84, 92 80, 96 76"),
                flow1 = parseSvgPath("M96 70 V 22")
            )
            HabitMasteryTier.SPROUT -> TreeScenePaths(
                groundLine = parseSvgPath("M0 98 C 50 90, 100 104, 170 94"),
                groundFill = parseSvgPath("M0 98 C 50 90, 100 104, 170 94 L 170 132 L 0 132 Z"),
                roots = parseSvgPath("M86 98 C 84 108, 78 114, 72 122 M86 98 C 88 110, 96 116, 102 124"),
                stem = parseSvgPath("M86 98 C 86 80, 84 66, 88 46"),
                leaf1 = parseSvgPath("M86 70 C 70 70, 58 60, 56 44 C 72 44, 84 54, 86 70 Z"),
                leaf2 = parseSvgPath("M87 58 C 102 58, 116 48, 118 30 C 102 30, 88 42, 87 58 Z")
            )
            HabitMasteryTier.ROOT -> TreeScenePaths(
                groundLine = parseSvgPath("M0 52 C 50 46, 110 58, 170 50"),
                groundFill = parseSvgPath("M0 52 C 50 46, 110 58, 170 50 L 170 132 L 0 132 Z"),
                stem = parseSvgPath("M88 52 V 24"),
                leaf1 = parseSvgPath("M88 36 C 76 36, 68 28, 67 18 C 79 18, 87 26, 88 36 Z"),
                leaf2 = parseSvgPath("M88 30 C 100 30, 109 22, 110 12 C 98 12, 89 20, 88 30 Z"),
                roots = parseSvgPath("M88 52 C 88 72, 70 86, 52 100 C 40 110, 30 116, 18 128 M88 52 C 90 74, 108 90, 124 104 C 134 112, 146 120, 160 128 M88 52 C 88 80, 86 100, 88 130 M70 86 C 64 96, 66 110, 60 124 M108 90 C 112 100, 108 114, 114 126 M52 100 C 44 98, 36 102, 28 98 M124 104 C 132 100, 140 104, 148 100"),
                flow1 = parseSvgPath("M88 52 C 88 72, 70 86, 52 100 C 40 110, 30 116, 18 128"),
                flow2 = parseSvgPath("M88 52 C 90 74, 108 90, 124 104 C 134 112, 146 120, 160 128"),
                flow3 = parseSvgPath("M88 52 C 88 80, 86 100, 88 130")
            )
            HabitMasteryTier.TRUNK -> TreeScenePaths(
                groundLine = parseSvgPath("M10 122 C 60 116, 110 126, 170 118"),
                stem = parseSvgPath("M80 122 C 82 100, 82 84, 84 66 M92 122 C 90 100, 90 84, 90 66"),
                roots = parseSvgPath("M80 122 C 74 126, 66 128, 58 130 M92 122 C 98 126, 106 128, 116 130"),
                branches = parseSvgPath("M86 88 C 74 80, 62 74, 50 62 M88 78 C 100 70, 112 62, 122 48 M87 70 C 87 58, 86 44, 88 30")
            )
            HabitMasteryTier.IDENTITY -> TreeScenePaths(
                stem = parseSvgPath("M84 132 C 86 110, 84 90, 86 70 M94 132 C 92 110, 94 90, 92 70"),
                roots = parseSvgPath("M84 126 C 74 128, 64 130, 52 132 M94 126 C 104 128, 116 130, 128 132"),
                branches = parseSvgPath("M88 84 C 76 76, 66 68, 58 56 M90 78 C 102 70, 112 62, 120 50 M89 72 V 40"),
                star = parseSvgPath("M89 14 L 92 23 L 101 24 L 94 30 L 96 39 L 89 34 L 82 39 L 84 30 L 77 24 L 86 23 Z")
            )
        }
    }
}
