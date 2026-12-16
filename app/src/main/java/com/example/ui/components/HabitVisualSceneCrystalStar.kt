package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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

internal class CrystalStarPaths(
    val p1: Path = Path(),
    val p2: Path = Path(),
    val p3: Path = Path(),
    val p4: Path = Path(),
    val p5: Path = Path(),
    val flow: Path = Path(),
    val star: Path = Path()
) {
    companion object {
        fun crystalForTier(tier: HabitMasteryTier): CrystalStarPaths = when (tier) {
            HabitMasteryTier.SEED -> CrystalStarPaths(
                p1 = parseSvgPath("M0 96 C 50 90, 110 100, 170 92"),
                p2 = parseSvgPath("M0 96 C 50 90, 110 100, 170 92 L170 132 L0 132Z"),
                p3 = parseSvgPath("M68 96 L74 82 L92 78 L104 86 L100 98 Z"),
                p4 = parseSvgPath("M74 82 L84 90 L92 78 M84 90 L100 98")
            )
            HabitMasteryTier.SPROUT -> CrystalStarPaths(
                p1 = parseSvgPath("M0 104 C 50 98, 110 108, 170 100"),
                p2 = parseSvgPath("M0 104 C 50 98, 110 108, 170 100 L170 132 L0 132Z"),
                p3 = parseSvgPath("M78 104 L78 52 L88 38 L98 52 L98 104 Z"),
                p4 = parseSvgPath("M88 38 L88 104"),
                flow = parseSvgPath("M82 100 L82 54 L88 44")
            )
            HabitMasteryTier.ROOT -> CrystalStarPaths(
                p1 = parseSvgPath("M0 112 C 50 106, 110 116, 170 108"),
                p2 = parseSvgPath("M60 112 L56 70 L64 58 L72 70 L74 112Z M76 112 L76 40 L88 22 L100 40 L100 112Z M102 112 L106 64 L116 52 L122 66 L116 112Z"),
                p3 = parseSvgPath("M88 22 V112 M64 58 V112 M116 52 L112 112"),
                flow = parseSvgPath("M80 108 L80 42 L88 28"),
                star = parseSvgPath("M5 0 L6 4 L10 5 L6 6 L5 10 L4 6 L0 5 L4 4Z")
            )
            HabitMasteryTier.TRUNK -> CrystalStarPaths(
                p1 = parseSvgPath("M58 50 L72 32 L104 32 L118 50 L88 98 Z"),
                p2 = parseSvgPath("M58 50 H118 M72 32 L80 50 L88 32 L96 50 L104 32 M80 50 L88 98 L96 50"),
                p3 = parseSvgPath("M88 112 V126 M66 104 L58 114 M110 104 L118 114")
            )
            HabitMasteryTier.IDENTITY -> CrystalStarPaths(
                p1 = parseSvgPath("M88 0 V14 M88 98 V112 M32 56 H46 M130 56 H144 M48 16 L58 26 M128 16 L118 26 M48 96 L58 86 M128 96 L118 86"),
                p2 = parseSvgPath("M54 44 L70 22 L106 22 L122 44 L88 94 Z"),
                p3 = parseSvgPath("M54 44 H122 M70 22 L78 44 L88 22 L98 44 L106 22 M78 44 L88 94 L98 44 M54 44 L88 94 M122 44 L88 94"),
                star = parseSvgPath("M88 6 L91 15 L100 16 L93 22 L95 31 L88 26 L81 31 L83 22 L76 16 L85 15Z")
            )
        }

        fun starForTier(tier: HabitMasteryTier): CrystalStarPaths = when (tier) {
            HabitMasteryTier.SEED -> CrystalStarPaths()
            HabitMasteryTier.SPROUT -> CrystalStarPaths(
                p1 = parseSvgPath("M60 84 L118 42")
            )
            HabitMasteryTier.ROOT -> CrystalStarPaths(
                p1 = parseSvgPath("M34 96 L62 70 L92 80 L118 44 L150 34 M92 80 L104 112"),
                flow = parseSvgPath("M34 96 L62 70 L92 80 L118 44 L150 34")
            )
            HabitMasteryTier.TRUNK -> CrystalStarPaths(
                p1 = parseSvgPath("M70 56 C 82 62, 100 60, 110 52")
            )
            HabitMasteryTier.IDENTITY -> CrystalStarPaths(
                p1 = parseSvgPath("M90 60 C 90 40, 120 36, 128 56 C 138 82, 104 102, 78 92 C 44 80, 44 36, 78 22 C 112 8, 152 28, 156 62"),
                p2 = parseSvgPath("M90 60 C 90 80, 60 84, 52 64 C 42 38, 76 18, 102 28 C 136 40, 136 84, 102 98 C 68 112, 28 92, 24 58")
            )
        }
    }
}

