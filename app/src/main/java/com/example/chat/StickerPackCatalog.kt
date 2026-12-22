package com.example.chat

import android.content.Context
import android.net.Uri
import android.os.Build
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

private const val STICKER_PREFS = "sticker_pack_prefs"
private const val KEY_CUSTOM_STICKERS = "custom_stickers_json"

data class StickerItem(
    val id: String,
    val label: String,
    val fallbackEmoji: String,
    val remoteUrl: String,
    val packId: String,
    val isCustom: Boolean = false,
    val localPath: String? = null
)

data class StickerPack(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverEmoji: String,
    val estimatedSizeLabel: String,
    val stickers: List<StickerItem>,
    val isTikTokCustom: Boolean = false
)

data class AiChessTaunt(
    val sticker: StickerItem,
    val message: String
)

data class SavedKeyboardMedia(
    val file: File,
    val mediaId: String,
    val ext: String,
    val mimeType: String,
    val isGif: Boolean
)

data class ParsedChatMediaRef(
    val mediaId: String,
    val totalChunks: Int,
    val ext: String
)

private fun notoGif(codepoint: String): String =
    "https://fonts.gstatic.com/s/e/notoemoji/latest/$codepoint/512.gif"

object StickerPackCatalog {
    val FROG_PACK = StickerPack(
        id = "frog_meme",
        title = "Ếch Meme",
        subtitle = "Bộ meme ếch & reaction hài hước (tải dùng offline)",
        coverEmoji = "🐸",
        estimatedSizeLabel = "~1.4 MB",
        stickers = listOf(
            StickerItem("frog_main", "Ếch lầy", "🐸", notoGif("1f438"), "frog_meme"),
            StickerItem("frog_joy", "Cười xỉu", "😂", notoGif("1f602"), "frog_meme"),
            StickerItem("frog_rofl", "Cười lăn", "🤣", notoGif("1f923"), "frog_meme"),
            StickerItem("frog_clown", "Hề chúa", "🤡", notoGif("1f921"), "frog_meme"),
            StickerItem("frog_skull", "Hết hồn", "💀", notoGif("1f480"), "frog_meme"),
            StickerItem("frog_smirk", "Khịa nhẹ", "😏", notoGif("1f60f"), "frog_meme"),
            StickerItem("frog_sob", "Khóc ròng", "😭", notoGif("1f62d"), "frog_meme"),
            StickerItem("frog_zany", "Quậy phá", "🤪", notoGif("1f92a"), "frog_meme")
        )
    )

    val CAT_PACK = StickerPack(
        id = "cat_meme",
        title = "Mèo Meme",
        subtitle = "Bộ meme mèo biểu cảm động siêu cute",
        coverEmoji = "😹",
        estimatedSizeLabel = "~1.5 MB",
        stickers = listOf(
            StickerItem("cat_face", "Mèo ngoan", "🐱", notoGif("1f431"), "cat_meme"),
            StickerItem("cat_smile", "Mèo cười", "😺", notoGif("1f63a"), "cat_meme"),
            StickerItem("cat_grin", "Mèo hớn", "😸", notoGif("1f638"), "cat_meme"),
            StickerItem("cat_joy", "Cười khóc", "😹", notoGif("1f639"), "cat_meme"),
            StickerItem("cat_love", "Mèo mê", "😻", notoGif("1f63b"), "cat_meme"),
            StickerItem("cat_smirk", "Mèo khịa", "😼", notoGif("1f63c"), "cat_meme"),
            StickerItem("cat_scream", "Mèo hoảng", "🙀", notoGif("1f640"), "cat_meme"),
            StickerItem("cat_cry", "Mèo khóc", "😿", notoGif("1f63f"), "cat_meme")
        )
    )

    val CHESS_TAUNT_PACK = StickerPack(
        id = "chess_taunt",
        title = "Cờ Vua",
        subtitle = "Biểu cảm gáy, khịa và chúc mừng khi đấu cờ",
        coverEmoji = "👑",
        estimatedSizeLabel = "~1.3 MB",
        stickers = listOf(
            StickerItem("chess_cool", "Đỉnh cao", "😎", notoGif("1f60e"), "chess_taunt"),
            StickerItem("chess_fire", "Cháy quá", "🔥", notoGif("1f525"), "chess_taunt"),
            StickerItem("chess_crown", "Vua cờ", "👑", notoGif("1f451"), "chess_taunt"),
            StickerItem("chess_trophy", "Vô địch", "🏆", notoGif("1f3c6"), "chess_taunt"),
            StickerItem("chess_think", "Nghĩ kỹ đi", "🤔", notoGif("1f914"), "chess_taunt"),
            StickerItem("chess_devil", "Bẫy rồi nha", "😈", notoGif("1f608"), "chess_taunt"),
            StickerItem("chess_salute", "Gáy sớm", "🫡", notoGif("1fae1"), "chess_taunt"),
            StickerItem("chess_clap", "Nước hay", "👏", notoGif("1f44f"), "chess_taunt")
        )
    )

