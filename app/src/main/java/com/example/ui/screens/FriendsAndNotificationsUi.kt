package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateUtils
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppNotificationItem
import com.example.data.AppNotificationType
import com.example.data.FriendRequestRecord
import com.example.data.FriendshipRecord
import com.example.data.OnlineGameType
import com.example.data.PublicUserProfile
import androidx.compose.material3.AlertDialog
import com.example.data.StreakIntimacyHelper
import com.example.ui.components.AiryCard
import com.example.ui.components.CompactStreakPill
import com.example.ui.components.IntimacyHeartsCard
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.UserAvatarView
import com.example.ui.viewmodel.SocialViewModel
import com.example.util.TapSoundManager

@Composable
fun NotificationsScreen(
    socialViewModel: SocialViewModel,
    isGuest: Boolean,
    onBack: () -> Unit,
    onOpenFriends: () -> Unit,
    onJoinGameInvite: (OnlineGameType, String) -> Unit,
    onUpgradeWithGoogle: () -> Unit
) {
    val notifications by socialViewModel.allNotifications.collectAsStateWithLifecycle()
    val incomingRequests by socialViewModel.incomingRequests.collectAsStateWithLifecycle()
    val unreadCount by socialViewModel.unreadNotificationCount.collectAsStateWithLifecycle()

    androidx.activity.compose.BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onBack()
                            },
                            modifier = Modifier.testTag("notifications_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                        }
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text("Thông báo", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (unreadCount > 0) "$unreadCount thông báo chưa đọc" else "Đã xem tất cả thông báo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (notifications.any { !it.read }) {
                            TextButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    socialViewModel.markAllNotificationsRead()
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Đọc hết")
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onOpenFriends()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("notif_open_friends_button")
                        ) {
                            Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bạn bè")
                        }
                    }
                }
            }

            if (isGuest) {
                item {
                    AiryCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Đăng nhập Google để nhận lời mời kết bạn & mời đấu Online",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Ở chế độ Khách, chuông vẫn hiển thị các thông báo chuỗi ngày học hằng ngày.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = onUpgradeWithGoogle,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Đăng nhập bằng Google")
                            }
                        }
                    }
                }
            }

            if (incomingRequests.isNotEmpty()) {
                item {
                    Text(
                        "Lời mời kết bạn chờ duyệt (${incomingRequests.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(incomingRequests, key = { "req_${it.id}" }) { req ->
                    IncomingFriendRequestCard(
                        request = req,
                        onAccept = { socialViewModel.respondToRequest(req, true) },
                        onDecline = { socialViewModel.respondToRequest(req, false) }
                    )
                }
            }

            if (notifications.isEmpty() && incomingRequests.isEmpty()) {
                item {
                    AiryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text("Chưa có thông báo mới", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Các lời mời kết bạn, lời mời đấu Cầu Lông / Cờ Vua và nhắc chuỗi ngày học sẽ xuất hiện tại đây.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (notifications.isNotEmpty()) {
                item {
                    Text(
                        "Hoạt động & Nhắc nhở",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(notifications, key = { "notif_${it.id}" }) { item ->
                    NotificationEntryCard(
                        item = item,
                        onMarkRead = { socialViewModel.markNotificationRead(item) },
                        onDelete = { socialViewModel.deleteNotification(item) },
                        onAcceptFriend = {
                            socialViewModel.respondToRequestById(
                                requestId = item.refId,
                                fromUid = item.fromUid,
                                fromName = item.fromName,
                                accept = true,
                                notifId = item.id
                            )
                        },
                        onDeclineFriend = {
                            socialViewModel.respondToRequestById(
                                requestId = item.refId,
                                fromUid = item.fromUid,
                                fromName = item.fromName,
                                accept = false,
                                notifId = item.id
                            )
                        },
                        onJoinRoom = {
                            socialViewModel.markNotificationRead(item)
                            val parts = item.refId.split(":")
                            val gameType = if (parts.size >= 2) OnlineGameType.fromRaw(parts[0]) else OnlineGameType.CHESS
                            val roomCode = parts.lastOrNull().orEmpty()
                            if (roomCode.isNotBlank()) {
                                onJoinGameInvite(gameType, roomCode)
                            }
                        },
                        onDeclineRoom = {
                            val parts = item.refId.split(":")
                            val gameType = if (parts.size >= 2) OnlineGameType.fromRaw(parts[0]) else OnlineGameType.CHESS
                            val roomCode = parts.lastOrNull().orEmpty()
                            socialViewModel.declineGameInvite(item, gameType, roomCode)
                        },
                        onAcceptStreak = { socialViewModel.respondToChatStreak(item, true) },
                        onDeclineStreak = { socialViewModel.respondToChatStreak(item, false) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationEntryCard(
    item: AppNotificationItem,
    onMarkRead: () -> Unit,
    onDelete: () -> Unit,
    onAcceptFriend: () -> Unit,
    onDeclineFriend: () -> Unit,
    onJoinRoom: () -> Unit,
    onDeclineRoom: () -> Unit = {},
    onAcceptStreak: () -> Unit = {},
    onDeclineStreak: () -> Unit = {}
) {
    val container = if (!item.read) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val icon = when (item.type) {
        AppNotificationType.FRIEND_REQUEST, AppNotificationType.FRIEND_ACCEPTED -> Icons.Rounded.PersonAdd
        AppNotificationType.GAME_INVITE -> Icons.Rounded.SportsEsports
        AppNotificationType.GAME_INVITE_DECLINED -> Icons.Rounded.Close
        AppNotificationType.CHAT_STREAK_REQUEST,
        AppNotificationType.CHAT_STREAK_ACCEPTED,
        AppNotificationType.CHAT_STREAK_LIT,
        AppNotificationType.STREAK -> Icons.Rounded.LocalFireDepartment
        AppNotificationType.CHAT_STREAK_DECLINED -> Icons.Rounded.Close
    }
    val tint = when (item.type) {
        AppNotificationType.CHAT_STREAK_REQUEST,
        AppNotificationType.CHAT_STREAK_ACCEPTED,
        AppNotificationType.CHAT_STREAK_LIT -> androidx.compose.ui.graphics.Color(0xFFFF6B00)
        AppNotificationType.STREAK -> MaterialTheme.colorScheme.tertiary
        AppNotificationType.GAME_INVITE -> MaterialTheme.colorScheme.secondary
        AppNotificationType.GAME_INVITE_DECLINED,
        AppNotificationType.CHAT_STREAK_DECLINED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val relTime = remember(item.timestampMillis) {
        DateUtils.getRelativeTimeSpanString(
            item.timestampMillis,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }

    AiryCard(
        onClick = onMarkRead,
        containerColor = container,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!item.read) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error)
                            )
                        }
                    }
                    Text(
                        text = relTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa thông báo")
                }
            }
            if (item.body.isNotBlank()) {
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.type == AppNotificationType.FRIEND_REQUEST && !item.read && item.refId.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAcceptFriend,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Chấp nhận")
                    }
                    OutlinedButton(
                        onClick = onDeclineFriend,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Từ chối")
                    }
                }
            } else if (item.type == AppNotificationType.GAME_INVITE && item.refId.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onJoinRoom,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Chấp nhận", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onDeclineRoom,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Từ chối", maxLines = 1)
                    }
                }
            } else if (item.type == AppNotificationType.CHAT_STREAK_REQUEST && !item.read && item.refId.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAcceptStreak,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("accept_chat_streak_${item.id}")
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Đồng ý", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onDeclineStreak,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("decline_chat_streak_${item.id}")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Từ chối", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingFriendRequestCard(
    request: FriendRequestRecord,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    AiryCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = request.fromName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(request.fromName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Mã: ${request.fromCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onAccept,
                modifier = Modifier.testTag("accept_friend_${request.id}")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = "Chấp nhận kết bạn", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
                onClick = onDecline,
                modifier = Modifier.testTag("decline_friend_${request.id}")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Từ chối kết bạn", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun FriendsDirectoryScreen(
    socialViewModel: SocialViewModel,
    isGuest: Boolean,
    onBack: () -> Unit,
    onInviteFriendToChess: (FriendshipRecord) -> Unit,
    onUpgradeWithGoogle: () -> Unit
) {
    val context = LocalContext.current
    val searchQuery by socialViewModel.friendSearchQuery.collectAsStateWithLifecycle()
    val users by socialViewModel.filteredDirectoryUsers.collectAsStateWithLifecycle()
    val friends by socialViewModel.friends.collectAsStateWithLifecycle()
    val incoming by socialViewModel.incomingRequests.collectAsStateWithLifecycle()
    val outgoing by socialViewModel.outgoingRequests.collectAsStateWithLifecycle()
    val isSearchingCode by socialViewModel.isSearchingCode.collectAsStateWithLifecycle()

    val friendUids = remember(friends) { friends.map { it.friendUid }.toSet() }
    val outgoingUids = remember(outgoing) { outgoing.map { it.toUid }.toSet() }
    val dirUsers by socialViewModel.directoryUsers.collectAsStateWithLifecycle()
    val directoryMap = remember(dirUsers) { dirUsers.associateBy { it.userId } }
    var selectedTab by remember { mutableIntStateOf(0) }
    var copiedNotice by remember { mutableStateOf(false) }
    var inspectedFriend by remember { mutableStateOf<FriendshipRecord?>(null) }
    var inspectedPublicUser by remember { mutableStateOf<PublicUserProfile?>(null) }
    var friendToRemove by remember { mutableStateOf<FriendshipRecord?>(null) }

    androidx.activity.compose.BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            TapSoundManager.playCurrent()
                            onBack()
                        },
                        modifier = Modifier.testTag("friends_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bạn bè & Đấu Online", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Tìm tài khoản Google trên máy chủ chính hoặc qua Mã kết bạn",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (isGuest) {
                item {
                    AiryCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Cần đăng nhập Google để kết bạn & đấu Online",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Mọi tài khoản Google khi đăng nhập đều xuất hiện trên máy chủ chính để bạn tìm kiếm, gửi lời mời kết bạn và mời thi đấu.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = onUpgradeWithGoogle,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Đăng nhập bằng Google ngay")
                            }
                        }
                    }
                }
            } else {
                // My Friend Code Card
                item {
                    AiryCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.QrCode,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        "Mã kết bạn của bạn",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        socialViewModel.myFriendCode,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("FriendCode", socialViewModel.myFriendCode))
                                    copiedNotice = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (copiedNotice) "Đã chép" else "Sao chép")
                            }
                        }
                    }
                }

                // Segmented switcher
                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            "Bạn bè (${friends.size})",
                            "Tìm trên máy chủ (${users.size})"
                        ).forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = selectedTab == idx,
                                onClick = {
                                    TapSoundManager.playCurrent()
                                    selectedTab = idx
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, 2),
                                modifier = Modifier.testTag("friends_tab_$idx")
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }

                if (incoming.isNotEmpty()) {
                    item {
                        Text(
                            "Lời mời kết bạn đến (${incoming.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(incoming, key = { "in_${it.id}" }) { req ->
                        IncomingFriendRequestCard(
                            request = req,
                            onAccept = { socialViewModel.respondToRequest(req, true) },
                            onDecline = { socialViewModel.respondToRequest(req, false) }
                        )
                    }
                }

                if (selectedTab == 0) {
                    if (friends.isEmpty()) {
                        item {
                            AiryCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text("Bạn chưa có bạn bè nào", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Chuyển sang mục 'Tìm trên máy chủ' để kết bạn theo tên hoặc Mã kết bạn.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FilledTonalButton(
                                        onClick = { selectedTab = 1 },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Tìm bạn bè ngay")
                                    }
                                }
                            }
                        }
                    } else {
                        items(friends, key = { "fr_${it.id}" }) { f ->
                            val pub = directoryMap[f.friendUid]
                            val online = pub?.isOnline ?: false
                            AiryCard(
                                onClick = { inspectedFriend = f },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatarView(
                                            displayName = f.friendName,
                                            avatarId = pub?.avatarId ?: "google",
                                            googlePhotoUrl = pub?.photoUrl?.takeIf { it.isNotBlank() },
                                            size = 44.dp,
                                            showOnlineBadge = true,
                                            isOnline = online
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(f.friendName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${if (online) "Online" else "Offline"} • Mã: ${f.friendCode}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (online) androidx.compose.ui.graphics.Color(0xFF16A34A)
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                TapSoundManager.playCurrent()
                                                friendToRemove = f
                                            },
                                            modifier = Modifier.testTag("unfriend_button_${f.friendUid}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.PersonRemove,
                                                contentDescription = "Xoá kết bạn",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    IntimacyHeartsCard(
                                        points = f.intimacyPoints,
                                        streakDays = StreakIntimacyHelper.effectiveStreakCount(f),
                                        streakStatus = f.streakStatus,
                                        todayMessages = StreakIntimacyHelper.todayMessageProgress(f),
                                        isLitToday = StreakIntimacyHelper.isLitToday(f)
                                    )
                                    Button(
                                        onClick = { onInviteFriendToChess(f) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Mời Đấu Cờ Vua Online", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = socialViewModel::updateSearchQuery,
                                placeholder = { Text("Tìm theo tên hoặc nhập Mã kết bạn (vd: OT...)") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Tìm bạn bè") },
                                trailingIcon = {
                                    if (isSearchingCode) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else if (searchQuery.isNotBlank()) {
                                        IconButton(onClick = { socialViewModel.updateSearchQuery("") }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Xóa")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("friend_search_input")
                            )
                            if (searchQuery.trim().length >= 4) {
                                OutlinedButton(
                                    onClick = { socialViewModel.searchByExactFriendCode(searchQuery) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.QrCode, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tra cứu chính xác mã '${searchQuery.trim().uppercase()}'")
                                }
                            }
                        }
                    }

                    if (users.isEmpty()) {
                        item {
                            AiryCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Chưa thấy tài khoản nào khớp từ khóa. Hãy bảo bạn bè đăng nhập Google vào app Ôn Tập để xuất hiện trên máy chủ chính hoặc chia sẻ Mã kết bạn.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(users, key = { "pub_${it.userId}" }) { user ->
                            val isFriend = user.userId in friendUids
                            val isSent = user.userId in outgoingUids
                            AiryCard(
                                onClick = { inspectedPublicUser = user },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    UserAvatarView(
                                        displayName = user.displayName,
                                        avatarId = user.avatarId,
                                        googlePhotoUrl = user.photoUrl.takeIf { it.isNotBlank() },
                                        size = 44.dp,
                                        showOnlineBadge = true,
                                        isOnline = user.isOnline
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            user.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                "${if (user.isOnline) "Online" else "Offline"} • Lớp ${user.grade}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (user.isOnline) androidx.compose.ui.graphics.Color(0xFF16A34A)
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (user.bestIntimacyPoints > 0 || user.bestStreakCount > 0) {
                                                CompactStreakPill(
                                                    streakDays = user.bestStreakCount,
                                                    intimacyPoints = user.bestIntimacyPoints,
                                                    streakStatus = if (user.bestStreakCount > 0) "ACTIVE" else "NONE"
                                                )
                                            }
                                        }
                                    }
                                    when {
                                        isFriend -> SoftPillBadge(
                                            text = "Đã là bạn",
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        isSent -> SoftPillBadge(
                                            text = "Đã gửi mời",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        else -> Button(
                                            onClick = {
                                                TapSoundManager.playCurrent()
                                                socialViewModel.sendFriendRequest(user)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("send_friend_request_${user.userId}")
                                        ) {
                                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Kết bạn")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedFriend?.let { f ->
        val pub = directoryMap[f.friendUid]
        val online = pub?.isOnline ?: false
        AlertDialog(
            onDismissRequest = { inspectedFriend = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UserAvatarView(
                        displayName = f.friendName,
                        avatarId = pub?.avatarId ?: "google",
                        googlePhotoUrl = pub?.photoUrl?.takeIf { it.isNotBlank() },
                        size = 50.dp,
                        showOnlineBadge = true,
                        isOnline = online
                    )
                    Column {
                        Text(f.friendName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (online) "● Đang hoạt động" else "● Ngoại tuyến",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (online) androidx.compose.ui.graphics.Color(0xFF16A34A)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Mã kết bạn: ${f.friendCode}", style = MaterialTheme.typography.bodyMedium)
                    Text("Khối lớp: Lớp ${pub?.grade ?: "--"}", style = MaterialTheme.typography.bodyMedium)
                    IntimacyHeartsCard(
                        points = f.intimacyPoints,
                        streakDays = StreakIntimacyHelper.effectiveStreakCount(f),
                        streakStatus = f.streakStatus,
                        todayMessages = StreakIntimacyHelper.todayMessageProgress(f),
                        isLitToday = StreakIntimacyHelper.isLitToday(f),
                        title = "Chuỗi & Độ thân mật của hai bạn"
                    )
                    OutlinedButton(
                        onClick = {
                            inspectedFriend = null
                            friendToRemove = f
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("detail_unfriend_button_${f.friendUid}")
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
                        inspectedFriend = null
                        onInviteFriendToChess(f)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Mời đấu Cờ Vua") }
            },
            dismissButton = {
                TextButton(onClick = { inspectedFriend = null }) { Text("Đóng") }
            }
        )
    }

    friendToRemove?.let { f ->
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
                    "Bạn có chắc chắn muốn xoá kết bạn với ${f.friendName}? Hai bạn sẽ không còn thấy nhau trong danh sách bạn bè và có thể kết bạn lại bất kỳ lúc nào bằng mã kết bạn.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        socialViewModel.removeFriend(f)
                        friendToRemove = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_unfriend_button")
                ) {
                    Text("Xoá kết bạn")
                }
            },
            dismissButton = {
                TextButton(onClick = { friendToRemove = null }) { Text("Huỷ") }
            }
        )
    }

    inspectedPublicUser?.let { u ->
        val friendshipWithMe = friends.firstOrNull { it.friendUid == u.userId }
        AlertDialog(
            onDismissRequest = { inspectedPublicUser = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UserAvatarView(
                        displayName = u.displayName,
                        avatarId = u.avatarId,
                        googlePhotoUrl = u.photoUrl.takeIf { it.isNotBlank() },
                        size = 50.dp,
                        showOnlineBadge = true,
                        isOnline = u.isOnline
                    )
                    Column {
                        Text(u.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (u.isOnline) "● Đang hoạt động" else "● Ngoại tuyến",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (u.isOnline) androidx.compose.ui.graphics.Color(0xFF16A34A)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Mã kết bạn: ${u.friendCode}", style = MaterialTheme.typography.bodyMedium)
                    Text("Khối lớp: Lớp ${u.grade} • Bạn bè: ${u.friendsCount}", style = MaterialTheme.typography.bodyMedium)
                    if (friendshipWithMe != null) {
                        IntimacyHeartsCard(
                            points = friendshipWithMe.intimacyPoints,
                            streakDays = StreakIntimacyHelper.effectiveStreakCount(friendshipWithMe),
                            streakStatus = friendshipWithMe.streakStatus,
                            todayMessages = StreakIntimacyHelper.todayMessageProgress(friendshipWithMe),
                            isLitToday = StreakIntimacyHelper.isLitToday(friendshipWithMe),
                            title = "Độ thân mật giữa hai bạn"
                        )
                    }
                    if (u.bestIntimacyPoints > 0 || u.bestStreakCount > 0) {
                        IntimacyHeartsCard(
                            points = u.bestIntimacyPoints,
                            streakDays = u.bestStreakCount,
                            streakStatus = if (u.bestStreakCount > 0) "ACTIVE" else "NONE",
                            title = if (u.bestFriendName.isNotBlank()) "Thân mật nhất: ${u.bestFriendName}" else "Độ thân mật nổi bật"
                        )
                    } else if (friendshipWithMe == null) {
                        Text(
                            "Tài khoản này chưa có chuỗi lửa hay độ thân mật công khai nào.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                if (friendshipWithMe == null && u.userId !in outgoingUids) {
                    Button(
                        onClick = {
                            socialViewModel.sendFriendRequest(u)
                            inspectedPublicUser = null
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Kết bạn")
                    }
                } else {
                    TextButton(onClick = { inspectedPublicUser = null }) { Text("Đóng") }
                }
            },
            dismissButton = {
                if (friendshipWithMe == null && u.userId !in outgoingUids) {
                    TextButton(onClick = { inspectedPublicUser = null }) { Text("Đóng") }
                }
            }
        )
    }
}
