package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
 * Aliskanligin seviyesine gore kart rengini aciktan (Sv.1 Tohum) koyu ve derin tona (Sv.5 Kimlik)
 * dogru kademeli olarak koyulastirir; acik/koyu tema kontrastini her seviyede korur.
 */
@Composable
fun resolveHabitMasteryPalette(
    tier: HabitMasteryTier,
    isBad: Boolean,
    isNoToday: Boolean,
    cardStyle: CardDesignStyle
): HabitMasteryCardPalette {
    val scheme = MaterialTheme.colorScheme
    val accent = if (isBad) scheme.secondary else scheme.primary
    val containerTone = if (isBad) scheme.secondaryContainer else scheme.primaryContainer
    val baseLightSurface = when (cardStyle) {
        CardDesignStyle.CRISP_OUTLINED -> scheme.surface
        CardDesignStyle.TONAL_LAYERED -> scheme.surfaceContainerLow
        else -> scheme.surfaceContainerLowest
    }

    val containerColor = when {
        isNoToday -> lerp(baseLightSurface, scheme.errorContainer, 0.34f)
        tier == HabitMasteryTier.SEED -> baseLightSurface
        tier == HabitMasteryTier.SPROUT -> lerp(baseLightSurface, containerTone, 0.28f)
        tier == HabitMasteryTier.ROOT -> lerp(baseLightSurface, containerTone, 0.58f)
        tier == HabitMasteryTier.TRUNK -> lerp(containerTone, accent, 0.24f)
        else -> lerp(containerTone, accent, 0.52f) // IDENTITY (Sv.5): En koyu, en derin ton
    }

    val surfaceLum = containerColor.luminance()
    val useLightText = surfaceLum < 0.34f
    val onAccent = if (isBad) scheme.onSecondary else scheme.onPrimary
    val onContainer = if (isBad) scheme.onSecondaryContainer else scheme.onPrimaryContainer

    val titleColor = when {
        isNoToday -> scheme.onSurface
        tier.level >= 4 && useLightText -> onAccent
        tier.level >= 4 -> onContainer
        else -> scheme.onSurface
    }
    val subtitleColor = when {
        isNoToday -> scheme.onSurfaceVariant
        tier.level >= 4 && useLightText -> onAccent.copy(alpha = 0.80f)
        tier.level >= 4 -> onContainer.copy(alpha = 0.78f)
        else -> scheme.onSurfaceVariant
    }

    val borderColor = when {
        isNoToday -> scheme.error.copy(alpha = 0.45f)
        tier == HabitMasteryTier.SEED ->
            if (cardStyle == CardDesignStyle.CRISP_OUTLINED) scheme.outline else scheme.outlineVariant.copy(alpha = 0.65f)
        tier == HabitMasteryTier.SPROUT -> accent.copy(alpha = 0.26f)
        tier == HabitMasteryTier.ROOT -> accent.copy(alpha = 0.44f)
        tier == HabitMasteryTier.TRUNK -> accent.copy(alpha = 0.68f)
        else -> accent
    }

    val borderWidth = when (tier) {
        HabitMasteryTier.SEED -> if (cardStyle == CardDesignStyle.CRISP_OUTLINED) 1.2f else 0.8f
        HabitMasteryTier.SPROUT -> 1.0f
        HabitMasteryTier.ROOT -> 1.2f
        HabitMasteryTier.TRUNK -> 1.4f
        HabitMasteryTier.IDENTITY -> 1.7f
    }

    val badgeBg = when {
        tier.level >= 4 && useLightText -> Color.White.copy(alpha = 0.16f)
        tier == HabitMasteryTier.SEED -> scheme.surfaceContainerHigh
        else -> accent.copy(alpha = 0.14f)
    }
    val badgeFg = when {
        tier.level >= 4 && useLightText -> onAccent
        tier == HabitMasteryTier.SEED -> scheme.onSurfaceVariant
        else -> accent
    }

    val accentBarColor = when (tier) {
        HabitMasteryTier.SEED -> scheme.outlineVariant.copy(alpha = 0.65f)
        HabitMasteryTier.SPROUT -> accent.copy(alpha = 0.40f)
        HabitMasteryTier.ROOT -> accent.copy(alpha = 0.65f)
        HabitMasteryTier.TRUNK -> accent.copy(alpha = 0.88f)
        HabitMasteryTier.IDENTITY -> if (useLightText) onAccent else accent
    }

    return HabitMasteryCardPalette(
        containerColor = containerColor,
        titleColor = titleColor,
        subtitleColor = subtitleColor,
        borderColor = borderColor,
        borderWidthDp = borderWidth,
        accentBarColor = accentBarColor,
        badgeBg = badgeBg,
        badgeFg = badgeFg,
        isDarkSurface = useLightText
    )
}

/**
 * Kompakt aliskanlik seviye rozeti (orn. "Sv.3 · Kök" + 5 kademeli derinlik cizgisi).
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
        shape = RoundedCornerShape(7.dp),
        color = badgeBg,
        border = BorderStroke(0.6.dp, badgeFg.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Sv.${mastery.tier.level} · ${mastery.tier.title}",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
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
