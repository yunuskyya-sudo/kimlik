package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.HabitMasteryInfo
import com.example.domain.model.HabitMasteryTier

data class HabitMasteryCardPalette(
    val containerColor: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val borderColor: Color,
    val borderWidthDp: Float,
    val accentBarColor: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val isDarkSurface: Boolean
)

/**
 * Profesyonel 5 kademeli modern ustalik renk sistemi:
 * - Sv.1 Tohum  : Minimalist Arduvaz / Inci Grisi (temiz baslangic)
 * - Sv.2 Filiz  : Canli Botanik Zumrut (erken filizlenme)
 * - Sv.3 Kok    : Modern Okyanus Safiri (koklesen istikrar)
 * - Sv.4 Govde  : Kraliyet Ametist Moru (yapisal ustalik)
 * - Sv.5 Kimlik : Asil Eskitme Altin / Sampanya Obsidyen (zirve kimlik)
 *
 * Acik ve koyu temalarda yuksek kontrast, ferah okunabilirlik ve modern derinlik sunar.
 */
@Composable
fun resolveHabitMasteryPalette(
    tier: HabitMasteryTier,
    isBad: Boolean,
    isNoToday: Boolean,
    cardStyle: CardDesignStyle,
    isYesToday: Boolean = false
): HabitMasteryCardPalette {
    val scheme = MaterialTheme.colorScheme
    val isDarkTheme = scheme.background.luminance() < 0.35f

    val baseSurface = when (cardStyle) {
        CardDesignStyle.CRISP_OUTLINED -> scheme.surfaceContainerLowest
        CardDesignStyle.TONAL_LAYERED -> scheme.surfaceContainerLow
        else -> scheme.surfaceContainerLowest
    }

    // Modern kademe renk spektrumu (Acik / Koyu tema icin ayri dengelenmis)
    val tierAccent: Color
    val tierTint: Color
    val tierBadgeBg: Color
    val tierBadgeFg: Color

    if (isDarkTheme) {
        when (tier) {
            HabitMasteryTier.SEED -> {
                tierAccent = Color(0xFF94A3B8) // Cool Slate 400
                tierTint = Color(0xFF1A2230)
                tierBadgeBg = Color(0xFF263042)
                tierBadgeFg = Color(0xFFCBD5E1)
            }
            HabitMasteryTier.SPROUT -> {
                tierAccent = Color(0xFF34D399) // Emerald 400
                tierTint = Color(0xFF0E2921)
                tierBadgeBg = Color(0xFF0D3B2E)
                tierBadgeFg = Color(0xFF6EE7B7)
            }
            HabitMasteryTier.ROOT -> {
                tierAccent = Color(0xFF38BDF8) // Ocean Sapphire 400
                tierTint = Color(0xFF0E2538)
                tierBadgeBg = Color(0xFF0F3554)
                tierBadgeFg = Color(0xFF7DD3FC)
            }
            HabitMasteryTier.TRUNK -> {
                tierAccent = Color(0xFFA78BFA) // Imperial Amethyst 400
                tierTint = Color(0xFF1E173A)
                tierBadgeBg = Color(0xFF322263)
                tierBadgeFg = Color(0xFFDDD6FE)
            }
            HabitMasteryTier.IDENTITY -> {
                tierAccent = Color(0xFFF5C84C) // Executive Luminous Gold
                tierTint = Color(0xFF28200E)
                tierBadgeBg = Color(0xFF473612)
                tierBadgeFg = Color(0xFFFDE68A)
            }
        }
    } else {
        when (tier) {
            HabitMasteryTier.SEED -> {
                tierAccent = Color(0xFF475569) // Refined Slate 600
                tierTint = Color(0xFFF1F5F9)
                tierBadgeBg = Color(0xFFE2E8F0)
                tierBadgeFg = Color(0xFF334155)
            }
            HabitMasteryTier.SPROUT -> {
                tierAccent = Color(0xFF059669) // Modern Emerald 600
                tierTint = Color(0xFFD1FAE5)
                tierBadgeBg = Color(0xFFC6F6DF)
                tierBadgeFg = Color(0xFF065F46)
            }
            HabitMasteryTier.ROOT -> {
                tierAccent = Color(0xFF0284C7) // Deep Sapphire 600
                tierTint = Color(0xFFCDEBFD)
                tierBadgeBg = Color(0xFFBAE6FD)
                tierBadgeFg = Color(0xFF075985)
            }
            HabitMasteryTier.TRUNK -> {
                tierAccent = Color(0xFF6D28D9) // Royal Amethyst 700
                tierTint = Color(0xFFE2D9FE)
                tierBadgeBg = Color(0xFFDDD6FE)
                tierBadgeFg = Color(0xFF4C1D95)
            }
            HabitMasteryTier.IDENTITY -> {
                tierAccent = Color(0xFFB45309) // Executive Burnished Gold 700
                tierTint = Color(0xFFFDEAB8)
                tierBadgeBg = Color(0xFFFDE08D)
                tierBadgeFg = Color(0xFF78350F)
            }
        }
    }

    val containerColor = when {
        isNoToday -> lerp(baseSurface, scheme.errorContainer, if (isDarkTheme) 0.32f else 0.38f)
        tier == HabitMasteryTier.SEED && isYesToday ->
            lerp(baseSurface, if (isBad) scheme.secondaryContainer else scheme.primaryContainer, if (isDarkTheme) 0.24f else 0.30f)
        tier == HabitMasteryTier.SEED -> baseSurface
        tier == HabitMasteryTier.SPROUT -> lerp(baseSurface, tierTint, if (isDarkTheme) 0.58f else 0.44f)
        tier == HabitMasteryTier.ROOT -> lerp(baseSurface, tierTint, if (isDarkTheme) 0.68f else 0.50f)
        tier == HabitMasteryTier.TRUNK -> lerp(baseSurface, tierTint, if (isDarkTheme) 0.78f else 0.56f)
        else -> lerp(baseSurface, tierTint, if (isDarkTheme) 0.88f else 0.64f) // Sv.5 Kimlik
    }

    val isDarkSurface = containerColor.luminance() < 0.35f

    val titleColor = when {
        isNoToday -> scheme.onSurface
        !isDarkSurface && tier == HabitMasteryTier.IDENTITY -> Color(0xFF3E2004)
        !isDarkSurface && tier == HabitMasteryTier.TRUNK -> Color(0xFF24104A)
        !isDarkSurface && tier == HabitMasteryTier.ROOT -> Color(0xFF082F49)
        !isDarkSurface && tier == HabitMasteryTier.SPROUT -> Color(0xFF052E21)
        else -> scheme.onSurface
    }
    val subtitleColor = when {
        isNoToday -> scheme.onSurfaceVariant
        !isDarkSurface && tier.level >= 2 -> titleColor.copy(alpha = 0.72f)
        isDarkSurface && tier.level >= 2 -> tierBadgeFg.copy(alpha = 0.82f)
        else -> scheme.onSurfaceVariant
    }

    val borderColor = when {
        isNoToday -> scheme.error.copy(alpha = 0.55f)
        tier == HabitMasteryTier.SEED && isYesToday ->
            (if (isBad) scheme.secondary else scheme.primary).copy(alpha = 0.48f)
        tier == HabitMasteryTier.SEED ->
            if (cardStyle == CardDesignStyle.CRISP_OUTLINED) scheme.outline else scheme.outlineVariant.copy(alpha = 0.82f)
        tier == HabitMasteryTier.SPROUT -> tierAccent.copy(alpha = if (isDarkTheme) 0.50f else 0.42f)
        tier == HabitMasteryTier.ROOT -> tierAccent.copy(alpha = if (isDarkTheme) 0.58f else 0.48f)
        tier == HabitMasteryTier.TRUNK -> tierAccent.copy(alpha = if (isDarkTheme) 0.68f else 0.54f)
        else -> tierAccent.copy(alpha = if (isDarkTheme) 0.85f else 0.72f)
    }

    val borderWidth = when (tier) {
        HabitMasteryTier.SEED -> if (cardStyle == CardDesignStyle.CRISP_OUTLINED) 1.25f else if (isYesToday) 1.15f else 0.9f
        HabitMasteryTier.SPROUT -> 1.1f
        HabitMasteryTier.ROOT -> 1.25f
        HabitMasteryTier.TRUNK -> 1.4f
        HabitMasteryTier.IDENTITY -> 1.65f
    }

    val accentBarColor = when {
        isNoToday -> scheme.error
        tier == HabitMasteryTier.SEED && isYesToday -> if (isBad) scheme.secondary else scheme.primary
        tier == HabitMasteryTier.SEED -> tierAccent.copy(alpha = 0.52f)
        else -> tierAccent
    }

    val effectiveBadgeBg = if (tier == HabitMasteryTier.SEED && isYesToday) {
        (if (isBad) scheme.secondaryContainer else scheme.primaryContainer)
    } else {
        tierBadgeBg
    }
    val effectiveBadgeFg = if (tier == HabitMasteryTier.SEED && isYesToday) {
        (if (isBad) scheme.onSecondaryContainer else scheme.onPrimaryContainer)
    } else {
        tierBadgeFg
    }

    return HabitMasteryCardPalette(
        containerColor = containerColor,
        titleColor = titleColor,
        subtitleColor = subtitleColor,
        borderColor = borderColor,
        borderWidthDp = borderWidth,
        accentBarColor = accentBarColor,
        badgeBg = effectiveBadgeBg,
        badgeFg = effectiveBadgeFg,
        isDarkSurface = isDarkSurface
    )
}

/**
 * Modern aliskanlik ustalik rozeti (orn. renkli kademe noktasi + "Sv.3 · Kök" + 5 kademeli ilerleme cubugu).
 */
@Composable
fun HabitMasteryBadge(
    mastery: HabitMasteryInfo,
    badgeBg: Color,
    badgeFg: Color,
    modifier: Modifier = Modifier,
    showMeter: Boolean = true
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = badgeBg,
        border = BorderStroke(0.8.dp, badgeFg.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(badgeFg)
            )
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