    val STUDY_VIBES_PACK = StickerPack(
        id = "study_vibes",
        title = "Học Đường",
        subtitle = "Cổ vũ học tập, xin cứu bồ & phản ứng nhanh",
        coverEmoji = "🚀",
        estimatedSizeLabel = "~1.3 MB",
        stickers = listOf(
            StickerItem("study_100", "100 điểm", "💯", notoGif("1f4af"), "study_vibes"),
            StickerItem("study_rocket", "Tăng tốc", "🚀", notoGif("1f680"), "study_vibes"),
            StickerItem("study_sparkle", "Xuất sắc", "✨", notoGif("2728"), "study_vibes"),
            StickerItem("study_party", "Ăn mừng", "🎉", notoGif("1f389"), "study_vibes"),
            StickerItem("study_plead", "Xin nhẹ", "🥺", notoGif("1f97a"), "study_vibes"),
            StickerItem("study_pray", "Cứu bồ", "🙏", notoGif("1f64f"), "study_vibes"),
            StickerItem("study_eyes", "Hóng biến", "👀", notoGif("1f440"), "study_vibes"),
            StickerItem("study_sleep", "Buồn ngủ", "😴", notoGif("1f634"), "study_vibes")
        )
    )

    val builtInPacks: List<StickerPack> = listOf(
        FROG_PACK,
        CAT_PACK,
        CHESS_TAUNT_PACK,
        STUDY_VIBES_PACK
    )

    val allBuiltInStickers: List<StickerItem> by lazy {
        builtInPacks.flatMap { it.stickers }
    }

    fun findById(stickerId: String): StickerItem? =
        allBuiltInStickers.firstOrNull { it.id == stickerId }

    fun findByUrl(url: String): StickerItem? =
        if (url.isBlank()) null else allBuiltInStickers.firstOrNull { it.remoteUrl == url }

    private val replyTaunts = listOf(
        AiChessTaunt(CHESS_TAUNT_PACK.stickers[5], "Haha, thả sticker dữ vậy mà nước đi chưa chắc qua được AI đâu nha! 😈"),
        AiChessTaunt(FROG_PACK.stickers[5], "Ồ ghê nha, để coi ván này ai cười sau cùng! 😏"),
        AiChessTaunt(CAT_PACK.stickers[5], "Meo~ gáy sớm là dễ dính chiếu hết lắm á! 😼"),
        AiChessTaunt(CHESS_TAUNT_PACK.stickers[4], "Tập trung nhìn bàn cờ kìa bạn ơi! 🤔"),
        AiChessTaunt(FROG_PACK.stickers[1], "Biểu cảm 10 điểm, còn thế cờ thì để AI lo! 😂"),
        AiChessTaunt(CAT_PACK.stickers[3], "Vui thế nhờ! AI tặng lại bạn 1 sticker trêu nhẹ nè! 😹"),
        AiChessTaunt(CHESS_TAUNT_PACK.stickers[0], "Đừng xem thường AI nhé, nước tiếp theo hơi căng đấy! 😎")
    )

    private val captureTaunts = listOf(
        AiChessTaunt(FROG_PACK.stickers[5], "Mình xin nhẹ quân này nha! 😏"),
        AiChessTaunt(CAT_PACK.stickers[5], "Meo! Mất quân rồi kìa, tỉnh táo lên nào! 😼"),
        AiChessTaunt(CHESS_TAUNT_PACK.stickers[5], "Trúng bẫy nhẹ của AI rồi nhé! 😈"),
        AiChessTaunt(FROG_PACK.stickers[2], "Ăn quân ngọt xớt luôn! 🤣")
    )

    private val checkTaunts = listOf(
        AiChessTaunt(CHESS_TAUNT_PACK.stickers[1], "Chiếu tướng! Chạy vua lẹ đi bạn ơi! 🔥"),
        AiChessTaunt(CAT_PACK.stickers[6], "Chiếu rồi nha, coi chừng bay màu! 🙀"),
        AiChessTaunt(CHESS_TAUNT_PACK.stickers[0], "Áp lực tăng dần đều rồi đó! 😎")
    )

