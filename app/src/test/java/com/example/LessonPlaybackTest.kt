package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalView
import com.example.data.model.Question
import com.example.ui.screens.QuestionPracticeContent
import com.example.ui.screens.MotionPolicy
import com.example.ui.screens.LocalHohoMotion
import com.example.ui.theme.MyApplicationTheme
import java.io.File
import android.os.Looper
import android.view.SurfaceView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.Lesson
import com.example.ui.screens.LessonActivity
import com.example.ui.screens.LessonFrame
import com.example.ui.screens.LessonSession
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowMediaPlayer

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w366dp-h800dp-xxhdpi")
class LessonWindowTest {
    @get:Rule val compose = createAndroidComposeRule<LessonActivity>()

    @Test fun opensAsANonExportedFullWindowAndCloses() {
        val activity = compose.activity
        @Suppress("DEPRECATION")
        val info = activity.packageManager.getActivityInfo(activity.componentName, 0)
        assertFalse(info.exported)
        compose.onNodeWithText("HOHO 使用演示").assertIsDisplayed()
        compose.onNodeWithContentDescription("播放").assertIsDisplayed()
        compose.onNodeWithContentDescription("视频进度").assertIsDisplayed()
        compose.onNodeWithContentDescription("关闭视频").performClick()
        assertTrue(activity.isFinishing || activity.isDestroyed)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w384dp-h840dp")
class LessonPlaybackTest {
    @get:Rule val compose = createComposeRule()

    @Test @Config(qualifiers = "zh-rCN-w366dp-h800dp-xxhdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun optionalLayoutPreviews() {
        if (System.getenv("HOHO_LAYOUT_CAPTURE") != "1") return
        // Extract a still of the bundled guide at 1s into app/build before capturing.
        val poster = BitmapFactory.decodeFile("build/hoho-layout-cover.png")?.asImageBitmap()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clip = LessonSession()
        var lesson by mutableStateOf(false)
        lateinit var view: View
        val question = Question(
            id = 1, text = "“春眠不觉晓，处处闻啼鸟。”这两句诗出自哪首作品？",
            optionsRaw = "静夜思///春晓///登鹳雀楼///江雪", correctAnswer = "春晓",
            category = "古诗词", userSelectedAnswer = "春晓", isLastAnswerCorrect = true,
            explanation = "这两句诗出自唐代诗人孟浩然的《春晓》。\n\n“春眠不觉晓”写的是春夜睡得香甜，不知不觉天已亮了。“处处闻啼鸟”写醒来后听到的声音。诗人没有直接描写春天的颜色，而是用鸟鸣让人感受到春日清晨的生机。\n\n记忆提示：把“不觉晓”中的“晓”和诗题《春晓》联系起来，就能记住这首诗的题目。",
        )
        compose.setContent {
            view = LocalView.current
            CompositionLocalProvider(LocalHohoMotion provides MotionPolicy(requested = false)) {
                MyApplicationTheme(darkTheme = false) {
                    Surface(Modifier.fillMaxSize()) {
                        if (lesson && poster != null) {
                            LessonFrame(Lesson.GUIDE, clip, {}, {}, WindowInsets(0, 0, 0, 0)) {
                                Image(poster, null, Modifier.fillMaxSize())
                            }
                        } else {
                            QuestionPracticeContent(Modifier.padding(16.dp), 0, question, 0, 10,
                                {}, {}, {}, {}, {}, {})
                        }
                    }
                }
            }
        }
        fun capture(name: String) = compose.runOnIdle {
            val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(image))
            val folder = File("build/reports/hoho-layout").also { it.mkdirs() }
            File(folder, "$name.png").outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            image.recycle()
        }
        compose.onNodeWithText(question.explanation).performScrollTo().assertIsDisplayed()
        capture("explanation")
        if (poster != null) {
            ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(40_000, 0) }
            compose.runOnIdle {
                clip.attach(SurfaceView(context).holder, context, R.raw.hoho_guide)
                shadowOf(Looper.getMainLooper()).idle()
                lesson = true
            }
            compose.onNodeWithContentDescription("播放").assertIsEnabled()
            capture("player")
            compose.runOnIdle { clip.release() }
        }
    }

