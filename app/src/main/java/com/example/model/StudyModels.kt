package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class QuestionType(val label: String) {
    MCQ("Trắc nghiệm ABCD"),
    TRUE_FALSE("Đúng / Sai"),
    SHORT_ANSWER("Trả lời ngắn");

    companion object {
        fun fromRaw(raw: String?): QuestionType =
            entries.firstOrNull { it.name == raw } ?: MCQ
    }
}

enum class ExamMode(val label: String) {
    PRACTICE("Bài luyện tập"),
    MOCK_EXAM("Bài thi thử");

    companion object {
        fun fromRaw(raw: String?): ExamMode =
            entries.firstOrNull { it.name == raw } ?: PRACTICE
    }
}

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    val prompt: String = "",
    val type: String = QuestionType.MCQ.name,
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val explanation: String = "",
    val lessonTag: String = "",
    val imageUrl: String = "",
    val diagramSpec: String = ""
) {
    fun resolvedType(): QuestionType = QuestionType.fromRaw(type)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "prompt" to prompt.trim().take(600),
        "type" to resolvedType().name,
        "options" to options.map { it.trim().take(240) }.take(8),
        "correctAnswer" to correctAnswer.trim().take(240),
        "explanation" to explanation.trim().take(800),
        "lessonTag" to lessonTag.trim().take(80),
        "imageUrl" to imageUrl.trim().take(400),
        "diagramSpec" to diagramSpec.trim().take(120)
    )
}

@Keep
@IgnoreExtraProperties
data class StudySet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val description: String = "",
    val sourceLabel: String = "Tự tạo",
    val questionCount: Long = 0L,
    val questions: List<QuizQuestion> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FlashcardItem(
    val front: String = "",
    val back: String = "",
    val hint: String = "",
    val mastered: Boolean = false
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "front" to front.trim().take(300),
        "back" to back.trim().take(500),
        "hint" to hint.trim().take(200),
        "mastered" to mastered
    )
}

@Keep
@IgnoreExtraProperties
data class FlashcardDeck(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val description: String = "",
    val cards: List<FlashcardItem> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val setTitle: String = "",
    val subject: String = "",
    val mode: String = ExamMode.PRACTICE.name,
    val score: Long = 0L,
    val correctCount: Long = 0L,
    val totalCount: Long = 0L,
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun resolvedMode(): ExamMode = ExamMode.fromRaw(mode)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val hasImage: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SubjectMeta(
    val id: String,
    val name: String,
    val shortDesc: String,
    val tag: String,
    val imageRes: Int
)

data class GradeOption(
    val grade: Int,
    val label: String,
    val stage: String,
    val subtitle: String
)

data class ExternalBankResource(
    val id: String,
    val title: String,
    val provider: String,
    val subject: String,
    val level: String,
    val description: String,
    val url: String
)

data class QuizConfig(
    val setTitle: String,
    val subject: String,
    val mode: ExamMode,
    val durationMinutes: Int,
    val shuffleQuestions: Boolean,
    val shuffleOptions: Boolean,
    val typeFilter: QuestionType? = null,
    val questions: List<QuizQuestion>
)

enum class LessonQuestionSourceMode(
    val label: String,
    val subtitle: String,
    val targetCount: Int
) {
    FULL_200(
        label = "Trọn bộ 200 câu/bài",
        subtitle = "100 câu chuẩn SGK + 100 câu Ngân hàng đề & Sở GD&ĐT",
        targetCount = 200
    ),
    EXAM_BANK_100(
        label = "+100 câu Sở GD&ĐT",
        subtitle = "Chuyên sâu đề thi thử & Ngân hàng đề thi các Sở GD&ĐT",
        targetCount = 100
    )
}

data class ActiveQuizSession(
    val config: QuizConfig,
    val preparedQuestions: List<QuizQuestion>,
    val answers: Map<Int, String> = emptyMap(),
    val currentIndex: Int = 0,
    val elapsedSeconds: Int = 0,
    val remainingSeconds: Int = config.durationMinutes * 60,
    val submitted: Boolean = false,
    val isOnlineLessonMode: Boolean = false,
    val targetQuestionCount: Int = 0,
    val isLoadingMore: Boolean = false,
    val loadError: String? = null,
    val lessonContextKey: String? = null,
    val examBankOnly: Boolean = false
)

data class SearchResults(
    val subjects: List<SubjectMeta> = emptyList(),
    val studySets: List<StudySet> = emptyList(),
    val questions: List<Pair<StudySet, QuizQuestion>> = emptyList(),
    val decks: List<FlashcardDeck> = emptyList(),
    val externalResources: List<ExternalBankResource> = emptyList()
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
