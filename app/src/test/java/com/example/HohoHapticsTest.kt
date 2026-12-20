package com.example

import android.content.Context
import android.os.Vibrator
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Question
import com.example.ui.screens.*
import com.example.ui.viewmodel.QuizTab
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class HohoHapticsTest {
    @get:Rule val compose = createComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<Context>()
    private val prefs get() = app.getSharedPreferences("haptic_test", Context.MODE_PRIVATE)
    private val single = Question(id = 1, text = "题目", optionsRaw = "甲///乙", correctAnswer = "甲")
    private val multi = single.copy(type = "multiple", correctAnswer = "AB")
    private val events = mutableListOf<TouchCue>()
    private val feedback = HohoHaptics { cue, _ -> events.add(cue) }

    @Test fun choiceStrengthAndOffSurviveRecreation() {
        val saved = HohoHaptics(prefs)
        compose.setContent {
            CompositionLocalProvider(LocalHohoHaptics provides saved) {
                MaterialTheme { androidx.compose.foundation.layout.Column { VibrationPreference() } }
            }
        }
        compose.onNodeWithText("中").assertIsSelected()
        compose.onNodeWithText("强").performClick().assertIsSelected()
        compose.onNodeWithText("震动").assertIsOn().performClick().assertIsOff()
        compose.onNodeWithText("震动力度").assertDoesNotExist()
        val restored = HohoHaptics(prefs) { cue, _ -> events.add(cue) }
        assertFalse(restored.enabled)
        assertEquals(TouchStrength.STRONG, restored.strength)
        restored.tab()
        restored.answer(single, listOf("乙"))
        assertTrue(events.isEmpty())
        restored.toggle(true)
        restored.tab()
        assertEquals(listOf(TouchCue.TAB), events)
    }

    @Test fun manualTabChangeOnlyVibratesOnce() {
        compose.setContent {
            var tab by remember { mutableStateOf(QuizTab.HOME) }
            CompositionLocalProvider(LocalHohoHaptics provides feedback) {
                MaterialTheme { HohoTabBar(tab, { tab = it }, null) }
            }
        }
        compose.onNodeWithText("首页").performClick()
        compose.onNodeWithText("练习").performClick()
        compose.onNodeWithText("练习").performClick()
        compose.runOnIdle { assertEquals(listOf(TouchCue.TAB), events) }
    }

    @Test fun practiceDoesNotReplayHistoryAndWaitsForMultiConfirmation() {
        val restored = multi.copy(userSelectedAnswer = "乙", isLastAnswerCorrect = false)
        compose.setContent {
            CompositionLocalProvider(LocalHohoHaptics provides feedback) {
                MaterialTheme {
                    QuestionPracticeContent(roundKey = 0, question = restored, index = 0, total = 1,
                        onPrevious = {}, onNext = {}, onSubmit = {}, onFavorite = {}, onUpdate = {}, onDelete = {})
                }
            }
        }
        compose.onNodeWithContentDescription("重新作答").performClick()
        compose.onNodeWithText("甲", useUnmergedTree = true).performClick()
        compose.onNodeWithText("乙", useUnmergedTree = true).performClick()
        compose.runOnIdle { assertTrue(events.isEmpty()) }
        compose.onNodeWithText("确认答案").performClick()
        compose.runOnIdle { assertEquals(listOf(TouchCue.RIGHT), events) }
    }

    @Test fun reviewPreviewIsSilentAndRetryIsASeparateAnswer() {
        compose.setContent {
            CompositionLocalProvider(LocalHohoHaptics provides feedback) {
                MaterialTheme { ReviewQuestionScreen(single, 0, 1, "回顾", {}, {}, {}, {}) }
            }
        }
        compose.onNodeWithText("查看答案与解析").performClick()
        compose.onNodeWithText("收起答案与解析").performClick()
        compose.onNodeWithText("乙", useUnmergedTree = true).performScrollTo().performClick()
        compose.onNodeWithText("再试一次").performScrollTo().performClick()
        compose.onNodeWithText("甲", useUnmergedTree = true).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(TouchCue.WRONG, TouchCue.RIGHT), events) }
    }

    @Test fun examOnlyGradesNewCommittedSelections() {
        val a = listOf("甲")
        val b = listOf("乙")
        val both = a + b
        feedback.examAnswer(single, emptyList(), a, false)
        feedback.examAnswer(single, a, a, false)
        feedback.examAnswer(single, emptyList(), a, true)
        feedback.examAnswer(single.copy(type = "true_false"), a, b, false)
        feedback.examAnswer(multi, emptyList(), a, false)
        feedback.examAnswer(multi, a, both, false)
        feedback.examAnswer(multi, emptyList(), both, true)
        feedback.examAnswer(multi, both, both.reversed(), true)
        feedback.examAnswer(multi, both, emptyList(), true)
        feedback.examAnswer(multi, both, b, true)
        feedback.answer(single.copy(correctAnswer = "丙"), a)
        assertEquals(listOf(TouchCue.RIGHT, TouchCue.WRONG, TouchCue.RIGHT, TouchCue.WRONG), events)
    }

    @Suppress("DEPRECATION")
    @Test fun deviceSendsTwoPulsesForWrongAndRespectsSystemAndHardware() {
        val vibrator = requireNotNull(app.getSystemService(Vibrator::class.java))
        val motor = shadowOf(vibrator)
        val haptics = deviceHaptics(app, prefs)
        val resolver = app.contentResolver
        val setting = Settings.System.HAPTIC_FEEDBACK_ENABLED
        val old = Settings.System.getInt(resolver, setting, 1)
        try {
            Settings.System.putInt(resolver, setting, 0)
            motor.setHasVibrator(true)
            haptics.tab()
            assertFalse(motor.isVibrating)
            Settings.System.putInt(resolver, setting, 1)
            motor.setHasVibrator(false)
            haptics.tab()
            assertFalse(motor.isVibrating)
            motor.setHasVibrator(true)
            motor.setHasAmplitudeControl(false)
            haptics.answer(single, listOf("乙"))
            assertArrayEquals(longArrayOf(0, 21, 72, 21), motor.pattern)
            assertEquals(-1, motor.repeat)
            motor.setHasAmplitudeControl(true)
            haptics.answer(single, listOf("甲"))
            assertArrayEquals(longArrayOf(0, 21), motor.pattern)
            haptics.tab()
            assertArrayEquals(longArrayOf(0, 34), motor.pattern)
            for (level in TouchStrength.entries) {
                assertTrue(TouchCue.TAB.timings(level)[1] > TouchCue.RIGHT.timings(level)[1])
            }
        } finally {
            Settings.System.putInt(resolver, setting, old)
        }
    }
}
