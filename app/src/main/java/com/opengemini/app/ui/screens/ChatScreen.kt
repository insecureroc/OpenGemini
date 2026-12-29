package com.opengemini.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.opengemini.app.data.ActiveTool
import com.opengemini.app.data.ChatAttachment
import com.opengemini.app.data.ChatMessage
import com.opengemini.app.data.ChatMode
import com.opengemini.app.data.TtsState
import com.opengemini.app.ui.ChatUiState
import com.opengemini.app.ui.ChatViewModel
import com.opengemini.app.ui.components.AmbientBottomGlow
import com.opengemini.app.ui.components.AttachmentToolsSheet
import com.opengemini.app.ui.components.DashedNewChatIcon
import com.opengemini.app.ui.components.GeminiLiveIcon
import com.opengemini.app.ui.components.GeminiSparkle
import com.opengemini.app.ui.components.InlineCameraSheet
import com.opengemini.app.ui.components.MarkdownText
import com.opengemini.app.ui.components.ModelSelectorDropdownCard
import com.opengemini.app.ui.components.ThinkingDotsIcon
import com.opengemini.app.ui.components.TwoLineMenuIcon
import com.opengemini.app.ui.components.VoiceWaveformBars
import com.opengemini.app.ui.theme.GeminiTheme

@Composable
fun ChatScreen(
    state: ChatUiState,
    viewModel: ChatViewModel,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenApiKeys: () -> Unit,
) {
    val colors = GeminiTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var showModelMenu by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showCameraSheet by remember { mutableStateOf(false) }
    var showChatOverflow by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }

    val messages = state.displayedMessages
    val isEmptyChat = messages.isEmpty()

    // Photo & file pickers
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            viewModel.addAttachment(
                ChatAttachment(uriString = it.toString(), mimeType = "image/*", displayName = "Фото"),
            )
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            viewModel.addAttachment(
                ChatAttachment(uriString = it.toString(), mimeType = "*/*", displayName = it.lastPathSegment ?: "Файл"),
            )
        }
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.startVoiceInput() else viewModel.showToast("Нужен доступ к микрофону")
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) showCameraSheet = true else viewModel.showToast("Нужен доступ к камере")
    }

    // Auto-scroll to bottom on new messages/streaming
    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // Ambient deep blue bottom glow (prominent on empty chat, subtle in active chat)
        AmbientBottomGlow(
            intensity = if (isEmptyChat) 1f else 0.42f,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top bar matching screenshots 02, 09, 10
            ChatTopBar(
                modelLabel = state.settings.activeModelLabel,
                reasoningLabel = state.reasoningLevel.label,
                isEmptyChat = isEmptyChat,
                isTemporaryChat = state.isTemporaryChat,
                hasApiKey = state.hasAnyApiKey,
                onOpenDrawer = onOpenDrawer,
                onClickModel = { showModelMenu = !showModelMenu },
                onNewChat = { viewModel.startNewChat(temporary = !state.isTemporaryChat && isEmptyChat) },
                onOpenOverflow = { showChatOverflow = true },
                onOpenApiKeys = onOpenApiKeys,
            )

            // Main content area
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (isEmptyChat) {
                    // Empty state (screenshots 02 & 09)
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 32.dp)
                            .padding(bottom = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        GeminiSparkle(size = 38.dp, animated = true)
                        Spacer(modifier = Modifier.height(18.dp))
                        AnimatedContent(
                            targetState = state.chatMode,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "emptyGreeting",
                        ) { mode ->
                            Text(
                                text = when {
                                    state.isTemporaryChat -> "Временный чат"
                                    mode == ChatMode.CHAT -> "Чем я могу помочь?"
                                    else -> "Я помогу вам с\nлюбой задачей"
                                },
                                color = colors.textPrimary,
                                fontSize = 27.sp,
                                lineHeight = 34.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Normal,
                            )
                        }
                        if (!state.hasAnyApiKey) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.surfaceBubble)
                                    .border(0.5.dp, colors.border, RoundedCornerShape(20.dp))
                                    .clickable { onOpenApiKeys() }
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = colors.accentBlueBright,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Добавить API-ключ",
                                    color = colors.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                } else {
                    // Active conversation list
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isLastAssistant = msg.role == "assistant" && msg.id == messages.lastOrNull()?.id
                            if (msg.role == "user") {
                                UserMessageBubble(msg)
                            } else {
                                AssistantMessageBlock(
                                    message = msg,
                                    isStreaming = state.isGenerating && isLastAssistant,
                                    thinkingHeadline = if (isLastAssistant) state.thinkingHeadline else "",
                                    isSpeaking = state.speakingMessageId == msg.id && state.ttsState == TtsState.PLAYING,
                                    onLike = { viewModel.setMessageFeedback(msg.id, 1) },
                                    onDislike = { viewModel.setMessageFeedback(msg.id, -1) },
                                    onRegenerate = { viewModel.regenerateLastAssistant() },
                                    onShare = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, msg.content)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Поделиться ответом"))
                                    },
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(msg.content))
                                        viewModel.showToast("Скопировано")
                                    },
                                    onSpeak = {
                                        if (state.speakingMessageId == msg.id && state.ttsState != TtsState.HIDDEN) {
                                            viewModel.tts.stop()
                                        } else {
                                            viewModel.tts.speak(msg.id, msg.content)
                                        }
                                    },
                                    onFollowUp = { q -> viewModel.sendMessage(overridePrompt = q) },
                                )
                            }
                        }

                        if (!state.isGenerating) {
                            item {
                                Text(
                                    text = "Gemini – это ИИ. Он может ошибаться.",
                                    color = colors.textTertiary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }

                // Floating TTS Pause/Play blue circle button right under top bar (screenshot 10 & vid3)
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.ttsState != TtsState.HIDDEN,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF283C91))
                            .clickable { viewModel.tts.togglePauseResume() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (state.ttsState == TtsState.PLAYING) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = "Пауза / Продолжить озвучку",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Model & Reasoning dropdown overlay (screenshots 03 & 04)
                if (showModelMenu) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                            ) { showModelMenu = false },
                    )
                    ModelSelectorDropdownCard(
                        providers = state.settings.providers,
                        activeProviderId = state.settings.activeProviderId,
                        activeModelId = state.settings.activeModelId,
                        reasoningLevel = state.reasoningLevel,
                        onSelectModel = { pid, mid -> viewModel.selectModel(pid, mid) },
                        onSelectReasoning = { level -> viewModel.setReasoningLevel(level) },
                        onOpenApiKeys = onOpenApiKeys,
                        onDismiss = { showModelMenu = false },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 52.dp, top = 2.dp),
                    )
                }

                // Chat overflow menu (screenshot 11)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 12.dp),
                ) {
                    DropdownMenu(
                        expanded = showChatOverflow,
                        onDismissRequest = { showChatOverflow = false },
                        containerColor = colors.surfaceElevated,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Поделиться чатом", color = colors.textPrimary) },
                            leadingIcon = { Icon(Icons.Outlined.Share, null, tint = colors.textPrimary) },
                            onClick = {
                                showChatOverflow = false
                                val dump = messages.joinToString("\n\n") { "${if (it.role == "user") "Вы" else "Gemini"}: ${it.content}" }
                                if (dump.isNotBlank()) {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, dump)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Поделиться чатом"))
                                }
                            },
                        )
                        state.activeConversationId?.let { convId ->
                            DropdownMenuItem(
                                text = { Text("Закрепить", color = colors.textPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.PushPin, null, tint = colors.textPrimary) },
                                onClick = {
                                    showChatOverflow = false
                                    viewModel.togglePin(convId)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Переименовать", color = colors.textPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.Edit, null, tint = colors.textPrimary) },
                                onClick = {
                                    showChatOverflow = false
                                    renameText = state.activeConversation?.title.orEmpty()
                                    showRenameDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить", color = colors.danger) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = colors.danger) },
                                onClick = {
                                    showChatOverflow = false
                                    viewModel.deleteConversation(convId)
                                },
                            )
                        }
                    }
                }
            }

            // Bottom "Чат / Задача" pill toggle (only on empty screen like screenshots 02 & 09)
            AnimatedVisibility(visible = isEmptyChat) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChatMode.entries.forEach { mode ->
                        val active = state.chatMode == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (active) colors.chipActiveBg else Color.Transparent)
                                .clickable { viewModel.setChatMode(mode) }
                                .padding(horizontal = 16.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = mode.label,
                                color = if (active) colors.textPrimary else colors.textSecondary,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                            )
                        }
                        if (mode == ChatMode.CHAT) Spacer(modifier = Modifier.width(6.dp))
                    }
                }
            }

            // Pending attachments / active tool chip
            if (state.pendingAttachments.isNotEmpty() || state.activeTool != ActiveTool.NONE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.activeTool != ActiveTool.NONE) {
                        SmallRemovableChip(
                            label = state.activeTool.label,
                            onRemove = { viewModel.setActiveTool(ActiveTool.NONE) },
                        )
                    }
                    state.pendingAttachments.forEach { att ->
                        SmallRemovableChip(
                            label = att.displayName,
                            onRemove = { viewModel.removeAttachment(att.id) },
                        )
                    }
                }
            }

            // Signature Gemini Input Pill (supports idle, multiline expand, voice waveform, generating stop)
            GeminiInputBar(
                text = state.inputText,
                placeholder = when {
                    state.isGenerating -> "Спросить Gemini"
                    state.chatMode == ChatMode.TASK -> "Опишите з..."
                    else -> "Спросить ..."
                },
                isGenerating = state.isGenerating,
                isListening = state.isListening,
                voiceAmplitudes = state.voiceAmplitudes,
                onTextChange = viewModel::updateInput,
                onOpenTools = { showToolsSheet = true },
                onMicClick = {
                    val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                        if (state.isListening) viewModel.stopVoiceInput() else viewModel.startVoiceInput()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopListening = { viewModel.stopVoiceInput() },
                onSend = { viewModel.sendMessage() },
                onStopGenerating = { viewModel.stopGeneration() },
                onLiveClick = {
                    val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) viewModel.startVoiceInput() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
            )
        }
    }

    if (showToolsSheet) {
        AttachmentToolsSheet(
            activeTool = state.activeTool,
            personalAiEnabled = state.settings.personalAiEnabled,
            onPickPhoto = { photoPicker.launch("image/*") },
            onOpenCamera = {
                val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (hasCam) showCameraSheet = true else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onPickFile = { filePicker.launch("*/*") },
            onSelectTool = { viewModel.setActiveTool(it) },
            onTogglePersonalAi = { enabled -> viewModel.updateSettings { it.copy(personalAiEnabled = enabled) } },
            onDismiss = { showToolsSheet = false },
        )
    }

    if (showCameraSheet) {
        InlineCameraSheet(
            onImageCaptured = { uri ->
                viewModel.addAttachment(
                    ChatAttachment(uriString = uri.toString(), mimeType = "image/jpeg", displayName = "Снимок"),
                )
            },
            onDismiss = { showCameraSheet = false },
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Переименовать чат", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.activeConversationId?.let { viewModel.renameConversation(it, renameText) }
                    showRenameDialog = false
                }) {
                    Text("Сохранить", color = colors.accentBlueBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Отмена", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun ChatTopBar(
    modelLabel: String,
    reasoningLabel: String,
    isEmptyChat: Boolean,
    isTemporaryChat: Boolean,
    hasApiKey: Boolean,
    onOpenDrawer: () -> Unit,
    onClickModel: () -> Unit,
    onNewChat: () -> Unit,
    onOpenOverflow: () -> Unit,
    onOpenApiKeys: () -> Unit,
) {
    val colors = GeminiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onOpenDrawer) {
            TwoLineMenuIcon(color = colors.textPrimary)
        }

        // Model selector pill (matches "Helium Высокий v" in screenshots 02, 03, 10)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onClickModel)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = modelLabel,
                color = colors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = reasoningLabel,
                color = colors.textSecondary,
                fontSize = 16.sp,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        if (isEmptyChat) {
            IconButton(onClick = onNewChat) {
                DashedNewChatIcon(
                    color = if (isTemporaryChat) colors.accentBlueBright else colors.textPrimary,
                )
            }
            // Replaces Google Account avatar with quick API-keys button!
            IconButton(onClick = onOpenApiKeys) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (hasApiKey) colors.surfaceBubble else colors.accentBlue),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = "API-ключи",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        } else {
            IconButton(onClick = onNewChat) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Новый чат",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }
            IconButton(onClick = onOpenOverflow) {
                Icon(
                    imageVector = Icons.Outlined.MoreHoriz,
                    contentDescription = "Ещё",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun UserMessageBubble(msg: ChatMessage) {
    val colors = GeminiTheme.colors
    val isLong = msg.content.length > 140 || msg.content.count { it == '\n' } >= 3
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surfaceBubble)
                .clickable(enabled = isLong) { expanded = !expanded }
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = msg.content,
                    color = colors.textPrimary,
                    fontSize = 15.5.sp,
                    lineHeight = 22.sp,
                    maxLines = if (isLong && !expanded) 4 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isLong) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantMessageBlock(
    message: ChatMessage,
    isStreaming: Boolean,
    thinkingHeadline: String,
    isSpeaking: Boolean,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onRegenerate: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onFollowUp: (String) -> Unit,
) {
    val colors = GeminiTheme.colors
    var reasoningExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Streaming single-line thinking headline (matches vid3 01:15-01:46!)
        if (isStreaming && message.content.isBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
                ThinkingDotsIcon(color = colors.textPrimary)
                AnimatedContent(
                    targetState = thinkingHeadline.ifBlank { "Думаю..." },
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 3 }) togetherWith
                            (fadeOut() + slideOutVertically { -it / 3 })
                    },
                    label = "thinkingHeadline",
                    modifier = Modifier.weight(1f),
                ) { line ->
                    Text(
                        text = line,
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Collapsible "Ход мыслей" after answer starts / finishes
        if (message.reasoning.isNotBlank() && (!isStreaming || message.content.isNotBlank())) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { reasoningExpanded = !reasoningExpanded }
                    .padding(vertical = 2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (reasoningExpanded) "Скрыть мысли" else "Показать мысли",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Icon(
                        imageVector = if (reasoningExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                AnimatedVisibility(visible = reasoningExpanded) {
                    Text(
                        text = message.reasoning.trim(),
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceBubble.copy(alpha = 0.65f))
                            .padding(12.dp),
                    )
                }
            }
        }

        // Main response text
        if (message.content.isNotBlank()) {
            if (message.isError) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.danger.copy(alpha = 0.14f))
                        .border(0.5.dp, colors.danger.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                ) {
                    Text(message.content, color = colors.danger, fontSize = 14.5.sp, lineHeight = 20.sp)
                }
            } else {
                MarkdownText(markdown = message.content)
            }
        }

        // Action row (screenshot 10 & vid3 01:57)
        if (!isStreaming && message.content.isNotBlank() && !message.isError) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActionIconButton(Icons.Outlined.ThumbUp, "Нравится", message.feedback == 1, onLike)
                ActionIconButton(Icons.Outlined.ThumbDown, "Не нравится", message.feedback == -1, onDislike)
                ActionIconButton(Icons.Outlined.Refresh, "Повторить", false, onRegenerate)
                ActionIconButton(Icons.Outlined.Share, "Поделиться", false, onShare)
                ActionIconButton(Icons.Outlined.ContentCopy, "Копировать", false, onCopy)
                Spacer(modifier = Modifier.weight(1f))
                ActionIconButton(Icons.Outlined.VolumeUp, "Озвучить", isSpeaking, onSpeak)
            }
        }
    }
}

