package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.domain.ExamPlan
import com.example.domain.ExamType
import com.example.ui.screens.ExamSetupForm
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ExamSetupScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun countsAcceptSingleStepsAndManualEntryAndDisabledTypesRetainDrafts() {
        var paper: ExamPlan? = null
        compose.setContent {
            MaterialTheme {
                ExamSetupForm("综合", mapOf("single" to 100, "true_false" to 80, "multiple" to 20), null) {
                    paper = it
                    true
                }
            }
        }
        compose.onNodeWithText("共 120 题 · 总分 100 分").assertExists()
        compose.onNodeWithContentDescription("增加单选题题量").performScrollTo().performClick()
        compose.onNodeWithText("共 121 题 · 总分 100.8 分").assertExists()
        compose.onNodeWithContentDescription("减少单选题题量").performClick()
        compose.onNodeWithContentDescription("单选题题量").performTextReplacement("7")
        compose.onNodeWithContentDescription("单选题每题分值").performTextReplacement("1.25")
        compose.onNodeWithText("单选题").performClick()
        compose.onNodeWithText("共 70 题 · 总分 60 分").assertExists()
        compose.onNodeWithText("单选题").performClick()
        compose.onNodeWithText("共 77 题 · 总分 68.75 分").assertExists()
        compose.onNodeWithContentDescription("判断题题量").performTextReplacement("0")
        compose.onNodeWithText("多选题").performScrollTo().performClick()
        compose.onNodeWithText("共 7 题 · 总分 8.75 分").assertExists()
        compose.onNodeWithContentDescription("考试时长").performScrollTo().performTextReplacement("23")
        compose.onNodeWithText("开始考试").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(7, paper?.count)
            assertEquals(23, paper?.minutes)
            assertEquals(ExamType.SINGLE, paper?.sections?.single()?.type)
        }
    }

    @Test
    fun preventsEmptyPaperAndOutOfStockRequests() {
        compose.setContent {
            MaterialTheme {
                ExamSetupForm("仅判断题", mapOf("true_false" to 3), null) { error("不应开考") }
            }
        }
        compose.onNodeWithContentDescription("多选题题量").assertIsNotEnabled()
        compose.onNodeWithContentDescription("增加判断题题量").assertIsNotEnabled()
        compose.onNodeWithContentDescription("判断题题量").performScrollTo().performTextReplacement("4")
        compose.onNodeWithText("开始考试").assertIsNotEnabled()
        compose.onNodeWithText("判断题可输入 0～3 题").assertExists()
        compose.onNodeWithContentDescription("判断题题量").performTextReplacement("0")
        compose.onNodeWithText("开始考试").assertIsNotEnabled()
        compose.onNodeWithContentDescription("判断题题量").performTextReplacement("1")
        compose.onNodeWithContentDescription("判断题每题分值").performTextReplacement("0")
        compose.onNodeWithText("开始考试").assertIsNotEnabled()
        compose.onNodeWithContentDescription("判断题每题分值").performTextReplacement("2")
        compose.onNodeWithText("开始考试").assertIsEnabled()
    }
}
