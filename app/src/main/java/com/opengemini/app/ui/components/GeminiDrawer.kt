package com.opengemini.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opengemini.app.data.Conversation
import com.opengemini.app.ui.theme.GeminiTheme

@Composable
fun GeminiDrawerContent(
    conversations: List<Conversation>,
    activeConversationId: String?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
    onNewChat: () -> Unit,
    onNewNotebook: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenApiKeys: () -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GeminiTheme.colors
    var searchExpanded by remember { mutableStateOf(false) }
    var pinnedOnly by remember { mutableStateOf(false) }

    val filtered = remember(conversations, searchQuery, pinnedOnly) {
        conversations.filter { c ->
            val matchQuery = searchQuery.isBlank() || c.title.contains(searchQuery, ignoreCase = true)
            val matchPin = !pinnedOnly || c.pinned
            matchQuery && matchPin
        }.sortedWith(compareByDescending<Conversation> { it.pinned }.thenByDescending { it.updatedAt })
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth(0.92f)
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            // Header: Gemini | search | X
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Gemini",
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { searchExpanded = !searchExpanded }) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Поиск",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(23.dp),
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Закрыть",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(23.dp),
                    )
                }
            }

            AnimatedVisibility(visible = searchExpanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceBubble)
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                ) {
                    if (searchQuery.isEmpty()) {
                        Text("Поиск по чатам...", color = colors.textSecondary, fontSize = 14.5.sp)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 14.5.sp),
                        cursorBrush = SolidColor(colors.accentBlueBright),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp),
            ) {
                item {
                    DrawerNavItem(Icons.Outlined.GridView, "Библиотека") { onClose() }
                    DrawerNavItem(Icons.Outlined.Schedule, "Запланировано") { onClose() }
                    DrawerNavItem(Icons.Outlined.Hexagon, "Настройка API") {
                        onClose()
                        onOpenApiKeys()
                    }
                    DrawerNavItem(Icons.Outlined.VideoLibrary, "Видео") { onClose() }

                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "Блокноты",
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp),
                    )
                    DrawerNavItem(Icons.Outlined.Add, "Новый блокнот") {
                        onNewNotebook()
                        onClose()
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (pinnedOnly) "Закреплённые" else "Все",
                            color = colors.textSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Icon(
                            imageVector = Icons.Outlined.FilterAlt,
                            contentDescription = "Фильтр",
                            tint = if (pinnedOnly) colors.accentBlueBright else colors.textSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { pinnedOnly = !pinnedOnly },
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = "История чатов пока пуста",
                            color = colors.textTertiary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { conv ->
                        val active = conv.id == activeConversationId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) colors.surfaceBubble else Color.Transparent)
                                .clickable {
                                    onOpenConversation(conv.id)
                                    onClose()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (conv.pinned) {
                                Icon(
                                    imageVector = Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    tint = colors.accentBlueBright,
                                    modifier = Modifier.size(15.dp).padding(end = 6.dp),
                                )
                            }
                            Text(
                                text = conv.title,
                                color = colors.textPrimary,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Outlined.PushPin,
                                contentDescription = "Закрепить",
                                tint = if (conv.pinned) colors.accentBlueBright else colors.textTertiary.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onTogglePin(conv.id) }
                                    .padding(2.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Удалить",
                                tint = colors.textTertiary.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onDeleteConversation(conv.id) }
                                    .padding(2.dp),
                            )
                        }
                    }
                }
            }
        }

        // Bottom gradient fade + floating Settings circle & blue "Чат" pill (screenshot 05)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, colors.background.copy(alpha = 0.94f), colors.background),
                    ),
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceBubble)
                        .border(0.5.dp, colors.border, CircleShape)
                        .clickable {
                            onClose()
                            onOpenSettings()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Настройки",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(23.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF4285F4))
                        .clickable {
                            onNewChat()
                            onClose()
                        }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = "Чат",
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = GeminiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = colors.textPrimary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            color = colors.textPrimary,
            fontSize = 15.5.sp,
        )
    }
}
