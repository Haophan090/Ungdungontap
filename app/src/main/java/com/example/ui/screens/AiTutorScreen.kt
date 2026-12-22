package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AiModelOption
import com.example.model.ChatMessage
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.components.RichAiContent
import com.example.ui.components.SoftPillBadge
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.MediaAndVoiceUtils
import com.example.util.TapSoundManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiTutorScreen(
    viewModel: StudyViewModel,
    prefillPrompt: String = "",
    onConsumePrefill: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingAiText.collectAsStateWithLifecycle()
    val isReplying by viewModel.isAiReplying.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val selectedModelId by viewModel.selectedAiModelId.collectAsStateWithLifecycle()
    val currentModel = remember(selectedModelId) { AiModelOption.fromId(selectedModelId) }

    var inputText by remember { mutableStateOf("") }
    var isInputFocused by remember { mutableStateOf(false) }
    var showMediaToolsWhileTyping by remember { mutableStateOf(false) }
    var showModelSheet by remember { mutableStateOf(false) }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val listState = rememberLazyListState()

    val expandComposer = (isInputFocused || inputText.isNotBlank()) && !showMediaToolsWhileTyping

    LaunchedEffect(prefillPrompt) {
        if (prefillPrompt.isNotBlank()) {
            inputText = prefillPrompt
            onConsumePrefill()
        }
    }

    // Auto-scroll when messages arrive or keyboard pops up
    LaunchedEffect(messages.size, streamingText, isImeVisible) {
        if (messages.isNotEmpty() || streamingText != null) {
            val targetIndex = (messages.size + if (streamingText != null) 1 else 0).coerceAtLeast(0)
            runCatching { listState.animateScrollToItem(targetIndex) }
        }
    }

    // TTS for reading AI explanations aloud
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale("vi", "VN")
                ttsReady = true
            }
        }
        instance
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val loadImage: (Uri) -> Unit = { uri ->
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                MediaAndVoiceUtils.loadScaledBitmap(context, uri, 1024)
            }
            if (bmp != null) attachedBitmap = bmp
            else Toast.makeText(context, "Không thể đọc ảnh.", Toast.LENGTH_SHORT).show()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) loadImage(uri) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) loadImage(uri)
    }

    val launchCamera: () -> Unit = {
        val uri = MediaAndVoiceUtils.createCameraImageUri(context)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(context, "Cần quyền Camera để chụp bài tập.", Toast.LENGTH_SHORT).show()
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    val launchVoice: () -> Unit = {
        try {
            speechLauncher.launch(MediaAndVoiceUtils.buildSpeechIntent("Nói câu hỏi bạn cần giải đáp..."))
        } catch (_: Exception) {
            Toast.makeText(context, "Thiết bị chưa hỗ trợ nhận diện giọng nói.", Toast.LENGTH_SHORT).show()
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchVoice()
        else Toast.makeText(context, "Cần quyền Micro để đặt câu hỏi bằng giọng nói.", Toast.LENGTH_SHORT).show()
    }

    val suggestions = remember {
        listOf(
            "Giải thích đạo hàm dễ hiểu",
            "Mẹo làm nhanh trắc nghiệm Tiếng Anh",
            "Tóm tắt công thức Dao động điều hòa",
            "Phân biệt DNA và RNA lớp 12"
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .imePadding()
        ) {
            // Header with interactive AI Model Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ai_tutor_avatar_1797840780568),
                    contentDescription = "Ảnh đại diện Gia sư AI",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gia sư AI", style = MaterialTheme.typography.titleLarge)
                    AssistChip(
                        onClick = {
                            TapSoundManager.playCurrent()
                            showModelSheet = true
                        },
                        label = {
                            Text(
                                text = currentModel.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Chọn mô hình AI",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = null,
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("ai_model_selector_chip")
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            viewModel.clearChat()
                        },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = "Xóa cuộc trò chuyện",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Messages Stream
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty() && streamingText == null) {
                    item(key = "welcome_card") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    "Chào bạn! Đang trò chuyện với ${currentModel.displayName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Bấm vào nhãn mô hình phía trên để đổi giữa Hydrogen, Flash và Flash Lite. Bạn có thể gõ dài, nói bằng micro hoặc gửi ảnh bài tập.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    suggestions.forEach { suggestion ->
                                        AssistChip(
                                            onClick = {
                                                TapSoundManager.playCurrent()
                                                viewModel.sendTutorMessage(suggestion, null)
                                            },
                                            label = { Text(suggestion, maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(
                    items = messages,
                    key = { it.id.ifBlank { "${it.role}_${it.text.hashCode()}" } },
                    contentType = { "chat_bubble" }
                ) { msg ->
                    ChatBubble(
                        message = msg,
                        onSpeak = {
                            TapSoundManager.playCurrent()
                            if (ttsReady) {
                                tts.speak(msg.text, TextToSpeech.QUEUE_FLUSH, null, "tutor_tts")
                            }
                        }
                    )
                }

                val stream = streamingText
                if (stream != null) {
                    item(key = "streaming_bubble", contentType = "chat_bubble") {
                        ChatBubble(
                            message = ChatMessage(
                                role = "model",
                                text = stream.ifBlank { "Đang suy nghĩ (${currentModel.shortName})..." }
                            ),
                            isStreaming = stream.isBlank(),
                            onSpeak = {}
                        )
                    }
                }

                if (aiError != null) {
                    item(key = "ai_error") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                aiError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Attachment Preview
            val bmp = attachedBitmap
            if (bmp != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Ảnh đính kèm",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        IconButton(
                            onClick = { attachedBitmap = null },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                                Icon(Icons.Rounded.Close, contentDescription = "Gỡ ảnh", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Đã đính kèm ảnh câu hỏi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Expandable Composer Bar (expands full width & taller when typing, hiding mic/camera/photo)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    // When collapsed: show Mic, Camera, Photo. When expanded: show sleek "+" toggle to reveal them.
                    AnimatedVisibility(
                        visible = !expandComposer,
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) launchVoice()
                                    else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                modifier = Modifier.testTag("ai_voice_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Mic,
                                    contentDescription = "Hỏi bằng giọng nói",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) launchCamera()
                                    else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                },
                                modifier = Modifier.testTag("ai_camera_button")
                            ) {
                                Icon(
                                    Icons.Rounded.CameraAlt,
                                    contentDescription = "Chụp ảnh câu hỏi",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("ai_photo_button")
                            ) {
                                Icon(
                                    Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = "Thêm ảnh từ thư viện",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = expandComposer,
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally()
                    ) {
                        IconButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                showMediaToolsWhileTyping = true
                            },
                            modifier = Modifier.testTag("ai_expand_media_button")
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Hiện nút Micro và Ảnh",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = if (expandComposer) "Nhập câu hỏi chi tiết của bạn tại đây..." else "Hỏi bất kỳ điều gì...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        minLines = if (expandComposer) 2 else 1,
                        maxLines = if (expandComposer) 6 else 3,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .onFocusChanged { state ->
                                isInputFocused = state.isFocused
                                if (state.isFocused) {
                                    showMediaToolsWhileTyping = false
                                }
                            }
                            .testTag("ai_input_field")
                    )

                    Spacer(Modifier.width(6.dp))

                    IconButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            val sendBmp = attachedBitmap
                            val sendText = inputText
                            inputText = ""
                            attachedBitmap = null
                            showMediaToolsWhileTyping = false
                            focusManager.clearFocus()
                            viewModel.sendTutorMessage(sendText, sendBmp)
                        },
                        enabled = !isReplying && (inputText.isNotBlank() || attachedBitmap != null),
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .clip(CircleShape)
                            .background(
                                if (!isReplying && (inputText.isNotBlank() || attachedBitmap != null))
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .testTag("ai_send_button")
                    ) {
                        if (isReplying) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Gửi câu hỏi",
                                tint = if (inputText.isNotBlank() || attachedBitmap != null)
                                    MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showModelSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModelSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Chọn mô hình AI trò chuyện",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Chuyển đổi linh hoạt giữa các phiên bản AI theo tốc độ và độ sâu suy luận.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AiModelOption.entries.forEach { option ->
                    val selected = option.id == currentModel.id
                    Surface(
                        onClick = {
                            if (option.isAvailable) {
                                TapSoundManager.playCurrent()
                                viewModel.setSelectedAiModel(option.id)
                                showModelSheet = false
                            } else {
                                Toast.makeText(
                                    context,
                                    "Phiên bản GPT cần cấu hình OpenAI API riêng nên chưa khả dụng.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            !option.isAvailable -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_model_option_${option.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    selected -> Icons.Rounded.CheckCircle
                                    !option.isAvailable -> Icons.Rounded.Lock
                                    else -> Icons.Rounded.AutoAwesome
                                },
                                contentDescription = null,
                                tint = when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    !option.isAvailable -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> MaterialTheme.colorScheme.secondary
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        option.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    SoftPillBadge(
                                        text = option.badge,
                                        containerColor = if (option.isAvailable) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (option.isAvailable) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    option.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isStreaming: Boolean = false,
    onSpeak: () -> Unit
) {
    val context = LocalContext.current
    val isUser = message.role == "user"
    var bookExpanded by remember(message.id) { mutableStateOf(false) }

    // 3D book-page unfold animation when tapping a message bubble
    val pageFlip by animateFloatAsState(
        targetValue = if (bookExpanded) 0f else -10f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ai_book_page_open"
    )
    val pageScale by animateFloatAsState(
        targetValue = if (bookExpanded) 1.02f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ai_book_page_scale"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            tonalElevation = if (isUser) 2.dp else 3.dp,
            border = if (isUser) null else BorderStroke(
                width = if (bookExpanded) 1.5.dp else 1.dp,
                color = if (bookExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .widthIn(max = 580.dp)
                .graphicsLayer {
                    if (!isStreaming) {
                        transformOrigin = TransformOrigin(if (isUser) 1f else 0f, 0.5f)
                        rotationY = if (bookExpanded) 0f else if (isUser) -pageFlip * 0.15f else pageFlip * 0.15f
                        scaleX = pageScale
                        scaleY = pageScale
                        cameraDistance = 12f * density
                    }
                }
                .clickable(enabled = !isStreaming) {
                    TapSoundManager.playCurrent()
                    bookExpanded = !bookExpanded
                }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (message.hasImage && isUser) {
                    SoftPillBadge(
                        text = "Đã gửi kèm ảnh",
                        containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
                if (isUser) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    RichAiContent(
                        rawText = message.text,
                        textColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = !isStreaming && (bookExpanded || !isUser),
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                if (!isUser) {
                    IconButton(onClick = onSpeak) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Nghe AI đọc",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        TapSoundManager.playCurrent()
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("AI Reply", message.text))
                        Toast.makeText(context, "Đã sao chép nội dung", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "Sao chép",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
