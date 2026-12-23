package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiModelOption
import com.example.data.AiTutorRepository
import com.example.data.AppPreferencesAndStats
import com.example.data.CuratedStudyData
import com.example.data.GeneratedOutlineSet
import com.example.data.OfflineLessonPack
import com.example.data.OfflineLessonsRepository
import com.example.data.StudyRepository
import com.example.data.SubjectLesson
import com.example.data.WebQuestionBankRepository
import com.example.model.ActiveQuizSession
import com.example.model.ChatMessage
import com.example.model.ExamMode
import com.example.model.ExamResult
import com.example.model.FlashcardDeck
import com.example.model.FlashcardItem
import com.example.model.QuestionType
import com.example.model.QuizConfig
import com.example.model.QuizQuestion
import com.example.model.SearchResults
import com.example.model.StudySet
import com.example.model.UiState
import com.example.util.CalculatorMode
import com.example.util.NetworkMonitor
import com.example.util.TapSoundStyle
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONException
import java.io.IOException
import java.net.UnknownHostException
import java.util.UUID

private const val TAG = "StudyViewModel"

class StudyViewModel(
    private val studyRepository: StudyRepository?,
    private val aiRepository: AiTutorRepository,
    private val offlineRepository: OfflineLessonsRepository? = null,
    private val prefsAndStats: AppPreferencesAndStats? = null,
    val currentUserId: String?,
    val isGuest: Boolean
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Guest or optimistic local state
    private val _guestStudySets = MutableStateFlow<List<StudySet>>(emptyList())
    private val _guestDecks = MutableStateFlow<List<FlashcardDeck>>(emptyList())
    private val _guestResults = MutableStateFlow<List<ExamResult>>(emptyList())
    private val _guestMessages = MutableStateFlow<List<ChatMessage>>(emptyList())

    // Cloud streams when signed in with Google
    private val _cloudStudySets = MutableStateFlow<List<StudySet>>(emptyList())
    private val _cloudDecks = MutableStateFlow<List<FlashcardDeck>>(emptyList())
    private val _cloudResults = MutableStateFlow<List<ExamResult>>(emptyList())
    private val _cloudMessages = MutableStateFlow<List<ChatMessage>>(emptyList())

    private val _streamingAiText = MutableStateFlow<String?>(null)
    val streamingAiText: StateFlow<String?> = _streamingAiText.asStateFlow()

    private val _isAiReplying = MutableStateFlow(false)
    val isAiReplying: StateFlow<Boolean> = _isAiReplying.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    // Scan outline photo state & AI Hydrogen controller Q&A
    private val _scanState = MutableStateFlow<UiState<GeneratedOutlineSet>>(UiState.Idle)
    val scanState: StateFlow<UiState<GeneratedOutlineSet>> = _scanState.asStateFlow()

    private val _outlineQaHistory = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val outlineQaHistory: StateFlow<List<Pair<String, String>>> = _outlineQaHistory.asStateFlow()

    private val _outlineQaStreaming = MutableStateFlow<String?>(null)
    val outlineQaStreaming: StateFlow<String?> = _outlineQaStreaming.asStateFlow()

    private val _isOutlineQaReplying = MutableStateFlow(false)
    val isOutlineQaReplying: StateFlow<Boolean> = _isOutlineQaReplying.asStateFlow()

    private val _outlineQaError = MutableStateFlow<String?>(null)
    val outlineQaError: StateFlow<String?> = _outlineQaError.asStateFlow()

    // Search query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Active quiz session
    private val _activeQuiz = MutableStateFlow<ActiveQuizSession?>(null)
    val activeQuiz: StateFlow<ActiveQuizSession?> = _activeQuiz.asStateFlow()

    // Isolated timer flows so 1-second ticks only recompose the timer pill instead of the whole screen!
    private val _quizElapsedSeconds = MutableStateFlow(0)
    val quizElapsedSeconds: StateFlow<Int> = _quizElapsedSeconds.asStateFlow()
    private val _quizRemainingSeconds = MutableStateFlow(0)
    val quizRemainingSeconds: StateFlow<Int> = _quizRemainingSeconds.asStateFlow()

    private var timerJob: Job? = null
    private var onlineFetchJob: Job? = null
    @Volatile
    private var lastReportedOnline: Boolean = true

    private data class OnlineLessonMeta(
        val key: String,
        val subjectName: String,
        val grade: Int,
        val lesson: SubjectLesson,
        val typeFilter: QuestionType?,
        val shuffleOptions: Boolean,
        val targetCount: Int = ONLINE_LESSON_TARGET_COUNT,
        val examBankOnly: Boolean = false
    )

    private var activeOnlineLessonMeta: OnlineLessonMeta? = null

    // Strictly scoped to the active quiz session for batch deduplication; cleared on exit/start/offline.
    private val _onlineLessonPools = MutableStateFlow<Map<String, List<QuizQuestion>>>(emptyMap())

    // Selected grade & automatic exam bank sync
    private val _selectedGrade = MutableStateFlow<Int?>(null)
    val selectedGrade: StateFlow<Int?> = _selectedGrade.asStateFlow()

    private val _isSyncingGrade = MutableStateFlow(false)
    val isSyncingGrade: StateFlow<Boolean> = _isSyncingGrade.asStateFlow()

    private val _syncedBuiltInSets = MutableStateFlow(CuratedStudyData.studySetsForGrade(12))
    private val _syncedBuiltInDecks = MutableStateFlow(CuratedStudyData.decksForGrade(12))
    private val _syncedExternalResources = MutableStateFlow(CuratedStudyData.externalResourcesForGrade(12))
    val syncedExternalResources: StateFlow<List<com.example.model.ExternalBankResource>> =
        _syncedExternalResources.asStateFlow()

    // Offline downloaded lesson packs
    private val _fallbackOfflinePacks = MutableStateFlow<List<OfflineLessonPack>>(emptyList())
    val offlinePacks: StateFlow<List<OfflineLessonPack>> =
        offlineRepository?.packs ?: _fallbackOfflinePacks.asStateFlow()

    private val _downloadingOfflineIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingOfflineIds: StateFlow<Set<String>> = _downloadingOfflineIds.asStateFlow()

    // Fallback flows when prefsAndStats is null
    private val _fallbackTapSoundStyle = MutableStateFlow(TapSoundStyle.WOOD)
    private val _fallbackHapticEnabled = MutableStateFlow(true)
    private val _fallbackDefaultShuffle = MutableStateFlow(true)
    private val _fallbackDefaultDuration = MutableStateFlow(15)
    private val _fallbackCalculatorMode = MutableStateFlow(CalculatorMode.SCIENTIFIC)
    private val _fallbackAiModelId = MutableStateFlow(AiModelOption.HYDROGEN.id)
    private val _fallbackTotalAnswered = MutableStateFlow(0)
    private val _fallbackTotalWrong = MutableStateFlow(0)
    private val _fallbackStarredQuestions = MutableStateFlow<List<QuizQuestion>>(emptyList())
    private val _fallbackWrongQuestions = MutableStateFlow<List<QuizQuestion>>(emptyList())
    private val _fallbackCustomWebBankUrl = MutableStateFlow("")
    private val _fallbackStreakDays = MutableStateFlow(0)
    private val _fallbackBestStreakDays = MutableStateFlow(0)
    private val _fallbackStudiedToday = MutableStateFlow(false)
    private val _fallbackStreakReminderEnabled = MutableStateFlow(false)

    val tapSoundStyle: StateFlow<TapSoundStyle> =
        prefsAndStats?.tapSoundStyle ?: _fallbackTapSoundStyle.asStateFlow()
    val hapticEnabled: StateFlow<Boolean> =
        prefsAndStats?.hapticEnabled ?: _fallbackHapticEnabled.asStateFlow()
    val defaultShuffle: StateFlow<Boolean> =
        prefsAndStats?.defaultShuffle ?: _fallbackDefaultShuffle.asStateFlow()
    val defaultDurationMinutes: StateFlow<Int> =
        prefsAndStats?.defaultDurationMinutes ?: _fallbackDefaultDuration.asStateFlow()
    val calculatorMode: StateFlow<CalculatorMode> =
        prefsAndStats?.calculatorMode ?: _fallbackCalculatorMode.asStateFlow()
    val selectedAiModelId: StateFlow<String> =
        prefsAndStats?.selectedAiModelId ?: _fallbackAiModelId.asStateFlow()
    val totalQuestionsAnswered: StateFlow<Int> =
        prefsAndStats?.totalQuestionsAnswered ?: _fallbackTotalAnswered.asStateFlow()
    val totalWrongAnswers: StateFlow<Int> =
        prefsAndStats?.totalWrongAnswers ?: _fallbackTotalWrong.asStateFlow()
    val starredQuestions: StateFlow<List<QuizQuestion>> =
        prefsAndStats?.starredQuestions ?: _fallbackStarredQuestions.asStateFlow()
    val wrongQuestions: StateFlow<List<QuizQuestion>> =
        prefsAndStats?.wrongQuestions ?: _fallbackWrongQuestions.asStateFlow()
    val customWebBankUrl: StateFlow<String> =
        prefsAndStats?.customWebBankUrl ?: _fallbackCustomWebBankUrl.asStateFlow()
    val currentStreakDays: StateFlow<Int> =
        prefsAndStats?.currentStreakDays ?: _fallbackStreakDays.asStateFlow()
    val bestStreakDays: StateFlow<Int> =
        prefsAndStats?.bestStreakDays ?: _fallbackBestStreakDays.asStateFlow()
    val studiedToday: StateFlow<Boolean> =
        prefsAndStats?.studiedToday ?: _fallbackStudiedToday.asStateFlow()
    val streakReminderEnabled: StateFlow<Boolean> =
        prefsAndStats?.streakReminderEnabled ?: _fallbackStreakReminderEnabled.asStateFlow()

    val userStudySets: StateFlow<List<StudySet>> =
        if (isGuest) _guestStudySets.asStateFlow() else _cloudStudySets.asStateFlow()

    val userDecks: StateFlow<List<FlashcardDeck>> =
        if (isGuest) _guestDecks.asStateFlow() else _cloudDecks.asStateFlow()

    val examResults: StateFlow<List<ExamResult>> =
        if (isGuest) _guestResults.asStateFlow() else _cloudResults.asStateFlow()

    val chatMessages: StateFlow<List<ChatMessage>> =
        if (isGuest) _guestMessages.asStateFlow() else _cloudMessages.asStateFlow()

    val allStudySets: StateFlow<List<StudySet>> = combine(
        userStudySets,
        _syncedBuiltInSets
    ) { userSets, gradeSets -> userSets + gradeSets }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CuratedStudyData.studySetsForGrade(12)
        )

    val allDecks: StateFlow<List<FlashcardDeck>> = combine(
        userDecks,
        _syncedBuiltInDecks
    ) { userD, gradeD -> userD + gradeD }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CuratedStudyData.decksForGrade(12)
        )

    @OptIn(FlowPreview::class)
    val searchResults: StateFlow<SearchResults> = combine(
        _searchQuery.debounce(150L),
        allStudySets,
        allDecks,
        _syncedExternalResources
    ) { rawQuery, allSets, allD, extRes ->
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return@combine SearchResults()

        val matchedSubjects = CuratedStudyData.subjects.filter {
            it.name.lowercase().contains(q) || it.shortDesc.lowercase().contains(q)
        }
        val matchedSets = allSets.filter {
            it.title.lowercase().contains(q) ||
                it.subject.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.sourceLabel.lowercase().contains(q)
        }
        val matchedQuestions = buildList {
            for (set in allSets) {
                for (question in set.questions) {
                    if (question.prompt.lowercase().contains(q) ||
                        question.lessonTag.lowercase().contains(q) ||
                        question.explanation.lowercase().contains(q)
                    ) {
                        add(set to question)
                    }
                }
            }
        }.take(20)
        val matchedDecks = allD.filter { deck ->
            deck.title.lowercase().contains(q) ||
                deck.subject.lowercase().contains(q) ||
                deck.cards.any {
                    it.front.lowercase().contains(q) || it.back.lowercase().contains(q)
                }
        }
        val matchedExternal = extRes.filter {
            it.title.lowercase().contains(q) ||
                it.provider.lowercase().contains(q) ||
                it.subject.lowercase().contains(q) ||
                it.description.lowercase().contains(q)
        }

        SearchResults(
            subjects = matchedSubjects,
            studySets = matchedSets,
            questions = matchedQuestions,
            decks = matchedDecks,
            externalResources = matchedExternal
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SearchResults()
        )

    fun setInitialGradeIfPresent(grade: Int?) {
        if (grade != null && grade in 6..12) {
            _selectedGrade.value = grade
            _syncedBuiltInSets.value = CuratedStudyData.studySetsForGrade(grade)
            _syncedBuiltInDecks.value = CuratedStudyData.decksForGrade(grade)
            _syncedExternalResources.value = CuratedStudyData.externalResourcesForGrade(grade)
        }
    }

    fun selectGradeAndSync(grade: Int, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isSyncingGrade.value = true
            // Brief smooth transition while syncing curated grade banks across all 7 subjects
            delay(450L)
            _selectedGrade.value = grade
            _syncedBuiltInSets.value = CuratedStudyData.studySetsForGrade(grade)
            _syncedBuiltInDecks.value = CuratedStudyData.decksForGrade(grade)
            _syncedExternalResources.value = CuratedStudyData.externalResourcesForGrade(grade)
            _isSyncingGrade.value = false
            _statusMessage.value = "Đã đồng bộ ngân hàng đề Lớp $grade cho cả 7 môn học!"
            onComplete()
        }
    }

    init {
        if (!isGuest && currentUserId != null && studyRepository != null) {
            observeCloudData(currentUserId, studyRepository)
        }
    }

    private fun observeCloudData(uid: String, repo: StudyRepository) {
        viewModelScope.launch {
            repo.observeStudySets(uid)
                .catch { error -> handleStreamError("studySets", error) }
                .collect { _cloudStudySets.value = it }
        }
        viewModelScope.launch {
            repo.observeFlashcardDecks(uid)
                .catch { error -> handleStreamError("flashcards", error) }
                .collect { _cloudDecks.value = it }
        }
        viewModelScope.launch {
            repo.observeExamResults(uid)
                .catch { error -> handleStreamError("examResults", error) }
                .collect { _cloudResults.value = it }
        }
        viewModelScope.launch {
            repo.observeChatMessages(uid)
                .catch { error -> handleStreamError("chatMessages", error) }
                .collect { _cloudMessages.value = it }
        }
    }

    private fun handleStreamError(streamName: String, error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w(TAG, "Stream error on $streamName", fsError ?: error)
        _statusMessage.value = "Không thể đồng bộ dữ liệu ($streamName). Kiểm tra kết nối mạng."
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- SETTINGS, STATS & STARRED BOOKMARKS ---

    fun setTapSoundStyle(style: TapSoundStyle) {
        if (prefsAndStats != null) prefsAndStats.setTapSoundStyle(style)
        else _fallbackTapSoundStyle.value = style
    }

    fun setHapticEnabled(enabled: Boolean) {
        if (prefsAndStats != null) prefsAndStats.setHapticEnabled(enabled)
        else _fallbackHapticEnabled.value = enabled
    }

    fun setDefaultShuffle(enabled: Boolean) {
        if (prefsAndStats != null) prefsAndStats.setDefaultShuffle(enabled)
        else _fallbackDefaultShuffle.value = enabled
    }

    fun setDefaultDurationMinutes(minutes: Int) {
        if (prefsAndStats != null) prefsAndStats.setDefaultDurationMinutes(minutes)
        else _fallbackDefaultDuration.value = minutes.coerceIn(5, 90)
    }

    fun setCalculatorMode(mode: CalculatorMode) {
        if (prefsAndStats != null) prefsAndStats.setCalculatorMode(mode)
        else _fallbackCalculatorMode.value = mode
    }

    fun setStreakReminderEnabled(enabled: Boolean) {
        if (prefsAndStats != null) prefsAndStats.setStreakReminderEnabled(enabled)
        else _fallbackStreakReminderEnabled.value = enabled
        _statusMessage.value = if (enabled) {
            "Đã bật nhắc nhở chuỗi ngày học lúc 7:00 sáng mỗi ngày!"
        } else {
            "Đã tắt thông báo nhắc học 7:00 sáng."
        }
    }

    fun setSelectedAiModel(modelId: String) {
        if (prefsAndStats != null) prefsAndStats.setSelectedAiModel(modelId)
        else _fallbackAiModelId.value = AiModelOption.fromId(modelId).id
    }

    fun setCustomWebBankUrl(url: String) {
        val cleaned = url.trim()
        if (prefsAndStats != null) prefsAndStats.setCustomWebBankUrl(cleaned)
        else _fallbackCustomWebBankUrl.value = cleaned
        _statusMessage.value = if (cleaned.isBlank()) {
            "Đã xoá đường link web tổng hợp tuỳ chỉnh."
        } else {
            "Đã lưu đường link web tổng hợp (không lưu dữ liệu về máy)."
        }
    }

    fun toggleStar(question: QuizQuestion): Boolean {
        val nowStarred = if (prefsAndStats != null) {
            prefsAndStats.toggleStar(question)
        } else {
            val key = question.prompt.trim().lowercase()
            val cur = _fallbackStarredQuestions.value
            val exists = cur.any { it.prompt.trim().lowercase() == key }
            _fallbackStarredQuestions.value = if (exists) {
                cur.filterNot { it.prompt.trim().lowercase() == key }
            } else {
                listOf(question) + cur
            }
            !exists
        }
        _statusMessage.value = if (nowStarred) {
            "Đã gắn sao câu hỏi để ôn lại ★"
        } else {
            "Đã bỏ dấu sao câu hỏi."
        }
        return nowStarred
    }

    fun resetStats() {
        if (prefsAndStats != null) prefsAndStats.resetStats()
        else {
            _fallbackTotalAnswered.value = 0
            _fallbackTotalWrong.value = 0
        }
        _statusMessage.value = "Đã đặt lại thống kê số câu đã làm & câu sai."
    }

    fun startStarredReviewQuiz() {
        val starred = starredQuestions.value
        if (starred.isEmpty()) {
            _statusMessage.value = "Bạn chưa gắn sao câu hỏi nào để ôn lại."
            return
        }
        startQuiz(
            QuizConfig(
                setTitle = "Ôn tập câu gắn sao (${starred.size} câu)",
                subject = "Tổng hợp",
                mode = ExamMode.PRACTICE,
                durationMinutes = defaultDurationMinutes.value,
                shuffleQuestions = true,
                shuffleOptions = true,
                typeFilter = null,
                questions = starred
            )
        )
    }

    fun startWrongReviewQuiz() {
        val wrong = wrongQuestions.value
        if (wrong.isEmpty()) {
            _statusMessage.value = "Chưa có câu làm sai nào cần ôn lại!"
            return
        }
        startQuiz(
            QuizConfig(
                setTitle = "Luyện lại câu vừa làm sai (${wrong.size} câu)",
                subject = "Tổng hợp",
                mode = ExamMode.PRACTICE,
                durationMinutes = defaultDurationMinutes.value,
                shuffleQuestions = true,
                shuffleOptions = true,
                typeFilter = null,
                questions = wrong
            )
        )
    }

    fun clearWrongQuestions() {
        if (prefsAndStats != null) prefsAndStats.clearWrongQuestions()
        else _fallbackWrongQuestions.value = emptyList()
        _statusMessage.value = "Đã xoá danh sách câu vừa làm sai."
    }

    // --- QUIZ & SHUFFLE ENGINE ---

    fun startQuiz(config: QuizConfig) {
        timerJob?.cancel()
        val filtered = if (config.typeFilter != null) {
            config.questions.filter { it.resolvedType() == config.typeFilter }
                .ifEmpty { config.questions }
        } else {
            config.questions
        }

        val ordered = if (config.shuffleQuestions) filtered.shuffled() else filtered
        val prepared = ordered.map { q ->
            if (config.shuffleOptions && q.resolvedType() == QuestionType.MCQ && q.options.size > 1) {
                q.copy(options = q.options.shuffled())
            } else {
                q
            }
        }

        val initialRemaining = config.durationMinutes.coerceAtLeast(1) * 60
        _quizElapsedSeconds.value = 0
        _quizRemainingSeconds.value = initialRemaining

        _activeQuiz.value = ActiveQuizSession(
            config = config,
            preparedQuestions = prepared,
            answers = emptyMap(),
            currentIndex = 0,
            elapsedSeconds = 0,
            remainingSeconds = initialRemaining,
            submitted = false
        )

        startQuizTimer()
    }

    /**
     * Fetches a remote JSON question bank URL directly into RAM (0 KB saved on device storage)
     * and starts an interactive quiz session from it.
     */
    fun startQuizFromWebLink(
        url: String,
        title: String = "Đề từ Web tổng hợp",
        subject: String = "Tổng hợp",
        mode: ExamMode = ExamMode.PRACTICE,
        typeFilter: QuestionType? = null,
        durationMinutes: Int = defaultDurationMinutes.value,
        shuffleQuestions: Boolean = defaultShuffle.value,
        shuffleOptions: Boolean = defaultShuffle.value
    ) {
        timerJob?.cancel()
        onlineFetchJob?.cancel()
        activeOnlineLessonMeta = null

        val initialRemaining = durationMinutes.coerceAtLeast(1) * 60
        _quizElapsedSeconds.value = 0
        _quizRemainingSeconds.value = initialRemaining

        val config = QuizConfig(
            setTitle = title,
            subject = subject,
            mode = mode,
            durationMinutes = durationMinutes,
            shuffleQuestions = shuffleQuestions,
            shuffleOptions = shuffleOptions,
            typeFilter = typeFilter,
            questions = emptyList()
        )

        _activeQuiz.value = ActiveQuizSession(
            config = config,
            preparedQuestions = emptyList(),
            answers = emptyMap(),
            currentIndex = 0,
            elapsedSeconds = 0,
            remainingSeconds = initialRemaining,
            submitted = false,
            isOnlineLessonMode = false,
            targetQuestionCount = 0,
            isLoadingMore = true,
            loadError = null
        )

        onlineFetchJob = viewModelScope.launch {
            try {
                val loaded = WebQuestionBankRepository.fetchQuestionsFromJsonUrl(
                    rawUrl = url,
                    defaultTag = title
                )
                if (loaded.isEmpty()) {
                    _activeQuiz.update { current ->
                        current?.copy(
                            isLoadingMore = false,
                            loadError = "Đường link web chưa có câu hỏi hợp lệ nào."
                        )
                    }
                    return@launch
                }
                val filtered = if (typeFilter != null) {
                    loaded.filter { it.resolvedType() == typeFilter }.ifEmpty { loaded }
                } else {
                    loaded
                }
                val ordered = if (shuffleQuestions) filtered.shuffled() else filtered
                val prepared = ordered.map { q ->
                    if (shuffleOptions && q.resolvedType() == QuestionType.MCQ && q.options.size > 1) {
                        q.copy(options = q.options.shuffled())
                    } else q
                }
                _activeQuiz.update { current ->
                    current?.copy(
                        config = current.config.copy(questions = prepared),
                        preparedQuestions = prepared,
                        isLoadingMore = false,
                        loadError = null
                    )
                }
                startQuizTimer()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message?.takeIf { it.isNotBlank() } ?: classifyOnlineError(e)
                _activeQuiz.update { current ->
                    current?.copy(
                        isLoadingMore = false,
                        loadError = msg
                    )
                }
            }
        }
    }

    fun onConnectivityChanged(isOnline: Boolean) {
        lastReportedOnline = isOnline
        if (!isOnline) {
            _onlineLessonPools.value = emptyMap()
            val current = _activeQuiz.value
            if (current != null &&
                current.isOnlineLessonMode &&
                !current.submitted &&
                current.preparedQuestions.isEmpty() &&
                current.isLoadingMore
            ) {
                onlineFetchJob?.cancel()
                _activeQuiz.value = current.copy(
                    isLoadingMore = false,
                    loadError = "Đang không có kết nối mạng. Không thể tải câu hỏi khi đang ngoại tuyến."
                )
            }
        }
    }

    fun startLessonQuizOnline(
        subjectName: String,
        grade: Int,
        lesson: SubjectLesson,
        typeFilter: QuestionType?,
        mode: ExamMode,
        durationMinutes: Int,
        shuffleQuestions: Boolean,
        shuffleOptions: Boolean,
        isOnline: Boolean,
        sourceMode: com.example.model.LessonQuestionSourceMode = com.example.model.LessonQuestionSourceMode.FULL_200
    ) {
        timerJob?.cancel()
        onlineFetchJob?.cancel()
        lastReportedOnline = isOnline
        // Never keep or reuse any previously fetched online questions across sessions.
        _onlineLessonPools.value = emptyMap()

        val isEnglish = subjectName.equals("Tiếng Anh", ignoreCase = true)
        val displayTitle = if (isEnglish) lesson.title else "Bài ${lesson.number}: ${lesson.title}"
        val poolKey = OfflineLessonsRepository.lessonPackId(subjectName, grade, lesson.number)
        val typeLabel = typeFilter?.label ?: "Tất cả dạng"
        val sourceTag = if (sourceMode == com.example.model.LessonQuestionSourceMode.EXAM_BANK_100) " • Sở GD&ĐT" else ""

        val config = QuizConfig(
            setTitle = "$displayTitle ($typeLabel$sourceTag)",
            subject = subjectName,
            mode = mode,
            durationMinutes = durationMinutes,
            shuffleQuestions = shuffleQuestions,
            shuffleOptions = shuffleOptions,
            typeFilter = typeFilter,
            questions = emptyList()
        )

        // Only use local storage if the user explicitly downloaded this lesson to Kho Offline.
        val offlinePackQuestions = offlinePacks.value.firstOrNull { it.id == poolKey }?.questions.orEmpty()
        if (!isOnline && offlinePackQuestions.isNotEmpty()) {
            val matchingOffline = if (typeFilter != null) {
                offlinePackQuestions.filter { it.resolvedType() == typeFilter }.ifEmpty { offlinePackQuestions }
            } else {
                offlinePackQuestions
            }
            val orderedOffline = if (shuffleQuestions) matchingOffline.shuffled() else matchingOffline
            val preparedOffline = orderedOffline.map { q ->
                if (shuffleOptions && q.resolvedType() == QuestionType.MCQ && q.options.size > 1) {
                    q.copy(options = q.options.shuffled())
                } else q
            }
            activeOnlineLessonMeta = null
            val initialRemaining = durationMinutes.coerceAtLeast(1) * 60
            _quizElapsedSeconds.value = 0
            _quizRemainingSeconds.value = initialRemaining
            _activeQuiz.value = ActiveQuizSession(
                config = config.copy(questions = preparedOffline),
                preparedQuestions = preparedOffline,
                answers = emptyMap(),
                currentIndex = 0,
                elapsedSeconds = 0,
                remainingSeconds = initialRemaining,
                submitted = false,
                isOnlineLessonMode = false,
                targetQuestionCount = preparedOffline.size,
                isLoadingMore = false,
                loadError = null,
                lessonContextKey = poolKey
            )
            startQuizTimer()
            return
        }

        val examBankOnly = sourceMode == com.example.model.LessonQuestionSourceMode.EXAM_BANK_100
        val resolvedTarget = sourceMode.targetCount

        val meta = OnlineLessonMeta(
            key = poolKey,
            subjectName = subjectName,
            grade = grade,
            lesson = lesson,
            typeFilter = typeFilter,
            shuffleOptions = shuffleOptions,
            targetCount = resolvedTarget,
            examBankOnly = examBankOnly
        )
        activeOnlineLessonMeta = meta

        val initialRemaining = durationMinutes.coerceAtLeast(1) * 60
        _quizElapsedSeconds.value = 0
        _quizRemainingSeconds.value = initialRemaining

        _activeQuiz.value = ActiveQuizSession(
            config = config,
            preparedQuestions = emptyList(),
            answers = emptyMap(),
            currentIndex = 0,
            elapsedSeconds = 0,
            remainingSeconds = initialRemaining,
            submitted = false,
            isOnlineLessonMode = true,
            targetQuestionCount = resolvedTarget,
            isLoadingMore = true,
            loadError = null,
            lessonContextKey = poolKey,
            examBankOnly = examBankOnly
        )

        fetchOnlineBatchIntoActiveQuiz(
            batchSize = INITIAL_ONLINE_BATCH_SIZE,
            isFirstBatch = true,
            reportedOnline = isOnline
        )
    }

    private fun startQuizTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeQuiz.value ?: break
                if (current.submitted) break
                if (current.preparedQuestions.isEmpty()) continue
                val nextElapsed = _quizElapsedSeconds.value + 1
                _quizElapsedSeconds.value = nextElapsed
                if (current.config.mode == ExamMode.MOCK_EXAM) {
                    val nextRemaining = (_quizRemainingSeconds.value - 1).coerceAtLeast(0)
                    _quizRemainingSeconds.value = nextRemaining
                    if (nextRemaining == 0) {
                        submitQuiz()
                        break
                    }
                }
            }
        }
    }

    fun loadMoreOnlineQuestionsForActiveQuiz(batchSize: Int = NEXT_ONLINE_BATCH_SIZE) {
        val current = _activeQuiz.value ?: return
        if (!current.isOnlineLessonMode || current.submitted || current.isLoadingMore) return
        if (current.preparedQuestions.size >= current.targetQuestionCount) return
        fetchOnlineBatchIntoActiveQuiz(
            batchSize = batchSize,
            isFirstBatch = current.preparedQuestions.isEmpty(),
            reportedOnline = lastReportedOnline
        )
    }

    fun retryOnlineQuizFirstBatch(isOnline: Boolean = lastReportedOnline) {
        val current = _activeQuiz.value ?: return
        if (current.lessonContextKey == null || activeOnlineLessonMeta == null) return
        lastReportedOnline = isOnline
        _onlineLessonPools.value = emptyMap()
        val resetRemaining = current.config.durationMinutes.coerceAtLeast(1) * 60
        _quizElapsedSeconds.value = 0
        _quizRemainingSeconds.value = resetRemaining
        _activeQuiz.update {
            it?.copy(
                preparedQuestions = emptyList(),
                answers = emptyMap(),
                currentIndex = 0,
                elapsedSeconds = 0,
                remainingSeconds = resetRemaining,
                submitted = false,
                isLoadingMore = true,
                loadError = null
            )
        }
        fetchOnlineBatchIntoActiveQuiz(
            batchSize = INITIAL_ONLINE_BATCH_SIZE,
            isFirstBatch = true,
            reportedOnline = isOnline
        )
    }

    private fun fetchOnlineBatchIntoActiveQuiz(
        batchSize: Int,
        isFirstBatch: Boolean,
        reportedOnline: Boolean = lastReportedOnline
    ) {
        val meta = activeOnlineLessonMeta ?: return
        val session = _activeQuiz.value ?: return
        if (session.lessonContextKey != meta.key) return

        val remainingNeeded = (meta.targetCount - session.preparedQuestions.size).coerceAtLeast(0)
        if (remainingNeeded == 0) return
        val requestCount = batchSize.coerceAtMost(remainingNeeded).coerceIn(1, 20)

        onlineFetchJob?.cancel()
        _activeQuiz.update { it?.copy(isLoadingMore = true, loadError = null) }

        onlineFetchJob = viewModelScope.launch {
            try {
                // Fast offline check: when ConnectivityManager reports offline, verify via <5ms socket check;
                // if truly offline, fail immediately with 0 questions and never load cached data.
                if (!reportedOnline && !NetworkMonitor.hasLiveInternet()) {
                    _onlineLessonPools.value = emptyMap()
                    _activeQuiz.update { current ->
                        if (current == null || current.lessonContextKey != meta.key) return@update current
                        current.copy(
                            isLoadingMore = false,
                            loadError = if (current.preparedQuestions.isEmpty()) {
                                "Đang không có kết nối mạng. Không thể tải câu hỏi khi đang ngoại tuyến — hãy bật Wi-Fi/4G để làm bài."
                            } else null
                        )
                    }
                    return@launch
                }

                val existingPool = _onlineLessonPools.value[meta.key].orEmpty()
                val existingPromptKeys = existingPool.map { it.prompt.trim().lowercase() }.toSet()

                val generated = aiRepository.generateLessonBankBatch(
                    subjectName = meta.subjectName,
                    grade = meta.grade,
                    lesson = meta.lesson,
                    targetType = meta.typeFilter,
                    count = requestCount,
                    existingPrompts = existingPromptKeys,
                    batchOffset = existingPool.size,
                    examBankOnly = meta.examBankOnly
                )

                val deduplicated = buildList {
                    val seen = existingPromptKeys.toMutableSet()
                    for (q in generated) {
                        val key = q.prompt.trim().lowercase()
                        if (key.isNotBlank() && seen.add(key)) {
                            add(
                                if (meta.shuffleOptions && q.resolvedType() == QuestionType.MCQ && q.options.size > 1) {
                                    q.copy(options = q.options.shuffled())
                                } else q
                            )
                        }
                    }
                }

                if (deduplicated.isNotEmpty()) {
                    // Track only within this active quiz session for deduplication; cleared on exit.
                    _onlineLessonPools.update { map ->
                        val updated = map[meta.key].orEmpty() + deduplicated
                        map + (meta.key to updated)
                    }
                    _activeQuiz.update { current ->
                        if (current == null || current.lessonContextKey != meta.key) return@update current
                        val curKeys = current.preparedQuestions.map { it.prompt.trim().lowercase() }.toSet()
                        val freshForQuiz = deduplicated.filter { !curKeys.contains(it.prompt.trim().lowercase()) }
                        current.copy(
                            preparedQuestions = current.preparedQuestions + freshForQuiz,
                            isLoadingMore = false,
                            loadError = null
                        )
                    }
                    if (isFirstBatch) {
                        startQuizTimer()
                        val latestSize = _activeQuiz.value?.preparedQuestions?.size ?: 0
                        if (latestSize in 1 until meta.targetCount && meta.targetCount > INITIAL_ONLINE_BATCH_SIZE) {
                            fetchOnlineBatchIntoActiveQuiz(
                                batchSize = NEXT_ONLINE_BATCH_SIZE,
                                isFirstBatch = false,
                                reportedOnline = lastReportedOnline
                            )
                        }
                    }
                } else {
                    _activeQuiz.update { current ->
                        if (current == null || current.lessonContextKey != meta.key) return@update current
                        current.copy(
                            isLoadingMore = false,
                            loadError = if (current.preparedQuestions.isEmpty()) {
                                "Chưa nhận được câu hỏi từ hệ thống. Hãy bấm thử lại nhé."
                            } else null
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Online lesson batch fetch failed for ${meta.key}: ${e.javaClass.simpleName}: ${e.message}", e)
                val friendlyMessage = classifyOnlineError(e)
                _activeQuiz.update { current ->
                    if (current == null || current.lessonContextKey != meta.key) return@update current
                    current.copy(
                        isLoadingMore = false,
                        loadError = if (current.preparedQuestions.isEmpty()) friendlyMessage else null
                    )
                }
            }
        }
    }

    private fun classifyOnlineError(e: Exception): String {
        val chain = generateSequence<Throwable>(e) { it.cause }.take(8).toList()
        val combined = chain.joinToString(" | ") {
            "${it.javaClass.simpleName}: ${it.message.orEmpty()}"
        }.lowercase()

        val hasTimeout = chain.any {
            it is TimeoutCancellationException || it is java.net.SocketTimeoutException
        } || combined.contains("timeout") ||
            combined.contains("timed out") ||
            combined.contains("deadline exceeded")

        val hasAppCheckOrAuth = combined.contains("app check") ||
            combined.contains("attestation") ||
            combined.contains("403") ||
            combined.contains("permission_denied") ||
            combined.contains("unauthenticated")

        val hasQuotaOrBusy = combined.contains("quota") ||
            combined.contains("resource_exhausted") ||
            combined.contains("429") ||
            combined.contains("503") ||
            combined.contains("unavailable") ||
            combined.contains("overloaded")

        val hasDnsOrNoNetwork = chain.any {
            it is UnknownHostException || it is java.net.NoRouteToHostException
        } || combined.contains("unable to resolve host") ||
            combined.contains("network is unreachable") ||
            combined.contains("enetunreach") ||
            combined.contains("eai_nodata")

        val rootCause = chain.lastOrNull() ?: e
        val detailTag = rootCause.javaClass.simpleName

        return when {
            hasDnsOrNoNetwork ->
                "Đang không có kết nối mạng ($detailTag). Hãy bật Wi-Fi/4G rồi bấm Thử lại nhé."
            hasTimeout ->
                "Máy chủ AI phản hồi chậm (hết thời gian chờ). Bấm Thử lại để nạp lại nhé."
            chain.any { it is JSONException } ->
                "Dữ liệu câu hỏi trả về chưa trọn vẹn. Bấm Thử lại để tạo lại nhé."
            hasAppCheckOrAuth ->
                "Lỗi xác thực quyền truy cập AI ($detailTag). Hãy thử mở lại ứng dụng nhé."
            hasQuotaOrBusy ->
                "Máy chủ AI đang quá tải hoặc tạm giới hạn lượt gọi. Bấm Thử lại sau ít giây nhé."
            chain.any { it is IOException } || combined.contains("failed to connect") || combined.contains("reset") ->
                "Kết nối tới máy chủ AI bị gián đoạn ($detailTag). Kiểm tra Wi-Fi/4G rồi bấm Thử lại nhé."
            else ->
                "Không thể tải câu hỏi Online lúc này (${e.message?.take(90) ?: detailTag}). Bấm Thử lại nhé."
        }
    }

    fun selectAnswer(index: Int, answer: String) {
        _activeQuiz.update { session ->
            session?.copy(answers = session.answers + (index to answer))
        }
    }

    fun goToQuestion(index: Int) {
        var shouldPrefetch = false
        _activeQuiz.update { session ->
            if (session == null) null
            else {
                val safeIdx = index.coerceIn(0, (session.preparedQuestions.size - 1).coerceAtLeast(0))
                shouldPrefetch = session.isOnlineLessonMode &&
                    !session.submitted &&
                    !session.isLoadingMore &&
                    session.preparedQuestions.size < session.targetQuestionCount &&
                    safeIdx >= (session.preparedQuestions.size - 4).coerceAtLeast(0)
                session.copy(currentIndex = safeIdx)
            }
        }
        if (shouldPrefetch) {
            loadMoreOnlineQuestionsForActiveQuiz()
        }
    }

    fun submitQuiz() {
        val current = _activeQuiz.value ?: return
        if (current.submitted) return
        timerJob?.cancel()
        val finalElapsed = _quizElapsedSeconds.value
        val finalRemaining = _quizRemainingSeconds.value
        val updated = current.copy(
            submitted = true,
            elapsedSeconds = finalElapsed,
            remainingSeconds = finalRemaining
        )
        _activeQuiz.value = updated

        val total = updated.preparedQuestions.size.coerceAtLeast(1)
        val wrongList = mutableListOf<QuizQuestion>()
        val correctList = mutableListOf<QuizQuestion>()
        updated.preparedQuestions.forEachIndexed { i, question ->
            if (isAnswerCorrect(question, updated.answers[i])) {
                correctList.add(question)
            } else {
                wrongList.add(question)
            }
        }
        val correct = correctList.size
        val scorePct = ((correct.toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 100)

        prefsAndStats?.recordQuizAttempt(
            answeredCount = total,
            wrongCount = wrongList.size
        )
        val isWrongReview = updated.config.setTitle.startsWith("Luyện lại câu vừa làm sai")
        prefsAndStats?.recordWrongQuestions(
            newlyWrong = wrongList,
            newlyGraduated = if (isWrongReview) correctList else emptyList()
        )

        saveExamResultInternal(
            setTitle = updated.config.setTitle,
            subject = updated.config.subject,
            mode = updated.config.mode.name,
            score = scorePct,
            correctCount = correct,
            totalCount = total,
            durationSeconds = updated.elapsedSeconds
        )
    }

    fun isAnswerCorrect(question: QuizQuestion, userAnswer: String?): Boolean {
        if (userAnswer.isNullOrBlank()) return false
        return userAnswer.trim().equals(question.correctAnswer.trim(), ignoreCase = true)
    }

    fun clearActiveQuiz() {
        timerJob?.cancel()
        onlineFetchJob?.cancel()
        activeOnlineLessonMeta = null
        _onlineLessonPools.value = emptyMap()
        _activeQuiz.value = null
    }

    private fun saveExamResultInternal(
        setTitle: String,
        subject: String,
        mode: String,
        score: Int,
        correctCount: Int,
        totalCount: Int,
        durationSeconds: Int
    ) {
        if (isGuest) {
            _guestResults.update { list ->
                listOf(
                    ExamResult(
                        id = "guest_res_${UUID.randomUUID()}",
                        userId = "guest",
                        setTitle = setTitle,
                        subject = subject,
                        mode = mode,
                        score = score.toLong(),
                        correctCount = correctCount.toLong(),
                        totalCount = totalCount.toLong(),
                        durationSeconds = durationSeconds.toLong()
                    )
                ) + list
            }
            return
        }
        val uid = currentUserId ?: return
        val repo = studyRepository ?: return
        viewModelScope.launch {
            repo.saveExamResult(
                userId = uid,
                setTitle = setTitle,
                subject = subject,
                mode = mode,
                score = score,
                correctCount = correctCount,
                totalCount = totalCount,
                durationSeconds = durationSeconds
            ).onFailure {
                _statusMessage.value = "Chưa lưu được kết quả thi lên đám mây."
            }
        }
    }

    // --- STUDY SETS CRUD ---

    fun saveStudySet(
        title: String,
        subject: String,
        description: String,
        sourceLabel: String,
        questions: List<QuizQuestion>,
        onDone: (StudySet?) -> Unit = {}
    ) {
        if (questions.isEmpty()) {
            _statusMessage.value = "Bộ đề cần ít nhất 1 câu hỏi."
            onDone(null)
            return
        }
        if (isGuest) {
            val created = StudySet(
                id = "guest_set_${UUID.randomUUID()}",
                userId = "guest",
                title = title.trim().ifBlank { "Bộ đề tạm (Khách)" },
                subject = subject.trim().ifBlank { "Tổng hợp" },
                description = description.trim(),
                sourceLabel = sourceLabel,
                questionCount = questions.size.toLong(),
                questions = questions
            )
            _guestStudySets.update { listOf(created) + it }
            _statusMessage.value = "Đã tạo bộ đề trong phiên khách (không lưu khi thoát)."
            onDone(created)
            return
        }
        val uid = currentUserId ?: return
        val repo = studyRepository ?: return
        viewModelScope.launch {
            repo.saveStudySet(uid, title, subject, description, sourceLabel, questions)
                .onSuccess { newId ->
                    _statusMessage.value = "Đã lưu bộ đề lên tài khoản Google!"
                    onDone(
                        StudySet(
                            id = newId,
                            userId = uid,
                            title = title,
                            subject = subject,
                            description = description,
                            sourceLabel = sourceLabel,
                            questionCount = questions.size.toLong(),
                            questions = questions
                        )
                    )
                }
                .onFailure {
                    _statusMessage.value = "Lưu bộ đề thất bại: ${it.localizedMessage ?: "Lỗi kết nối"}"
                    onDone(null)
                }
        }
    }

    fun deleteStudySet(setId: String) {
        if (setId.startsWith("builtin_")) return
        if (isGuest) {
            _guestStudySets.update { list -> list.filterNot { it.id == setId } }
            return
        }
        val uid = currentUserId ?: return
        val repo = studyRepository ?: return
        viewModelScope.launch {
            repo.deleteStudySet(uid, setId)
                .onSuccess { _statusMessage.value = "Đã xóa bộ đề." }
                .onFailure { _statusMessage.value = "Không thể xóa bộ đề." }
        }
    }

    // --- FLASHCARDS CRUD ---

    fun createFlashcardDeck(
        title: String,
        subject: String,
        description: String,
        cards: List<FlashcardItem>
    ) {
        if (cards.isEmpty()) {
            _statusMessage.value = "Hãy thêm ít nhất 1 thẻ nhớ."
            return
        }
        if (isGuest) {
            val deck = FlashcardDeck(
                id = "guest_deck_${UUID.randomUUID()}",
                userId = "guest",
                title = title.trim().ifBlank { "Bộ thẻ mới" },
                subject = subject.trim().ifBlank { "Tổng hợp" },
                description = description.trim(),
                cards = cards
            )
            _guestDecks.update { listOf(deck) + it }
            _statusMessage.value = "Đã tạo bộ Flashcard trong phiên khách."
            return
        }
        val uid = currentUserId ?: return
        val repo = studyRepository ?: return
        viewModelScope.launch {
            repo.saveFlashcardDeck(uid, title, subject, description, cards)
                .onSuccess { _statusMessage.value = "Đã lưu bộ Flashcard lên Google!" }
                .onFailure { _statusMessage.value = "Không thể lưu bộ thẻ nhớ." }
        }
    }

    fun toggleCardMastered(deck: FlashcardDeck, cardIndex: Int, mastered: Boolean) {
        val updatedCards = deck.cards.mapIndexed { idx, item ->
            if (idx == cardIndex) item.copy(mastered = mastered) else item
        }
        if (deck.id.startsWith("deck_")) {
            // Built-in deck: clone into session/account when user marks progress
            return
        }
        if (isGuest) {
            _guestDecks.update { list ->
                list.map { if (it.id == deck.id) it.copy(cards = updatedCards) else it }
            }
            return
        }
        val uid = currentUserId ?: return
        val repo = studyRepository ?: return
        viewModelScope.launch {
            repo.updateDeckCards(uid, deck.id, updatedCards)
        }
    }

    fun deleteFlashcardDeck(deckId: String) {
        if (deckId.startsWith("deck_")) return
        if (isGuest) {
            _guestDecks.update { list -> list.filterNot { it.id == deckId } }
            return
        }
        val uid = currentUserId ?: return
        val repo = studyRepository ?: return
        viewModelScope.launch {
            repo.deleteFlashcardDeck(uid, deckId)
                .onSuccess { _statusMessage.value = "Đã xóa bộ thẻ nhớ." }
        }
    }

    // --- AI TUTOR (TEXT + VOICE + IMAGE) ---

    fun sendTutorMessage(text: String, image: Bitmap?) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() && image == null) return
        if (_isAiReplying.value) return

        _aiError.value = null
        _isAiReplying.value = true
        _streamingAiText.value = ""

        val userDisplayText = cleanText.ifEmpty { "Giải giúp mình bài tập trong ảnh này." }
        val currentHistory = chatMessages.value

        if (isGuest) {
            _guestMessages.update {
                it + ChatMessage(
                    id = "guest_msg_${UUID.randomUUID()}",
                    userId = "guest",
                    role = "user",
                    text = userDisplayText,
                    hasImage = image != null
                )
            }
        } else if (currentUserId != null && studyRepository != null) {
            viewModelScope.launch {
                studyRepository.saveChatMessage(currentUserId, "user", userDisplayText, image != null)
            }
        }

        viewModelScope.launch {
            try {
                val finalReply = aiRepository.streamTutorReply(
                    history = currentHistory,
                    promptText = userDisplayText,
                    attachedImage = image,
                    modelOption = AiModelOption.fromId(selectedAiModelId.value),
                    onChunk = { accumulated ->
                        _streamingAiText.value = accumulated
                    }
                )
                if (finalReply.isNotBlank()) {
                    if (isGuest) {
                        _guestMessages.update {
                            it + ChatMessage(
                                id = "guest_msg_${UUID.randomUUID()}",
                                userId = "guest",
                                role = "model",
                                text = finalReply,
                                hasImage = false
                            )
                        }
                    } else if (currentUserId != null && studyRepository != null) {
                        studyRepository.saveChatMessage(currentUserId, "model", finalReply, false)
                    }
                } else {
                    _aiError.value = "Gia sư AI chưa trả về câu trả lời. Vui lòng thử lại."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Tutor timed out", e)
                _aiError.value = "Kết nối quá thời gian. Vui lòng thử lại nhé."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Tutor failed", e)
                val raw = e.localizedMessage.orEmpty().lowercase()
                _aiError.value = when {
                    "firebaseapp" in raw || "not initialized" in raw ->
                        "Bản APK này chưa có tệp cấu hình Firebase (google-services.json) để gọi AI."
                    "timeout" in raw || "timed out" in raw || "quá " in raw ->
                        "Máy chủ AI đang phản hồi chậm. Bạn hãy gửi lại hoặc kiểm tra mạng nhé."
                    "unexpected" in raw || "500" in raw || "502" in raw || "503" in raw ->
                        "Máy chủ AI đang bận nhẹ, bạn nhấn gửi lại hoặc chuyển sang Flash Lite nhé!"
                    "quota" in raw || "429" in raw || "exhausted" in raw ->
                        "Đã đạt giới hạn tốc độ AI tạm thời. Chờ vài giây rồi thử lại nhé."
                    "unable to resolve host" in raw || "network" in raw ->
                        "Không có kết nối mạng. Vui lòng kiểm tra Wi-Fi / 4G."
                    else -> e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Không thể kết nối gia sư AI lúc này. Vui lòng thử lại."
                }
            } finally {
                _streamingAiText.value = null
                _isAiReplying.value = false
            }
        }
    }

    fun clearChat() {
        _aiError.value = null
        if (isGuest) {
            _guestMessages.value = emptyList()
            return
        }
        val uid = currentUserId ?: return
        val repo = studyRepository ?: return
        viewModelScope.launch {
            repo.clearChatMessages(uid)
                .onSuccess { _statusMessage.value = "Đã xóa lịch sử trò chuyện." }
        }
    }

    // --- OUTLINE PHOTO SCANNER & AI HYDROGEN CONTROLLER ---

    fun generateFromOutline(
        images: List<Bitmap>,
        outlineText: String,
        preferredSubject: String
    ) {
        if (images.isEmpty() && outlineText.isBlank()) {
            _scanState.value = UiState.Error("Vui lòng chụp ảnh đề cương hoặc dán nội dung ôn tập.")
            return
        }
        _outlineQaHistory.value = emptyList()
        _outlineQaStreaming.value = null
        _outlineQaError.value = null
        _scanState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val result = aiRepository.scanAndAuditOutlineWithHydrogen(
                    outlineImages = images,
                    outlineText = outlineText,
                    preferredSubject = preferredSubject
                )
                if (result.questions.isEmpty()) {
                    _scanState.value = UiState.Error("AI Hydrogen chưa trích xuất được câu hỏi nào từ đề cương. Hãy thử chụp rõ và đủ sáng hơn.")
                } else {
                    _scanState.value = UiState.Success(result)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Outline scan timed out", e)
                _scanState.value = UiState.Error("AI Hydrogen phân tích đề cương quá thời gian. Hãy thử chụp từng phần trang rõ nét hơn.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Outline scan failed", e)
                val raw = e.localizedMessage.orEmpty().lowercase()
                _scanState.value = UiState.Error(
                    when {
                        "firebaseapp" in raw || "not initialized" in raw ->
                            "Bản APK này chưa có cấu hình Firebase để quét đề cương bằng AI."
                        "timeout" in raw || "timed out" in raw ->
                            "AI Hydrogen phân tích đề cương quá thời gian. Hãy thử lại hoặc chụp ít ảnh hơn nhé."
                        else -> e.localizedMessage ?: "Không thể kiểm tra đề cương lúc này."
                    }
                )
            }
        }
    }

    fun askHydrogenAboutOutline(
        images: List<Bitmap>,
        userQuestion: String
    ) {
        val currentSet = (_scanState.value as? UiState.Success)?.data ?: return
        val cleanQuestion = userQuestion.trim()
        if (cleanQuestion.isEmpty() || _isOutlineQaReplying.value) return

        _outlineQaError.value = null
        _isOutlineQaReplying.value = true
        _outlineQaStreaming.value = ""
        val historySnapshot = _outlineQaHistory.value

        viewModelScope.launch {
            try {
                val reply = aiRepository.askHydrogenAboutScannedOutline(
                    outlineSet = currentSet,
                    outlineImages = images,
                    userQuestion = cleanQuestion,
                    history = historySnapshot,
                    onChunk = { accumulated ->
                        _outlineQaStreaming.value = accumulated
                    }
                )
                if (reply.isNotBlank()) {
                    _outlineQaHistory.update { it + (cleanQuestion to reply) }
                } else {
                    _outlineQaError.value = "AI Hydrogen chưa phản hồi được câu hỏi này."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Outline Q&A timed out", e)
                _outlineQaError.value = "Kết nối quá thời gian. Vui lòng hỏi lại nhé."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Outline Q&A failed", e)
                val raw = e.localizedMessage.orEmpty().lowercase()
                _outlineQaError.value = when {
                    "timeout" in raw || "timed out" in raw -> "Kết nối quá thời gian. Vui lòng hỏi lại nhé."
                    else -> e.localizedMessage ?: "Không thể kết nối AI Hydrogen lúc này."
                }
            } finally {
                _outlineQaStreaming.value = null
                _isOutlineQaReplying.value = false
            }
        }
    }

    fun resetScanState() {
        _scanState.value = UiState.Idle
        _outlineQaHistory.value = emptyList()
        _outlineQaStreaming.value = null
        _outlineQaError.value = null
    }

    // --- OFFLINE MODE: DOWNLOAD & MANAGE LESSONS ---

    fun downloadLessonForOffline(
        subjectName: String,
        grade: Int,
        lesson: SubjectLesson,
        isOnline: Boolean,
        questionCount: Int = 8
    ) {
        val repo = offlineRepository ?: run {
            _statusMessage.value = "Bộ nhớ Offline chưa sẵn sàng."
            return
        }
        val packId = OfflineLessonsRepository.lessonPackId(subjectName, grade, lesson.number)
        if (_downloadingOfflineIds.value.contains(packId)) return
        val isEnglish = subjectName.equals("Tiếng Anh", ignoreCase = true)
        val displayTitle = if (isEnglish) lesson.title else "Bài ${lesson.number}: ${lesson.title}"

        _downloadingOfflineIds.update { it + packId }

        viewModelScope.launch {
            try {
                if (!isOnline && !NetworkMonitor.hasLiveInternet()) {
                    _statusMessage.value = "Đang không có kết nối mạng. Hãy bật Wi-Fi/4G để tải bài học Offline."
                    return@launch
                }
                val generated = aiRepository.generateStudySetFromOutline(
                    outlineImage = null,
                    outlineText = buildString {
                        append("Môn: $subjectName lớp $grade (SGK ")
                        append(if (isEnglish) "Global Success" else "Kết nối tri thức với cuộc sống")
                        append(").\nBài học: $displayTitle\nChương/Chủ đề: ${lesson.chapter}.\n")
                        if (lesson.summary.isNotBlank()) append("Nội dung trọng tâm: ${lesson.summary}\n")
                        append("Hãy tạo đúng $questionCount câu hỏi bám sát bài học này kèm đáp án chính xác và lời giải thích rõ ràng, dễ hiểu.")
                    },
                    preferredSubject = subjectName,
                    questionCount = questionCount
                )
                if (generated.questions.isEmpty()) {
                    _statusMessage.value = "Chưa tải được câu hỏi cho bài này. Vui lòng thử lại."
                } else {
                    repo.savePack(
                        OfflineLessonPack(
                            id = packId,
                            subject = subjectName,
                            grade = grade,
                            lessonNumber = lesson.number,
                            lessonTitle = lesson.title,
                            chapter = lesson.chapter,
                            summary = generated.summary.ifBlank { lesson.summary },
                            questions = generated.questions,
                            sourceLabel = "Tải trước AI • SGK $grade"
                        )
                    )
                    _statusMessage.value = "Đã tải \"$displayTitle\" (${generated.questions.size} câu & đáp án) vào Kho Offline!"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Offline download failed for $packId", e)
                _statusMessage.value = classifyOnlineError(e)
            } finally {
                _downloadingOfflineIds.update { it - packId }
            }
        }
    }

    fun generateMoreLessonBankQuestions(
        subjectName: String,
        grade: Int,
        lesson: SubjectLesson,
        targetType: QuestionType?,
        count: Int,
        isOnline: Boolean
    ) {
        val repo = offlineRepository ?: run {
            _statusMessage.value = "Bộ nhớ Offline chưa sẵn sàng."
            return
        }
        val packId = OfflineLessonsRepository.lessonPackId(subjectName, grade, lesson.number)
        if (_downloadingOfflineIds.value.contains(packId)) return
        _downloadingOfflineIds.update { it + packId }
        val isEnglish = subjectName.equals("Tiếng Anh", ignoreCase = true)
        val displayTitle = if (isEnglish) lesson.title else "Bài ${lesson.number}: ${lesson.title}"
        val typeLabel = when (targetType) {
            QuestionType.MCQ -> "trắc nghiệm"
            QuestionType.TRUE_FALSE -> "đúng/sai"
            QuestionType.SHORT_ANSWER -> "trả lời ngắn"
            null -> "tổng hợp"
        }

        viewModelScope.launch {
            try {
                val existingPack = offlinePacks.value.firstOrNull { it.id == packId }
                val existingQuestions = existingPack?.questions.orEmpty()
                val existingPromptKeys = existingQuestions.map { it.prompt.trim().lowercase() }.toSet()

                val batch = aiRepository.generateLessonBankBatch(
                    subjectName = subjectName,
                    grade = grade,
                    lesson = lesson,
                    targetType = targetType,
                    count = count,
                    existingPrompts = existingPromptKeys
                )
                val deduplicatedNew = buildList {
                    val seen = existingPromptKeys.toMutableSet()
                    for (q in batch) {
                        val key = q.prompt.trim().lowercase()
                        if (key.isNotBlank() && seen.add(key)) add(q)
                    }
                }
                if (deduplicatedNew.isEmpty()) {
                    _statusMessage.value = "Chưa thêm được câu $typeLabel mới. Hãy thử lại nhé."
                } else {
                    val merged = existingQuestions + deduplicatedNew
                    repo.savePack(
                        OfflineLessonPack(
                            id = packId,
                            subject = subjectName,
                            grade = grade,
                            lessonNumber = lesson.number,
                            lessonTitle = lesson.title,
                            chapter = lesson.chapter,
                            summary = existingPack?.summary?.ifBlank { lesson.summary } ?: lesson.summary,
                            questions = merged,
                            sourceLabel = "Ngân hàng bài • Lớp $grade (${merged.size} câu)"
                        )
                    )
                    _statusMessage.value = "Đã thêm ${deduplicatedNew.size} câu $typeLabel vào \"$displayTitle\" (Tổng: ${merged.size} câu)!"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lesson bank batch failed for $packId", e)
                _statusMessage.value = classifyOnlineError(e)
            } finally {
                _downloadingOfflineIds.update { it - packId }
            }
        }
    }

    fun saveStudySetOffline(set: StudySet, grade: Int) {
        val repo = offlineRepository ?: return
        if (set.questions.isEmpty()) {
            _statusMessage.value = "Bộ đề này chưa có câu hỏi để lưu Offline."
            return
        }
        val packId = OfflineLessonsRepository.studySetPackId(set.id, grade)
        viewModelScope.launch {
            repo.savePack(
                OfflineLessonPack(
                    id = packId,
                    subject = set.subject,
                    grade = grade,
                    lessonNumber = 0,
                    lessonTitle = set.title,
                    chapter = "Bộ đề ${set.sourceLabel}",
                    summary = set.description,
                    questions = set.questions,
                    sourceLabel = set.sourceLabel
                )
            )
            _statusMessage.value = "Đã lưu \"${set.title}\" vào Kho Offline!"
        }
    }

    fun deleteOfflinePack(packId: String) {
        val repo = offlineRepository ?: return
        viewModelScope.launch {
            repo.deletePack(packId)
            _statusMessage.value = "Đã xóa bài khỏi Kho Offline."
        }
    }

    fun clearAllOfflinePacks() {
        val repo = offlineRepository ?: return
        viewModelScope.launch {
            repo.clearAll()
            _statusMessage.value = "Đã xóa toàn bộ bài lưu Offline."
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        onlineFetchJob?.cancel()
        _onlineLessonPools.value = emptyMap()
    }

    companion object {
        const val ONLINE_LESSON_TARGET_COUNT = 200
        const val EXTRA_EXAM_BANK_COUNT = 100
        private const val INITIAL_ONLINE_BATCH_SIZE = 5
        private const val NEXT_ONLINE_BATCH_SIZE = 10
    }
}
