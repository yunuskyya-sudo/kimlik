package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.unit.sp
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.HabitLayoutStyle
import com.example.data.preferences.HabitVisualStyle
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.UserPreferences
import com.example.domain.model.HabitMasteryInfo
import com.example.domain.model.HabitMasteryTier
import com.example.ui.components.HabitMasteryEmblem
import com.example.ui.components.HabitTierScene
import com.example.ui.components.habitMasteryCardSurface
import com.example.ui.components.resolveHabitMasteryPalette
import com.example.ui.theme.palettePreviewSwatches

/**
 * Profesyonel Tema & Gorunum Studyosu (dogrudan Ayarlar sekmesi icinde canli onizlemeli duzen).
 */
@Composable
fun SettingsThemeStudioSection(
    preferences: UserPreferences,
    onSelectThemeMode: (ThemePreference) -> Unit,
    onSelectPalette: (AppColorPalette) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectLayout: (HabitLayoutStyle) -> Unit,
    onSelectCardStyle: (CardDesignStyle) -> Unit,
    onSelectVisualStyle: (HabitVisualStyle) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (preferences.advancedFeaturesEnabled) {
            // 1. Canli Gorunum Onizleme Karti
            LiveThemePreviewCard(preferences = preferences)
        }

        // 2. Isik Modu (varsayilan sade kart) ve gelismis modda renk paletleri
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SectionHeaderRow(
                    icon = Icons.Rounded.Palette,
                    title = if (preferences.advancedFeaturesEnabled) "Renk Atmosferi & Işık Modu" else "Tema",
                    subtitle = if (preferences.advancedFeaturesEnabled) {
                        "Global kontrast dengeli temalar tek dokunuşla uygulanır"
                    } else {
                        "Telefonunla aynı, açık ya da koyu"
                    }
                )

                // Isik Modu (Sistem / Acik / Koyu)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        Triple(ThemePreference.SYSTEM, "Sistem", Icons.Rounded.BrightnessAuto),
                        Triple(ThemePreference.LIGHT, "Açık", Icons.Rounded.LightMode),
                        Triple(ThemePreference.DARK, "Koyu", Icons.Rounded.DarkMode)
                    )
                    modes.forEachIndexed { index, (mode, label, icon) ->
                        SegmentedButton(
                            selected = preferences.themePreference == mode,
                            onClick = { onSelectThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (preferences.advancedFeaturesEnabled) {
                    // 2 Sutunlu Renk Paleti Izgarasi
                    val paletteRows = AppColorPalette.entries.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        paletteRows.forEach { rowPalettes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowPalettes.forEach { palette ->
                                    val selected = !preferences.dynamicColorEnabled && preferences.colorPalette == palette
                                    PaletteGridTile(
                                        palette = palette,
                                        selected = selected,
                                        onClick = { onSelectPalette(palette) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_palette_${palette.name.lowercase()}")
                                    )
                                }
                                if (rowPalettes.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Dynamic Color
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dynamic Color (Android 12+)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Cihaz duvar kağıdına göre sistem renklerini otomatik uyarla.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = preferences.dynamicColorEnabled,
                            onCheckedChange = onToggleDynamicColor,
                            modifier = Modifier.testTag("settings_dynamic_color_switch")
                        )
                    }
                }
            }
        }

        // 2b. Seviye gorsel tarzi (her zaman gorunur - 5 yatay kart + canli Sv.5 Kimlik mini onizleme)
        if (preferences.advancedFeaturesEnabled) {
            HabitVisualStylePickerCard(
                selectedStyle = preferences.habitVisualStyle,
                cardDesignStyle = preferences.cardDesignStyle,
                onSelectStyle = onSelectVisualStyle
            )
        }

        if (preferences.advancedFeaturesEnabled) {
            // 3. Aliskanlik Ekran Duzeni & Kart Yuzey Stili
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SectionHeaderRow(
                        icon = Icons.Rounded.ViewQuilt,
                        title = "Alışkanlık Ekran Düzeni",
                        subtitle = "Bugün sekmesindeki kart yoğunluğunu ve yerleşimini seç"
                    )

                    val layoutItems = listOf(
                        Triple(HabitLayoutStyle.DIRECT_INPUT, Icons.Rounded.EditNote, "Alışkanlık adı + girdi"),
                        Triple(HabitLayoutStyle.QUICK_ENTRY, Icons.Rounded.Checklist, "Tek dokunuş hızlı giriş"),
                        Triple(HabitLayoutStyle.EDITORIAL_CARD, Icons.Rounded.ViewAgenda, "28 gün zincir + bağlam"),
                        Triple(HabitLayoutStyle.COMPACT_LIST, Icons.Rounded.ViewStream, "Sade tek satır odak"),
                        Triple(HabitLayoutStyle.BENTO_GRID, Icons.Rounded.GridView, "2 sütun modern vitrin")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        layoutItems.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { (style, icon, shortDesc) ->
                                    LayoutPreviewTile(
                                        title = style.displayName,
                                        description = shortDesc,
                                        icon = icon,
                                        selected = preferences.habitLayoutStyle == style,
                                        onClick = { onSelectLayout(style) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_layout_${style.name.lowercase()}")
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Style,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Kart Yüzey Stili", style = MaterialTheme.typography.titleSmall)
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        CardDesignStyle.entries.forEachIndexed { index, style ->
                            SegmentedButton(
                                selected = preferences.cardDesignStyle == style,
                                onClick = { onSelectCardStyle(style) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = CardDesignStyle.entries.size
                                ),
                                modifier = Modifier.testTag("settings_card_style_${style.name.lowercase()}")
                            ) {
                                Text(style.displayName, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveThemePreviewCard(
    preferences: UserPreferences
) {
    val activePaletteName = if (preferences.dynamicColorEnabled) {
        "Dynamic Color"
    } else {
        preferences.colorPalette.displayName
    }

    val previewCardColor = when (preferences.cardDesignStyle) {
        CardDesignStyle.SOFT_ELEVATED -> MaterialTheme.colorScheme.surfaceContainerLow
        CardDesignStyle.CRISP_OUTLINED -> MaterialTheme.colorScheme.surface
        CardDesignStyle.TONAL_LAYERED -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val previewCardBorder = when (preferences.cardDesignStyle) {
        CardDesignStyle.CRISP_OUTLINED -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "CANLI ÖNİZLEME",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "$activePaletteName • ${preferences.themePreference.displayLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Ornek Aliskanlik Karti
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = previewCardColor),
                border = previewCardBorder,
                elevation = CardDefaults.cardElevation(
                    defaultElevation = if (preferences.cardDesignStyle == CardDesignStyle.SOFT_ELEVATED) 2.dp else 0.dp
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ağırlık Antrenmanı",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${preferences.habitLayoutStyle.displayName} • ${preferences.cardDesignStyle.displayName} stil",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteGridTile(
    palette: AppColorPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (primarySwatch, secondarySwatch, surfaceSwatch) = palettePreviewSwatches(palette)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 3 renkli modern palet cubugu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                        .background(primarySwatch)
                )
                Box(
                    modifier = Modifier
                        .weight(0.28f)
                        .fillMaxHeight()
                        .background(secondarySwatch)
                )
                Box(
                    modifier = Modifier
                        .weight(0.20f)
                        .fillMaxHeight()
                        .background(surfaceSwatch)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = palette.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Seçili",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LayoutPreviewTile(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Seçili",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeaderRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HabitVisualStylePickerCard(
    selectedStyle: HabitVisualStyle,
    cardDesignStyle: CardDesignStyle,
    onSelectStyle: (HabitVisualStyle) -> Unit
) {
    val previewMastery = androidx.compose.runtime.remember {
        HabitMasteryInfo(
            tier = HabitMasteryTier.IDENTITY,
            peakTier = HabitMasteryTier.IDENTITY,
            nextTier = null,
            accumulatedDays = 70.0,
            peakAccumulatedDays = 70.0,
            recent14RatePercent = 91,
            recent28RatePercent = 91,
            activeStreakDays = 70,
            bestStreakDays = 70,
            progressToNext = 1f,
            daysToNextTier = 0
        )
    }
    val previewPalette = resolveHabitMasteryPalette(
        tier = HabitMasteryTier.IDENTITY,
        isBad = false,
        isNoToday = false,
        cardStyle = cardDesignStyle,
        isYesToday = true
    )
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_visual_style_section")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeaderRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Seviye görsel tarzı",
                subtitle = "Alışkanlık kartlarının sahne ve amblem görünümünü seç"
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_visual_style_lazy_row")
            ) {
                items(HabitVisualStyle.entries, key = { it.name }) { style ->
                    val isSelected = style == selectedStyle
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .width(214.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectStyle(style) }
                            .testTag("settings_visual_style_${style.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Canli Sv.5 Kimlik mini onizleme karti
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .habitMasteryCardSurface(
                                        palette = previewPalette,
                                        tier = HabitMasteryTier.IDENTITY,
                                        cornerRadius = 16.dp,
                                        isHighlighted = false,
                                        allowContinuousAnimation = isSelected
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                ) {
                                    HabitTierScene(
                                        style = style,
                                        tier = HabitMasteryTier.IDENTITY,
                                        primaryColor = primary,
                                        tertiaryColor = tertiary,
                                        animationsEnabled = isSelected,
                                        sceneWidth = 100.dp,
                                        sceneHeight = 78.dp,
                                        modifier = Modifier.offset(x = 94.dp, y = 0.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HabitMasteryEmblem(
                                        mastery = previewMastery,
                                        palette = previewPalette,
                                        isCompletedToday = true,
                                        visualStyle = style,
                                        visualSize = 44.dp,
                                        allowContinuousAnimation = isSelected
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(previewPalette.badgeBg)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "SV.5 · KİMLİK",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp,
                                                color = previewPalette.badgeFg,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = "Kimlik Zirvesi",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = previewPalette.titleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Seçili tarz",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
