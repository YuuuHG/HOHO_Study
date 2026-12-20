package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.backup.BackupCodec
import com.example.data.backup.BackupSettings
import com.example.data.importer.QuestionImportPolicy
import com.example.data.model.DEFAULT_BANK
import com.example.data.model.ExamQuestionSnapshot
import com.example.data.model.ExamSnapshotCodec
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.StudyDay
import com.example.data.repository.QuestionRepository
import com.example.domain.ExamPlan
import com.example.domain.PracticeQuestionOrderer
import com.example.domain.PracticeOrder
import com.example.reminder.ReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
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
        MutableStateFlow(preferences.getString("selected_bank", DEFAULT_BANK) ?: DEFAULT_BANK)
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
        preferences.getLong("practice_order_seed", System.currentTimeMillis()).also {
            if (!preferences.contains("practice_order_seed")) preferences.edit().putLong("practice_order_seed", it).apply()
        }
    )
    private val roundStore = com.example.domain.PracticeRoundStore(preferences)
    private val _practiceRoundGeneration = MutableStateFlow(roundStore.generation())
    val practiceRoundGeneration = _practiceRoundGeneration.asStateFlow()
    fun shouldRestorePracticeAnswer(question: Question): Boolean = roundStore.shouldRestore(question.bank, question.id)

    private fun beginPracticeRound() {
        _practiceRoundGeneration.value = roundStore.restart(_selectedBank.value)
    }

    // Database Flows
    val allBanks: StateFlow<List<String>>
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

    private val examPlans = mutableMapOf<String, ExamPlan>()
    fun lastExamPlan(bank: String): ExamPlan? = examPlans[bank]
    var activeExamPlan: ExamPlan? = null
        private set
    private val _examSnapshots = MutableStateFlow<List<ExamQuestionSnapshot>>(emptyList())
    val examSnapshots = _examSnapshots.asStateFlow()
    private val _savingExam = MutableStateFlow(false)
    val savingExam = _savingExam.asStateFlow()
    private val _examSaveFailed = MutableStateFlow(false)
    val examSaveFailed = _examSaveFailed.asStateFlow()
    private var examTimerJob: Job? = null

    init {
        val database = AppDatabase.getDatabase(application)
        repository = QuestionRepository(database.questionDao())

        // Initialize streams

        allBanks = combine(repository.allBanks, _customBanks) { stored, custom ->
            (stored + custom).distinct().sorted().ifEmpty { listOf(DEFAULT_BANK) }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            listOf(_selectedBank.value),
        )


        allStudyDays = repository.studyDays
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        // Older installs could have local questions without a selected_bank preference.
        // Keep their data and filters; never populate a new database with example questions.
        val initialBank = _selectedBank.value
        viewModelScope.launch {
            val stored = repository.allBanks.first()
            val banks = stored + _customBanks.value
            if (_selectedBank.value == initialBank && initialBank !in banks) {
                val restored = banks.firstOrNull() ?: DEFAULT_BANK
                _selectedBank.value = restored
                preferences.edit().putString("selected_bank", restored).apply()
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
        val bank = filtered.firstOrNull()?.bank ?: _selectedBank.value
        PracticeQuestionOrderer.order(filtered, order, seed, roundStore.shuffleIdentity(bank))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            filteredQuestions.collect { questions ->
                if (questions.isEmpty()) {
                    _currentPracticeIndex.value = 0
                    return@collect
                }
                if (questions.first().bank != _selectedBank.value) return@collect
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
        if (_examState.value == ExamState.IN_PROGRESS && tab != QuizTab.EXAM) return
        _currentTab.value = tab
        preferences.edit().putString("current_tab", tab.name).apply()
    }

    fun selectBank(bank: String) {
        if (_examState.value == ExamState.IN_PROGRESS || bank.isBlank()) return
        _selectedBank.value = bank
        preferences.edit().putString("selected_bank", bank).apply()
        _selectedCategories.value = emptySet()
        _practiceErrorsOnly.value = false
        preferences.edit().putBoolean("practice_errors_only", false).apply()
        _currentPracticeIndex.value = 0
    }

    private var renamingBank = false

    fun renameBank(source: String, name: String, onFinished: (String?) -> Unit) {
        val target = name.trim()
        if (renamingBank || _examState.value == ExamState.IN_PROGRESS || source != _selectedBank.value) {
            onFinished("题库状态已变化，请重新选择")
            return
        }
        if (target.isBlank() || target == source || target in allBanks.value || target in _customBanks.value) {
            onFinished("请使用其他题库名称")
            return
        }
        renamingBank = true
        viewModelScope.launch {
            val failure = try {
                if (repository.renameBank(source, target)) {
                    val banks = _customBanks.value - source + target
                    val editor = preferences.edit().putStringSet("custom_banks", banks)
                    roundStore.moveBank(source, target, editor)
                    practiceIndexMap.remove(source)?.let { practiceIndexMap[target] = it }
                    examPlans.remove(source)?.let { examPlans[target] = it.copy(bank = target) }
                    if (activeExamPlan?.bank == source) activeExamPlan = activeExamPlan?.copy(bank = target)
                    _customBanks.value = banks
                    if (_selectedBank.value == source) {
                        editor.putString("selected_bank", target)
                        _selectedBank.value = target
                    }
                    editor.apply()
                    null
                } else "该名称下已有学习记录，请换一个名称"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                "保存失败，请重试"
            } finally {
                renamingBank = false
            }
            onFinished(failure)
        }
    }

    fun createBank(name: String, onFinished: (String?) -> Unit = {}) {
        val cleanName = name.trim()
        viewModelScope.launch {
            // The picker flow can still hold its initial list when Settings first opens.
            val failure = try {
                when {
                    cleanName.isEmpty() -> "请输入题库名称"
                    cleanName in repository.allBanks.first() || cleanName in _customBanks.value ->
                        "已有同名题库，请换一个名称"
                    renamingBank || _examState.value == ExamState.IN_PROGRESS -> "题库状态已变化，请重试"
                    else -> {
                        val updated = _customBanks.value + cleanName
                        _customBanks.value = updated
                        preferences.edit().putStringSet("custom_banks", updated).apply()
                        selectBank(cleanName)
                        null
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                "创建失败，请重试"
            }
            onFinished(failure)
        }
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
        beginPracticeRound()
        preferences.edit().remove(practiceQuestionKey()).apply()
        _currentPracticeIndex.value = 0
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
        beginPracticeRound()
        _currentPracticeIndex.value = 0
        practiceIndexMap[_selectedBank.value] = 0
        filteredQuestions.value.firstOrNull()?.let {
            preferences.edit().putInt(practiceQuestionKey(), it.id).apply()
        }
    }

    fun submitReviewAnswer(question: Question, selectedAnswers: List<String>) {
        if (!com.example.domain.ReviewQuestions.canGrade(question) || selectedAnswers.isEmpty()) return
        viewModelScope.launch {
            repository.recordReview(question, currentDateKey(), question.isAnswerCorrect(selectedAnswers))
        }
    }

    fun submitPracticeAnswer(question: Question, selectedAnswers: List<String>) {
        val submissionRound = roundStore.generation()
        val isCorrect = question.isAnswerCorrect(selectedAnswers)
        val selectedAnswerJoined = selectedAnswers.joinToString("///")
        val updated = question.copy(
            answeredCount = question.answeredCount + 1,
            correctCount = question.correctCount + if (isCorrect) 1 else 0,
            userSelectedAnswer = selectedAnswerJoined,
            isLastAnswerCorrect = isCorrect,
            isError = question.isError || !isCorrect,
            isMastered = question.isError && isCorrect,
            errorCount = question.errorCount + if (isCorrect) 0 else 1,
            timestamp = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.recordPractice(updated, currentDateKey(), isCorrect)
            if (roundStore.generation() == submissionRound) roundStore.answered(question.bank, question.id)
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
            
            selectBank((repository.allBanks.first() + updatedCustom).firstOrNull() ?: DEFAULT_BANK)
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
                
                // A slow import must not override a later choice made from another tab.
                if (targetBank != _selectedBank.value && targetBank !in _customBanks.value &&
                    targetBank !in repository.allBanks.first()
                ) {
                    _importResultState.value = "目标题库已更改，请重新选择后导入。"
                    return@launch
                }
                repository.insertQuestions(parsed)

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
            if (content == null) {
                _importResultState.value = "暂无题目可备份，请先导入题目。"
            } else {
                onReady(content)
            }
        }
    }

    private suspend fun buildBackup(): String? {
        val settings = BackupSettings(
            themeMode = preferences.getString("theme_mode", "SYSTEM").orEmpty(),
            fontScale = preferences.getFloat("font_scale", 1f),
            dailyReminder = preferences.getBoolean("daily_reminder", true),
            reminderHour = preferences.getInt("reminder_hour", 20),
            reminderMinute = preferences.getInt("reminder_minute", 30),
            customReminderMessage = preferences.getString("custom_reminder_message", "").orEmpty(),
            customBanks = _customBanks.value,
        )
        val payload = repository.readBackup(settings)
        return if (payload.questions.isEmpty()) null else BackupCodec.encode(payload)
    }

    fun restoreBackup(rawContent: String) {
        viewModelScope.launch {
            try {
                val payload = withContext(Dispatchers.Default) { BackupCodec.decode(rawContent) }
                repository.restoreBackup(payload.questions, payload.examResults, payload.studyDays)
                val settings = payload.settings
                _customBanks.value = settings.customBanks
                val restoredBanks = payload.questions.map { it.bank }.toSet() + settings.customBanks
                if (_selectedBank.value !in restoredBanks) {
                    selectBank(restoredBanks.firstOrNull() ?: DEFAULT_BANK)
                }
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

    fun startMockExam(plan: ExamPlan): Boolean {
        if (_examState.value != ExamState.IDLE || plan.bank != _selectedBank.value) return false
        val questions = plan.draw(currentBankQuestions.value)
        if (questions.isEmpty()) return false

        examPlans[plan.bank] = plan
        activeExamPlan = plan
        _examQuestions.value = questions
        _examAnswers.value = emptyMap()
        _examSaveFailed.value = false
        _examTimeLeftSeconds.value = plan.minutes * 60
        _examState.value = ExamState.IN_PROGRESS

        // A monotonic deadline counts time spent with the screen off too.
        val deadline = SystemClock.elapsedRealtime() + plan.minutes * 60_000L
        examTimerJob?.cancel()
        examTimerJob = viewModelScope.launch {
            while (_examState.value == ExamState.IN_PROGRESS) {
                val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0)
                _examTimeLeftSeconds.value = ((remaining + 999) / 1000).toInt()
                if (remaining == 0L) {
                    submitMockExam()
                    break
                }
                delay(minOf(1000L, remaining))
            }
        }
        return true
    }

    fun selectExamAnswer(question: Question, option: String) {
        if (_examState.value != ExamState.IN_PROGRESS || _savingExam.value || _examSaveFailed.value) return
        val answers = _examAnswers.value
        val selection = answers[question.id].orEmpty()
        val updated = when {
            question.type != "multiple" -> listOf(option)
            option in selection -> selection - option
            else -> selection + option
        }
        _examAnswers.value = answers + (question.id to updated)
    }

    fun submitMockExam() {
        val plan = activeExamPlan ?: return
        if (_examState.value != ExamState.IN_PROGRESS || !_savingExam.compareAndSet(false, true)) return
        examTimerJob?.cancel()
        _examSaveFailed.value = false
        val questions = _examQuestions.value
        val answers = _examAnswers.value
        val day = currentDateKey()
        val duration = plan.minutes * 60 - _examTimeLeftSeconds.value
        val submittedAt = System.currentTimeMillis()
        viewModelScope.launch {
            try {
                val snapshots = withContext(Dispatchers.Default) {
                    val graded = plan.grade(questions, answers)
                    val updates = questions.mapIndexedNotNull { index, question ->
                        val snapshot = graded[index]
                        if (snapshot.selectedAnswers.isEmpty()) return@mapIndexedNotNull null
                        val correct = snapshot.isCorrect
                        question.copy(
                            answeredCount = question.answeredCount + 1,
                            correctCount = question.correctCount + if (correct) 1 else 0,
                            // Exam answers live in the snapshot, never in the practice draft.
                            isError = question.isError || !correct,
                            isMastered = question.isError && correct,
                            errorCount = question.errorCount + if (correct) 0 else 1,
                            timestamp = submittedAt,
                        )
                    }
                    val correctCount = graded.count { it.isCorrect }
                    repository.saveExam(
                        questions = updates,
                        result = MockExamResult(
                            date = submittedAt, totalQuestions = questions.size,
                            correctAnswers = correctCount, durationSeconds = duration,
                            bank = plan.bank, detailsJson = ExamSnapshotCodec.encode(graded),
                        ),
                        studyDay = StudyDay(
                            dateKey = day, bank = plan.bank, answeredCount = updates.size,
                            correctCount = correctCount, examCount = 1,
                        ),
                    )
                    graded
                }
                _examSnapshots.value = snapshots
                _examState.value = ExamState.FINISHED
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _examSaveFailed.value = true
            } finally {
                _savingExam.value = false
            }
        }
    }

    fun quitMockExam() {
        if (_savingExam.value) return
        examTimerJob?.cancel()
        _examState.value = ExamState.IDLE
        activeExamPlan = null
        _examQuestions.value = emptyList()
        _examAnswers.value = emptyMap()
        _examSnapshots.value = emptyList()
        _examSaveFailed.value = false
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
