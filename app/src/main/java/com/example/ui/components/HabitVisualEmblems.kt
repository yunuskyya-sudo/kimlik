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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.preferences.HabitVisualStyle
import com.example.domain.model.HabitMasteryTier
import kotlin.math.sin

internal fun parseSvgPath(pathData: String): Path =
    PathParser().parsePathString(pathData).toPath()

/**
 * 24x24 viewBox'li, tarza ve seviyeye ozel amblem simgesi.
 * Tum SVG path verileri kaynak HTML dosyalarindan birebir alinir ve
 * PathParser().parsePathString(d).toPath() ile cizilir.
 */
@Composable
fun HabitTierEmblemIcon(
    style: HabitVisualStyle,
    tier: HabitMasteryTier,
    iconColor: Color,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    val needsSway = style == HabitVisualStyle.TREE && tier == HabitMasteryTier.SPROUT && animationsEnabled
    val swayTransition = if (needsSway) {
        rememberInfiniteTransition(label = "emblem_sway_${tier.level}")
    } else {
        null
    }
    val swayAngleState = if (swayTransition != null) {
        swayTransition.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1700, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "emblem_sway_angle"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val paths = remember(style, tier) {
        EmblemSvgPaths.forStyleAndTier(style, tier)
    }

    Canvas(modifier = modifier.size(iconSize.coerceAtLeast(0.dp))) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val sx = (size.width / 24f).coerceAtLeast(0f)
        val sy = (size.height / 24f).coerceAtLeast(0f)
        val stroke = Stroke(
            width = 1.8f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            val angle = if (needsSway) {
                sin((swayAngleState.value / 5f) * (Math.PI.toFloat() / 2f)) * 5f
            } else {
                0f
            }
            if (angle != 0f) {
                rotate(degrees = angle, pivot = Offset(12f, 21f)) {
                    drawEmblemCommands(paths, iconColor, stroke)
                }
            } else {
                drawEmblemCommands(paths, iconColor, stroke)
            }
        }
    }
}

private fun DrawScope.drawEmblemCommands(
    commands: EmblemGlyphSpec,
    iconColor: Color,
    stroke: Stroke
) {
    commands.strokePaths.forEach { path ->
        drawPath(path = path, color = iconColor, style = stroke)
    }
    commands.dashedStrokePaths.forEach { (path, dash) ->
        drawPath(
            path = path,
            color = iconColor,
            style = Stroke(
                width = 1.8f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(dash, 0f)
            )
        )
    }
    commands.circles.forEach { c ->
        if (c.filled) {
            drawCircle(color = iconColor, radius = c.r, center = Offset(c.cx, c.cy))
        } else {
            drawCircle(color = iconColor, radius = c.r, center = Offset(c.cx, c.cy), style = stroke)
        }
    }
    commands.ellipses.forEach { e ->
        val oval = Path().apply {
            addOval(Rect(e.cx - e.rx, e.cy - e.ry, e.cx + e.rx, e.cy + e.ry))
        }
        if (e.rotationDeg != 0f) {
            rotate(degrees = e.rotationDeg, pivot = Offset(e.cx, e.cy)) {
                drawPath(path = oval, color = iconColor, style = stroke)
            }
        } else {
            drawPath(path = oval, color = iconColor, style = stroke)
        }
    }
    commands.rects.forEach { r ->
        val rectPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = r.x,
                    top = r.y,
                    right = r.x + r.w,
                    bottom = r.y + r.h,
                    cornerRadius = CornerRadius(r.rx, r.rx)
                )
            )
        }
        drawPath(path = rectPath, color = iconColor, style = stroke)
    }
}

private data class EmblemCircle(val cx: Float, val cy: Float, val r: Float, val filled: Boolean = false)
private data class EmblemEllipse(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val rotationDeg: Float = 0f)
private data class EmblemRect(val x: Float, val y: Float, val w: Float, val h: Float, val rx: Float = 0f)

private data class EmblemGlyphSpec(
    val strokePaths: List<Path> = emptyList(),
    val dashedStrokePaths: List<Pair<Path, FloatArray>> = emptyList(),
    val circles: List<EmblemCircle> = emptyList(),
    val ellipses: List<EmblemEllipse> = emptyList(),
    val rects: List<EmblemRect> = emptyList()
)

