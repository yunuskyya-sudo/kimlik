package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.domain.model.HabitMasteryTier

internal class SummitArchPaths(
    val p1: Path = Path(),
    val p2: Path = Path(),
    val p3: Path = Path(),
    val p4: Path = Path(),
    val p5: Path = Path(),
    val flow: Path = Path(),
    val star: Path = Path()
) {
    companion object {
        fun summitForTier(tier: HabitMasteryTier): SummitArchPaths = when (tier) {
            HabitMasteryTier.SEED -> SummitArchPaths(
                p1 = parseSvgPath("M0 110 L50 62 L84 90 L120 44 L170 104"),
                p2 = parseSvgPath("M70 120 L84 98 L98 120 Z"),
                p3 = parseSvgPath("M84 98 V120"),
                p4 = parseSvgPath("M0 120 H170"),
                flow = parseSvgPath("M100 118 C 110 104, 112 80, 120 50")
            )
            HabitMasteryTier.SPROUT -> SummitArchPaths(
                p1 = parseSvgPath("M0 120 L60 52 L96 84 L128 30 L170 92 L170 132 L0 132Z"),
                p2 = parseSvgPath("M20 126 C 50 118, 40 104, 70 98 C 96 92, 84 80, 104 70"),
                p3 = parseSvgPath("M104 70 V54"),
                p4 = parseSvgPath("M104 54 L114 58 L104 62Z")
            )
            HabitMasteryTier.ROOT -> SummitArchPaths(
                p1 = parseSvgPath("M0 132 L40 94 L70 104 L118 22 L170 70 L170 132Z"),
                p2 = parseSvgPath("M30 128 C 60 116, 66 104, 84 88 C 98 74, 100 62, 112 44"),
                p3 = parseSvgPath("M106 34 L118 22 L126 30")
            )
            HabitMasteryTier.TRUNK -> SummitArchPaths(
                p1 = parseSvgPath("M0 132 L30 96 L58 108 L92 40 L118 70 L144 52 L170 84 L170 132Z"),
                p2 = parseSvgPath("M80 62 L92 40 L104 58"),
                p3 = parseSvgPath("M20 36 C 26 28, 38 28, 42 34 C 50 32, 56 38, 52 44 H20 C 12 44, 12 36, 20 36Z"),
                flow = parseSvgPath("M30 96 L58 108 L92 40 L118 70 L144 52")
            )
            HabitMasteryTier.IDENTITY -> SummitArchPaths(
                p1 = parseSvgPath("M92 -4 V4 M92 64 V72 M54 34 H62 M122 34 H130 M65 7 L71 13 M119 7 L113 13 M65 61 L71 55 M119 61 L113 55"),
                p2 = parseSvgPath("M0 132 L36 92 L60 104 L92 48 L124 96 L150 80 L170 104 L170 132Z"),
                p3 = parseSvgPath("M80 70 L92 48 L104 68"),
                p4 = parseSvgPath("M92 48 V24"),
                p5 = parseSvgPath("M92 24 L106 29 L92 34Z")
            )
        }

        fun archForTier(tier: HabitMasteryTier): SummitArchPaths = when (tier) {
            HabitMasteryTier.SEED -> SummitArchPaths(
                p1 = parseSvgPath("M10 20 H160 M10 46 H160 M10 72 H160 M10 98 H160 M30 0 V132 M66 0 V132 M102 0 V132 M138 0 V132"),
                p2 = Path().apply { addRoundRect(RoundRect(62f, 96f, 114f, 118f, CornerRadius(2f, 2f))) },
                flow = parseSvgPath("M62 88 H114 M62 60 V88 M114 60 V88")
            )
            HabitMasteryTier.SPROUT -> SummitArchPaths(
                p1 = parseSvgPath("M0 122 H170"),
                p2 = Path().apply {
                    addRoundRect(RoundRect(44f, 106f, 72f, 120f, CornerRadius(1.5f, 1.5f)))
                    addRoundRect(RoundRect(74f, 106f, 102f, 120f, CornerRadius(1.5f, 1.5f)))
                    addRoundRect(RoundRect(104f, 106f, 132f, 120f, CornerRadius(1.5f, 1.5f)))
                    addRoundRect(RoundRect(58f, 90f, 86f, 104f, CornerRadius(1.5f, 1.5f)))
                    addRoundRect(RoundRect(88f, 90f, 116f, 104f, CornerRadius(1.5f, 1.5f)))
                },
                p3 = Path().apply { addRoundRect(RoundRect(72f, 74f, 100f, 88f, CornerRadius(1.5f, 1.5f))) }
            )
            HabitMasteryTier.ROOT -> SummitArchPaths(
                p1 = parseSvgPath("M30 124 H146 M38 118 H138"),
                p2 = Path().apply {
                    addRoundRect(RoundRect(54f, 40f, 70f, 118f))
                    addRoundRect(RoundRect(106f, 40f, 122f, 118f))
                },
                p3 = parseSvgPath("M50 40 H74 M102 40 H126 M50 34 H74 M102 34 H126"),
                p4 = parseSvgPath("M58 46 V112 M62 46 V112 M66 46 V112 M110 46 V112 M114 46 V112 M118 46 V112"),
                flow = parseSvgPath("M62 118 V40 M114 118 V40")
            )
            HabitMasteryTier.TRUNK -> SummitArchPaths(
                p1 = parseSvgPath("M24 126 H152"),
                p2 = parseSvgPath("M40 126 V64 C 40 26, 136 26, 136 64 V126 H116 V66 C 116 44, 60 44, 60 66 V126 Z"),
                p3 = parseSvgPath("M48 54 L60 60 M58 38 L66 48 M76 30 L80 42 M100 30 L96 42 M118 38 L110 48 M128 54 L116 60"),
                p4 = parseSvgPath("M82 26 H94 L92 44 H84 Z")
            )
            HabitMasteryTier.IDENTITY -> SummitArchPaths(
                p1 = parseSvgPath("M30 128 H146 M38 120 H138"),
                p2 = parseSvgPath("M44 120 V62 H132 V120 M40 62 L88 36 L136 62 Z"),
                p3 = parseSvgPath("M56 70 V114 M74 70 V114 M102 70 V114 M120 70 V114"),
                star = parseSvgPath("M88 14 L91 22 L99 23 L93 28 L95 36 L88 32 L81 36 L83 28 L77 23 L85 22Z")
            )
        }
    }
}

