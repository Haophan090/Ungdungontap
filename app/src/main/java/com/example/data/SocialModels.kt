package com.example.data

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class PublicUserProfile(
    val userId: String = "",
    val displayName: String = "",
    val displayNameLower: String = "",
    val friendCode: String = "",
    val grade: Int = 11,
    val isOnline: Boolean = true,
    val avatarId: String = "google",
    val photoUrl: String = "",
    val bestFriendName: String = "",
    val bestStreakCount: Int = 0,
    val bestIntimacyPoints: Int = 0,
    val friendsCount: Int = 0,
    val updatedAt: Timestamp? = null
)

data class FriendRequestRecord(
    val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromCode: String = "",
    val toUid: String = "",
    val toName: String = "",
    val toCode: String = "",
    val status: String = "PENDING",
    val createdAt: Timestamp? = null
)

data class FriendshipRecord(
    val id: String = "",
    val friendUid: String = "",
    val friendName: String = "",
    val friendCode: String = "",
    val streakStatus: String = "NONE", // NONE, PENDING, ACTIVE
    val streakRequesterUid: String = "",
    val streakCount: Int = 0,
    val streakDailyMsgCount: Int = 0,
    val streakDailyDate: String = "",
    val lastStreakDate: String = "",
    val intimacyPoints: Int = 0,
    val createdAt: Timestamp? = null
)

data class CampfireCelebration(
    val friendName: String,
    val streakDays: Int,
    val intimacyPoints: Int,
    val hearts: Int,
    val tierLabel: String
)

object StreakIntimacyHelper {
    const val DAILY_MESSAGE_TARGET = 3
    const val POINTS_PER_DAY = 20

    private fun dateFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = dateFormat().format(Date())

    fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return dateFormat().format(cal.time)
    }

    fun effectiveStreakCount(record: FriendshipRecord): Int {
        if (record.streakStatus != "ACTIVE" || record.streakCount <= 0) return 0
        val today = todayKey()
        val yesterday = yesterdayKey()
        return if (record.lastStreakDate == today || record.lastStreakDate == yesterday) {
            record.streakCount
        } else {
            0
        }
    }

    fun isLitToday(record: FriendshipRecord): Boolean =
        record.streakStatus == "ACTIVE" && record.lastStreakDate == todayKey()

    fun todayMessageProgress(record: FriendshipRecord): Int {
        if (record.streakDailyDate != todayKey()) return 0
        return record.streakDailyMsgCount.coerceAtLeast(0)
    }

    fun heartsCount(points: Int): Int = when {
        points >= 600 -> 5
        points >= 350 -> 4
        points >= 180 -> 3
        points >= 80 -> 2
        points >= 20 -> 1
        else -> 0
    }

    fun tierLabel(points: Int): String = when {
        points >= 600 -> "Huyền thoại"
        points >= 350 -> "BFF Lửa Trại"
        points >= 180 -> "Tri kỷ"
        points >= 80 -> "Bạn thân"
        points >= 20 -> "Thân thiết"
        else -> "Mới quen"
    }

    fun tierProgress(points: Int): Float = when {
        points >= 600 -> 1f
        points >= 350 -> (points - 350) / 250f
        points >= 180 -> (points - 180) / 170f
        points >= 80 -> (points - 80) / 100f
        points >= 20 -> (points - 20) / 60f
        else -> (points / 20f)
    }.coerceIn(0f, 1f)
}

enum class AppNotificationType {
    FRIEND_REQUEST,
    FRIEND_ACCEPTED,
    GAME_INVITE,
    GAME_INVITE_DECLINED,
    CHAT_STREAK_REQUEST,
    CHAT_STREAK_ACCEPTED,
    CHAT_STREAK_DECLINED,
    CHAT_STREAK_LIT,
    STREAK;

    companion object {
        fun fromRaw(raw: String): AppNotificationType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STREAK
    }
}

data class AppNotificationItem(
    val id: String,
    val type: AppNotificationType,
    val fromUid: String = "",
    val fromName: String = "",
    val title: String,
    val body: String,
    val refId: String = "",
    val read: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isLocalStreak: Boolean = false
)

enum class OnlineGameType(val label: String) {
    CHESS("Cờ Vua");

    companion object {
        fun fromRaw(raw: String): OnlineGameType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CHESS
    }
}

data class OnlineGameRoom(
    val roomCode: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val gameType: OnlineGameType = OnlineGameType.CHESS,
    val teamSize: Int = 1,
    val status: String = "WAITING",
    val participantUids: List<String> = emptyList(),
    val blueTeamUids: List<String> = emptyList(),
    val redTeamUids: List<String> = emptyList(),
    val playerNames: Map<String, String> = emptyMap(),
    val matchState: Map<String, Any?> = emptyMap()
)
