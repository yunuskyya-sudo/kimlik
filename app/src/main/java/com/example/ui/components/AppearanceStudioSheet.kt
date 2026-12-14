package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.HabitLayoutStyle
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.UserPreferences
import com.example.ui.theme.palettePreviewSwatches

/**
 * Profesyonel Gorunum ve Tema Studyosu:
 * Bugun aliskanlik gorunumunu (Kart / Kompakt Liste / Vitrin Izgara),
 * 12 farklı renk tema paletini, kart yüzey stilini ve açık/koyu modu anlık önizlemeyle günceller.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppearanceStudioSheet(
    preferences: UserPreferences,
    onSelectLayout: (HabitLayoutStyle) -> Unit,
    onSelectPalette: (AppColorPalette) -> Unit,
    onSelectCardStyle: (CardDesignStyle) -> Unit,
    onSelectThemeMode: (ThemePreference) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Görünüm & Tema Stüdyosu",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Alışkanlık ekranının düzenini, kart stilini ve renk atmosferini anlık olarak özelleştir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Aliskanlik Gorunum Modu
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Alışkanlık Görünüm Düzeni", style = MaterialTheme.typography.titleSmall)
                LayoutOptionTile(
                    style = HabitLayoutStyle.DIRECT_INPUT,
                    icon = Icons.Rounded.EditNote,
                    selected = preferences.habitLayoutStyle == HabitLayoutStyle.DIRECT_INPUT,
                    onClick = { onSelectLayout(HabitLayoutStyle.DIRECT_INPUT) },
                    modifier = Modifier.fillMaxWidth().testTag("layout_opt_direct")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LayoutOptionTile(
                        style = HabitLayoutStyle.QUICK_ENTRY,
                        icon = Icons.Rounded.Checklist,
                        selected = preferences.habitLayoutStyle == HabitLayoutStyle.QUICK_ENTRY,
                        onClick = { onSelectLayout(HabitLayoutStyle.QUICK_ENTRY) },
                        modifier = Modifier.weight(1f).testTag("layout_opt_quick")
                    )
                    LayoutOptionTile(
                        style = HabitLayoutStyle.EDITORIAL_CARD,
                        icon = Icons.Rounded.ViewAgenda,
                        selected = preferences.habitLayoutStyle == HabitLayoutStyle.EDITORIAL_CARD,
                        onClick = { onSelectLayout(HabitLayoutStyle.EDITORIAL_CARD) },
                        modifier = Modifier.weight(1f).testTag("layout_opt_card")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LayoutOptionTile(
                        style = HabitLayoutStyle.COMPACT_LIST,
                        icon = Icons.Rounded.ViewStream,
                        selected = preferences.habitLayoutStyle == HabitLayoutStyle.COMPACT_LIST,
                        onClick = { onSelectLayout(HabitLayoutStyle.COMPACT_LIST) },
                        modifier = Modifier.weight(1f).testTag("layout_opt_compact")
                    )
                    LayoutOptionTile(
                        style = HabitLayoutStyle.BENTO_GRID,
                        icon = Icons.Rounded.GridView,
                        selected = preferences.habitLayoutStyle == HabitLayoutStyle.BENTO_GRID,
                        onClick = { onSelectLayout(HabitLayoutStyle.BENTO_GRID) },
                        modifier = Modifier.weight(1f).testTag("layout_opt_grid")
                    )
                }
            }

            // 2. Kart Tasarim Stili
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Kart Yüzey Stili", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    CardDesignStyle.entries.forEachIndexed { index, style ->
                        SegmentedButton(
                            selected = preferences.cardDesignStyle == style,
                            onClick = { onSelectCardStyle(style) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = CardDesignStyle.entries.size
                            )
                        ) {
                            Text(style.displayName, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 3. Profesyonel Tema Paletleri
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tasarım Temaları", style = MaterialTheme.typography.titleSmall)
                AppColorPalette.entries.forEach { palette ->
                    val selected = !preferences.dynamicColorEnabled && preferences.colorPalette == palette
                    val (primarySwatch, secondarySwatch, surfaceSwatch) = palettePreviewSwatches(palette)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPalette(palette) }
                            .testTag("palette_${palette.name.lowercase()}"),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 3-renkli palet onizleme diski
                            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                SwatchDot(primarySwatch)
                                SwatchDot(secondarySwatch)
                                SwatchDot(surfaceSwatch)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = palette.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = palette.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Seçili tema",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // 4. Aydinlik / Karanlik Mod & Dynamic Color
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Işık Modu", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemePreference.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.themePreference == mode,
                            onClick = { onSelectThemeMode(mode) },
                            label = { Text(mode.displayLabel) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dynamic Color (Android 12+)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Cihaz duvar kağıdına göre renkleri otomatik uyarla",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.dynamicColorEnabled,
                        onCheckedChange = onToggleDynamicColor
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LayoutOptionTile(
    style: HabitLayoutStyle,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = style.displayName,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = style.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SwatchDot(color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
    )
}
