package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.OfflineLessonPack
import com.example.model.ExamMode
import com.example.model.QuestionType
import com.example.model.QuizConfig
import com.example.ui.components.AiryCard
import com.example.ui.components.MathText
import com.example.ui.components.QuestionVisual
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.SubjectIconBox
import com.example.util.TapSoundManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineLibraryScreen(
    packs: List<OfflineLessonPack>,
    isOnline: Boolean,
    onBack: () -> Unit,
    onStartOfflineQuiz: (QuizConfig) -> Unit,
    onDeletePack: (String) -> Unit,
    onClearAll: () -> Unit,
    onBrowseSubjects: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    var subjectFilter by remember { mutableStateOf("Tất cả") }
    var viewingPack by remember { mutableStateOf<OfflineLessonPack?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val availableSubjects = remember(packs) {
        listOf("Tất cả") + packs.map { it.subject }.distinct().sorted()
    }
    val visiblePacks = remember(packs, subjectFilter) {
        if (subjectFilter == "Tất cả") packs else packs.filter { it.subject == subjectFilter }
    }
    val totalQuestions = remember(packs) { packs.sumOf { it.questions.size } }
    val totalKb = remember(packs) { packs.sumOf { it.estimatedBytes } / 1024.0 }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onBack()
                            },
                            modifier = Modifier.testTag("offline_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                        }
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text("Kho Offline", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Bài học, câu hỏi & đáp án học không cần mạng",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (packs.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                showClearConfirm = true
                            },
                            modifier = Modifier.testTag("offline_clear_all_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = "Xóa tất cả bài đã tải",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Network status & summary hero card
            item {
                AiryCard(
                    containerColor = if (isOnline) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isOnline) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.secondary
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.WifiOff,
                                    contentDescription = if (isOnline) "Đang có mạng" else "Đang ngoại tuyến",
                                    tint = if (isOnline) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isOnline) "Đang có kết nối mạng" else "Đang ngoại tuyến (Offline)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isOnline) {
                                        "Bạn có thể tải trước thêm bài học để dùng khi mất Wi-Fi/4G."
                                    } else {
                                        "Tất cả bài học bên dưới vẫn xem & làm bài bình thường."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OfflineStatBox("Bài đã tải", packs.size.toString(), Modifier.weight(1f))
                            OfflineStatBox("Câu hỏi & ĐA", totalQuestions.toString(), Modifier.weight(1f))
                            OfflineStatBox("Dung lượng", String.format(Locale.US, "%.1f KB", totalKb), Modifier.weight(1f))
                        }
                    }
                }
            }

            if (availableSubjects.size > 2) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableSubjects.forEach { subj ->
                            FilterChip(
                                selected = subjectFilter == subj,
                                onClick = { subjectFilter = subj },
                                label = { Text(subj) }
                            )
                        }
                    }
                }
            }

            if (visiblePacks.isEmpty()) {
                item {
                    AiryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Chưa có bài học nào tải sẵn",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Khi có Wi-Fi hoặc 4G, hãy mở một môn học → chọn Bài học (SGK) hoặc Bộ đề rồi bấm nút tải về để học mọi lúc không cần mạng.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (onBrowseSubjects != null) {
                                Button(
                                    onClick = onBrowseSubjects,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("offline_browse_subjects_button")
                                ) {
                                    Icon(Icons.Rounded.MenuBook, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Chọn môn để tải bài")
                                }
                            }
                        }
                    }
                }
            } else {
                items(visiblePacks, key = { it.id }) { pack ->
                    OfflinePackCard(
                        pack = pack,
                        onViewQa = { viewingPack = pack },
                        onStartQuiz = {
                            onStartOfflineQuiz(
                                QuizConfig(
                                    setTitle = pack.displayTitle(),
                                    subject = pack.subject,
                                    mode = ExamMode.PRACTICE,
                                    durationMinutes = (pack.questions.size * 2).coerceIn(5, 45),
                                    shuffleQuestions = true,
                                    shuffleOptions = true,
                                    questions = pack.questions
                                )
                            )
                        },
                        onDelete = { onDeletePack(pack.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    val chosenPack = viewingPack
    if (chosenPack != null) {
        ModalBottomSheet(
            onDismissRequest = { viewingPack = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftPillBadge(
                        text = "${chosenPack.subject} • Lớp ${chosenPack.grade}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    SoftPillBadge(
                        text = "Offline",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        icon = Icons.Rounded.CloudOff
                    )
                }
                Text(
                    text = chosenPack.displayTitle(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (chosenPack.chapter.isNotBlank()) {
                    Text(
                        text = chosenPack.chapter,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (chosenPack.summary.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "Tóm tắt kiến thức trọng tâm",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                chosenPack.summary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        viewingPack = null
                        onStartOfflineQuiz(
                            QuizConfig(
                                setTitle = chosenPack.displayTitle(),
                                subject = chosenPack.subject,
                                mode = ExamMode.PRACTICE,
                                durationMinutes = (chosenPack.questions.size * 2).coerceIn(5, 45),
                                shuffleQuestions = true,
                                shuffleOptions = true,
                                questions = chosenPack.questions
                            )
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("offline_sheet_start_quiz")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Làm bài luyện Offline (${chosenPack.questions.size} câu)")
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    "Toàn bộ câu hỏi & đáp án (${chosenPack.questions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                chosenPack.questions.forEachIndexed { idx, q ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoftPillBadge(
                                    text = "Câu ${idx + 1}",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                SoftPillBadge(
                                    text = q.resolvedType().label,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            MathText(
                                text = q.prompt,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            QuestionVisual(question = q, compact = true)
                            if (q.options.isNotEmpty() && q.resolvedType() != QuestionType.SHORT_ANSWER) {
                                q.options.forEach { opt ->
                                    val isRight = opt.trim().equals(q.correctAnswer.trim(), ignoreCase = true)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isRight) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = "Đáp án đúng",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Spacer(Modifier.size(16.dp))
                                        }
                                        MathText(
                                            text = opt,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isRight) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isRight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    MathText(
                                        text = "Đáp án: ${q.correctAnswer}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (q.explanation.isNotBlank()) {
                                        MathText(
                                            text = "Giải thích: ${q.explanation}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Xóa tất cả bài đã tải?") },
            text = { Text("Tất cả ${packs.size} bài học lưu offline sẽ bị xoá khỏi thiết bị. Bạn vẫn có thể tải lại khi có mạng.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    }
                ) { Text("Xóa hết") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Huỷ") }
            }
        )
    }
}

@Composable
private fun OfflineStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OfflinePackCard(
    pack: OfflineLessonPack,
    onViewQa: () -> Unit,
    onStartQuiz: () -> Unit,
    onDelete: () -> Unit
) {
    val dateLabel = remember(pack.downloadedAtMillis) {
        if (pack.downloadedAtMillis <= 0L) ""
        else SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(pack.downloadedAtMillis))
    }

    AiryCard(
        onClick = onViewQa,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_pack_card_${pack.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SubjectIconBox(subject = pack.subject, sizeDp = 42)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = pack.displayTitle(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("${pack.subject} • Lớp ${pack.grade} • ${pack.questions.size} câu")
                            if (dateLabel.isNotBlank()) append(" • $dateLabel")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("offline_delete_${pack.id}")
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Xóa bài đã tải",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (pack.summary.isNotBlank()) {
                Text(
                    text = pack.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onViewQa,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Xem Đáp án", maxLines = 1)
                }
                Button(
                    onClick = onStartQuiz,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Luyện ngay", maxLines = 1)
                }
            }
        }
    }
}

private fun OfflineLessonPack.displayTitle(): String =
    if (lessonNumber > 0 && !lessonTitle.startsWith("Unit ", ignoreCase = true) && !lessonTitle.startsWith("Bài ", ignoreCase = true)) {
        "Bài $lessonNumber: $lessonTitle"
    } else {
        lessonTitle
    }
