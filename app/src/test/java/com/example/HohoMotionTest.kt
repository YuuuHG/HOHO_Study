package com.example

import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.airbnb.lottie.LottieCompositionFactory
import com.example.data.model.Question
import com.example.ui.screens.*
import java.io.DataInputStream
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class HohoMotionTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    private fun assertOpened(lesson: Lesson) {
        val intent = shadowOf(context as Application).nextStartedActivity
        assertEquals(LessonActivity::class.java.name, intent.component?.className)
        assertEquals(lesson.name, intent.getStringExtra(LessonActivity.EXTRA_LESSON))
    }

    @Test fun offlineLessonRowsUseLocalMp4FilesAndWaitForAUserAction() {
        for (resource in listOf(R.raw.hoho_guide, R.raw.sine)) {
            DataInputStream(context.resources.openRawResource(resource)).use { stream ->
                val header = ByteArray(8)
                stream.readFully(header)
                assertEquals("ftyp", String(header, 4, 4, Charsets.US_ASCII))
            }
        }
        compose.setContent { MaterialTheme { LearningVideos() } }
        compose.onNodeWithText("HOHO 使用演示").assertHasClickAction()
        compose.onNodeWithText("正弦波与相位").assertDoesNotExist()
        compose.onNodeWithContentDescription("关闭视频").assertDoesNotExist()
        compose.onNodeWithText("HOHO 使用演示").performClick()
        assertOpened(Lesson.GUIDE)
    }

    @Test fun lessonFromExplanationIsOptionalAndOpensOnlyTheRelatedLesson() {
        var body by mutableStateOf("请选择正确的电压单位。")
        var explanation by mutableStateOf("")
        compose.setContent { MaterialTheme { RelatedLesson(body, explanation) } }
        val link = compose.onNodeWithText("看演示 · 正弦波与相位")
        link.assertDoesNotExist()
        compose.runOnIdle { explanation = "两条波形之间的相位差为 90°。" }
        link.performClick()
        assertOpened(Lesson.SINE)
        compose.runOnIdle { body = "正弦波的周期是多少？"; explanation = "" }
        link.assertHasClickAction()
    }

    @Test fun packagedCheckIsAnOfflineTwoLayerAnimationUnder200ms() {
        val result = LottieCompositionFactory.fromRawResSync(context, R.raw.hoho_check)
        val composition = requireNotNull(result.value) { result.exception.toString() }
        assertEquals(2, composition.layers.size)
        assertTrue(composition.images.isEmpty())
        assertTrue(composition.duration in 180f..200f)
    }

    @Test fun motionPreferenceSurvivesRemountAndRespectsSystemChanges() {
        val resolver = context.contentResolver
        val setting = Settings.Global.ANIMATOR_DURATION_SCALE
        Settings.Global.putFloat(resolver, setting, 1f)
        var mount by mutableIntStateOf(0)
        lateinit var policy: MotionPolicy
        compose.setContent {
            key(mount) {
                ProvideHohoMotion {
                    policy = LocalHohoMotion.current
                    MaterialTheme { MotionPreferenceRow() }
                }
            }
        }
        compose.onNodeWithText("界面动效").assertIsOn().performClick()
        compose.runOnIdle { mount++ }
        compose.onNodeWithText("界面动效").assertIsOff().performClick()
        compose.runOnIdle {
            assertTrue(policy.enabled)
            Settings.Global.putFloat(resolver, setting, 0f)
            resolver.notifyChange(Settings.Global.getUriFor(setting), null)
        }
        compose.onNodeWithText("系统已关闭动画，当前使用静态反馈").assertExists()
        compose.runOnIdle {
            assertTrue(policy.requested)
            assertFalse(policy.enabled)
            Settings.Global.putFloat(resolver, setting, 1f)
            resolver.notifyChange(Settings.Global.getUriFor(setting), null)
        }
        compose.runOnIdle { assertTrue(policy.enabled) }
    }

    @Test fun onlyFreshAnswersAnimateAndRestoredAnswersAreAlreadyComplete() {
        var fresh by mutableStateOf(false)
        lateinit var progress: () -> Float
        compose.setContent {
            progress = rememberCorrectFeedback(fresh)
            CorrectAnswerMark(progress)
        }
        compose.runOnIdle { assertEquals(1f, progress(), 0f) }
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { fresh = true }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(96)
        compose.runOnIdle { assertTrue("Expected an in-flight check, progress=${progress()}", progress() > 0f && progress() < 1f) }
        compose.mainClock.advanceTimeBy(160)
        assertEquals(1f, progress(), 0f)
        compose.mainClock.autoAdvance = true
    }

    @Test fun disablingMotionKeepsSubmissionAndRetryAvailable() {
        var submissions = 0
        compose.setContent {
            CompositionLocalProvider(LocalHohoMotion provides MotionPolicy(requested = false)) {
                MaterialTheme {
                    QuestionPracticeContent(
                        roundKey = 0, index = 0, total = 2,
                        question = Question(id = 7, text = "测试", optionsRaw = "甲///乙", correctAnswer = "乙"),
                        onPrevious = {}, onNext = {}, onSubmit = { submissions++ },
                        onFavorite = {}, onUpdate = {}, onDelete = {},
                    )
                }
            }
        }
        compose.onNodeWithText("乙", useUnmergedTree = true).performClick()
        compose.onNodeWithText("回答正确").assertExists()
        compose.onNodeWithContentDescription("重新作答").performClick()
        compose.onNodeWithText("甲", useUnmergedTree = true).performClick()
        compose.onNodeWithText("回答错误 · 正确答案 B").assertExists()
        compose.runOnIdle { assertEquals(2, submissions) }
    }
}
