package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AuditedOutlineQuestion
import com.example.data.CuratedStudyData
import com.example.data.GeneratedOutlineSet
import com.example.data.StudentWorkStatus
import com.example.model.ExamMode
import com.example.model.QuizConfig
import com.example.model.UiState
import com.example.ui.components.AiryCard
import com.example.ui.components.MathText
import com.example.ui.components.SoftPillBadge
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.MediaAndVoiceUtils
import com.example.util.TapSoundManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScanAndBankScreen(
    viewModel: StudyViewModel,
    initialTab: Int = 0,
    onStartQuiz: (QuizConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val outlineQaHistory by viewModel.outlineQaHistory.collectAsStateWithLifecycle()
    val outlineQaStreaming by viewModel.outlineQaStreaming.collectAsStateWithLifecycle()
    val isOutlineQaReplying by viewModel.isOutlineQaReplying.collectAsStateWithLifecycle()
    val outlineQaError by viewModel.outlineQaError.collectAsStateWithLifecycle()
    val externalResources by viewModel.syncedExternalResources.collectAsStateWithLifecycle()
    val selectedGrade by viewModel.selectedGrade.collectAsStateWithLifecycle()

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val selectedBitmaps = remember { mutableStateListOf<Bitmap>() }
    var outlineText by remember { mutableStateOf("") }
    var preferredSubject by remember { mutableStateOf("Tự nhận diện") }
    var followUpInput by remember { mutableStateOf("") }
    var bankFilter by remember { mutableStateOf("Tất cả") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val loadUrisIntoBitmaps: (List<Uri>) -> Unit = { uris ->
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri -> MediaAndVoiceUtils.loadScaledBitmap(context, uri, 1280) }
            }
            if (loaded.isNotEmpty()) {
                val room = (6 - selectedBitmaps.size).coerceAtLeast(0)
                if (room > 0) {
                    selectedBitmaps.addAll(loaded.take(room))
                    viewModel.resetScanState()
                } else {
                    Toast.makeText(context, "Tối đa 6 trang ảnh mỗi lần quét.", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "Không thể đọc ảnh đã chọn.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        if (uris.isNotEmpty()) loadUrisIntoBitmaps(uris)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            loadUrisIntoBitmaps(listOf(uri))
        }
    }

    val launchCamera: () -> Unit = {
        val uri = MediaAndVoiceUtils.createCameraImageUri(context)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            Toast.makeText(context, "Cần quyền Camera để chụp ảnh đề cương.", Toast.LENGTH_SHORT).show()
        }
    }

    val subjectOptions = listOf("Tự nhận diện") + CuratedStudyData.subjects.map { it.name }
    val providerFilters = listOf("Tất cả", "VietJack", "Studocu", "Azota", "Loigiaihay", "Tuyensinh247")

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(contentType = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (activeTab == 0) "Quét Đề & Kiểm Tra AI" else "Ngân hàng đề Lớp ${selectedGrade ?: 12}",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    if (activeTab == 0) {
                        SoftPillBadge(
                            text = "AI Hydrogen kiểm soát Quét Đề",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            icon = Icons.Rounded.AutoAwesome
                        )
                    }
                }
            }

            item(contentType = "tabs") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Quét Đề AI Hydrogen", "Ngân hàng đề").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = activeTab == idx,
                            onClick = {
                                TapSoundManager.playCurrent()
                                activeTab = idx
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2),
                            modifier = Modifier.testTag("scan_bank_tab_$idx")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            if (activeTab == 0) {
                // Selected Outline Pages Strip or Guide Banner
                item(contentType = "preview") {
                    if (selectedBitmaps.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Đã chọn ${selectedBitmaps.size} trang ảnh đề cương (tối đa 6)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        selectedBitmaps.clear()
                                        viewModel.resetScanState()
                                    }
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Xoá tất cả ảnh")
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                selectedBitmaps.forEachIndexed { idx, bmp ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.size(width = 160.dp, height = 200.dp)
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Trang đề cương ${idx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(8.dp)
                                            ) {
                                                Text(
                                                    text = "Trang ${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    TapSoundManager.playCurrent()
                                                    selectedBitmaps.removeAt(idx)
                                                },
                                                modifier = Modifier.align(Alignment.TopEnd)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Close,
                                                        contentDescription = "Bỏ trang ${idx + 1}",
                                                        modifier = Modifier.padding(4.dp).size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_scan_guide_1797840779732),
                                contentDescription = "Minh họa quét ảnh đề cương để AI Hydrogen kiểm tra",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                            )
                        }
                    }
                }

                // Capture & Pick Buttons
                item(contentType = "capture_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) launchCamera()
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("scan_camera_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (selectedBitmaps.isEmpty()) "Chụp đề cương" else "Chụp thêm trang")
                        }
                        FilledTonalButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("scan_gallery_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Chọn nhiều ảnh")
                        }
                    }
                }

                // Input card (no artificial question count limit!)
                item(contentType = "scan_form") {
                    AiryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = outlineText,
                                onValueChange = { outlineText = it },
                                label = { Text("Hoặc dán nguyên đề cương / bài làm của bạn (không giới hạn số câu)") },
                                minLines = 3,
                                maxLines = 7,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("Môn học (tùy chọn)", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                subjectOptions.forEach { subj ->
                                    FilterChip(
                                        selected = preferredSubject == subj,
                                        onClick = {
                                            TapSoundManager.playCurrent()
                                            preferredSubject = subj
                                        },
                                        label = { Text(subj) },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }

                            Text(
                                text = "AI Hydrogen sẽ đọc đề cương, phát hiện câu bạn giải chưa chính xác hoặc chưa có đáp án để tạo bộ luyện lại.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    viewModel.generateFromOutline(
                                        images = selectedBitmaps.toList(),
                                        outlineText = outlineText,
                                        preferredSubject = preferredSubject
                                    )
                                },
                                enabled = scanState !is UiState.Loading && (selectedBitmaps.isNotEmpty() || outlineText.isNotBlank()),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("generate_from_outline_button")
                            ) {
                                if (scanState is UiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("AI Hydrogen đang rà soát đề cương...")
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Kiểm tra bài làm & Tạo đề luyện lại")
                                }
                            }
                        }
                    }
                }

                // Error or Audited Output
                when (val state = scanState) {
                    is UiState.Error -> {
                        item(contentType = "scan_error") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    state.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    is UiState.Success<GeneratedOutlineSet> -> {
                        val generated = state.data
                        val auditedList = generated.auditedQuestions.ifEmpty {
                            generated.questions.map { AuditedOutlineQuestion(question = it) }
                        }
                        val wrongItems = auditedList.filter { it.status == StudentWorkStatus.INCORRECT }
                        val unansweredItems = auditedList.filter { it.status == StudentWorkStatus.UNANSWERED }
                        val correctItems = auditedList.filter { it.status == StudentWorkStatus.CORRECT }
                        val reviewQuestions = auditedList
                            .filter { it.status == StudentWorkStatus.INCORRECT || it.status == StudentWorkStatus.UNANSWERED }
                            .map { it.question }

                        item(contentType = "audit_summary") {
                            AiryCard(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SoftPillBadge(
                                            text = "Tổng: ${generated.questions.size} câu",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        if (wrongItems.isNotEmpty()) {
                                            SoftPillBadge(
                                                text = "Chưa chính xác: ${wrongItems.size}",
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                icon = Icons.Rounded.ErrorOutline
                                            )
                                        }
                                        if (unansweredItems.isNotEmpty()) {
                                            SoftPillBadge(
                                                text = "Chưa có đáp: ${unansweredItems.size}",
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                icon = Icons.Rounded.HelpOutline
                                            )
                                        }
                                        if (correctItems.isNotEmpty()) {
                                            SoftPillBadge(
                                                text = "Đã đúng: ${correctItems.size}",
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                                icon = Icons.Rounded.CheckCircle
                                            )
                                        }
                                    }

                                    Text(generated.title, style = MaterialTheme.typography.titleLarge)
                                    MathText(
                                        text = generated.auditReport.ifBlank { generated.summary },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    // Practice Buttons (preserving original questions verbatim, no alteration!)
                                    if (reviewQuestions.isNotEmpty()) {
                                        Button(
                                            onClick = {
                                                TapSoundManager.playCurrent()
                                                onStartQuiz(
                                                    QuizConfig(
                                                        setTitle = "Luyện lại câu sai/thiếu (${generated.title})",
                                                        subject = generated.subject,
                                                        mode = ExamMode.PRACTICE,
                                                        durationMinutes = (reviewQuestions.size * 2).coerceIn(10, 60),
                                                        shuffleQuestions = false,
                                                        shuffleOptions = false,
                                                        questions = reviewQuestions
                                                    )
                                                )
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("practice_review_outline_button")
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Luyện lại ${reviewQuestions.size} câu chưa đúng / chưa có đáp")
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                TapSoundManager.playCurrent()
                                                viewModel.saveStudySet(
                                                    title = generated.title,
                                                    subject = generated.subject,
                                                    description = generated.auditReport.ifBlank { generated.summary },
                                                    sourceLabel = "Quét Đề AI Hydrogen",
                                                    questions = generated.questions
                                                )
                                                if (generated.flashcards.isNotEmpty()) {
                                                    viewModel.createFlashcardDeck(
                                                        title = "Thẻ nhớ: ${generated.title}",
                                                        subject = generated.subject,
                                                        description = generated.summary,
                                                        cards = generated.flashcards
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Lưu bộ đề", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                TapSoundManager.playCurrent()
                                                onStartQuiz(
                                                    QuizConfig(
                                                        setTitle = generated.title,
                                                        subject = generated.subject,
                                                        mode = ExamMode.PRACTICE,
                                                        durationMinutes = (generated.questions.size * 2).coerceIn(15, 90),
                                                        shuffleQuestions = false,
                                                        shuffleOptions = false,
                                                        questions = generated.questions
                                                    )
                                                )
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Làm cả đề (${generated.questions.size})", maxLines = 1)
                                        }
                                    }

                                    if (generated.flashcards.isNotEmpty()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "Kèm ${generated.flashcards.size} thẻ nhớ Flashcard sẽ lưu cùng bộ đề.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Full list of original questions with Hydrogen's audit status
                        item(contentType = "audit_list_title") {
                            Text(
                                text = "Chi tiết từng câu (${auditedList.size} câu)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        itemsIndexed(
                            items = auditedList,
                            key = { idx, item -> "audit_${idx}_${item.question.prompt.hashCode()}" },
                            contentType = { _, _ -> "audit_item" }
                        ) { idx, item ->
                            AuditedQuestionCard(
                                index = idx,
                                item = item,
                                onAskHydrogen = {
                                    TapSoundManager.playCurrent()
                                    val qPrompt = "Giải thích chi tiết và chỉ ra điểm cần lưu ý ở ${item.question.lessonTag}: ${item.question.prompt}"
                                    viewModel.askHydrogenAboutOutline(
                                        images = selectedBitmaps.toList(),
                                        userQuestion = qPrompt
                                    )
                                }
                            )
                        }

                        // Dedicated AI Hydrogen Q&A controller for any question related to this scanned outline
                        item(contentType = "hydrogen_qa_panel") {
                            AiryCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = "Hỏi đáp AI Hydrogen về đề đã quét",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Chuyên xử lý mọi thắc mắc liên quan đến đề cương & bài làm của bạn",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(
                                            "Giải thích chi tiết các câu mình làm sai",
                                            "Hướng dẫn giải các câu chưa có đáp",
                                            "Tổng hợp công thức cần nhớ của đề này"
                                        ).forEach { quickPrompt ->
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    TapSoundManager.playCurrent()
                                                    viewModel.askHydrogenAboutOutline(
                                                        images = selectedBitmaps.toList(),
                                                        userQuestion = quickPrompt
                                                    )
                                                },
                                                label = { Text(quickPrompt) },
                                                modifier = Modifier.height(48.dp)
                                            )
                                        }
                                    }

                                    outlineQaHistory.forEach { (q, a) ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Bạn: $q",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            MathText(
                                                text = a,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }

                                    val liveStream = outlineQaStreaming
                                    if (liveStream != null) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            MathText(
                                                text = liveStream.ifBlank { "AI Hydrogen đang phân tích..." },
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }

                                    if (outlineQaError != null) {
                                        Text(
                                            text = outlineQaError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = followUpInput,
                                            onValueChange = { followUpInput = it },
                                            placeholder = { Text("Hỏi AI Hydrogen về bất kỳ câu nào trong đề...") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("outline_hydrogen_qa_input")
                                        )
                                        IconButton(
                                            onClick = {
                                                val msg = followUpInput.trim()
                                                if (msg.isNotEmpty()) {
                                                    TapSoundManager.playCurrent()
                                                    followUpInput = ""
                                                    viewModel.askHydrogenAboutOutline(
                                                        images = selectedBitmaps.toList(),
                                                        userQuestion = msg
                                                    )
                                                }
                                            },
                                            enabled = !isOutlineQaReplying && followUpInput.isNotBlank(),
                                            modifier = Modifier.testTag("outline_hydrogen_qa_send")
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Gửi câu hỏi cho AI Hydrogen",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> Unit
                }
            } else {
                // External Question Bank tab
                item {
                    Text(
                        "Đã đồng bộ nguồn đề Lớp ${selectedGrade ?: 12} từ các trang học tập uy tín.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        providerFilters.forEach { provider ->
                            FilterChip(
                                selected = bankFilter == provider,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    bankFilter = provider
                                },
                                label = { Text(provider) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                val filtered = externalResources.filter {
                    bankFilter == "Tất cả" || it.provider.equals(bankFilter, ignoreCase = true)
                }

                items(filtered, key = { it.id }) { resource ->
                    AiryCard(
                        onClick = { MediaAndVoiceUtils.openUrl(context, resource.url) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SoftPillBadge(
                                        text = resource.provider,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    SoftPillBadge(
                                        text = resource.subject,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = resource.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = resource.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = resource.level,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Icon(
                                Icons.Rounded.OpenInNew,
                                contentDescription = "Mở ${resource.provider}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuditedQuestionCard(
    index: Int,
    item: AuditedOutlineQuestion,
    onAskHydrogen: () -> Unit
) {
    val q = item.question
    val (badgeBg, badgeFg, badgeIcon) = when (item.status) {
        StudentWorkStatus.INCORRECT -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Rounded.ErrorOutline
        )
        StudentWorkStatus.UNANSWERED -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.HelpOutline
        )
        StudentWorkStatus.CORRECT -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Rounded.CheckCircle
        )
    }

    AiryCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SoftPillBadge(
                    text = q.lessonTag.ifBlank { "Câu ${index + 1}" },
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SoftPillBadge(
                    text = item.status.label,
                    containerColor = badgeBg,
                    contentColor = badgeFg,
                    icon = badgeIcon
                )
            }

            MathText(
                text = "${index + 1}. ${q.prompt}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )

            if (item.studentAnswer.isNotBlank()) {
                Text(
                    text = "Bài làm của bạn: ${item.studentAnswer}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.status == StudentWorkStatus.INCORRECT) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Text(
                text = "Đáp án đúng: ${q.correctAnswer}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            if (q.explanation.isNotBlank()) {
                MathText(
                    text = q.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                FilledTonalButton(
                    onClick = onAskHydrogen,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hỏi AI Hydrogen câu này", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
