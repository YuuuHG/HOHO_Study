package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.model.Question
import com.example.ui.screens.ReviewQuestionScreen
import com.example.ui.screens.ReviewContent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ReviewQuestionScreenTest {
    @get:Rule val compose = createComposeRule()
    private val questions = listOf(
        Question(id = 3, text = "第一道错题的完整题干", optionsRaw = "甲///乙", correctAnswer = "乙", explanation = "第一道错题的解析"),
        Question(id = 12, text = "第二道错题的完整题干", optionsRaw = "正确///错误", correctAnswer = "正确", explanation = "第二道错题的解析"),
    )

    @Test
    fun pendingSessionKeepsTheSameQueueAndAnswerAfterMasteryChanges() {
        val source = mutableStateOf(questions.map { it.copy(isError = true, errorCount = 1) })
        val submissions = mutableListOf<Int>()
        compose.setContent {
            MaterialTheme {
                ReviewContent(
                    bank = "示例题库", source = source.value,
                    onSubmit = { question, answers ->
                        submissions += question.id
                        source.value = source.value.map {
                            if (it.id == question.id) it.copy(isMastered = it.isAnswerCorrect(answers)) else it
                        }
                    },
                    onResetErrors = {}, onResetFavorites = {},
                )
            }
        }
        compose.onNodeWithText("按顺序回顾错题 · 2 道").performClick()
        compose.onNodeWithText("乙", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("回答正确").assertExists()
        compose.onNodeWithText("下一题").performClick()
        compose.onNodeWithText("第二道错题的完整题干").assertIsDisplayed()
        compose.onNodeWithText("上一题").performClick()
        compose.onNodeWithText("你的答案：B").assertExists()
        compose.onNodeWithContentDescription("返回复习列表").performClick()
        compose.onNodeWithText("按顺序回顾错题 · 1 道").assertExists()
        compose.onNodeWithText("已掌握").performClick()
        compose.onNodeWithText("第一道错题的完整题干").assertExists()
        compose.runOnIdle { assertEquals(listOf(3), submissions) }
    }

    @Test
    fun prioritySwitchAndResetConfirmationAreScopedToTheCurrentGroup() {
        val source = questions.mapIndexed { index, question ->
            question.copy(isError = true, errorCount = index + 1, isFavorite = index == 1)
        }
        var resets = 0
        var unfavorites = 0
        compose.setContent {
            MaterialTheme {
                ReviewContent("示例题库", source, { _, _ -> }, { resets++ }, { unfavorites++ })
            }
        }
        compose.onNodeWithText("高频优先").performClick()
        compose.onNodeWithText("按错次回顾错题 · 2 道").performClick()
        compose.onNodeWithText("第二道错题的完整题干").assertExists()
        compose.onNodeWithContentDescription("返回复习列表").performClick()
        compose.onNodeWithText("重置错题").performClick()
        compose.onNodeWithText("取消").performClick()
        compose.onNodeWithText("收藏").performClick()
        compose.onNodeWithText("按顺序回顾收藏 · 1 道").assertExists()
        compose.onNodeWithText("重置收藏").performClick()
        compose.runOnIdle { assertEquals(0, unfavorites) }
        compose.onNodeWithText("确认重置").performClick()
        compose.runOnIdle {
            assertEquals(1, unfavorites)
            assertEquals(0, resets)
        }
    }

    @Test
    fun canRevealFullAnswerAndNavigateWithoutPracticeSubmission() {
        var backCount = 0
        compose.setContent {
            var index by remember { mutableIntStateOf(0) }
            MaterialTheme {
                key(questions[index].id) {
                    ReviewQuestionScreen(
                        question = questions[index], index = index, total = questions.size,
                        title = "错题回顾", onBack = { backCount++ },
                        onPrevious = { index-- }, onNext = { index++ },
                        onSubmit = {},
                    )
                }
            }
        }
        compose.onNodeWithText("上一题").assertIsNotEnabled()
        compose.onNodeWithText("第一道错题的完整题干").assertIsDisplayed()
        compose.onNodeWithText("第一道错题的解析").assertDoesNotExist()
        compose.onNodeWithText("查看答案与解析").performClick()
        compose.onNodeWithText("B. 乙").assertExists()
        compose.onNodeWithText("第一道错题的解析").assertExists()
        compose.onNodeWithText("下一题").performClick()
        compose.onNodeWithText("第二道错题的完整题干").assertIsDisplayed()
        compose.onNodeWithText("查看答案与解析").assertIsDisplayed()
        compose.onNodeWithText("上一题").assertIsEnabled()
        compose.onNodeWithText("完成回顾").performClick()
        compose.runOnIdle { assertEquals(1, backCount) }
        compose.onNodeWithContentDescription("返回复习列表").performClick()
        compose.runOnIdle { assertEquals(2, backCount) }
    }

    @Test
    fun singleChoiceSubmitsOnceAndShowsFeedback() {
        val submissions = mutableListOf<List<String>>()
        compose.setContent {
            MaterialTheme {
                ReviewQuestionScreen(questions[0], 0, 1, "错题回顾", {}, {}, {}, { submissions.add(it) })
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("乙"))
        compose.onNodeWithText("乙", useUnmergedTree = true).performClick()
        compose.onNodeWithText("回答正确").assertExists()
        compose.onNodeWithText("你的答案：B").assertExists()
        compose.onNodeWithText("再试一次").performScrollTo().performClick()
        compose.onNodeWithText("你的答案：B").assertDoesNotExist()
        compose.onNodeWithText("甲", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("回答错误").assertExists()
        compose.runOnIdle { assertEquals(listOf(listOf("乙")), submissions) }
    }

    @Test
    fun multipleChoiceRequiresConfirmationAndKeepsAllSelections() {
        val submissions = mutableListOf<List<String>>()
        val multiple = questions[0].copy(type = "multiple", optionsRaw = "甲///乙///丙", correctAnswer = "AC")
        compose.setContent {
            MaterialTheme {
                ReviewQuestionScreen(multiple, 0, 1, "错题回顾", {}, {}, {}, { submissions.add(it) })
            }
        }
        compose.onNodeWithText("确认答案").assertIsNotEnabled()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("甲"))
        compose.onNodeWithText("甲", useUnmergedTree = true).performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("丙"))
        compose.onNodeWithText("丙", useUnmergedTree = true).performClick()
        compose.runOnIdle { assertEquals(0, submissions.size) }
        compose.onNodeWithText("确认答案").performClick()
        compose.onNodeWithText("回答正确").assertExists()
        compose.runOnIdle { assertEquals(listOf(listOf("甲", "丙")), submissions) }
    }

    @Test
    fun incorrectJudgmentShowsFeedback() {
        val submissions = mutableListOf<List<String>>()
        compose.setContent {
            MaterialTheme {
                ReviewQuestionScreen(questions[1].copy(type = "true_false"), 0, 1, "错题回顾", {}, {}, {}, { submissions.add(it) })
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("错误"))
        compose.onNodeWithText("错误", useUnmergedTree = true).performClick()
        compose.onNodeWithText("回答错误").assertExists()
        compose.runOnIdle { assertEquals(listOf(listOf("错误")), submissions) }
    }

    @Test
    fun previewedAnswerDoesNotUpdateMastery() {
        val submissions = mutableListOf<List<String>>()
        compose.setContent {
            MaterialTheme {
                ReviewQuestionScreen(questions[0], 0, 1, "错题回顾", {}, {}, {}, { submissions.add(it) })
            }
        }
        compose.onNodeWithText("查看答案与解析").performClick()
        compose.onNodeWithText("收起答案与解析").performClick()
        compose.onNodeWithText("乙", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("回答正确").assertExists()
        compose.runOnIdle { assertEquals(0, submissions.size) }
    }
}
