package com.opengemini.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.opengemini.app.data.VoiceEngineType
import com.opengemini.app.ui.ChatUiState
import com.opengemini.app.ui.ChatViewModel
import com.opengemini.app.ui.theme.GeminiTheme

@Composable
fun VoiceSettingsScreen(
    state: ChatUiState,
    viewModel: ChatViewModel,
    onBack: () -> Unit,
) {
    val colors = GeminiTheme.colors
    val ttsCfg = state.settings.ttsApi
    val sttCfg = state.settings.sttApi

    var ttsBaseUrl by remember(ttsCfg.baseUrl) { mutableStateOf(ttsCfg.baseUrl) }
    var ttsKey by remember(ttsCfg.apiKey) { mutableStateOf(ttsCfg.apiKey) }
    var ttsModel by remember(ttsCfg.model) { mutableStateOf(ttsCfg.model) }
    var ttsVoice by remember(ttsCfg.voice) { mutableStateOf(ttsCfg.voice) }
    var ttsRate by remember(state.settings.ttsRate) { mutableFloatStateOf(state.settings.ttsRate) }
    var ttsPitch by remember(state.settings.ttsPitch) { mutableFloatStateOf(state.settings.ttsPitch) }

    var sttBaseUrl by remember(sttCfg.baseUrl) { mutableStateOf(sttCfg.baseUrl) }
    var sttKey by remember(sttCfg.apiKey) { mutableStateOf(sttCfg.apiKey) }
    var sttModel by remember(sttCfg.model) { mutableStateOf(sttCfg.model) }
    var sttLang by remember(sttCfg.language) { mutableStateOf(sttCfg.language) }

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
            Text(
                text = "Голос и речь (STT / TTS)",
                color = colors.textPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // TTS Card
            Text(
                text = "Синтезатор речи (TTS)",
                color = colors.textSecondary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 8.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.surfaceBubble)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                EngineToggleRow(
                    selected = ttsCfg.engine,
                    onSelect = { engine ->
                        viewModel.updateSettings { it.copy(ttsApi = it.ttsApi.copy(engine = engine)) }
                    },
                )

                Text("Скорость: ${"%.1f".format(ttsRate)}x", color = colors.textPrimary, fontSize = 14.sp)
                Slider(
                    value = ttsRate,
                    onValueChange = { ttsRate = it },
                    onValueChangeFinished = {
                        viewModel.updateSettings { it.copy(ttsRate = ttsRate, ttsApi = it.ttsApi.copy(rate = ttsRate)) }
                    },
                    valueRange = 0.7f..1.6f,
                )

                Text("Тон: ${"%.1f".format(ttsPitch)}", color = colors.textPrimary, fontSize = 14.sp)
                Slider(
                    value = ttsPitch,
                    onValueChange = { ttsPitch = it },
                    onValueChangeFinished = {
                        viewModel.updateSettings { it.copy(ttsPitch = ttsPitch, ttsApi = it.ttsApi.copy(pitch = ttsPitch)) }
                    },
                    valueRange = 0.7f..1.4f,
                )

                AnimatedVisibility(visible = ttsCfg.engine == VoiceEngineType.API) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = ttsBaseUrl,
                            onValueChange = {
                                ttsBaseUrl = it
                                viewModel.updateSettings { s -> s.copy(ttsApi = s.ttsApi.copy(baseUrl = it.trim())) }
                            },
                            label = { Text("TTS Base URL (напр. https://api.openai.com/v1)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = ttsKey,
                            onValueChange = {
                                ttsKey = it
                                viewModel.updateSettings { s -> s.copy(ttsApi = s.ttsApi.copy(apiKey = it.trim())) }
                            },
                            label = { Text("TTS API-ключ") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = ttsModel,
                            onValueChange = {
                                ttsModel = it
                                viewModel.updateSettings { s -> s.copy(ttsApi = s.ttsApi.copy(model = it.trim())) }
                            },
                            label = { Text("Модель TTS") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = ttsVoice,
                            onValueChange = {
                                ttsVoice = it
                                viewModel.updateSettings { s -> s.copy(ttsApi = s.ttsApi.copy(voice = it.trim())) }
                            },
                            label = { Text("Голос (напр. alloy, vega, nova)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // STT Card
            Text(
                text = "Распознавание речи (STT)",
                color = colors.textSecondary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 8.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.surfaceBubble)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                EngineToggleRow(
                    selected = sttCfg.engine,
                    onSelect = { engine ->
                        viewModel.updateSettings { it.copy(sttApi = it.sttApi.copy(engine = engine)) }
                    },
                )

                OutlinedTextField(
                    value = sttLang,
                    onValueChange = {
                        sttLang = it
                        viewModel.updateSettings { s -> s.copy(sttApi = s.sttApi.copy(language = it.trim())) }
                    },
                    label = { Text("Язык (ru / en / auto)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                AnimatedVisibility(visible = sttCfg.engine == VoiceEngineType.API) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = sttBaseUrl,
                            onValueChange = {
                                sttBaseUrl = it
                                viewModel.updateSettings { s -> s.copy(sttApi = s.sttApi.copy(baseUrl = it.trim())) }
                            },
                            label = { Text("STT Base URL (напр. https://api.openai.com/v1)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = sttKey,
                            onValueChange = {
                                sttKey = it
                                viewModel.updateSettings { s -> s.copy(sttApi = s.sttApi.copy(apiKey = it.trim())) }
                            },
                            label = { Text("STT API-ключ") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = sttModel,
                            onValueChange = {
                                sttModel = it
                                viewModel.updateSettings { s -> s.copy(sttApi = s.sttApi.copy(model = it.trim())) }
                            },
                            label = { Text("Модель STT (напр. whisper-1)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun EngineToggleRow(
    selected: VoiceEngineType,
    onSelect: (VoiceEngineType) -> Unit,
) {
    val colors = GeminiTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VoiceEngineType.entries.forEach { engine ->
            val active = engine == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) colors.accentBlue else colors.surfaceElevated)
                    .clickable { onSelect(engine) }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Text(
                    text = engine.label,
                    color = if (active) Color.White else colors.textSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                )
            }
        }
    }
}
