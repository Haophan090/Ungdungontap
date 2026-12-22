package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.ChatMessage
import com.example.model.FlashcardItem
import com.example.model.QuestionType
import com.example.model.QuizQuestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import com.example.util.MathTextFormatter
import org.json.JSONObject

private const val TAG = "AiTutorRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FLASH_MODEL = "gemini-3.8-flash"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 6_500L
private const val FALLBACK_TIMEOUT_MS = 14_000L
private const val FIRST_CHUNK_TEXT_TIMEOUT_MS = 5_000L
private const val FIRST_CHUNK_IMAGE_TIMEOUT_MS = 7_500L
private const val STREAM_TOTAL_TIMEOUT_MS = 28_000L
private const val FAST_BATCH_PRIMARY_TIMEOUT_MS = 8_000L
private const val FAST_BATCH_FALLBACK_TIMEOUT_MS = 12_000L
private const val FAST_BATCH_UNARY_TIMEOUT_MS = 10_000L

enum class AiModelOption(
    val id: String,
    val shortName: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val thinkingLevel: ThinkingLevel,
    val isAvailable: Boolean = true
) {
    HYDROGEN(
        id = PRIMARY_MODEL,
        shortName = "Hydrogen",
        displayName = "Gemini Hydrogen",
        badge = "Mạnh nhất",
        description = "Suy luận sâu, giải bài tập Toán/Lí/Hoá/Sinh & phân tích ảnh chính xác nhất",
        thinkingLevel = ThinkingLevel.LOW
    ),
    FLASH(
        id = FLASH_MODEL,
        shortName = "Flash",
        displayName = "Gemini Flash",
        badge = "Cân bằng",
        description = "Tốc độ nhanh và thông minh, phù hợp ôn tập lý thuyết & trắc nghiệm hằng ngày",
        thinkingLevel = ThinkingLevel.LOW
    ),
    FLASH_LITE(
        id = FALLBACK_MODEL,
        shortName = "Flash Lite",
        displayName = "Gemini Flash Lite",
        badge = "Siêu nhanh",
        description = "Phản hồi gần như tức thì, tiết kiệm dung lượng cho câu hỏi ngắn",
        thinkingLevel = ThinkingLevel.MINIMAL
    ),
    GPT_EXTERNAL(
        id = "gpt-external-unavailable",
        shortName = "GPT",
        displayName = "OpenAI GPT (Cần API riêng)",
        badge = "Chưa bật",
        description = "Chưa tích hợp khóa OpenAI API trong bản dựng này. Hãy chọn Hydrogen, Flash hoặc Flash Lite để dùng miễn phí ngay.",
        thinkingLevel = ThinkingLevel.LOW,
        isAvailable = false
    );

    companion object {
        fun fromId(id: String?): AiModelOption =
            entries.firstOrNull { it.id == id && it.isAvailable } ?: HYDROGEN
    }
}

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "something unexpected",
    "unexpected"
)

enum class StudentWorkStatus(val label: String) {
    UNANSWERED("Chưa có đáp"),
    CORRECT("Đã làm đúng"),
    INCORRECT("Giải chưa chính xác");

    companion object {
        fun fromRaw(raw: String?): StudentWorkStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: UNANSWERED
    }
}

data class AuditedOutlineQuestion(
    val question: QuizQuestion,
    val status: StudentWorkStatus = StudentWorkStatus.UNANSWERED,
    val studentAnswer: String = ""
)

data class GeneratedOutlineSet(
    val title: String,
    val subject: String,
    val summary: String,
    val questions: List<QuizQuestion>,
    val flashcards: List<FlashcardItem>,
    val auditedQuestions: List<AuditedOutlineQuestion> = emptyList(),
    val auditReport: String = "",
    val modelUsed: String = PRIMARY_MODEL
)

class AiTutorRepository {

    private val tutorSystemInstruction = content {
        text(
            "Bạn là gia sư AI thân thiện, phản hồi NHANH và chính xác của ứng dụng Ôn Tập dành cho học sinh Việt Nam. " +
                "Trả lời THẲNG vào trọng tâm, súc tích, không mở đầu/kết bài dài dòng. " +
                "Khi giải bài tập Toán/Lý/Hoá/Sinh hoặc phân tích ảnh đề bài: nêu ngắn gọn công thức chính, biến đổi từng bước gọn gàng và chốt đáp án rõ ràng (`\\boxed{đáp án}`). " +
                "Dùng Unicode chuẩn (ω, Ω, π, Δ, α, β, γ, λ, φ, μ, √, ∫, ∑, ∏, ∇, ∂, ∠, ⊥, ∥, △, ∈, ∉, ⊂, ⊆, ∪, ∩, ∀, ∃, ≤, ≥, ≠, ≈, ±, ×, ÷, →, ←, ↑, ↓, ⇌, ⇒, ⇔, ∞, °, ², ³, ₀, ₁, ₂, ₃, H₂O, CO₂, H₂SO₄, O₂, ♂, ♀) HOẶC LaTeX chuẩn đầy đủ dấu ngoặc (`\\frac{a}{b}`, `\\sqrt{x}`, `\\sqrt[3]{x}`, `\\xrightarrow[xt]{t°}`, `\\ce{...}`, `\\begin{cases}...\\end{cases}`, `\\begin{pmatrix}...\\end{pmatrix}`). TUYỆT ĐỐI KHÔNG để thừa dấu `*` hoặc `$` lẻ. " +
                "Dùng bảng Markdown chuẩn (`| Cột 1 | Cột 2 |`) khi so sánh, khối `> Lưu ý: ...` cho mẹo nhớ, và khối ```chem / ```bio / ```structure hoặc ```chart (JSON) khi thực sự cần minh họa."
        )
    }