internal fun DrawScope.drawSummitScene(
    tier: HabitMasteryTier,
    paths: SummitArchPaths,
    p: Color,
    t: Color,
    sceneAlpha: Float,
    pulseFrac: Float,
    swayDeg: Float,
    sway7Deg: Float,
    flowPhase: Float,
    gear30Deg: Float
) {
    val sc = 1f + 0.12f * pulseFrac
    val pa = 0.75f + 0.25f * pulseFrac
    when (tier) {
        HabitMasteryTier.SEED -> {
            drawPath(paths.p1, p.copy(alpha = 0.3f * sceneAlpha), style = Stroke(1.2f, join = StrokeJoin.Round))
            drawPath(paths.p2, p.copy(alpha = 0.25f * sceneAlpha))
            drawPath(paths.p2, p.copy(alpha = sceneAlpha), style = Stroke(1.6f, join = StrokeJoin.Round))
            drawPath(paths.p3, p.copy(alpha = sceneAlpha), style = Stroke(1.2f))
            drawPath(paths.p4, p.copy(alpha = 0.5f * sceneAlpha), style = Stroke(1f))
            drawCircle(t.copy(alpha = 0.7f * pa * sceneAlpha), radius = 5f * sc, center = Offset(110f, 116f))
            drawPath(
                paths.flow,
                t.copy(alpha = sceneAlpha),
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 6f), flowPhase))
            )
        }
        HabitMasteryTier.SPROUT -> {
            drawPath(paths.p1, p.copy(alpha = 0.08f * sceneAlpha))
            drawPath(paths.p1, p.copy(alpha = 0.45f * sceneAlpha), style = Stroke(1.3f, join = StrokeJoin.Round))
            drawPath(
                paths.p2,
                p.copy(alpha = 0.5f * sceneAlpha),
                style = Stroke(1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f))
            )
            drawPath(
                paths.p2,
                t.copy(alpha = sceneAlpha),
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 90f), flowPhase))
            )
            rotate(degrees = swayDeg, pivot = Offset(109f, 70f)) {
                drawPath(paths.p3, t.copy(alpha = sceneAlpha), style = Stroke(1.6f))
                drawPath(paths.p4, t.copy(alpha = sceneAlpha))
            }
        }
        HabitMasteryTier.ROOT -> {
            drawPath(paths.p1, p.copy(alpha = 0.1f * sceneAlpha))
            drawPath(paths.p1, p.copy(alpha = 0.5f * sceneAlpha), style = Stroke(1.3f, join = StrokeJoin.Round))
            drawPath(
                paths.p2,
                p.copy(alpha = 0.45f * sceneAlpha),
                style = Stroke(1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f))
            )
            drawPath(
                paths.p2,
                t.copy(alpha = sceneAlpha),
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 90f), flowPhase))
            )
            drawCircle(t.copy(alpha = pa * sceneAlpha), radius = 4f * sc, center = Offset(88f, 84f))
            drawPath(paths.p3, Color.White.copy(alpha = 0.5f * sceneAlpha), style = Stroke(1.4f))
        }
        HabitMasteryTier.TRUNK -> {
            drawPath(paths.p1, p.copy(alpha = 0.12f * sceneAlpha))
            drawPath(paths.p1, p.copy(alpha = 0.55f * sceneAlpha), style = Stroke(1.4f, join = StrokeJoin.Round))
            drawPath(paths.p2, Color.White.copy(alpha = 0.5f * sceneAlpha), style = Stroke(1.4f))
            rotate(degrees = sway7Deg, pivot = Offset(34f, 36f)) {
                drawPath(paths.p3, t.copy(alpha = 0.14f * sceneAlpha))
                drawPath(paths.p3, t.copy(alpha = 0.5f * sceneAlpha), style = Stroke(1.2f))
            }
            drawPath(
                paths.flow,
                t.copy(alpha = sceneAlpha),
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 90f), flowPhase))
            )
        }
        HabitMasteryTier.IDENTITY -> {
            rotate(degrees = gear30Deg, pivot = Offset(92f, 34f)) {
                drawPath(paths.p1, t.copy(alpha = 0.4f * sceneAlpha), style = Stroke(1.2f, cap = StrokeCap.Round))
            }
            drawCircle(t.copy(alpha = 0.22f * sceneAlpha), radius = 16f, center = Offset(92f, 34f))
            drawCircle(t.copy(alpha = 0.6f * sceneAlpha), radius = 16f, center = Offset(92f, 34f), style = Stroke(1.2f))
            drawPath(paths.p2, p.copy(alpha = 0.16f * sceneAlpha))
            drawPath(paths.p2, t.copy(alpha = 0.7f * sceneAlpha), style = Stroke(1.4f, join = StrokeJoin.Round))
            drawPath(paths.p3, Color.White.copy(alpha = 0.6f * sceneAlpha), style = Stroke(1.4f))
            rotate(degrees = swayDeg, pivot = Offset(92f, 48f)) {
                drawPath(paths.p4, Color.White.copy(alpha = 0.85f * sceneAlpha), style = Stroke(1.6f))
                drawPath(paths.p5, Color.White.copy(alpha = 0.85f * sceneAlpha))
            }
        }
    }
}

