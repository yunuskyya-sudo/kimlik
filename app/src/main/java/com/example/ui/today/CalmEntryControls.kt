package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.LevelEffectsMode
import com.example.domain.model.LocalDayHelper
import com.example.ui.components.contentColorOn

/** Giris turu: Evet/Hayir, sayi ya da sure. */
enum class CalmEntryKind { CHECK, COUNT, DURATION }

private val durationUnits = setOf("dk", "dak", "dakika", "min", "saat", "sa", "sn")

fun isDurationUnit(unit: String): Boolean = unit.trim().lowercase() in durationUnits

fun calmEntryKindOf(isCounter: Boolean, unit: String): CalmEntryKind = when {
    !isCounter -> CalmEntryKind.CHECK
    isDurationUnit(unit) -> CalmEntryKind.DURATION
    else -> CalmEntryKind.COUNT
}

/** Satir sagindaki giris alani: turune gore Yaptim/Yapmadim, sayac ya da sure. */
@Composable
fun CalmEntryControl(
    kind: CalmEntryKind,
    title: String,
    isBad: Boolean,
    isDone: Boolean,
    isSkipped: Boolean,
    value: Double,
    target: Double,
    unit: String,
    tint: Color?,
    tierLevel: Int,
    levelEffects: LevelEffectsMode,
    onCheck: () -> Unit,
    onSkip: () -> Unit,
    onSetValue: (Double) -> Unit
) {
    when (kind) {
        CalmEntryKind.CHECK -> CalmDoneSkipPill(
            title = title, isBad = isBad, isDone = isDone, isSkipped = isSkipped,
            tint = tint, tierLevel = tierLevel, levelEffects = levelEffects,
            onCheck = onCheck, onSkip = onSkip
        )
        CalmEntryKind.COUNT, CalmEntryKind.DURATION -> CalmValueStepper(
            kind = kind, title = title, value = value, target = target, unit = unit,
            tint = tint, onSetValue = onSetValue
        )
    }
}

/**
 * Iki net secenek tek kapsulde: ✕ Yapmadim / ✓ Yaptim (birakma aliskanliginda ✕ Kaydim / ✓ Korundu).
 * Secili olan dolu gorunur; ayni secenege tekrar dokunmak isareti kaldirir.
 */
@Composable
fun CalmDoneSkipPill(
    title: String,
    isBad: Boolean,
    isDone: Boolean,
    isSkipped: Boolean,
    tint: Color?,
    tierLevel: Int,
    levelEffects: LevelEffectsMode,
    onCheck: () -> Unit,
    onSkip: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val doneFill = tint ?: cs.primary
    val skipLabel = if (isSkipped) "$title işaretini kaldır" else if (isBad) "$title: kaydım" else "$title: bugün yapmadım"
    val doneLabel = if (isDone) "$title işaretini kaldır" else if (isBad) "$title: korundu" else "$title: yaptım"
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(22.dp))
            .testTag("calm_done_skip_pill"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Yapmadim
        Box(
            modifier = Modifier
                .width(46.dp)
                .fillMaxHeight()
                .background(if (isSkipped) cs.errorContainer else Color.Transparent)
                .clickable(onClickLabel = skipLabel, onClick = onSkip)
                .semantics { contentDescription = skipLabel }
                .testTag("calm_skip_btn"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = if (isSkipped) cs.onErrorContainer else cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(cs.outlineVariant)
        )
        // Yaptim (onay animasyonu ve kivilcimlar CalmCheckButton'dan)
        Box(
            modifier = Modifier
                .width(46.dp)
                .fillMaxHeight()
                .background(if (isDone) doneFill else Color.Transparent)
                .clickable(onClickLabel = doneLabel, onClick = onCheck)
                .semantics { contentDescription = doneLabel }
                .testTag("calm_done_btn"),
            contentAlignment = Alignment.Center
        ) {
            if (levelEffects == LevelEffectsMode.OFF) {
                Icon(
                    Icons.Rounded.Check, contentDescription = null,
                    tint = if (isDone) contentColorOn(doneFill) else (tint ?: cs.primary),
                    modifier = Modifier.size(22.dp)
                )
            } else {
                if (!isDone) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = tint ?: cs.primary, modifier = Modifier.size(22.dp))
                }
                PopCheckIcon(visible = isDone, tint = contentColorOn(doneFill))
            }
        }
    }
}

/**
 * Sayi ve sure girisi: − deger/hedef +. Degere dokununca klavyeyle tam deger girilir.
 * Surede adim 5 dk (hedef 10 dk'nin altindaysa 1 dk).
 */
