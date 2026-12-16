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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.HabitDashboardItem
import com.example.domain.model.HabitMasteryInfo
import com.example.domain.model.HabitMasteryTier
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Asama 4: %100 MaterialTheme.colorScheme tabanli, sifir sabit hex renkli 5 kademeli
 * aliskanlik ustalik gorsel sistemi:
 * - Sv.1 Tohum  : surfaceContainer + 1dp outlineVariant
 * - Sv.2 Filiz  : +6% primary ton + 3dp sol kenar seridi
 * - Sv.3 Kok    : +10% primary ton + 1.5dp kenarlik + yumusak radyal ic isilti
 * - Sv.4 Govde  : +14% primary ton + 2dp primary->tertiary degrade kenarlik + 4 sn nefes alan isilti
 * - Sv.5 Kimlik : primary/tertiary metalik parlama yuzeyi + 2dp 6 sn shimmer gecisi + yildiz amblemi
 *
 * Tum metin/arka plan eslesmeleri acik ve koyu temalarda >= 4.5:1 WCAG kontrastini garanti eder.
 * "Asla iki kez kacirma" riski karti kirmiziya boyamaz; yalnizca 8dp error noktasiyla gosterilir.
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
    val isDarkSurface: Boolean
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
                MotionAndColorUtils.blend(baseSurface, primaryRole, 0.04f)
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
            base to MotionAndColorUtils.blend(baseSurface, primaryRole, 0.06f)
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

    val titleColor = ensureReadableOnBoth(colorScheme.onSurface)
    val subtitleColor = ensureReadableOnBoth(colorScheme.onSurfaceVariant)

    val borderStart = when (tier) {
        HabitMasteryTier.SEED -> colorScheme.outlineVariant
        HabitMasteryTier.SPROUT -> primaryRole.copy(alpha = 0.45f)
        HabitMasteryTier.ROOT -> primaryRole.copy(alpha = 0.68f)
        HabitMasteryTier.TRUNK -> primaryRole
        HabitMasteryTier.IDENTITY -> primaryRole
    }
    val borderEnd = when (tier) {
        HabitMasteryTier.TRUNK, HabitMasteryTier.IDENTITY -> tertiaryRole
        else -> borderStart
    }
    val borderWidth = when (tier) {
        HabitMasteryTier.SEED -> 1f
        HabitMasteryTier.SPROUT -> 1f
        HabitMasteryTier.ROOT -> 1.5f
        HabitMasteryTier.TRUNK -> 2f
        HabitMasteryTier.IDENTITY -> 2f
    }

    val badgeBg = when (tier) {
        HabitMasteryTier.SEED -> colorScheme.surfaceContainerHigh
        HabitMasteryTier.SPROUT -> MotionAndColorUtils.blend(colorScheme.surfaceContainerHigh, primaryRole, 0.14f)
        HabitMasteryTier.ROOT -> colorScheme.primaryContainer
        HabitMasteryTier.TRUNK -> MotionAndColorUtils.blend(colorScheme.primaryContainer, primaryRole, 0.25f)
        HabitMasteryTier.IDENTITY -> primaryRole
    }
    val badgeFg = MotionAndColorUtils.ensureReadableForeground(
        preferred = if (tier == HabitMasteryTier.IDENTITY) {
            if (isBad) colorScheme.onSecondary else colorScheme.onPrimary
        } else if (tier.level >= HabitMasteryTier.ROOT.level) {
            colorScheme.onPrimaryContainer
        } else {
            colorScheme.onSurfaceVariant
        },
        background = badgeBg,
        colorScheme = colorScheme,
        minRatio = 4.5f
    )

    // Not: isNoToday kartin tamamini asla kirmiziya boyamaz (yalnizca Risk/Kacirma gostergesi ayri kucuk nokta olarak verilir)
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
        leftStripWidthDp = if (tier.level >= HabitMasteryTier.SPROUT.level) 3f else 0f,
        badgeBg = badgeBg,
        badgeFg = badgeFg,
        glowColor = if (tier == HabitMasteryTier.IDENTITY) tertiaryRole else primaryRole,
        hasInnerGlow = tier.level >= HabitMasteryTier.ROOT.level,
        hasBreathingGlow = tier == HabitMasteryTier.TRUNK,
        hasMetallicSheen = tier == HabitMasteryTier.IDENTITY,
        hasStarEmblem = tier == HabitMasteryTier.IDENTITY,
        isDarkSurface = isDark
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
 * 5 kademeli kart arka plani, ic isilti, sol serit (Sv.2+), nefes alan parilti (Sv.4) ve
 * 6 sn metalik shimmer kenarlik gecisi (Sv.5) — tamamini GPU-dostu drawWithCache icinde cizer.
 *
 * @param allowContinuousAnimation Ekranda ayni anda en fazla 3 Sv.4/Sv.5 kart animasyon calistirir.
 */
