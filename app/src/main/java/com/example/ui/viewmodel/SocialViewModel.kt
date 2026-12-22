package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotificationItem
import com.example.data.AppPreferencesAndStats
import com.example.data.FriendRequestRecord
import com.example.data.FriendshipRecord
import com.example.data.PublicUserProfile
import com.example.data.SocialRepository
import com.example.data.StreakIntimacyHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SocialViewModel(
    private val socialRepository: SocialRepository?,
    private val prefsAndStats: AppPreferencesAndStats?,
    val currentUserId: String?,
    val myDisplayName: String,
    val isGuest: Boolean
) : ViewModel() {

    val myFriendCode: String = SocialRepository.friendCodeForUid(currentUserId.orEmpty())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _friendSearchQuery = MutableStateFlow("")
    val friendSearchQuery: StateFlow<String> = _friendSearchQuery.asStateFlow()

    private val _codeLookupResult = MutableStateFlow<PublicUserProfile?>(null)
    val codeLookupResult: StateFlow<PublicUserProfile?> = _codeLookupResult.asStateFlow()

    private val _isSearchingCode = MutableStateFlow(false)
    val isSearchingCode: StateFlow<Boolean> = _isSearchingCode.asStateFlow()

    val directoryUsers: StateFlow<List<PublicUserProfile>> = (
        if (!isGuest && socialRepository != null && !currentUserId.isNullOrBlank()) {
            socialRepository.observeDirectoryUsers(currentUserId)
        } else {
            flowOf(emptyList())
        }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incomingRequests: StateFlow<List<FriendRequestRecord>> = (
        if (!isGuest && socialRepository != null && !currentUserId.isNullOrBlank()) {
            socialRepository.observeIncomingRequests(currentUserId)
        } else {
            flowOf(emptyList())
        }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val outgoingRequests: StateFlow<List<FriendRequestRecord>> = (
        if (!isGuest && socialRepository != null && !currentUserId.isNullOrBlank()) {
            socialRepository.observeOutgoingRequests(currentUserId)
        } else {
            flowOf(emptyList())
        }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friends: StateFlow<List<FriendshipRecord>> = (
        if (!isGuest && socialRepository != null && !currentUserId.isNullOrBlank()) {
            socialRepository.observeFriendships(currentUserId)
        } else {
            flowOf(emptyList())
        }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val cloudNotifications: StateFlow<List<AppNotificationItem>> = (
        if (!isGuest && socialRepository != null && !currentUserId.isNullOrBlank()) {
            socialRepository.observeNotifications(currentUserId)
        } else {
            flowOf(emptyList())
        }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val localStreakNotifications: StateFlow<List<AppNotificationItem>> =
        prefsAndStats?.streakNotifications ?: MutableStateFlow(emptyList())

    val allNotifications: StateFlow<List<AppNotificationItem>> = combine(
        cloudNotifications,
        localStreakNotifications
    ) { cloud, streak ->
        (cloud + streak).sortedByDescending { it.timestampMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = combine(
        allNotifications,
        incomingRequests
    ) { notifs, incoming ->
        val unreadNotifs = notifs.count { !it.read }
        maxOf(unreadNotifs, incoming.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val filteredDirectoryUsers: StateFlow<List<PublicUserProfile>> = combine(
        directoryUsers,
        friendSearchQuery,
        codeLookupResult
    ) { dir, q, foundByCode ->
        val clean = q.trim().lowercase()
        val combined = buildList {
            if (foundByCode != null && foundByCode.userId != currentUserId) {
                add(foundByCode)
            }
            dir.forEach { u ->
                if (u.userId != currentUserId && none { it.userId == u.userId }) {
                    add(u)
                }
            }
        }
        if (clean.isBlank()) combined
        else combined.filter { u ->
            u.displayNameLower.contains(clean) ||
                u.displayName.lowercase().contains(clean) ||
                u.friendCode.lowercase().contains(clean)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var lastSyncedIntimacySig: String = ""

    init {
        prefsAndStats?.ensureDailyStreakBellNotice()
        if (!isGuest && socialRepository != null && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                friends.collect { list ->
                    val best = list.maxWithOrNull(
                        compareBy<FriendshipRecord> { it.intimacyPoints }
                            .thenBy { StreakIntimacyHelper.effectiveStreakCount(it) }
                    )
                    val sig = "${list.size}|${best?.friendName.orEmpty()}|${best?.let { StreakIntimacyHelper.effectiveStreakCount(it) } ?: 0}|${best?.intimacyPoints ?: 0}"
                    if (sig != lastSyncedIntimacySig && list.isNotEmpty()) {
                        lastSyncedIntimacySig = sig
                        socialRepository.syncPublicIntimacySummary(currentUserId, list)
                    }
                }
            }
        }
    }

    fun syncProfile(
        grade: Int,
        isOnline: Boolean,
        avatarId: String = "google",
        photoUrl: String = ""
    ) {
        if (isGuest || socialRepository == null || currentUserId.isNullOrBlank()) return
        viewModelScope.launch {
            socialRepository.syncPublicProfile(
                uid = currentUserId,
                displayName = myDisplayName,
                grade = grade,
                isOnline = isOnline,
                avatarId = avatarId,
                photoUrl = photoUrl
            )
        }
    }

    fun declineGameInvite(item: AppNotificationItem, gameType: com.example.data.OnlineGameType, roomCode: String) {
        markNotificationRead(item)
        if (isGuest || socialRepository == null || currentUserId.isNullOrBlank()) return
        if (item.fromUid.isBlank()) return
        viewModelScope.launch {
            socialRepository.declineGameInvite(
                myUid = currentUserId,
                myName = myDisplayName,
                inviterUid = item.fromUid,
                roomCode = roomCode,
                gameType = gameType
            ).onSuccess {
                _statusMessage.value = "Đã từ chối lời mời của ${item.fromName.ifBlank { "bạn bè" }}."
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _friendSearchQuery.value = query
        val cleaned = query.trim().uppercase()
        if (cleaned.length >= 6 && !isGuest && socialRepository != null) {
            viewModelScope.launch {
                _isSearchingCode.value = true
                val res = socialRepository.findUserByFriendCode(cleaned)
                _isSearchingCode.value = false
                _codeLookupResult.value = res.getOrNull()
            }
        } else {
            _codeLookupResult.value = null
        }
    }

    fun searchByExactFriendCode(code: String) {
        if (isGuest || socialRepository == null) {
            _statusMessage.value = "Hãy đăng nhập Google để tìm bạn qua mã kết bạn."
            return
        }
        val cleaned = code.trim().uppercase()
        if (cleaned.length < 4) {
            _statusMessage.value = "Nhập tối thiểu 4 ký tự mã kết bạn."
            return
        }
        viewModelScope.launch {
            _isSearchingCode.value = true
            val res = socialRepository.findUserByFriendCode(cleaned)
            _isSearchingCode.value = false
            res.onSuccess { found ->
                _codeLookupResult.value = found
                if (found == null) {
                    _statusMessage.value = "Không tìm thấy học sinh có mã $cleaned."
                }
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Không tìm được người dùng."
            }
        }
    }

    fun sendFriendRequest(target: PublicUserProfile) {
        if (isGuest || socialRepository == null || currentUserId.isNullOrBlank()) {
            _statusMessage.value = "Vui lòng đăng nhập tài khoản Google để kết bạn."
            return
        }
        viewModelScope.launch {
            val res = socialRepository.sendFriendRequest(
                myUid = currentUserId,
                myName = myDisplayName,
                target = target
            )
            res.onSuccess {
                _statusMessage.value = "Đã gửi lời mời kết bạn tới ${target.displayName}."
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Không gửi được lời mời."
            }
        }
    }

    fun respondToRequest(request: FriendRequestRecord, accept: Boolean) {
        if (isGuest || socialRepository == null || currentUserId.isNullOrBlank()) return
        viewModelScope.launch {
            val res = socialRepository.respondToFriendRequest(
                requestId = request.id,
                fromUid = request.fromUid,
                fromName = request.fromName,
                fromCode = request.fromCode,
                myUid = currentUserId,
                myName = myDisplayName,
                accept = accept
            )
            res.onSuccess {
                _statusMessage.value = if (accept) {
                    "Đã kết bạn với ${request.fromName}!"
                } else {
                    "Đã từ chối lời mời của ${request.fromName}."
                }
                // Also mark matching notification as read
                cloudNotifications.value
                    .filter { !it.read && it.refId == request.id }
                    .forEach { socialRepository.markNotificationRead(currentUserId, it.id) }
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Thao tác thất bại."
            }
        }
    }

    fun respondToRequestById(requestId: String, fromUid: String, fromName: String, accept: Boolean, notifId: String) {
        if (isGuest || socialRepository == null || currentUserId.isNullOrBlank()) return
        val match = incomingRequests.value.firstOrNull { it.id == requestId }
        val resolvedFromUid = match?.fromUid?.ifBlank { fromUid } ?: fromUid
        val resolvedFromName = match?.fromName?.ifBlank { fromName } ?: fromName
        val resolvedFromCode = match?.fromCode ?: SocialRepository.friendCodeForUid(resolvedFromUid)
        viewModelScope.launch {
            val res = socialRepository.respondToFriendRequest(
                requestId = requestId,
                fromUid = resolvedFromUid,
                fromName = resolvedFromName,
                fromCode = resolvedFromCode,
                myUid = currentUserId,
                myName = myDisplayName,
                accept = accept
            )
            res.onSuccess {
                socialRepository.markNotificationRead(currentUserId, notifId)
                _statusMessage.value = if (accept) "Đã kết bạn với $resolvedFromName!" else "Đã từ chối lời mời."
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Không xử lý được lời mời."
            }
        }
    }

    fun removeFriend(friend: FriendshipRecord) {
        if (isGuest || socialRepository == null || currentUserId.isNullOrBlank()) return
        viewModelScope.launch {
            socialRepository.removeFriendship(friend.id, currentUserId).onSuccess {
                _statusMessage.value = "Đã xóa ${friend.friendName} khỏi danh sách bạn bè."
            }
        }
    }

    fun respondToChatStreak(item: AppNotificationItem, accept: Boolean) {
        if (isGuest || socialRepository == null || currentUserId.isNullOrBlank()) return
        if (item.refId.isBlank()) return
        viewModelScope.launch {
            socialRepository.respondToChatStreakRequest(
                pairId = item.refId,
                myUid = currentUserId,
                myName = myDisplayName,
                requesterUid = item.fromUid,
                accept = accept,
                notifId = item.id
            ).onSuccess {
                _statusMessage.value = if (accept) {
                    "Đã bật chuỗi lửa cùng ${item.fromName.ifBlank { "bạn bè" }}! Nhắn 3 tin/ngày để thắp lửa trại nhé."
                } else {
                    "Đã từ chối lời mời chuỗi."
                }
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Không xử lý được lời mời chuỗi."
            }
        }
    }

    fun markNotificationRead(item: AppNotificationItem) {
        if (item.isLocalStreak) {
            prefsAndStats?.markStreakNotificationRead(item.id)
        } else if (!isGuest && socialRepository != null && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                socialRepository.markNotificationRead(currentUserId, item.id)
            }
        }
    }

    fun markAllNotificationsRead() {
        prefsAndStats?.markAllStreakNotificationsRead()
        if (!isGuest && socialRepository != null && !currentUserId.isNullOrBlank()) {
            val unreadCloud = cloudNotifications.value.filter { !it.read }.map { it.id }
            if (unreadCloud.isNotEmpty()) {
                viewModelScope.launch {
                    socialRepository.markAllNotificationsRead(currentUserId, unreadCloud)
                }
            }
        }
    }

    fun deleteNotification(item: AppNotificationItem) {
        if (item.isLocalStreak) {
            prefsAndStats?.deleteStreakNotification(item.id)
        } else if (!isGuest && socialRepository != null && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                socialRepository.deleteNotification(currentUserId, item.id)
            }
        }
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }
}
