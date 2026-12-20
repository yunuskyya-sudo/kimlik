package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Alisanliga ozel renk. AUTO = temanin rengi (varsayilan).
 * Her renk acik ve koyu tema icin ayri tonla tanimlidir; boylece iki temada da okunur kalir.
 */
enum class HabitColor(
    val key: String,
    val displayName: String,
    private val lightTone: Long?,
    private val darkTone: Long?
) {
    AUTO("", "Tema", null, null),
    BLUE("blue", "Mavi", 0xFF2563EB, 0xFF60A5FA),
    TEAL("teal", "Turkuaz", 0xFF0F766E, 0xFF2DD4BF),
    GREEN("green", "Yeşil", 0xFF15803D, 0xFF4ADE80),
    AMBER("amber", "Sarı", 0xFFB45309, 0xFFFBBF24),
    ORANGE("orange", "Turuncu", 0xFFC2410C, 0xFFFB923C),
    RED("red", "Kırmızı", 0xFFDC2626, 0xFFF87171),
    PINK("pink", "Pembe", 0xFFDB2777, 0xFFF472B6),
    PURPLE("purple", "Mor", 0xFF7C3AED, 0xFFA78BFA),
    INDIGO("indigo", "Lacivert", 0xFF4338CA, 0xFF818CF8),
    SLATE("slate", "Gri", 0xFF475569, 0xFF94A3B8);

    fun tone(dark: Boolean): Color? {
        val raw = (if (dark) darkTone else lightTone) ?: return null
        return Color(raw)
    }

    companion object {
        fun fromKey(key: String?): HabitColor =
            entries.firstOrNull { it.key == key?.trim()?.lowercase() } ?: AUTO
    }
}

/** Temanin acik/koyu oldugunu zemin parlakligindan anlar (tema secimi ne olursa olsun dogru calisir). */
@Composable
@ReadOnlyComposable
fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Secilen rengin bu temadaki tonu; AUTO icin null (cagiran tema rengini kullanir). */
@Composable
@ReadOnlyComposable
fun HabitColor.resolve(): Color? = tone(isDarkSurface())

/** Renkli dolgu ustundeki isaretin rengi: acik tonlarda koyu, koyu tonlarda beyaz. */
fun contentColorOn(fill: Color): Color =
    if (fill.luminance() > 0.45f) Color(0xFF0B1120) else Color.White

/**
 * Yatay renk secici: yuvarlak ornekler, secili olanda isaret. "Tema" secenegi temanin rengini kullanir.
 */
@Composable
fun HabitColorPickerRow(
    selected: HabitColor,
    onSelect: (HabitColor) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val dark = isDarkSurface()
    LazyRow(
        modifier = modifier.testTag("habit_color_picker"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(HabitColor.entries.toList(), key = { it.name }) { color ->
            val isSelected = color == selected
            val fill = color.tone(dark) ?: cs.primary
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .width(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(color) }
                    .padding(vertical = 4.dp)
                    .semantics { contentDescription = "Renk: ${color.displayName}" }
                    .testTag("habit_color_${color.name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (isSelected) 2.5.dp else 0.dp,
                            color = if (isSelected) cs.onSurface else Color.Transparent,
                            shape = CircleShape
                        )
                        .padding(if (isSelected) 4.dp else 0.dp)
                        .clip(CircleShape)
                        .background(fill),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isSelected -> Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = contentColorOn(fill),
                            modifier = Modifier.size(18.dp)
                        )
                        color == HabitColor.AUTO -> Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = contentColorOn(fill),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = color.displayName,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) cs.onSurface else cs.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/** Duzenleme ekranlari icin baslikli renk secici (anahtar olarak kaydeder). */
@Composable
fun HabitColorPickerSection(
    selectedKey: String,
    onSelectKey: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Renk",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Bugün listesinde bu alışkanlığın amblemi ve işaret düğmesi bu renkte görünür.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HabitColorPickerRow(
            selected = HabitColor.fromKey(selectedKey),
            onSelect = { onSelectKey(it.key) }
        )
    }
}
