package com.example.data

import android.net.Uri
import com.example.model.QuestionType
import com.example.model.QuizQuestion
import com.example.util.MathTextFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class WebPortalLink(
    val id: String,
    val label: String,
    val url: String,
    val description: String
)

/**
 * Fetches online question banks directly into memory (RAM) from HTTPS URLs
 * without persisting downloaded question payloads onto device storage.
 */
object WebQuestionBankRepository {

    const val DEFAULT_CENTRAL_PORTAL_URL = "https://khoahoc.vietjack.com/"

    fun centralizedLinksFor(subjectName: String, grade: Int, lessonTitle: String = ""): List<WebPortalLink> {
        return listOf(
            WebPortalLink(
                id = "vietjack_portal",
                label = "Kho VietJack",
                url = "https://khoahoc.vietjack.com/thi-online/lop-$grade",
                description = "Đề & trắc nghiệm $subjectName Lớp $grade trên VietJack"
            ),
            WebPortalLink(
                id = "loigiaihay",
                label = "Loigiaihay",
                url = "https://loigiaihay.com/",
                description = "Lý thuyết & bài tập $subjectName Lớp $grade"
            ),
            WebPortalLink(
                id = "azota",
                label = "Azota",
                url = "https://azota.vn/vi/kho-de",
                description = "Kho đề thi trực tuyến có đáp án"
            ),
            WebPortalLink(
                id = "studocu",
                label = "Studocu",
                url = "https://www.studocu.com/vn",
                description = "Tài liệu & đề cương ôn tập $subjectName Lớp $grade"
            ),
            WebPortalLink(
                id = "tuyensinh247",
                label = "Tuyensinh247",
                url = "https://tuyensinh247.com/",
                description = "Ngân hàng đề kiểm tra trực tuyến"
            ),
            WebPortalLink(
                id = "so_gd_dt",
                label = "Đề Sở GD&ĐT",
                url = "https://thuvienhoclieu.com/",
                description = "Đề thi thử & khảo sát các Sở GD&ĐT Lớp $grade"
            )
        )
    }

    fun isValidHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val uri = Uri.parse(trimmed)
            !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    /**
     * Fetches a remote JSON question bank URL directly into memory (0 KB saved on disk).
     * Supports:
     * 1) Object containing `questions` array: `{"questions":[{prompt,type,options,correctAnswer,explanation,imageUrl,diagramSpec}]}`
     * 2) Top-level JSONArray of question objects.
     */
    suspend fun fetchQuestionsFromJsonUrl(
        rawUrl: String,
        defaultTag: String = "Web tổng hợp"
    ): List<QuizQuestion> = withContext(Dispatchers.IO) {
        val cleanUrl = rawUrl.trim()
        require(isValidHttpsUrl(cleanUrl)) {
            "Đường link phải bắt đầu bằng https:// hợp lệ."
        }

        val connection = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            useCaches = false
            setRequestProperty("Accept", "application/json, text/plain")
            setRequestProperty("Cache-Control", "no-cache, no-store")
        }

        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Máy chủ web trả về mã lỗi HTTP $code.")
            }
            val contentType = connection.contentType.orEmpty().lowercase()
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
            if (body.isBlank()) {
                throw IllegalStateException("Đường link không có nội dung câu hỏi.")
            }
            if (body.startsWith("<") && !body.startsWith("{") && !body.startsWith("[")) {
                throw IllegalStateException("Đường link này là trang web HTML (không phải tệp JSON câu hỏi). Hãy mở bằng Trình duyệt Web tổng hợp.")
            }
            if ("html" in contentType && !body.startsWith("{") && !body.startsWith("[")) {
                throw IllegalStateException("Đường link trả về trang HTML, không phải dữ liệu JSON câu hỏi.")
            }
            parseJsonQuestions(body, defaultTag)
        } finally {
            connection.disconnect()
        }
    }

    fun parseJsonQuestions(rawJson: String, defaultTag: String = "Web tổng hợp"): List<QuizQuestion> {
        val trimmed = rawJson.trim()
        val array: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("questions")
                    ?: obj.optJSONArray("items")
                    ?: obj.optJSONArray("data")
                    ?: throw IllegalStateException("Không tìm thấy danh sách câu hỏi (`questions`) trong JSON.")
            }
            else -> throw IllegalStateException("Nội dung từ đường link không đúng định dạng JSON.")
        }

        return buildList {
            for (i in 0 until array.length()) {
                val qObj = array.optJSONObject(i) ?: continue
                val promptRaw = qObj.optString("prompt").ifBlank {
                    qObj.optString("question").ifBlank { qObj.optString("content") }
                }
                val prompt = MathTextFormatter.format(promptRaw.trim())
                if (prompt.isBlank()) continue

                val type = QuestionType.fromRaw(qObj.optString("type", QuestionType.MCQ.name))
                val optsArr = qObj.optJSONArray("options") ?: qObj.optJSONArray("choices")
                val opts = mutableListOf<String>()
                if (optsArr != null) {
                    for (j in 0 until optsArr.length()) {
                        val item = optsArr.optString(j).trim()
                        if (item.isNotBlank()) opts.add(MathTextFormatter.format(item))
                    }
                }
                val normalizedOpts = when (type) {
                    QuestionType.TRUE_FALSE -> listOf("Đúng", "Sai")
                    QuestionType.SHORT_ANSWER -> emptyList()
                    QuestionType.MCQ -> if (opts.size >= 2) opts.take(6) else listOf("A", "B", "C", "D")
                }

                val rawCorrect = qObj.optString("correctAnswer").ifBlank {
                    qObj.optString("answer").ifBlank { normalizedOpts.firstOrNull().orEmpty() }
                }
                val formattedCorrect = MathTextFormatter.format(rawCorrect.trim())
                val resolvedCorrect = when (type) {
                    QuestionType.TRUE_FALSE ->
                        if (formattedCorrect.equals("Sai", true) || formattedCorrect.equals("False", true)) "Sai" else "Đúng"
                    QuestionType.MCQ ->
                        normalizedOpts.firstOrNull { it.equals(formattedCorrect, true) }
                            ?: normalizedOpts.firstOrNull { it.startsWith(formattedCorrect, true) }
                            ?: formattedCorrect.ifBlank { normalizedOpts.firstOrNull().orEmpty() }
                    QuestionType.SHORT_ANSWER -> formattedCorrect
                }

                add(
                    QuizQuestion(
                        prompt = prompt,
                        type = type.name,
                        options = normalizedOpts,
                        correctAnswer = resolvedCorrect,
                        explanation = MathTextFormatter.format(qObj.optString("explanation").trim()),
                        lessonTag = qObj.optString("lessonTag").ifBlank { defaultTag },
                        imageUrl = qObj.optString("imageUrl").ifBlank { qObj.optString("image") }.trim(),
                        diagramSpec = qObj.optString("diagramSpec").trim()
                    )
                )
            }
        }
    }
}
