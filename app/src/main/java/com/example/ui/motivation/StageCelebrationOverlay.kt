package com.example.ui.motivation

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.model.IdentityStageSpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun isReduceMotionEnabled(context: Context): Boolean = runCatching {
    val animatorScale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    )
    val transitionScale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.TRANSITION_ANIMATION_SCALE,
        1f
    )
    animatorScale == 0f || transitionScale == 0f
}.getOrDefault(false)

/**
 * Evre atlama tam ekran kutlama katmani:
 * - Max 2 sn isik/konfeti animasyonu ("Hareketi azalt" sistem ayarina tam uyumlu)
 * - HapticFeedback
 * - "Artik [Evre Adi] birisin" basligi + evre aciklamasi
 * - Duzenlenebilir odul karti (stage.defaultReward varsayilan)
 * - "Odulumu aldim" ve gizlilik-oncelikli "Paylas" dugmesi
 */
@Composable
fun StageCelebrationOverlay(
    stage: IdentityStageSpec,
    accumulationDays: Int,
    customRewardText: String,
    hapticEnabled: Boolean,
    onSaveCustomReward: (String) -> Unit,
    onShareCard: () -> Unit,
    onClaimRewardAndDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val reduceMotion = remember(context) { isReduceMotionEnabled(context) }

    val animProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var editingReward by remember { mutableStateOf(false) }
    var rewardDraft by remember(customRewardText, stage.level) {
        mutableStateOf(customRewardText.ifBlank { stage.defaultReward })
    }

    LaunchedEffect(stage.level) {
        if (hapticEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        if (!reduceMotion) {
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1800, easing = FastOutSlowInEasing)
            )
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val goldAccent = Color(0xFFE5BE5C)

    Dialog(
        onDismissRequest = onClaimRewardAndDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0C1323),
                            Color(0xFF111C33),
                            Color(0xFF0B1120)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("stage_celebration_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Max 2 saniyelik isik/konfeti animasyonu (Hareketi azalt aciksa statik yumusak hale)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.28f
                val p = animProgress.value
                val haloRadius = if (reduceMotion) size.minDimension * 0.34f else size.minDimension * (0.14f + 0.26f * p)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            goldAccent.copy(alpha = 0.24f),
                            primaryColor.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = haloRadius.coerceAtLeast(1f)
                    ),
                    radius = haloRadius,
                    center = Offset(cx, cy)
                )

                if (!reduceMotion && p < 0.99f) {
                    val particleCount = 28
                    val fade = (1f - p).coerceIn(0f, 1f)
                    for (i in 0 until particleCount) {
                        val angle = (2.0 * PI * i / particleCount) + (i % 3) * 0.12
                        val speed = 0.22f + (i % 5) * 0.08f
                        val dist = size.minDimension * speed * p
                        val px = cx + (cos(angle) * dist).toFloat()
                        val py = cy + (sin(angle) * dist).toFloat() + (p * p * 120f)
                        val color = when (i % 3) {
                            0 -> goldAccent
                            1 -> primaryColor
                            else -> tertiaryColor
                        }.copy(alpha = fade * 0.85f)
                        drawCircle(
                            color = color,
                            radius = (4.5f + (i % 4) * 1.6f),
                            center = Offset(px, py)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF0C1323),
                    border = BorderStroke(1.5.dp, goldAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.size(84.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.kimlik_seven_stage_logo_1797149788422),
                        contentDescription = "Kimlik & İz logosu",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = goldAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = goldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "EVRE ${stage.romanNumeral} • $accumulationDays GÜN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = goldAccent
                        )
                    }
                }

                Text(
                    text = "Artık ${stage.title} birisin",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF8FAFC),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("celebration_title")
                )

                Text(
                    text = stage.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1),
                    textAlign = TextAlign.Center
                )

                // Odul Karti (duzenlenebilir)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("celebration_reward_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF17223B)
                    ),
                    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = goldAccent.copy(alpha = 0.18f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CardGiftcard,
                                            contentDescription = null,
                                            tint = goldAccent,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Bu Evre İçin Ödülün",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = goldAccent
                                )
                            }
                            TextButton(
                                onClick = { editingReward = !editingReward },
                                modifier = Modifier.testTag("celebration_edit_reward_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = Color(0xFF93C5FD),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (editingReward) "Kapat" else "Düzenle",
                                    color = Color(0xFF93C5FD)
                                )
                            }
                        }

                        if (editingReward) {
                            OutlinedTextField(
                                value = rewardDraft,
                                onValueChange = { rewardDraft = it },
                                label = { Text("Ödülünü özelleştir", color = Color(0xFF94A3B8)) },
                                singleLine = false,
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("celebration_reward_input")
                            )
                            Button(
                                onClick = {
                                    onSaveCustomReward(rewardDraft.trim())
                                    editingReward = false
                                },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Ödülü Kaydet")
                            }
                        } else {
                            Text(
                                text = rewardDraft.ifBlank { stage.defaultReward },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFF1F5F9)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        if (editingReward) {
                            onSaveCustomReward(rewardDraft.trim())
                        }
                        onClaimRewardAndDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldAccent,
                        contentColor = Color(0xFF0C1323)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("celebration_claim_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Ödülümü aldım",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onShareCard,
                    border = BorderStroke(1.dp, Color(0xFF475569)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("celebration_share_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = Color(0xFFE2E8F0),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Paylaş (yalnızca evre, gün ve logo)",
                        color = Color(0xFFE2E8F0)
                    )
                }
            }
        }
    }
}

/**
 * Daha once kutlanmis bir evreye dusup yeniden yukselince gosterilen sade banner.
 */
@Composable
fun StageComebackBanner(
    stageTitle: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stage_comeback_banner"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Geri döndün: $stageTitle",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Kapat",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}