internal fun DrawScope.drawCrystalScene(
    tier: HabitMasteryTier,
    paths: CrystalStarPaths,
    p: Color,
    t: Color,
    sceneAlpha: Float,
    pulseFrac: Float,
    flowPhase: Float,
    gear24RevDeg: Float,
    gear26Deg: Float,
    gear40RevDeg: Float,
    twkFrac: Float
) {
    when (tier) {
        HabitMasteryTier.SEED -> {
            drawPath(paths.p1, p.copy(alpha = 0.5f * sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.p2, p.copy(alpha = 0.06f * sceneAlpha))
            drawPath(paths.p3, p.copy(alpha = 0.22f * sceneAlpha))
            drawPath(paths.p3, p.copy(alpha = sceneAlpha), style = Stroke(1.5f, join = StrokeJoin.Round))
            drawPath(paths.p4, p.copy(alpha = 0.6f * sceneAlpha), style = Stroke(1f))
            val sc = 1f + 0.12f * pulseFrac
            val pa = (0.75f + 0.25f * pulseFrac) * sceneAlpha
            drawCircle(t.copy(alpha = pa), radius = 3f * sc, center = Offset(92f, 80f))
        }
        HabitMasteryTier.SPROUT -> {
            drawPath(paths.p1, p.copy(alpha = 0.5f * sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.p2, p.copy(alpha = 0.06f * sceneAlpha))
            val sc = 1f + 0.12f * pulseFrac
            val pa = (0.75f + 0.25f * pulseFrac) * sceneAlpha
            scale(scale = sc, pivot = Offset(88f, 104f)) {
                drawPath(paths.p3, p.copy(alpha = 0.22f * pa))
                drawPath(paths.p3, p.copy(alpha = pa), style = Stroke(1.6f, join = StrokeJoin.Round))
                drawPath(paths.p4, t.copy(alpha = 0.7f * pa), style = Stroke(1.2f))
            }
            drawPath(
                paths.flow,
                t.copy(alpha = sceneAlpha),
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 90f), flowPhase))
            )
        }
        HabitMasteryTier.ROOT -> {
            drawPath(paths.p1, p.copy(alpha = 0.5f * sceneAlpha), style = Stroke(1.4f))
            drawPath(paths.p2, p.copy(alpha = 0.20f * sceneAlpha))
            drawPath(paths.p2, p.copy(alpha = sceneAlpha), style = Stroke(1.5f, join = StrokeJoin.Round))
            drawPath(paths.p3, t.copy(alpha = 0.6f * sceneAlpha), style = Stroke(1f))
            drawPath(
                paths.flow,
                t.copy(alpha = sceneAlpha),
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 90f), flowPhase))
            )
            // svg class="twk" x="94" y="16" width="10" height="10"
            val twkAlpha = (0.1f + 0.9f * twkFrac) * sceneAlpha
            val twkScale = 0.6f + 0.4f * twkFrac
            translate(left = 94f, top = 16f) {
                scale(scale = twkScale, pivot = Offset(5f, 5f)) {
                    drawPath(paths.star, Color.White.copy(alpha = twkAlpha))
                }
            }
        }
        HabitMasteryTier.TRUNK -> {
            rotate(degrees = gear24RevDeg, pivot = Offset(88f, 62f)) {
                drawCircle(
                    color = p.copy(alpha = 0.35f * sceneAlpha),
                    radius = 50f,
                    center = Offset(88f, 62f),
                    style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 7f), 0f))
                )
            }
            drawPath(paths.p1, p.copy(alpha = 0.22f * sceneAlpha))
            drawPath(paths.p1, p.copy(alpha = sceneAlpha), style = Stroke(1.6f, join = StrokeJoin.Round))
            drawPath(paths.p2, t.copy(alpha = 0.7f * sceneAlpha), style = Stroke(1.1f))
            val sc = 1f + 0.12f * pulseFrac
            val pa = (0.75f + 0.25f * pulseFrac) * 0.5f * sceneAlpha
            scale(scale = sc, pivot = Offset(88f, 115f)) {
                drawPath(paths.p3, t.copy(alpha = pa), style = Stroke(1.2f, cap = StrokeCap.Round))
            }
        }
        HabitMasteryTier.IDENTITY -> {
            rotate(degrees = gear26Deg, pivot = Offset(88f, 56f)) {
                drawCircle(
                    color = t.copy(alpha = 0.6f * sceneAlpha),
                    radius = 54f,
                    center = Offset(88f, 56f),
                    style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 6f), 0f))
                )
            }
            rotate(degrees = gear40RevDeg, pivot = Offset(88f, 56f)) {
                drawPath(paths.p1, t.copy(alpha = 0.35f * sceneAlpha), style = Stroke(1f))
            }
            drawPath(paths.p2, p.copy(alpha = 0.3f * sceneAlpha))
            drawPath(paths.p2, t.copy(alpha = sceneAlpha), style = Stroke(1.6f, join = StrokeJoin.Round))
            drawPath(paths.p3, Color.White.copy(alpha = 0.55f * sceneAlpha), style = Stroke(1f))
            translate(left = 30f, top = -6f) {
                scale(scale = 0.7f, pivot = Offset.Zero) {
                    drawPath(paths.star, Color.White.copy(alpha = 0.85f * sceneAlpha))
                }
            }
        }
    }
}

