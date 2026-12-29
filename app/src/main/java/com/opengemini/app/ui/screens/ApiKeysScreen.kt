package com.opengemini.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opengemini.app.data.ModelDiscoveryClient
import com.opengemini.app.data.ProviderConfig
import com.opengemini.app.data.ProviderType
import com.opengemini.app.data.providerPresets
import com.opengemini.app.ui.ChatUiState
import com.opengemini.app.ui.ChatViewModel
import com.opengemini.app.ui.theme.GeminiTheme
import kotlinx.coroutines.launch

@Composable
fun ApiKeysScreen(
    state: ChatUiState,
    viewModel: ChatViewModel,
    onBack: () -> Unit,
) {
    val colors = GeminiTheme.colors
    var editingProvider by remember { mutableStateOf<ProviderConfig?>(null) }
    var renameTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) } // providerId, modelId, currentAlias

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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Quick-add preset chips (Google Gemini, OpenAI, OpenRouter, DeepSeek, Groq, Custom)
                item {
                    Text(
                        text = "Быстрое добавление провайдера",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        providerPresets().forEach { preset ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surfaceBubble)
                                    .border(0.5.dp, colors.border, RoundedCornerShape(18.dp))
                                    .clickable {
                                        editingProvider = ProviderConfig(
                                            name = if (preset.name == "Custom") "" else preset.name,
                                            type = preset.type,
                                            baseUrl = preset.baseUrl,
                                            apiKeys = emptyList(),
                                            models = emptyList(),
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Outlined.Add, null, tint = colors.accentBlueBright, modifier = Modifier.size(16.dp))
                                Text(preset.name, color = colors.textPrimary, fontSize = 13.5.sp)
                            }
                        }
                    }
                }

                if (state.settings.providers.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.surfaceBubble)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.Key, null, tint = colors.textSecondary, modifier = Modifier.size(30.dp))
                            Text("Пока нет провайдеров", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            Text(
                                "Выберите пресет сверху или нажмите +, вставьте API-ключ и запустите автопоиск моделей.",
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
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
                                    text = "${if (provider.type == ProviderType.GEMINI_NATIVE) "Gemini /v1beta" else "OpenAI /v1"} • Ключей: $keyCount • Моделей: ${provider.models.size}",
                                    color = colors.textSecondary,
                                    fontSize = 12.5.sp,
                                )
                            }
                            IconButton(onClick = { editingProvider = provider }) {
                                Icon(Icons.Outlined.Edit, "Настроить / поиск моделей", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { viewModel.deleteProvider(provider.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, "Удалить", tint = colors.danger, modifier = Modifier.size(20.dp))
                            }
                        }

                        if (provider.models.isEmpty()) {
                            Text(
                                text = "Нажмите ✎ чтобы найти и добавить модели через +",
                                color = colors.textTertiary,
                                fontSize = 12.5.sp,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                provider.models.forEach { modelId ->
                                    val selected = isActiveProvider && state.settings.activeModelId == modelId
                                    val label = provider.displayNameFor(modelId)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) colors.accentBlueSurface else colors.surfaceElevated)
                                            .clickable {
                                                viewModel.selectModel(provider.id, modelId)
                                                viewModel.showToast("Выбрана: $label")
                                            }
                                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = label,
                                                color = if (selected) colors.accentBlueBright else colors.textPrimary,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (label != modelId) {
                                                Text(
                                                    text = modelId,
                                                    color = colors.textTertiary,
                                                    fontSize = 11.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        if (selected) {
                                            Icon(Icons.Outlined.Check, null, tint = colors.accentBlueBright, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { renameTarget = Triple(provider.id, modelId, provider.modelAliases[modelId].orEmpty()) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(Icons.Outlined.Edit, "Переименовать", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.upsertProvider(provider.copy(models = provider.models.filterNot { it == modelId }))
                                            },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(Icons.Outlined.Close, "Убрать", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                                        }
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
                    name = "",
                    type = ProviderType.OPENAI_COMPAT,
                    baseUrl = "",
                    apiKeys = emptyList(),
                    models = emptyList(),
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

    renameTarget?.let { (providerId, modelId, currentAlias) ->
        var draft by remember(modelId) { mutableStateOf(currentAlias) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = colors.surfaceElevated,
            title = { Text("Название модели", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ID: $modelId", color = colors.textSecondary, fontSize = 12.5.sp)
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text("Отображаемое имя (для себя)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameModelAlias(providerId, modelId, draft)
                    renameTarget = null
                }) { Text("Сохранить", color = colors.accentBlueBright) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Отмена", color = colors.textSecondary) }
            },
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
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initial.name) }
    var type by remember { mutableStateOf(initial.type) }
    var baseUrl by remember { mutableStateOf(initial.baseUrl) }
    var keysText by remember { mutableStateOf(initial.apiKeys.joinToString("\n")) }
    var selectedModels by remember { mutableStateOf(initial.models.toSet()) }
    var manualModel by remember { mutableStateOf("") }

    var discoveredModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var isDiscovering by remember { mutableStateOf(false) }
    var discoverError by remember { mutableStateOf<String?>(null) }
    var discoverFilter by remember { mutableStateOf("") }

    val filteredDiscovered = remember(discoveredModels, discoverFilter) {
        if (discoverFilter.isBlank()) discoveredModels
        else discoveredModels.filter { it.contains(discoverFilter, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        title = { Text("Провайдер API", color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                                .clickable { type = t }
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
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Auto-discovery button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.accentBlue)
                        .clickable(enabled = !isDiscovering) {
                            val firstKey = keysText.lines().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
                            isDiscovering = true
                            discoverError = null
                            scope.launch {
                                val res = ModelDiscoveryClient.fetchModels(type, baseUrl, firstKey)
                                res.onSuccess { list ->
                                    discoveredModels = list
                                    if (list.isEmpty()) discoverError = "Модели не найдены"
                                }.onFailure { e ->
                                    discoverError = e.message ?: "Ошибка автопоиска"
                                }
                                isDiscovering = false
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (isDiscovering) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Поиск моделей...", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    } else {
                        Icon(Icons.Outlined.Search, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Найти модели автоматически", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    }
                }

                discoverError?.let {
                    Text(it, color = colors.danger, fontSize = 12.5.sp)
                }

                // Discovered models list with + add button
                if (discoveredModels.isNotEmpty()) {
                    OutlinedTextField(
                        value = discoverFilter,
                        onValueChange = { discoverFilter = it },
                        label = { Text("Фильтр (${filteredDiscovered.size})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceBubble)
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        filteredDiscovered.take(40).forEach { modelId ->
                            val added = modelId in selectedModels
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (added) colors.accentBlueSurface else Color.Transparent)
                                    .clickable {
                                        selectedModels = if (added) selectedModels - modelId else selectedModels + modelId
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = modelId,
                                    color = if (added) colors.accentBlueBright else colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (added) Icons.Outlined.Check else Icons.Outlined.Add,
                                    contentDescription = if (added) "Добавлено" else "Добавить",
                                    tint = if (added) colors.accentBlueBright else colors.textPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Manual add row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = manualModel,
                        onValueChange = { manualModel = it },
                        label = { Text("Или ID модели вручную") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        val m = manualModel.trim()
                        if (m.isNotEmpty()) {
                            selectedModels = selectedModels + m
                            manualModel = ""
                        }
                    }) {
                        Icon(Icons.Outlined.Add, "Добавить", tint = colors.accentBlueBright)
                    }
                }

                if (selectedModels.isNotEmpty()) {
                    Text(
                        text = "В каталоге: ${selectedModels.size}",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsedKeys = keysText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                onSave(
                    initial.copy(
                        name = name.trim().ifBlank { "Провайдер" },
                        type = type,
                        baseUrl = baseUrl.trim(),
                        apiKeys = parsedKeys,
                        models = selectedModels.toList(),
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