internal fun DrawScope.drawArchitectureScene(
    tier: HabitMasteryTier,
    paths: SummitArchPaths,
    p: Color,
    t: Color,
    sceneAlpha: Float,
    pulseFrac: Float,
    flowPhase: Float,
    gear28Deg: Float
) {
    val sc = 1f + 0.12f * pulseFrac
    val pa = 0.75f + 0.25f * pulseFrac
    when (tier) {
        HabitMasteryTier.SEED -> {
            drawPath(paths.p1, p.copy(alpha = 0.18f * sceneAlpha), style = Stroke(0.8f))
            drawPath(paths.p2, p.copy(alpha = 0.25f * sceneAlpha))
            drawPath(paths.p2, p.copy(alpha = sceneAlpha), style = Stroke(1.6f))
            drawPath(
                paths.flow,
                t.copy(alpha = sceneAlpha),
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), flowPhase))
            )
            drawCircle(t.copy(alpha = pa * sceneAlpha), radius = 3f * sc, center = Offset(88f, 107f))
        }
        HabitMasteryTier.SPROUT -> {
            drawPath(paths.p1, p.copy(alpha = 0.5f * sceneAlpha), style = Stroke(1.2f))
            drawPath(paths.p2, p.copy(alpha = 0.2f * sceneAlpha))
            drawPath(paths.p2, p.copy(alpha = sceneAlpha), style = Stroke(1.3f))
            scale(scale = sc, pivot = Offset(86f, 81f)) {
                drawPath(paths.p3, t.copy(alpha = 0.25f * pa * sceneAlpha))
                drawPath(paths.p3, t.copy(alpha = pa * sceneAlpha), style = Stroke(1.3f))
            }
        }
        HabitMasteryTier.ROOT -> {
            drawPath(paths.p1, p.copy(alpha = 0.6f * sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.p2, p.copy(alpha = 0.18f * sceneAlpha))
            drawPath(paths.p2, p.copy(alpha = sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.p3, p.copy(alpha = sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.p4, p.copy(alpha = 0.35f * sceneAlpha), style = Stroke(0.8f))
            drawPath(
                paths.flow,
                t.copy(alpha = sceneAlpha),
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 90f), flowPhase))
            )
        }
        HabitMasteryTier.TRUNK -> {
            drawPath(paths.p1, p.copy(alpha = 0.6f * sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.p2, p.copy(alpha = 0.18f * sceneAlpha))
            drawPath(paths.p2, p.copy(alpha = sceneAlpha), style = Stroke(1.5f, join = StrokeJoin.Round))
            drawPath(paths.p3, p.copy(alpha = 0.5f * sceneAlpha), style = Stroke(1.2f))
            scale(scale = sc, pivot = Offset(88f, 35f)) {
                drawPath(paths.p4, t.copy(alpha = 0.45f * pa * sceneAlpha))
                drawPath(paths.p4, t.copy(alpha = pa * sceneAlpha), style = Stroke(1.4f))
            }
        }
        HabitMasteryTier.IDENTITY -> {
            rotate(degrees = gear28Deg, pivot = Offset(88f, 20f)) {
                drawCircle(
                    color = t.copy(alpha = 0.55f * sceneAlpha),
                    radius = 24f,
                    center = Offset(88f, 20f),
                    style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 5f), 0f))
                )
            }
            drawPath(paths.p1, t.copy(alpha = 0.7f * sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.p2, p.copy(alpha = 0.2f * sceneAlpha))
            drawPath(paths.p2, t.copy(alpha = sceneAlpha), style = Stroke(1.5f, join = StrokeJoin.Round))
            drawPath(paths.p3, t.copy(alpha = 0.6f * sceneAlpha), style = Stroke(1.3f))
            translate(left = 0f, top = -8f) {
                drawPath(paths.star, Color.White.copy(alpha = 0.85f * sceneAlpha))
            }
        }
    }
}
