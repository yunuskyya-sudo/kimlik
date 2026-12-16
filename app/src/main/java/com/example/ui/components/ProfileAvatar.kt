package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.backup.ProfilePhotoStorage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Kullanici profil avatari:
 * - Fotograf varsa yerel 512x512 JPEG dosyasindan dairesel gosterir.
 * - Yoksa ve ad varsa primaryContainer uzerinde bas harfler (en fazla 2 harf).
 * - Ad da yoksa kisi ikonu.
 * - Mevcut kimlik evresine (I-VII) gore tema uyumlu cerceve uygular.
 */
@Composable
fun ProfileAvatar(
    displayName: String,
    photoPath: String,
    stageLevel: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentDescription: String = "Profil fotoğrafı",
    photoVersion: Long = 0L,
    overrideAnimationsAllowed: Boolean? = null
) {
    val context = LocalContext.current
    val animationsAllowed = rememberAnimationsAllowed(overrideAllowed = overrideAnimationsAllowed)
    val spec = rememberAnimatedStageVisualSpec(stageLevel = stageLevel, animationsAllowed = animationsAllowed)

    val existingFile = remember(photoPath, photoVersion) {
        ProfilePhotoStorage.resolveExistingFile(context, photoPath)
    }
    val fileStamp = existingFile?.lastModified() ?: 0L
    val imageBitmap = remember(existingFile?.absolutePath, fileStamp, photoVersion) {
        existingFile?.let { file ->
            runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
        }
    }

    val initials = remember(displayName) { extractInitials(displayName) }

    val runContinuous = animationsAllowed && (spec.avatarHasOrbitingLight || spec.avatarHasShimmer)
    val transition = if (runContinuous) {
        rememberInfiniteTransition(label = "avatar_ring_${spec.stageLevel}")
    } else {
        null
    }
    val orbitAngleState = if (transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (spec.stageLevel >= 7) 8000 else 5000,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "avatar_orbit"
        )
    } else {
        remember { mutableStateOf(45f) }
    }

    val safeSize = size.coerceAtLeast(0.dp)
    val ringPadding = if (spec.avatarRingWidthDp > 0f) (spec.avatarRingWidthDp + 1.5f).coerceAtLeast(0f).dp else 0.dp
    val clickMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .size(safeSize)
            .clip(CircleShape)
            .clickable(onClickLabel = contentDescription, onClick = onClick)
    } else {
        Modifier.size(safeSize)
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = MotionAndColorUtils.isDarkScheme(colorScheme)

    Box(
        modifier = modifier.then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        // Evre II - VII tema uyumlu halka cercevesi
        if (spec.avatarRingWidthDp > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (this.size.width <= 1f || this.size.height <= 1f) return@Canvas
                val strokePx = spec.avatarRingWidthDp.dp.toPx()
                val radius = ((this.size.minDimension - strokePx) / 2f).coerceAtLeast(1f)
                val center = Offset(this.size.width / 2f, this.size.height / 2f)

                if (spec.avatarHasGlow) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                spec.glowColor.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = (this.size.minDimension * 0.56f).coerceAtLeast(1f)
                        )
                    )
                }

                val orbitAngle = orbitAngleState.value
                val ringBrush = if (spec.avatarHasShimmer) {
                    val stops = MotionAndColorUtils.metallicSheenStops(
                        primary = colorScheme.primary,
                        tertiary = colorScheme.tertiary,
                        surface = colorScheme.surface,
                        isDark = isDark
                    )
                    val rad = (orbitAngle * PI / 180.0)
                    val dx = cos(rad).toFloat() * radius
                    val dy = sin(rad).toFloat() * radius
                    Brush.linearGradient(
                        colors = stops,
                        start = Offset(center.x - dx, center.y - dy),
                        end = Offset(center.x + dx, center.y + dy)
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(spec.borderStart, spec.borderEnd),
                        start = Offset.Zero,
                        end = Offset(this.size.width, this.size.height)
                    )
                }

                drawCircle(
                    brush = ringBrush,
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokePx)
                )

                // Evre V: Halka uzerinde donen isik noktasi
                if (spec.avatarHasOrbitingLight && runContinuous) {
                    val rad = (orbitAngle * PI / 180.0)
                    val dotX = center.x + cos(rad).toFloat() * radius
                    val dotY = center.y + sin(rad).toFloat() * radius
                    drawCircle(
                        color = colorScheme.tertiary,
                        radius = (strokePx * 1.15f).coerceAtLeast(2.5f),
                        center = Offset(dotX, dotY)
                    )
                }
            }
        }

        // Ic dairesel avatar icerigi
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(ringPadding)
                .clip(CircleShape)
                .background(colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (initials.isNotEmpty()) {
                val fontSize = if (size >= 60.dp) 24.sp else 14.sp
                Text(
                    text = initials,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onPrimaryContainer
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = contentDescription,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size((safeSize * 0.52f).coerceAtLeast(0.dp))
                )
            }
        }
    }
}

fun extractInitials(displayName: String): String {
    val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return ""
    return if (parts.size == 1) {
        parts[0].take(2).uppercase()
    } else {
        "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}
