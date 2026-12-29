package com.opengemini.app.ui.components

import android.content.Context
import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.opengemini.app.data.ActiveTool
import com.opengemini.app.data.ProviderConfig
import com.opengemini.app.data.ReasoningLevel
import com.opengemini.app.ui.prettyModelLabel
import com.opengemini.app.ui.theme.GeminiTheme
import java.io.File

/**
 * Gemini 2026 Model & Reasoning Dropdown (screenshots 03 & 04).
 */
@Composable
fun ModelSelectorDropdownCard(
    providers: List<ProviderConfig>,
    activeProviderId: String,
    activeModelId: String,
    reasoningLevel: ReasoningLevel,
    onSelectModel: (providerId: String, modelId: String) -> Unit,
    onSelectReasoning: (ReasoningLevel) -> Unit,
    onOpenApiKeys: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GeminiTheme.colors
    var reasoningExpanded by remember { mutableStateOf(false) }

    val modelItems = remember(providers) {
        providers.flatMap { p ->
            p.models.map { m -> Triple(p, m, p.displayNameFor(m)) }
        }
    }

    Column(
        modifier = modifier
            .width(290.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceElevated)
            .border(0.5.dp, colors.border, RoundedCornerShape(24.dp))
            .padding(vertical = 8.dp),
    ) {
        // Always show "Авто" matching attached screenshots 1 & 2
        val autoSelected = activeModelId.isBlank()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onDismiss() }
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.CenterStart) {
                if (autoSelected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Авто",
                    color = colors.textPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Normal,
                )
                Text(
                    text = "Адаптируется к вашим потребностям",
                    color = colors.textSecondary,
                    fontSize = 12.5.sp,
                )
            }
        }

        if (modelItems.isNotEmpty()) {
            modelItems.forEach { (provider, modelId, label) ->
                val selected = provider.id == activeProviderId && modelId == activeModelId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectModel(provider.id, modelId)
                            onDismiss()
                        }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.CenterStart) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            color = colors.textPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Normal,
                        )
                        Text(
                            text = provider.name,
                            color = colors.textSecondary,
                            fontSize = 12.5.sp,
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Добавьте кастомные модели в Настройках",
                color = colors.textTertiary,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 46.dp, end = 18.dp, top = 2.dp, bottom = 6.dp),
            )
        }

        HorizontalDivider(
            color = colors.divider,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
        )

        // Expandable "Уровень рассуждений" (screenshots 03 & 04)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { reasoningExpanded = !reasoningExpanded }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Уровень рассуждений",
                    color = colors.textPrimary,
                    fontSize = 15.5.sp,
                )
                Text(
                    text = reasoningLevel.label,
                    color = colors.textSecondary,
                    fontSize = 12.5.sp,
                )
            }
            Icon(
                imageVector = if (reasoningExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.textSecondary,
            )
        }

        AnimatedVisibility(visible = reasoningExpanded) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                ReasoningLevel.entries.forEach { level ->
                    val selected = level == reasoningLevel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectReasoning(level)
                                onDismiss()
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.CenterStart) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Column {
                            Text(level.label, color = colors.textPrimary, fontSize = 15.sp)
                            Text(level.subtitle, color = colors.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Gemini 2026 '+' Attachment & Tools Bottom Sheet (vid4_021230.mp4).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentToolsSheet(
    activeTool: ActiveTool,
    personalAiEnabled: Boolean,
    onPickPhoto: () -> Unit,
    onOpenCamera: () -> Unit,
    onPickFile: () -> Unit,
    onSelectTool: (ActiveTool) -> Unit,
    onTogglePersonalAi: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GeminiTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceElevated,
        scrimColor = colors.drawerScrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 26.dp),
        ) {
            // Horizontal quick action squircles (exact 5 items from screenshots 3 & 4)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickSquircleAction(
                    icon = Icons.Outlined.PhotoLibrary,
                    label = "Фото",
                    onClick = {
                        onDismiss()
                        onPickPhoto()
                    },
                )
                QuickSquircleAction(
                    icon = Icons.Outlined.CameraAlt,
                    label = "Открыть\nкамеру",
                    onClick = {
                        onDismiss()
                        onOpenCamera()
                    },
                )
                QuickSquircleAction(
                    icon = Icons.Outlined.AttachFile,
                    label = "Файлы",
                    onClick = {
                        onDismiss()
                        onPickFile()
                    },
                )
                QuickSquircleAction(
                    icon = Icons.Outlined.Workspaces,
                    label = "Диск",
                    onClick = {
                        onDismiss()
                        onPickFile()
                    },
                )
                QuickSquircleAction(
                    icon = Icons.Outlined.NoteAlt,
                    label = "Блокноты",
                    onClick = {
                        onSelectTool(ActiveTool.CANVAS)
                        onDismiss()
                    },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            ToolListRow(
                icon = Icons.Outlined.Image,
                title = "Создавайте изображения",
                subtitle = "Генерируйте и редактируйте изображения",
                selected = activeTool == ActiveTool.IMAGE,
                onClick = { onSelectTool(ActiveTool.IMAGE); onDismiss() },
            )
            ToolListRow(
                icon = Icons.Outlined.VideoLibrary,
                title = "Создание видео",
                subtitle = "Воплощайте идеи в жизнь",
                selected = activeTool == ActiveTool.VIDEO,
                onClick = { onSelectTool(ActiveTool.VIDEO); onDismiss() },
            )
            ToolListRow(
                icon = Icons.Outlined.MusicNote,
                title = "Создание музыки",
                subtitle = "Создавайте музыку",
                selected = activeTool == ActiveTool.MUSIC,
                onClick = { onSelectTool(ActiveTool.MUSIC); onDismiss() },
            )
            ToolListRow(
                icon = Icons.Outlined.Workspaces,
                title = "Canvas",
                subtitle = "Пишите код или текст и создавайте презентации",
                selected = activeTool == ActiveTool.CANVAS,
                onClick = { onSelectTool(ActiveTool.CANVAS); onDismiss() },
            )
            ToolListRow(
                icon = Icons.Outlined.MenuBook,
                title = "Deep Research",
                subtitle = "Получайте подробные отчёты",
                selected = activeTool == ActiveTool.DEEP_RESEARCH,
                onClick = { onSelectTool(ActiveTool.DEEP_RESEARCH); onDismiss() },
            )
            ToolListRow(
                icon = Icons.Outlined.School,
                title = "Обучение",
                subtitle = "Получайте пошаговые инструкции",
                selected = activeTool == ActiveTool.STUDY,
                onClick = { onSelectTool(ActiveTool.STUDY); onDismiss() },
            )

            // Персональный ИИ [Labs] toggle row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onTogglePersonalAi(!personalAiEnabled) }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Персональный ИИ",
                            color = colors.textPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.surfaceBubble)
                                .border(0.5.dp, colors.border, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            Text("Labs", color = colors.textSecondary, fontSize = 11.sp)
                        }
                    }
                    Text(
                        text = "Персонализировать чат, если это полезно",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                    )
                }
                Switch(
                    checked = personalAiEnabled,
                    onCheckedChange = onTogglePersonalAi,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accentBlueBright,
                    ),
                )
            }
        }
    }
}

