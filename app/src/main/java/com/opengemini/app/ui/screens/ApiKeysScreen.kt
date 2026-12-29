package com.opengemini.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opengemini.app.data.ProviderConfig
import com.opengemini.app.data.ProviderType
import com.opengemini.app.ui.ChatUiState
import com.opengemini.app.ui.ChatViewModel
import com.opengemini.app.ui.theme.GeminiTheme

@Composable
fun ApiKeysScreen(
    state: ChatUiState,
    viewModel: ChatViewModel,
    onBack: () -> Unit,
) {
    val colors = GeminiTheme.colors
    var editingProvider by remember { mutableStateOf<ProviderConfig?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Outlined.ArrowBack, "Назад", tint = colors.textPrimary)
                }
                Text(
                    text = "API-ключи и провайдеры",
                    color = colors.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Text(
                        text = "Ключи хранятся только локально на устройстве. Можно указать несколько ключей (по одному на строку) — при ошибке сработает авто-переключение.",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }

                items(state.settings.providers, key = { it.id }) { provider ->
                    val isActiveProvider = provider.id == state.settings.activeProviderId
                    val keyCount = provider.apiKeys.count { it.isNotBlank() }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(colors.surfaceBubble)
                            .border(
                                width = if (isActiveProvider) 1.dp else 0.5.dp,
                                color = if (isActiveProvider) colors.accentBlueBright.copy(alpha = 0.65f) else colors.border,
                                shape = RoundedCornerShape(22.dp),
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = null,
                                tint = if (keyCount > 0) colors.accentBlueBright else colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.name, color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${if (provider.type == ProviderType.GEMINI_NATIVE) "Gemini /v1beta" else "OpenAI /v1"} • Ключей: $keyCount",
                                    color = colors.textSecondary,
                                    fontSize = 12.5.sp,
                                )
                            }
                            IconButton(onClick = { editingProvider = provider }) {
                                Icon(Icons.Outlined.Edit, "Изменить", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { viewModel.deleteProvider(provider.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, "Удалить", tint = colors.danger, modifier = Modifier.size(20.dp))
                            }
                        }

                        // Selectable models chips
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            provider.models.forEach { modelId ->
                                val selected = isActiveProvider && state.settings.activeModelId == modelId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) colors.accentBlueSurface else colors.surfaceElevated)
                                        .clickable {
                                            viewModel.selectModel(provider.id, modelId)
                                            viewModel.showToast("Выбрана модель $modelId")
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = modelId,
                                        color = if (selected) colors.accentBlueBright else colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = colors.accentBlueBright,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingProvider = ProviderConfig(
                    name = "Новый провайдер",
                    type = ProviderType.OPENAI_COMPAT,
                    baseUrl = "https://api.openai.com/v1",
                    apiKeys = emptyList(),
                    models = listOf("gpt-4o-mini"),
                )
            },
            containerColor = colors.accentBlue,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Добавить провайдера")
        }
    }

    editingProvider?.let { initial ->
        ProviderEditorDialog(
            initial = initial,
            onSave = { updated ->
                viewModel.upsertProvider(updated)
                editingProvider = null
            },
            onDismiss = { editingProvider = null },
        )
    }
}

@Composable
private fun ProviderEditorDialog(
    initial: ProviderConfig,
    onSave: (ProviderConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GeminiTheme.colors
    var name by remember { mutableStateOf(initial.name) }
    var type by remember { mutableStateOf(initial.type) }
    var baseUrl by remember { mutableStateOf(initial.baseUrl) }
    var keysText by remember { mutableStateOf(initial.apiKeys.joinToString("\n")) }
    var modelsText by remember { mutableStateOf(initial.models.joinToString("\n")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        title = { Text("Провайдер API", color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Type toggle
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ProviderType.GEMINI_NATIVE to "Gemini /v1beta",
                        ProviderType.OPENAI_COMPAT to "OpenAI /v1",
                    ).forEach { (t, label) ->
                        val active = type == t
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) colors.accentBlue else colors.surfaceBubble)
                                .clickable {
                                    type = t
                                    if (t == ProviderType.GEMINI_NATIVE && baseUrl.contains("openai")) {
                                        baseUrl = "https://generativelanguage.googleapis.com"
                                    } else if (t == ProviderType.OPENAI_COMPAT && baseUrl.contains("googleapis")) {
                                        baseUrl = "https://api.openai.com/v1"
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(label, color = Color.White, fontSize = 12.5.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = keysText,
                    onValueChange = { keysText = it },
                    label = { Text("API-ключи (по одному на строку)") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = modelsText,
                    onValueChange = { modelsText = it },
                    label = { Text("Модели (по одной на строку)") },
                    minLines = 2,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsedKeys = keysText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val parsedModels = modelsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                onSave(
                    initial.copy(
                        name = name.trim().ifBlank { "Провайдер" },
                        type = type,
                        baseUrl = baseUrl.trim(),
                        apiKeys = parsedKeys,
                        models = parsedModels.ifEmpty { listOf("gemini-2.5-flash") },
                    ),
                )
            }) {
                Text("Сохранить", color = colors.accentBlueBright)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = colors.textSecondary)
            }
        },
    )
}
