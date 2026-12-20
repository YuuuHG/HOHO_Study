package com.example

import android.app.Application
import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.model.DEFAULT_BANK
import com.example.data.model.Question
import com.example.ui.viewmodel.QuizTab
import com.example.ui.viewmodel.QuizViewModel
import java.util.concurrent.Executors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class BankSelectionTest {
    private fun withFreshStorage(check: suspend (Application, AppDatabase) -> Unit) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = app.getSharedPreferences("hoho_preferences", Context.MODE_PRIVATE)
        val instance = AppDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        val previous = instance.get(null)
        val database = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
        Executors.newSingleThreadExecutor().asCoroutineDispatcher().use { main ->
            Dispatchers.setMain(main)
            try {
                instance.set(null, database)
                prefs.edit().clear().commit()
                runBlocking(main) {
                    withTimeout(15_000) { check(app, database) }
                }
            } finally {
                Dispatchers.resetMain()
                instance.set(null, previous)
                database.close()
                prefs.edit().clear().commit()
            }
        }
    }

    private suspend fun Application.withQuiz(block: suspend (QuizViewModel) -> Unit) {
        val vm = QuizViewModel(this)
        try {
            block(vm)
        } finally {
            vm.viewModelScope.coroutineContext.job.cancelAndJoin()
        }
    }

    @Test fun packagedAssetsContainNoQuestionFilesOrDatabases() {
        val assets = ApplicationProvider.getApplicationContext<Application>().assets
        val extensions = setOf("json", "db", "sqlite", "sqlite3", "txt", "md", "csv", "xlsx")
        val questionFiles = assets.list("").orEmpty().filter {
            it.substringAfterLast('.', "").lowercase() in extensions
        }
        assertEquals(emptyList<String>(), questionFiles)
    }

    @Test fun firstLaunchIsEmptyAndDefaultBankCanReceiveJson() = withFreshStorage { app, database ->
        val dao = database.questionDao()
        app.withQuiz { vm ->
            assertEquals(DEFAULT_BANK, vm.selectedBank.value)
            assertEquals(listOf(DEFAULT_BANK), vm.allBanks.first())
            vm.createBackup { error("Empty backup should not open a file picker") }
            assertEquals("暂无题目可备份，请先导入题目。", vm.importResultState.first { it != null })
            assertEquals(0, dao.readBackupQuestions().size)
            vm.clearImportResult()
            vm.importQuestions("""[{"text":"测试","bank":"外部","options":["甲","乙"],"correctAnswer":"A"}]""", DEFAULT_BANK)
            assertEquals("成功导入 1 道题目至『我的题库』！", vm.importResultState.first { it != null })
            assertEquals(DEFAULT_BANK, dao.readBackupQuestions().single().bank)
        }
        app.withQuiz { vm ->
            assertEquals("测试", vm.filteredQuestions.first { it.isNotEmpty() }.single().text)
        }
    }

    @Test fun customBankReplacesPlaceholderAndAcceptsTextAndMarkdown() = withFreshStorage { app, database ->
        app.withQuiz { vm ->
            val result = CompletableDeferred<String?>()
            vm.createBank(" 自建 ") { result.complete(it) }
            assertNull(result.await())
            assertEquals("自建", vm.selectedBank.value)
            assertEquals(listOf("自建"), vm.allBanks.first { "自建" in it })
            listOf(
                "1. [单选题] 测试一\nA. 甲\nB. 乙\n答案：A",
                "### 1. [多选题] 测试二\n- A. 甲\n- B. 乙\n- C. 丙\n答案：AC",
            ).forEach { sample ->
                vm.clearImportResult()
                vm.importQuestions(sample, vm.selectedBank.value)
                assertEquals("成功导入 1 道题目至『自建』！", vm.importResultState.first { it != null })
            }
            val rows = database.questionDao().readBackupQuestions()
            assertEquals(listOf("自建", "自建"), rows.map { it.bank })
            assertEquals(listOf("甲", "AC"), rows.map { it.correctAnswer })
        }
    }

    @Test fun existingRecordsWithoutSavedSelectionSurviveUpgradeAndRestart() = withFreshStorage { app, database ->
        val dao = database.questionDao()
        val local = Question(id = 8, bank = "旧题库", text = "本地内容", optionsRaw = "甲///乙",
            correctAnswer = "甲", isError = true, errorCount = 2, answeredCount = 3, isFavorite = true)
        dao.insertQuestion(local)
        dao.recordStudy("2026-12-10", local.bank, 3, 1, 0)
        repeat(2) {
            app.withQuiz { vm ->
                vm.selectedBank.first { it == local.bank }
                assertEquals(local, vm.filteredQuestions.first { it.isNotEmpty() }.single())
                assertEquals(listOf(local), dao.readBackupQuestions())
                assertEquals(3, vm.studyDaysFiltered.first { it.isNotEmpty() }.single().answeredCount)
            }
        }
    }

    @Test fun sharedSelectionAndRenamedRandomCursorSurviveRecreation() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = app.getSharedPreferences("hoho_preferences", Context.MODE_PRIVATE)
        val instance = AppDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        val previous = instance.get(null)
        val database = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
        Executors.newSingleThreadExecutor().asCoroutineDispatcher().use { main ->
            Dispatchers.setMain(main)
            try {
                instance.set(null, database)
                prefs.edit().putString("selected_bank", "古诗")
                    .putString("practice_order", "RANDOM")
                    .putLong("practice_order_seed", 45L)
                    .commit()
                runBlocking(main) {
                    val dao = database.questionDao()
                    dao.insertQuestions((1..6).map {
                        Question(id = it, bank = if (it < 6) "古诗" else "电工", text = "练习 $it",
                            optionsRaw = "甲///乙", correctAnswer = "甲")
                    })
                    dao.recordStudy("2026-12-20", "古诗", 4, 3, 0)
                    val vm = QuizViewModel(app)
                    val original = try {
                        withTimeout(15_000) {
                            vm.selectTab(QuizTab.PRACTICE)
                            val order = vm.filteredQuestions.first { it.size == 5 }.map { it.id }
                            vm.setPracticeIndex(2)
                            vm.selectBank("电工")
                            vm.selectTab(QuizTab.HOME)
                            assertEquals(6, vm.filteredQuestions.first { it.size == 1 }.single().id)
                            vm.selectTab(QuizTab.SETTINGS)
                            suspend fun create(name: String): String? {
                                val result = CompletableDeferred<String?>()
                                vm.createBank(name) { result.complete(it) }
                                return result.await()
                            }
                            // A duplicate stored bank must be rejected even before allBanks is collected.
                            assertEquals("已有同名题库，请换一个名称", create("  古诗 "))
                            assertEquals("电工", vm.selectedBank.value)
                            assertNull(create(" 新题库 "))
                            vm.allBanks.first { "新题库" in it }
                            vm.selectBank("古诗")
                            assertEquals("已有同名题库，请换一个名称", create("新题库"))
                            assertEquals("古诗", vm.selectedBank.value)
                            vm.importQuestions(
                                """[{"text":"测试题","options":["甲","乙"],"correctAnswer":"A"}]""",
                                "新题库",
                            )
                            assertEquals("成功导入 1 道题目至『新题库』！", vm.importResultState.first { it != null })
                            assertEquals(1, dao.getQuestionsCountByBank("新题库"))
                            assertEquals("古诗", vm.selectedBank.value)
                            vm.selectTab(QuizTab.PRACTICE)
                            vm.filteredQuestions.first { it.size == 5 }
                            vm.currentPracticeIndex.first { it == 2 }
                            val result = CompletableDeferred<String?>()
                            vm.renameBank("古诗", "唐诗") { result.complete(it) }
                            assertNull(result.await())
                            assertEquals("唐诗", vm.selectedBank.value)
                            assertEquals(order, vm.filteredQuestions.first { it.firstOrNull()?.bank == "唐诗" }.map { it.id })
                            order
                        }
                    } finally {
                        vm.viewModelScope.coroutineContext.job.cancelAndJoin()
                    }
                    val reopened = QuizViewModel(app)
                    try {
                        withTimeout(15_000) {
                            assertEquals("唐诗", reopened.selectedBank.value)
                            assertEquals(original, reopened.filteredQuestions.first { it.size == 5 }.map { it.id })
                            reopened.currentPracticeIndex.first { it == 2 }
                            assertEquals(4, reopened.studyDaysFiltered.first { it.isNotEmpty() }.single().answeredCount)
                            assertEquals(setOf("唐诗", "电工", "新题库"), reopened.allBanks.first { it.size == 3 }.toSet())
                        }
                    } finally {
                        reopened.viewModelScope.coroutineContext.job.cancelAndJoin()
                    }
                }
            } finally {
                Dispatchers.resetMain()
                instance.set(null, previous)
                database.close()
                prefs.edit().clear().commit()
            }
        }
    }
}