@Composable
private fun QuickSquircleAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = GeminiTheme.colors
    Column(
        modifier = Modifier
            .width(102.dp)
            .height(96.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(colors.surfaceInput)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = colors.textPrimary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            color = colors.textPrimary,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun ToolListRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = GeminiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) colors.accentBlueSurface.copy(alpha = 0.45f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) colors.accentBlueBright else colors.textPrimary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 13.sp,
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = colors.accentBlueBright,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Inline rounded CameraX bottom sheet matching vid4_021230.mp4 (00:20-00:27).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InlineCameraSheet(
    onImageCaptured: (Uri) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Black,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color.Black),
        ) {
            AndroidView(
                factory = { ctx -> PreviewView(ctx) },
                update = { previewView ->
                    bindCameraPreview(
                        context = context,
                        lifecycleOwner = lifecycleOwner,
                        previewView = previewView,
                        imageCapture = imageCapture,
                        front = useFrontCamera,
                        flash = flashEnabled,
                    )
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Right floating circular controls (Flash, Switch, More)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircleOverlayButton(
                    icon = if (flashEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                    onClick = { flashEnabled = !flashEnabled },
                )
                CircleOverlayButton(
                    icon = Icons.Outlined.Cameraswitch,
                    onClick = { useFrontCamera = !useFrontCamera },
                )
            }

            // Bottom shutter row
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleOverlayButton(
                    icon = Icons.Outlined.ChevronLeft,
                    onClick = onDismiss,
                )
                // Shutter circle
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .border(3.dp, Color.White, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.88f))
                        .clickable {
                            val file = File(context.cacheDir, "cam_${System.currentTimeMillis()}.jpg")
                            val options = ImageCapture.OutputFileOptions.Builder(file).build()
                            imageCapture.takePicture(
                                options,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        onImageCaptured(Uri.fromFile(file))
                                        onDismiss()
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        onDismiss()
                                    }
                                },
                            )
                        },
                )
                CircleOverlayButton(
                    icon = Icons.Outlined.MoreHoriz,
                    onClick = onDismiss,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun CircleOverlayButton(
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(0x991C1D20))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

private fun bindCameraPreview(
    context: Context,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    previewView: PreviewView,
    imageCapture: ImageCapture,
    front: Boolean,
    flash: Boolean,
) {
    val providerFuture = ProcessCameraProvider.getInstance(context)
    providerFuture.addListener({
        runCatching {
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            imageCapture.flashMode = if (flash) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
            val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
        }
    }, ContextCompat.getMainExecutor(context))
}
