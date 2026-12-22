package com.example.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Forward
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.AiModelOption
import com.example.data.FriendshipRecord
import com.example.data.PublicUserProfile
import com.example.data.StreakIntimacyHelper
import com.example.ui.components.AiryCard
import com.example.ui.components.CampfireStreakOverlay
import com.example.ui.components.CompactStreakPill
import com.example.ui.components.IntimacyHeartsCard
import com.example.ui.components.RichAiContent
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.UserAvatarView
import com.example.util.MediaAndVoiceUtils
import com.example.util.TapSoundManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_EMOJIS = listOf("❤️", "👍", "😂", "🔥", "✨", "🎉", "😎", "💯", "🚀", "👏", "🙏", "⭐", "🥰", "🤝", "📚", "🎯")
private val REACTION_EMOJIS = listOf("❤️", "😂", "😮", "😢", "😡", "👍", "🔥")
private val GEMINI_MENTION_MODELS = listOf(
    AiModelOption.HYDROGEN,
    AiModelOption.FLASH,
    AiModelOption.FLASH_LITE
)
private val QUICK_GIFS = listOf(
    "Chúc mừng" to "https://media.giphy.com/media/3o7TKSjRrfIPjeiDoY/giphy.gif",
    "Cố lên!" to "https://media.giphy.com/media/l3q2XhfQ8oCkm1Ts4/giphy.gif",
    "Xuất sắc" to "https://media.giphy.com/media/26u4cqiYI30juCOGY/giphy.gif"
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    directoryUsers: List<PublicUserProfile> = emptyList(),
    isGuest: Boolean,
    onBack: () -> Unit = {},
    onOpenFriendsCenter: () -> Unit,
    onOpenChessRoom: (String) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    val friends by viewModel.friends.collectAsStateWithLifecycle()
    val selectedFriend by viewModel.selectedFriend.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isFriendTyping by viewModel.isFriendTyping.collectAsStateWithLifecycle()
    val isAiReplying by viewModel.isAiReplying.collectAsStateWithLifecycle()
    val aiReplyingModelName by viewModel.aiReplyingModelName.collectAsStateWithLifecycle()
    val isUploadingMedia by viewModel.isUploadingMedia.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val campfireCelebration by viewModel.campfireCelebration.collectAsStateWithLifecycle()
    val directoryMap = remember(directoryUsers) { directoryUsers.associateBy { it.userId } }

    val visibleMessages = remember(messages, viewModel.currentUserId) {
        val uid = viewModel.currentUserId
        if (uid == null) messages else messages.filterNot { uid in it.deletedFor }
    }

    LaunchedEffect(Unit) {
        StickerDownloadManager.ensureInitialized(context)
        viewModel.attachCacheContext(context)
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.consumeStatusMessage()
        }
    }

    val textFieldState = rememberTextFieldState()
    val textInput = textFieldState.text.toString()
    var isComposerFocused by remember { mutableStateOf(false) }
    var showAttachmentMenu by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var showStickerPicker by remember { mutableStateOf(false) }
    var showGifPicker by remember { mutableStateOf(false) }
    var showAiMentionMenu by remember { mutableStateOf(false) }
    var preferredStickerPackId by remember { mutableStateOf("frog_meme") }
    var inspectedFriend by remember { mutableStateOf<FriendshipRecord?>(null) }
    var friendToRemove by remember { mutableStateOf<FriendshipRecord?>(null) }
    var showIncomingStreakDialog by remember { mutableStateOf(false) }
    var actionTargetMessage by remember { mutableStateOf<DirectMessageItem?>(null) }
    var recallConfirmMessage by remember { mutableStateOf<DirectMessageItem?>(null) }
    var forwardTargetMessage by remember { mutableStateOf<DirectMessageItem?>(null) }

    val listState = rememberLazyListState()

    LaunchedEffect(textInput) {
        viewModel.onComposerTextChanged(textInput)
    }

    val receiveContentListener = remember(context, viewModel) {
        ReceiveContentListener { transferableContent ->
            if (!transferableContent.hasMediaType(MediaType.Image)) {
                return@ReceiveContentListener transferableContent
            }
            val clipDescription = transferableContent.clipEntry.clipData.description
            val fallbackMime = if (clipDescription != null && clipDescription.mimeTypeCount > 0) {
                clipDescription.getMimeType(0)
            } else {
                null
            }
            transferableContent.consume { item ->
                val uri = item.uri ?: return@consume false
                val resolvedMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
                    ?: fallbackMime
                val openedStream = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
                if (openedStream == null) {
                    Toast.makeText(
                        context,
                        "Không đọc được GIF/ảnh từ bàn phím.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@consume true
                }
                TapSoundManager.playCurrent()
                showEmojiPicker = false
                showStickerPicker = false
                showGifPicker = false
                showAiMentionMenu = false
                showAttachmentMenu = false
                scope.launch {
                    val saved = StickerDownloadManager.saveKeyboardMediaStream(
                        context = context,
                        inputStream = openedStream,
                        mimeType = resolvedMime
                    )
                    saved.onSuccess { media ->
                        viewModel.sendSharedKeyboardMedia(media)
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.message ?: "Không gửi được GIF từ bàn phím.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                true
            }
        }
    }

    val showMentionSuggestions = showAiMentionMenu || textInput.endsWith("@") ||
        Regex("@[a-zA-Z]*$").containsMatchIn(textInput)

    BackHandler {
        if (selectedFriend != null) {
            viewModel.selectFriend(null)
        } else {
            onBack()
        }
    }

    // Real zero-permission Photo & Video pickers
    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.sendMessage("Đã gửi một hình ảnh", type = "PHOTO", mediaUrl = uri.toString())
            showAttachmentMenu = false
        }
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.sendMessage("Đã gửi một video học tập", type = "VIDEO", mediaUrl = uri.toString())
            showAttachmentMenu = false
        }
    }

    LaunchedEffect(messages.size, isImeVisible, isFriendTyping, isAiReplying) {
        if (messages.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(messages.size - 1) }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // High-polish Top Header with fixed weight so yellow button never wraps vertically
        Surface(
            tonalElevation = 3.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeFriend = selectedFriend
                if (activeFriend != null) {
                    val pub = directoryMap[activeFriend.friendUid]
                    val online = pub?.isOnline ?: false
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                viewModel.selectFriend(null)
                            },
                            modifier = Modifier.testTag("chat_back_to_friends_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Trở lại danh sách bạn",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { inspectedFriend = activeFriend }
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                        ) {
                            UserAvatarView(
                                displayName = activeFriend.friendName,
                                avatarId = pub?.avatarId ?: "google",
                                googlePhotoUrl = pub?.photoUrl?.takeIf { it.isNotBlank() },
                                size = 40.dp,
                                showOnlineBadge = true,
                                isOnline = online
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = activeFriend.friendName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    CompactStreakPill(
                                        streakDays = StreakIntimacyHelper.effectiveStreakCount(activeFriend),
                                        intimacyPoints = activeFriend.intimacyPoints,
                                        streakStatus = activeFriend.streakStatus
                                    )
                                }
                                Text(
                                    text = if (online) "Đang hoạt động" else "Ngoại tuyến",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (online) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onBack()
                            },
                            modifier = Modifier.testTag("chat_screen_back_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Trò chuyện",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Nhắn tin, media & mời cờ vua",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                FilledTonalButton(
                    onClick = {
                        TapSoundManager.playCurrent()
                        onOpenFriendsCenter()
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("chat_open_friends_btn")
                ) {
                    Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Bạn (${friends.size})",
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        if (isGuest) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                AiryCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.widthIn(max = 460.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Tính năng yêu cầu đăng nhập",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Vui lòng đăng nhập tài khoản Google để trò chuyện, gửi ảnh/video và thách đấu cờ vua cùng bạn bè.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (selectedFriend == null) {
            if (friends.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.widthIn(max = 360.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )
                        Text("Chưa có bạn bè nào", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Hãy thêm bạn bè bằng mã kết bạn để bắt đầu nhắn tin và đấu cờ vua!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onOpenFriendsCenter()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tìm và Thêm bạn", maxLines = 1)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "Chọn bạn bè để bắt đầu trò chuyện:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    items(friends, key = { it.friendUid }) { friend ->
                        val pub = directoryMap[friend.friendUid]
                        val online = pub?.isOnline ?: false
                        AiryCard(
                            onClick = {
                                TapSoundManager.playCurrent()
                                viewModel.selectFriend(friend)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("friend_chat_item_${friend.friendUid}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                UserAvatarView(
                                    displayName = friend.friendName,
                                    avatarId = pub?.avatarId ?: "google",
                                    googlePhotoUrl = pub?.photoUrl?.takeIf { it.isNotBlank() },
                                    size = 50.dp,
                                    showOnlineBadge = true,
                                    isOnline = online
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = friend.friendName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (online) "Online" else "Offline",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (online) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        CompactStreakPill(
                                            streakDays = StreakIntimacyHelper.effectiveStreakCount(friend),
                                            intimacyPoints = friend.intimacyPoints,
                                            streakStatus = friend.streakStatus
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        friendToRemove = friend
                                    },
                                    modifier = Modifier.testTag("chat_unfriend_btn_${friend.friendUid}")
                                ) {
                                    Icon(
                                        Icons.Rounded.PersonRemove,
                                        contentDescription = "Xoá kết bạn",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        viewModel.selectFriend(friend)
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Nhắn tin",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Active conversation
            val activeFriend = selectedFriend!!
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.background,
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                )
                            )
                        ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (visibleMessages.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                SoftPillBadge(
                                    text = "Gửi lời chào tới ${activeFriend.friendName} 👋",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    items(visibleMessages, key = { it.id }) { msg ->
                        val isAiReply = msg.type == "AI_REPLY" || msg.senderId.startsWith("ai_gemini_")
                        val isMe = !isAiReply && msg.senderId != activeFriend.friendUid
                        val pub = directoryMap[msg.senderId]
                        ChatBubble(
                            message = msg,
                            isMe = isMe,
                            isAiReply = isAiReply,
                            myUid = viewModel.currentUserId,
                            friendAvatarId = pub?.avatarId ?: "google",
                            friendPhotoUrl = pub?.photoUrl?.takeIf { it.isNotBlank() },
                            onJoinGame = { roomCode ->
                                if (roomCode.isNotBlank()) onOpenChessRoom(roomCode)
                            },
                            onOpenMedia = { url ->
                                if (url.startsWith("http")) MediaAndVoiceUtils.openUrl(context, url)
                            },
                            onToggleReaction = { emoji ->
                                viewModel.toggleReaction(msg.id, emoji)
                            },
                            onOpenStickerPack = { packId ->
                                preferredStickerPackId = packId.ifBlank { "frog_meme" }
                                showStickerPicker = true
                                showEmojiPicker = false
                                showGifPicker = false
                                showAttachmentMenu = false
                            },
                            onLoadSharedMedia = { mediaUrl ->
                                viewModel.resolveSharedMediaFile(context, mediaUrl)
                            },
                            onLongPress = {
                                actionTargetMessage = msg
                            }
                        )
                    }
                }

                // Real-time Typing / Uploading Indicator (Friend, Tagged @Gemini AI, or GIF upload)
                AnimatedVisibility(
                    visible = isFriendTyping || isAiReplying || isUploadingMedia,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val typingText = when {
                        isUploadingMedia -> "Đang gửi GIF"
                        isAiReplying -> "${aiReplyingModelName.ifBlank { "Gemini" }} đang trả lời"
                        else -> "${activeFriend.friendName} đang soạn tin"
                    }
                    TypingStatusPill(
                        label = typingText,
                        isAi = isAiReplying,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                // @Gemini Mention Autocomplete Bar
                AnimatedVisibility(
                    visible = showMentionSuggestions,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        tonalElevation = 4.dp,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(GEMINI_MENTION_MODELS, key = { it.id }) { model ->
                                FilledTonalButton(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        val cleaned = textInput.replace(Regex("@[a-zA-Z]*$"), "").trimEnd()
                                        val mention = "@${model.displayName}"
                                        val updated = if (cleaned.isEmpty()) "$mention " else "$cleaned $mention "
                                        textFieldState.edit {
                                            replace(0, length, updated)
                                        }
                                        showAiMentionMenu = false
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("chat_mention_${model.name.lowercase()}")
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("@${model.displayName}", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // Quick Pickers
                AnimatedVisibility(
                    visible = showEmojiPicker,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(QUICK_EMOJIS) { emoji ->
                                OutlinedButton(
                                    onClick = {
                                        TapSoundManager.playCurrent()
                                        viewModel.sendMessage(emoji, type = "EMOJI")
                                        showEmojiPicker = false
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(emoji, fontSize = 20.sp)
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showStickerPicker,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    StickerPackPickerPanel(
                        initialPackId = preferredStickerPackId,
                        onSelectSticker = { sticker ->
                            viewModel.sendSticker(sticker)
                            showStickerPicker = false
                        },
                        onClose = { showStickerPicker = false }
                    )
                }

                AnimatedVisibility(
                    visible = showGifPicker,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Mẹo: Bạn có thể chọn GIF trực tiếp từ bàn phím (Gboard, Samsung Keyboard...)!",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(QUICK_GIFS) { (label, url) ->
                                    Surface(
                                        onClick = {
                                            TapSoundManager.playCurrent()
                                            viewModel.sendMessage(label, type = "GIF", mediaUrl = url)
                                            showGifPicker = false
                                            showAttachmentMenu = false
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            AsyncImage(
                                                model = url,
                                                imageLoader = remember(context) { StickerDownloadManager.imageLoader(context) },
                                                contentDescription = label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(width = 96.dp, height = 64.dp)
                                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showAttachmentMenu,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        tonalElevation = 4.dp,
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            AttachmentAction(
                                icon = Icons.Rounded.Image,
                                label = "Ảnh",
                                tint = MaterialTheme.colorScheme.primary
                            ) {
                                pickImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            AttachmentAction(
                                icon = Icons.Rounded.VideoLibrary,
                                label = "Video",
                                tint = MaterialTheme.colorScheme.secondary
                            ) {
                                pickVideoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            }
                            AttachmentAction(
                                icon = Icons.Rounded.Gif,
                                label = "GIF",
                                tint = MaterialTheme.colorScheme.tertiary
                            ) {
                                showGifPicker = !showGifPicker
                                showEmojiPicker = false
                                showStickerPicker = false
                                showAttachmentMenu = false
                            }
                            AttachmentAction(
                                icon = Icons.Rounded.SportsEsports,
                                label = "Cờ vua",
                                tint = MaterialTheme.colorScheme.primary
                            ) {
                                val roomCode = "CL${(1000..9999).random()}"
                                viewModel.sendGameInvite(roomCode)
                                showAttachmentMenu = false
                                Toast.makeText(context, "Đã gửi lời mời đấu cờ vua!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                // Bottom Composer (always above keyboard)
                Surface(
                    tonalElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                showAttachmentMenu = !showAttachmentMenu
                                showEmojiPicker = false
                                showStickerPicker = false
                                showGifPicker = false
                            }
                        ) {
                            Icon(Icons.Rounded.AddCircle, contentDescription = "Đính kèm", tint = MaterialTheme.colorScheme.primary)
                        }
                        if (!isImeVisible) {
                            val activeStreakStatus = selectedFriend?.streakStatus ?: "NONE"
                            val isIncomingStreak = activeStreakStatus == "PENDING" &&
                                selectedFriend?.streakRequesterUid != null &&
                                selectedFriend?.streakRequesterUid != viewModel.currentUserId &&
                                selectedFriend?.streakRequesterUid?.isNotBlank() == true
                            val streakIconTint = when (activeStreakStatus) {
                                "ACTIVE" -> Color(0xFFFF6B00)
                                "PENDING" -> Color(0xFFF59E0B)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            IconButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    showEmojiPicker = false
                                    showStickerPicker = false
                                    showGifPicker = false
                                    showAttachmentMenu = false
                                    showAiMentionMenu = false
                                    if (isIncomingStreak) {
                                        showIncomingStreakDialog = true
                                    } else {
                                        viewModel.sendStreakRequest()
                                    }
                                },
                                modifier = Modifier.testTag("chat_send_streak_button")
                            ) {
                                Icon(
                                    Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Gửi chuỗi lửa nhắn tin",
                                    tint = streakIconTint
                                )
                            }
                            IconButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    showEmojiPicker = !showEmojiPicker
                                    showStickerPicker = false
                                    showGifPicker = false
                                    showAttachmentMenu = false
                                    showAiMentionMenu = false
                                }
                            ) {
                                Icon(Icons.Rounded.EmojiEmotions, contentDescription = "Emoji", tint = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    showStickerPicker = !showStickerPicker
                                    showEmojiPicker = false
                                    showGifPicker = false
                                    showAttachmentMenu = false
                                    showAiMentionMenu = false
                                },
                                modifier = Modifier.testTag("chat_open_stickers_button")
                            ) {
                                Icon(Icons.Rounded.StickyNote2, contentDescription = "Sticker", tint = MaterialTheme.colorScheme.tertiary)
                            }
                        }

                        BasicTextField(
                            state = textFieldState,
                            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 4),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorator = { innerTextField ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp, max = 120.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                        .border(
                                            width = if (isComposerFocused) 1.5.dp else 1.dp,
                                            color = if (isComposerFocused) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(24.dp)
                                        )
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (textInput.isEmpty()) {
                                        Text(
                                            text = "Nhắn tin, GIF bàn phím hoặc @Gemini...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { isComposerFocused = it.isFocused }
                                .contentReceiver(receiveContentListener)
                                .testTag("chat_input_field")
                        )

                        FilledIconButton(
                            onClick = {
                                if (textInput.isNotBlank()) {
                                    TapSoundManager.playCurrent()
                                    viewModel.sendMessage(textInput.trim())
                                    textFieldState.edit {
                                        replace(0, length, "")
                                    }
                                    showEmojiPicker = false
                                    showStickerPicker = false
                                    showGifPicker = false
                                    showAiMentionMenu = false
                                }
                            },
                            enabled = textInput.isNotBlank(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gửi")
                        }
                    }
                }
            }
        }
    }

    CampfireStreakOverlay(
        celebration = campfireCelebration,
        onDismiss = viewModel::dismissCampfireCelebration
    )
    }

    inspectedFriend?.let { fr ->
        val pub = directoryMap[fr.friendUid]
        val online = pub?.isOnline ?: false
        AlertDialog(
            onDismissRequest = { inspectedFriend = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UserAvatarView(
                        displayName = fr.friendName,
                        avatarId = pub?.avatarId ?: "google",
                        googlePhotoUrl = pub?.photoUrl?.takeIf { it.isNotBlank() },
                        size = 48.dp,
                        showOnlineBadge = true,
                        isOnline = online
                    )
                    Column {
                        Text(fr.friendName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (online) "● Đang hoạt động" else "● Ngoại tuyến",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (online) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Mã kết bạn: ${fr.friendCode}", style = MaterialTheme.typography.bodyMedium)
                    Text("Khối lớp: Lớp ${pub?.grade ?: "--"}", style = MaterialTheme.typography.bodyMedium)
                    IntimacyHeartsCard(
                        points = fr.intimacyPoints,
                        streakDays = StreakIntimacyHelper.effectiveStreakCount(fr),
                        streakStatus = fr.streakStatus,
                        todayMessages = StreakIntimacyHelper.todayMessageProgress(fr),
                        isLitToday = StreakIntimacyHelper.isLitToday(fr),
                        title = "Chuỗi & Độ thân mật của hai bạn"
                    )
                    OutlinedButton(
                        onClick = {
                            inspectedFriend = null
                            friendToRemove = fr
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("chat_detail_unfriend_btn_${fr.friendUid}")
                    ) {
                        Icon(
                            Icons.Rounded.PersonRemove,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Xoá kết bạn", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val roomCode = "CL${(1000..9999).random()}"
                        viewModel.sendGameInvite(roomCode)
                        inspectedFriend = null
                        Toast.makeText(context, "Đã gửi lời mời đấu cờ vua!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Mời đấu cờ vua")
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedFriend = null }) { Text("Đóng") }
            }
        )
    }

    friendToRemove?.let { fr ->
        AlertDialog(
            onDismissRequest = { friendToRemove = null },
            icon = {
                Icon(
                    Icons.Rounded.PersonRemove,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Xoá kết bạn?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Bạn có chắc chắn muốn xoá kết bạn với ${fr.friendName}? Hai bạn sẽ không còn thấy nhau trong danh sách bạn bè và có thể kết bạn lại bất kỳ lúc nào bằng mã kết bạn.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.removeFriend(fr)
                        friendToRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("chat_confirm_unfriend_btn")
                ) {
                    Text("Xoá kết bạn")
                }
            },
            dismissButton = {
                TextButton(onClick = { friendToRemove = null }) { Text("Huỷ") }
            }
        )
    }

    if (showIncomingStreakDialog && selectedFriend != null) {
        val fr = selectedFriend!!
        AlertDialog(
            onDismissRequest = { showIncomingStreakDialog = false },
            icon = {
                Icon(
                    Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = Color(0xFFFF6B00)
                )
            },
            title = { Text("Lời mời chuỗi lửa 🔥", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${fr.friendName} muốn bật chuỗi nhắn tin hằng ngày cùng bạn. Cứ nhắn ${StreakIntimacyHelper.DAILY_MESSAGE_TARGET} tin mỗi ngày là lửa trại sẽ bùng cháy và tăng độ thân mật!",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.respondToIncomingStreak(true)
                        showIncomingStreakDialog = false
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Đồng ý")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.respondToIncomingStreak(false)
                        showIncomingStreakDialog = false
                    }
                ) {
                    Text("Từ chối")
                }
            }
        )
    }

    // Zalo-style long-press message action sheet
    actionTargetMessage?.let { target ->
        val isAi = target.type == "AI_REPLY" || target.senderId.startsWith("ai_gemini_")
        val isMine = !isAi && target.senderId == viewModel.currentUserId
        MessageLongPressSheet(
            message = target,
            isMe = isMine,
            myUid = viewModel.currentUserId,
            onDismiss = { actionTargetMessage = null },
            onReact = { emoji ->
                viewModel.toggleReaction(target.id, emoji)
                actionTargetMessage = null
            },
            onCopy = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val textToCopy = target.text.ifBlank {
                    when (target.type) {
                        "GIF" -> "[GIF]"
                        "PHOTO" -> "[Hình ảnh]"
                        "VIDEO" -> "[Video]"
                        else -> ""
                    }
                }
                if (textToCopy.isNotBlank()) {
                    cm?.setPrimaryClip(ClipData.newPlainText("Message", textToCopy))
                    Toast.makeText(context, "Đã sao chép tin nhắn", Toast.LENGTH_SHORT).show()
                }
                actionTargetMessage = null
            },
            onForward = {
                actionTargetMessage = null
                forwardTargetMessage = target
            },
            onRecall = {
                actionTargetMessage = null
                recallConfirmMessage = target
            },
            onDeleteForMe = {
                viewModel.deleteMessageForMe(target)
                actionTargetMessage = null
            }
        )
    }

    // Confirmation before recalling a message for BOTH users
    recallConfirmMessage?.let { target ->
        AlertDialog(
            onDismissRequest = { recallConfirmMessage = null },
            icon = {
                Icon(Icons.Rounded.Undo, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
            title = { Text("Thu hồi tin nhắn?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Tin nhắn này sẽ bị thu hồi trên cả máy của bạn và ${selectedFriend?.friendName ?: "bạn bè"}. Nội dung gốc không thể khôi phục.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.recallMessage(target)
                        recallConfirmMessage = null
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Thu hồi cho cả hai")
                }
            },
            dismissButton = {
                TextButton(onClick = { recallConfirmMessage = null }) { Text("Huỷ") }
            }
        )
    }

    // Forward / Share message to other friends
    forwardTargetMessage?.let { target ->
        ForwardMessageDialog(
            message = target,
            friends = friends,
            directoryMap = directoryMap,
            onDismiss = { forwardTargetMessage = null },
            onSend = { chosenFriends ->
                viewModel.forwardMessageToFriends(context, target, chosenFriends)
                forwardTargetMessage = null
            }
        )
    }
}

@Composable
private fun AttachmentAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun TypingStatusPill(
    label: String,
    isAi: Boolean,
    modifier: Modifier = Modifier
) {
    var dotCount by remember { mutableIntStateOf(1) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(420L)
            dotCount = if (dotCount >= 3) 1 else dotCount + 1
        }
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isAi) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (isAi) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = if (isAi) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            for (i in 1..3) {
                Text(
                    text = ".",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isAi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer {
                        alpha = if (i <= dotCount) 1f else 0f
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatBubble(
    message: DirectMessageItem,
    isMe: Boolean,
    isAiReply: Boolean = false,
    myUid: String? = null,
    friendAvatarId: String = "google",
    friendPhotoUrl: String? = null,
    onJoinGame: (String) -> Unit,
    onOpenMedia: (String) -> Unit = {},
    onToggleReaction: (String) -> Unit = {},
    onOpenStickerPack: (String) -> Unit = {},
    onLoadSharedMedia: suspend (String) -> File? = { null },
    onLongPress: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var bookExpanded by remember(message.id) { mutableStateOf(false) }

    val pageFlip by animateFloatAsState(
        targetValue = if (bookExpanded) 0f else -12f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "chat_book_flip"
    )
    val pageScale by animateFloatAsState(
        targetValue = if (bookExpanded) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "chat_book_scale"
    )

    val timeLabel = remember(message.timestampMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestampMillis))
    }

    val bubbleColor = when {
        message.recalled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        isAiReply -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
        isMe -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val textColor = when {
        message.recalled -> MaterialTheme.colorScheme.onSurfaceVariant
        isAiReply -> MaterialTheme.colorScheme.onTertiaryContainer
        isMe -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    val groupedReactions = remember(message.reactions, message.recalled) {
        if (message.recalled) emptyList()
        else message.reactions.values.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
    }
    val myReaction = if (message.recalled) null else myUid?.let { message.reactions[it] }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isMe) {
                if (isAiReply) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "Gemini AI",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    UserAvatarView(
                        displayName = message.senderName,
                        avatarId = friendAvatarId,
                        googlePhotoUrl = friendPhotoUrl,
                        size = 28.dp
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 20.dp,
                    bottomStart = if (isMe) 20.dp else 4.dp,
                    bottomEnd = if (isMe) 4.dp else 20.dp
                ),
                color = bubbleColor,
                tonalElevation = if (message.recalled) 0.dp else if (isMe) 2.dp else 3.dp,
                shadowElevation = if (!message.recalled && bookExpanded) 6.dp else if (message.recalled) 0.dp else 1.dp,
                border = when {
                    message.recalled -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
                    isAiReply -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    isMe -> null
                    else -> BorderStroke(
                        width = if (bookExpanded) 1.5.dp else 1.dp,
                        color = if (bookExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                },
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .graphicsLayer {
                        if (!message.recalled) {
                            transformOrigin = TransformOrigin(if (isMe) 1f else 0f, 0.5f)
                            rotationY = if (bookExpanded) 0f else if (isMe) -pageFlip * 0.16f else pageFlip * 0.16f
                            scaleX = pageScale
                            scaleY = pageScale
                            cameraDistance = 12f * density
                        }
                    }
                    .clip(
                        RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = if (isMe) 20.dp else 4.dp,
                            bottomEnd = if (isMe) 4.dp else 20.dp
                        )
                    )
                    .combinedClickable(
                        onClick = {
                            if (!message.recalled) {
                                TapSoundManager.playCurrent()
                                bookExpanded = !bookExpanded
                            } else {
                                onLongPress()
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            bookExpanded = false
                            onLongPress()
                        }
                    )
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (message.recalled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Block,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isMe) "Bạn đã thu hồi tin nhắn" else "Tin nhắn đã được thu hồi",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = FontStyle.Italic
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        if (isAiReply) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = message.aiModelLabel.ifBlank { message.senderName.ifBlank { "Gemini AI" } },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        when (message.type) {
                            "EMOJI" -> {
                                Text(text = message.text, fontSize = 38.sp)
                            }

                        "STICKER" -> {
                            val builtIn = remember(message.stickerId, message.mediaUrl) {
                                StickerPackCatalog.findById(message.stickerId)
                                    ?: StickerPackCatalog.findByUrl(message.mediaUrl)
                            }
                            val localFile = remember(builtIn?.id, message.mediaUrl) {
                                builtIn?.let { StickerDownloadManager.localFileFor(context, it) }
                                    ?: StickerDownloadManager.localFileForUrl(context, message.mediaUrl)
                            }
                            if (builtIn != null && localFile != null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AnimatedStickerView(
                                        sticker = builtIn.copy(localPath = localFile.absolutePath),
                                        modifier = Modifier.size(104.dp),
                                        allowRemoteFallback = false
                                    )
                                    Text(
                                        text = builtIn.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor.copy(alpha = 0.85f)
                                    )
                                }
                            } else if (builtIn != null) {
                                Surface(
                                    onClick = { onOpenStickerPack(builtIn.packId) },
                                    color = if (isMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(builtIn.fallbackEmoji, fontSize = 42.sp)
                                        Text(
                                            text = builtIn.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Download,
                                                contentDescription = null,
                                                tint = textColor.copy(alpha = 0.8f),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "Tải bộ để xem động",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = textColor.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    color = if (isMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        text = message.text,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        "PHOTO", "GIF" -> {
                            if (message.mediaUrl.isNotBlank()) {
                                val isGif = message.type == "GIF"
                                val isSharedRef = message.mediaUrl.startsWith("fsmedia:")
                                if (isSharedRef) {
                                    SharedChatMediaView(
                                        mediaUrl = message.mediaUrl,
                                        isGif = isGif,
                                        contentDescription = message.text.ifBlank { if (isGif) "GIF" else "Hình ảnh" },
                                        textColor = textColor,
                                        onLoadSharedMedia = onLoadSharedMedia
                                    )
                                } else {
                                    val modelData: Any = remember(message.mediaUrl) {
                                        if (message.mediaUrl.startsWith("/")) File(message.mediaUrl) else message.mediaUrl
                                    }
                                    AsyncImage(
                                        model = modelData,
                                        imageLoader = remember(context) { StickerDownloadManager.imageLoader(context) },
                                        contentDescription = message.text.ifBlank { if (isGif) "GIF" else "Hình ảnh" },
                                        contentScale = if (isGif) ContentScale.Fit else ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 100.dp, max = 210.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isGif) Color.Black.copy(alpha = 0.06f) else Color.Transparent)
                                            .clickable { onOpenMedia(message.mediaUrl) }
                                    )
                                }
                            }
                            if (message.text.isNotBlank()) {
                                Text(text = message.text, style = MaterialTheme.typography.bodySmall, color = textColor)
                            }
                        }

                        "VIDEO" -> {
                            Surface(
                                onClick = { onOpenMedia(message.mediaUrl) },
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0F172A),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            Icons.Rounded.PlayCircle,
                                            contentDescription = "Xem video",
                                            tint = Color.White,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Text(
                                            text = "Video đính kèm",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }
                            if (message.text.isNotBlank()) {
                                Text(text = message.text, style = MaterialTheme.typography.bodySmall, color = textColor)
                            }
                        }

                        "GAME_INVITE" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.SportsEsports,
                                        contentDescription = null,
                                        tint = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Thách đấu Cờ Vua",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textColor
                                    )
                                }
                                Text(text = message.text, style = MaterialTheme.typography.bodySmall, color = textColor)
                                Button(
                                    onClick = { onJoinGame(message.gameRoomCode) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Vào phòng ngay", maxLines = 1)
                                }
                            }
                        }

                        "AI_REPLY" -> {
                            RichAiContent(
                                rawText = message.text,
                                textColor = textColor
                            )
                        }

                        else -> {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp
                                ),
                                color = textColor
                            )
                        }
                    }
                    }

                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = textColor.copy(alpha = 0.7f),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }

        // Reaction Pills Row
        if (groupedReactions.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 3.dp, start = if (isMe) 0.dp else 34.dp)
            ) {
                groupedReactions.forEach { (emoji, count) ->
                    val mine = myReaction == emoji
                    Surface(
                        onClick = {
                            TapSoundManager.playCurrent()
                            onToggleReaction(emoji)
                        },
                        shape = RoundedCornerShape(50),
                        color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (mine) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(emoji, fontSize = 13.sp)
                            if (count > 1) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Expanded Book Action Bar with Emoji Reactions & Copy
        AnimatedVisibility(
            visible = bookExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp, start = if (isMe) 0.dp else 34.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        REACTION_EMOJIS.forEach { emoji ->
                            val selected = myReaction == emoji
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable {
                                        TapSoundManager.playCurrent()
                                        onToggleReaction(emoji)
                                        bookExpanded = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, fontSize = 18.sp)
                            }
                        }
                    }
                }
                Surface(
                    onClick = {
                        TapSoundManager.playCurrent()
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Message", message.text))
                        Toast.makeText(context, "Đã sao chép tin nhắn", Toast.LENGTH_SHORT).show()
                        bookExpanded = false
                    },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("Sao chép", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedChatMediaView(
    mediaUrl: String,
    isGif: Boolean,
    contentDescription: String,
    textColor: Color,
    onLoadSharedMedia: suspend (String) -> File?
) {
    val context = LocalContext.current
    val cachedFile = remember(mediaUrl) {
        StickerDownloadManager.parseChatMediaRef(mediaUrl)?.let { ref ->
            StickerDownloadManager.keyboardMediaFile(context, ref.mediaId, ref.ext)
                .takeIf { it.exists() && it.length() > 0L }
        }
    }
    var resolvedFile by remember(mediaUrl) { mutableStateOf<File?>(cachedFile) }
    var isLoading by remember(mediaUrl) { mutableStateOf(cachedFile == null) }
    var retryToken by remember(mediaUrl) { mutableIntStateOf(0) }

    LaunchedEffect(mediaUrl, retryToken) {
        if (resolvedFile != null) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        resolvedFile = onLoadSharedMedia(mediaUrl)
        isLoading = false
    }

    when {
        resolvedFile != null -> {
            AsyncImage(
                model = resolvedFile,
                imageLoader = remember(context) { StickerDownloadManager.imageLoader(context) },
                contentDescription = contentDescription,
                contentScale = if (isGif) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp, max = 210.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isGif) Color.Black.copy(alpha = 0.06f) else Color.Transparent)
            )
        }

        isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(textColor.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = textColor.copy(alpha = 0.85f),
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = if (isGif) "Đang tải GIF..." else "Đang tải ảnh...",
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.85f)
                    )
                }
            }
        }

        else -> {
            Surface(
                onClick = { retryToken++ },
                shape = RoundedCornerShape(12.dp),
                color = textColor.copy(alpha = 0.1f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = "Tải lại GIF",
                            tint = textColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Chạm để tải lại ${if (isGif) "GIF" else "ảnh"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

private fun formatMessagePreviewText(message: DirectMessageItem): String {
    if (message.recalled) return "Tin nhắn đã được thu hồi"
    val body = message.text.trim()
    return when (message.type) {
        "GIF" -> if (body.isNotBlank()) "[GIF động] $body" else "[GIF động]"
        "PHOTO" -> if (body.isNotBlank()) "[Hình ảnh] $body" else "[Hình ảnh]"
        "VIDEO" -> if (body.isNotBlank()) "[Video] $body" else "[Video]"
        "STICKER" -> if (body.isNotBlank()) "[Nhãn dán] $body" else "[Nhãn dán]"
        "GAME_INVITE" -> if (body.isNotBlank()) "[Thách đấu cờ] $body" else "[Thách đấu cờ]"
        else -> body.ifBlank { "[Tin nhắn]" }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageLongPressSheet(
    message: DirectMessageItem,
    isMe: Boolean,
    myUid: String?,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onCopy: () -> Unit,
    onForward: () -> Unit,
    onRecall: () -> Unit,
    onDeleteForMe: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val myReaction = if (message.recalled) null else myUid?.let { message.reactions[it] }
    val previewText = remember(message) { formatMessagePreviewText(message) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!message.recalled) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(REACTION_EMOJIS) { emoji ->
                            val selected = myReaction == emoji
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        TapSoundManager.playCurrent()
                                        onReact(emoji)
                                    }
                                    .testTag("sheet_react_$emoji"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontStyle = if (message.recalled) FontStyle.Italic else FontStyle.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!message.recalled) {
                        MessageActionTile(
                            icon = Icons.Rounded.ContentCopy,
                            title = "Sao chép",
                            subtitle = "Lưu nội dung vào bộ nhớ tạm",
                            tint = MaterialTheme.colorScheme.primary,
                            testTag = "action_copy_message",
                            onClick = onCopy
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        MessageActionTile(
                            icon = Icons.Rounded.Forward,
                            title = "Chia sẻ cho bạn bè",
                            subtitle = "Chuyển tiếp tin nhắn hoặc GIF",
                            tint = MaterialTheme.colorScheme.secondary,
                            testTag = "action_forward_message",
                            onClick = onForward
                        )
                        if (isMe) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            MessageActionTile(
                                icon = Icons.Rounded.Undo,
                                title = "Thu hồi tin nhắn",
                                subtitle = "Gỡ tin nhắn ở cả hai phía",
                                tint = MaterialTheme.colorScheme.tertiary,
                                testTag = "action_recall_message",
                                onClick = onRecall
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                    MessageActionTile(
                        icon = Icons.Rounded.DeleteOutline,
                        title = "Xoá ở phía tôi",
                        subtitle = "Chỉ ẩn khỏi màn hình của bạn",
                        tint = MaterialTheme.colorScheme.error,
                        testTag = "action_delete_for_me",
                        onClick = onDeleteForMe
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = {
                TapSoundManager.playCurrent()
                onClick()
            })
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ForwardMessageDialog(
    message: DirectMessageItem,
    friends: List<FriendshipRecord>,
    directoryMap: Map<String, PublicUserProfile>,
    onDismiss: () -> Unit,
    onSend: (List<FriendshipRecord>) -> Unit
) {
    val selectedIds = remember { mutableStateListOf<String>() }
    val previewText = remember(message) { formatMessagePreviewText(message) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Rounded.Forward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Chia sẻ tin nhắn", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                if (friends.isEmpty()) {
                    Text(
                        text = "Chưa có bạn bè khác để chia sẻ.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(friends, key = { it.friendUid }) { friend ->
                            val profile = directoryMap[friend.friendUid]
                            val checked = friend.friendUid in selectedIds
                            val isOnline = profile?.isOnline == true
                            Surface(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    if (checked) selectedIds.remove(friend.friendUid)
                                    else selectedIds.add(friend.friendUid)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    UserAvatarView(
                                        displayName = profile?.displayName?.ifBlank { friend.friendName } ?: friend.friendName,
                                        avatarId = profile?.avatarId ?: "google",
                                        googlePhotoUrl = profile?.photoUrl?.takeIf { it.isNotBlank() },
                                        size = 40.dp,
                                        showOnlineBadge = true,
                                        isOnline = isOnline
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile?.displayName?.ifBlank { friend.friendName } ?: friend.friendName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isOnline) "Đang online" else "Ngoại tuyến",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOnline) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            if (isChecked) {
                                                if (friend.friendUid !in selectedIds) selectedIds.add(friend.friendUid)
                                            } else {
                                                selectedIds.remove(friend.friendUid)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = friends.filter { it.friendUid in selectedIds }
                    if (chosen.isNotEmpty()) onSend(chosen)
                },
                enabled = selectedIds.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_forward_button")
            ) {
                Text(if (selectedIds.isEmpty()) "Gửi" else "Gửi (${selectedIds.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        }
    )
}
