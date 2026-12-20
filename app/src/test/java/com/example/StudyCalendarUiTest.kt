package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.StudyDay
import com.example.ui.screens.MonthlyStudyCalendar
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w360dp-h800dp")
class StudyCalendarUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun chooseDateAndBankThenReturnToToday() {
        val banks = listOf("示例题库", "阅读练习", "其他")
        val records = listOf(
            StudyDay("2026-12-19", banks[0], 12),
            StudyDay("2026-12-19", banks[1], 5),
            StudyDay("2026-12-08", banks[0], 3),
            StudyDay("2026-12-08", banks[1], 7),
        )
        val selected = mutableStateOf(banks[0])
        val names = mutableStateOf(banks)
        compose.setContent {
            MaterialTheme {
                MonthlyStudyCalendar(records, names.value, "2026-12-19", selected.value) { selected.value = it }
            }
        }
        compose.onNodeWithText("共 17 题").assertExists()
        compose.onNodeWithText("0 题").assertExists()
        compose.onNodeWithContentDescription("20日，作答 0 题").assertIsNotEnabled()
        compose.onNodeWithContentDescription("8日，作答 3 题").performClick().assertIsSelected()
        compose.onNodeWithText("共 10 题").assertExists()
        compose.onNodeWithContentDescription("筛选日历题库").performClick()
        compose.onNodeWithText("全部题库").performClick()
        compose.onNodeWithContentDescription("8日，作答 10 题").assertIsSelected()
        compose.onNodeWithContentDescription("筛选日历题库").performClick()
        compose.onNode(hasText(banks[1]) and hasClickAction()).performClick()
        compose.onNodeWithContentDescription("8日，作答 7 题").assertIsSelected()
        compose.onNodeWithText("共 10 题").assertExists()
        compose.onNodeWithText(banks[0]).assertExists()
        compose.onNodeWithContentDescription("上个月").performClick()
        compose.onNodeWithText("2026 年 11 月").assertExists()
        compose.onNodeWithText("今天").performClick()
        compose.onNodeWithText("共 17 题").assertExists()
        compose.onNodeWithContentDescription("下个月").assertIsNotEnabled()
        compose.runOnIdle {
            org.junit.Assert.assertEquals(banks[1], selected.value)
            selected.value = banks[0]
            names.value = banks.dropLast(1) + listOf("其他（已改名）", "电工题库")
        }
        compose.onNodeWithContentDescription("今天，19日，作答 12 题").assertIsSelected()
        compose.onNodeWithText("其他").assertDoesNotExist()
        compose.onNodeWithText("其他（已改名）").assertExists()
        compose.onNodeWithText("电工题库").assertExists()
    }
}