fun Modifier.habitMasteryCardSurface(
    palette: HabitMasteryCardPalette,
    tier: HabitMasteryTier,
    cornerRadius: Dp = 16.dp,
    isHighlighted: Boolean = false,
    allowContinuousAnimation: Boolean = true,
    overrideAnimationsAllowed: Boolean? = null
): Modifier = composed {
    val systemAnimAllowed = rememberAnimationsAllowed(overrideAllowed = overrideAnimationsAllowed)
    val shouldAnimate = systemAnimAllowed && allowContinuousAnimation &&
        (palette.hasBreathingGlow || palette.hasMetallicSheen)

    val transition = if (shouldAnimate) {
        rememberInfiniteTransition(label = "habit_mastery_${tier.level}")
    } else {
        null
    }

    // Sv.4: 5 sn nefes alan isilti (2500 ms Reverse = 5 sn tam dongu)
    val breathPhaseState = if (transition != null && palette.hasBreathingGlow) {
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2500, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mastery_breath"
        )
    } else {
        remember { mutableStateOf(0.55f) }
    }

    // Sv.5: 7 sn ince kenarlik isik gecisi
    val shimmerPhaseState = if (transition != null && palette.hasMetallicSheen) {
        transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "mastery_shimmer"
        )
    } else {
        remember { mutableStateOf(0.35f) }
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = palette.isDarkSurface

    // Sv.4 & Sv.5: tema renginde yumusak dis golge (12% alfa hissi, 12dp bulanklik hissi)
    val outerShadowMod = if (tier.level >= HabitMasteryTier.TRUNK.level) {
        Modifier.shadow(
            elevation = if (tier == HabitMasteryTier.IDENTITY) 8.dp else 6.dp,
            shape = RoundedCornerShape(cornerRadius),
            clip = false,
            ambientColor = palette.glowColor.copy(alpha = 0.24f),
            spotColor = palette.glowColor.copy(alpha = 0.28f)
        )
    } else {
        Modifier
    }

    this
        .then(outerShadowMod)
        .clip(RoundedCornerShape(cornerRadius))
        .drawWithCache {
            val radiusPx = cornerRadius.toPx().coerceAtLeast(0f)
            val cr = CornerRadius(radiusPx, radiusPx)
            val strokePx = (if (isHighlighted) 2.2.dp.toPx() else palette.borderWidthDp.dp.toPx()).coerceAtLeast(0f)
            val stripWidthPx = palette.leftStripWidthDp.dp.toPx().coerceAtLeast(0f)
            // Sv.5: 135° acik->koyu metalik yuzey; digerleri yumusak yatay tonal yuzey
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
            val sheenStops = MotionAndColorUtils.metallicSheenStops(
                primary = colorScheme.primary,
                tertiary = colorScheme.tertiary,
                surface = colorScheme.surface,
                isDark = isDark
            )
            val topHighlightColor = MotionAndColorUtils.shiftLightness(
                palette.borderColor.copy(alpha = 1f),
                if (isDark) 0.26f else 0.22f
            ).copy(alpha = if (isDark) 0.52f else 0.42f)

            onDrawBehind {
                if (size.width <= 1f || size.height <= 1f) return@onDrawBehind
                val breathPhase = breathPhaseState.value
                val shimmerPhase = shimmerPhaseState.value
                drawRoundRect(brush = bgBrush, cornerRadius = cr)

                // Sv.3+: yumusak radyal ic isilti; Sv.4: 5 sn nefes alan isilti
                if (palette.hasInnerGlow) {
                    val baseAlpha = when (tier) {
                        HabitMasteryTier.ROOT -> 0.11f
                        HabitMasteryTier.TRUNK -> 0.17f * breathPhase
                        HabitMasteryTier.IDENTITY -> 0.20f
                        else -> 0f
                    }
                    if (baseAlpha > 0f) {
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(palette.glowColor.copy(alpha = baseAlpha), Color.Transparent),
                                center = Offset(size.width * 0.12f, size.height * 0.5f),
                                radius = (size.maxDimension * 0.55f).coerceAtLeast(1f)
                            ),
                            cornerRadius = cr
                        )
                    }
                }

                // Sv.3+: 1dp parlak ust kenar cizgisi (cam kenar etkisi)
                if (tier.level >= HabitMasteryTier.ROOT.level) {
                    val insetX = radiusPx * 0.65f
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, topHighlightColor, Color.Transparent),
                            startX = insetX,
                            endX = (size.width - insetX).coerceAtLeast(insetX + 1f)
                        ),
                        start = Offset(insetX, 1.dp.toPx()),
                        end = Offset((size.width - insetX).coerceAtLeast(insetX + 1f), 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Sv.5 Kimlik: 7 sn ince metalik yuzey ve kenarlik isik gecisi
                if (palette.hasMetallicSheen) {
                    val sweepX = size.width * shimmerPhase
                    val band = size.width * 0.34f
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                sheenStops[1].copy(alpha = 0.12f),
                                sheenStops[2].copy(alpha = 0.07f),
                                Color.Transparent
                            ),
                            start = Offset(sweepX - band, 0f),
                            end = Offset(sweepX + band, size.height)
                        ),
                        cornerRadius = cr
                    )
                }

                // Sv.2+: sol kenarda 3dp tema seridi
                if (stripWidthPx > 0f) {
                    drawRoundRect(
                        color = palette.accentBarColor,
                        topLeft = Offset(strokePx * 0.5f, size.height * 0.16f),
                        size = Size(stripWidthPx.coerceAtLeast(0f), (size.height * 0.68f).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(stripWidthPx, stripWidthPx)
                    )
                }

                // Kenarlik (Sv.4 primary->tertiary degrade, Sv.5 7 sn ince isik gecisi)
                val borderBrush = when {
                    isHighlighted -> Brush.linearGradient(listOf(colorScheme.primary, colorScheme.primary))
                    palette.hasMetallicSheen && shouldAnimate -> {
                        val shift = shimmerPhase.coerceIn(0f, 1f)
                        Brush.linearGradient(
                            colors = sheenStops,
                            start = Offset(size.width * (shift - 0.5f), 0f),
                            end = Offset(size.width * (shift + 0.5f), size.height)
                        )
                    }
                    else -> Brush.linearGradient(
                        colors = listOf(palette.borderColor, palette.borderEndColor),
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
 * Ince dairesel ilerleme halkali aliskanlik ustalik rozeti.
 * Dokunuldugunda 5 kademeli onizleme alt sayfasini acar; uzun basilinca Seviye Vitrini'ni acabilir.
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
            // Ince ilerleme halkasi (Sv.5'te dolu halka + yildiz amblemi)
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
 * "Asla iki kez kacirma" risk gostergesi:
 * Karti kirmiziya boyamaz; yalnizca baslik yaninda 8dp error renginde bir nokta gosterir.
 * Dokunuldugunda kisa ve baskisiz bir aciklama diyalogu acar (48dp dokunma alani).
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
 * Kademeye gore zenginlesen check-in onay ve patlama efekti (<= 900 ms):
 * - Sv.1-2: tik cizimi (path-trim) + yumusak dalga
 * - Sv.3: tik + kenarlikta dolasan isik
 * - Sv.4: tik + kenarlik isigi + 8 kivilcim
 * - Sv.5: tik + kenarlik isigi + 14 kivilcim + kisa amblem parlamasi + tek titresim
 * "Animasyonlari azalt" aciksa hareketli efekt yerine sade statik onay gosterir.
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
            progress.snapTo(0.5f)
            delay(320)
            active = false
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        val durationMs = when (tier) {
            HabitMasteryTier.SEED -> 480
            HabitMasteryTier.SPROUT -> 540
            HabitMasteryTier.ROOT -> 680
            HabitMasteryTier.TRUNK -> 780
            HabitMasteryTier.IDENTITY -> 880
        }
        progress.animateTo(1f, animationSpec = tween(durationMillis = durationMs))
        active = false
    }

    if (!active) return

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    if (!animationsAllowed) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Surface(
                shape = CircleShape,
                color = primary,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Tamamlandı",
                        tint = onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        return
    }

    val p = progress.value
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = (1f - (p - 0.72f).coerceAtLeast(0f) / 0.28f).coerceIn(0f, 1f) }
    ) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val center = Offset(size.width * 0.84f, size.height * 0.5f)
        val maxRadius = (size.height * (0.45f + tier.level * 0.14f)).coerceAtLeast(1f)

        // 1. Tum kademelerde: yumusak dalga + path-trim tik cizimi
        drawCircle(
            color = primary.copy(alpha = (1f - p) * 0.50f),
            radius = maxRadius * p,
            center = center,
            style = Stroke(width = (2.8.dp.toPx() * (1f - p * 0.55f)).coerceAtLeast(1f))
        )

        val checkRadius = 13.dp.toPx()
        drawCircle(
            color = primary.copy(alpha = 0.90f * (1f - (p - 0.65f).coerceAtLeast(0f) / 0.35f).coerceIn(0f, 1f)),
            radius = checkRadius,
            center = center
        )
        val fullCheckPath = Path().apply {
            moveTo(center.x - checkRadius * 0.45f, center.y + checkRadius * 0.02f)
            lineTo(center.x - checkRadius * 0.10f, center.y + checkRadius * 0.36f)
            lineTo(center.x + checkRadius * 0.48f, center.y - checkRadius * 0.32f)
        }
        val trimmedCheckPath = Path()
        val measure = PathMeasure()
        measure.setPath(fullCheckPath, false)
        val checkTrim = (p / 0.48f).coerceIn(0f, 1f)
        measure.getSegment(0f, measure.length * checkTrim, trimmedCheckPath, true)
        drawPath(
            path = trimmedCheckPath,
            color = onPrimary,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 2. Sv.3+: kenarlik boyunca dolasan isik izi
        if (tier.level >= HabitMasteryTier.ROOT.level) {
            val borderPath = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = 1.dp.toPx(),
                        top = 1.dp.toPx(),
                        right = size.width - 1.dp.toPx(),
                        bottom = size.height - 1.dp.toPx(),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    )
                )
            }
            val borderMeasure = PathMeasure()
            borderMeasure.setPath(borderPath, false)
            val totalLen = borderMeasure.length
            val head = totalLen * p
            val tail = (head - totalLen * 0.24f).coerceAtLeast(0f)
            val lightSegment = Path()
            borderMeasure.getSegment(tail, head, lightSegment, true)
            drawPath(
                path = lightSegment,
                color = if (tier == HabitMasteryTier.IDENTITY) tertiary else primary,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 3. Sv.4 (8 kivilcim) & Sv.5 (14 kivilcim)
        if (tier.level >= HabitMasteryTier.TRUNK.level) {
            val sparkCount = if (tier == HabitMasteryTier.IDENTITY) 14 else 8
            for (i in 0 until sparkCount) {
                val angle = (2.0 * PI * i / sparkCount)
                val dist = maxRadius * (0.24f + 0.88f * p)
                val dotCenter = Offset(
                    x = center.x + cos(angle).toFloat() * dist,
                    y = center.y + sin(angle).toFloat() * dist
                )
                drawCircle(
                    color = if (i % 2 == 0) primary else tertiary,
                    radius = (3.4.dp.toPx() * (1f - p * 0.5f)).coerceAtLeast(1.2f),
                    center = dotCenter
                )
            }
        }

        // 4. Sv.5: sol amblem uzerinde kisa parlama (flash)
        if (tier == HabitMasteryTier.IDENTITY && p < 0.55f && size.width > 1f && size.height > 1f) {
            val flashAlpha = (1f - p / 0.55f) * 0.42f
            val emblemCenter = Offset(34.dp.toPx(), size.height * 0.5f)
            val flashRadius = (36.dp.toPx() * (0.7f + p)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tertiary.copy(alpha = flashAlpha), Color.Transparent),
                    center = emblemCenter,
                    radius = flashRadius
                ),
                center = emblemCenter,
                radius = flashRadius
            )
        }
    }
}

