package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.model.ExamQuestionSnapshot
import com.example.data.model.Question
import com.example.ui.screens.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "zh-rCN-w360dp-h720dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExplanationTest {
    @get:Rule val compose = createComposeRule()
    private val longText = (1..18).joinToString("\n") { "第 $it 行：逐行对照题意与答案。" } + "末尾。"
    private val question = Question(
        id = 1, text = "示例题", optionsRaw = "甲///乙", correctAnswer = "乙", explanation = longText,
    )

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(
                LocalHohoMotion provides MotionPolicy(requested = false),
                LocalDensity provides Density(LocalDensity.current.density, 1.4f),
            ) {
                MaterialTheme { Box(Modifier.size(280.dp, 540.dp)) { content() } }
            }
        }
    }

    private fun practice(text: String) = show {
        QuestionPracticeContent(
            roundKey = 0, question = question.copy(explanation = text), index = 0, total = 2,
            onPrevious = {}, onNext = {}, onSubmit = {}, onFavorite = {}, onUpdate = {}, onDelete = {},
        )
    }

    // A clipped Text still exposes the entire original string to accessibility services.
    private fun SemanticsNodeInteraction.assertAllLinesLaidOut() {
        val results = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val layout = results.single()
        assertTrue(layout.lineCount >= 18)
        assertFalse(
            "Layout ${layout.size}, paragraph ${layout.multiParagraph.width} × ${layout.multiParagraph.height}",
            layout.hasVisualOverflow,
        )
        assertFalse(layout.isLineEllipsized(layout.lineCount - 1))
        assertEquals(longText.length, layout.getLineEnd(layout.lineCount - 1))
    }

    private fun checkLongExplanation() {
        compose.onNodeWithText(longText).assertAllLinesLaidOut()
        compose.onNodeWithText("完整解析").performScrollTo().assertIsDisplayed().performClick()
        compose.onNode(hasText(longText) and hasAnyAncestor(isDialog())).assertAllLinesLaidOut()
        compose.onNodeWithText("知道了").performClick()
        compose.onNodeWithText("完整解析").assertExists()
    }

    @Test fun narrowPracticeReadsToTheLastLineAndKeepsNavigationVisible() {
        practice(longText)
        compose.onNodeWithText("甲", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("回答错误 · 正确答案 B").performScrollTo().assertIsDisplayed()
        checkLongExplanation()
        val scroll = compose.onNode(hasScrollAction())
        scroll.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 100_000f) }
        val range = scroll.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        compose.runOnIdle {
            assertTrue(range.maxValue() > 0f)
            assertEquals(range.maxValue(), range.value(), 1f)
        }
        compose.onNodeWithText(longText).assertIsDisplayed()
        compose.onNodeWithText("下一题").assertIsDisplayed()
    }

    @Test fun shortAnswerStillOffersTheFullTextDialog() {
        practice("短解析。")
        compose.onNodeWithText("完整解析").assertDoesNotExist()
        compose.onNodeWithText("乙", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("短解析。").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("完整解析").performScrollTo().performClick()
        compose.onNode(hasText("短解析。") and hasAnyAncestor(isDialog())).assertIsDisplayed()
    }

    @Test fun missingTextDoesNotOpenAnEmptyDialog() {
        practice("  ")
        compose.onNodeWithText("乙", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("这道题暂时没有解析。").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("完整解析").assertDoesNotExist()
        compose.onNodeWithContentDescription("重新作答").performScrollTo().performClick()
        compose.onNodeWithText("这道题暂时没有解析。").assertDoesNotExist()
    }

    @Test fun reviewOnlyShowsExplanationAfterReveal() {
        show { ReviewQuestionScreen(question, 0, 1, "错题回顾", {}, {}, {}, {}) }
        compose.onNodeWithText("完整解析").assertDoesNotExist()
        compose.onNodeWithText("查看答案与解析").performClick()
        checkLongExplanation()
    }

    @Test fun examReviewUsesTheSavedExplanationInBothPlaces() {
        show {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ExamSnapshotCard(0, ExamQuestionSnapshot(
                    question.id, question.text, question.getOptionsList(), question.correctAnswer,
                    longText, question.category, question.type, listOf("甲"), false,
                ))
            }
        }
        checkLongExplanation()
    }
}
