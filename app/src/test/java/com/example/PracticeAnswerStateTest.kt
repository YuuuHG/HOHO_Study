package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.model.Question
import com.example.ui.screens.QuestionPracticeContent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PracticeAnswerStateTest {
    @get:Rule val compose = createComposeRule()
    private val first = Question(id = 1, text = "题目一", optionsRaw = "甲///乙", correctAnswer = "乙")

    private fun show(question: Question = first, restoreHistory: Boolean = true, submit: (List<String>) -> Unit = {}) {
        compose.setContent {
            var index by remember { mutableIntStateOf(0) }
            val holder = rememberSaveableStateHolder()
            MaterialTheme {
                holder.SaveableStateProvider(index) {
                    QuestionPracticeContent(
                        roundKey = 0, question = if (index == 0) question else first.copy(id = 2, text = "题目二"),
                        index = index, total = 2, onPrevious = { index = 0 }, onNext = { index = 1 },
                        onSubmit = submit, onFavorite = {}, onUpdate = {}, onDelete = {},
                        restoreHistory = restoreHistory,
                    )
                }
            }
        }
    }

    @Test
    fun submittedAnswerSurvivesNextAndPreviousWithoutSubmittingAgain() {
        var count = 0
        show(submit = { count++ })
        compose.onNodeWithText("乙", useUnmergedTree = true).performClick()
        compose.onNodeWithText("回答正确").assertExists()
        compose.onNodeWithText("下一题").performClick()
        compose.onNodeWithText("上一题").performClick()
        compose.onNodeWithText("回答正确").assertExists()
        compose.runOnIdle { assertEquals(1, count) }
    }

    @Test
    fun existingDatabaseAnswerRestoresAndCanBeRetried() {
        var count = 0
        show(first.copy(userSelectedAnswer = "乙", isLastAnswerCorrect = true), submit = { count++ })
        compose.onNodeWithText("回答正确").assertExists()
        compose.runOnIdle { assertEquals(0, count) }
        compose.onNodeWithContentDescription("重新作答").performClick()
        compose.onNodeWithText("回答正确").assertDoesNotExist()
        compose.onNodeWithText("甲", useUnmergedTree = true).performClick()
        compose.onNodeWithText("回答错误 · 正确答案 B").assertExists()
        compose.runOnIdle { assertEquals(1, count) }
    }

    @Test
    fun multipleChoiceDraftSurvivesNavigation() {
        val submissions = mutableListOf<List<String>>()
        show(first.copy(type = "multiple", correctAnswer = "AB"), submit = { submissions.add(it) })
        compose.onNodeWithText("甲", useUnmergedTree = true).performClick()
        compose.onNodeWithText("下一题").performClick()
        compose.onNodeWithText("上一题").performClick()
        compose.onNodeWithText("乙", useUnmergedTree = true).performClick()
        compose.onNodeWithText("确认答案").performClick()
        compose.onNodeWithText("回答正确").assertExists()
        compose.runOnIdle { assertEquals(listOf(listOf("甲", "乙")), submissions) }
    }

    @Test
    fun newRoundDoesNotLeakOldDatabaseAnswer() {
        show(first.copy(userSelectedAnswer = "乙", isLastAnswerCorrect = true), restoreHistory = false)
        compose.onNodeWithText("回答正确").assertDoesNotExist()
        compose.onNodeWithContentDescription("重新作答").assertDoesNotExist()
    }

    @Test
    fun longOptionsDoNotHideStemOrNavigation() {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(360.dp).height(600.dp)) {
                    QuestionPracticeContent(
                        roundKey = 0,
                        question = first.copy(text = "题干必须完整可见", type = "multiple",
                            optionsRaw = (1..5).joinToString("///") { "长选项$it：" + "这是一段需要完整阅读的长选项。".repeat(12) },
                            correctAnswer = "ABCDE"),
                        index = 0, total = 2, onPrevious = {}, onNext = {}, onSubmit = {},
                        onFavorite = {}, onUpdate = {}, onDelete = {},
                    )
                }
            }
        }
        compose.onNodeWithText("题干必须完整可见").assertIsDisplayed()
        compose.onNodeWithText("下一题").assertIsDisplayed()
        compose.onNodeWithText("上一题").assertIsDisplayed()
        compose.onNodeWithText("确认答案").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("下一题").assertIsDisplayed()
        compose.onNodeWithText("题干必须完整可见").performScrollTo().assertIsDisplayed()
    }

    private fun showLongQuestion(answered: Boolean) {
        val original = first.copy(
            text = "按以下步骤完成练习：\n① 阅读题干；② 比较下面五条描述；③ 选出符合要求的一项。",
            optionsRaw = (1..5).joinToString("///") { "描述 $it：" + "请完整阅读这段较长的选项内容。".repeat(4) },
            correctAnswer = "描述 2：" + "请完整阅读这段较长的选项内容。".repeat(4),
        )
        val question = if (answered) original.copy(
            userSelectedAnswer = original.getOptionsList().first(), isLastAnswerCorrect = false,
        ) else original
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(360.dp).height(600.dp)) {
                    QuestionPracticeContent(
                        roundKey = 0, question = question, index = 15, total = 24,
                        onPrevious = {}, onNext = {}, onSubmit = {}, onFavorite = {}, onUpdate = {}, onDelete = {},
                    )
                }
            }
        }
        compose.onNodeWithText(question.text).assertIsDisplayed()
        compose.onNodeWithText("下一题").assertIsDisplayed()
        compose.onNodeWithText(question.getOptionsList().last(), useUnmergedTree = true)
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("下一题").assertIsDisplayed()
        compose.onNodeWithText(question.text).performScrollTo().assertIsDisplayed()
    }

    @Test fun multilineStemRemainsVisibleAfterAnswer() = showLongQuestion(true)
    @Test fun fiveLongOptionsCannotCollapseQuestionStem() = showLongQuestion(false)
}
