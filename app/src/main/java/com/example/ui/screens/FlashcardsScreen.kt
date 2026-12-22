package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.FlashcardDeck
import com.example.model.FlashcardItem
import com.example.ui.components.AiryCard
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.SubjectIconBox
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.TapSoundManager
import java.util.Locale

@Composable
fun FlashcardsScreen(
    viewModel: StudyViewModel,
    initialDeck: FlashcardDeck? = null,
    onConsumeInitialDeck: () -> Unit = {}
) {
    val decks by viewModel.allDecks.collectAsStateWithLifecycle()
    var activeDeck by remember(initialDeck) { mutableStateOf(initialDeck) }
    var showCreateDialog by remember { mutableStateOf(false) }

    if (activeDeck != null) {
        val currentLatest = decks.firstOrNull { it.id == activeDeck?.id } ?: activeDeck!!
        FlashcardStudyView(
            deck = currentLatest,
            onBack = {
                activeDeck = null
                onConsumeInitialDeck()
            },
            onMarkMastered = { idx, mastered ->
                viewModel.toggleCardMastered(currentLatest, idx, mastered)
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("Flashcard thẻ nhớ", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Lật thẻ ôn nhanh công thức, từ vựng và mốc sự kiện trọng tâm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(decks, key = { it.id }) { deck ->
                val isCustom = !deck.id.startsWith("deck_")
                val masteredCount = deck.cards.count { it.mastered }
                AiryCard(
                    onClick = { activeDeck = deck },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deck_card_${deck.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SubjectIconBox(subject = deck.subject, sizeDp = 46)
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = deck.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = deck.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SoftPillBadge(
                                    text = "${deck.cards.size} thẻ",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    icon = Icons.Rounded.Style
                                )
                                if (isCustom) {
                                    SoftPillBadge(
                                        text = "Đã nhớ $masteredCount/${deck.cards.size}",
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                        if (isCustom) {
                            IconButton(onClick = { viewModel.deleteFlashcardDeck(deck.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Xóa bộ thẻ",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }

        FloatingActionButton(
            onClick = {
                TapSoundManager.playCurrent()
                showCreateDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_deck_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Tạo bộ thẻ mới")
        }
    }

    if (showCreateDialog) {
        CreateFlashcardDeckDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, subject, front, back, hint ->
                viewModel.createFlashcardDeck(
                    title = title,
                    subject = subject,
                    description = "Bộ thẻ tự tạo",
                    cards = listOf(FlashcardItem(front = front, back = back, hint = hint))
                )
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun FlashcardStudyView(
    deck: FlashcardDeck,
    onBack: () -> Unit,
    onMarkMastered: (Int, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var cardOrder by remember(deck.id, deck.cards.size) { mutableStateOf(deck.cards.indices.toList()) }
    var currentPos by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }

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

    if (cardOrder.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Bộ thẻ này chưa có nội dung.")
        }
        return
    }

    val realIdx = cardOrder[currentPos.coerceIn(0, cardOrder.lastIndex)]
    val card = deck.cards[realIdx]
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 320f),
        label = "card_flip"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = {
                    TapSoundManager.playCurrent()
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại danh sách")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(deck.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(
                        "Thẻ ${currentPos + 1}/${cardOrder.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    TapSoundManager.playCurrent()
                    cardOrder = cardOrder.shuffled()
                    currentPos = 0
                    isFlipped = false
                    showHint = false
                }) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Trộn thẻ nhớ")
                }
            }

            LinearProgressIndicator(
                progress = { (currentPos + 1).toFloat() / cardOrder.size.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(Modifier.weight(0.25f))

            // 3D Flip Card
            Surface(
                onClick = {
                    TapSoundManager.playCurrent()
                    isFlipped = !isFlipped
                },
                shape = RoundedCornerShape(28.dp),
                color = if (rotation <= 90f) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 12f * density
                    }
                    .testTag("flashcard_flip_surface")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp)
                        .graphicsLayer {
                            if (rotation > 90f) rotationY = 180f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SoftPillBadge(
                            text = if (rotation <= 90f) "Mặt trước • Bấm để lật" else "Đáp án / Định nghĩa",
                            containerColor = if (rotation <= 90f) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (rotation <= 90f) card.front else card.back,
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (showHint && rotation <= 90f && card.hint.isNotBlank()) {
                            Text(
                                text = "Gợi ý: ${card.hint}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (ttsReady) {
                                val speakText = if (rotation <= 90f) card.front else card.back
                                tts.speak(speakText, TextToSpeech.QUEUE_FLUSH, null, "fc_tts")
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomEnd)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Đọc nội dung thẻ",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (card.hint.isNotBlank()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton(onClick = { showHint = !showHint }) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (showHint) "Ẩn gợi ý" else "Xem gợi ý")
                    }
                }
            }

            Spacer(Modifier.weight(0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        TapSoundManager.playCurrent()
                        onMarkMastered(realIdx, false)
                        isFlipped = false
                        showHint = false
                        if (currentPos < cardOrder.lastIndex) currentPos++ else currentPos = 0
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cần ôn lại")
                }
                Button(
                    onClick = {
                        TapSoundManager.playCorrect()
                        onMarkMastered(realIdx, true)
                        isFlipped = false
                        showHint = false
                        if (currentPos < cardOrder.lastIndex) currentPos++ else currentPos = 0
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Đã nhớ")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilledTonalButton(
                    onClick = {
                        TapSoundManager.playCurrent()
                        if (currentPos > 0) {
                            currentPos--
                            isFlipped = false
                            showHint = false
                        }
                    },
                    enabled = currentPos > 0,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Thẻ trước")
                    Spacer(Modifier.width(4.dp))
                    Text("Trước")
                }
                FilledTonalButton(
                    onClick = {
                        TapSoundManager.playCurrent()
                        if (currentPos < cardOrder.lastIndex) {
                            currentPos++
                            isFlipped = false
                            showHint = false
                        }
                    },
                    enabled = currentPos < cardOrder.lastIndex,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Tiếp")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Thẻ tiếp")
                }
            }
        }
    }
}

@Composable
private fun CreateFlashcardDeckDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, subject: String, front: String, back: String, hint: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Toán học") }
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tạo bộ Flashcard mới") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên bộ thẻ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Môn học") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text("Mặt trước thẻ đầu tiên") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text("Mặt sau (đáp án / định nghĩa)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hint,
                    onValueChange = { hint = it },
                    label = { Text("Gợi ý (không bắt buộc)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, subject, front, back, hint) },
                enabled = title.isNotBlank() && front.isNotBlank() && back.isNotBlank()
            ) {
                Text("Tạo bộ thẻ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}
