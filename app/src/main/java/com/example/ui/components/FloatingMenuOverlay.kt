package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.FriendshipRecord
import com.example.data.PublicUserProfile
import com.example.util.TapSoundManager
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Small draggable circular 3-line Menu button that can be dragged anywhere inside safe screen bounds.
 * Automatically docks to the middle of the right edge when [dockToMiddleRight] is true (AI Tutor tab)
 * so it never covers the Send button.
 */
@Composable
fun DraggableFloatingMenuButton(
    isOpen: Boolean,
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dockToMiddleRight: Boolean = false
) {
    val density = LocalDensity.current
    var initialized by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var savedNormalX by remember { mutableFloatStateOf(-1f) }
    var savedNormalY by remember { mutableFloatStateOf(-1f) }
    var isDragging by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.12f
            isOpen -> 0.94f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "floating_menu_scale"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val btnSizePx = with(density) { 52.dp.toPx() }
        val marginPx = with(density) { 14.dp.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val maxXPx = (with(density) { maxWidth.toPx() } - btnSizePx - marginPx).coerceAtLeast(marginPx)
        val maxYPx = (maxHeightPx - btnSizePx - with(density) { 104.dp.toPx() }).coerceAtLeast(marginPx)
        val middleRightYPx = ((maxHeightPx - btnSizePx) / 2f).coerceIn(marginPx, maxYPx)

        if (!initialized && maxXPx > marginPx) {
            if (dockToMiddleRight) {
                savedNormalX = maxXPx
                savedNormalY = maxYPx
                offsetX = maxXPx
                offsetY = middleRightYPx
            } else {
                offsetX = maxXPx
                offsetY = maxYPx
                savedNormalX = maxXPx
                savedNormalY = maxYPx
            }
            initialized = true
        }

        LaunchedEffect(dockToMiddleRight, initialized, maxXPx, maxYPx, middleRightYPx) {
            if (!initialized) return@LaunchedEffect
            if (dockToMiddleRight) {
                savedNormalX = offsetX.coerceIn(marginPx, maxXPx)
                savedNormalY = offsetY.coerceIn(marginPx, maxYPx)
                offsetX = maxXPx
                offsetY = middleRightYPx
            } else if (savedNormalX >= 0f && savedNormalY >= 0f) {
                offsetX = savedNormalX.coerceIn(marginPx, maxXPx)
                offsetY = savedNormalY.coerceIn(marginPx, maxYPx)
            }
        }

        val targetX = offsetX.coerceIn(marginPx, maxXPx)
        val targetY = offsetY.coerceIn(marginPx, maxYPx)

        val animatedX by animateFloatAsState(
            targetValue = targetX,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "floating_menu_x"
        )
        val animatedY by animateFloatAsState(
            targetValue = targetY,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "floating_menu_y"
        )

        val displayX = if (isDragging || !initialized) targetX else animatedX
        val displayY = if (isDragging || !initialized) targetY else animatedY

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = if (isDragging) 12.dp else 6.dp,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
            modifier = Modifier
                .offset { IntOffset(displayX.roundToInt(), displayY.roundToInt()) }
                .size(52.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .semantics {
                    contentDescription = "Menu chức năng"
                    role = Role.Button
                }
                .pointerInput(maxXPx, maxYPx, marginPx, dockToMiddleRight) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        var dragged = false
                        var totalX = 0f
                        var totalY = 0f
                        val pointerId = down.id

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val delta = change.positionChange()
                            totalX += delta.x
                            totalY += delta.y
                            if (!dragged && hypot(totalX, totalY) > touchSlop) {
                                dragged = true
                                isDragging = true
                            }
                            if (dragged) {
                                change.consume()
                                offsetX = (offsetX + delta.x).coerceIn(marginPx, maxXPx)
                                offsetY = (offsetY + delta.y).coerceIn(marginPx, maxYPx)
                                if (!dockToMiddleRight) {
                                    savedNormalX = offsetX
                                    savedNormalY = offsetY
                                }
                            }
                        }

                        isDragging = false
                        if (!dragged) {
                            TapSoundManager.playCurrent()
                            onClick()
                        }
                    }
                }
                .testTag("draggable_floating_menu_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isOpen) Icons.Rounded.Close else Icons.Rounded.Menu,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
                if (!isOpen && unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                    )
                }
            }
        }
    }
}

