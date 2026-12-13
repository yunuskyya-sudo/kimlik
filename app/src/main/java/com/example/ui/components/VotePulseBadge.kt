package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Her tamamlanan aliskanlikta ekranda suzulen kucuk onay tosti:
 * "+1 oy: [Kimlik adi]" veya birakma aliskanliginda "Korundu: +1 oy".
 */
@Composable
fun VotePulseBanner(
    visible: Boolean,
    identityName: String?,
    rewardHint: String?,
    modifier: Modifier = Modifier,
    customMessage: String? = null,
    isPositive: Boolean = true
) {
    val useCoachingTone = !isPositive && !customMessage.isNullOrBlank()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.testTag("vote_pulse_banner"),
        enter = slideInVertically(
            initialOffsetY = { -it / 2 },
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
        ) + scaleIn(initialScale = 0.9f) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut()
    ) {
        Surface(
            color = if (useCoachingTone) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.primary
            },
            contentColor = if (useCoachingTone) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onPrimary
            },
            shape = MaterialTheme.shapes.large,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                val message = customMessage ?: buildString {
                    if (!identityName.isNullOrBlank()) {
                        append("+1 oy: $identityName")
                    } else {
                        append("+1 oy")
                    }
                    if (!rewardHint.isNullOrBlank()) append("\n$rewardHint")
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
