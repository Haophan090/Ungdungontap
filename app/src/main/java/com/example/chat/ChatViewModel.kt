package com.example.chat

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiModelOption
import com.example.data.AiTutorRepository
import com.example.data.CampfireCelebration
import com.example.data.FriendshipRecord
import com.example.data.OnlineGameType
import com.example.data.SocialRepository
import com.example.data.StreakIntimacyHelper
import com.example.model.ChatMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ChatViewModel(
    private val socialRepository: SocialRepository?,
    private val aiRepository: AiTutorRepository = AiTutorRepository(),
    val currentUserId: String?,
    private val myDisplayName: String,
    private val isGuest: Boolean
) : ViewModel() {

    val friends: StateFlow<List<FriendshipRecord>> = if (socialRepository != null && currentUserId != null) {
        socialRepository.observeFriendships(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    private val _selectedFriend = MutableStateFlow<FriendshipRecord?>(null)
    val selectedFriend: StateFlow<FriendshipRecord?> = _selectedFriend.asStateFlow()

    private val _messages = MutableStateFlow<List<DirectMessageItem>>(emptyList())
    val messages: StateFlow<List<DirectMessageItem>> = _messages.asStateFlow()

    private val _isFriendTyping = MutableStateFlow(false)
    val isFriendTyping: StateFlow<Boolean> = _isFriendTyping.asStateFlow()

    private val _isAiReplying = MutableStateFlow(false)
    val isAiReplying: StateFlow<Boolean> = _isAiReplying.asStateFlow()

    private val _aiReplyingModelName = MutableStateFlow("")
    val aiReplyingModelName: StateFlow<String> = _aiReplyingModelName.asStateFlow()

    private val _isUploadingMedia = MutableStateFlow(false)
    val isUploadingMedia: StateFlow<Boolean> = _isUploadingMedia.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _campfireCelebration = MutableStateFlow<CampfireCelebration?>(null)
    val campfireCelebration: StateFlow<CampfireCelebration?> = _campfireCelebration.asStateFlow()

    private var appContext: Context? = null
    private var messagesJob: Job? = null
    private var typingObserveJob: Job? = null
    private var typingClearJob: Job? = null
    private var lastTypingSentMs: Long = 0L
    private val celebratedKeysInMemory = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            friends.collect { list ->
                val cur = _selectedFriend.value
                if (cur != null) {
                    val fresh = list.firstOrNull { it.friendUid == cur.friendUid }
                    if (fresh != null) {
                        _selectedFriend.value = fresh
                        maybeTriggerCampfireForFriend(fresh)
                    }
                }
            }
        }
    }

    fun attachCacheContext(context: Context) {
        appContext = context.applicationContext
    }

    private fun hasCelebratedToday(pairId: String, today: String): Boolean {
        val key = "${pairId}_$today"
        if (key in celebratedKeysInMemory) return true
        val prefs = appContext?.getSharedPreferences("campfire_celebrated_prefs", Context.MODE_PRIVATE)
        return prefs?.getBoolean(key, false) == true
    }

    private fun markCelebratedToday(pairId: String, today: String) {
        val key = "${pairId}_$today"
        celebratedKeysInMemory.add(key)
        appContext?.getSharedPreferences("campfire_celebrated_prefs", Context.MODE_PRIVATE)
            ?.edit()
            ?.putBoolean(key, true)
            ?.apply()
    }

    private fun maybeTriggerCampfireForFriend(friend: FriendshipRecord) {
        if (!StreakIntimacyHelper.isLitToday(friend)) return
        val today = StreakIntimacyHelper.todayKey()
        if (hasCelebratedToday(friend.id, today)) return
        markCelebratedToday(friend.id, today)
        val streakDays = StreakIntimacyHelper.effectiveStreakCount(friend).coerceAtLeast(1)
        _campfireCelebration.value = CampfireCelebration(
            friendName = friend.friendName,
            streakDays = streakDays,
            intimacyPoints = friend.intimacyPoints,
            hearts = StreakIntimacyHelper.heartsCount(friend.intimacyPoints),
            tierLabel = StreakIntimacyHelper.tierLabel(friend.intimacyPoints)
        )
    }

    fun dismissCampfireCelebration() {
        _campfireCelebration.value = null
    }

    private fun roomIdFor(myUid: String, friendUid: String): String =
        if (myUid < friendUid) "${myUid}_$friendUid" else "${friendUid}_$myUid"

    private fun cacheFileFor(roomId: String): File? {
        val ctx = appContext ?: return null
        val dir = File(ctx.filesDir, "chat_cache").apply { mkdirs() }
        val safeName = roomId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return File(dir, "$safeName.json")
    }

    private suspend fun saveRoomCache(roomId: String, list: List<DirectMessageItem>) = withContext(Dispatchers.IO) {
        val file = cacheFileFor(roomId) ?: return@withContext
        runCatching {
            val arr = JSONArray()
            list.takeLast(250).forEach { m ->
                val obj = JSONObject().apply {
                    put("id", m.id)
                    put("senderId", m.senderId)
                    put("senderName", m.senderName)
                    put("receiverId", m.receiverId)
                    put("text", m.text)
                    put("type", m.type)
                    put("mediaUrl", m.mediaUrl)
                    put("stickerId", m.stickerId)
                    put("stickerPackId", m.stickerPackId)
                    put("gameRoomCode", m.gameRoomCode)
                    put("aiModelLabel", m.aiModelLabel)
                    put("recalled", m.recalled)
                    put("recalledAtMs", m.recalledAtMs)
                    put("timestampMillis", m.timestampMillis)
                    val rx = JSONObject()
                    m.reactions.forEach { (k, v) -> rx.put(k, v) }
                    put("reactions", rx)
                    val delArr = JSONArray()
                    m.deletedFor.forEach { delArr.put(it) }
                    put("deletedFor", delArr)
                }
                arr.put(obj)
            }
            file.writeText(arr.toString())
        }
    }

    private suspend fun loadRoomCache(roomId: String): List<DirectMessageItem> = withContext(Dispatchers.IO) {
        val file = cacheFileFor(roomId) ?: return@withContext emptyList()
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rxObj = o.optJSONObject("reactions")
                    val reactions = buildMap {
                        if (rxObj != null) {
                            val keys = rxObj.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                val v = rxObj.optString(k)
                                if (v.isNotBlank()) put(k, v)
                            }
                        }
                    }
                    val delArr = o.optJSONArray("deletedFor")
                    val deletedFor = buildList {
                        if (delArr != null) {
                            for (j in 0 until delArr.length()) {
                                delArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                    }
                    add(
                        DirectMessageItem(
                            id = o.optString("id"),
                            senderId = o.optString("senderId"),
                            senderName = o.optString("senderName"),
                            receiverId = o.optString("receiverId"),
                            text = o.optString("text"),
                            type = o.optString("type", "TEXT"),
                            mediaUrl = o.optString("mediaUrl"),
                            stickerId = o.optString("stickerId"),
                            stickerPackId = o.optString("stickerPackId"),
                            gameRoomCode = o.optString("gameRoomCode"),
                            aiModelLabel = o.optString("aiModelLabel"),
                            reactions = reactions,
                            recalled = o.optBoolean("recalled", false),
                            recalledAtMs = o.optLong("recalledAtMs", 0L),
                            deletedFor = deletedFor,
                            timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun selectFriend(friend: FriendshipRecord?) {
        val previous = _selectedFriend.value
        val myUid = currentUserId
        if (previous != null && myUid != null && previous.friendUid != friend?.friendUid) {
            clearTypingNow(roomIdFor(myUid, previous.friendUid), myUid)
        }
        messagesJob?.cancel()
        typingObserveJob?.cancel()
        typingClearJob?.cancel()
        _isFriendTyping.value = false
        _isAiReplying.value = false
        _selectedFriend.value = friend

        if (friend != null && myUid != null && socialRepository != null) {
            val chatRoomId = roomIdFor(myUid, friend.friendUid)
            // Restore auto-saved local history instantly while Firestore syncs live
            viewModelScope.launch {
                val cached = loadRoomCache(chatRoomId)
                if (_selectedFriend.value?.friendUid == friend.friendUid && _messages.value.isEmpty() && cached.isNotEmpty()) {
                    _messages.value = cached
                }
            }
            observeMessages(chatRoomId)
            observeTyping(chatRoomId, friend.friendUid)
        } else {
            _messages.value = emptyList()
        }
    }

    private fun observeMessages(chatRoomId: String) {
        messagesJob = viewModelScope.launch {
            socialRepository?.observeDirectMessages(chatRoomId)?.collect { list ->
                _messages.value = list
                // Automatically persist every conversation update locally
                saveRoomCache(chatRoomId, list)
            }
        }
    }

    private fun observeTyping(chatRoomId: String, friendUid: String) {
        typingObserveJob = viewModelScope.launch {
            socialRepository?.observeTypingStatus(chatRoomId, friendUid)?.collect { typing ->
                _isFriendTyping.value = typing
            }
        }
    }

    fun onComposerTextChanged(newText: String) {
        val friend = _selectedFriend.value ?: return
        val myUid = currentUserId ?: return
        if (isGuest || socialRepository == null) return
        val roomId = roomIdFor(myUid, friend.friendUid)

        typingClearJob?.cancel()
        if (newText.isBlank()) {
            clearTypingNow(roomId, myUid)
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastTypingSentMs > 2_500L) {
            lastTypingSentMs = now
            viewModelScope.launch {
                socialRepository.setTypingStatus(roomId, myUid, myDisplayName.ifBlank { "Bạn học" }, true)
            }
        }

        typingClearJob = viewModelScope.launch {
            delay(4_500L)
            socialRepository.setTypingStatus(roomId, myUid, myDisplayName.ifBlank { "Bạn học" }, false)
            lastTypingSentMs = 0L
        }
    }

    private fun clearTypingNow(roomId: String, myUid: String) {
        typingClearJob?.cancel()
        lastTypingSentMs = 0L
        if (socialRepository == null || isGuest) return
        viewModelScope.launch {
            socialRepository.setTypingStatus(roomId, myUid, myDisplayName.ifBlank { "Bạn học" }, false)
        }
    }

    fun sendSticker(sticker: StickerItem) {
        val remoteUrl = if (sticker.remoteUrl.startsWith("https://")) sticker.remoteUrl else ""
        sendMessage(
            text = sticker.fallbackEmoji + " " + sticker.label,
            type = "STICKER",
            mediaUrl = remoteUrl,
            stickerId = sticker.id,
            stickerPackId = sticker.packId
        )
    }

    fun sendSharedKeyboardMedia(media: SavedKeyboardMedia) {
        val friend = _selectedFriend.value ?: return
        val myUid = currentUserId
        if (isGuest || myUid == null || socialRepository == null) {
            _statusMessage.value = "Vui lòng đăng nhập Google để gửi GIF cho bạn bè."
            return
        }
        val chatRoomId = roomIdFor(myUid, friend.friendUid)
        clearTypingNow(chatRoomId, myUid)

        viewModelScope.launch {
            _isUploadingMedia.value = true
            try {
                val uploadRes = socialRepository.uploadChatMedia(
                    chatRoomId = chatRoomId,
                    senderUid = myUid,
                    file = media.file,
                    mediaId = media.mediaId,
                    ext = media.ext,
                    mimeType = media.mimeType
                )
                uploadRes.onSuccess { mediaRef ->
                    sendMessage(
                        text = "",
                        type = if (media.isGif) "GIF" else "PHOTO",
                        mediaUrl = mediaRef
                    )
                }.onFailure { err ->
                    _statusMessage.value = err.message ?: "Không gửi được GIF. Vui lòng thử lại."
                }
            } finally {
                _isUploadingMedia.value = false
            }
        }
    }

    suspend fun resolveSharedMediaFile(context: Context, mediaUrl: String): File? {
        val ref = StickerDownloadManager.parseChatMediaRef(mediaUrl) ?: return null
        val target = StickerDownloadManager.keyboardMediaFile(context, ref.mediaId, ref.ext)
        if (target.exists() && target.length() > 0L) return target
        val friend = _selectedFriend.value ?: return null
        val myUid = currentUserId ?: return null
        val repo = socialRepository ?: return null
        val chatRoomId = roomIdFor(myUid, friend.friendUid)
        return repo.downloadChatMediaToFile(
            chatRoomId = chatRoomId,
            mediaId = ref.mediaId,
            totalChunks = ref.totalChunks,
            targetFile = target
        ).getOrNull()
    }

    fun sendMessage(
        text: String,
        type: String = "TEXT",
        mediaUrl: String = "",
        stickerId: String = "",
        stickerPackId: String = "",
        gameRoomCode: String = ""
    ) {
        val friend = _selectedFriend.value ?: return
        val myUid = currentUserId ?: if (isGuest) "guest_${System.currentTimeMillis()}" else return
        val chatRoomId = roomIdFor(myUid, friend.friendUid)
        clearTypingNow(chatRoomId, myUid)

        val msg = DirectMessageItem(
            id = "msg_${System.currentTimeMillis()}_${(0..999).random()}",
            senderId = myUid,
            senderName = myDisplayName.ifBlank { "Bạn học" },
            receiverId = friend.friendUid,
            text = text,
            type = type,
            mediaUrl = mediaUrl,
            stickerId = stickerId,
            stickerPackId = stickerPackId,
            gameRoomCode = gameRoomCode,
            timestampMillis = System.currentTimeMillis()
        )

        viewModelScope.launch {
            val sent = socialRepository?.sendDirectMessage(chatRoomId, msg)
            if (sent?.isSuccess == true && !isGuest && currentUserId != null && socialRepository != null && type != "AI_REPLY") {
                val lit = socialRepository.recordChatMessageForStreak(
                    pairId = friend.id,
                    myUid = currentUserId,
                    myName = myDisplayName,
                    friendUid = friend.friendUid
                ).getOrNull()
                if (lit != null) {
                    val today = StreakIntimacyHelper.todayKey()
                    if (!hasCelebratedToday(friend.id, today)) {
                        markCelebratedToday(friend.id, today)
                        _campfireCelebration.value = lit
                    }
                }
            }
        }

        if (type == "TEXT") {
            val taggedModel = detectTaggedGeminiModel(text)
            if (taggedModel != null) {
                triggerGeminiGroupReply(
                    chatRoomId = chatRoomId,
                    friend = friend,
                    userMessageText = text,
                    modelOption = taggedModel
                )
            }
        }
    }

    fun recallMessage(message: DirectMessageItem) {
        val friend = _selectedFriend.value ?: return
        val myUid = currentUserId ?: return
        if (isGuest || socialRepository == null) return
        if (message.senderId != myUid || message.recalled) return
        val chatRoomId = roomIdFor(myUid, friend.friendUid)

        viewModelScope.launch {
            val res = socialRepository.recallMessage(
                chatRoomId = chatRoomId,
                messageId = message.id,
                senderUid = myUid,
                mediaRefToDelete = message.mediaUrl
            )
            res.onSuccess {
                _statusMessage.value = "Đã thu hồi tin nhắn cho cả hai."
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Không thu hồi được tin nhắn."
            }
        }
    }

    fun deleteMessageForMe(message: DirectMessageItem) {
        val friend = _selectedFriend.value ?: return
        val myUid = currentUserId ?: return
        if (isGuest || socialRepository == null) return
        val chatRoomId = roomIdFor(myUid, friend.friendUid)

        viewModelScope.launch {
            val res = socialRepository.deleteMessageForMe(
                chatRoomId = chatRoomId,
                messageId = message.id,
                uid = myUid
            )
            res.onSuccess {
                _statusMessage.value = "Đã xoá tin nhắn ở phía bạn."
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Không xoá được tin nhắn."
            }
        }
    }

    fun forwardMessageToFriends(
        context: Context,
        message: DirectMessageItem,
        targetFriends: List<FriendshipRecord>
    ) {
        if (targetFriends.isEmpty() || message.recalled) return
        val myUid = currentUserId ?: return
        val repo = socialRepository ?: return

        viewModelScope.launch {
            _isUploadingMedia.value = true
            try {
                val parsedMediaRef = StickerDownloadManager.parseChatMediaRef(message.mediaUrl)
                val cachedSourceFile: File? = if (parsedMediaRef != null) {
                    resolveSharedMediaFile(context, message.mediaUrl)
                } else {
                    null
                }

                var sentCount = 0
                for (target in targetFriends) {
                    val targetRoomId = roomIdFor(myUid, target.friendUid)
                    var targetMediaUrl = message.mediaUrl
                    if (parsedMediaRef != null && cachedSourceFile != null && cachedSourceFile.exists()) {
                        val newMediaId = "kb_${System.currentTimeMillis()}_${(100..999).random()}"
                        val mime = when (parsedMediaRef.ext) {
                            "webp" -> "image/webp"
                            "png" -> "image/png"
                            "jpg" -> "image/jpeg"
                            else -> "image/gif"
                        }
                        val upload = repo.uploadChatMedia(
                            chatRoomId = targetRoomId,
                            senderUid = myUid,
                            file = cachedSourceFile,
                            mediaId = newMediaId,
                            ext = parsedMediaRef.ext,
                            mimeType = mime
                        )
                        targetMediaUrl = upload.getOrNull() ?: continue
                    }

                    val fwdMsg = DirectMessageItem(
                        id = "msg_${System.currentTimeMillis()}_${(100..999).random()}",
                        senderId = myUid,
                        senderName = myDisplayName.ifBlank { "Bạn học" },
                        receiverId = target.friendUid,
                        text = message.text,
                        type = if (message.type == "AI_REPLY") "TEXT" else message.type,
                        mediaUrl = targetMediaUrl,
                        stickerId = message.stickerId,
                        stickerPackId = message.stickerPackId,
                        gameRoomCode = message.gameRoomCode,
                        timestampMillis = System.currentTimeMillis()
                    )
                    if (repo.sendDirectMessage(targetRoomId, fwdMsg).isSuccess) {
                        sentCount++
                    }
                }
                _statusMessage.value = if (sentCount > 0) {
                    "Đã chia sẻ tin nhắn tới $sentCount người bạn!"
                } else {
                    "Không chia sẻ được tin nhắn. Vui lòng thử lại."
                }
            } finally {
                _isUploadingMedia.value = false
            }
        }
    }

    private fun detectTaggedGeminiModel(raw: String): AiModelOption? {
        val lower = raw.lowercase()
        return when {
            lower.contains("@gemini flash lite") || lower.contains("@gemini-flash-lite") || lower.contains("@flash lite") ->
                AiModelOption.FLASH_LITE
            lower.contains("@gemini hydrogen") || lower.contains("@gemini-hydrogen") || lower.contains("@hydrogen") ->
                AiModelOption.HYDROGEN
            lower.contains("@gemini flash") || lower.contains("@gemini-flash") || lower.contains("@flash") ->
                AiModelOption.FLASH
            else -> null
        }
    }

    private fun triggerGeminiGroupReply(
        chatRoomId: String,
        friend: FriendshipRecord,
        userMessageText: String,
        modelOption: AiModelOption
    ) {
        val cleanQuestion = userMessageText
            .replace(Regex("@gemini\\s*(flash\\s*lite|hydrogen|flash)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("@(flash\\s*lite|hydrogen|flash)", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { "Xin chào! Hãy hỗ trợ cuộc trò chuyện giữa mình và ${friend.friendName}." }

        val recentContext = _messages.value
            .filterNot { it.recalled || (currentUserId != null && currentUserId in it.deletedFor) }
            .takeLast(6)
            .map { m ->
                val role = if (m.senderId.startsWith("ai_gemini_")) "model" else "user"
                ChatMessage(
                    id = m.id,
                    role = role,
                    text = if (role == "model") m.text else "${m.senderName}: ${m.text}"
                )
            }

        val promptWithParticipants =
            "Bạn đang tham gia cuộc trò chuyện giữa $myDisplayName và ${friend.friendName} (vì được tag @${modelOption.displayName}). " +
                "Hãy trả lời ngắn gọn, thân thiện, hữu ích và chính xác bằng tiếng Việt.\n" +
                "$myDisplayName hỏi: $cleanQuestion"

        viewModelScope.launch {
            _isAiReplying.value = true
            _aiReplyingModelName.value = modelOption.displayName
            try {
                val reply = aiRepository.streamTutorReply(
                    history = recentContext,
                    promptText = promptWithParticipants,
                    attachedImage = null,
                    modelOption = modelOption,
                    compactMode = modelOption == AiModelOption.FLASH_LITE,
                    onChunk = { }
                ).trim()

                if (reply.isNotBlank()) {
                    val aiMsg = DirectMessageItem(
                        id = "ai_${System.currentTimeMillis()}_${(0..999).random()}",
                        senderId = "ai_gemini_${modelOption.name.lowercase()}",
                        senderName = modelOption.displayName,
                        receiverId = friend.friendUid,
                        text = reply,
                        type = "AI_REPLY",
                        aiModelLabel = modelOption.displayName,
                        timestampMillis = System.currentTimeMillis()
                    )
                    socialRepository?.sendDirectMessage(chatRoomId, aiMsg)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val raw = e.localizedMessage.orEmpty().lowercase()
                val friendlyErr = when {
                    "firebaseapp" in raw || "not initialized" in raw ->
                        "Bản APK này chưa có cấu hình Firebase để gọi AI."
                    "timeout" in raw || "timed out" in raw ->
                        "AI phản hồi quá thời gian chờ, bạn hãy nhắn hỏi lại nhé."
                    else -> e.localizedMessage ?: "Vui lòng thử lại sau."
                }
                val errMsg = DirectMessageItem(
                    id = "ai_err_${System.currentTimeMillis()}",
                    senderId = "ai_gemini_${modelOption.name.lowercase()}",
                    senderName = modelOption.displayName,
                    receiverId = friend.friendUid,
                    text = "⚠️ Không gọi được ${modelOption.displayName}: $friendlyErr",
                    type = "AI_REPLY",
                    aiModelLabel = modelOption.displayName,
                    timestampMillis = System.currentTimeMillis()
                )
                socialRepository?.sendDirectMessage(chatRoomId, errMsg)
            } finally {
                _isAiReplying.value = false
                _aiReplyingModelName.value = ""
            }
        }
    }

    fun toggleReaction(messageId: String, emoji: String) {
        val friend = _selectedFriend.value ?: return
        val myUid = currentUserId ?: return
        if (isGuest || socialRepository == null) return
        val roomId = roomIdFor(myUid, friend.friendUid)
        viewModelScope.launch {
            socialRepository.toggleMessageReaction(roomId, messageId, myUid, emoji)
        }
    }

    fun sendGameInvite(roomCode: String) {
        sendMessage("Đã mời bạn tham gia phòng Cờ Vua $roomCode", type = "GAME_INVITE", gameRoomCode = roomCode)
        val friend = _selectedFriend.value
        if (friend != null && currentUserId != null && socialRepository != null) {
            viewModelScope.launch {
                socialRepository.inviteFriendToGame(
                    myUid = currentUserId,
                    myName = myDisplayName,
                    friendUid = friend.friendUid,
                    roomCode = roomCode,
                    gameType = OnlineGameType.CHESS,
                    teamSize = 1
                )
            }
        }
    }

    fun sendStreakRequest() {
        val friend = _selectedFriend.value ?: return
        val myUid = currentUserId
        val repo = socialRepository
        if (isGuest || myUid.isNullOrBlank() || repo == null) {
            _statusMessage.value = "Vui lòng đăng nhập Google để gửi chuỗi nhắn tin."
            return
        }
        when (friend.streakStatus) {
            "ACTIVE" -> {
                if (StreakIntimacyHelper.isLitToday(friend)) {
                    _statusMessage.value = "Chuỗi ${StreakIntimacyHelper.effectiveStreakCount(friend)} ngày đã thắp sáng hôm nay!"
                } else {
                    val cur = StreakIntimacyHelper.todayMessageProgress(friend)
                    _statusMessage.value = "Hôm nay đã gửi $cur/${StreakIntimacyHelper.DAILY_MESSAGE_TARGET} tin nhắn để thắp lửa trại."
                }
                return
            }
            "PENDING" -> {
                if (friend.streakRequesterUid == myUid) {
                    _statusMessage.value = "Đang chờ ${friend.friendName} đồng ý chuỗi lửa trong Thông báo..."
                } else {
                    _statusMessage.value = "${friend.friendName} đã gửi lời mời chuỗi cho bạn!"
                }
                return
            }
        }
        viewModelScope.launch {
            repo.sendChatStreakRequest(
                pairId = friend.id,
                myUid = myUid,
                myName = myDisplayName,
                friendUid = friend.friendUid
            ).onSuccess {
                _statusMessage.value = "Đã gửi lời mời thắp chuỗi lửa tới ${friend.friendName}!"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Không gửi được lời mời chuỗi."
            }
        }
    }

    fun respondToIncomingStreak(accept: Boolean) {
        val friend = _selectedFriend.value ?: return
        val myUid = currentUserId ?: return
        val repo = socialRepository ?: return
        if (isGuest) return
        viewModelScope.launch {
            repo.respondToChatStreakRequest(
                pairId = friend.id,
                myUid = myUid,
                myName = myDisplayName,
                requesterUid = friend.streakRequesterUid.ifBlank { friend.friendUid },
                accept = accept
            ).onSuccess {
                _statusMessage.value = if (accept) {
                    "Đã bật chuỗi lửa! Nhắn ${StreakIntimacyHelper.DAILY_MESSAGE_TARGET} tin/ngày để thắp lửa trại."
                } else {
                    "Đã từ chối lời mời chuỗi."
                }
            }
        }
    }

    fun removeFriend(friend: FriendshipRecord) {
        val repo = socialRepository ?: return
        val myUid = currentUserId ?: return
        if (isGuest || myUid.isBlank()) return
        viewModelScope.launch {
            repo.removeFriendship(friend.id, myUid)
                .onSuccess {
                    if (_selectedFriend.value?.friendUid == friend.friendUid) {
                        selectFriend(null)
                    }
                    _statusMessage.value = "Đã xoá kết bạn với ${friend.friendName}."
                }
                .onFailure { err ->
                    _statusMessage.value = err.message ?: "Không xoá kết bạn được. Vui lòng thử lại."
                }
        }
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    override fun onCleared() {
        val friend = _selectedFriend.value
        val myUid = currentUserId
        if (friend != null && myUid != null) {
            clearTypingNow(roomIdFor(myUid, friend.friendUid), myUid)
        }
        messagesJob?.cancel()
        typingObserveJob?.cancel()
        typingClearJob?.cancel()
        super.onCleared()
    }
}
