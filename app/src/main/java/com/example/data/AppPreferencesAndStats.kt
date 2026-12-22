package com.example.data

import android.content.Context
import com.example.model.QuestionType
import com.example.model.QuizQuestion
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.UiScalePreset
import com.example.util.CalculatorMode
import com.example.util.StreakReminderScheduler
import com.example.util.TapSoundManager
import com.example.util.TapSoundStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale

class AppPreferencesAndStats(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("onthi_settings_stats_v1", Context.MODE_PRIVATE)
    private val starredFile = File(appContext.filesDir, "starred_questions_v1.json")
    private val wrongFile = File(appContext.filesDir, "wrong_questions_v1.json")
    private val streakNotificationsFile = File(appContext.filesDir, "streak_notifications_v1.json")

    private val _tapSoundStyle = MutableStateFlow(
        TapSoundStyle.fromId(prefs.getString(KEY_SOUND_STYLE, TapSoundStyle.WOOD.id)).also {
            TapSoundManager.setStyle(it)
        }
    )
    val tapSoundStyle: StateFlow<TapSoundStyle> = _tapSoundStyle.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(prefs.getBoolean(KEY_HAPTIC, true))
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    private val _defaultShuffle = MutableStateFlow(prefs.getBoolean(KEY_DEFAULT_SHUFFLE, true))
    val defaultShuffle: StateFlow<Boolean> = _defaultShuffle.asStateFlow()

    private val _defaultDurationMinutes = MutableStateFlow(prefs.getInt(KEY_DEFAULT_DURATION, 15))
    val defaultDurationMinutes: StateFlow<Int> = _defaultDurationMinutes.asStateFlow()

    private val _calculatorMode = MutableStateFlow(
        CalculatorMode.fromId(prefs.getString(KEY_CALCULATOR_MODE, CalculatorMode.SCIENTIFIC.id))
    )
    val calculatorMode: StateFlow<CalculatorMode> = _calculatorMode.asStateFlow()

    private val _selectedAiModelId = MutableStateFlow(
        prefs.getString(KEY_AI_MODEL, AiModelOption.FLASH_LITE.id) ?: AiModelOption.FLASH_LITE.id
    )
    val selectedAiModelId: StateFlow<String> = _selectedAiModelId.asStateFlow()

    private val _totalQuestionsAnswered = MutableStateFlow(prefs.getInt(KEY_TOTAL_ANSWERED, 0))
    val totalQuestionsAnswered: StateFlow<Int> = _totalQuestionsAnswered.asStateFlow()

    private val _totalWrongAnswers = MutableStateFlow(prefs.getInt(KEY_TOTAL_WRONG, 0))
    val totalWrongAnswers: StateFlow<Int> = _totalWrongAnswers.asStateFlow()

    private val _starredQuestions = MutableStateFlow(loadQuestionsFromDisk(starredFile))
    val starredQuestions: StateFlow<List<QuizQuestion>> = _starredQuestions.asStateFlow()

    private val _wrongQuestions = MutableStateFlow(loadQuestionsFromDisk(wrongFile))
    val wrongQuestions: StateFlow<List<QuizQuestion>> = _wrongQuestions.asStateFlow()

    private val _customWebBankUrl = MutableStateFlow(
        prefs.getString(KEY_CUSTOM_WEB_URL, "") ?: ""
    )
    val customWebBankUrl: StateFlow<String> = _customWebBankUrl.asStateFlow()

    private val _currentStreakDays = MutableStateFlow(computeEffectiveStreak())
    val currentStreakDays: StateFlow<Int> = _currentStreakDays.asStateFlow()

    private val _bestStreakDays = MutableStateFlow(prefs.getInt(KEY_BEST_STREAK, _currentStreakDays.value))
    val bestStreakDays: StateFlow<Int> = _bestStreakDays.asStateFlow()

    private val _studiedToday = MutableStateFlow(
        prefs.getString(KEY_LAST_STUDY_DAY, "") == dayKeyOffset(0)
    )
    val studiedToday: StateFlow<Boolean> = _studiedToday.asStateFlow()

    private val _streakReminderEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_STREAK_REMINDER, false)
    )
    val streakReminderEnabled: StateFlow<Boolean> = _streakReminderEnabled.asStateFlow()

    private val _streakNotifications = MutableStateFlow(loadStreakNotificationsFromDisk())
    val streakNotifications: StateFlow<List<AppNotificationItem>> = _streakNotifications.asStateFlow()

    private val _onlineStatusEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_ONLINE_STATUS, true)
    )
    val onlineStatusEnabled: StateFlow<Boolean> = _onlineStatusEnabled.asStateFlow()

    fun setOnlineStatusEnabled(enabled: Boolean) {
        _onlineStatusEnabled.value = enabled
        prefs.edit().putBoolean(KEY_ONLINE_STATUS, enabled).apply()
    }

    private val _themeMode = MutableStateFlow(
        AppThemeMode.fromId(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.id))
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.id).apply()
    }

    private val _accentColor = MutableStateFlow(
        AppAccentColor.fromId(prefs.getString(KEY_ACCENT_COLOR, AppAccentColor.BLUE.id))
    )
    val accentColor: StateFlow<AppAccentColor> = _accentColor.asStateFlow()

    fun setAccentColor(color: AppAccentColor) {
        _accentColor.value = color
        prefs.edit().putString(KEY_ACCENT_COLOR, color.id).apply()
    }

    private val _fontOption = MutableStateFlow(
        AppFontOption.fromId(prefs.getString(KEY_FONT_OPTION, AppFontOption.BE_VIETNAM_PRO.id))
    )
    val fontOption: StateFlow<AppFontOption> = _fontOption.asStateFlow()

    fun setFontOption(font: AppFontOption) {
        _fontOption.value = font
        prefs.edit().putString(KEY_FONT_OPTION, font.id).apply()
    }

    private val _uiScalePreset = MutableStateFlow(
        UiScalePreset.fromId(prefs.getString(KEY_UI_SCALE, UiScalePreset.DEFAULT.id))
    )
    val uiScalePreset: StateFlow<UiScalePreset> = _uiScalePreset.asStateFlow()

    fun setUiScalePreset(preset: UiScalePreset) {
        _uiScalePreset.value = preset
        prefs.edit().putString(KEY_UI_SCALE, preset.id).apply()
    }

    private val _avatarId = MutableStateFlow(
        prefs.getString(KEY_AVATAR_ID, "google") ?: "google"
    )
    val avatarId: StateFlow<String> = _avatarId.asStateFlow()

    private val _customAvatarPath = MutableStateFlow(
        prefs.getString(KEY_CUSTOM_AVATAR_PATH, "") ?: ""
    )
    val customAvatarPath: StateFlow<String> = _customAvatarPath.asStateFlow()

    fun setAvatarSelection(avatarId: String, localPhotoPath: String = _customAvatarPath.value) {
        _avatarId.value = avatarId
        if (avatarId == "photo") {
            _customAvatarPath.value = localPhotoPath
            prefs.edit()
                .putString(KEY_AVATAR_ID, avatarId)
                .putString(KEY_CUSTOM_AVATAR_PATH, localPhotoPath)
                .apply()
        } else {
            prefs.edit().putString(KEY_AVATAR_ID, avatarId).apply()
        }
    }

    private fun computeEffectiveStreak(): Int {
        val lastDay = prefs.getString(KEY_LAST_STUDY_DAY, "") ?: ""
        val savedStreak = prefs.getInt(KEY_STREAK_COUNT, 0)
        if (lastDay == dayKeyOffset(0) || lastDay == dayKeyOffset(-1)) {
            return savedStreak
        }
        if (savedStreak != 0) {
            prefs.edit().putInt(KEY_STREAK_COUNT, 0).apply()
        }
        return 0
    }

    fun setTapSoundStyle(style: TapSoundStyle) {
        _tapSoundStyle.value = style
        TapSoundManager.setStyle(style)
        prefs.edit().putString(KEY_SOUND_STYLE, style.id).apply()
        if (style != TapSoundStyle.OFF) {
            TapSoundManager.playStyle(style)
        }
    }

    fun setHapticEnabled(enabled: Boolean) {
        _hapticEnabled.value = enabled
        prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
    }

    fun setDefaultShuffle(enabled: Boolean) {
        _defaultShuffle.value = enabled
        prefs.edit().putBoolean(KEY_DEFAULT_SHUFFLE, enabled).apply()
    }

    fun setDefaultDurationMinutes(minutes: Int) {
        val safe = minutes.coerceIn(5, 90)
        _defaultDurationMinutes.value = safe
        prefs.edit().putInt(KEY_DEFAULT_DURATION, safe).apply()
    }

    fun setCalculatorMode(mode: CalculatorMode) {
        _calculatorMode.value = mode
        prefs.edit().putString(KEY_CALCULATOR_MODE, mode.id).apply()
    }

    fun setStreakReminderEnabled(enabled: Boolean) {
        _streakReminderEnabled.value = enabled
        prefs.edit().putBoolean(KEY_STREAK_REMINDER, enabled).apply()
        if (enabled) {
            StreakReminderScheduler.scheduleDaily7Am(appContext)
        } else {
            StreakReminderScheduler.cancelDaily(appContext)
        }
    }

    fun markStudyActivityToday(): Int {
        val today = dayKeyOffset(0)
        val yesterday = dayKeyOffset(-1)
        val lastDay = prefs.getString(KEY_LAST_STUDY_DAY, "") ?: ""
        val current = _currentStreakDays.value
        val newStreak = when (lastDay) {
            today -> current.coerceAtLeast(1)
            yesterday -> current + 1
            else -> 1
        }
        val newBest = maxOf(_bestStreakDays.value, newStreak)
        _currentStreakDays.value = newStreak
        _bestStreakDays.value = newBest
        _studiedToday.value = true
        prefs.edit()
            .putInt(KEY_STREAK_COUNT, newStreak)
            .putInt(KEY_BEST_STREAK, newBest)
            .putString(KEY_LAST_STUDY_DAY, today)
            .apply()
        if (lastDay != today) {
            addStreakNotification(
                title = "🔥 Chuỗi học đạt $newStreak ngày!",
                body = "Tuyệt vời! Bạn vừa giữ vững chuỗi $newStreak ngày ôn tập liên tiếp hôm nay."
            )
        }
        return newStreak
    }

    fun ensureDailyStreakBellNotice() {
        val today = dayKeyOffset(0)
        val lastBellDay = prefs.getString(KEY_LAST_STREAK_BELL_DAY, "") ?: ""
        if (lastBellDay == today) return
        prefs.edit().putString(KEY_LAST_STREAK_BELL_DAY, today).apply()
        val streak = _currentStreakDays.value
        val studied = _studiedToday.value
        val (title, body) = when {
            streak > 0 && !studied -> "🔥 Giữ chuỗi $streak ngày hôm nay!" to "Hãy làm 1 bài luyện tập hoặc ôn thẻ Flashcard để nối dài chuỗi $streak ngày."
            streak > 0 -> "🔥 Chuỗi $streak ngày đang duy trì!" to "Bạn đã hoàn thành mục tiêu học hôm nay rồi."
            else -> "☀️ Bắt đầu chuỗi ôn tập mới!" to "Hoàn thành 1 lượt ôn tập hôm nay để mở khóa chuỗi ngày học liên tiếp."
        }
        addStreakNotification(title = title, body = body)
    }

    fun addStreakNotification(title: String, body: String) {
        val item = AppNotificationItem(
            id = "streak_${System.currentTimeMillis()}_${(_streakNotifications.value.size + 1)}",
            type = AppNotificationType.STREAK,
            fromUid = "app_streak",
            fromName = "Ôn Tập",
            title = title,
            body = body,
            refId = dayKeyOffset(0),
            read = false,
            timestampMillis = System.currentTimeMillis(),
            isLocalStreak = true
        )
        val updated = (listOf(item) + _streakNotifications.value).take(30)
        _streakNotifications.value = updated
        saveStreakNotificationsToDisk(updated)
    }

    fun markStreakNotificationRead(id: String) {
        val updated = _streakNotifications.value.map {
            if (it.id == id) it.copy(read = true) else it
        }
        _streakNotifications.value = updated
        saveStreakNotificationsToDisk(updated)
    }

    fun markAllStreakNotificationsRead() {
        val updated = _streakNotifications.value.map { it.copy(read = true) }
        _streakNotifications.value = updated
        saveStreakNotificationsToDisk(updated)
    }

    fun deleteStreakNotification(id: String) {
        val updated = _streakNotifications.value.filterNot { it.id == id }
        _streakNotifications.value = updated
        saveStreakNotificationsToDisk(updated)
    }

    fun setSelectedAiModel(modelId: String) {
        val valid = AiModelOption.fromId(modelId)
        if (!valid.isAvailable) return
        _selectedAiModelId.value = valid.id
        prefs.edit().putString(KEY_AI_MODEL, valid.id).apply()
    }

    fun setCustomWebBankUrl(url: String) {
        val cleaned = url.trim()
        _customWebBankUrl.value = cleaned
        prefs.edit().putString(KEY_CUSTOM_WEB_URL, cleaned).apply()
    }

    fun recordQuizAttempt(answeredCount: Int, wrongCount: Int) {
        if (answeredCount <= 0) return
        val newAnswered = _totalQuestionsAnswered.value + answeredCount
        val newWrong = _totalWrongAnswers.value + wrongCount.coerceAtLeast(0)
        _totalQuestionsAnswered.value = newAnswered
        _totalWrongAnswers.value = newWrong
        prefs.edit()
            .putInt(KEY_TOTAL_ANSWERED, newAnswered)
            .putInt(KEY_TOTAL_WRONG, newWrong)
            .apply()
        markStudyActivityToday()
    }

    fun recordWrongQuestions(newlyWrong: List<QuizQuestion>, newlyGraduated: List<QuizQuestion> = emptyList()) {
        if (newlyWrong.isEmpty() && newlyGraduated.isEmpty()) return
        val graduatedKeys = newlyGraduated.map { it.prompt.trim().lowercase() }.toSet()
        val remaining = _wrongQuestions.value.filterNot { graduatedKeys.contains(it.prompt.trim().lowercase()) }
        val seen = mutableSetOf<String>()
        val merged = buildList {
            for (q in newlyWrong) {
                val key = q.prompt.trim().lowercase()
                if (key.isNotBlank() && seen.add(key)) add(q)
            }
            for (q in remaining) {
                val key = q.prompt.trim().lowercase()
                if (key.isNotBlank() && seen.add(key)) add(q)
            }
        }.take(150)
        _wrongQuestions.value = merged
        saveQuestionsToDisk(wrongFile, merged)
    }

    fun clearWrongQuestions() {
        _wrongQuestions.value = emptyList()
        saveQuestionsToDisk(wrongFile, emptyList())
    }

    fun resetStats() {
        _totalQuestionsAnswered.value = 0
        _totalWrongAnswers.value = 0
        prefs.edit()
            .putInt(KEY_TOTAL_ANSWERED, 0)
            .putInt(KEY_TOTAL_WRONG, 0)
            .apply()
    }

    fun isStarred(question: QuizQuestion): Boolean {
        val key = question.prompt.trim().lowercase()
        return _starredQuestions.value.any { it.prompt.trim().lowercase() == key }
    }

    fun toggleStar(question: QuizQuestion): Boolean {
        val key = question.prompt.trim().lowercase()
        val current = _starredQuestions.value
        val exists = current.any { it.prompt.trim().lowercase() == key }
        val updated = if (exists) {
            current.filterNot { it.prompt.trim().lowercase() == key }
        } else {
            listOf(question) + current
        }
        _starredQuestions.value = updated
        saveQuestionsToDisk(starredFile, updated)
        return !exists
    }

    fun clearStarred() {
        _starredQuestions.value = emptyList()
        saveQuestionsToDisk(starredFile, emptyList())
    }

    private fun loadQuestionsFromDisk(file: File): List<QuizQuestion> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val optsArr = obj.optJSONArray("options") ?: JSONArray()
                    val opts = buildList {
                        for (j in 0 until optsArr.length()) add(optsArr.optString(j))
                    }
                    val prompt = obj.optString("prompt")
                    if (prompt.isNotBlank()) {
                        add(
                            QuizQuestion(
                                prompt = prompt,
                                type = obj.optString("type", QuestionType.MCQ.name),
                                options = opts,
                                correctAnswer = obj.optString("correctAnswer"),
                                explanation = obj.optString("explanation"),
                                lessonTag = obj.optString("lessonTag"),
                                imageUrl = obj.optString("imageUrl"),
                                diagramSpec = obj.optString("diagramSpec")
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveQuestionsToDisk(file: File, list: List<QuizQuestion>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { q ->
                val optsArr = JSONArray()
                q.options.forEach { optsArr.put(it) }
                arr.put(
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
            file.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    private fun dayKeyOffset(offsetDays: Int): String {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, offsetDays)
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun loadStreakNotificationsFromDisk(): List<AppNotificationItem> {
        if (!streakNotificationsFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(streakNotificationsFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val title = obj.optString("title")
                    if (id.isNotBlank() && title.isNotBlank()) {
                        add(
                            AppNotificationItem(
                                id = id,
                                type = AppNotificationType.STREAK,
                                fromUid = "app_streak",
                                fromName = "Ôn Tập",
                                title = title,
                                body = obj.optString("body"),
                                refId = obj.optString("refId"),
                                read = obj.optBoolean("read", false),
                                timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                                isLocalStreak = true
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveStreakNotificationsToDisk(items: List<AppNotificationItem>) {
        runCatching {
            val arr = JSONArray()
            items.forEach { n ->
                arr.put(
                    JSONObject().apply {
                        put("id", n.id)
                        put("title", n.title)
                        put("body", n.body)
                        put("refId", n.refId)
                        put("read", n.read)
                        put("timestampMillis", n.timestampMillis)
                    }
                )
            }
            streakNotificationsFile.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    companion object {
        private const val KEY_SOUND_STYLE = "tap_sound_style"
        private const val KEY_HAPTIC = "haptic_enabled"
        private const val KEY_DEFAULT_SHUFFLE = "default_shuffle"
        private const val KEY_DEFAULT_DURATION = "default_duration_min"
        private const val KEY_CALCULATOR_MODE = "calculator_mode"
        private const val KEY_AI_MODEL = "selected_ai_model"
        private const val KEY_CUSTOM_WEB_URL = "custom_web_bank_url"
        private const val KEY_TOTAL_ANSWERED = "total_answered"
        private const val KEY_TOTAL_WRONG = "total_wrong"
        private const val KEY_STREAK_COUNT = "streak_count_days"
        private const val KEY_BEST_STREAK = "streak_best_days"
        private const val KEY_LAST_STUDY_DAY = "streak_last_day"
        private const val KEY_STREAK_REMINDER = "streak_reminder_7am_enabled"
        private const val KEY_LAST_STREAK_BELL_DAY = "streak_last_bell_day"
        private const val KEY_ONLINE_STATUS = "online_status_enabled"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_ACCENT_COLOR = "app_accent_color"
        private const val KEY_FONT_OPTION = "app_font_option"
        private const val KEY_UI_SCALE = "app_ui_scale_preset"
        private const val KEY_AVATAR_ID = "user_avatar_id"
        private const val KEY_CUSTOM_AVATAR_PATH = "user_custom_avatar_path"
    }
}