private data class MenuShortcut(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val onClick: () -> Unit
)

/**
 * Unified animated Menu overlay consolidating all shortcuts removed from HomeScreen:
 * Flashcard, Trò chuyện, Giải trí (Cờ Vua), Bạn bè (online/offline), Kho Offline,
 * Ngân hàng Web, Bảng tuần hoàn, Câu gắn sao, Câu làm sai, Đổi ảnh đại diện & Cài đặt.
 */
@Composable
fun UnifiedMenuOverlay(
    visible: Boolean,
    displayName: String,
    isGuest: Boolean,
    avatarId: String,
    googlePhotoUrl: String?,
    localPhotoPath: String?,
    friends: List<FriendshipRecord>,
    directoryUsers: List<PublicUserProfile>,
    offlineCount: Int,
    starredCount: Int,
    wrongCount: Int,
    onDismiss: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenChess: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenOffline: () -> Unit,
    onOpenWebPortal: () -> Unit,
    onOpenReference: () -> Unit,
    onOpenStarred: () -> Unit,
    onOpenWrong: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val dirMap = remember(directoryUsers) { directoryUsers.associateBy { it.userId } }
    val onlineFriendsCount = remember(friends, dirMap) {
        friends.count { dirMap[it.friendUid]?.isOnline == true }
    }

    var allowMenuClicks by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            allowMenuClicks = false
            delay(280)
            allowMenuClicks = true
        } else {
            allowMenuClicks = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)),
        exit = fadeOut(spring(stiffness = Spring.StiffnessMedium))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(enabled = allowMenuClicks, onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(0.5f, 1f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(),
                exit = scaleOut(targetScale = 0.92f) + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header Profile Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UserAvatarView(
                                displayName = displayName,
                                avatarId = avatarId,
                                googlePhotoUrl = googlePhotoUrl,
                                localPhotoPath = localPhotoPath,
                                size = 50.dp,
                                showOnlineBadge = true,
                                isOnline = !isGuest,
                                modifier = Modifier.clickable {
                                    onDismiss()
                                    onOpenProfile()
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isGuest) "Chế độ Khách" else displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Menu chức năng • Chạm ảnh để đổi avatar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Đóng Menu")
                            }
                        }

                        // Friends Online Quick Preview Bar
                        Surface(
                            onClick = {
                                TapSoundManager.playCurrent()
                                onDismiss()
                                onOpenFriends()
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Group,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Bạn bè (${friends.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isGuest) "Đăng nhập Google để kết bạn & xem online"
                                        else "$onlineFriendsCount đang online • Xem thông tin & mời chơi",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SoftPillBadge(
                                    text = "Xem",
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }

                        val shortcuts = listOf(
                            MenuShortcut(
                                id = "flashcards",
                                title = "Flashcard",
                                subtitle = "Ôn thẻ nhớ nhanh",
                                icon = Icons.Rounded.Style,
                                tint = Color(0xFF2563EB),
                                bg = Color(0xFFE0EBFF),
                                onClick = onOpenFlashcards
                            ),
                            MenuShortcut(
                                id = "chat",
                                title = "Trò chuyện",
                                subtitle = "Nhắn tin & media",
                                icon = Icons.Rounded.Forum,
                                tint = Color(0xFFFFFFFF),
                                bg = Color(0xFF10B981),
                                onClick = onOpenChat
                            ),
                            MenuShortcut(
                                id = "chess",
                                title = "Giải trí: Cờ Vua",
                                subtitle = "AI, Offline & Online",
                                icon = Icons.Rounded.SportsEsports,
                                tint = Color(0xFF7C3AED),
                                bg = Color(0xFFEDE9FE),
                                onClick = onOpenChess
                            ),
                            MenuShortcut(
                                id = "reference",
                                title = "Bảng tuần hoàn",
                                subtitle = "118 nguyên tố & CT",
                                icon = Icons.Rounded.Science,
                                tint = Color(0xFF0284C7),
                                bg = Color(0xFFE0F2FE),
                                onClick = onOpenReference
                            ),
                            MenuShortcut(
                                id = "offline",
                                title = "Kho Offline ($offlineCount)",
                                subtitle = "Học không cần mạng",
                                icon = Icons.Rounded.DownloadForOffline,
                                tint = Color(0xFF0F766E),
                                bg = Color(0xFFCCFBF1),
                                onClick = onOpenOffline
                            ),
                            MenuShortcut(
                                id = "web",
                                title = "Web ngân hàng",
                                subtitle = "Kho đề 0 KB máy",
                                icon = Icons.Rounded.Language,
                                tint = Color(0xFFD97706),
                                bg = Color(0xFFFEF3C7),
                                onClick = onOpenWebPortal
                            ),
                            MenuShortcut(
                                id = "starred",
                                title = "Câu gắn sao ($starredCount)",
                                subtitle = "Ôn câu đã lưu",
                                icon = Icons.Rounded.Star,
                                tint = Color(0xFFCA8A04),
                                bg = Color(0xFFFEF9C3),
                                onClick = onOpenStarred
                            ),
                            MenuShortcut(
                                id = "wrong",
                                title = "Câu làm sai ($wrongCount)",
                                subtitle = "Sửa lỗi dứt điểm",
                                icon = Icons.Rounded.ErrorOutline,
                                tint = Color(0xFFDC2626),
                                bg = Color(0xFFFEE2E2),
                                onClick = onOpenWrong
                            ),
                            MenuShortcut(
                                id = "avatar",
                                title = "Tài khoản & Avatar",
                                subtitle = "Google + 12 ảnh mẫu",
                                icon = Icons.Rounded.Palette,
                                tint = Color(0xFFDB2777),
                                bg = Color(0xFFFCE7F3),
                                onClick = onOpenProfile
                            ),
                            MenuShortcut(
                                id = "settings",
                                title = "Cài đặt & Giao diện",
                                subtitle = "Màu, font, sáng/tối",
                                icon = Icons.Rounded.Settings,
                                tint = Color(0xFF475569),
                                bg = Color(0xFFF1F5F9),
                                onClick = onOpenSettings
                            )
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            shortcuts.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { item ->
                                        Surface(
                                            onClick = {
                                                if (!allowMenuClicks) return@Surface
                                                TapSoundManager.playCurrent()
                                                onDismiss()
                                                item.onClick()
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 72.dp)
                                                .testTag("menu_item_${item.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(
                                                            if (item.id == "chat") {
                                                                Brush.linearGradient(
                                                                    listOf(Color(0xFF10B981), Color(0xFF06B6D4))
                                                                )
                                                            } else {
                                                                SolidColor(item.bg)
                                                            }
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (item.id == "chat") {
                                                        ChatBubbleIcon(
                                                            selected = true,
                                                            monochromeWhite = true,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = item.icon,
                                                            contentDescription = item.title,
                                                            tint = item.tint,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = item.title,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = item.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

/**
 * Custom dual speech-bubble chat icon used in the bottom navigation bar and Menu overlay.
 * Filled emerald-to-cyan gradient when selected; crisp outlined bubble matching theme tint otherwise.
 */
@Composable
fun ChatBubbleIcon(
    selected: Boolean,
    modifier: Modifier = Modifier,
    monochromeWhite: Boolean = false
) {
    val contentColor = LocalContentColor.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Back bubble (top-right subtle overlapping chat bubble)
        val backLeft = w * 0.34f
        val backTop = h * 0.08f
        val backW = w * 0.58f
        val backH = h * 0.44f
        val backCorner = CornerRadius(w * 0.16f, w * 0.16f)

        val backTail = Path().apply {
            moveTo(backLeft + backW * 0.68f, backTop + backH - h * 0.03f)
            lineTo(backLeft + backW * 0.88f, backTop + backH + h * 0.10f)
            lineTo(backLeft + backW * 0.86f, backTop + backH - h * 0.08f)
            close()
        }

        if (selected) {
            val backColor = if (monochromeWhite) {
                Color.White.copy(alpha = 0.42f)
            } else {
                Color(0xFF38BDF8).copy(alpha = 0.65f)
            }
            drawRoundRect(
                color = backColor,
                topLeft = Offset(backLeft, backTop),
                size = Size(backW, backH),
                cornerRadius = backCorner
            )
            drawPath(path = backTail, color = backColor)
        } else {
            val strokeWidth = w * 0.068f
            drawRoundRect(
                color = contentColor.copy(alpha = 0.68f),
                topLeft = Offset(backLeft, backTop),
                size = Size(backW, backH),
                cornerRadius = backCorner,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Front main bubble (bottom-left)
        val frontLeft = w * 0.07f
        val frontTop = h * 0.25f
        val frontW = w * 0.68f
        val frontH = h * 0.50f
        val frontCorner = CornerRadius(w * 0.19f, w * 0.19f)

        val frontTail = Path().apply {
            moveTo(frontLeft + frontW * 0.20f, frontTop + frontH - h * 0.03f)
            lineTo(frontLeft + frontW * 0.06f, h * 0.90f)
            lineTo(frontLeft + frontW * 0.38f, frontTop + frontH - h * 0.03f)
            close()
        }

        if (selected) {
            val frontBrush = if (monochromeWhite) {
                SolidColor(Color.White)
            } else {
                Brush.linearGradient(
                    colors = listOf(Color(0xFF10B981), Color(0xFF06B6D4)),
                    start = Offset(frontLeft, frontTop),
                    end = Offset(frontLeft + frontW, frontTop + frontH)
                )
            }
            drawRoundRect(
                brush = frontBrush,
                topLeft = Offset(frontLeft, frontTop),
                size = Size(frontW, frontH),
                cornerRadius = frontCorner
            )
            drawPath(path = frontTail, brush = frontBrush)

            // Three crisp dots inside the front bubble
            val dotColor = if (monochromeWhite) Color(0xFF0EA5A4) else Color.White
            val dotRadius = w * 0.052f
            val dotCy = frontTop + frontH * 0.50f
            val cx = frontLeft + frontW * 0.50f
            val gap = w * 0.155f
            drawCircle(color = dotColor, radius = dotRadius, center = Offset(cx - gap, dotCy))
            drawCircle(color = dotColor, radius = dotRadius, center = Offset(cx, dotCy))
            drawCircle(color = dotColor, radius = dotRadius, center = Offset(cx + gap, dotCy))
        } else {
            val strokeWidth = w * 0.072f
            drawRoundRect(
                color = surfaceColor,
                topLeft = Offset(frontLeft, frontTop),
                size = Size(frontW, frontH),
                cornerRadius = frontCorner
            )
            drawRoundRect(
                color = contentColor,
                topLeft = Offset(frontLeft, frontTop),
                size = Size(frontW, frontH),
                cornerRadius = frontCorner,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = frontTail,
                color = contentColor,
                style = Stroke(width = strokeWidth * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Small cover inside bubble bottom so tail stroke doesn't cut across inside
            drawRect(
                color = surfaceColor,
                topLeft = Offset(frontLeft + frontW * 0.19f, frontTop + frontH - strokeWidth * 0.9f),
                size = Size(frontW * 0.20f, strokeWidth * 1.15f)
            )

            // Subtle typing dots
            val dotRadius = w * 0.044f
            val dotCy = frontTop + frontH * 0.50f
            val cx = frontLeft + frontW * 0.50f
            val gap = w * 0.15f
            drawCircle(color = contentColor, radius = dotRadius, center = Offset(cx - gap, dotCy))
            drawCircle(color = contentColor, radius = dotRadius, center = Offset(cx, dotCy))
            drawCircle(color = contentColor, radius = dotRadius, center = Offset(cx + gap, dotCy))
        }
    }
}

