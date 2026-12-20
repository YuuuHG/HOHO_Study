package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.model.Question
import com.example.data.model.StudyDay
import com.example.ui.screens.QuizAppScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.QuizViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Uses an isolated in-memory Room database. No user backup or bundled exam content is loaded. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "zh-rCN-w384dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MobileJourneyTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        if (System.getenv("HOHO_PROMO_CAPTURE") != "1") return
        compose.waitForIdle()
        compose.runOnIdle {
            val view = compose.activity.findViewById<android.view.View>(android.R.id.content)
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val folder = File("build/reports/mobile-journey").also { it.mkdirs() }
            File(folder, "$name.png").outputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            bitmap.recycle()
        }
    }

    private fun awaitText(label: String) {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(label, substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun click(label: String) {
        compose.onNodeWithText(label, useUnmergedTree = true).performClick()
    }

    @Test fun fromHomeToPracticeThenBuildExamAndReviewMistake() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        org.robolectric.Shadows.shadowOf(app).grantPermissions(
            "${app.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
        )
        val prefs = app.getSharedPreferences("hoho_preferences", Context.MODE_PRIVATE)
        val field = AppDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        val previous = field.get(null)
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
        val bank = "古诗词"
        val first = Question(id = 1, bank = bank, category = "唐诗",
            text = "“春眠不觉晓”出自哪首诗？", optionsRaw = "春晓///静夜思",
            correctAnswer = "春晓", explanation = "孟浩然写的是春日清晨的所见所闻。")
        val second = first.copy(id = 2, text = "“举头望明月”的下一句是什么？",
            optionsRaw = "明月松间照///低头思故乡", correctAnswer = "低头思故乡",
            explanation = "抬头望月，低头思乡。两个动作相互照应。")
        val rows = listOf(first,second) + (3..24).map { i ->
            when {
                i <= 12 -> first.copy(id = i, text = "《春晓》的作者是谁？", optionsRaw = "孟浩然///王维", correctAnswer = "孟浩然")
                i <= 20 -> first.copy(id = i, type = "true_false", text = "《静夜思》是李白的作品。", optionsRaw = "正确///错误", correctAnswer = "正确")
                else -> first.copy(id = i, type = "multiple", text = "哪些作者生活在唐代？", optionsRaw = "李白///王维///苏轼", correctAnswer = "AB")
            }
        }
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val days = listOf(12, 18, 0, 10, 14, 8).mapIndexed { ago, count ->
            val day = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -ago) }
            StudyDay(date.format(day.time), bank, count, (count * 5 / 6), if (ago == 3) 1 else 0)
        }
        prefs.edit().clear().putString("selected_bank", bank)
            .putBoolean("interface_motion", false)
            .commit()
        field.set(null, db)
        runBlocking {
            db.questionDao().insertQuestions(rows + first.copy(id = 25, bank = "成语积累", text = "成语小练习"))
            db.questionDao().insertStudyDays(days)
        }
        val vm = QuizViewModel(app)
        try {
            compose.setContent { MyApplicationTheme(false) { QuizAppScreen(ThemeMode.LIGHT, {}, vm) } }
            awaitText("继续学习")
            awaitText("12 题")
            capture("home")
            val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -1) }
            if (yesterday.get(Calendar.DAY_OF_MONTH) < Calendar.getInstance().get(Calendar.DAY_OF_MONTH)) {
                compose.onNodeWithContentDescription("${yesterday.get(Calendar.DAY_OF_MONTH)}日，作答 18 题")
                    .performClick()
                awaitText("共 18 题")
                capture("yesterday")
                click("今天")
                awaitText("共 12 题")
            }
            click("继续学习")
            awaitText(first.text)
            capture("practice")
            click("春晓")
            awaitText("回答正确")
            capture("correct")
            click("下一题")
            awaitText(second.text)
            click("明月松间照")
            awaitText("回答错误")
            capture("incorrect")
            click("考试")
            awaitText("模拟考试")
            capture("exam")
            compose.onNodeWithContentDescription("单选题题量").performTextReplacement("8")
            compose.onNodeWithContentDescription("单选题每题分值").performTextReplacement("2")
            compose.onNodeWithContentDescription("判断题每题分值").performTextReplacement("1")
            compose.onNodeWithContentDescription("多选题每题分值").performTextReplacement("4")
            compose.onNodeWithContentDescription("考试时长").performTextReplacement("30")
            compose.onNodeWithText("共 20 题 · 总分 40 分").assertExists()
            capture("exam-plan")
            click("复习")
            awaitText("按顺序回顾错题")
            capture("review")
            compose.onNodeWithText("按顺序回顾错题", substring = true).performClick()
            awaitText("错题回顾")
            click("低头思故乡")
            awaitText("已掌握。")
            capture("retried")
            compose.onNodeWithContentDescription("返回复习列表").performClick()
            click("已掌握")
            awaitText(second.text)
            capture("mastered")
            click("考试")
            click("开始考试")
            awaitText("提前交卷")
            capture("exam-running")
            compose.runOnIdle {
                val missed = vm.examQuestions.value.first { it.type == "multiple" }.id
                for (q in vm.examQuestions.value) {
                    if (q.type == "multiple") {
                        vm.selectExamAnswer(q, "李白")
                        if (q.id != missed) vm.selectExamAnswer(q, "王维")
                    } else vm.selectExamAnswer(q, q.correctAnswer)
                }
            }
            click("提前交卷")
            click("确认交卷")
            awaitText("考试结果")
            awaitText("36 / 40 分")
            capture("results")
            click("返回考试首页")
            click("练习")
            click(bank)
            awaitText("选择题库")
            click("成语积累")
            awaitText("成语小练习")
            click("首页")
            awaitText("成语积累")
            compose.onNodeWithText("第 1 / 1 题").assertExists()
            capture("other-home")
            click("选择题库")
            compose.onNode(hasText(bank) and hasClickAction()).performClick()
            click("练习")
            awaitText(second.text)
        } finally {
            vm.viewModelScope.cancel()
            field.set(null, previous)
            prefs.edit().clear().commit()
            db.close()
        }
    }
}
