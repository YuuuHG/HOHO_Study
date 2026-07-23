package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.model.ExamQuestionSnapshot
import com.example.data.model.ExamSnapshotCodec
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.QuestionParser
import com.example.data.model.StudyDay
import com.example.data.repository.QuestionRepository
import com.example.reminder.ReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class QuizTab {
    HOME,
    PRACTICE,
    EXAM,
    REVIEW,
    SETTINGS,
}

enum class ExamState {
    IDLE,
    IN_PROGRESS,
    FINISHED
}

class QuizViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: QuestionRepository
    private val preferences =
        application.getSharedPreferences("hoho_preferences", Context.MODE_PRIVATE)

    // Tabs
    private val _currentTab = MutableStateFlow(
        runCatching {
            QuizTab.valueOf(preferences.getString("current_tab", QuizTab.HOME.name)!!)
        }.getOrDefault(QuizTab.HOME)
    )
    val currentTab: StateFlow<QuizTab> = _currentTab.asStateFlow()

    // Question Bank Selector
    private val _selectedBank =
        MutableStateFlow(preferences.getString("selected_bank", "机器人题库") ?: "机器人题库")
    val selectedBank: StateFlow<String> = _selectedBank.asStateFlow()
    private val _customBanks = MutableStateFlow(
        preferences.getStringSet("custom_banks", emptySet()).orEmpty().toSet()
    )

    // Filters (Category only, as tags are ignored per user request)
    private val _selectedCategories = MutableStateFlow<Set<String>>(emptySet())
    val selectedCategories: StateFlow<Set<String>> = _selectedCategories.asStateFlow()
    private val _practiceErrorsOnly = MutableStateFlow(
        preferences.getBoolean("practice_errors_only", false)
    )
    val practiceErrorsOnly: StateFlow<Boolean> = _practiceErrorsOnly.asStateFlow()

    // Database Flows
    val allQuestions: StateFlow<List<Question>>
    val allBanks: StateFlow<List<String>>
    val allMockExamResults: StateFlow<List<MockExamResult>>
    val allStudyDays: StateFlow<List<StudyDay>>

    // Indices for Practice mode (separate index kept per question bank)
    private val practiceIndexMap = mutableMapOf<String, Int>()
    private val _currentPracticeIndex = MutableStateFlow(0)
    val currentPracticeIndex: StateFlow<Int> = _currentPracticeIndex.asStateFlow()

    // Mock Exam States
    private val _examState = MutableStateFlow(ExamState.IDLE)
    val examState: StateFlow<ExamState> = _examState.asStateFlow()

    private val _examQuestions = MutableStateFlow<List<Question>>(emptyList())
    val examQuestions: StateFlow<List<Question>> = _examQuestions.asStateFlow()

    // Map of questionId to list of user selected option texts
    private val _examAnswers = MutableStateFlow<Map<Int, List<String>>>(emptyMap())
    val examAnswers: StateFlow<Map<Int, List<String>>> = _examAnswers.asStateFlow()

    private val _examTimeLeftSeconds = MutableStateFlow(0)
    val examTimeLeftSeconds: StateFlow<Int> = _examTimeLeftSeconds.asStateFlow()

    private val _examTotalDurationSeconds = MutableStateFlow(0)
    private var examTimerJob: Job? = null

    init {
        val database = AppDatabase.getDatabase(application)
        repository = QuestionRepository(database.questionDao(), application)

        // Initialize streams
        allQuestions = repository.allQuestions
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        allBanks = combine(repository.allBanks, _customBanks) { stored, custom ->
            (stored + custom).distinct().sorted().ifEmpty { listOf("机器人题库") }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            listOf("机器人题库"),
        )

        allMockExamResults = repository.mockExamResults
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        allStudyDays = repository.studyDays
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        // Prepopulate if empty
        viewModelScope.launch {
            if (!preferences.getBoolean("initial_questions_seeded", false)) {
                repository.prepopulateIfEmpty()
                preferences.edit().putBoolean("initial_questions_seeded", true).apply()
            }
            repository.prepopulateEncouragementsIfEmpty()
        }
    }

    // Filtered questions for Practice mode belonging strictly to the selected bank and category
    val filteredQuestions: StateFlow<List<Question>> = combine(
        allQuestions, _selectedBank, _selectedCategories, _practiceErrorsOnly
    ) { questions, bank, categories, errorsOnly ->
        questions.filter { q ->
            q.bank == bank &&
                (categories.isEmpty() || q.category in categories) &&
                (!errorsOnly || q.isError)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            filteredQuestions.collect { questions ->
                if (questions.isEmpty()) {
                    _currentPracticeIndex.value = 0
                    return@collect
                }
                val savedId = preferences.getInt(practiceQuestionKey(), -1)
                val restoredIndex = questions.indexOfFirst { it.id == savedId }
                _currentPracticeIndex.value =
                    if (restoredIndex >= 0) restoredIndex
                    else _currentPracticeIndex.value.coerceIn(0, questions.lastIndex)
            }
        }
    }

    // Filtered error notebook questions belonging strictly to the selected bank
    val errorQuestionsFiltered: StateFlow<List<Question>> = combine(
        repository.errorQuestions, _selectedBank
    ) { questions, bank ->
        questions.filter { q -> q.bank == bank }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteQuestionsFiltered: StateFlow<List<Question>> = combine(
        repository.favoriteQuestions, _selectedBank
    ) { questions, bank ->
        questions.filter { q -> q.bank == bank }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All distinct categories specific to the currently selected bank
    val allCategoriesFiltered: StateFlow<List<String>> = combine(
        allQuestions, _selectedBank
    ) { questions, bank ->
        val cats = questions.filter { it.bank == bank }.map { it.category }.distinct().sorted()
        listOf("全部") + cats
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("全部"))

    // Filtered mock exam history belonging strictly to the selected bank
    val mockExamResultsFiltered: StateFlow<List<MockExamResult>> = combine(
        allMockExamResults, _selectedBank
    ) { results, bank ->
        results.filter { r -> r.bank == bank }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyDaysFiltered: StateFlow<List<StudyDay>> = combine(
        allStudyDays, _selectedBank
    ) { days, bank ->
        days.filter { it.bank == bank }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectTab(tab: QuizTab) {
        _currentTab.value = tab
        preferences.edit().putString("current_tab", tab.name).apply()
    }

    fun selectBank(bank: String) {
        _selectedBank.value = bank
        preferences.edit().putString("selected_bank", bank).apply()
        _selectedCategories.value = emptySet()
        _practiceErrorsOnly.value = false
        preferences.edit().putBoolean("practice_errors_only", false).apply()
        _currentPracticeIndex.value = 0
    }

    fun createBank(name: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val updated = _customBanks.value + cleanName
        _customBanks.value = updated
        preferences.edit().putStringSet("custom_banks", updated).apply()
        selectBank(cleanName)
    }

    fun setCategory(category: String) {
        _selectedCategories.value = if (category == "全部") emptySet() else setOf(category)
        _currentPracticeIndex.value = 0
        practiceIndexMap[_selectedBank.value] = 0
        filteredQuestions.value.firstOrNull()?.let {
            preferences.edit().putInt(practiceQuestionKey(), it.id).apply()
        }
    }

    fun toggleCategory(category: String) {
        _selectedCategories.update { selected ->
            if (category in selected) selected - category else selected + category
        }
        _currentPracticeIndex.value = 0
    }

    fun clearCategories() {
        _selectedCategories.value = emptySet()
        _currentPracticeIndex.value = 0
    }

    fun focusPracticeQuestion(question: Question) {
        selectBank(question.bank)
        _selectedCategories.value = setOf(question.category)
        preferences.edit().putInt(practiceQuestionKey(), question.id).apply()
        viewModelScope.launch {
            val questions = filteredQuestions.filter { it.isNotEmpty() }.first()
            val index = questions.indexOfFirst { it.id == question.id }
            if (index >= 0) setPracticeIndex(index)
        }
    }

    fun startErrorPractice() {
        _practiceErrorsOnly.value = true
        _selectedCategories.value = emptySet()
        preferences.edit().putBoolean("practice_errors_only", true).apply()
        _currentPracticeIndex.value = 0
    }

    fun focusErrorQuestion(question: Question) {
        selectBank(question.bank)
        _practiceErrorsOnly.value = true
        _selectedCategories.value = emptySet()
        preferences.edit()
            .putBoolean("practice_errors_only", true)
            .putInt(practiceQuestionKey(), question.id)
            .apply()
        viewModelScope.launch {
            val questions = filteredQuestions.filter { it.isNotEmpty() }.first()
            val index = questions.indexOfFirst { it.id == question.id }
            if (index >= 0) setPracticeIndex(index)
        }
    }

    fun exitErrorPractice() {
        _practiceErrorsOnly.value = false
        preferences.edit().putBoolean("practice_errors_only", false).apply()
        _currentPracticeIndex.value = 0
    }

    private fun practiceQuestionKey(): String =
        "practice_question_id_${_selectedBank.value}_" +
            "${if (_practiceErrorsOnly.value) "errors" else "all"}_" +
            _selectedCategories.value.sorted().joinToString("_")

    // Practice controls
    fun nextPracticeQuestion() {
        val size = filteredQuestions.value.size
        if (size > 0) {
            val nextIndex = (_currentPracticeIndex.value + 1) % size
            setPracticeIndex(nextIndex)
        }
    }

    fun prevPracticeQuestion() {
        val size = filteredQuestions.value.size
        if (size > 0) {
            val prevIndex = (_currentPracticeIndex.value - 1 + size) % size
            setPracticeIndex(prevIndex)
        }
    }

    fun setPracticeIndex(index: Int) {
        val size = filteredQuestions.value.size
        if (size > 0) {
            val safeIndex = index.coerceIn(0, size - 1)
            _currentPracticeIndex.value = safeIndex
            practiceIndexMap[_selectedBank.value] = safeIndex
            preferences.edit()
                .putInt(practiceQuestionKey(), filteredQuestions.value[safeIndex].id)
                .apply()
        } else {
            _currentPracticeIndex.value = 0
            practiceIndexMap[_selectedBank.value] = 0
        }
    }

    fun restartPracticeRound() {
        _currentPracticeIndex.value = 0
        practiceIndexMap[_selectedBank.value] = 0
        filteredQuestions.value.firstOrNull()?.let {
            preferences.edit().putInt(practiceQuestionKey(), it.id).apply()
        }
    }

    fun submitPracticeAnswer(question: Question, selectedAnswers: List<String>) {
        val isCorrect = question.isAnswerCorrect(selectedAnswers)
        val selectedAnswerJoined = selectedAnswers.joinToString("///")
        val updated = question.copy(
            answeredCount = question.answeredCount + 1,
            correctCount = question.correctCount + if (isCorrect) 1 else 0,
            userSelectedAnswer = selectedAnswerJoined,
            isLastAnswerCorrect = isCorrect,
            isError = question.isError || !isCorrect,
            isMastered = question.isMastered || (question.isError && isCorrect),
            errorCount = question.errorCount + if (isCorrect) 0 else 1,
            timestamp = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.updateQuestion(updated)
            repository.recordStudy(
                dateKey = currentDateKey(),
                bank = question.bank,
                answered = 1,
                correct = if (isCorrect) 1 else 0,
            )
        }
    }

    fun toggleFavorite(question: Question) {
        viewModelScope.launch {
            repository.updateQuestion(
                question.copy(
                    isFavorite = !question.isFavorite,
                    timestamp = System.currentTimeMillis(),
                )
            )
        }
    }

    // Remove from Error Notebook
    fun removeFromErrors(question: Question) {
        val updated = question.copy(
            isError = false,
            timestamp = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.updateQuestion(updated)
        }
    }

    // Add / Edit Custom Question to the currently active bank
    fun addCustomQuestion(
        text: String,
        options: List<String>,
        correctAnswer: String,
        category: String,
        type: String = "single",
        explanation: String
    ) {
        viewModelScope.launch {
            val optionsRaw = options.joinToString("///")
            val newQuestion = Question(
                text = text,
                optionsRaw = optionsRaw,
                correctAnswer = correctAnswer,
                category = if (category.isBlank()) "自定义" else category.trim(),
                type = type,
                bank = _selectedBank.value,
                explanation = explanation
            )
            repository.insertQuestion(newQuestion)
        }
    }

    // Update existing question
    fun updateQuestion(question: Question) {
        viewModelScope.launch {
            repository.updateQuestion(question)
        }
    }

    // Delete existing question
    fun deleteQuestion(question: Question) {
        viewModelScope.launch {
            repository.deleteQuestion(question)
        }
    }

    // Delete entire bank
    fun deleteBank(bank: String) {
        viewModelScope.launch {
            repository.deleteBank(bank)
            val updatedCustom = _customBanks.value - bank
            _customBanks.value = updatedCustom
            preferences.edit().putStringSet("custom_banks", updatedCustom).apply()
            practiceIndexMap[bank] = 0
            _currentPracticeIndex.value = 0
            
            // Check remaining banks in allBanks
            val remaining = allBanks.value.filter { it != bank }
            if (remaining.isNotEmpty()) {
                _selectedBank.value = remaining[0]
                _currentPracticeIndex.value = practiceIndexMap[remaining[0]] ?: 0
            } else {
                _selectedBank.value = "机器人题库"
                _currentPracticeIndex.value = 0
            }
        }
    }

    // Delete questions of a certain type in a bank
    fun deleteBankQuestionsByType(bank: String, type: String) {
        viewModelScope.launch {
            repository.deleteBankQuestionsByType(bank, type)
            practiceIndexMap[bank] = 0
            _currentPracticeIndex.value = 0
        }
    }

    // Question Bank Import States & Methods
    private val _importResultState = MutableStateFlow<String?>(null)
    val importResultState: StateFlow<String?> = _importResultState.asStateFlow()

    fun clearImportResult() {
        _importResultState.value = null
    }

    fun importQuestions(rawContent: String, targetBank: String) {
        viewModelScope.launch {
            try {
                val parsed = com.example.data.model.QuestionParser.parse(rawContent, targetBank)
                if (parsed.isEmpty()) {
                    _importResultState.value = "未解析到有效题目，请检查文件或文本格式！"
                    return@launch
                }
                
                repository.insertQuestions(parsed)
                
                // Switch to the first imported bank
                val firstBank = parsed.first().bank
                selectBank(firstBank)

                _importResultState.value = "成功导入 ${parsed.size} 道题目至『$firstBank』！"
            } catch (e: Exception) {
                e.printStackTrace()
                _importResultState.value = "导入出错: ${e.localizedMessage}"
            }
        }
    }

    fun createBackup(): String {
        val questionsJson = JSONArray()
        allQuestions.value.forEach { question ->
            questionsJson.put(
                JSONObject()
                    .put("id", question.id)
                    .put("type", question.type)
                    .put("text", question.text)
                    .put("options", JSONArray(question.getOptionsList()))
                    .put("correctAnswer", question.correctAnswer)
                    .put("explanation", question.explanation)
                    .put("category", question.category)
                    .put("bank", question.bank)
                    .put("tagsRaw", question.tagsRaw)
                    .put("needsReview", question.needsReview)
                    .put("isFavorite", question.isFavorite)
                    .put("isError", question.isError)
                    .put("isMastered", question.isMastered)
                    .put("errorCount", question.errorCount)
                    .put("answeredCount", question.answeredCount)
                    .put("correctCount", question.correctCount)
                    .put("userSelectedAnswer", question.userSelectedAnswer)
                    .put("isLastAnswerCorrect", question.isLastAnswerCorrect)
                    .put("timestamp", question.timestamp)
            )
        }
        val resultsJson = JSONArray()
        allMockExamResults.value.forEach { result ->
            resultsJson.put(
                JSONObject()
                    .put("id", result.id)
                    .put("date", result.date)
                    .put("totalQuestions", result.totalQuestions)
                    .put("correctAnswers", result.correctAnswers)
                    .put("durationSeconds", result.durationSeconds)
                    .put("category", result.category)
                    .put("bank", result.bank)
                    .put("detailsJson", result.detailsJson)
            )
        }
        val studyDaysJson = JSONArray()
        allStudyDays.value.forEach { day ->
            studyDaysJson.put(
                JSONObject()
                    .put("dateKey", day.dateKey)
                    .put("bank", day.bank)
                    .put("answeredCount", day.answeredCount)
                    .put("correctCount", day.correctCount)
                    .put("examCount", day.examCount)
            )
        }
        val settingsJson = JSONObject()
            .put("themeMode", preferences.getString("theme_mode", "SYSTEM"))
            .put("fontScale", preferences.getFloat("font_scale", 1f).toDouble())
            .put("dailyReminder", preferences.getBoolean("daily_reminder", true))
            .put("reminderHour", preferences.getInt("reminder_hour", 20))
            .put("reminderMinute", preferences.getInt("reminder_minute", 30))
            .put(
                "customReminderMessage",
                preferences.getString("custom_reminder_message", "").orEmpty(),
            )
        return JSONObject()
            .put("schemaVersion", 3)
            .put("exportedAt", System.currentTimeMillis())
            .put("questions", questionsJson)
            .put("examResults", resultsJson)
            .put("studyDays", studyDaysJson)
            .put("settings", settingsJson)
            .toString(2)
    }

    fun restoreBackup(rawContent: String) {
        viewModelScope.launch {
            try {
                val root = JSONObject(rawContent)
                val questions = QuestionParser.parse(rawContent, "机器人题库")
                if (questions.isEmpty()) {
                    _importResultState.value = "备份中没有可恢复的题目"
                    return@launch
                }
                repository.replaceQuestions(questions)
                repository.clearMockExamResults()
                repository.clearStudyDays()
                val results = root.optJSONArray("examResults") ?: JSONArray()
                for (index in 0 until results.length()) {
                    val item = results.getJSONObject(index)
                    repository.insertMockExamResult(
                        MockExamResult(
                            id = item.optInt("id", 0),
                            date = item.optLong("date", System.currentTimeMillis()),
                            totalQuestions = item.optInt("totalQuestions", 0),
                            correctAnswers = item.optInt("correctAnswers", 0),
                            durationSeconds = item.optInt("durationSeconds", 0),
                            category = item.optString("category", "综合模拟"),
                            bank = item.optString("bank", "机器人题库"),
                            detailsJson = item.optString("detailsJson", "[]"),
                        )
                    )
                }
                val studyDays = root.optJSONArray("studyDays") ?: JSONArray()
                for (index in 0 until studyDays.length()) {
                    val item = studyDays.getJSONObject(index)
                    repository.recordStudy(
                        dateKey = item.optString("dateKey"),
                        bank = item.optString("bank", "机器人题库"),
                        answered = item.optInt("answeredCount", 0),
                        correct = item.optInt("correctCount", 0),
                        exams = item.optInt("examCount", 0),
                    )
                }
                root.optJSONObject("settings")?.let { settings ->
                    val reminderEnabled = settings.optBoolean("dailyReminder", true)
                    val reminderHour = settings.optInt("reminderHour", 20)
                    val reminderMinute = settings.optInt("reminderMinute", 30)
                    preferences.edit()
                        .putString("theme_mode", settings.optString("themeMode", "SYSTEM"))
                        .putFloat("font_scale", settings.optDouble("fontScale", 1.0).toFloat())
                        .putBoolean("daily_reminder", reminderEnabled)
                        .putInt("reminder_hour", reminderHour)
                        .putInt("reminder_minute", reminderMinute)
                        .putString(
                            "custom_reminder_message",
                            settings.optString("customReminderMessage", ""),
                        )
                        .apply()
                    ReminderScheduler.setEnabled(
                        getApplication<Application>(),
                        reminderEnabled,
                        reminderHour,
                        reminderMinute,
                    )
                }
                _importResultState.value =
                    "已恢复 ${questions.size} 道题、${results.length()} 条考试记录和 ${studyDays.length()} 天学习记录"
            } catch (error: Exception) {
                _importResultState.value = "恢复失败：${error.localizedMessage ?: "文件格式不正确"}"
            }
        }
    }

    // Mock Exam Engine (draws strictly from the selected bank with 50 True/False, 50 Single, 20 Multi-choice)
    fun startMockExam(
        singleCount: Int = 50,
        trueFalseCount: Int = 50,
        multipleCount: Int = 20,
        durationMinutes: Int = 120,
    ) {
        val available = allQuestions.value.filter { it.bank == _selectedBank.value }
        if (available.isEmpty()) return

        // Partition by type to satisfy the specific criteria: 50 True/False, 50 Single, 20 Multi
        val singleChoice = available.filter { it.type == "single" }.shuffled()
        val trueFalse = available.filter { it.type == "true_false" }.shuffled()
        val multipleChoice = available.filter { it.type == "multiple" }.shuffled()

        val selectedSingle = singleChoice.take(singleCount)
        val selectedTrueFalse = trueFalse.take(trueFalseCount)
        val selectedMultiple = multipleChoice.take(multipleCount)

        // Combine and prioritize meeting the 50/50/20 criteria
        val selectedSet = (selectedSingle + selectedTrueFalse + selectedMultiple).toMutableSet()

        // If the bank has more questions available but we are short of the requested 120 (due to skewed types),
        // gracefully fill up the remaining spots using any remaining unused questions from the bank.
        val questionCount = singleCount + trueFalseCount + multipleCount
        if (selectedSet.size < questionCount && available.size > selectedSet.size) {
            val remainingNeeded = questionCount - selectedSet.size
            val others = available.filter { it !in selectedSet }.shuffled().take(remainingNeeded)
            selectedSet.addAll(others)
        }

        var selected = selectedSet.toList().shuffled()

        // Absolute fallback if selected list is empty
        if (selected.isEmpty()) {
            selected = available.shuffled().take(questionCount)
        }

        _examQuestions.value = selected
        _examAnswers.value = emptyMap()
        _examTimeLeftSeconds.value = durationMinutes * 60
        _examTotalDurationSeconds.value = durationMinutes * 60
        _examState.value = ExamState.IN_PROGRESS

        // Start timer
        examTimerJob?.cancel()
        examTimerJob = viewModelScope.launch {
            while (_examTimeLeftSeconds.value > 0 && _examState.value == ExamState.IN_PROGRESS) {
                delay(1000)
                _examTimeLeftSeconds.value -= 1
            }
            if (_examTimeLeftSeconds.value == 0 && _examState.value == ExamState.IN_PROGRESS) {
                submitMockExam()
            }
        }
    }

    fun selectExamAnswer(questionId: Int, answerOption: String, isSelected: Boolean, isMultipleChoice: Boolean) {
        val currentAnswers = _examAnswers.value.toMutableMap()
        val existing = currentAnswers[questionId] ?: emptyList()

        val updatedList = if (isMultipleChoice) {
            if (isSelected) {
                (existing + answerOption).distinct()
            } else {
                existing - answerOption
            }
        } else {
            listOf(answerOption)
        }

        currentAnswers[questionId] = updatedList
        _examAnswers.value = currentAnswers
    }

    fun submitMockExam() {
        examTimerJob?.cancel()
        _examState.value = ExamState.FINISHED

        val questions = _examQuestions.value
        val answers = _examAnswers.value
        var correctCount = 0

        viewModelScope.launch {
            val snapshots = mutableListOf<ExamQuestionSnapshot>()
            questions.forEach { question ->
                val userSelection = answers[question.id] ?: emptyList()
                val isCorrect = question.isAnswerCorrect(userSelection)
                if (isCorrect) correctCount++
                snapshots += ExamQuestionSnapshot(
                    questionId = question.id,
                    text = question.text,
                    options = question.getOptionsList(),
                    correctAnswer = question.correctAnswer,
                    explanation = question.explanation,
                    category = question.category,
                    type = question.type,
                    selectedAnswers = userSelection,
                    isCorrect = isCorrect,
                )

                // Update original question history if user answered
                if (userSelection.isNotEmpty()) {
                    val selectedAnswerJoined = userSelection.joinToString("///")
                    val updated = question.copy(
                        answeredCount = question.answeredCount + 1,
                        correctCount = question.correctCount + if (isCorrect) 1 else 0,
                        userSelectedAnswer = selectedAnswerJoined,
                        isLastAnswerCorrect = isCorrect,
                        isError = question.isError || !isCorrect,
                        isMastered = question.isMastered || (question.isError && isCorrect),
                        errorCount = question.errorCount + if (isCorrect) 0 else 1,
                        timestamp = System.currentTimeMillis()
                    )
                    repository.updateQuestion(updated)
                }
            }

            // Save Mock Exam Result (tied to the active bank)
            val timeSpentSeconds = _examTotalDurationSeconds.value - _examTimeLeftSeconds.value
            val examResult = MockExamResult(
                totalQuestions = questions.size,
                correctAnswers = correctCount,
                durationSeconds = timeSpentSeconds,
                category = "综合模拟",
                bank = _selectedBank.value,
                detailsJson = ExamSnapshotCodec.encode(snapshots),
            )
            repository.insertMockExamResult(examResult)
            repository.recordStudy(
                dateKey = currentDateKey(),
                bank = _selectedBank.value,
                answered = answers.values.count { it.isNotEmpty() },
                correct = correctCount,
                exams = 1,
            )
        }
    }

    fun quitMockExam() {
        examTimerJob?.cancel()
        _examState.value = ExamState.IDLE
        _examQuestions.value = emptyList()
        _examAnswers.value = emptyMap()
    }

    fun resetMockExamHistory() {
        viewModelScope.launch {
            repository.clearMockExamResultsByBank(_selectedBank.value)
        }
    }

    // Reset practice progress (clears answers, resets index, doesn't touch errors)
    fun resetPracticeProgress() {
        viewModelScope.launch {
            repository.resetPracticeProgress(_selectedBank.value)
            practiceIndexMap[_selectedBank.value] = 0
            _currentPracticeIndex.value = 0
        }
    }

    // Reset error notebook progress
    fun resetErrorProgress() {
        viewModelScope.launch {
            repository.resetErrorProgress(_selectedBank.value)
        }
    }

    fun resetFavorites() {
        viewModelScope.launch {
            repository.resetFavorites(_selectedBank.value)
        }
    }

    // Reset Progress (wipes all records, returns practice index back to 0)
    fun resetAllProgress() {
        viewModelScope.launch {
            repository.resetAllProgress(_selectedBank.value)
            practiceIndexMap[_selectedBank.value] = 0
            _currentPracticeIndex.value = 0
        }
    }

    private fun currentDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