    private val checkmateTaunts = listOf(
        AiChessTaunt(CHESS_TAUNT_PACK.stickers[2], "Chiếu hết! Ván sau phục thù nhé! 👑"),
        AiChessTaunt(CHESS_TAUNT_PACK.stickers[3], "Chiến thắng ngọt ngào! Làm thêm ván nữa không? 🏆")
    )

    fun aiReactionForEmote(): AiChessTaunt = replyTaunts.random()
    fun aiReactionForCapture(): AiChessTaunt = captureTaunts.random()
    fun aiReactionForCheck(): AiChessTaunt = checkTaunts.random()
    fun aiReactionForWin(): AiChessTaunt = checkmateTaunts.random()
}

/**
 * Manages on-demand animated sticker downloads, local caching, keyboard GIF imports, and user-added device stickers.
 * Uses Coil with GifDecoder / ImageDecoderDecoder so animated GIFs and WebPs play smoothly.
 */
object StickerDownloadManager {
    @Volatile
    private var sharedImageLoader: ImageLoader? = null

    fun imageLoader(context: Context): ImageLoader {
        val existing = sharedImageLoader
        if (existing != null) return existing
        return synchronized(this) {
            sharedImageLoader ?: ImageLoader.Builder(context.applicationContext)
                .components {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        add(ImageDecoderDecoder.Factory())
                    } else {
                        add(GifDecoder.Factory())
                    }
                }
                .crossfade(true)
                .build()
                .also { sharedImageLoader = it }
        }
    }

    private val _downloadedPacks = MutableStateFlow<Set<String>>(emptySet())
    val downloadedPacks: StateFlow<Set<String>> = _downloadedPacks.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _customStickers = MutableStateFlow<List<StickerItem>>(emptyList())
    val customStickers: StateFlow<List<StickerItem>> = _customStickers.asStateFlow()

    private var initialized = false

    fun ensureInitialized(context: Context) {
        if (initialized) return
        val appCtx = context.applicationContext
        val installed = mutableSetOf<String>()
        StickerPackCatalog.builtInPacks.forEach { pack ->
            val dir = packDir(appCtx, pack.id)
            val allExist = pack.stickers.isNotEmpty() && pack.stickers.all { st ->
                stickerFile(appCtx, pack.id, st.id).let { it.exists() && it.length() > 100L }
            }
            if (dir.exists() && allExist) {
                installed.add(pack.id)
            }
        }
        _downloadedPacks.value = installed
        _customStickers.value = loadCustomStickers(appCtx)
        initialized = true
    }

    private fun packDir(context: Context, packId: String): File =
        File(File(context.filesDir, "stickers"), packId)

    fun stickerFile(context: Context, packId: String, stickerId: String): File =
        File(packDir(context, packId), "$stickerId.gif")

    fun keyboardMediaFile(context: Context, mediaId: String, ext: String): File =
        File(packDir(context.applicationContext, "keyboard_gifs"), "$mediaId.$ext")

    fun parseChatMediaRef(mediaUrl: String): ParsedChatMediaRef? {
        if (!mediaUrl.startsWith("fsmedia:")) return null
        val parts = mediaUrl.split(':')
        if (parts.size < 4) return null
        val mediaId = parts[1].takeIf { it.isNotBlank() } ?: return null
        val totalChunks = parts[2].toIntOrNull()?.coerceIn(1, 8) ?: return null
        val ext = parts[3].lowercase().takeIf { it in setOf("gif", "webp", "png", "jpg") } ?: "gif"
        return ParsedChatMediaRef(mediaId = mediaId, totalChunks = totalChunks, ext = ext)
    }

    fun localFileFor(context: Context, sticker: StickerItem): File? {
        if (!sticker.localPath.isNullOrBlank()) {
            val f = File(sticker.localPath)
            if (f.exists() && f.length() > 0L) return f
        }
        val f = stickerFile(context.applicationContext, sticker.packId, sticker.id)
        return f.takeIf { it.exists() && it.length() > 100L }
    }

    fun localFileForUrl(context: Context, remoteUrl: String): File? {
        val builtIn = StickerPackCatalog.findByUrl(remoteUrl)
        if (builtIn != null) {
            return localFileFor(context, builtIn)
        }
        val custom = _customStickers.value.firstOrNull { it.remoteUrl == remoteUrl || it.localPath == remoteUrl }
        if (custom != null) {
            return localFileFor(context, custom)
        }
        return null
    }

    fun isPackDownloaded(packId: String): Boolean =
        packId == "custom_tiktok" || _downloadedPacks.value.contains(packId)

    suspend fun downloadPack(context: Context, pack: StickerPack): Result<Unit> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val dir = packDir(appCtx, pack.id).apply { mkdirs() }
        val total = pack.stickers.size.coerceAtLeast(1)
        _downloadProgress.value = _downloadProgress.value + (pack.id to 0.05f)
        try {
            var successCount = 0
            pack.stickers.forEachIndexed { idx, sticker ->
                val target = File(dir, "${sticker.id}.gif")
                if (!target.exists() || target.length() <= 100L) {
                    val ok = downloadUrlToFile(sticker.remoteUrl, target)
                    if (ok) successCount++
                } else {
                    successCount++
                }
                _downloadProgress.value = _downloadProgress.value + (pack.id to ((idx + 1).toFloat() / total))
            }
            if (successCount == 0) {
                return@withContext Result.failure(IllegalStateException("Không tải được sticker. Hãy kiểm tra kết nối mạng."))
            }
            _downloadedPacks.value = _downloadedPacks.value + pack.id
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _downloadProgress.value = _downloadProgress.value - pack.id
        }
    }

    suspend fun deletePack(context: Context, packId: String) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        packDir(appCtx, packId).deleteRecursively()
        _downloadedPacks.value = _downloadedPacks.value - packId
    }

    suspend fun importCustomFromUri(
        context: Context,
        uri: Uri,
        label: String
    ): Result<StickerItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        try {
            val dir = packDir(appCtx, "custom_tiktok").apply { mkdirs() }
            val id = "tt_${System.currentTimeMillis()}"
            val mime = appCtx.contentResolver.getType(uri).orEmpty().lowercase()
            val ext = when {
                mime.contains("webp") -> "webp"
                mime.contains("png") -> "png"
                mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                else -> "gif"
            }
            val dest = File(dir, "$id.$ext")
            appCtx.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext Result.failure(IllegalStateException("Không đọc được tệp đã chọn."))

            if (dest.length() == 0L) {
                dest.delete()
                return@withContext Result.failure(IllegalStateException("Tệp rỗng, vui lòng chọn ảnh hoặc GIF khác."))
            }

            val item = StickerItem(
                id = id,
                label = label.trim().ifBlank { "Sticker" }.take(20),
                fallbackEmoji = "🎭",
                remoteUrl = dest.absolutePath,
                packId = "custom_tiktok",
                isCustom = true,
                localPath = dest.absolutePath
            )
            val updated = listOf(item) + _customStickers.value
            saveCustomStickers(appCtx, updated)
            _customStickers.value = updated
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Copies an already-opened stream from a soft keyboard's GIF/sticker content provider
     * into app-private storage so the animation stays playable after temporary URI grants expire.
     */
    suspend fun saveKeyboardMediaStream(
        context: Context,
        inputStream: InputStream,
        mimeType: String?
    ): Result<SavedKeyboardMedia> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val dir = packDir(appCtx, "keyboard_gifs").apply { mkdirs() }
        val mediaId = "kb_${System.currentTimeMillis()}_${(100..999).random()}"
        val tmp = File(dir, "$mediaId.tmp")
        try {
            inputStream.use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            if (tmp.length() == 0L) {
                tmp.delete()
                return@withContext Result.failure(IllegalStateException("Tệp GIF/ảnh từ bàn phím bị rỗng."))
            }

            val header = ByteArray(12)
            val readCount = tmp.inputStream().use { it.read(header) }
            val isGifHeader = readCount >= 6 &&
                header[0] == 'G'.code.toByte() &&
                header[1] == 'I'.code.toByte() &&
                header[2] == 'F'.code.toByte()
            val isWebpHeader = readCount >= 12 &&
                header[0] == 'R'.code.toByte() &&
                header[1] == 'I'.code.toByte() &&
                header[2] == 'F'.code.toByte() &&
                header[3] == 'F'.code.toByte() &&
                header[8] == 'W'.code.toByte() &&
                header[9] == 'E'.code.toByte() &&
                header[10] == 'B'.code.toByte() &&
                header[11] == 'P'.code.toByte()
            val isPngHeader = readCount >= 4 &&
                header[0] == 0x89.toByte() &&
                header[1] == 0x50.toByte() &&
                header[2] == 0x4E.toByte() &&
                header[3] == 0x47.toByte()

            val mime = mimeType.orEmpty().lowercase()
            val ext = when {
                isGifHeader || mime.contains("gif") -> "gif"
                isWebpHeader || mime.contains("webp") -> "webp"
                isPngHeader || mime.contains("png") -> "png"
                mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                else -> "gif"
            }
            val canonicalMime = when (ext) {
                "gif" -> "image/gif"
                "webp" -> "image/webp"
                "png" -> "image/png"
                "jpg" -> "image/jpeg"
                else -> "image/gif"
            }

            val finalFile = File(dir, "$mediaId.$ext")
            if (!tmp.renameTo(finalFile)) {
                tmp.copyTo(finalFile, overwrite = true)
                tmp.delete()
            }

            // Keep cache bounded by trimming oldest files beyond 60 items
            val cached = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") && !it.name.endsWith(".dl") }
                ?.sortedByDescending { it.lastModified() }.orEmpty()
            if (cached.size > 60) {
                cached.drop(60).forEach { it.delete() }
            }

            Result.success(
                SavedKeyboardMedia(
                    file = finalFile,
                    mediaId = mediaId,
                    ext = ext,
                    mimeType = canonicalMime,
                    isGif = ext == "gif" || ext == "webp"
                )
            )
        } catch (e: Exception) {
            tmp.delete()
            Result.failure(e)
        }
    }

    suspend fun downloadCustomFromUrl(
        context: Context,
        rawUrl: String,
        label: String
    ): Result<StickerItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val cleaned = rawUrl.trim()
        if (!cleaned.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Vui lòng nhập đường dẫn HTTPS hợp lệ."))
        }
        val lower = cleaned.lowercase()
        try {
            val dir = packDir(appCtx, "custom_tiktok").apply { mkdirs() }
            val id = "url_${System.currentTimeMillis()}"
            val ext = when {
                lower.contains(".webp") -> "webp"
                lower.contains(".png") -> "png"
                lower.contains(".jpg") || lower.contains(".jpeg") -> "jpg"
                else -> "gif"
            }
            val dest = File(dir, "$id.$ext")
            val ok = downloadUrlToFile(cleaned, dest)
            if (!ok || dest.length() < 100L) {
                dest.delete()
                return@withContext Result.failure(IllegalStateException("Link này không phải ảnh/GIF hợp lệ hoặc không tải được."))
            }
            val item = StickerItem(
                id = id,
                label = label.trim().ifBlank { "Sticker mới" }.take(20),
                fallbackEmoji = "✨",
                remoteUrl = cleaned,
                packId = "custom_tiktok",
                isCustom = true,
                localPath = dest.absolutePath
            )
            val updated = listOf(item) + _customStickers.value
            saveCustomStickers(appCtx, updated)
            _customStickers.value = updated
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCustomSticker(context: Context, stickerId: String) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val existing = _customStickers.value.firstOrNull { it.id == stickerId }
        existing?.localPath?.let { File(it).delete() }
        val updated = _customStickers.value.filterNot { it.id == stickerId }
        saveCustomStickers(appCtx, updated)
        _customStickers.value = updated
    }

    private fun downloadUrlToFile(urlString: String, target: File): Boolean {
        val conn = (URL(urlString).openConnection() as? HttpURLConnection) ?: return false
        return try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "OnTapApp/1.0")
            if (conn.responseCode !in 200..299) return false
            val tmp = File(target.parentFile, "${target.name}.tmp")
            conn.inputStream.use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            if (tmp.length() > 100L) {
                if (target.exists()) target.delete()
                tmp.renameTo(target)
                true
            } else {
                tmp.delete()
                false
            }
        } catch (_: Exception) {
            false
        } finally {
            conn.disconnect()
        }
    }

    private fun loadCustomStickers(context: Context): List<StickerItem> {
        val raw = context.getSharedPreferences(STICKER_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_STICKERS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val path = obj.optString("localPath").takeIf { it.isNotBlank() }
                    if (path != null && !File(path).exists()) continue
                    add(
                        StickerItem(
                            id = obj.getString("id"),
                            label = obj.optString("label", "Sticker"),
                            fallbackEmoji = obj.optString("fallbackEmoji", "🎭"),
                            remoteUrl = obj.optString("remoteUrl", path.orEmpty()),
                            packId = "custom_tiktok",
                            isCustom = true,
                            localPath = path
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCustomStickers(context: Context, list: List<StickerItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("fallbackEmoji", item.fallbackEmoji)
                    put("remoteUrl", item.remoteUrl)
                    put("localPath", item.localPath.orEmpty())
                }
            )
        }
        context.getSharedPreferences(STICKER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_STICKERS, arr.toString())
            .apply()
    }
}
