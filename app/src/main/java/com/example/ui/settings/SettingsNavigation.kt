package com.example.ui.settings

import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Security
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Ayarlar bolumleri, ust cubuk ve kenar cubugu.

/**
 * Ayarlar kenar cubugu bolumleri. Ad (name) degerleri gezinme rotalarinda kullanildigi icin
 * eski degerler (THEME, ACCOUNT, NOTIFICATIONS, DATA) korunur; THEME artik "Gelismis" bolumudur.
 */
enum class SettingsSectionTab(val label: String, val subtitle: String, val testTag: String) {
    NOTIFICATIONS("Bildirimler", "Hatırlatmalar, izinler ve erteleme", "settings_tab_notifications"),
    DATA("Yedek ve veri", "Telefon yedeği, Excel içe ve dışa aktarma", "settings_tab_data"),
    ACCOUNT("Güvenlik", "Uygulama kilidi ve ekran gizliliği", "settings_tab_account"),
    HABITS("Alışkanlıklar", "Arşiv ve seviye vitrini", "settings_tab_habits"),
    THEME("Gelişmiş", "Ek özellikler, düzenler ve araçlar", "settings_tab_theme"),
    ABOUT("Hakkında", "Sürüm ve hata raporu", "settings_tab_about")
}

internal fun SettingsSectionTab.icon(): androidx.compose.ui.graphics.vector.ImageVector = when (this) {
    SettingsSectionTab.NOTIFICATIONS -> Icons.Rounded.NotificationsActive
    SettingsSectionTab.DATA -> Icons.Rounded.Backup
    SettingsSectionTab.ACCOUNT -> Icons.Rounded.Security
    SettingsSectionTab.HABITS -> Icons.Rounded.Inventory2
    SettingsSectionTab.THEME -> Icons.Rounded.Tune
    SettingsSectionTab.ABOUT -> Icons.Rounded.Info
}

@Composable
internal fun SettingsTopBar(
    title: String,
    showMenu: Boolean,
    onMenu: () -> Unit,
    onNavigateBack: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onNavigateBack != null) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("settings_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri dön")
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = if (onNavigateBack == null) 12.dp else 0.dp)
        )
        if (showMenu) {
            IconButton(onClick = onMenu, modifier = Modifier.testTag("settings_sidebar_btn")) {
                Icon(Icons.Rounded.Menu, contentDescription = "Ayar bölümleri")
            }
        }
    }
}

/** Ayarlar kenar cubugu: bolumler, secili olan vurgulu. Gorunum ayri ekranda acilir. */
@Composable
fun SettingsSidebar(
    active: SettingsSectionTab?,
    advancedEnabled: Boolean,
    onSelect: (SettingsSectionTab) -> Unit,
    onOpenAppearance: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 16.dp)
            .testTag("settings_sidebar"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "Ayarlar",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, bottom = 12.dp, top = 4.dp)
        )
        NavigationDrawerItem(
            label = { Text("Görünüm") },
            icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
            badge = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant) },
            selected = false,
            onClick = onOpenAppearance,
            modifier = Modifier.testTag("settings_sidebar_appearance")
        )
        SettingsSectionTab.entries.forEach { section ->
            if (section == SettingsSectionTab.ABOUT) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = cs.outlineVariant.copy(alpha = 0.5f)
                )
            }
            NavigationDrawerItem(
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(section.label)
                        if (section == SettingsSectionTab.THEME && advancedEnabled) {
                            Text(
                                text = "Açık",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onPrimaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(cs.primaryContainer)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                },
                icon = { Icon(section.icon(), contentDescription = null) },
                selected = active == section,
                onClick = { onSelect(section) },
                modifier = Modifier.testTag("settings_sidebar_${section.name.lowercase()}")
            )
        }
    }
}
