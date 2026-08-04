package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.backup.BackupCodec
import com.example.data.backup.BackupPayload
import com.example.data.backup.BackupSettings
import com.example.data.importer.QuestionImportPolicy
import com.example.data.model.ExamQuestionSnapshot
import com.example.data.model.ExamSnapshotCodec
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.StudyDay
import com.example.data.repository.QuestionRepository
import com.example.domain.PracticeQuestionOrderer
import com.example.domain.PracticeOrder
import com.example.reminder.ReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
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
    private val _practiceOrder = MutableStateFlow(
        runCatching {
            PracticeOrder.valueOf(
                preferences.getString("practice_order", PracticeOrder.SEQUENTIAL.name).orEmpty()
            )
        }.getOrDefault(PracticeOrder.SEQUENTIAL)
    )
    val practiceOrder: StateFlow<PracticeOrder> = _practiceOrder.asStateFlow()
    private val _practiceOrderSeed = MutableStateFlow(
        preferences.getLong("practice_order_seed", System.currentTimeMillis())
    )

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
    val currentBankQuestions: StateFlow<List<Question>> = _selectedBank
        .flatMapLatest(repository::questionsByBank)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val practiceBaseQuestions = combine(
        currentBankQuestions,
        _selectedCategories,
        _practiceErrorsOnly,
    ) { questions, categories, errorsOnly ->
        questions.filter { question ->
            (categories.isEmpty() || question.category in categories) &&
                (!errorsOnly || question.isError)
        }
    }

    val filteredQuestions: StateFlow<List<Question>> = combine(
        practiceBaseQuestions,
        _practiceOrder,
        _practiceOrderSeed,
    ) { filtered, order, seed ->
        PracticeQuestionOrderer.order(filtered, order, seed, _selectedBank.value)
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
    val errorQuestionsFiltered: StateFlow<List<Question>> = _selectedBank
        .flatMapLatest(repository::errorQuestionsByBank)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteQuestionsFiltered: StateFlow<List<Question>> = _selectedBank
        .flatMapLatest(repository::favoriteQuestionsByBank)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All distinct categories specific to the currently selected bank
    val allCategoriesFiltered: StateFlow<List<String>> = combine(
        currentBankQuestions, _selectedBank
    ) { questions, _ ->
        val cats = questions.map { it.category }.distinct().sorted()
        listOf("全部") + cats
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("全部"))

    // Filtered mock exam history belonging strictly to the selected bank
    val mockExamResultsFiltered: StateFlow<List<MockExamResult>> = _selectedBank
        .flatMapLatest(repository::mockExamResultsByBank)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyDaysFiltered: StateFlow<List<StudyDay>> = _selectedBank
        .flatMapLatest(repository::studyDaysByBank)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    fun setPracticeOrder(order: PracticeOrder) {
        if (_practiceOrder.value == order) return
        _practiceOrder.value = order
        preferences.edit().putString("practice_order", order.name).apply()
        if (order == PracticeOrder.RANDOM) reshufflePractice() else restartPracticeRound()
    }

    fun reshufflePractice() {
        val seed = System.nanoTime()
        _practiceOrderSeed.value = seed
        preferences.edit().putLong("practice_order_seed", seed).apply()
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
            "${_practiceOrder.value.name.lowercase()}_" +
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
                val parsed = withContext(Dispatchers.Default) {
                    QuestionImportPolicy.parseForBank(rawContent, targetBank)
                }
                if (parsed.isEmpty()) {
                    _importResultState.value = "未解析到有效题目，请检查文件或文本格式！"
                    return@launch
                }
                
                repository.insertQuestions(parsed)
                
                // Switch to the first imported bank
                selectBank(targetBank)

                _importResultState.value = "成功导入 ${parsed.size} 道题目至『$targetBank』！"
            } catch (e: Exception) {
                e.printStackTrace()
                _importResultState.value = "导入出错: ${e.localizedMessage}"
            }
        }
    }

    fun createBackup(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val content = withContext(Dispatchers.Default) { buildBackup() }
            onReady(content)
        }
    }

    private fun buildBackup(): String {
        return BackupCodec.encode(
            BackupPayload(
                questions = allQuestions.value,
                examResults = allMockExamResults.value,
                studyDays = allStudyDays.value,
                settings = BackupSettings(
                    themeMode = preferences.getString("theme_mode", "SYSTEM").orEmpty(),
                    fontScale = preferences.getFloat("font_scale", 1f),
                    dailyReminder = preferences.getBoolean("daily_reminder", true),
                    reminderHour = preferences.getInt("reminder_hour", 20),
                    reminderMinute = preferences.getInt("reminder_minute", 30),
                    customReminderMessage =
                        preferences.getString("custom_reminder_message", "").orEmpty(),
                    customBanks = _customBanks.value,
                ),
            )
        )
    }

    fun restoreBackup(rawContent: String) {
        viewModelScope.launch {
            try {
                val payload = withContext(Dispatchers.Default) { BackupCodec.decode(rawContent) }
                repository.restoreBackup(payload.questions, payload.examResults, payload.studyDays)
                val settings = payload.settings
                _customBanks.value = settings.customBanks
                preferences.edit()
                    .putString("theme_mode", settings.themeMode)
                    .putFloat("font_scale", settings.fontScale)
                    .putBoolean("daily_reminder", settings.dailyReminder)
                    .putInt("reminder_hour", settings.reminderHour)
                    .putInt("reminder_minute", settings.reminderMinute)
                    .putString("custom_reminder_message", settings.customReminderMessage)
                    .putStringSet("custom_banks", settings.customBanks)
                    .apply()
                ReminderScheduler.setEnabled(
                    getApplication<Application>(),
                    settings.dailyReminder,
                    settings.reminderHour,
                    settings.reminderMinute,
                )
                _importResultState.value =
                    "已恢复 ${payload.questions.size} 道题、${payload.examResults.size} 条考试记录和 ${payload.studyDays.size} 天学习记录"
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
        val available = currentBankQuestions.value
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
            val updatedQuestions = mutableListOf<Question>()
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
                    updatedQuestions += updated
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
            repository.saveExam(
                questions = updatedQuestions,
                result = examResult,
                studyDay = StudyDay(
                    dateKey = currentDateKey(),
                    bank = _selectedBank.value,
                    answeredCount = answers.values.count { it.isNotEmpty() },
                    correctCount = correctCount,
                    examCount = 1,
                ),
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
