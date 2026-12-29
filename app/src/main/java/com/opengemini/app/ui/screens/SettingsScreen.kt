package com.opengemini.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opengemini.app.data.ReasoningLevel
import com.opengemini.app.ui.ChatUiState
import com.opengemini.app.ui.ChatViewModel
import com.opengemini.app.ui.theme.GeminiTheme

@Composable
fun SettingsScreen(
    state: ChatUiState,
    viewModel: ChatViewModel,
    onBack: () -> Unit,
    onOpenApiKeys: () -> Unit,
) {
    val colors = GeminiTheme.colors
    var showSystemPromptDialog by remember { mutableStateOf(false) }
    var promptDraft by remember { mutableStateOf(state.settings.systemPrompt) }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showReasoningDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val totalKeys = remember(state.settings.providers) {
        state.settings.providers.sumOf { p -> p.apiKeys.count { it.isNotBlank() } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header (screenshot 06)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, "Назад", tint = colors.textPrimary)
            }
            Box(modifier = Modifier.weight(1f).padding(end = 48.dp), contentAlignment = Alignment.Center) {
                Text("Настройки", color = colors.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Medium)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top grouped card — replaces "Настройки аккаунта" with prominent API Keys button!
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Outlined.Key,
                    title = "API-ключи и провайдеры",
                    subtitle = if (totalKeys > 0) "Ключей настроено: $totalKeys" else "Нажмите, чтобы добавить ключ",
                    iconTint = colors.accentBlueBright,
                    onClick = onOpenApiKeys,
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Outlined.Psychology,
                    title = "Уровень рассуждений по умолчанию",
                    valueLabel = state.settings.defaultReasoning.label,
                    onClick = { showReasoningDialog = true },
                )
            }

            SettingsSectionTitle("Настройки")
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Персональный интеллект",
                    subtitle = "Системный промпт и стиль ответов",
                    onClick = {
                        promptDraft = state.settings.systemPrompt
                        showSystemPromptDialog = true
                    },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Outlined.DarkMode,
                    title = "Тема",
                    valueLabel = when (state.settings.themeMode) {
                        "light" -> "Светлая"
                        "system" -> "Системная"
                        else -> "Тёмная"
                    },
                    onClick = { showThemeDialog = true },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Outlined.RecordVoiceOver,
                    title = "Голосовой ввод и озвучка",
                    subtitle = "Скорость TTS: ${"%.1f".format(state.settings.ttsRate)}x",
                    onClick = { showVoiceDialog = true },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Outlined.Tune,
                    title = "Активная модель",
                    valueLabel = state.settings.activeModelLabel,
                    onClick = onOpenApiKeys,
                )
            }

            SettingsSectionTitle("Поддержка")
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Outlined.Info,
                    title = "О приложении",
                    subtitle = "OpenGemini v1.0.0 — без входа в аккаунт",
                    onClick = { showAboutDialog = true },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showSystemPromptDialog) {
        AlertDialog(
            onDismissRequest = { showSystemPromptDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Системный промпт", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = promptDraft,
                    onValueChange = { promptDraft = it },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateSettings { it.copy(systemPrompt = promptDraft.trim()) }
                    showSystemPromptDialog = false
                }) { Text("Сохранить", color = colors.accentBlueBright) }
            },
            dismissButton = {
                TextButton(onClick = { showSystemPromptDialog = false }) { Text("Отмена", color = colors.textSecondary) }
            },
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Выберите тему", color = colors.textPrimary) },
            text = {
                Column {
                    listOf("dark" to "Тёмная (AMOLED)", "light" to "Светлая", "system" to "Системная").forEach { (k, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateSettings { it.copy(themeMode = k) }
                                    showThemeDialog = false
                                }
                                .padding(vertical = 12.dp),
                        ) {
                            Text(
                                text = label,
                                color = if (state.settings.themeMode == k) colors.accentBlueBright else colors.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = if (state.settings.themeMode == k) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("Закрыть", color = colors.textSecondary) }
            },
        )
    }

    if (showReasoningDialog) {
        AlertDialog(
            onDismissRequest = { showReasoningDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Уровень рассуждений", color = colors.textPrimary) },
            text = {
                Column {
                    ReasoningLevel.entries.forEach { level ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setReasoningLevel(level)
                                    showReasoningDialog = false
                                }
                                .padding(vertical = 10.dp),
                        ) {
                            Text(
                                level.label,
                                color = if (state.settings.defaultReasoning == level) colors.accentBlueBright else colors.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(level.subtitle, color = colors.textSecondary, fontSize = 13.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReasoningDialog = false }) { Text("Закрыть", color = colors.textSecondary) }
            },
        )
    }

    if (showVoiceDialog) {
        var rate by remember { mutableFloatStateOf(state.settings.ttsRate) }
        var pitch by remember { mutableFloatStateOf(state.settings.ttsPitch) }
        AlertDialog(
            onDismissRequest = { showVoiceDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Настройки озвучки (TTS)", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Скорость: ${"%.1f".format(rate)}x", color = colors.textPrimary, fontSize = 14.sp)
                    Slider(value = rate, onValueChange = { rate = it }, valueRange = 0.7f..1.6f)
                    Text("Тон: ${"%.1f".format(pitch)}", color = colors.textPrimary, fontSize = 14.sp)
                    Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.7f..1.4f)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateSettings { it.copy(ttsRate = rate, ttsPitch = pitch) }
                    showVoiceDialog = false
                }) { Text("Сохранить", color = colors.accentBlueBright) }
            },
            dismissButton = {
                TextButton(onClick = { showVoiceDialog = false }) { Text("Отмена", color = colors.textSecondary) }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("OpenGemini v1.0.0", color = colors.textPrimary) },
            text = {
                Text(
                    "Лёгкий клиент с интерфейсом в стиле Gemini, созданный с нуля на Kotlin и Jetpack Compose. " +
                        "Работает напрямую по вашим API-ключам (Gemini Native /v1beta и OpenAI-Compatible /v1), без входа в аккаунт.",
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Ок", color = colors.accentBlueBright) }
            },
        )
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        color = GeminiTheme.colors.textSecondary,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 12.dp, top = 4.dp),
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(GeminiTheme.colors.surfaceBubble),
    ) {
        content()
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = GeminiTheme.colors.divider,
        modifier = Modifier.padding(horizontal = 18.dp),
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    valueLabel: String? = null,
    iconTint: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit,
) {
    val colors = GeminiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint ?: colors.textPrimary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.textPrimary, fontSize = 15.5.sp)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = colors.textSecondary, fontSize = 13.sp)
            }
        }
        if (!valueLabel.isNullOrBlank()) {
            Text(
                text = valueLabel,
                color = colors.textSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(end = 6.dp),
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}
