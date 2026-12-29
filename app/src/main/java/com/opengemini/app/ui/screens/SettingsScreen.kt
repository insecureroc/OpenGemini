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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opengemini.app.BuildConfig
import com.opengemini.app.data.AppUpdater
import com.opengemini.app.data.ReasoningLevel
import com.opengemini.app.data.UpdateCheckResult
import com.opengemini.app.data.UpdateManifest
import com.opengemini.app.ui.ChatUiState
import com.opengemini.app.ui.ChatViewModel
import com.opengemini.app.ui.theme.GeminiTheme
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: ChatUiState,
    viewModel: ChatViewModel,
    onBack: () -> Unit,
    onOpenApiKeys: () -> Unit,
) {
    val colors = GeminiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSystemPromptDialog by remember { mutableStateOf(false) }
    var promptDraft by remember { mutableStateOf(state.settings.systemPrompt) }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showReasoningDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    // In-app updater dialog state
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf("") }
    var availableManifest by remember { mutableStateOf<UpdateManifest?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    val totalKeys = remember(state.settings.providers) {
        state.settings.providers.sumOf { p -> p.apiKeys.count { it.isNotBlank() } }
    }

    fun startUpdateCheck() {
        showUpdateDialog = true
        isCheckingUpdate = true
        isDownloadingUpdate = false
        downloadProgress = 0f
        availableManifest = null
        updateStatusText = "Проверка обновлений..."
        scope.launch {
            when (val res = AppUpdater.checkForUpdate()) {
                is UpdateCheckResult.UpToDate -> {
                    updateStatusText = "Установлена последняя версия (пре-альфа ${res.currentVersion})"
                }
                is UpdateCheckResult.Available -> {
                    availableManifest = res.manifest
                    updateStatusText = buildString {
                        append("Доступна ${res.manifest.stage} ${res.manifest.versionName}")
                        if (res.manifest.notes.isNotBlank()) {
                            append("\n\n${res.manifest.notes}")
                        }
                    }
                }
                is UpdateCheckResult.Error -> {
                    updateStatusText = res.message
                }
            }
            isCheckingUpdate = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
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
            // Top grouped card — API keys added exclusively here!
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Outlined.Key,
                    title = "API-ключи и провайдеры",
                    subtitle = if (totalKeys > 0) "Ключей настроено: $totalKeys" else "Добавить кастомного провайдера и ключ",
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
                    valueLabel = if (state.settings.activeModelId.isBlank()) "Авто" else state.settings.activeModelLabel,
                    onClick = onOpenApiKeys,
                )
            }

            SettingsSectionTitle("Обновления и поддержка")
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Outlined.SystemUpdate,
                    title = "Обновление приложения",
                    subtitle = "Пре-альфа ${BuildConfig.VERSION_NAME} — проверить новую версию",
                    iconTint = colors.accentBlueBright,
                    onClick = { startUpdateCheck() },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Outlined.Info,
                    title = "О приложении",
                    subtitle = "OpenGemini пре-альфа ${BuildConfig.VERSION_NAME}",
                    onClick = { showAboutDialog = true },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDownloadingUpdate) showUpdateDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Обновление приложения", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (isCheckingUpdate) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(updateStatusText, color = colors.textSecondary, fontSize = 14.sp)
                        }
                    } else {
                        Text(updateStatusText, color = colors.textSecondary, fontSize = 14.sp)
                    }
                    if (isDownloadingUpdate) {
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "Загрузка: ${(downloadProgress * 100).toInt()}%",
                            color = colors.textSecondary,
                            fontSize = 12.5.sp,
                        )
                    }
                }
            },
            confirmButton = {
                val manifest = availableManifest
                if (manifest != null && !isDownloadingUpdate && !isCheckingUpdate) {
                    TextButton(onClick = {
                        isDownloadingUpdate = true
                        downloadProgress = 0f
                        scope.launch {
                            AppUpdater.downloadAndInstall(
                                context = context,
                                apkUrl = manifest.apkUrl,
                                onProgress = { p -> downloadProgress = p },
                                onError = { err ->
                                    isDownloadingUpdate = false
                                    updateStatusText = err
                                },
                            )
                        }
                    }) {
                        Text("Скачать и установить", color = colors.accentBlueBright)
                    }
                }
            },
            dismissButton = {
                if (!isDownloadingUpdate) {
                    TextButton(onClick = { showUpdateDialog = false }) {
                        Text("Закрыть", color = colors.textSecondary)
                    }
                }
            },
        )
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
            title = { Text("OpenGemini пре-альфа ${BuildConfig.VERSION_NAME}", color = colors.textPrimary) },
            text = {
                Text(
                    "Лёгкий клиент с интерфейсом в стиле Gemini, созданный с нуля на Kotlin и Jetpack Compose. " +
                        "Без встроенных моделей и без входа в аккаунт — только ваши кастомные провайдеры и ключи.",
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
