package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ActiveQuizSession
import com.example.model.ExamMode
import com.example.model.QuestionType
import com.example.model.QuizQuestion
import com.example.ui.components.AiryCard
import com.example.ui.components.InQuizCalculatorSheet
import com.example.ui.components.InQuizScratchpadSheet
import com.example.ui.components.MathText
import com.example.ui.components.QuestionVisual
import com.example.ui.components.ScratchStroke
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.formatDurationSeconds
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.CalculatorMode
import com.example.util.TapSoundManager
import kotlinx.coroutines.flow.StateFlow

@Composable
fun QuizSessionScreen(
    session: ActiveQuizSession,
    elapsedSecondsFlow: StateFlow<Int>? = null,
    remainingSecondsFlow: StateFlow<Int>? = null,
    starredPrompts: Set<String> = emptySet(),
    hapticEnabled: Boolean = true,
    calculatorMode: CalculatorMode = CalculatorMode.SCIENTIFIC,
    onSelectCalculatorMode: (CalculatorMode) -> Unit = {},
    onSelectAnswer: (Int, String) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onToggleStar: (QuizQuestion) -> Unit = {},
    onLoadMoreOnlineQuestions: () -> Unit = {},
    onRetryOnlineLoad: () -> Unit = {},
    onSubmit: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    val questions = session.preparedQuestions
    if (questions.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                if (session.isLoadingMore) {
                    CircularProgressIndicator(modifier = Modifier.size(44.dp), strokeWidth = 3.5.dp)
                    LoadingQuestionsAnimatedText()
                    OutlinedButton(onClick = {
                        TapSoundManager.playCurrent()
                        onExit()
                    }, shape = RoundedCornerShape(14.dp)) {
                        Text("Quay lại")
                    }
                } else if (!session.loadError.isNullOrBlank()) {
                    Text(
                        text = "Chưa mở được bài làm",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = session.loadError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = {
                            TapSoundManager.playCurrent()
                            onExit()
                        }, shape = RoundedCornerShape(14.dp)) {
                            Text("Quay lại")
                        }
                        if (session.isOnlineLessonMode) {
                            Button(onClick = {
                                TapSoundManager.playCurrent()
                                onRetryOnlineLoad()
                            }, shape = RoundedCornerShape(14.dp)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Thử lại")
                            }
                        }
                    }
                } else {
                    Text("Chưa có câu hỏi trong bộ đề này.")
                    OutlinedButton(onClick = {
                        TapSoundManager.playCurrent()
                        onExit()
                    }, shape = RoundedCornerShape(14.dp)) {
                        Text("Quay lại")
                    }
                }
            }
        }
        return
    }

    val haptic = LocalHapticFeedback.current
    val index = session.currentIndex.coerceIn(0, questions.lastIndex)
    val q = questions[index]
    val isStarred = starredPrompts.contains(q.prompt.trim().lowercase())
    val starScale by animateFloatAsState(
        targetValue = if (isStarred) 1.18f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "quiz_star_scale"
    )
    val userAnswer = session.answers[index]
    val qType = q.resolvedType()
    val showFeedback = session.config.mode == ExamMode.PRACTICE && !userAnswer.isNullOrBlank()
    val isCorrect = userAnswer?.trim()?.equals(q.correctAnswer.trim(), ignoreCase = true) == true
    val letters = listOf("A", "B", "C", "D", "E", "F")

    val scratchStrokes = remember(session.config.setTitle) { mutableStateListOf<ScratchStroke>() }
    var showCalculatorSheet by remember { mutableStateOf(false) }
    var showScratchpadSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = {
                    TapSoundManager.playCurrent()
                    onExit()
                }, modifier = Modifier.testTag("quiz_exit_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Thoát bài làm")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val isSoGdPhase = session.isOnlineLessonMode && (session.examBankOnly || index >= 100)
                    Text(
                        text = if (session.isOnlineLessonMode && session.targetQuestionCount > 0) {
                            val tag = if (isSoGdPhase) "Sở GD&ĐT" else "Online"
                            "Câu ${index + 1}/${questions.size} ($tag ${questions.size}/${session.targetQuestionCount})"
                        } else {
                            "Câu ${index + 1}/${questions.size}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (session.isOnlineLessonMode && session.isLoadingMore) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(10.dp), strokeWidth = 1.5.dp)
                            Text(
                                if (isSoGdPhase) "Đang nạp thêm đề Sở GD&ĐT..." else "Đang nạp thêm câu online...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                QuizTimerBadge(
                    isMockExam = session.config.mode == ExamMode.MOCK_EXAM,
                    fallbackElapsed = session.elapsedSeconds,
                    fallbackRemaining = session.remainingSeconds,
                    elapsedSecondsFlow = elapsedSecondsFlow,
                    remainingSecondsFlow = remainingSecondsFlow
                )
            }

            LinearProgressIndicator(
                progress = { (index + 1).toFloat() / questions.size.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            // Quick In-Quiz Tools: Calculator + Handwritten Scratchpad
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        TapSoundManager.playCurrent()
                        showCalculatorSheet = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quiz_open_calculator_button")
                ) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Máy tính (${calculatorMode.shortBadge})", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        TapSoundManager.playCurrent()
                        showScratchpadSheet = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quiz_open_scratchpad_button")
                ) {
                    Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (scratchStrokes.isEmpty()) "Nháp tay" else "Nháp tay (${scratchStrokes.size})",
                        maxLines = 1
                    )
                }
            }

            // Main scrollable question body
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    AiryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(start = 20.dp, end = 10.dp, top = 12.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    SoftPillBadge(
                                        text = qType.label,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    if (q.lessonTag.isNotBlank()) {
                                        SoftPillBadge(
                                            text = q.lessonTag,
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleStar(q)
                                    },
                                    modifier = Modifier.testTag("quiz_star_button")
                                ) {
                                    Icon(
                                        imageVector = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = if (isStarred) "Bỏ gắn sao câu hỏi" else "Gắn sao câu hỏi cần ôn lại",
                                        tint = if (isStarred) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .scale(starScale)
                                    )
                                }
                            }
                            MathText(
                                text = q.prompt,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                            QuestionVisual(
                                question = q,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, end = 10.dp)
                            )
                        }
                    }
                }

                item {
                    when (qType) {
                        QuestionType.SHORT_ANSWER -> {
                            OutlinedTextField(
                                value = userAnswer.orEmpty(),
                                onValueChange = { onSelectAnswer(index, it) },
                                label = { Text("Nhập câu trả lời ngắn của bạn") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("short_answer_input")
                            )
                        }

                        QuestionType.MCQ, QuestionType.TRUE_FALSE -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                q.options.forEachIndexed { optIdx, option ->
                                    val selected = userAnswer == option
                                    val isRightOpt = option.trim().equals(q.correctAnswer.trim(), ignoreCase = true)
                                    val bgColor = when {
                                        showFeedback && isRightOpt -> MaterialTheme.colorScheme.tertiaryContainer
                                        showFeedback && selected && !isRightOpt -> MaterialTheme.colorScheme.errorContainer
                                        selected -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                    val borderColor = when {
                                        showFeedback && isRightOpt -> MaterialTheme.colorScheme.tertiary
                                        showFeedback && selected && !isRightOpt -> MaterialTheme.colorScheme.error
                                        selected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                    Surface(
                                        onClick = {
                                            if (session.config.mode == ExamMode.PRACTICE) {
                                                if (isRightOpt) TapSoundManager.playCorrect()
                                                else TapSoundManager.playWrong()
                                            } else {
                                                TapSoundManager.playCurrent()
                                            }
                                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectAnswer(index, option)
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = bgColor,
                                        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (selected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.surfaceVariant
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (qType == QuestionType.MCQ) letters.getOrElse(optIdx) { "?" }
                                                    else if (optIdx == 0) "Đ" else "S",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            MathText(
                                                text = option,
                                                style = MaterialTheme.typography.bodyLarge,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showFeedback) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isCorrect) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MathText(
                                    text = if (isCorrect) "Chính xác! 🎉" else "Đáp án đúng: ${q.correctAnswer}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (q.explanation.isNotBlank()) {
                                    MathText(
                                        text = q.explanation,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Navigation footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        TapSoundManager.playCurrent()
                        onNavigateQuestion(index - 1)
                    },
                    enabled = index > 0,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Câu trước")
                }

                val canLoadMoreOnline = session.isOnlineLessonMode && questions.size < session.targetQuestionCount
                if (index < questions.lastIndex) {
                    Button(
                        onClick = {
                            TapSoundManager.playCurrent()
                            onNavigateQuestion(index + 1)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("quiz_next_button")
                    ) {
                        Text("Câu tiếp theo")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }
                } else if (canLoadMoreOnline) {
                    OutlinedButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            onSubmit()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("quiz_submit_button")
                    ) {
                        Text("Nộp bài")
                    }
                    Button(
                        onClick = {
                            TapSoundManager.playCurrent()
                            onLoadMoreOnlineQuestions()
                        },
                        enabled = !session.isLoadingMore,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("quiz_load_more_online_button")
                    ) {
                        if (session.isLoadingMore) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Đang nạp...")
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tiếp câu online (${questions.size}/${session.targetQuestionCount})", maxLines = 1)
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            TapSoundManager.playCurrent()
                            onSubmit()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("quiz_submit_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Nộp bài & Xem kết quả")
                    }
                }
            }
        }
    }

    if (showCalculatorSheet) {
        InQuizCalculatorSheet(
            mode = calculatorMode,
            onModeChange = onSelectCalculatorMode,
            onDismiss = { showCalculatorSheet = false }
        )
    }

    if (showScratchpadSheet) {
        InQuizScratchpadSheet(
            strokes = scratchStrokes,
            onDismiss = { showScratchpadSheet = false }
        )
    }
}

@Composable
fun QuizResultScreen(
    session: ActiveQuizSession,
    starredPrompts: Set<String> = emptySet(),
    hapticEnabled: Boolean = true,
    onToggleStar: (QuizQuestion) -> Unit = {},
    onRetryShuffled: () -> Unit,
    onAskAiQuestion: (QuizQuestion) -> Unit,
    onDone: () -> Unit
) {
    BackHandler(onBack = onDone)

    val haptic = LocalHapticFeedback.current
    val total = session.preparedQuestions.size.coerceAtLeast(1)
    val correctCount = session.preparedQuestions.indices.count { i ->
        session.answers[i]?.trim()?.equals(session.preparedQuestions[i].correctAnswer.trim(), ignoreCase = true) == true
    }
    val scorePct = ((correctCount.toFloat() / total.toFloat()) * 100f).toInt()

    LaunchedEffect(Unit) {
        if (scorePct >= 60) {
            TapSoundManager.playSuccessFanfare()
        } else {
            TapSoundManager.playCurrent()
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = if (scorePct >= 75) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (scorePct >= 85) "Xuất sắc! 🏆" else if (scorePct >= 60) "Làm tốt lắm! 💪" else "Cố gắng thêm chút nữa nhé! 📚",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "$scorePct%",
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Đúng $correctCount/$total câu • Thời gian: ${formatDurationSeconds(session.elapsedSeconds)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    onRetryShuffled()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Trộn làm lại")
                            }
                            Button(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    onDone()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Hoàn thành")
                            }
                        }
                    }
                }
            }

            item { SectionTitle("Chi tiết đáp án & giải thích") }

            itemsIndexed(
                items = session.preparedQuestions,
                key = { idx, q -> "res_${idx}_${q.prompt.hashCode()}" },
                contentType = { _, _ -> "result_card" }
            ) { idx, q ->
                val userAns = session.answers[idx]
                val ok = userAns?.trim()?.equals(q.correctAnswer.trim(), ignoreCase = true) == true
                val isStarred = starredPrompts.contains(q.prompt.trim().lowercase())
                AiryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Câu ${idx + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                SoftPillBadge(
                                    text = if (ok) "Đúng" else "Cần xem lại",
                                    containerColor = if (ok) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer,
                                    contentColor = if (ok) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer
                                )
                                IconButton(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleStar(q)
                                    },
                                    modifier = Modifier.testTag("result_star_button_$idx")
                                ) {
                                    Icon(
                                        imageVector = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = if (isStarred) "Bỏ gắn sao câu hỏi" else "Gắn sao câu hỏi cần ôn lại",
                                        tint = if (isStarred) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        MathText(
                            text = q.prompt,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        QuestionVisual(
                            question = q,
                            compact = true,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        MathText(
                            text = "Bạn chọn: ${userAns.orEmpty().ifBlank { "(Bỏ trống)" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ok) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                        )
                        MathText(
                            text = "Đáp án đúng: ${q.correctAnswer}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (q.explanation.isNotBlank()) {
                            MathText(
                                text = q.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                TapSoundManager.playCurrent()
                                onAskAiQuestion(q)
                            }) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Hỏi AI câu này")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizTimerBadge(
    isMockExam: Boolean,
    fallbackElapsed: Int,
    fallbackRemaining: Int,
    elapsedSecondsFlow: StateFlow<Int>?,
    remainingSecondsFlow: StateFlow<Int>?
) {
    val elapsed by elapsedSecondsFlow?.collectAsStateWithLifecycle()
        ?: androidx.compose.runtime.remember(fallbackElapsed) { androidx.compose.runtime.mutableIntStateOf(fallbackElapsed) }
    val remaining by remainingSecondsFlow?.collectAsStateWithLifecycle()
        ?: androidx.compose.runtime.remember(fallbackRemaining) { androidx.compose.runtime.mutableIntStateOf(fallbackRemaining) }

    val display = if (isMockExam) formatDurationSeconds(remaining) else formatDurationSeconds(elapsed)
    val isUrgent = isMockExam && remaining < 60
    SoftPillBadge(
        text = display,
        containerColor = if (isUrgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (isUrgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
        icon = Icons.Rounded.Timer
    )
}

@Composable
private fun LoadingQuestionsAnimatedText() {
    var dotCount by remember { mutableIntStateOf(1) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(420L)
            dotCount = if (dotCount >= 3) 1 else dotCount + 1
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Đang tải câu hỏi",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        for (i in 1..3) {
            Text(
                text = ".",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.graphicsLayer {
                    alpha = if (i <= dotCount) 1f else 0f
                }
            )
        }
    }
}

