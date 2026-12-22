package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.OfflineLessonsRepository
import com.example.data.SubjectLesson
import com.example.data.SubjectLessonsData
import com.example.model.ExamMode
import com.example.model.LessonQuestionSourceMode
import com.example.model.QuestionType
import com.example.model.QuizConfig
import com.example.model.QuizQuestion
import com.example.model.StudySet
import com.example.ui.components.AiryCard
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.SubjectIconBox
import com.example.util.TapSoundManager

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubjectDetailScreen(
    subjectName: String,
    selectedGrade: Int,
    sets: List<StudySet>,
    initialSelectedSet: StudySet? = null,
    offlinePacks: List<OfflineLessonPack> = emptyList(),
    downloadingOfflineIds: Set<String> = emptySet(),
    isOnline: Boolean = true,
    defaultShuffle: Boolean = true,
    defaultDurationMinutes: Int = 15,
    onBack: () -> Unit,
    onStartQuiz: (QuizConfig) -> Unit,
    onStartLessonOnline: (SubjectLesson, QuestionType?, ExamMode, Int, Boolean, Boolean, LessonQuestionSourceMode) -> Unit = { _, _, _, _, _, _, _ -> },
    onAskAiLesson: (String) -> Unit,
    onDownloadLessonOffline: (SubjectLesson) -> Unit = {},
    onSaveSetOffline: (StudySet) -> Unit = {},
    onOpenOfflineLibrary: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var activeSection by remember(subjectName, initialSelectedSet) {
        mutableIntStateOf(if (initialSelectedSet != null) 1 else 0)
    }
    var lessonQuery by remember(subjectName, selectedGrade) { mutableStateOf("") }
    var selectedLesson by remember { mutableStateOf<SubjectLesson?>(null) }

    val packById = remember(offlinePacks) { offlinePacks.associateBy { it.id } }
    val offlineIds = remember(packById) { packById.keys }
    val allLessons = remember(subjectName, selectedGrade) {
        SubjectLessonsData.lessonsFor(subjectName, selectedGrade)
    }
    val downloadedCountForSubject = remember(allLessons, offlineIds, subjectName, selectedGrade) {
        allLessons.count {
            offlineIds.contains(OfflineLessonsRepository.lessonPackId(subjectName, selectedGrade, it.number))
        }
    }
    val filteredLessons = remember(allLessons, lessonQuery) {
        val q = lessonQuery.trim().lowercase()
        if (q.isEmpty()) allLessons
        else allLessons.filter {
            it.title.lowercase().contains(q) ||
                it.chapter.lowercase().contains(q) ||
                "bài ${it.number}".contains(q) ||
                it.number.toString() == q
        }
    }
    val groupedLessons = remember(filteredLessons) {
        filteredLessons.groupBy { it.chapter }
    }

    var selectedSet by remember(sets, initialSelectedSet) {
        mutableStateOf(initialSelectedSet ?: sets.firstOrNull())
    }
    var mode by remember { mutableStateOf(ExamMode.PRACTICE) }
    var durationMinutes by remember(defaultDurationMinutes) { mutableIntStateOf(defaultDurationMinutes) }
    var shuffleQuestions by remember(defaultShuffle) { mutableStateOf(defaultShuffle) }
    var shuffleOptions by remember(defaultShuffle) { mutableStateOf(defaultShuffle) }
    var typeFilter by remember { mutableStateOf<QuestionType?>(null) }

    val durationOptions = listOf(5, 10, 15, 30, 45, 50)
    val curriculumLabel = if (subjectName.equals("Tiếng Anh", ignoreCase = true)) {
        "Global Success"
    } else {
        "Kết nối tri thức"
    }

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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = {
                        TapSoundManager.playCurrent()
                        onBack()
                    }, modifier = Modifier.testTag("subject_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                    }
                    SubjectIconBox(subject = subjectName, sizeDp = 42)
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(subjectName, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = if (isOnline) {
                                buildString {
                                    append("Lớp $selectedGrade • ${allLessons.size} bài • Chế độ Online")
                                    if (downloadedCountForSubject > 0) append(" • $downloadedCountForSubject đã tải")
                                }
                            } else {
                                "Lớp $selectedGrade • ${allLessons.size} bài • $downloadedCountForSubject đã tải Offline"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            onOpenOfflineLibrary()
                        },
                        modifier = Modifier.testTag("subject_open_offline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadForOffline,
                            contentDescription = "Mở Kho Offline",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                val tabs = listOf("Bài học (SGK)", "Bộ đề & Thi thử")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = activeSection == idx,
                            onClick = {
                                TapSoundManager.playCurrent()
                                activeSection = idx
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            icon = {
                                SegmentedButtonDefaults.Icon(active = activeSection == idx) {
                                    Icon(
                                        imageVector = if (idx == 0) Icons.Rounded.MenuBook else Icons.Rounded.Quiz,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            modifier = Modifier.testTag(if (idx == 0) "subject_tab_lessons" else "subject_tab_quizzes")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            if (activeSection == 0) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SoftPillBadge(
                                text = "Lớp $selectedGrade • ${allLessons.size} bài ($curriculumLabel)",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                icon = Icons.Rounded.MenuBook
                            )
                            if (downloadedCountForSubject > 0) {
                                SoftPillBadge(
                                    text = "$downloadedCountForSubject Offline",
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    icon = Icons.Rounded.DownloadDone
                                )
                            }
                        }

                        OutlinedTextField(
                            value = lessonQuery,
                            onValueChange = { lessonQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lesson_search_input"),
                            placeholder = {
                                Text(
                                    "Tìm số bài, tên bài hoặc tên chương...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = "Tìm bài học")
                            },
                            trailingIcon = {
                                if (lessonQuery.isNotEmpty()) {
                                    IconButton(onClick = { lessonQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Xóa từ khóa")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )
                    }
                }

                if (groupedLessons.isEmpty()) {
                    item {
                        AiryCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    "Không tìm thấy bài học khớp với \"$lessonQuery\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    groupedLessons.forEach { (chapter, lessonsInChapter) ->
                        item(key = "chapter_$chapter", contentType = "chapter_header") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = chapter,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${lessonsInChapter.size} bài",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        items(
                            items = lessonsInChapter,
                            key = { "lesson_${subjectName}_${selectedGrade}_${it.number}_${it.title}" },
                            contentType = { "lesson_row" }
                        ) { lesson ->
                            val packId = OfflineLessonsRepository.lessonPackId(subjectName, selectedGrade, lesson.number)
                            val pack = packById[packId]
                            val isDownloaded = pack != null
                            val isDownloading = downloadingOfflineIds.contains(packId)
                            val savedCount = pack?.questions?.size ?: 0
                            LessonRowCard(
                                lesson = lesson,
                                isEnglish = subjectName.equals("Tiếng Anh", ignoreCase = true),
                                isOnline = isOnline,
                                savedOfflineCount = savedCount,
                                isDownloaded = isDownloaded,
                                isDownloading = isDownloading,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    selectedLesson = lesson
                                },
                                onDownloadClick = {
                                    TapSoundManager.playCurrent()
                                    if (isDownloaded) onOpenOfflineLibrary()
                                    else onDownloadLessonOffline(lesson)
                                }
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            } else {
                // Config card: Practice / Mock Exam, Duration, Shuffle, Question Type
                item {
                    AiryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                "Cấu hình buổi ôn",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                ExamMode.entries.forEachIndexed { idx, examMode ->
                                    SegmentedButton(
                                        selected = mode == examMode,
                                        onClick = {
                                            TapSoundManager.playCurrent()
                                            mode = examMode
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = ExamMode.entries.size
                                        ),
                                        modifier = Modifier.testTag("mode_${examMode.name.lowercase()}")
                                    ) {
                                        Text(examMode.label, maxLines = 1)
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (mode == ExamMode.MOCK_EXAM) "Thời gian làm bài thi thử" else "Mục tiêu thời gian luyện",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    durationOptions.forEach { mins ->
                                        FilterChip(
                                            selected = durationMinutes == mins,
                                            onClick = {
                                                TapSoundManager.playCurrent()
                                                durationMinutes = mins
                                            },
                                            label = { Text("$mins phút") }
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Dạng câu hỏi", style = MaterialTheme.typography.titleSmall)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = typeFilter == null,
                                        onClick = {
                                            TapSoundManager.playCurrent()
                                            typeFilter = null
                                        },
                                        label = { Text("Tất cả") }
                                    )
                                    QuestionType.entries.forEach { qType ->
                                        FilterChip(
                                            selected = typeFilter == qType,
                                            onClick = {
                                                TapSoundManager.playCurrent()
                                                typeFilter = qType
                                            },
                                            label = { Text(qType.label) }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Rounded.Shuffle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text("Trộn thứ tự câu hỏi", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("Đảo ngẫu nhiên mỗi lần bắt đầu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Switch(
                                    checked = shuffleQuestions,
                                    onCheckedChange = {
                                        TapSoundManager.playCurrent()
                                        shuffleQuestions = it
                                    },
                                    modifier = Modifier.testTag("shuffle_questions_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Đảo đáp án A, B, C, D", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("Chống học vẹt vị trí đáp án", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = shuffleOptions,
                                    onCheckedChange = {
                                        TapSoundManager.playCurrent()
                                        shuffleOptions = it
                                    },
                                    modifier = Modifier.testTag("shuffle_options_switch")
                                )
                            }
                        }
                    }
                }

                item {
                    SectionTitle("Chọn bộ đề để bắt đầu")
                }

                items(sets, key = { it.id }, contentType = { "study_set_card" }) { set ->
                    val isSelected = selectedSet?.id == set.id
                    val setPackId = OfflineLessonsRepository.studySetPackId(set.id, selectedGrade)
                    val isSavedOffline = offlineIds.contains(setPackId)
                    Surface(
                        onClick = {
                            TapSoundManager.playCurrent()
                            selectedSet = set
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(set.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                if (set.description.isNotBlank()) {
                                    Text(
                                        set.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "${set.questions.size} câu • Nguồn: ${set.sourceLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    if (isSavedOffline) onOpenOfflineLibrary()
                                    else onSaveSetOffline(set)
                                },
                                modifier = Modifier.testTag("save_set_offline_${set.id}")
                            ) {
                                Icon(
                                    imageVector = if (isSavedOffline) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                    contentDescription = if (isSavedOffline) "Đã lưu Offline" else "Lưu bộ đề Offline",
                                    tint = if (isSavedOffline) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                item {
                    val targetSet = selectedSet
                    Button(
                        onClick = {
                            TapSoundManager.playCurrent()
                            if (targetSet != null && targetSet.questions.isNotEmpty()) {
                                onStartQuiz(
                                    QuizConfig(
                                        setTitle = targetSet.title,
                                        subject = targetSet.subject,
                                        mode = mode,
                                        durationMinutes = durationMinutes,
                                        shuffleQuestions = shuffleQuestions,
                                        shuffleOptions = shuffleOptions,
                                        typeFilter = typeFilter,
                                        questions = targetSet.questions
                                    )
                                )
                            }
                        },
                        enabled = targetSet != null && targetSet.questions.isNotEmpty(),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_quiz_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (mode == ExamMode.MOCK_EXAM) {
                                "Bắt đầu thi thử ($durationMinutes phút)"
                            } else {
                                "Bắt đầu luyện tập ngay"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    val chosenLesson = selectedLesson
    if (chosenLesson != null) {
        val isEnglish = subjectName.equals("Tiếng Anh", ignoreCase = true)
        val displayTitle = if (isEnglish) chosenLesson.title else "Bài ${chosenLesson.number}: ${chosenLesson.title}"
        val packId = OfflineLessonsRepository.lessonPackId(subjectName, selectedGrade, chosenLesson.number)
        val existingPack = packById[packId]
        val isDownloaded = existingPack != null
        val isDownloading = downloadingOfflineIds.contains(packId)
        val totalLocalQuestions = existingPack?.questions?.size ?: 0

        var lessonTypeFilter by remember(chosenLesson) { mutableStateOf<QuestionType?>(null) }
        var lessonExamMode by remember(chosenLesson) { mutableStateOf(ExamMode.PRACTICE) }
        var lessonSourceMode by remember(chosenLesson) { mutableStateOf(LessonQuestionSourceMode.FULL_200) }

        ModalBottomSheet(
            onDismissRequest = { selectedLesson = null },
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoftPillBadge(
                        text = "$subjectName $selectedGrade • $curriculumLabel",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    SoftPillBadge(
                        text = if (isOnline) "Online • 200 câu/bài" else "Đang Offline",
                        containerColor = if (isOnline) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isOnline) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isDownloaded) {
                        SoftPillBadge(
                            text = "Đã tải ($totalLocalQuestions câu)",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            icon = Icons.Rounded.DownloadDone
                        )
                    }
                }
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = chosenLesson.chapter,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (chosenLesson.summary.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = chosenLesson.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Direct Online Practice Launcher (NO auto-download)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Chọn dạng bài để làm trực tiếp",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isOnline) {
                                "Làm trực tiếp Online (tối đa 200 câu/bài)."
                            } else {
                                if (isDownloaded) "Đang không có mạng • Làm ngay từ $totalLocalQuestions câu đã tải Offline."
                                else "Đang không có mạng • Cần kết nối mạng để tải câu hỏi Online."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isOnline || !isDownloaded) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LessonQuestionSourceMode.entries.forEach { src ->
                                        FilterChip(
                                            selected = lessonSourceMode == src,
                                            onClick = {
                                                TapSoundManager.playCurrent()
                                                lessonSourceMode = src
                                            },
                                            label = { Text(src.label) },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("lesson_source_${src.name.lowercase()}")
                                        )
                                    }
                                }
                                Text(
                                    text = lessonSourceMode.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Question Type Chips: All, MCQ, True/False, Short Answer
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = lessonTypeFilter == null,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    lessonTypeFilter = null
                                },
                                label = { Text("Tất cả dạng") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("lesson_type_all")
                            )
                            FilterChip(
                                selected = lessonTypeFilter == QuestionType.MCQ,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    lessonTypeFilter = QuestionType.MCQ
                                },
                                label = { Text("Trắc nghiệm") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("lesson_type_mcq")
                            )
                            FilterChip(
                                selected = lessonTypeFilter == QuestionType.TRUE_FALSE,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    lessonTypeFilter = QuestionType.TRUE_FALSE
                                },
                                label = { Text("Đúng / Sai") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("lesson_type_tf")
                            )
                            FilterChip(
                                selected = lessonTypeFilter == QuestionType.SHORT_ANSWER,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    lessonTypeFilter = QuestionType.SHORT_ANSWER
                                },
                                label = { Text("Trả lời ngắn") },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("lesson_type_short")
                            )
                        }

                        // Compact mode selector (Practice vs Mock Exam)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ExamMode.entries.forEachIndexed { idx, examMode ->
                                SegmentedButton(
                                    selected = lessonExamMode == examMode,
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        lessonExamMode = examMode
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = ExamMode.entries.size
                                    )
                                ) {
                                    Text(examMode.label, maxLines = 1)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                TapSoundManager.playCurrent()
                                val pickedType = lessonTypeFilter
                                val pickedMode = lessonExamMode
                                val pickedSource = lessonSourceMode
                                selectedLesson = null
                                onStartLessonOnline(
                                    chosenLesson,
                                    pickedType,
                                    pickedMode,
                                    defaultDurationMinutes,
                                    defaultShuffle,
                                    defaultShuffle,
                                    pickedSource
                                )
                            },
                            enabled = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("lesson_start_direct_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            val typeText = when (lessonTypeFilter) {
                                QuestionType.MCQ -> "Trắc nghiệm"
                                QuestionType.TRUE_FALSE -> "Đúng / Sai"
                                QuestionType.SHORT_ANSWER -> "Trả lời ngắn"
                                null -> "Tất cả dạng"
                            }
                            Text(
                                text = if (isOnline || !isDownloaded) "Vào làm: $typeText (${lessonSourceMode.targetCount} câu)"
                                else "Làm ngay: $typeText ($totalLocalQuestions câu Offline)",
                                maxLines = 1
                            )
                        }
                    }
                }

                // Manual Offline Download Button (ONLY triggered when user explicitly clicks it)
                OutlinedButton(
                    onClick = {
                        TapSoundManager.playCurrent()
                        if (isDownloaded) {
                            selectedLesson = null
                            onOpenOfflineLibrary()
                        } else {
                            onDownloadLessonOffline(chosenLesson)
                        }
                    },
                    enabled = !isDownloading,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("lesson_download_offline_button")
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Đang tải về Kho Offline...")
                    } else if (isDownloaded) {
                        Icon(Icons.Rounded.DownloadDone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Đã tải ($totalLocalQuestions câu) • Mở Kho Offline")
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Tải bài học để dùng Offline (Tuỳ chọn)")
                    }
                }

                FilledTonalButton(
                    onClick = {
                        TapSoundManager.playCurrent()
                        selectedLesson = null
                        val prompt = "Hãy tóm tắt lý thuyết trọng tâm, công thức cần nhớ và cho 3 câu hỏi trắc nghiệm ôn tập cho bài học:\n$subjectName lớp $selectedGrade – $displayTitle (${chosenLesson.chapter})."
                        onAskAiLesson(prompt)
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("lesson_ask_ai_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Hỏi gia sư AI bài học này")
                }
            }
        }
    }
}

@Composable
private fun LessonRowCard(
    lesson: SubjectLesson,
    isEnglish: Boolean,
    isOnline: Boolean,
    savedOfflineCount: Int,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isDownloaded) 1.5.dp else 1.dp,
            color = if (isDownloaded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lesson_card_${lesson.number}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDownloaded) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = lesson.number.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isDownloaded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isEnglish) lesson.title else "Bài ${lesson.number}: ${lesson.title}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isDownloading -> "Đang tải câu hỏi về Offline..."
                        isDownloaded && !isOnline -> "Đã tải Offline ($savedOfflineCount câu) • Chạm để làm ngay"
                        isOnline -> "Online • 200 câu (+100 Đề Sở GD&ĐT) • Chạm để làm ngay"
                        else -> "Chưa tải Offline • Cần mạng để làm online"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDownloaded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDownloadClick,
                enabled = !isDownloading,
                modifier = Modifier.testTag("lesson_download_btn_${lesson.number}")
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                        contentDescription = if (isDownloaded) "Đã tải Offline" else "Tải bài học Offline",
                        tint = if (isDownloaded) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
