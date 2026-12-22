package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CuratedStudyData
import com.example.model.ExamResult
import com.example.model.FlashcardDeck
import com.example.model.StudySet
import com.example.model.SubjectMeta
import com.example.ui.components.AiryCard
import com.example.ui.components.MathText
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.SubjectIconBox
import com.example.ui.components.subjectStyleFor
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.MediaAndVoiceUtils
import com.example.util.TapSoundManager

import com.example.ui.components.UserAvatarView

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: StudyViewModel,
    displayName: String,
    isGuest: Boolean,
    avatarId: String = "google",
    googlePhotoUrl: String? = null,
    localPhotoPath: String? = null,
    selectedGrade: Int?,
    onOpenGradePicker: () -> Unit,
    onOpenSubject: (SubjectMeta) -> Unit,
    onOpenStudySet: (StudySet) -> Unit,
    onOpenFlashcards: (FlashcardDeck?) -> Unit,
    onOpenScanTab: () -> Unit,
    onOpenAiTab: () -> Unit,
    onOpenChessTab: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit = {},
    starredCount: Int = 0,
    onStartStarredReview: () -> Unit = {},
    wrongCount: Int = 0,
    onStartWrongReview: () -> Unit = {},
    streakDays: Int = 0,
    studiedToday: Boolean = false,
    onOpenReferenceLibrary: () -> Unit = {},
    isOnline: Boolean = true,
    offlineCount: Int = 0,
    onOpenOfflineLibrary: () -> Unit = {},
    onOpenWebPortal: () -> Unit = {},
    unreadNotificationCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenFriends: () -> Unit = {}
) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val userStudySets by viewModel.userStudySets.collectAsStateWithLifecycle()
    val examResults by viewModel.examResults.collectAsStateWithLifecycle()
    val allDecks by viewModel.allDecks.collectAsStateWithLifecycle()

    val avgScore = remember(examResults) {
        if (examResults.isEmpty()) 0 else examResults.map { it.score }.average().toInt()
    }
    val recentResults = remember(examResults) { examResults.take(4) }
    val allSubjects = CuratedStudyData.subjects
    val gridPairs = remember(allSubjects) {
        allSubjects.dropLast(if (allSubjects.size % 2 == 1) 1 else 0).chunked(2)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Greeting Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGuest) "Chào bạn 👋" else "Chào $displayName 👋",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            itemVerticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SoftPillBadge(
                                text = if (isGuest) "Khách • Tạm lưu" else "Đã đồng bộ Google",
                                containerColor = if (isGuest) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = if (isGuest) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                icon = if (isGuest) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone
                            )
                            SoftPillBadge(
                                text = if (streakDays > 0) "Chuỗi $streakDays ngày" else if (studiedToday) "Đã học hôm nay" else "Chưa học hôm nay",
                                containerColor = if (streakDays > 0) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (streakDays > 0) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                icon = Icons.Rounded.LocalFireDepartment
                            )
                            AssistChip(
                                onClick = onOpenGradePicker,
                                label = {
                                    Text(
                                        text = "Lớp ${selectedGrade ?: "--"} • Đổi",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.School,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = "Đổi lớp học",
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    leadingIconContentColor = MaterialTheme.colorScheme.primary,
                                    trailingIconContentColor = MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("change_grade_chip")
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onOpenNotifications()
                            },
                            modifier = Modifier.testTag("open_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationCount > 0) {
                                        Badge {
                                            Text(
                                                text = if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString()
                                            )
                                        }
                                    }
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = "Thông báo",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onOpenFriends()
                            },
                            modifier = Modifier.testTag("open_friends_header_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = "Bạn bè",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onOpenSettings()
                            },
                            modifier = Modifier.testTag("open_settings_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Cài đặt",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onOpenProfile()
                            },
                            modifier = Modifier.testTag("open_profile_button")
                        ) {
                            UserAvatarView(
                                displayName = displayName,
                                avatarId = avatarId,
                                googlePhotoUrl = googlePhotoUrl,
                                localPhotoPath = localPhotoPath,
                                size = 40.dp,
                                showOnlineBadge = true,
                                isOnline = isOnline && !isGuest
                            )
                        }
                    }
                }
            }

            // Live Offline Banner when no Wi-Fi / mobile internet
            if (!isOnline) {
                item {
                    AiryCard(
                        onClick = onOpenOfflineLibrary,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_offline_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = "Đang ngoại tuyến",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Đang không có mạng / Wi-Fi",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Chạm để mở $offlineCount bài đã tải sẵn Offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Mở Kho Offline",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Airy Hero Banner with quick CTA
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_home_banner_1797840778734),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Hôm nay bạn muốn ôn gì?",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatMiniChip(
                                    label = "Lần luyện",
                                    value = examResults.size.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniChip(
                                    label = "Điểm TB",
                                    value = if (examResults.isEmpty()) "—" else "$avgScore%",
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniChip(
                                    label = "Bộ thẻ",
                                    value = allDecks.size.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onOpenScanTab,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_scan_cta")
                                ) {
                                    Icon(
                                        Icons.Rounded.DocumentScanner,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Quét đề cương", maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = onOpenAiTab,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_ai_cta")
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Hỏi gia sư AI", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Unified Content Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("content_search_input"),
                    placeholder = {
                        Text(
                            "Tìm tên môn, bài học, câu hỏi, thẻ nhớ...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Tìm kiếm nội dung"
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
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

            // Shortcut cards (Web, Starred, Wrong, Reference, Offline, Friends, Chess)
            // have been consolidated cleanly inside the draggable circular Menu & Account Menu.

            // Search Results Mode vs Default Dashboard
            if (searchQuery.isNotBlank()) {
                val hasAny = searchResults.subjects.isNotEmpty() ||
                    searchResults.studySets.isNotEmpty() ||
                    searchResults.questions.isNotEmpty() ||
                    searchResults.decks.isNotEmpty() ||
                    searchResults.externalResources.isNotEmpty()

                if (!hasAny) {
                    item {
                        AiryCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    "Chưa thấy nội dung khớp trong app",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                FilledTonalButton(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        onOpenAiTab()
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Hỏi gia sư AI ngay")
                                }
                            }
                        }
                    }
                } else {
                    if (searchResults.subjects.isNotEmpty()) {
                        item(contentType = "section_title") { SectionTitle("Môn học khớp") }
                        items(searchResults.subjects, key = { "sub_${it.id}" }, contentType = { "subject_row" }) { subject ->
                            SubjectListRow(subject = subject, onClick = { onOpenSubject(subject) })
                        }
                    }
                    if (searchResults.studySets.isNotEmpty()) {
                        item(contentType = "section_title") { SectionTitle("Bộ đề khớp") }
                        items(searchResults.studySets, key = { "set_${it.id}" }, contentType = { "study_set" }) { set ->
                            StudySetCard(set = set, onClick = { onOpenStudySet(set) })
                        }
                    }
                    if (searchResults.questions.isNotEmpty()) {
                        item(contentType = "section_title") { SectionTitle("Câu hỏi khớp (${searchResults.questions.size})") }
                        items(searchResults.questions, key = { (s, q) -> "q_${s.id}_${q.prompt.hashCode()}" }, contentType = { "question_match" }) { (set, q) ->
                            AiryCard(
                                onClick = { onOpenStudySet(set) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SoftPillBadge(
                                            text = set.subject,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        if (q.lessonTag.isNotBlank()) {
                                            SoftPillBadge(
                                                text = q.lessonTag,
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    MathText(
                                        text = q.prompt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    if (searchResults.decks.isNotEmpty()) {
                        item { SectionTitle("Flashcard khớp") }
                        items(searchResults.decks, key = { "deck_${it.id}" }) { deck ->
                            AiryCard(
                                onClick = { onOpenFlashcards(deck) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Style, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(deck.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text("${deck.subject} • ${deck.cards.size} thẻ nhớ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    if (searchResults.externalResources.isNotEmpty()) {
                        item { SectionTitle("Nguồn đề bên ngoài") }
                        items(searchResults.externalResources, key = { "ext_${it.id}" }) { res ->
                            AiryCard(
                                onClick = { MediaAndVoiceUtils.openUrl(context, res.url) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            SoftPillBadge(
                                                text = res.provider,
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            SoftPillBadge(
                                                text = res.level,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(res.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(res.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                    }
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Mở nguồn", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            } else {
                // Subject Grid (7 subjects: 3 rows of 2 + 1 full-width featured card)
                item {
                    SectionTitle(
                        title = "Chọn môn ôn tập",
                        subtitle = "Lớp ${selectedGrade ?: "--"} • Đủ 7 môn đã đồng bộ đề luyện & thi thử"
                    )
                }

                items(
                    items = gridPairs,
                    key = { pair -> "grid_${pair.joinToString("_") { it.id }}" },
                    contentType = { "subject_grid_row" }
                ) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { subject ->
                            SubjectGridCard(
                                subject = subject,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    onOpenSubject(subject)
                                }
                            )
                        }
                    }
                }
                if (allSubjects.size % 2 == 1) {
                    val lastSubject = allSubjects.last()
                    item(key = "featured_${lastSubject.id}", contentType = "subject_featured") {
                        SubjectFeaturedCard(
                            subject = lastSubject,
                            onClick = { onOpenSubject(lastSubject) }
                        )
                    }
                }

                // User's custom / AI-scanned study sets
                if (userStudySets.isNotEmpty()) {
                    item(contentType = "section_title") {
                        SectionTitle(
                            title = if (isGuest) "Bộ đề tạm (Phiên khách)" else "Bộ đề của bạn (${userStudySets.size})",
                            subtitle = "Các bộ đề bạn đã tạo hoặc quét từ ảnh đề cương"
                        )
                    }
                    items(userStudySets, key = { "uset_${it.id}" }, contentType = { "user_set" }) { set ->
                        StudySetCard(
                            set = set,
                            onClick = { onOpenStudySet(set) },
                            onDelete = { viewModel.deleteStudySet(set.id) }
                        )
                    }
                }

                // Recent Exam Results
                if (recentResults.isNotEmpty()) {
                    item(contentType = "section_title") {
                        SectionTitle("Kết quả gần đây")
                    }
                    items(recentResults, key = { "res_${it.id}" }, contentType = { "recent_result" }) { res ->
                        RecentResultRow(res)
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun StatMiniChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SectionTitle(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SubjectGridCard(
    subject: SubjectMeta,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val style = subjectStyleFor(subject.name)
    AiryCard(
        onClick = onClick,
        modifier = modifier.testTag("subject_card_${subject.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(style.bg)
            ) {
                Image(
                    painter = painterResource(id = subject.imageRes),
                    contentDescription = "Hình minh họa môn ${subject.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    SoftPillBadge(
                        text = subject.tag,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = style.fg
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = subject.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = subject.shortDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SubjectFeaturedCard(
    subject: SubjectMeta,
    onClick: () -> Unit
) {
    val style = subjectStyleFor(subject.name)
    AiryCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subject_card_${subject.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = subject.imageRes),
                contentDescription = "Hình minh họa môn ${subject.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(132.dp)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(style.bg)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SoftPillBadge(
                    text = subject.tag,
                    containerColor = style.bg,
                    contentColor = style.fg
                )
                Text(
                    text = subject.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = subject.shortDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Mở môn ${subject.name}",
                tint = style.fg
            )
        }
    }
}

@Composable
private fun SubjectListRow(subject: SubjectMeta, onClick: () -> Unit) {
    AiryCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SubjectIconBox(subject.name)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(subject.name, style = MaterialTheme.typography.titleMedium)
                Text(subject.shortDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
fun StudySetCard(
    set: StudySet,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    AiryCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SubjectIconBox(subject = set.subject, sizeDp = 44)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = set.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftPillBadge(
                        text = "${set.questions.size} câu",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        icon = Icons.Rounded.Quiz
                    )
                    SoftPillBadge(
                        text = set.sourceLabel,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Xóa bộ đề",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentResultRow(res: ExamResult) {
    val isHigh = res.score >= 80
    AiryCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = res.setTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${res.subject} • ${res.resolvedMode().label} • ${res.correctCount}/${res.totalCount} câu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            SoftPillBadge(
                text = "${res.score}%",
                containerColor = if (isHigh) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                contentColor = if (isHigh) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}
