package com.example

import android.app.ActivityManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.ui.screens.LocalHohoMotion
import com.example.ui.screens.MotionGuide
import com.example.ui.screens.MotionPolicy
import com.example.ui.screens.MotionPreferenceRow
import com.example.ui.screens.MotionStatistic
import com.example.ui.screens.ProvideHohoMotion
import com.example.ui.screens.rememberCorrectFeedback
import java.io.File
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "zh-rCN-w400dp-h560dp-mdpi")
class MotionContractTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun androidUsesEverySharedTokenWithoutRoundingDurations() {
        val spec = JSONObject(File("../motion-design-system/tokens.json").readText())
        val fields = BuildConfig::class.java.fields.filter { it.name.startsWith("MOTION_") }
        assertEquals(spec.length(), fields.size)
        for (field in fields) {
            val words = field.name.removePrefix("MOTION_").lowercase().split('_')
            val key = words.first() + words.drop(1).joinToString("") { it.replaceFirstChar(Char::uppercase) }
            val expected = spec.getDouble(key)
            val actual = (field.get(null) as Number).toDouble()
            assertEquals(key, expected, actual, 0.000001)
            assertTrue(key, actual > 0)
        }
        assertEquals(.98f, BuildConfig.MOTION_PRESS_SCALE, 0f)
        // Interaction feedback is short; decorative flight and text reading use separate clocks.
        listOf(
            BuildConfig.MOTION_PRESS_MS, BuildConfig.MOTION_OPTION_MS, BuildConfig.MOTION_TAB_MS,
            BuildConfig.MOTION_QUESTION_MS, BuildConfig.MOTION_DIALOG_MS, BuildConfig.MOTION_CALENDAR_MS,
            BuildConfig.MOTION_NUMBER_MS, BuildConfig.MOTION_PROGRESS_MS, BuildConfig.MOTION_CHECK_MS,
        ).forEach { assertTrue(it in 1..200) }
    }

    @Test fun lowRamUsesImmediateFeedbackWithoutChangingThePreference() {
        val manager = requireNotNull(compose.activity.getSystemService(ActivityManager::class.java))
        val previous = manager.isLowRamDevice
        shadowOf(manager).setIsLowRamDevice(true)
        try {
            lateinit var policy: MotionPolicy
            lateinit var progress: () -> Float
            compose.setContent {
                ProvideHohoMotion {
                    policy = LocalHohoMotion.current
                    progress = rememberCorrectFeedback(true)
                    MaterialTheme { MotionPreferenceRow() }
                }
            }
            compose.onNodeWithText("界面动效").assertIsOn()
            compose.onNodeWithText("设备内存受限，当前使用静态反馈").assertExists()
            compose.runOnIdle {
                assertTrue(policy.requested)
                assertTrue(policy.lowMemory)
                assertFalse(policy.enabled)
                assertEquals(1f, progress(), 0f)
            }
        } finally {
            shadowOf(manager).setIsLowRamDevice(previous)
        }
    }

    @Test fun guideRemainsReadableAndDismissibleWithMotionDisabled() {
        compose.setContent {
            CompositionLocalProvider(LocalHohoMotion provides MotionPolicy(requested = false)) {
                MaterialTheme { MotionGuide() }
            }
        }
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithText("查看动效说明").assertHasClickAction().performClick()
        compose.onNodeWithText("HOHO 动效说明").assertIsDisplayed()
        compose.onNodeWithText("HOHO Motion Design System").assertIsDisplayed()
        compose.onNodeWithText("按钮按下 · 缩至 98%").assertExists()
        compose.onNodeWithText("日历 · 水平切月").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("礼花不会触发震动", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("知道了").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithText("查看动效说明").assertIsDisplayed()
    }

    @Test fun disabledStatisticsReflectEditsImmediatelyAndPreserveFormatting() {
        var summary by mutableStateOf("共 0 题")
        compose.setContent {
            CompositionLocalProvider(LocalHohoMotion provides MotionPolicy(requested = false)) {
                MaterialTheme {
                    Column {
                        MotionStatistic(summary, MaterialTheme.typography.bodyMedium)
                        MotionStatistic("暂无记录", MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        compose.onNodeWithText("共 0 题").assertIsDisplayed()
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { summary = "97.50 / 100 分" }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("97.50 / 100 分").assertExists().assertIsDisplayed()
        compose.onNodeWithText("暂无记录").assertIsDisplayed()
        compose.mainClock.autoAdvance = true
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun animatedScoreAnnouncesItsTargetImmediatelyAndEndsOnTheExactStaticPixels() {
        var score by mutableStateOf("0.00 / 10 分")
        var animate by mutableStateOf(true)
        val target = "87.25 / 100 分"
        compose.setContent {
            CompositionLocalProvider(LocalHohoMotion provides MotionPolicy(requested = animate)) {
                MaterialTheme { MotionStatistic(score, MaterialTheme.typography.titleLarge) }
            }
        }
        // The semantics deliberately hide interpolated values. Compare the rendered view too.
        fun picture(): Bitmap = compose.runOnIdle {
            val view = compose.activity.findViewById<View>(android.R.id.content)
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also {
                view.draw(Canvas(it))
            }
        }
        compose.onNodeWithText("0.00 / 10 分").assertIsDisplayed()
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { score = target }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(BuildConfig.MOTION_NUMBER_MS / 2L)
        compose.onNodeWithText(target).assertExists().assertIsDisplayed()
        val inFlight = picture()
        compose.mainClock.advanceTimeBy(BuildConfig.MOTION_NUMBER_MS.toLong() + 64L)
        compose.onNodeWithText(target).assertIsDisplayed()
        val finished = picture()
        compose.runOnIdle { animate = false }
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText(target).assertIsDisplayed()
        val reference = picture()
        assertFalse(inFlight.sameAs(reference))
        assertTrue(finished.sameAs(reference))
        listOf(inFlight, finished, reference).forEach { it.recycle() }
    }
}