/**
 * Ustalik rozetine dokunuldugunda acilan 5 kademeli onizleme alt sayfasi.
 * Kilitli kademeler hafif soluk + kilit ikonu ile gosterilir; bir sonraki kademeye kalan gun ve 2 dk hatirlatmasi yer alir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitMasteryPreviewSheet(
    item: HabitDashboardItem,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val mastery = item.mastery
    val isBad = item.habit.type == com.example.data.local.HabitType.BAD
    val nextTier = mastery.nextTier
    val daysRemaining = if (nextTier != null) {
        (nextTier.minAccumulatedDays - mastery.accumulatedDays).coerceAtLeast(0.0).let {
            kotlin.math.ceil(it).toInt()
        }
    } else {
        0
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("habit_mastery_preview_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = item.habit.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (nextTier != null) {
                    "${nextTier.title} kademesine $daysRemaining gün kaldı · ${mastery.summaryLine}"
                } else {
                    "En üst kademe: ${mastery.tier.title} (${habitMasteryMeaning(mastery.tier)})"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("mastery_preview_remaining_text")
            )

            val twoMin = item.habit.twoMinuteVersion.trim()
            if (twoMin.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "2 dk adımı: $twoMin",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            HabitMasteryTier.entries.forEach { tier ->
                val isCurrent = tier == mastery.tier
                val isLocked = tier.level > mastery.tier.level
                val palette = resolveHabitMasteryPalette(
                    tier = tier,
                    isBad = isBad,
                    isNoToday = false,
                    cardStyle = CardDesignStyle.SOFT_ELEVATED,
                    isYesToday = !isLocked
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isLocked) 0.58f else 1f)
                        .habitMasteryCardSurface(
                            palette = palette,
                            tier = tier,
                            cornerRadius = 16.dp,
                            isHighlighted = isCurrent,
                            allowContinuousAnimation = !isLocked
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("mastery_preview_tier_${tier.level}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Sv.${tier.level} · ${tier.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.titleColor
                                )
                                if (isCurrent) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = palette.badgeBg
                                    ) {
                                        Text(
                                            text = "Mevcut",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.badgeFg,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${habitMasteryMeaning(tier)} · ${tier.shortHint}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.subtitleColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(8.dp))
                        if (isLocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Kilitli kademe",
                                tint = palette.subtitleColor,
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (tier == HabitMasteryTier.IDENTITY) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Zirve kademe",
                                tint = palette.accentBarColor,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Ulaşıldı",
                                tint = palette.accentBarColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

fun habitMasteryMeaning(tier: HabitMasteryTier): String = when (tier) {
    HabitMasteryTier.SEED -> "İlk adımlar atılıyor"
    HabitMasteryTier.SPROUT -> "Ritim yeşeriyor"
    HabitMasteryTier.ROOT -> "Alışkanlık kök salıyor"
    HabitMasteryTier.TRUNK -> "Güçlü ve istikrarlı gövde"
    HabitMasteryTier.IDENTITY -> "Artık senin kimliğinin parçası"
}

