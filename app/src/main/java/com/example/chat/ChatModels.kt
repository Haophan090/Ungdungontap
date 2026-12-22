package com.example.chat

data class DirectMessageItem(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val receiverId: String = "",
    val text: String = "",
    val type: String = "TEXT", // TEXT, EMOJI, STICKER, GIF, PHOTO, VIDEO, GAME_INVITE, AI_REPLY
    val mediaUrl: String = "",
    val stickerId: String = "",
    val stickerPackId: String = "",
    val gameRoomCode: String = "",
    val aiModelLabel: String = "",
    val reactions: Map<String, String> = emptyMap(), // userId -> emoji
    val recalled: Boolean = false,
    val recalledAtMs: Long = 0L,
    val deletedFor: List<String> = emptyList(), // userIds who deleted this message for themselves only
    val timestampMillis: Long = System.currentTimeMillis()
)