@Composable
fun CalmValueStepper(
    kind: CalmEntryKind,
    title: String,
    value: Double,
    target: Double,
    unit: String,
    tint: Color?,
    onSetValue: (Double) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val step = when (kind) {
        CalmEntryKind.DURATION -> if (target >= 10.0) 5.0 else 1.0
        else -> when {
            target >= 5.0 || target == 0.0 -> 1.0
            target >= 1.0 -> 0.5
            else -> 0.1
        }
    }
    var showDialog by remember { mutableStateOf(false) }
    val reached = target > 0 && value >= target
    val accent = tint ?: cs.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, if (reached) accent.copy(alpha = 0.7f) else cs.outlineVariant, RoundedCornerShape(22.dp))
            .testTag("calm_value_stepper")
    ) {
        StepperButton(add = false, label = "$title azalt", enabled = value > 0.0) {
            onSetValue((value - step).coerceAtLeast(0.0))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(min = 52.dp)
                .fillMaxHeight()
                .clickable(onClickLabel = "$title değerini yaz") { showDialog = true }
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                if (kind == CalmEntryKind.DURATION) {
                    Icon(
                        Icons.Rounded.Timer, contentDescription = null,
                        tint = if (reached) accent else cs.onSurfaceVariant,
                        modifier = Modifier
                            .size(13.dp)
                            .padding(end = 2.dp)
                    )
                }
                Text(
                    text = LocalDayHelper.formatDecimalCompact(value),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (reached) accent else cs.onSurface
                )
                Text(
                    text = "/" + LocalDayHelper.formatDecimalCompact(target),
                    fontSize = 11.5.sp,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 1.dp)
                )
            }
            if (unit.isNotBlank()) {
                Text(unit, fontSize = 10.sp, color = cs.onSurfaceVariant, maxLines = 1)
            }
        }
        StepperButton(add = true, label = "$title artır", enabled = true) {
            onSetValue(value + step)
        }
    }
    if (showDialog) {
        CalmValueEntryDialog(
            kind = kind, title = title, initial = value, target = target, unit = unit,
            onDismiss = { showDialog = false },
            onSave = { v -> showDialog = false; onSetValue(v) }
        )
    }
}

@Composable
private fun StepperButton(add: Boolean, label: String, enabled: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (add) Icons.Rounded.Add else Icons.Rounded.Remove,
            contentDescription = null,
            tint = if (enabled) cs.onSurface else cs.onSurface.copy(alpha = 0.3f),
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Tam deger girisi: buyuk sayi alani + hizli secimler. */
@Composable
fun CalmValueEntryDialog(
    kind: CalmEntryKind,
    title: String,
    initial: Double,
    target: Double,
    unit: String,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var text by remember { mutableStateOf(if (initial > 0) LocalDayHelper.formatDecimalCompact(initial) else "") }
    val parsed = text.replace(',', '.').toDoubleOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            CalmValueEntryContent(
                kind = kind, text = text, onTextChange = { text = it }, target = target, unit = unit
            )
        },
        confirmButton = {
            TextButton(onClick = { parsed?.let { onSave(it.coerceAtLeast(0.0)) } }, enabled = parsed != null) {
                Text("Kaydet")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalmValueEntryContent(
    kind: CalmEntryKind,
    text: String,
    onTextChange: (String) -> Unit,
    target: Double,
    unit: String
) {
    val presets = if (kind == CalmEntryKind.DURATION) {
        listOf(5.0, 10.0, 15.0, 20.0, 30.0, 45.0, 60.0)
    } else {
        listOf(target / 2, target, target * 1.5).filter { it > 0 }.map { kotlin.math.round(it * 2) / 2 }.distinct()
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { new -> onTextChange(new.filter { it.isDigit() || it == ',' || it == '.' }.take(7)) },
            label = { Text(if (kind == CalmEntryKind.DURATION) "Süre" else "Değer") },
            suffix = { if (unit.isNotBlank()) Text(unit) },
            supportingText = { if (target > 0) Text("Hedef: ${LocalDayHelper.formatDecimalCompact(target)} $unit".trim()) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.headlineSmall,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("calm_value_input")
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            presets.forEach { v ->
                val label = LocalDayHelper.formatDecimalCompact(v) + if (unit.isNotBlank()) " $unit" else ""
                FilterChip(
                    selected = text.replace(',', '.').toDoubleOrNull() == v,
                    onClick = { onTextChange(LocalDayHelper.formatDecimalCompact(v)) },
                    label = { Text(label) }
                )
            }
        }
    }
}

/** Sayisal satirlarda ince ilerleme cizgisi (deger / hedef). */
@Composable
fun CalmValueProgressLine(value: Double, target: Double, tint: Color?, isBad: Boolean) {
    val cs = MaterialTheme.colorScheme
    if (target <= 0.0) return
    val fraction = (value / target).toFloat().coerceIn(0f, 1f)
    val over = isBad && value > target
    val color = when {
        over -> cs.error
        else -> tint ?: cs.primary
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(cs.outlineVariant.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
    }
}

@Composable
private fun PopCheckIcon(visible: Boolean, tint: Color) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(initialScale = 0.5f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(120)),
        exit = fadeOut(tween(80))
    ) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}