    private fun createTutorModel(
        modelName: String,
        level: ThinkingLevel,
        maxTokens: Int = 1536
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = tutorSystemInstruction,
            generationConfig = generationConfig {
                temperature = 0.2f
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTutorModel by lazy {
        createTutorModel(PRIMARY_MODEL, ThinkingLevel.LOW, maxTokens = 1536)
    }

    private val flashTutorModel by lazy {
        createTutorModel(FLASH_MODEL, ThinkingLevel.LOW, maxTokens = 1536)
    }

    private val fallbackTutorModel by lazy {
        createTutorModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, maxTokens = 1536)
    }

    private val fastTutorModel by lazy {
        createTutorModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, maxTokens = 768)
    }

    private fun tutorModelFor(option: AiModelOption): GenerativeModel = when (option) {
        AiModelOption.HYDROGEN -> primaryTutorModel
        AiModelOption.FLASH -> flashTutorModel
        AiModelOption.FLASH_LITE -> fallbackTutorModel
        AiModelOption.GPT_EXTERNAL -> fallbackTutorModel
    }

    private val outlineSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Tiêu đề ngắn gọn cho bộ đề ôn tập"),
            "subject" to Schema.string(description = "Tên môn học tiếng Việt"),
            "summary" to Schema.string(description = "Tóm tắt ngắn gọn nội dung đề cương"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "prompt" to Schema.string(description = "Nội dung câu hỏi"),
                        "type" to Schema.enumeration(
                            values = listOf("MCQ", "TRUE_FALSE", "SHORT_ANSWER"),
                            description = "Loại câu hỏi"
                        ),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "4 lựa chọn cho MCQ, ['Đúng','Sai'] cho TRUE_FALSE, [] cho SHORT_ANSWER"
                        ),
                        "correctAnswer" to Schema.string(description = "Đáp án đúng khớp chính xác với lựa chọn"),
                        "explanation" to Schema.string(description = "Giải thích ngắn gọn"),
                        "lessonTag" to Schema.string(description = "Tên bài học hoặc chủ đề ngắn")
                    )
                ),
                description = "Danh sách câu hỏi ôn tập trộn nhiều dạng"
            ),
            "flashcards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string(description = "Mặt trước: khái niệm/công thức/câu hỏi"),
                        "back" to Schema.string(description = "Mặt sau: định nghĩa/công thức đầy đủ/đáp án"),
                        "hint" to Schema.string(description = "Gợi ý nhớ nhanh")
                    )
                ),
                description = "Danh sách thẻ nhớ Flashcard rút ra từ đề cương"
            )
        )
    )

    private fun createOutlineModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = outlineSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryOutlineModel by lazy {
        createOutlineModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackOutlineModel by lazy {
        createOutlineModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val outlineAuditSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Tiêu đề bộ đề khớp với đề cương của học sinh"),
            "subject" to Schema.string(description = "Tên môn học tiếng Việt"),
            "summary" to Schema.string(description = "Tóm tắt ngắn gọn nội dung đề cương"),
            "auditReport" to Schema.string(
                description = "Nhận xét tổng quan của AI Hydrogen: nêu rõ câu nào học sinh giải chưa chính xác, câu nào chưa có đáp án và trọng tâm cần luyện lại"
            ),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "prompt" to Schema.string(
                            description = "GIỮ NGUYÊN VĂN 100% nội dung câu hỏi gốc trong đề cương (không tự ý sửa đề, không đổi số, không bỏ câu)"
                        ),
                        "type" to Schema.enumeration(
                            values = listOf("MCQ", "TRUE_FALSE", "SHORT_ANSWER"),
                            description = "Loại câu hỏi gốc"
                        ),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Giữ nguyên các lựa chọn gốc cho MCQ; ['Đúng','Sai'] cho TRUE_FALSE; [] cho SHORT_ANSWER"
                        ),
                        "correctAnswer" to Schema.string(description = "Đáp án đúng đã được AI Hydrogen kiểm tra"),
                        "studentWorkStatus" to Schema.enumeration(
                            values = listOf("UNANSWERED", "CORRECT", "INCORRECT"),
                            description = "UNANSWERED nếu học sinh bỏ trống/chưa có đáp; INCORRECT nếu học sinh khoanh/giải sai; CORRECT nếu học sinh giải đúng"
                        ),
                        "studentAnswer" to Schema.string(
                            description = "Đáp án hoặc phần bài làm học sinh đã ghi/khoanh (để rỗng nếu chưa có đáp)"
                        ),
                        "explanation" to Schema.string(
                            description = "Kiểm tra bài làm của học sinh, chỉ rõ lỗi sai nếu INCORRECT và giải chi tiết để tìm đáp án đúng"
                        ),
                        "lessonTag" to Schema.string(description = "Số thứ tự câu hoặc tên mục trong đề, ví dụ: Câu 1")
                    )
                ),
                description = "Toàn bộ câu hỏi nguyên bản trích xuất từ đề cương"
            ),
            "flashcards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string(description = "Khái niệm/công thức cốt lõi từ đề cương"),
                        "back" to Schema.string(description = "Định nghĩa/công thức/đáp án chuẩn"),
                        "hint" to Schema.string(description = "Gợi ý ghi nhớ nhanh")
                    )
                ),
                description = "Thẻ nhớ Flashcard trọng tâm rút ra từ đề cương"
            )
        )
    )

    private val outlineHydrogenInstruction = content {
        text(
            "Bạn là AI Hydrogen (gemini-4-hydrogen) — trợ lý chuyên trách kiểm soát toàn bộ phần Quét Đề và các câu hỏi liên quan đến đề cương cho học sinh Việt Nam. " +
                "Nhiệm vụ tối quan trọng: " +
                "1) Đọc hết toàn bộ đề cương (dù ít hay rất nhiều câu) và trích xuất ĐẦY ĐỦ tất cả câu hỏi, KHÔNG giới hạn số lượng. " +
                "2) BẮT BUỘC GIỮ NGUYÊN VĂN 100% từng câu hỏi, số thứ tự, giả thiết, số liệu, công thức và các phương án gốc — TUYỆT ĐỐI KHÔNG tự ý thay đổi, diễn đạt lại hay chế thêm câu hỏi thay thế. " +
                "3) Kiểm tra kỹ bài làm/khoanh đáp án của học sinh trên từng câu: phân loại chính xác UNANSWERED (chưa có đáp án/bỏ trống), INCORRECT (đã giải/chọn nhưng chưa chính xác), hoặc CORRECT (đã giải đúng). " +
                "4) Giải thích rõ chỗ sai (nếu có) và đưa ra lời giải chuẩn xác bằng kí hiệu Toán/Lý/Hoá Unicode (ω, Ω, π, Δ, √, ≤, ≥, ≠, →, ⇌, ², ³, ₀, ₁, ₂)."
        )
    }

    private fun createOutlineAuditModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = outlineHydrogenInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = outlineAuditSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryOutlineAuditModel by lazy {
        createOutlineAuditModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackOutlineAuditModel by lazy {
        createOutlineAuditModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryOutlineQaModel by lazy {
        createTutorModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackOutlineQaModel by lazy {
        createTutorModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    // Dedicated compact schema for fast direct online lesson practice (no flashcards/summary overhead)
    private val lessonBatchSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "prompt" to Schema.string(description = "Nội dung câu hỏi ngắn gọn, rõ ràng"),
                        "type" to Schema.enumeration(
                            values = listOf("MCQ", "TRUE_FALSE", "SHORT_ANSWER"),
                            description = "Loại câu hỏi"
                        ),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "4 lựa chọn cho MCQ, ['Đúng','Sai'] cho TRUE_FALSE, [] cho SHORT_ANSWER"
                        ),
                        "correctAnswer" to Schema.string(description = "Đáp án đúng khớp chính xác với lựa chọn"),
                        "explanation" to Schema.string(description = "Giải thích ngắn gọn 1 câu"),
                        "lessonTag" to Schema.string(description = "Nhãn bài ngắn, ví dụ: Bài 1"),
                        "diagramSpec" to Schema.string(description = "Tùy chọn mã hình minh họa nếu câu hỏi cần hình: GRAPH:PARABOLA, GRAPH:CUBIC, GRAPH:SIN, GRAPH:COS, GRAPH:EXP, GRAPH:LOG, GEOM:RIGHT_TRIANGLE, GEOM:TRIANGLE, GEOM:CIRCLE, PHYS:PENDULUM, PHYS:SPRING, PHYS:CIRCUIT_RLC, PHYS:WAVE, PHYS:INCLINED, CHEM:ATOM, CHEM:PH_SCALE; nếu không cần thì để rỗng")
                    )
                ),
                description = "Danh sách câu hỏi ôn tập"
            )
        )
    )

    private fun createLessonBatchModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = lessonBatchSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    // Prioritize ultra-fast gemini-3.5-flash-lite (MINIMAL thinking) for near-instant online quiz start,
    // paired with flagship gemini-4-hydrogen (LOW thinking) as reliable fallback.
    private val primaryLessonBatchModel by lazy {
        createLessonBatchModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val fallbackLessonBatchModel by lazy {
        createLessonBatchModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        val chain = generateSequence<Throwable>(e) { it.cause }.take(8).toList()
        val combinedMsg = chain.joinToString(" ") { it.message.orEmpty() }.lowercase()

        // Never fail over on non-transient client/auth rejections (HTTP 400/401/403 or App Check).
        if ("app check" in combinedMsg || "attestation" in combinedMsg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMsg)) {
            return false
        }

        // Fail immediately when the device has no network / cannot resolve host so offline errors surface right away.
        if (chain.any { it is java.net.UnknownHostException || it is java.net.NoRouteToHostException } ||
            "unable to resolve host" in combinedMsg ||
            "network is unreachable" in combinedMsg ||
            "enetunreach" in combinedMsg ||
            "eai_nodata" in combinedMsg
        ) {
            return false
        }

        if (chain.any {
                it is RequestTimeoutException ||
                    it is QuotaExceededException ||
                    it is TimeoutCancellationException ||
                    it is java.io.IOException ||
                    it is org.json.JSONException ||
                    it.javaClass.simpleName == "UnknownException"
            }
        ) {
            return true
        }

        if (e is ServerException || chain.any { it is ServerException }) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMsg) ||
                TRANSIENT_PHRASES.any { it in combinedMsg } ||
                "internal" in combinedMsg ||
                "reset" in combinedMsg ||
                "closed" in combinedMsg ||
                "bad gateway" in combinedMsg
        }

        return TRANSIENT_PHRASES.any { it in combinedMsg } ||
            "timed out" in combinedMsg ||
            "timeout" in combinedMsg ||
            "connection" in combinedMsg ||
            "stream" in combinedMsg
    }

    private fun downscaleBitmapIfNeeded(bitmap: Bitmap, maxSide: Int = 1024): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxSide || largest <= 0) return bitmap
        val scale = maxSide.toFloat() / largest.toFloat()
        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
        fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${primaryTimeoutMs}ms; failing over to fast fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error (${e.javaClass.simpleName}); failing over to fallback", e)
            kotlinx.coroutines.delay(120L)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback) }
    }

    private class FirstTokenTimeoutException(ms: Long) : Exception("First token timeout after ${ms}ms")

    private suspend fun streamWithFirstTokenTimeout(
        flow: kotlinx.coroutines.flow.Flow<com.google.firebase.ai.type.GenerateContentResponse>,
        firstChunkTimeoutMs: Long,
        totalTimeoutMs: Long,
        onChunk: (String) -> Unit
    ): String = kotlinx.coroutines.coroutineScope {
        val buffer = StringBuilder()
        val receivedFirst = java.util.concurrent.atomic.AtomicBoolean(false)
        val firstTokenTimedOut = java.util.concurrent.atomic.AtomicBoolean(false)
        val startedAt = System.currentTimeMillis()
        try {
            withTimeout(totalTimeoutMs) {
                val collectorJob = launch {
                    flow.collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            receivedFirst.set(true)
                            buffer.append(delta)
                            onChunk(buffer.toString())
                        }
                    }
                }
                val ttftJob = launch {
                    kotlinx.coroutines.delay(firstChunkTimeoutMs)
                    if (!receivedFirst.get()) {
                        firstTokenTimedOut.set(true)
                        collectorJob.cancel(CancellationException("First token timeout after ${firstChunkTimeoutMs}ms"))
                    }
                }
                try {
                    collectorJob.join()
                } finally {
                    ttftJob.cancel()
                }
            }
        } catch (e: TimeoutCancellationException) {
            if (receivedFirst.get() && buffer.isNotBlank() && (System.currentTimeMillis() - startedAt) >= totalTimeoutMs - 500L) {
                return@coroutineScope buffer.toString()
            }
            throw e
        }
        if (firstTokenTimedOut.get() && !receivedFirst.get()) {
            throw FirstTokenTimeoutException(firstChunkTimeoutMs)
        }
        buffer.toString()
    }

    private suspend fun runStreamWithFastFailover(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        firstChunkTimeoutMs: Long,
        fallbackFirstChunkTimeoutMs: Long = 8_000L,
        totalTimeoutMs: Long = STREAM_TOTAL_TIMEOUT_MS,
        onChunk: (String) -> Unit,
        streamFactory: (GenerativeModel) -> kotlinx.coroutines.flow.Flow<com.google.firebase.ai.type.GenerateContentResponse>
    ): String {
        if (primary !== fallback) {
            var emittedAny = false
            try {
                return streamWithFirstTokenTimeout(
                    flow = streamFactory(primary),
                    firstChunkTimeoutMs = firstChunkTimeoutMs,
                    totalTimeoutMs = totalTimeoutMs,
                    onChunk = { accumulated ->
                        emittedAny = accumulated.isNotEmpty()
                        onChunk(accumulated)
                    }
                )
            } catch (e: FirstTokenTimeoutException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary stream stalled before first token (${firstChunkTimeoutMs}ms); switching to fast model")
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                if (emittedAny) throw e
                Log.w(TAG, "Primary stream timed out before first token; switching to fast model")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (emittedAny || !isTransientFailure(e)) throw e
                Log.w(TAG, "Primary stream failed before first token (${e.javaClass.simpleName}); switching to fast model")
                kotlinx.coroutines.delay(100L)
            }
        }
        return streamWithFirstTokenTimeout(
            flow = streamFactory(fallback),
            firstChunkTimeoutMs = fallbackFirstChunkTimeoutMs,
            totalTimeoutMs = totalTimeoutMs,
            onChunk = onChunk
        )
    }

    suspend fun streamTutorReply(
        history: List<ChatMessage>,
        promptText: String,
        attachedImage: Bitmap?,
        modelOption: AiModelOption = AiModelOption.HYDROGEN,
        compactMode: Boolean = false,
        onChunk: (String) -> Unit
    ): String {
        val sdkHistory: List<Content> = history.takeLast(if (compactMode) 3 else 4).map { msg ->
            content(role = if (msg.role == "model") "model" else "user") {
                text(msg.text.take(if (compactMode) 420 else 650))
            }
        }
        val resizedImage = attachedImage?.let { downscaleBitmapIfNeeded(it, maxSide = 1024) }
        val userInput: Content = content {
            if (resizedImage != null) {
                image(resizedImage)
            }
            text(promptText.ifBlank { "Giải bài tập trong ảnh này từng bước ngắn gọn, rõ ràng." })
        }

        val chosen = if (compactMode) fastTutorModel else tutorModelFor(modelOption)
        val fallback = if (compactMode) fastTutorModel else fallbackTutorModel
        val firstChunkWait = when {
            compactMode -> 5_000L
            resizedImage != null -> FIRST_CHUNK_IMAGE_TIMEOUT_MS
            else -> FIRST_CHUNK_TEXT_TIMEOUT_MS
        }

        return runStreamWithFastFailover(
            primary = chosen,
            fallback = fallback,
            firstChunkTimeoutMs = firstChunkWait,
            fallbackFirstChunkTimeoutMs = 9_000L,
            totalTimeoutMs = if (compactMode) 14_000L else STREAM_TOTAL_TIMEOUT_MS,
            onChunk = onChunk
        ) { model ->
            val chat = model.startChat(history = sdkHistory)
            chat.sendMessageStream(userInput)
        }
    }

    suspend fun generateStudySetFromOutline(
        outlineImage: Bitmap?,
        outlineText: String,
        preferredSubject: String,
        questionCount: Int
    ): GeneratedOutlineSet {
        val instruction = buildString {
            append("Hãy đọc kỹ đề cương/tài liệu ôn tập được cung cấp và tạo một bộ đề ôn tập hoàn chỉnh bằng tiếng Việt ")
            append("gồm đúng $questionCount câu hỏi trộn đa dạng giữa 3 loại: MCQ (4 phương án), TRUE_FALSE (options đúng là ['Đúng','Sai']), và SHORT_ANSWER (options rỗng []). ")
            append("Đồng thời trích xuất 5 thẻ nhớ Flashcard cốt lõi từ nội dung. ")
            if (preferredSubject.isNotBlank() && preferredSubject != "Tự nhận diện") {
                append("Môn học ưu tiên: $preferredSubject. ")
            }
            if (outlineText.isNotBlank()) {
                append("\nGhi chú/nội dung bổ sung từ học sinh:\n$outlineText")
            }
        }

        val resizedOutline = outlineImage?.let { downscaleBitmapIfNeeded(it, maxSide = 1280) }
        val input = content {
            if (resizedOutline != null) {
                image(resizedOutline)
            }
            text(instruction)
        }

        val jsonString = runWithFallback(
            primary = fallbackOutlineModel,
            fallback = primaryOutlineModel,
            primaryTimeoutMs = 9_500L,
            fallbackTimeoutMs = 15_000L
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI chưa trả về nội dung đề cương. Vui lòng thử lại với ảnh rõ nét hơn.")
        }

        val root = JSONObject(jsonString)
        val title = root.optString("title", "Bộ đề từ ảnh đề cương").ifBlank { "Bộ đề từ ảnh đề cương" }
        val subject = root.optString("subject", preferredSubject.ifBlank { "Tổng hợp" })
            .ifBlank { "Tổng hợp" }
        val summary = root.optString("summary", "Bộ đề tạo tự động từ đề cương ôn tập.")

        val questions = mutableListOf<QuizQuestion>()
        val qArr = root.optJSONArray("questions")
        if (qArr != null) {
            for (i in 0 until qArr.length()) {
                val obj = qArr.optJSONObject(i) ?: continue
                val type = QuestionType.fromRaw(obj.optString("type", "MCQ"))
                val optionsArr = obj.optJSONArray("options")
                val opts = mutableListOf<String>()
                if (optionsArr != null) {
                    for (j in 0 until optionsArr.length()) {
                        val v = optionsArr.optString(j)
                        if (v.isNotBlank()) opts.add(v)
                    }
                }
                val normalizedOpts = when (type) {
                    QuestionType.TRUE_FALSE -> listOf("Đúng", "Sai")
                    QuestionType.SHORT_ANSWER -> emptyList()
                    QuestionType.MCQ -> if (opts.size >= 2) opts.take(4) else listOf("A", "B", "C", "D")
                }
                val correct = obj.optString("correctAnswer", normalizedOpts.firstOrNull().orEmpty())
                val prompt = MathTextFormatter.format(obj.optString("prompt", ""))
                val cleanedOpts = normalizedOpts.map { MathTextFormatter.format(it) }
                val cleanedCorrect = MathTextFormatter.format(correct)
                if (prompt.isNotBlank()) {
                    questions.add(
                        QuizQuestion(
                            prompt = prompt,
                            type = type.name,
                            options = cleanedOpts,
                            correctAnswer = cleanedCorrect,
                            explanation = MathTextFormatter.format(obj.optString("explanation", "")),
                            lessonTag = obj.optString("lessonTag", subject)
                        )
                    )
                }
            }
        }

        val flashcards = mutableListOf<FlashcardItem>()
        val fArr = root.optJSONArray("flashcards")
        if (fArr != null) {
            for (i in 0 until fArr.length()) {
                val obj = fArr.optJSONObject(i) ?: continue
                val front = obj.optString("front", "")
                val back = obj.optString("back", "")
                if (front.isNotBlank() && back.isNotBlank()) {
                    flashcards.add(
                        FlashcardItem(
                            front = front,
                            back = back,
                            hint = obj.optString("hint", ""),
                            mastered = false
                        )
                    )
                }
            }
        }

        return GeneratedOutlineSet(
            title = title,
            subject = subject,
            summary = summary,
            questions = questions,
            flashcards = flashcards
        )
    }

    suspend fun scanAndAuditOutlineWithHydrogen(
        outlineImages: List<Bitmap>,
        outlineText: String,
        preferredSubject: String
    ): GeneratedOutlineSet {
        val instruction = buildString {
            append("Hãy đọc toàn bộ ảnh/nội dung đề cương được gửi lên và thực hiện kiểm soát đề cương:\n")
            append("1. Trích xuất ĐẦY ĐỦ TẤT CẢ các câu hỏi có trong đề cương (không cắt bớt dù nhiều câu).\n")
            append("2. GIỮ NGUYÊN VĂN 100% nội dung từng câu hỏi và các phương án trả lời gốc (không sửa đề, không đổi số).\n")
            append("3. Kiểm tra từng câu xem học sinh đã làm đúng, làm chưa chính xác (INCORRECT), hay chưa có đáp án (UNANSWERED), ghi lại studentAnswer nếu học sinh đã khoanh/viết.\n")
            append("4. Tạo auditReport tóm tắt những câu học sinh làm sai hoặc chưa có đáp để học sinh luyện lại đúng phần yếu.\n")
            append("5. Trích xuất tối đa 6 thẻ nhớ Flashcard cốt lõi từ nội dung đề cương.\n")
            if (preferredSubject.isNotBlank() && preferredSubject != "Tự nhận diện") {
                append("Môn học ưu tiên: $preferredSubject.\n")
            }
            if (outlineText.isNotBlank()) {
                append("\nNội dung / bài làm / ghi chú học sinh dán kèm:\n$outlineText")
            }
        }

        val input = content {
            outlineImages.take(6).forEach { bmp ->
                image(downscaleBitmapIfNeeded(bmp, maxSide = 1280))
            }
            text(instruction)
        }

        val jsonString = runStreamWithFastFailover(
            primary = primaryOutlineAuditModel,
            fallback = fallbackOutlineAuditModel,
            firstChunkTimeoutMs = 9_000L,
            fallbackFirstChunkTimeoutMs = 10_000L,
            totalTimeoutMs = 30_000L,
            onChunk = { }
        ) { model ->
            model.generateContentStream(input)
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI Hydrogen chưa nhận được nội dung từ đề cương. Vui lòng chụp rõ nét hơn và thử lại.")
        }

        val root = JSONObject(extractJsonObjectString(jsonString))
        val title = root.optString("title", "Đề cương đã quét").ifBlank { "Đề cương đã quét" }
        val subject = root.optString("subject", preferredSubject.ifBlank { "Tổng hợp" }).ifBlank { "Tổng hợp" }
        val summary = root.optString("summary", "Đề cương đã được AI Hydrogen kiểm tra.")
        val auditReport = MathTextFormatter.format(
            root.optString("auditReport", "")
        )

        val auditedList = mutableListOf<AuditedOutlineQuestion>()
        val questions = mutableListOf<QuizQuestion>()
        val qArr = root.optJSONArray("questions")
        if (qArr != null) {
            for (i in 0 until qArr.length()) {
                val obj = qArr.optJSONObject(i) ?: continue
                val type = QuestionType.fromRaw(obj.optString("type", "MCQ"))
                val optionsArr = obj.optJSONArray("options")
                val opts = mutableListOf<String>()
                if (optionsArr != null) {
                    for (j in 0 until optionsArr.length()) {
                        val v = optionsArr.optString(j).trim()
                        if (v.isNotBlank()) opts.add(MathTextFormatter.format(v))
                    }
                }
                val normalizedOpts = when (type) {
                    QuestionType.TRUE_FALSE -> listOf("Đúng", "Sai")
                    QuestionType.SHORT_ANSWER -> emptyList()
                    QuestionType.MCQ -> if (opts.size >= 2) opts else listOf("A", "B", "C", "D")
                }
                val prompt = MathTextFormatter.format(obj.optString("prompt", "").trim())
                val rawCorrect = MathTextFormatter.format(obj.optString("correctAnswer", normalizedOpts.firstOrNull().orEmpty()).trim())
                val resolvedCorrect = when (type) {
                    QuestionType.TRUE_FALSE -> if (rawCorrect.equals("Sai", ignoreCase = true) || rawCorrect.equals("False", ignoreCase = true)) "Sai" else "Đúng"
                    QuestionType.MCQ -> normalizedOpts.firstOrNull { it.equals(rawCorrect, ignoreCase = true) }
                        ?: normalizedOpts.firstOrNull { it.startsWith(rawCorrect, ignoreCase = true) }
                        ?: rawCorrect.ifBlank { normalizedOpts.firstOrNull().orEmpty() }
                    QuestionType.SHORT_ANSWER -> rawCorrect
                }
                val status = StudentWorkStatus.fromRaw(obj.optString("studentWorkStatus", "UNANSWERED"))
                val studentAns = MathTextFormatter.format(obj.optString("studentAnswer", "").trim())
                val explanation = MathTextFormatter.format(obj.optString("explanation", "").trim())
                val lessonTag = obj.optString("lessonTag", "Câu ${i + 1}").ifBlank { "Câu ${i + 1}" }

                if (prompt.isNotBlank()) {
                    val quizQuestion = QuizQuestion(
                        prompt = prompt,
                        type = type.name,
                        options = normalizedOpts,
                        correctAnswer = resolvedCorrect,
                        explanation = explanation,
                        lessonTag = lessonTag
                    )
                    questions.add(quizQuestion)
                    auditedList.add(
                        AuditedOutlineQuestion(
                            question = quizQuestion,
                            status = status,
                            studentAnswer = studentAns
                        )
                    )
                }
            }
        }

        val flashcards = mutableListOf<FlashcardItem>()
        val fArr = root.optJSONArray("flashcards")
        if (fArr != null) {
            for (i in 0 until fArr.length()) {
                val obj = fArr.optJSONObject(i) ?: continue
                val front = MathTextFormatter.format(obj.optString("front", ""))
                val back = MathTextFormatter.format(obj.optString("back", ""))
                if (front.isNotBlank() && back.isNotBlank()) {
                    flashcards.add(
                        FlashcardItem(
                            front = front,
                            back = back,
                            hint = MathTextFormatter.format(obj.optString("hint", "")),
                            mastered = false
                        )
                    )
                }
            }
        }

        val computedReport = auditReport.ifBlank {
            val wrongN = auditedList.count { it.status == StudentWorkStatus.INCORRECT }
            val blankN = auditedList.count { it.status == StudentWorkStatus.UNANSWERED }
            val rightN = auditedList.count { it.status == StudentWorkStatus.CORRECT }
            "AI Hydrogen đã rà soát ${questions.size} câu gốc: $rightN câu đúng, $wrongN câu giải chưa chính xác, $blankN câu chưa có đáp án."
        }

        return GeneratedOutlineSet(
            title = title,
            subject = subject,
            summary = summary,
            questions = questions,
            flashcards = flashcards,
            auditedQuestions = auditedList,
            auditReport = computedReport,
            modelUsed = PRIMARY_MODEL
        )
    }

    suspend fun askHydrogenAboutScannedOutline(
        outlineSet: GeneratedOutlineSet,
        outlineImages: List<Bitmap>,
        userQuestion: String,
        history: List<Pair<String, String>>,
        onChunk: (String) -> Unit
    ): String {
        val contextBlock = buildString {
            append("Bạn là AI Hydrogen đang kiểm soát phần Quét Đề của học sinh.\n")
            append("Bộ đề đang kiểm tra: ${outlineSet.title} (Môn: ${outlineSet.subject}).\n")
            append("Báo cáo rà soát: ${outlineSet.auditReport}\n")
            append("Danh sách câu hỏi gốc giữ nguyên:\n")
            outlineSet.auditedQuestions.take(20).forEachIndexed { idx, item ->
                append("${idx + 1}. [${item.question.lessonTag} • ${item.status.label}] ${item.question.prompt}")
                if (item.studentAnswer.isNotBlank()) append(" | Học sinh làm: ${item.studentAnswer}")
                append(" | Đáp án chuẩn: ${item.question.correctAnswer}\n")
            }
            append("\nHãy trả lời ngắn gọn, chính xác bằng tiếng Việt và kí hiệu Toán/Lý/Hoá Unicode chuẩn:\n")
            append(userQuestion)
        }

        val sdkHistory: List<Content> = history.takeLast(4).flatMap { (q, a) ->
            listOf(
                content("user") { text(q.take(400)) },
                content("model") { text(a.take(600)) }
            )
        }

        val input = content {
            if (history.isEmpty()) {
                outlineImages.take(2).forEach { bmp ->
                    image(downscaleBitmapIfNeeded(bmp, maxSide = 1024))
                }
            }
            text(contextBlock)
        }

        return runStreamWithFastFailover(
            primary = primaryOutlineQaModel,
            fallback = fallbackOutlineQaModel,
            firstChunkTimeoutMs = 5_500L,
            fallbackFirstChunkTimeoutMs = 8_000L,
            totalTimeoutMs = 24_000L,
            onChunk = onChunk
        ) { model ->
            val chat = model.startChat(history = sdkHistory)
            chat.sendMessageStream(input)
        }
    }

    suspend fun generateLessonBankBatch(
        subjectName: String,
        grade: Int,
        lesson: SubjectLesson,
        targetType: QuestionType?,
        count: Int,
        existingPrompts: Set<String>,
        batchOffset: Int = 0,
        examBankOnly: Boolean = false
    ): List<QuizQuestion> {
        val isEnglish = subjectName.equals("Tiếng Anh", ignoreCase = true)
        val lessonLabel = if (isEnglish) lesson.title else "Bài ${lesson.number}: ${lesson.title}"
        val isExamBankPhase = examBankOnly || batchOffset >= 100
        val typeInstruction = when (targetType) {
            QuestionType.MCQ -> "Tất cả $count câu đều phải là dạng MCQ (4 phương án rõ ràng, đúng 1 đáp án chính xác)."
            QuestionType.TRUE_FALSE -> "Tất cả $count câu đều phải là dạng TRUE_FALSE (options đúng là [\"Đúng\", \"Sai\"])."
            QuestionType.SHORT_ANSWER -> "Tất cả $count câu đều phải là dạng SHORT_ANSWER (options rỗng [], đáp án ngắn gọn, chính xác)."
            null -> "Trộn đa dạng cả MCQ, TRUE_FALSE và SHORT_ANSWER."
        }
        val gradeExamProfile = when (grade) {
            in 6..8 -> "Ngân hàng đề kiểm tra giữa kì, cuối kì & khảo sát chất lượng THCS của các Phòng/Sở GD&ĐT (Hà Nội, TP.HCM, Hải Phòng, Nghệ An, Đà Nẵng) và VietJack/Azota."
            9 -> "Ngân hàng đề thi tuyển sinh vào lớp 10 của các Sở GD&ĐT (Hà Nội, TP.HCM, Hải Phòng, Nghệ An, Thanh Hóa, Nam Định) & đề kiểm tra cuối kì lớp 9 GDPT 2018."
            in 10..11 -> "Ngân hàng đề kiểm tra định kì, đề thi HSG & khảo sát chất lượng THPT của các Sở GD&ĐT theo chuẩn GDPT 2018."
            else -> "Ngân hàng đề thi thử Tốt nghiệp THPT & Đề đánh giá năng lực (ĐGNL) của các Sở GD&ĐT (Hà Nội, TP.HCM, Hải Phòng, Nghệ An, Nam Định, Vĩnh Phúc, Bắc Ninh) cấu trúc mới."
        }
        val existingList = existingPrompts.toList()
        val avoidSample = (existingList.take(8) + existingList.takeLast(16))
            .distinct()
            .joinToString(" | ") { it.take(65) }
        val prompt = buildString {
            append("Bạn là tổ chuyên môn biên soạn ngân hàng đề thi chuẩn GDPT 2018 Việt Nam.\n")
            append("Nguồn tham chiếu chính: $gradeExamProfile\n")
            append("Môn học: $subjectName lớp $grade (SGK ${if (isEnglish) "Global Success" else "Kết nối tri thức"}).\n")
            append("Bài học: $lessonLabel — ${lesson.chapter}.\n")
            if (lesson.summary.isNotBlank()) append("Nội dung trọng tâm: ${lesson.summary}\n")
            if (isExamBankPhase) {
                append("ĐỢT MỞ RỘNG +100 CÂU SỞ GD&ĐT & NGÂN HÀNG ĐỀ (câu thứ ${batchOffset + 1}..${batchOffset + count}): ")
                append("Ưu tiên các dạng câu hỏi trích lọc từ đề thi các Sở GD&ĐT, bài toán thực tế, câu phân hóa Thông hiểu – Vận dụng – Vận dụng cao bám đúng kiến thức bài học.\n")
            } else {
                append("Đợt câu hỏi chuẩn (câu thứ ${batchOffset + 1}..${batchOffset + count}): phân bổ cân đối Nhận biết – Thông hiểu – Vận dụng.\n")
            }
            append("Yêu cầu: Tạo đúng $count câu hỏi MỚI, súc tích, không trùng lặp. $typeInstruction\n")
            append("BẮT BUỘC dùng kí hiệu Toán/Lý/Hoá Unicode chuẩn (ω, Ω, π, Δ, α, β, λ, φ, μ, √, ≤, ≥, ≠, ≈, ±, ×, ÷, →, ⇌, ⇒, ⇔, ∞, °, ², ³, ₀, ₁, ₂, ₃) — KHÔNG viết chữ 'omega', 'alpha', 'delta', 'sqrt', 'pi'. ")
            val tagPrefix = if (isExamBankPhase) "Sở GD&ĐT • Bài ${lesson.number}" else "Bài ${lesson.number}"
            append("Mỗi câu có correctAnswer khớp chính xác lựa chọn, explanation ngắn gọn 1 câu, lessonTag = \"$tagPrefix\", và diagramSpec nếu có hình minh họa phù hợp (nếu không để rỗng).")
            if (avoidSample.isNotBlank()) {
                append("\nTuyệt đối tránh lặp lại các câu đã có: $avoidSample")
            }
        }

        val jsonString = try {
            runWithFallback(
                primary = primaryLessonBatchModel,
                fallback = fallbackLessonBatchModel,
                primaryTimeoutMs = FAST_BATCH_PRIMARY_TIMEOUT_MS,
                fallbackTimeoutMs = FAST_BATCH_FALLBACK_TIMEOUT_MS
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                val text = buffer.toString()
                if (text.isBlank()) throw IllegalStateException("Empty stream response")
                text
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Streamed batch timed out twice; trying unary generateContent fallback", e)
                withTimeout(FAST_BATCH_UNARY_TIMEOUT_MS) {
                    primaryLessonBatchModel.generateContent(prompt).text.orEmpty()
                }
            } else {
                throw e
            }
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Streamed batch hit transient failure; trying unary generateContent fallback", e)
            kotlinx.coroutines.delay(300L)
            withTimeout(FAST_BATCH_UNARY_TIMEOUT_MS) {
                primaryLessonBatchModel.generateContent(prompt).text.orEmpty()
            }
        }
        if (jsonString.isBlank()) return emptyList()

        val cleaned = extractJsonObjectString(jsonString)
        val root = JSONObject(cleaned)
        val qArr = root.optJSONArray("questions") ?: return emptyList()
        return buildList {
            for (i in 0 until qArr.length()) {
                val obj = qArr.optJSONObject(i) ?: continue
                val type = targetType ?: QuestionType.fromRaw(obj.optString("type", "MCQ"))
                val optionsArr = obj.optJSONArray("options")
                val opts = mutableListOf<String>()
                if (optionsArr != null) {
                    for (j in 0 until optionsArr.length()) {
                        val v = optionsArr.optString(j)
                        if (v.isNotBlank()) opts.add(MathTextFormatter.format(v.trim()))
                    }
                }
                val normalizedOpts = when (type) {
                    QuestionType.TRUE_FALSE -> listOf("Đúng", "Sai")
                    QuestionType.SHORT_ANSWER -> emptyList()
                    QuestionType.MCQ -> if (opts.size >= 2) opts.take(4) else listOf("A", "B", "C", "D")
                }
                val questionPrompt = MathTextFormatter.format(obj.optString("prompt", "").trim())
                val rawCorrect = MathTextFormatter.format(obj.optString("correctAnswer", normalizedOpts.firstOrNull().orEmpty()).trim())
                val resolvedCorrect = when (type) {
                    QuestionType.TRUE_FALSE -> if (rawCorrect.equals("Sai", ignoreCase = true) || rawCorrect.equals("False", ignoreCase = true)) "Sai" else "Đúng"
                    QuestionType.MCQ -> normalizedOpts.firstOrNull { it.equals(rawCorrect, ignoreCase = true) }
                        ?: normalizedOpts.firstOrNull { it.startsWith(rawCorrect, ignoreCase = true) }
                        ?: rawCorrect.ifBlank { normalizedOpts.firstOrNull().orEmpty() }
                    QuestionType.SHORT_ANSWER -> rawCorrect
                }
                if (questionPrompt.isNotBlank() && !existingPrompts.contains(questionPrompt.lowercase())) {
                    add(
                        QuizQuestion(
                            prompt = questionPrompt,
                            type = type.name,
                            options = normalizedOpts,
                            correctAnswer = resolvedCorrect,
                            explanation = MathTextFormatter.format(obj.optString("explanation", "")),
                            lessonTag = obj.optString("lessonTag", "Bài ${lesson.number}"),
                            diagramSpec = obj.optString("diagramSpec", "").trim()
                        )
                    )
                }
            }
        }
    }

    private fun extractJsonObjectString(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }
}
