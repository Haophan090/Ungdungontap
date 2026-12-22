package com.example.data

import android.content.Context
import com.example.model.QuestionType
import com.example.model.QuizQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class OfflineLessonPack(
    val id: String,
    val subject: String,
    val grade: Int,
    val lessonNumber: Int,
    val lessonTitle: String,
    val chapter: String,
    val summary: String,
    val questions: List<QuizQuestion>,
    val sourceLabel: String = "Tải trước Offline",
    val downloadedAtMillis: Long = System.currentTimeMillis()
) {
    val estimatedBytes: Int
        get() = (lessonTitle.length + chapter.length + summary.length +
            questions.sumOf {
                it.prompt.length + it.correctAnswer.length + it.explanation.length +
                    it.options.sumOf { opt -> opt.length }
            }) * 2
}

class OfflineLessonsRepository(context: Context) {

    private val storageFile = File(context.applicationContext.filesDir, "offline_lessons_v1.json")

    private val _packs = MutableStateFlow(loadFromDisk())
    val packs: StateFlow<List<OfflineLessonPack>> = _packs.asStateFlow()

    private fun loadFromDisk(): List<OfflineLessonPack> {
        if (!storageFile.exists()) return emptyList()
        return runCatching {
            val raw = storageFile.readText(Charsets.UTF_8)
            if (raw.isBlank()) return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val qArr = obj.optJSONArray("questions") ?: JSONArray()
                    val questions = buildList {
                        for (j in 0 until qArr.length()) {
                            val qObj = qArr.optJSONObject(j) ?: continue
                            val optsArr = qObj.optJSONArray("options") ?: JSONArray()
                            val opts = buildList {
                                for (k in 0 until optsArr.length()) {
                                    add(optsArr.optString(k))
                                }
                            }
                            add(
                                QuizQuestion(
                                    prompt = qObj.optString("prompt"),
                                    type = qObj.optString("type", QuestionType.MCQ.name),
                                    options = opts,
                                    correctAnswer = qObj.optString("correctAnswer"),
                                    explanation = qObj.optString("explanation"),
                                    lessonTag = qObj.optString("lessonTag"),
                                    imageUrl = qObj.optString("imageUrl"),
                                    diagramSpec = qObj.optString("diagramSpec")
                                )
                            )
                        }
                    }
                    add(
                        OfflineLessonPack(
                            id = obj.optString("id"),
                            subject = obj.optString("subject"),
                            grade = obj.optInt("grade", 12),
                            lessonNumber = obj.optInt("lessonNumber", 0),
                            lessonTitle = obj.optString("lessonTitle"),
                            chapter = obj.optString("chapter"),
                            summary = obj.optString("summary"),
                            questions = questions,
                            sourceLabel = obj.optString("sourceLabel", "Tải trước Offline"),
                            downloadedAtMillis = obj.optLong("downloadedAtMillis", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.downloadedAtMillis }
        }.getOrDefault(emptyList())
    }

    private suspend fun persistToDisk(list: List<OfflineLessonPack>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        list.forEach { pack ->
            val qArr = JSONArray()
            pack.questions.forEach { q ->
                val optsArr = JSONArray()
                q.options.forEach { optsArr.put(it) }
                qArr.put(
                    JSONObject().apply {
                        put("prompt", q.prompt)
                        put("type", q.resolvedType().name)
                        put("options", optsArr)
                        put("correctAnswer", q.correctAnswer)
                        put("explanation", q.explanation)
                        put("lessonTag", q.lessonTag)
                        if (q.imageUrl.isNotBlank()) put("imageUrl", q.imageUrl)
                        if (q.diagramSpec.isNotBlank()) put("diagramSpec", q.diagramSpec)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", pack.id)
                    put("subject", pack.subject)
                    put("grade", pack.grade)
                    put("lessonNumber", pack.lessonNumber)
                    put("lessonTitle", pack.lessonTitle)
                    put("chapter", pack.chapter)
                    put("summary", pack.summary)
                    put("sourceLabel", pack.sourceLabel)
                    put("downloadedAtMillis", pack.downloadedAtMillis)
                    put("questions", qArr)
                }
            )
        }
        val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
        tmp.writeText(arr.toString(), Charsets.UTF_8)
        tmp.renameTo(storageFile)
    }

    suspend fun savePack(pack: OfflineLessonPack) {
        val updated = (listOf(pack) + _packs.value.filterNot { it.id == pack.id })
            .sortedByDescending { it.downloadedAtMillis }
        _packs.value = updated
        persistToDisk(updated)
    }

    suspend fun deletePack(id: String) {
        val updated = _packs.value.filterNot { it.id == id }
        _packs.value = updated
        persistToDisk(updated)
    }

    suspend fun clearAll() {
        _packs.value = emptyList()
        persistToDisk(emptyList())
    }

    companion object {
        fun lessonPackId(subject: String, grade: Int, lessonNumber: Int): String {
            val safeSubj = subject.trim().lowercase().replace(Regex("\\s+"), "_")
            return "lesson_${safeSubj}_${grade}_b$lessonNumber"
        }

        fun studySetPackId(setId: String, grade: Int): String = "set_${grade}_$setId"
    }
}