@Composable
private fun ActionIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = GeminiTheme.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(38.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (active) colors.accentBlueBright else colors.iconMuted,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun SmallRemovableChip(
    label: String,
    onRemove: () -> Unit,
) {
    val colors = GeminiTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceBubble)
            .border(0.5.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label, color = colors.textPrimary, fontSize = 12.5.sp, maxLines = 1)
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = "Убрать",
            tint = colors.textSecondary,
            modifier = Modifier.size(15.dp).clickable(onClick = onRemove),
        )
    }
}

/**
 * Authentic Gemini 2026 bottom input bar with smooth multiline expansion,
 * live dotted/bar voice waveform equalizer, stop square, and Live -> Send morph.
 */
@Composable
private fun GeminiInputBar(
    text: String,
    placeholder: String,
    isGenerating: Boolean,
    isListening: Boolean,
    voiceAmplitudes: List<Float>,
    onTextChange: (String) -> Unit,
    onOpenTools: () -> Unit,
    onMicClick: () -> Unit,
    onStopListening: () -> Unit,
    onSend: () -> Unit,
    onStopGenerating: () -> Unit,
    onLiveClick: () -> Unit,
) {
    val colors = GeminiTheme.colors
    val isMultiline = text.length > 26 || text.contains('\n')
    val cornerRadius by animateDpAsState(
        targetValue = if (isMultiline) 28.dp else 32.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "inputRadius",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.surfaceInput)
            .border(0.5.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(cornerRadius))
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        if (isListening) {
            // Voice recording mode (vid1 & vid2): + | waveform equalizer | stop square | send ↑
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onOpenTools, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Outlined.Add, "Инструменты", tint = colors.textPrimary, modifier = Modifier.size(24.dp))
                }
                VoiceWaveformBars(
                    amplitudes = voiceAmplitudes,
                    barColor = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onStopListening),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .border(1.7.dp, colors.textPrimary, RoundedCornerShape(4.dp)),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.accentBlue)
                        .clickable {
                            onStopListening()
                            if (text.isNotBlank()) onSend()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.ArrowUpward, "Отправить", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        } else if (isMultiline) {
            // Expanded multiline input (vid2 & vid3): text above, controls anchored bottom
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp, max = 148.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    BasicTextField(
                        value = text,
                        onValueChange = onTextChange,
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 16.sp, lineHeight = 22.sp),
                        cursorBrush = SolidColor(colors.accentBlueBright),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onOpenTools, modifier = Modifier.size(42.dp)) {
                        Icon(Icons.Outlined.Add, "Инструменты", tint = colors.textPrimary, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = onMicClick, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Outlined.Mic, "Голос", tint = colors.textPrimary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.accentBlue)
                            .clickable(onClick = if (isGenerating) onStopGenerating else onSend),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isGenerating) Icons.Outlined.Stop else Icons.Outlined.ArrowUpward,
                            contentDescription = "Отправить",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        } else {
            // Compact single-line pill (screenshots 02, 09, 10)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onOpenTools, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Outlined.Add, "Инструменты", tint = colors.textPrimary, modifier = Modifier.size(24.dp))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (text.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = colors.textSecondary,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = onTextChange,
                        singleLine = true,
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 17.sp),
                        cursorBrush = SolidColor(colors.accentBlueBright),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (isGenerating) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onStopGenerating),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .border(1.5.dp, colors.textPrimary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .border(1.6.dp, colors.textPrimary, RoundedCornerShape(3.dp)),
                            )
                        }
                    }
                } else {
                    IconButton(onClick = onMicClick, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Outlined.Mic, "Голос", tint = colors.textPrimary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    AnimatedContent(
                        targetState = text.isNotBlank(),
                        transitionSpec = { (fadeIn() + scaleIn()) togetherWith (fadeOut() + scaleOut()) },
                        label = "sendOrLive",
                    ) { hasText ->
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.accentBlue)
                                .clickable(onClick = if (hasText) onSend else onLiveClick),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (hasText) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowUpward,
                                    contentDescription = "Отправить",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                GeminiLiveIcon(color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