internal fun DrawScope.drawStarScene(
    tier: HabitMasteryTier,
    paths: CrystalStarPaths,
    p: Color,
    t: Color,
    sceneAlpha: Float,
    pulseFrac: Float,
    flowPhase: Float,
    gear9Deg: Float,
    gear30Deg: Float
) {
    val sc = 1f + 0.12f * pulseFrac
    val pa = 0.75f + 0.25f * pulseFrac
    when (tier) {
        HabitMasteryTier.SEED -> {
            drawCircle(p.copy(alpha = 0.14f * pa * sceneAlpha), radius = 16f * sc, center = Offset(92f, 64f))
            drawCircle(t.copy(alpha = sceneAlpha), radius = 3.5f, center = Offset(92f, 64f))
            listOf(Triple(30f, 30f, 1f), Triple(140f, 22f, 1.2f), Triple(150f, 100f, 1f), Triple(50f, 110f, 1f)).forEach { (cx, cy, r) ->
                drawCircle(p.copy(alpha = 0.4f * sceneAlpha), radius = r, center = Offset(cx, cy))
            }
        }
        HabitMasteryTier.SPROUT -> {
            drawPath(paths.p1, p.copy(alpha = 0.4f * sceneAlpha), style = Stroke(1.2f))
            drawPath(
                paths.p1,
                t.copy(alpha = sceneAlpha),
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 90f), flowPhase))
            )
            drawCircle(p.copy(alpha = 0.14f * pa * sceneAlpha), radius = 12f * sc, center = Offset(60f, 84f))
            drawCircle(t.copy(alpha = sceneAlpha), radius = 3.5f, center = Offset(60f, 84f))
            drawCircle(p.copy(alpha = 0.14f * pa * sceneAlpha), radius = 14f * sc, center = Offset(118f, 42f))
            drawCircle(Color.White.copy(alpha = sceneAlpha), radius = 4f, center = Offset(118f, 42f))
            drawCircle(p.copy(alpha = 0.4f * sceneAlpha), radius = 1f, center = Offset(30f, 30f))
            drawCircle(p.copy(alpha = 0.4f * sceneAlpha), radius = 1f, center = Offset(150f, 100f))
        }
        HabitMasteryTier.ROOT -> {
            drawPath(paths.p1, p.copy(alpha = 0.45f * sceneAlpha), style = Stroke(1.2f))
            drawPath(
                paths.flow,
                t.copy(alpha = sceneAlpha),
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 90f), flowPhase))
            )
            listOf(Triple(34f, 96f, 2.5f), Triple(62f, 70f, 3f), Triple(92f, 80f, 3.5f), Triple(104f, 112f, 2.5f), Triple(150f, 34f, 2.5f)).forEach { (cx, cy, r) ->
                drawCircle(t.copy(alpha = sceneAlpha), radius = r, center = Offset(cx, cy))
            }
            drawCircle(Color.White.copy(alpha = sceneAlpha), radius = 4.5f, center = Offset(118f, 44f))
            drawCircle(p.copy(alpha = 0.16f * pa * sceneAlpha), radius = 14f * sc, center = Offset(118f, 44f))
        }
        HabitMasteryTier.TRUNK -> {
            val orbitOval = Path().apply { addOval(Rect(90f - 64f, 62f - 22f, 90f + 64f, 62f + 22f)) }
            rotate(degrees = -14f, pivot = Offset(90f, 62f)) {
                drawPath(orbitOval, p.copy(alpha = 0.45f * sceneAlpha), style = Stroke(1.2f))
            }
            drawCircle(p.copy(alpha = 0.22f * sceneAlpha), radius = 22f, center = Offset(90f, 62f))
            drawCircle(p.copy(alpha = sceneAlpha), radius = 22f, center = Offset(90f, 62f), style = Stroke(1.6f))
            drawPath(paths.p1, t.copy(alpha = 0.6f * sceneAlpha), style = Stroke(1.4f, cap = StrokeCap.Round))
            rotate(degrees = gear9Deg, pivot = Offset(90f, 62f)) {
                drawCircle(t.copy(alpha = sceneAlpha), radius = 5f, center = Offset(154f, 62f))
            }
            drawCircle(p.copy(alpha = 0.08f * pa * sceneAlpha), radius = 34f * sc, center = Offset(90f, 62f))
        }
        HabitMasteryTier.IDENTITY -> {
            rotate(degrees = gear30Deg, pivot = Offset(90f, 60f)) {
                drawPath(paths.p1, t.copy(alpha = 0.60f * sceneAlpha), style = Stroke(1.6f, cap = StrokeCap.Round))
                drawPath(paths.p2, p.copy(alpha = 0.55f * sceneAlpha), style = Stroke(1.6f, cap = StrokeCap.Round))
            }
            drawCircle(Color.White.copy(alpha = 0.85f * sceneAlpha), radius = 8f, center = Offset(90f, 60f))
            drawCircle(t.copy(alpha = 0.18f * pa * sceneAlpha), radius = 22f * sc, center = Offset(90f, 60f))
        }
    }
}
