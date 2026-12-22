package com.example.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.HabitLayoutStyle
import com.example.ui.components.ProfileAvatar

// Bugun ekraninin daralan ust cubugu.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TodayCollapsibleTopBar(
    greetingLabel: String,
    dateLabel: String,
    displayName: String,
    stageLevel: Int,
    photoPath: String,
    photoVersion: Long,
    scrollBehavior: TopAppBarScrollBehavior,
    advancedFeaturesEnabled: Boolean,
    isEditingPastDay: Boolean,
    currentLayoutStyle: HabitLayoutStyle,
    archivedCount: Int,
    canReorder: Boolean,
    isReorderMode: Boolean,
    onAvatarClick: () -> Unit,
    onOpenPastDaysPicker: () -> Unit,
    onOpenArchivedHabits: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenUrge: () -> Unit,
    onSelectLayoutStyle: (HabitLayoutStyle) -> Unit,
    onToggleReorder: () -> Unit
) {
    var showOverflowMenu by remember { mutableStateOf(false) }

    TopAppBar(
        expandedHeight = 64.dp,
        scrollBehavior = scrollBehavior,
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        navigationIcon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .minimumInteractiveComponentSize()
            ) {
                ProfileAvatar(
                    displayName = displayName,
                    photoPath = photoPath,
                    stageLevel = stageLevel,
                    photoVersion = photoVersion,
                    size = 36.dp,
                    onClick = onAvatarClick,
                    modifier = Modifier.testTag("today_header_avatar")
                )
            }
        },
        title = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = greetingLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .graphicsLayer {
                            val f = scrollBehavior.state.collapsedFraction
                                .takeIf { it.isFinite() }
                                ?.coerceIn(0f, 1f) ?: 0f
                            alpha = (1f - f * 1.6f).coerceIn(0f, 1f)
                            translationY = -f * 6.dp.toPx()
                        }
                        .testTag("today_header_greeting")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .graphicsLayer {
                            val f = scrollBehavior.state.collapsedFraction
                                .takeIf { it.isFinite() }
                                ?.coerceIn(0f, 1f) ?: 0f
                            translationY = -f * 4.dp.toPx()
                            alpha = (1f - f * 0.25f).coerceIn(0.75f, 1f)
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenPastDaysPicker)
                        .padding(vertical = 2.dp)
                        .testTag("today_date_picker_btn")
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (isEditingPastDay) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = "Geçmiş gün seç",
                        tint = if (isEditingPastDay) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        },
        actions = {
            FilledTonalButton(
                onClick = onOpenUrge,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(36.dp)
                    .testTag("today_header_urge_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SelfImprovement,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Dürtü",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Box {
                IconButton(
                    onClick = { showOverflowMenu = true },
                    modifier = Modifier.testTag("today_overflow_menu_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Diğer işlemler",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }

                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Ara", fontWeight = FontWeight.Medium) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showOverflowMenu = false
                            onOpenGlobalSearch()
                        },
                        modifier = Modifier.testTag("today_menu_search")
                    )

                    if (canReorder) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isReorderMode) "Sıralamayı bitir" else "Sırala",
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isReorderMode) Icons.Rounded.Check else Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showOverflowMenu = false
                                onToggleReorder()
                            },
                            modifier = Modifier.testTag("today_menu_reorder")
                        )
                    }

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Düzenle (Rutinler)",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showOverflowMenu = false
                            onOpenRoutines()
                        },
                        modifier = Modifier.testTag("today_menu_routines")
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Geçmiş günü düzenle",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showOverflowMenu = false
                            onOpenPastDaysPicker()
                        },
                        modifier = Modifier.testTag("today_menu_past_days")
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (archivedCount > 0) "Arşivlenenler ($archivedCount)" else "Arşivlenenler",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Archive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showOverflowMenu = false
                            onOpenArchivedHabits()
                        },
                        modifier = Modifier.testTag("today_menu_archived_habits")
                    )

                    if (advancedFeaturesEnabled) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        HabitLayoutStyle.entries.forEach { style ->
                            val selected = style == currentLayoutStyle
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = style.displayName,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                trailingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Seçili",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    showOverflowMenu = false
                                    onSelectLayoutStyle(style)
                                },
                                modifier = Modifier.testTag("today_layout_item_${style.name.lowercase()}")
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Yıllık İz Haritası", fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Insights,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showOverflowMenu = false
                                onOpenInsights()
                            },
                            modifier = Modifier.testTag("today_menu_insights")
                        )
                    }
                }
            }
        },
        modifier = Modifier.testTag("today_collapsible_top_bar")
    )
}