private object EmblemSvgPaths {
    fun forStyleAndTier(style: HabitVisualStyle, tier: HabitMasteryTier): EmblemGlyphSpec = when (style) {
        HabitVisualStyle.TREE -> when (tier) {
            HabitMasteryTier.SEED -> EmblemGlyphSpec(
                ellipses = listOf(EmblemEllipse(12f, 14f, 4.5f, 5.5f)),
                strokePaths = listOf(parseSvgPath("M12 8.5 C 12 6, 13 4.5, 15 4"))
            )
            HabitMasteryTier.SPROUT -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M12 21 V 11"),
                    parseSvgPath("M12 13 C 8 13, 5.5 10.5, 5.5 7 C 9 7, 12 9, 12 13 Z"),
                    parseSvgPath("M12 11 C 15.5 11, 18.5 8.5, 18.5 5 C 14.5 5, 12 7.5, 12 11 Z")
                )
            )
            HabitMasteryTier.ROOT -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M12 15 V 6"),
                    parseSvgPath("M12 9 C 9 9, 7 7, 7 4.5 C 10 4.5, 12 6.5, 12 9 Z"),
                    parseSvgPath("M12 8 C 15 8, 17 6, 17 3.5 C 14 3.5, 12 5.5, 12 8 Z"),
                    parseSvgPath("M4 15 H 20"),
                    parseSvgPath("M12 15 C 12 18, 9 19, 7 21"),
                    parseSvgPath("M12 15 C 12 18, 15 19, 17 21"),
                    parseSvgPath("M12 15 V 21")
                )
            )
            HabitMasteryTier.TRUNK -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M12 21 V 10"),
                    parseSvgPath("M12 14 L 7.5 10.5"),
                    parseSvgPath("M12 12 L 16.5 8.5"),
                    parseSvgPath("M8 21 H 16")
                ),
                circles = listOf(
                    EmblemCircle(12f, 6.5f, 3.5f),
                    EmblemCircle(6.5f, 9.5f, 2.2f),
                    EmblemCircle(17.5f, 7.5f, 2.2f)
                )
            )
            HabitMasteryTier.IDENTITY -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M12 3 L 14.6 8.6 L 20.5 9.3 L 16.1 13.3 L 17.3 19.2 L 12 16.2 L 6.7 19.2 L 7.9 13.3 L 3.5 9.3 L 9.4 8.6 Z")
                ),
                circles = listOf(EmblemCircle(12f, 11.6f, 1.6f, filled = true))
            )
        }

        HabitVisualStyle.CRYSTAL -> when (tier) {
            HabitMasteryTier.SEED -> EmblemGlyphSpec(
                strokePaths = listOf(parseSvgPath("M5 15 L8 9 L15 8 L19 12 L17 17 Z"))
            )
            HabitMasteryTier.SPROUT -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M9 21 V8 L12 3 L15 8 V21 Z"),
                    parseSvgPath("M12 3 V21")
                )
            )
            HabitMasteryTier.ROOT -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M5 21 L4 11 L7 7 L10 11 V21Z M10 21 V7 L13 3 L16 7 V21Z M16 21 L17 11 L19 9 L21 12 L19 21Z")
                )
            )
            HabitMasteryTier.TRUNK -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M4 9 L7 5 H17 L20 9 L12 20 Z"),
                    parseSvgPath("M4 9 H20 M9 9 L12 20 L15 9")
                )
            )
            HabitMasteryTier.IDENTITY -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M3 9 L7 4 H17 L21 9 L12 21 Z"),
                    parseSvgPath("M3 9 H21 M8 9 L12 4 L16 9 M8 9 L12 21 L16 9")
                )
            )
        }

        HabitVisualStyle.STAR -> when (tier) {
            HabitMasteryTier.SEED -> EmblemGlyphSpec(
                circles = listOf(EmblemCircle(12f, 12f, 2.5f)),
                strokePaths = listOf(parseSvgPath("M12 4 V7 M12 17 V20 M4 12 H7 M17 12 H20"))
            )
            HabitMasteryTier.SPROUT -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M12 3 L14.2 9.3 L21 9.5 L15.6 13.6 L17.6 20 L12 16.2 L6.4 20 L8.4 13.6 L3 9.5 L9.8 9.3 Z")
                )
            )
            HabitMasteryTier.ROOT -> EmblemGlyphSpec(
                strokePaths = listOf(parseSvgPath("M4 17 L9 11 L14 13 L20 5")),
                circles = listOf(
                    EmblemCircle(4f, 17f, 1.5f),
                    EmblemCircle(9f, 11f, 1.5f),
                    EmblemCircle(14f, 13f, 1.5f),
                    EmblemCircle(20f, 5f, 1.5f)
                )
            )
            HabitMasteryTier.TRUNK -> EmblemGlyphSpec(
                circles = listOf(EmblemCircle(12f, 12f, 4.5f)),
                ellipses = listOf(EmblemEllipse(12f, 12f, 10f, 4f, rotationDeg = -20f))
            )
            HabitMasteryTier.IDENTITY -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M12 12 C 12 8, 17 7, 18 11 C 19 16, 13 19, 9 17 C 4 14, 5 6, 11 4 C 16 3, 21 6, 21 11")
                ),
                circles = listOf(EmblemCircle(12f, 12f, 1.3f))
            )
        }

        HabitVisualStyle.SUMMIT -> when (tier) {
            HabitMasteryTier.SEED -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M4 20 L12 7 L20 20 Z"),
                    parseSvgPath("M12 7 V20")
                )
            )
            HabitMasteryTier.SPROUT -> EmblemGlyphSpec(
                strokePaths = listOf(parseSvgPath("M3 20 L10 9 L14 14 L18 6 L21 20")),
                dashedStrokePaths = listOf(
                    parseSvgPath("M6 20 C 9 17, 11 16, 14 14") to floatArrayOf(2f, 2f)
                )
            )
            HabitMasteryTier.ROOT -> EmblemGlyphSpec(
                strokePaths = listOf(parseSvgPath("M3 20 L9 13 L13 16 L18 5 L21 20 Z")),
                circles = listOf(EmblemCircle(13f, 12f, 1.3f))
            )
            HabitMasteryTier.TRUNK -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M2 20 L7 13 L11 15 L15 6 L18 11 L22 20 Z"),
                    parseSvgPath("M13 10 L15 6 L17 9")
                )
            )
            HabitMasteryTier.IDENTITY -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M3 21 L12 8 L21 21 Z"),
                    parseSvgPath("M12 8 V3 L16 4.5 L12 6")
                )
            )
        }

        HabitVisualStyle.ARCHITECTURE -> when (tier) {
            HabitMasteryTier.SEED -> EmblemGlyphSpec(
                rects = listOf(EmblemRect(4f, 14f, 16f, 6f, 1f)),
                dashedStrokePaths = listOf(
                    parseSvgPath("M4 10 H20") to floatArrayOf(2f, 2f)
                )
            )
            HabitMasteryTier.SPROUT -> EmblemGlyphSpec(
                rects = listOf(
                    EmblemRect(3f, 15f, 8f, 5f),
                    EmblemRect(13f, 15f, 8f, 5f),
                    EmblemRect(8f, 9f, 8f, 5f)
                )
            )
            HabitMasteryTier.ROOT -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M3 21 H21 M7 19 V7 M17 19 V7 M5 7 H9 M15 7 H19 M5 5 H9 M15 5 H19")
                )
            )
            HabitMasteryTier.TRUNK -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M4 21 V11 C 4 4, 20 4, 20 11 V21 H16 V12 C 16 8, 8 8, 8 12 V21 Z"),
                    parseSvgPath("M11 4 H13")
                )
            )
            HabitMasteryTier.IDENTITY -> EmblemGlyphSpec(
                strokePaths = listOf(
                    parseSvgPath("M3 21 H21 M5 21 V10 H19 V21 M4 10 L12 4 L20 10"),
                    parseSvgPath("M9 13 V19 M15 13 V19")
                )
            )
        }
    }
}
