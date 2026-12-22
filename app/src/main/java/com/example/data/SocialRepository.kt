package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        fun friendCodeForUid(uid: String): String {
            if (uid.isBlank()) return "GUEST"
            var h1 = 1125899906842597L
            uid.forEach { ch ->
                h1 = h1 * 31L + ch.code.toLong()
            }
            val sb = StringBuilder("OT")
            var v = abs(h1)
            repeat(6) {
                sb.append(CODE_ALPHABET[(v % CODE_ALPHABET.length).toInt()])
                v = (v / CODE_ALPHABET.length) + 17L
            }
            return sb.toString()
        }

        fun pairIdFor(uidA: String, uidB: String): String =
            if (uidA < uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"

        fun generateRoomCode(): String {
            val sb = StringBuilder("CL")
            repeat(4) {
                sb.append(CODE_ALPHABET.random())
            }
            return sb.toString()
        }
    }

    private fun requireUid(expectedUid: String? = null): String {
        val current = auth.currentUser?.uid
            ?: throw IllegalStateException("Vui lòng đăng nhập tài khoản Google để dùng tính năng bạn bè & đấu Online.")
        if (expectedUid != null) {
            check(current == expectedUid) { "Tài khoản đăng nhập đã thay đổi." }
        }
        return current
    }

    suspend fun syncPublicProfile(
        uid: String,
        displayName: String,
        grade: Int,
        isOnline: Boolean = true,
        avatarId: String = "google",
        photoUrl: String = ""
    ): Result<PublicUserProfile> {
        val path = "publicUsers/$uid"
        return try {
            val safeUid = requireUid(uid)
            val safeName = displayName.trim().ifBlank { "Học sinh" }.take(80)
            val friendCode = friendCodeForUid(safeUid)
            val docRef = db.collection("publicUsers").document(safeUid)
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "displayNameLower" to safeName.lowercase(),
                "friendCode" to friendCode,
                "grade" to grade.coerceIn(6, 12),
                "isOnline" to isOnline,
                "avatarId" to avatarId.ifBlank { "google" }.take(32),
                "photoUrl" to photoUrl.take(512),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                payload["userId"] = safeUid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(
                PublicUserProfile(
                    userId = safeUid,
                    displayName = safeName,
                    displayNameLower = safeName.lowercase(),
                    friendCode = friendCode,
                    grade = grade.coerceIn(6, 12),
                    isOnline = isOnline,
                    avatarId = avatarId,
                    photoUrl = photoUrl
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeDirectoryUsers(myUid: String): Flow<List<PublicUserProfile>> = flow {
        val path = "publicUsers"
        emitAll(
            db.collection("publicUsers")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val uid = doc.getString("userId") ?: doc.id
                        if (uid == myUid) return@mapNotNull null
                        PublicUserProfile(
                            userId = uid,
                            displayName = doc.getString("displayName") ?: "Học sinh",
                            displayNameLower = doc.getString("displayNameLower") ?: "",
                            friendCode = doc.getString("friendCode") ?: friendCodeForUid(uid),
                            grade = (doc.getLong("grade") ?: 11L).toInt(),
                            isOnline = doc.getBoolean("isOnline") ?: false,
                            avatarId = doc.getString("avatarId") ?: "google",
                            photoUrl = doc.getString("photoUrl") ?: "",
                            bestFriendName = doc.getString("bestFriendName") ?: "",
                            bestStreakCount = (doc.getLong("bestStreakCount") ?: 0L).toInt(),
                            bestIntimacyPoints = (doc.getLong("bestIntimacyPoints") ?: 0L).toInt(),
                            friendsCount = (doc.getLong("friendsCount") ?: 0L).toInt(),
                            updatedAt = doc.getTimestamp("updatedAt")
                        )
                    }.sortedWith(
                        compareByDescending<PublicUserProfile> { it.isOnline }
                            .thenBy { it.displayNameLower }
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == myUid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun findUserByFriendCode(code: String): Result<PublicUserProfile?> {
        val path = "publicUsers"
        return try {
            requireUid()
            val cleaned = code.trim().uppercase()
            if (cleaned.length < 4) return Result.success(null)
            val snap = db.collection("publicUsers")
                .whereEqualTo("friendCode", cleaned)
                .limit(5)
                .get()
                .await()
            val doc = snap.documents.firstOrNull()
            val profile = doc?.let {
                PublicUserProfile(
                    userId = it.getString("userId") ?: it.id,
                    displayName = it.getString("displayName") ?: "Học sinh",
                    displayNameLower = it.getString("displayNameLower") ?: "",
                    friendCode = it.getString("friendCode") ?: cleaned,
                    grade = (it.getLong("grade") ?: 11L).toInt(),
                    isOnline = it.getBoolean("isOnline") ?: false,
                    avatarId = it.getString("avatarId") ?: "google",
                    photoUrl = it.getString("photoUrl") ?: "",
                    bestFriendName = it.getString("bestFriendName") ?: "",
                    bestStreakCount = (it.getLong("bestStreakCount") ?: 0L).toInt(),
                    bestIntimacyPoints = (it.getLong("bestIntimacyPoints") ?: 0L).toInt(),
                    friendsCount = (it.getLong("friendsCount") ?: 0L).toInt(),
                    updatedAt = it.getTimestamp("updatedAt")
                )
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeIncomingRequests(myUid: String): Flow<List<FriendRequestRecord>> = flow {
        val path = "friendRequests"
        emitAll(
            db.collection("friendRequests")
                .whereEqualTo("toUid", myUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val status = doc.getString("status") ?: "PENDING"
                        if (status != "PENDING") return@mapNotNull null
                        FriendRequestRecord(
                            id = doc.id,
                            fromUid = doc.getString("fromUid") ?: "",
                            fromName = doc.getString("fromName") ?: "Bạn học",
                            fromCode = doc.getString("fromCode") ?: "",
                            toUid = doc.getString("toUid") ?: myUid,
                            toName = doc.getString("toName") ?: "",
                            toCode = doc.getString("toCode") ?: "",
                            status = status,
                            createdAt = doc.getTimestamp("createdAt")
                        )
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == myUid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeOutgoingRequests(myUid: String): Flow<List<FriendRequestRecord>> = flow {
        val path = "friendRequests"
        emitAll(
            db.collection("friendRequests")
                .whereEqualTo("fromUid", myUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val status = doc.getString("status") ?: "PENDING"
                        if (status != "PENDING") return@mapNotNull null
                        FriendRequestRecord(
                            id = doc.id,
                            fromUid = doc.getString("fromUid") ?: myUid,
                            fromName = doc.getString("fromName") ?: "",
                            fromCode = doc.getString("fromCode") ?: "",
                            toUid = doc.getString("toUid") ?: "",
                            toName = doc.getString("toName") ?: "Bạn học",
                            toCode = doc.getString("toCode") ?: "",
                            status = status,
                            createdAt = doc.getTimestamp("createdAt")
                        )
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == myUid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeFriendships(myUid: String): Flow<List<FriendshipRecord>> = flow {
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("participantUids", myUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val participants = (doc.get("participantUids") as? List<*>)
                            ?.mapNotNull { it as? String }
                            .orEmpty()
                        val friendUid = participants.firstOrNull { it != myUid } ?: return@mapNotNull null
                        val namesMap = doc.get("names") as? Map<*, *>
                        val codesMap = doc.get("codes") as? Map<*, *>
                        FriendshipRecord(
                            id = doc.id,
                            friendUid = friendUid,
                            friendName = (namesMap?.get(friendUid) as? String) ?: "Bạn bè",
                            friendCode = (codesMap?.get(friendUid) as? String) ?: friendCodeForUid(friendUid),
                            streakStatus = doc.getString("streakStatus") ?: "NONE",
                            streakRequesterUid = doc.getString("streakRequesterUid") ?: "",
                            streakCount = (doc.getLong("streakCount") ?: 0L).toInt(),
                            streakDailyMsgCount = (doc.getLong("streakDailyMsgCount") ?: 0L).toInt(),
                            streakDailyDate = doc.getString("streakDailyDate") ?: "",
                            lastStreakDate = doc.getString("lastStreakDate") ?: "",
                            intimacyPoints = (doc.getLong("intimacyPoints") ?: 0L).toInt(),
                            createdAt = doc.getTimestamp("createdAt")
                        )
                    }.sortedBy { it.friendName.lowercase() }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == myUid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeNotifications(myUid: String): Flow<List<AppNotificationItem>> = flow {
        val path = "users/$myUid/notifications"
        emitAll(
            db.collection("users").document(myUid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.documents.map { doc ->
                        val ts: Timestamp? = doc.getTimestamp("createdAt")
                        AppNotificationItem(
                            id = doc.id,
                            type = AppNotificationType.fromRaw(doc.getString("type") ?: "STREAK"),
                            fromUid = doc.getString("fromUid") ?: "",
                            fromName = doc.getString("fromName") ?: "",
                            title = doc.getString("title") ?: "Thông báo",
                            body = doc.getString("body") ?: "",
                            refId = doc.getString("refId") ?: "",
                            read = doc.getBoolean("read") ?: false,
                            timestampMillis = ts?.toDate()?.time ?: System.currentTimeMillis(),
                            isLocalStreak = false
                        )
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == myUid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun sendFriendRequest(
        myUid: String,
        myName: String,
        target: PublicUserProfile
    ): Result<Unit> {
        val requestId = "${myUid}_${target.userId}"
        val path = "friendRequests/$requestId"
        return try {
            val uid = requireUid(myUid)
            if (target.userId == uid) {
                return Result.failure(IllegalArgumentException("Không thể gửi lời mời kết bạn cho chính mình."))
            }
            val safeMyName = myName.trim().ifBlank { "Bạn học" }.take(80)
            val myCode = friendCodeForUid(uid)
            val targetName = target.displayName.trim().ifBlank { "Bạn học" }.take(80)
            val targetCode = target.friendCode.ifBlank { friendCodeForUid(target.userId) }

            db.collection("friendRequests").document(requestId).set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to safeMyName,
                    "fromCode" to myCode,
                    "toUid" to target.userId,
                    "toName" to targetName,
                    "toCode" to targetCode,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val notifId = "fr_${uid.take(24)}_${System.currentTimeMillis()}"
            db.collection("users").document(target.userId).collection("notifications").document(notifId)
                .set(
                    mapOf(
                        "toUid" to target.userId,
                        "fromUid" to uid,
                        "fromName" to safeMyName,
                        "type" to "FRIEND_REQUEST",
                        "title" to "Lời mời kết bạn mới",
                        "body" to "$safeMyName ($myCode) đã gửi lời mời kết bạn cho bạn.",
                        "refId" to requestId,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToFriendRequest(
        requestId: String,
        fromUid: String,
        fromName: String,
        fromCode: String,
        myUid: String,
        myName: String,
        accept: Boolean
    ): Result<Unit> {
        val path = "friendRequests/$requestId"
        return try {
            val uid = requireUid(myUid)
            val safeMyName = myName.trim().ifBlank { "Bạn học" }.take(80)
            val myCode = friendCodeForUid(uid)

            db.collection("friendRequests").document(requestId).update(
                mapOf(
                    "status" to if (accept) "ACCEPTED" else "DECLINED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (accept && fromUid.isNotBlank() && fromUid != uid) {
                val pairId = pairIdFor(uid, fromUid)
                val safeFromName = fromName.trim().ifBlank { "Bạn học" }.take(80)
                val safeFromCode = fromCode.ifBlank { friendCodeForUid(fromUid) }
                db.collection("friendships").document(pairId).set(
                    mapOf(
                        "participantUids" to listOf(uid, fromUid),
                        "names" to mapOf(uid to safeMyName, fromUid to safeFromName),
                        "codes" to mapOf(uid to myCode, fromUid to safeFromCode),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val notifId = "fa_${uid.take(24)}_${System.currentTimeMillis()}"
                db.collection("users").document(fromUid).collection("notifications").document(notifId)
                    .set(
                        mapOf(
                            "toUid" to fromUid,
                            "fromUid" to uid,
                            "fromName" to safeMyName,
                            "type" to "FRIEND_ACCEPTED",
                            "title" to "Đã trở thành bạn bè",
                            "body" to "$safeMyName đã chấp nhận lời mời kết bạn của bạn!",
                            "refId" to pairId,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriendship(pairId: String, myUid: String): Result<Unit> {
        val path = "friendships/$pairId"
        return try {
            requireUid(myUid)
            db.collection("friendships").document(pairId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendChatStreakRequest(
        pairId: String,
        myUid: String,
        myName: String,
        friendUid: String
    ): Result<Unit> {
        val path = "friendships/$pairId"
        return try {
            val uid = requireUid(myUid)
            val safeName = myName.trim().ifBlank { "Bạn học" }.take(80)
            db.collection("friendships").document(pairId)
                .update(
                    mapOf(
                        "streakStatus" to "PENDING",
                        "streakRequesterUid" to uid,
                        "streakUpdatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            val notifId = "cstreak_req_${pairId}_${System.currentTimeMillis()}"
            db.collection("users").document(friendUid).collection("notifications").document(notifId)
                .set(
                    mapOf(
                        "toUid" to friendUid,
                        "fromUid" to uid,
                        "fromName" to safeName,
                        "type" to AppNotificationType.CHAT_STREAK_REQUEST.name,
                        "title" to "Lời mời thắp chuỗi lửa 🔥",
                        "body" to "$safeName muốn bắt đầu chuỗi nhắn tin hằng ngày cùng bạn để tăng độ thân mật!",
                        "refId" to pairId,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToChatStreakRequest(
        pairId: String,
        myUid: String,
        myName: String,
        requesterUid: String,
        accept: Boolean,
        notifId: String? = null
    ): Result<Unit> {
        val path = "friendships/$pairId"
        return try {
            val uid = requireUid(myUid)
            val safeName = myName.trim().ifBlank { "Bạn học" }.take(80)
            db.collection("friendships").document(pairId)
                .update(
                    mapOf(
                        "streakStatus" to if (accept) "ACTIVE" else "NONE",
                        "streakRequesterUid" to "",
                        "streakUpdatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            if (!notifId.isNullOrBlank()) {
                runCatching { markNotificationRead(uid, notifId) }
            }

            if (requesterUid.isNotBlank() && requesterUid != uid) {
                val replyNotifId = "cstreak_res_${pairId}_${System.currentTimeMillis()}"
                val type = if (accept) AppNotificationType.CHAT_STREAK_ACCEPTED else AppNotificationType.CHAT_STREAK_DECLINED
                val title = if (accept) "Đã đồng ý chuỗi lửa! 🔥" else "Lời mời chuỗi bị từ chối"
                val body = if (accept) {
                    "$safeName đã đồng ý thắp chuỗi cùng bạn. Nhắn ${StreakIntimacyHelper.DAILY_MESSAGE_TARGET} tin mỗi ngày để lửa trại bùng cháy nhé!"
                } else {
                    "$safeName hiện chưa sẵn sàng bật chuỗi nhắn tin."
                }
                runCatching {
                    db.collection("users").document(requesterUid).collection("notifications").document(replyNotifId)
                        .set(
                            mapOf(
                                "toUid" to requesterUid,
                                "fromUid" to uid,
                                "fromName" to safeName,
                                "type" to type.name,
                                "title" to title,
                                "body" to body,
                                "refId" to pairId,
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordChatMessageForStreak(
        pairId: String,
        myUid: String,
        myName: String,
        friendUid: String
    ): Result<CampfireCelebration?> {
        val path = "friendships/$pairId"
        return try {
            val uid = requireUid(myUid)
            val docRef = db.collection("friendships").document(pairId)
            val today = StreakIntimacyHelper.todayKey()
            val yesterday = StreakIntimacyHelper.yesterdayKey()

            val celebration = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) return@runTransaction null
                val status = snap.getString("streakStatus") ?: "NONE"
                if (status != "ACTIVE") return@runTransaction null
                val lastDate = snap.getString("lastStreakDate") ?: ""
                if (lastDate == today) return@runTransaction null

                val dailyDate = snap.getString("streakDailyDate") ?: ""
                val currentCount = if (dailyDate == today) {
                    (snap.getLong("streakDailyMsgCount") ?: 0L).toInt()
                } else {
                    0
                }
                val newDailyCount = currentCount + 1

                if (newDailyCount >= StreakIntimacyHelper.DAILY_MESSAGE_TARGET) {
                    val oldStreak = (snap.getLong("streakCount") ?: 0L).toInt()
                    val newStreak = if (lastDate == yesterday) oldStreak + 1 else 1
                    val oldPoints = (snap.getLong("intimacyPoints") ?: 0L).toInt()
                    val newPoints = oldPoints + StreakIntimacyHelper.POINTS_PER_DAY
                    val namesMap = snap.get("names") as? Map<*, *>
                    val friendName = (namesMap?.get(friendUid) as? String) ?: "Bạn bè"

                    tx.update(
                        docRef,
                        mapOf(
                            "streakCount" to newStreak,
                            "streakDailyMsgCount" to newDailyCount,
                            "streakDailyDate" to today,
                            "lastStreakDate" to today,
                            "intimacyPoints" to newPoints,
                            "streakUpdatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    CampfireCelebration(
                        friendName = friendName,
                        streakDays = newStreak,
                        intimacyPoints = newPoints,
                        hearts = StreakIntimacyHelper.heartsCount(newPoints),
                        tierLabel = StreakIntimacyHelper.tierLabel(newPoints)
                    )
                } else {
                    tx.update(
                        docRef,
                        mapOf(
                            "streakDailyMsgCount" to newDailyCount,
                            "streakDailyDate" to today,
                            "streakUpdatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    null
                }
            }.await()

            if (celebration != null && friendUid.isNotBlank() && friendUid != uid) {
                val safeName = myName.trim().ifBlank { "Bạn học" }.take(80)
                val notifId = "cstreak_lit_${pairId}_$today"
                runCatching {
                    db.collection("users").document(friendUid).collection("notifications").document(notifId)
                        .set(
                            mapOf(
                                "toUid" to friendUid,
                                "fromUid" to uid,
                                "fromName" to safeName,
                                "type" to AppNotificationType.CHAT_STREAK_LIT.name,
                                "title" to "Chuỗi lửa ngày ${celebration.streakDays} đã cháy! 🔥",
                                "body" to "Bạn và $safeName vừa tăng +${StreakIntimacyHelper.POINTS_PER_DAY} điểm thân mật (${celebration.tierLabel}).",
                                "refId" to pairId,
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                }
            }
            Result.success(celebration)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPublicIntimacySummary(
        myUid: String,
        friends: List<FriendshipRecord>
    ): Result<Unit> {
        val path = "publicUsers/$myUid"
        return try {
            val uid = requireUid(myUid)
            val best = friends.maxWithOrNull(
                compareBy<FriendshipRecord> { it.intimacyPoints }
                    .thenBy { StreakIntimacyHelper.effectiveStreakCount(it) }
            )
            val bestName = best?.friendName?.take(80).orEmpty()
            val bestStreak = best?.let { StreakIntimacyHelper.effectiveStreakCount(it) } ?: 0
            val bestPoints = best?.intimacyPoints ?: 0
            db.collection("publicUsers").document(uid)
                .update(
                    mapOf(
                        "bestFriendName" to bestName,
                        "bestStreakCount" to bestStreak,
                        "bestIntimacyPoints" to bestPoints,
                        "friendsCount" to friends.size,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(myUid: String, notifId: String): Result<Unit> {
        val path = "users/$myUid/notifications/$notifId"
        return try {
            val uid = requireUid(myUid)
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(myUid: String, unreadIds: List<String>): Result<Unit> {
        val path = "users/$myUid/notifications"
        return try {
            val uid = requireUid(myUid)
            unreadIds.forEach { nid ->
                db.collection("users").document(uid).collection("notifications").document(nid)
                    .update(
                        mapOf(
                            "read" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(myUid: String, notifId: String): Result<Unit> {
        val path = "users/$myUid/notifications/$notifId"
        return try {
            val uid = requireUid(myUid)
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createGameRoom(
        hostUid: String,
        hostName: String,
        gameType: OnlineGameType,
        teamSize: Int,
        initialMatchState: Map<String, Any>
    ): Result<OnlineGameRoom> {
        val code = generateRoomCode()
        val path = "gameRooms/$code"
        return try {
            val uid = requireUid(hostUid)
            val safeName = hostName.trim().ifBlank { "Chủ phòng" }.take(80)
            val safeSize = teamSize.coerceIn(1, 3)
            val room = OnlineGameRoom(
                roomCode = code,
                hostUid = uid,
                hostName = safeName,
                gameType = gameType,
                teamSize = safeSize,
                status = "WAITING",
                participantUids = listOf(uid),
                blueTeamUids = listOf(uid),
                redTeamUids = emptyList(),
                playerNames = mapOf(uid to safeName),
                matchState = initialMatchState
            )
            db.collection("gameRooms").document(code).set(
                mapOf(
                    "roomCode" to code,
                    "hostUid" to uid,
                    "hostName" to safeName,
                    "gameType" to gameType.name,
                    "teamSize" to safeSize,
                    "status" to "WAITING",
                    "participantUids" to listOf(uid),
                    "blueTeamUids" to listOf(uid),
                    "redTeamUids" to emptyList<String>(),
                    "playerNames" to mapOf(uid to safeName),
                    "matchState" to initialMatchState,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun inviteFriendToGame(
        myUid: String,
        myName: String,
        friendUid: String,
        roomCode: String,
        gameType: OnlineGameType,
        teamSize: Int
    ): Result<Unit> {
        val path = "users/$friendUid/notifications"
        return try {
            val uid = requireUid(myUid)
            val safeMyName = myName.trim().ifBlank { "Bạn học" }.take(80)
            val notifId = "gi_${roomCode}_${System.currentTimeMillis()}"
            val title = "Mời đấu Cờ Vua Online"
            val body = "$safeMyName mời bạn vào phòng $roomCode. Chạm 'Vào phòng ngay' để tham gia!"
            db.collection("users").document(friendUid).collection("notifications").document(notifId)
                .set(
                    mapOf(
                        "toUid" to friendUid,
                        "fromUid" to uid,
                        "fromName" to safeMyName,
                        "type" to "GAME_INVITE",
                        "title" to title,
                        "body" to body,
                        "refId" to "${gameType.name}:$roomCode",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun declineGameInvite(
        myUid: String,
        myName: String,
        inviterUid: String,
        roomCode: String,
        gameType: OnlineGameType
    ): Result<Unit> {
        val path = "users/$inviterUid/notifications"
        return try {
            val uid = requireUid(myUid)
            if (inviterUid.isBlank() || inviterUid == uid) return Result.success(Unit)
            val safeMyName = myName.trim().ifBlank { "Bạn học" }.take(80)
            val notifId = "gid_${roomCode}_${System.currentTimeMillis()}"
            db.collection("users").document(inviterUid).collection("notifications").document(notifId)
                .set(
                    mapOf(
                        "toUid" to inviterUid,
                        "fromUid" to uid,
                        "fromName" to safeMyName,
                        "type" to "GAME_INVITE_DECLINED",
                        "title" to "Lời mời chơi bị từ chối",
                        "body" to "$safeMyName đã từ chối lời mời vào phòng ${gameType.label} ($roomCode).",
                        "refId" to "${gameType.name}:$roomCode",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGameRoom(
        roomCode: String,
        myUid: String,
        myName: String,
        preferBlueTeam: Boolean? = null
    ): Result<OnlineGameRoom> {
        val cleaned = roomCode.trim().uppercase()
        val path = "gameRooms/$cleaned"
        return try {
            val uid = requireUid(myUid)
            val docRef = db.collection("gameRooms").document(cleaned)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Không tìm thấy phòng $cleaned."))
            }
            val teamSize = (snap.getLong("teamSize") ?: 1L).toInt().coerceIn(1, 3)
            val status = snap.getString("status") ?: "WAITING"
            val participants = (snap.get("participantUids") as? List<*>).orEmpty().mapNotNull { it as? String }.toMutableList()
            val blueTeam = (snap.get("blueTeamUids") as? List<*>).orEmpty().mapNotNull { it as? String }.toMutableList()
            val redTeam = (snap.get("redTeamUids") as? List<*>).orEmpty().mapNotNull { it as? String }.toMutableList()
            val names = (snap.get("playerNames") as? Map<*, *>)
                ?.entries
                ?.associate { (it.key as? String ?: "") to (it.value as? String ?: "Người chơi") }
                ?.filterKeys { it.isNotBlank() }
                ?.toMutableMap()
                ?: mutableMapOf()
            val safeName = myName.trim().ifBlank { "Người chơi" }.take(80)

            if (uid !in participants) {
                if (status != "WAITING" || participants.size >= teamSize * 2) {
                    return Result.failure(IllegalStateException("Phòng $cleaned đã đủ người hoặc đang thi đấu."))
                }
                participants.add(uid)
                val assignBlue = when {
                    preferBlueTeam == true && blueTeam.size < teamSize -> true
                    preferBlueTeam == false && redTeam.size < teamSize -> false
                    redTeam.size < blueTeam.size && redTeam.size < teamSize -> false
                    blueTeam.size < teamSize -> true
                    else -> false
                }
                if (assignBlue) blueTeam.add(uid) else redTeam.add(uid)
            }
            names[uid] = safeName

            val nextStatus = if (blueTeam.isNotEmpty() && redTeam.isNotEmpty()) "PLAYING" else status
            docRef.update(
                mapOf(
                    "status" to nextStatus,
                    "participantUids" to participants,
                    "blueTeamUids" to blueTeam,
                    "redTeamUids" to redTeam,
                    "playerNames" to names,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updated = OnlineGameRoom(
                roomCode = cleaned,
                hostUid = snap.getString("hostUid") ?: "",
                hostName = snap.getString("hostName") ?: "",
                gameType = OnlineGameType.fromRaw(snap.getString("gameType") ?: "CHESS"),
                teamSize = teamSize,
                status = nextStatus,
                participantUids = participants,
                blueTeamUids = blueTeam,
                redTeamUids = redTeam,
                playerNames = names,
                matchState = (snap.get("matchState") as? Map<*, *>)
                    ?.entries
                    ?.associate { (it.key as? String ?: "") to it.value }
                    ?.filterKeys { it.isNotBlank() }
                    .orEmpty()
            )
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeGameRoom(roomCode: String): Flow<OnlineGameRoom?> = flow {
        val cleaned = roomCode.trim().uppercase()
        val path = "gameRooms/$cleaned"
        emitAll(
            db.collection("gameRooms").document(cleaned)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else OnlineGameRoom(
                        roomCode = snap.getString("roomCode") ?: cleaned,
                        hostUid = snap.getString("hostUid") ?: "",
                        hostName = snap.getString("hostName") ?: "",
                        gameType = OnlineGameType.fromRaw(snap.getString("gameType") ?: "CHESS"),
                        teamSize = (snap.getLong("teamSize") ?: 1L).toInt().coerceIn(1, 3),
                        status = snap.getString("status") ?: "WAITING",
                        participantUids = (snap.get("participantUids") as? List<*>).orEmpty().mapNotNull { it as? String },
                        blueTeamUids = (snap.get("blueTeamUids") as? List<*>).orEmpty().mapNotNull { it as? String },
                        redTeamUids = (snap.get("redTeamUids") as? List<*>).orEmpty().mapNotNull { it as? String },
                        playerNames = (snap.get("playerNames") as? Map<*, *>)
                            ?.entries
                            ?.associate { (it.key as? String ?: "") to (it.value as? String ?: "") }
                            ?.filterKeys { it.isNotBlank() }
                            .orEmpty(),
                        matchState = (snap.get("matchState") as? Map<*, *>)
                            ?.entries
                            ?.associate { (it.key as? String ?: "") to it.value }
                            ?.filterKeys { it.isNotBlank() }
                            .orEmpty()
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    emit(null)
                }
        )
    }

    suspend fun startGameRoom(roomCode: String, matchState: Map<String, Any>): Result<Unit> =
        updateMatchState(roomCode, matchState, status = "PLAYING")

    suspend fun updateMatchState(
        roomCode: String,
        matchState: Map<String, Any>,
        status: String? = null
    ): Result<Unit> {
        val cleaned = roomCode.trim().uppercase()
        val path = "gameRooms/$cleaned"
        return try {
            requireUid()
            val updates = mutableMapOf<String, Any>(
                "matchState" to matchState,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (status != null) {
                updates["status"] = status
            }
            db.collection("gameRooms").document(cleaned).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun closeOrLeaveRoom(roomCode: String, myUid: String, isHost: Boolean): Result<Unit> {
        val cleaned = roomCode.trim().uppercase()
        val path = "gameRooms/$cleaned"
        return try {
            val uid = requireUid(myUid)
            val docRef = db.collection("gameRooms").document(cleaned)
            if (isHost) {
                docRef.delete().await()
            } else {
                val snap = docRef.get().await()
                if (snap.exists()) {
                    val participants = (snap.get("participantUids") as? List<*>).orEmpty()
                        .mapNotNull { it as? String }
                        .filterNot { it == uid }
                    val blue = (snap.get("blueTeamUids") as? List<*>).orEmpty()
                        .mapNotNull { it as? String }
                        .filterNot { it == uid }
                    val red = (snap.get("redTeamUids") as? List<*>).orEmpty()
                        .mapNotNull { it as? String }
                        .filterNot { it == uid }
                    if (participants.isNotEmpty()) {
                        docRef.update(
                            mapOf(
                                "participantUids" to participants,
                                "blueTeamUids" to blue,
                                "redTeamUids" to red,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOnlineStatus(uid: String, isOnline: Boolean): Result<Unit> {
        val safeUid = requireUid(uid)
        val path = "publicUsers/$safeUid"
        return try {
            db.collection("publicUsers").document(safeUid).update(
                mapOf(
                    "isOnline" to isOnline,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeDirectMessages(chatRoomId: String): Flow<List<com.example.chat.DirectMessageItem>> = flow {
        val cleaned = chatRoomId.trim()
        if (cleaned.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("chats").document(cleaned).collection("messages")
                .orderBy("timestampMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val id = doc.getString("id") ?: doc.id
                        val senderId = doc.getString("senderId") ?: ""
                        val senderName = doc.getString("senderName") ?: ""
                        val receiverId = doc.getString("receiverId") ?: ""
                        val text = doc.getString("text") ?: ""
                        val type = doc.getString("type") ?: "TEXT"
                        val mediaUrl = doc.getString("mediaUrl") ?: ""
                        val stickerId = doc.getString("stickerId") ?: ""
                        val stickerPackId = doc.getString("stickerPackId") ?: ""
                        val gameRoomCode = doc.getString("gameRoomCode") ?: ""
                        val aiModelLabel = doc.getString("aiModelLabel") ?: ""
                        val reactionsRaw = doc.get("reactions") as? Map<*, *>
                        val reactions = reactionsRaw?.entries
                            ?.mapNotNull { (k, v) ->
                                val key = k as? String ?: return@mapNotNull null
                                val value = v as? String ?: return@mapNotNull null
                                if (key.isNotBlank() && value.isNotBlank()) key to value else null
                            }
                            ?.toMap()
                            .orEmpty()
                        val recalled = doc.getBoolean("recalled") ?: false
                        val recalledAtMs = doc.getLong("recalledAtMs") ?: 0L
                        val deletedFor = (doc.get("deletedFor") as? List<*>)
                            ?.mapNotNull { it as? String }
                            .orEmpty()
                        val ts = doc.getLong("timestampMillis") ?: System.currentTimeMillis()
                        com.example.chat.DirectMessageItem(
                            id = id,
                            senderId = senderId,
                            senderName = senderName,
                            receiverId = receiverId,
                            text = text,
                            type = type,
                            mediaUrl = mediaUrl,
                            stickerId = stickerId,
                            stickerPackId = stickerPackId,
                            gameRoomCode = gameRoomCode,
                            aiModelLabel = aiModelLabel,
                            reactions = reactions,
                            recalled = recalled,
                            recalledAtMs = recalledAtMs,
                            deletedFor = deletedFor,
                            timestampMillis = ts
                        )
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "chats/$cleaned/messages")
                    emit(emptyList())
                }
        )
    }

    suspend fun sendDirectMessage(chatRoomId: String, item: com.example.chat.DirectMessageItem): Result<Unit> {
        val cleaned = chatRoomId.trim()
        val path = "chats/$cleaned/messages/${item.id}"
        return try {
            val payload = mapOf(
                "id" to item.id,
                "senderId" to item.senderId,
                "senderName" to item.senderName.take(80),
                "receiverId" to item.receiverId,
                "text" to item.text.take(8000),
                "type" to item.type,
                "mediaUrl" to item.mediaUrl.take(1024),
                "stickerId" to item.stickerId.take(64),
                "stickerPackId" to item.stickerPackId.take(64),
                "gameRoomCode" to item.gameRoomCode.take(24),
                "aiModelLabel" to item.aiModelLabel.take(64),
                "reactions" to item.reactions,
                "recalled" to item.recalled,
                "recalledAtMs" to item.recalledAtMs,
                "deletedFor" to item.deletedFor,
                "timestampMillis" to item.timestampMillis
            )
            db.collection("chats").document(cleaned).collection("messages").document(item.id)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMessageReaction(
        chatRoomId: String,
        messageId: String,
        uid: String,
        emoji: String
    ): Result<Unit> {
        val cleanedRoom = chatRoomId.trim()
        val path = "chats/$cleanedRoom/messages/$messageId"
        return try {
            val safeUid = requireUid(uid)
            val docRef = db.collection("chats").document(cleanedRoom).collection("messages").document(messageId)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val existing = (snap.get("reactions") as? Map<*, *>)
                ?.entries
                ?.mapNotNull { (k, v) ->
                    val key = k as? String ?: return@mapNotNull null
                    val value = v as? String ?: return@mapNotNull null
                    key to value
                }
                ?.toMap()
                ?.toMutableMap()
                ?: mutableMapOf()

            if (existing[safeUid] == emoji) {
                existing.remove(safeUid)
            } else {
                existing[safeUid] = emoji
            }
            docRef.update(mapOf("reactions" to existing)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Recalls a message for BOTH participants (sender-only per Firestore security rules).
     * Also clears content fields so the recalled content cannot be retrieved from Firestore.
     */
    suspend fun recallMessage(
        chatRoomId: String,
        messageId: String,
        senderUid: String,
        mediaRefToDelete: String = ""
    ): Result<Unit> {
        val cleanedRoom = chatRoomId.trim()
        val path = "chats/$cleanedRoom/messages/$messageId"
        return try {
            requireUid(senderUid)
            db.collection("chats").document(cleanedRoom).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "recalled" to true,
                        "recalledAtMs" to System.currentTimeMillis(),
                        "text" to "",
                        "mediaUrl" to "",
                        "stickerId" to "",
                        "stickerPackId" to "",
                        "gameRoomCode" to ""
                    )
                )
                .await()
            // Best-effort cleanup of synced GIF/image binary chunks
            val ref = com.example.chat.StickerDownloadManager.parseChatMediaRef(mediaRefToDelete)
            if (ref != null) {
                val mediaCol = db.collection("chats").document(cleanedRoom).collection("media")
                for (idx in 0 until ref.totalChunks) {
                    runCatching { mediaCol.document("${ref.mediaId}_c$idx").delete().await() }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Hides a message for the current user only while keeping it visible to the other participant.
     */
    suspend fun deleteMessageForMe(
        chatRoomId: String,
        messageId: String,
        uid: String
    ): Result<Unit> {
        val cleanedRoom = chatRoomId.trim()
        val path = "chats/$cleanedRoom/messages/$messageId"
        return try {
            val safeUid = requireUid(uid)
            val docRef = db.collection("chats").document(cleanedRoom).collection("messages").document(messageId)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val existing = (snap.get("deletedFor") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.toMutableList()
                ?: mutableListOf()
            if (safeUid !in existing) {
                existing.add(safeUid)
                docRef.update(mapOf("deletedFor" to existing)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setTypingStatus(
        chatRoomId: String,
        uid: String,
        displayName: String,
        isTyping: Boolean
    ): Result<Unit> {
        val cleanedRoom = chatRoomId.trim()
        val path = "chats/$cleanedRoom/typing/$uid"
        return try {
            val safeUid = requireUid(uid)
            db.collection("chats").document(cleanedRoom).collection("typing").document(safeUid)
                .set(
                    mapOf(
                        "userId" to safeUid,
                        "displayName" to displayName.take(80),
                        "isTyping" to isTyping,
                        "updatedAtMs" to System.currentTimeMillis()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Không cập nhật được trạng thái đang soạn."))
        }
    }

    fun observeTypingStatus(chatRoomId: String, friendUid: String): Flow<Boolean> = flow {
        val cleanedRoom = chatRoomId.trim()
        if (cleanedRoom.isBlank() || friendUid.isBlank()) {
            emit(false)
            return@flow
        }
        emitAll(
            db.collection("chats").document(cleanedRoom).collection("typing").document(friendUid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) return@map false
                    val typing = snap.getBoolean("isTyping") ?: false
                    val updatedAtMs = snap.getLong("updatedAtMs") ?: 0L
                    val fresh = (System.currentTimeMillis() - updatedAtMs) in -60_000L..12_000L
                    typing && fresh
                }
                .catch { emit(false) }
        )
    }

    /**
     * Uploads a local GIF/image file as chunked Firestore Blobs so BOTH sender and receiver
     * can play it on any device without needing a separate media server.
     * Returns the compact `fsmedia:<mediaId>:<totalChunks>:<ext>` reference.
     */
    suspend fun uploadChatMedia(
        chatRoomId: String,
        senderUid: String,
        file: File,
        mediaId: String,
        ext: String,
        mimeType: String
    ): Result<String> {
        val cleanedRoom = chatRoomId.trim()
        val chunkSize = 700_000
        val maxBytes = chunkSize * 6L // ~4.2 MB max
        return try {
            val safeUid = requireUid(senderUid)
            if (!file.exists() || file.length() <= 0L) {
                return Result.failure(IllegalStateException("Không tìm thấy tệp GIF để gửi."))
            }
            if (file.length() > maxBytes) {
                return Result.failure(IllegalArgumentException("GIF quá lớn (tối đa 4 MB). Vui lòng chọn GIF ngắn hơn."))
            }
            val allBytes = file.readBytes()
            val totalChunks = ((allBytes.size + chunkSize - 1) / chunkSize).coerceAtLeast(1)
            val mediaCol = db.collection("chats").document(cleanedRoom).collection("media")

            for (idx in 0 until totalChunks) {
                val from = idx * chunkSize
                val to = minOf(from + chunkSize, allBytes.size)
                val slice = allBytes.copyOfRange(from, to)
                val chunkDocId = "${mediaId}_c$idx"
                mediaCol.document(chunkDocId).set(
                    mapOf(
                        "senderId" to safeUid,
                        "mediaId" to mediaId.take(96),
                        "chunkIndex" to idx,
                        "totalChunks" to totalChunks,
                        "mimeType" to mimeType.ifBlank { "image/gif" }.take(40),
                        "data" to Blob.fromBytes(slice),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success("fsmedia:$mediaId:$totalChunks:$ext")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/$cleanedRoom/media/$mediaId")
            Result.failure(e)
        }
    }

    /**
     * Downloads chunked Firestore Blob media into [targetFile] and returns it once complete.
     */
    suspend fun downloadChatMediaToFile(
        chatRoomId: String,
        mediaId: String,
        totalChunks: Int,
        targetFile: File
    ): Result<File> {
        val cleanedRoom = chatRoomId.trim()
        val tmp = File(targetFile.parentFile, "${targetFile.name}.dl")
        return try {
            if (targetFile.exists() && targetFile.length() > 0L) {
                return Result.success(targetFile)
            }
            targetFile.parentFile?.mkdirs()
            val mediaCol = db.collection("chats").document(cleanedRoom).collection("media")
            val safeChunks = totalChunks.coerceIn(1, 8)
            tmp.outputStream().use { out ->
                for (idx in 0 until safeChunks) {
                    val snap = mediaCol.document("${mediaId}_c$idx").get().await()
                    val blob = snap.getBlob("data")
                        ?: return Result.failure(IllegalStateException("Thiếu dữ liệu GIF (phần ${idx + 1}/$safeChunks)."))
                    out.write(blob.toBytes())
                }
            }
            if (tmp.length() == 0L) {
                tmp.delete()
                return Result.failure(IllegalStateException("Tệp GIF tải về bị rỗng."))
            }
            if (!tmp.renameTo(targetFile)) {
                tmp.copyTo(targetFile, overwrite = true)
                tmp.delete()
            }
            Result.success(targetFile)
        } catch (e: CancellationException) {
            tmp.delete()
            throw e
        } catch (e: Exception) {
            tmp.delete()
            handleFirestoreError(e, OperationType.GET, "chats/$cleanedRoom/media/$mediaId")
            Result.failure(e)
        }
    }
}