    @Test fun tapPictureScrubPauseRestartAndRelease() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clip = LessonSession()
        lateinit var media: ShadowMediaPlayer
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(40_000, 0) }
        ShadowMediaPlayer.setCreateListener { _, shadow -> media = shadow }
        compose.setContent { MaterialTheme { LessonFrame(Lesson.GUIDE, clip, {}, {}) {} } }
        compose.runOnIdle {
            clip.attach(SurfaceView(context).holder, context, R.raw.hoho_guide)
            shadowOf(Looper.getMainLooper()).idle()
        }
        val screen = compose.onNodeWithContentDescription("视频画面")
        val progress = compose.onNodeWithContentDescription("视频进度")
        val video = screen.fetchSemanticsNode().boundsInRoot
        val slider = progress.fetchSemanticsNode().boundsInRoot
        assertEquals(9f / 16f, video.width / video.height, .01f)
        assertTrue(video.bottom <= slider.top)
        compose.onNodeWithContentDescription("播放").assertIsEnabled()
        screen.performClick()
        compose.onNodeWithContentDescription("暂停").performClick()
        progress.performSemanticsAction(SemanticsActions.SetProgress) { it(16_000f) }
        compose.runOnIdle {
            assertFalse(clip.playing)
            assertEquals(16_000, clip.position)
        }
        compose.onNodeWithContentDescription("播放").performClick()
        compose.runOnIdle { media.invokeCompletionListener() }
        compose.onNodeWithContentDescription("重播").performClick()
        compose.runOnIdle {
            assertTrue(clip.playing)
            assertEquals(0, clip.position)
            clip.release()
            assertFalse(clip.ready)
            assertEquals(ShadowMediaPlayer.State.END, media.state)
        }
    }

    @Test @Config(qualifiers = "w720dp-h320dp-land")
    fun landscapeLeavesSpaceForControlsAndRetry() {
        val clip = LessonSession()
        var retried = false
        compose.setContent { MaterialTheme { LessonFrame(Lesson.GUIDE, clip, {}, { retried = true }) {} } }
        compose.onNodeWithContentDescription("视频画面").assertIsDisplayed()
        compose.onNodeWithContentDescription("播放").assertIsDisplayed().assertIsNotEnabled()
        compose.onNodeWithContentDescription("视频进度").assertIsDisplayed()
        compose.runOnIdle { clip.fail() }
        compose.onNodeWithText("重新加载").performClick()
        assertTrue(retried)
    }

    @Test @Config(qualifiers = "w960dp-h960dp-mdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun controlsStayInsideSafeBoundsWhenWindowInsetsSizeAndTextChange() {
        data class Window(
            val width: Int,
            val height: Int,
            val font: Float,
            val top: Int,
            val bottom: Int,
            val side: Int = 0,
            val lesson: Lesson = Lesson.GUIDE,
        )
        val sizes = listOf(
            Window(366, 800, 1f, 40, 24), // 1280 × 2800, gesture navigation
            Window(320, 480, 2f, 28, 48), // enlarged text and three-button navigation
            Window(840, 320, 1.3f, 24, 16, 52), // landscape display cutout
            Window(268, 240, 1.6f, 28, 32), // split-screen
            Window(780, 900, 1f, 20, 36, lesson = Lesson.SINE), // tablet, landscape clip
        )
        var viewport by mutableStateOf(sizes.first())
        val clip = LessonSession()
        var closed = false
        compose.setContent {
            val size = viewport
            CompositionLocalProvider(LocalDensity provides Density(1f, size.font)) {
                MaterialTheme {
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.size(size.width.dp, size.height.dp).testTag("window")) {
                            LessonFrame(
                                size.lesson, clip, { closed = true }, {},
                                insets = WindowInsets(left = size.side.dp, top = size.top.dp, bottom = size.bottom.dp),
                            ) {}
                        }
                    }
                }
            }
        }
        fun bounds(label: String) = compose.onNodeWithContentDescription(label).assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        for (size in sizes) {
            compose.runOnIdle { viewport = size }
            val window = compose.onNodeWithTag("window").fetchSemanticsNode().boundsInRoot
            assertEquals(size.width.toFloat(), window.width, 1f)
            assertEquals(size.height.toFloat(), window.height, 1f)
            val image = bounds("视频画面")
            val play = bounds("播放")
            val seek = bounds("视频进度")
            val close = bounds("关闭视频")
            for (rect in listOf(play, seek, close, image)) {
                assertTrue("$size: $rect outside $window", rect.top >= window.top + size.top &&
                    rect.bottom <= window.bottom - size.bottom &&
                    rect.left >= window.left + size.side && rect.right <= window.right)
            }
            assertTrue("$size: $play", play.width >= 47 && play.height >= 47)
            val seekTarget = compose.onNodeWithContentDescription("视频进度").fetchSemanticsNode().touchBoundsInRoot
            assertTrue("$size: $seek, touch: $seekTarget", seek.width >= 96 && seekTarget.height >= 47)
            assertTrue("$size: $close", close.width >= 47 && close.height >= 47)
            assertTrue("$size: controls overlap video", image.bottom <= minOf(play.top, seek.top))
            assertFalse("$size: close button overlaps", close.overlaps(image) || close.overlaps(seek))
            assertEquals(size.lesson.aspect, image.width / image.height, .015f)
        }
        compose.onNodeWithContentDescription("关闭视频").performClick()
        assertTrue(closed)
    }
}
