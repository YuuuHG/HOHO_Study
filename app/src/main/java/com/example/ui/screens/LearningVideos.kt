package com.example.ui.screens
import com.example.ui.motion.Button
import com.example.ui.motion.TextButton
import com.example.ui.motion.IconButton
import com.example.ui.motion.FilledIconButton

import android.media.MediaPlayer
import android.os.Build
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.R
import kotlinx.coroutines.delay

internal enum class Lesson(val title: String, val resource: Int, val aspect: Float) {
    GUIDE("HOHO 使用演示", R.raw.hoho_guide, 9f / 16f),
    SINE("正弦波与相位", R.raw.sine, 16f / 9f),
}

@Composable
internal fun LearningVideos() {
    val context = LocalContext.current
    Column {
        SettingsGroupTitle("使用帮助")
        SettingsAction(
            icon = Icons.Rounded.PlayCircleOutline,
            title = Lesson.GUIDE.title,
            subtitle = "从首页开始，体验练习、考试和错题回顾。",
            onClick = { LessonActivity.open(context, Lesson.GUIDE) },
        )
    }
}

private val sineTerms = Regex("正弦波|正弦交流|相位差|正弦信号")

@Composable
internal fun RelatedLesson(text: String, explanation: String) {
    val relevant = remember(text, explanation) {
        sineTerms.containsMatchIn(text) || sineTerms.containsMatchIn(explanation)
    }
    if (!relevant) return
    val context = LocalContext.current
    TextButton(onClick = { LessonActivity.open(context, Lesson.SINE) }) {
        Icon(Icons.Rounded.PlayCircleOutline, null, Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("看演示 · 正弦波与相位")
    }
}

@Composable
internal fun LessonPlayer(lesson: Lesson, close: () -> Unit) {
    key(lesson) {
        var savedPosition by rememberSaveable(lesson) { mutableIntStateOf(0) }
        var generation by remember { mutableIntStateOf(0) }
        key(generation) {
            val session = remember { LessonSession(savedPosition) { savedPosition = it } }
            LifecycleResumeEffect(session) { onPauseOrDispose { session.pause() } }
            LaunchedEffect(session.playing) {
                while (session.playing) {
                    delay(180)
                    session.updateTime()
                }
            }
            LaunchedEffect(session.preparing) {
                if (session.preparing) {
                    delay(10_000)
                    if (session.preparing) session.fail()
                }
            }
            LessonFrame(lesson, session, close, retry = { generation++ }) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        SurfaceView(context).apply {
                            holder.addCallback(object : SurfaceHolder.Callback {
                                override fun surfaceCreated(holder: SurfaceHolder) {
                                    session.attach(holder, context, lesson.resource)
                                }
                                override fun surfaceChanged(holder: SurfaceHolder, fmt: Int, w: Int, h: Int) = Unit
                                override fun surfaceDestroyed(holder: SurfaceHolder) = session.release()
                            })
                        }
                    },
                    onRelease = { session.release() },
                )
            }
        }
    }
}

// The decoder is scoped to a single surface. Late callbacks from an old surface are ignored.
internal class LessonSession(
    private val restore: Int = 0,
    private val save: (Int) -> Unit = {},
) {
    private var player: MediaPlayer? = null
    var duration by mutableIntStateOf(0)
        private set
    var position by mutableIntStateOf(restore)
        private set
    var ready by mutableStateOf(false)
        private set
    var preparing by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    val ended get() = ready && position >= duration && !playing

    fun attach(holder: SurfaceHolder, context: android.content.Context, resource: Int) {
        release()
        failed = false
        preparing = true
        try {
            val media = MediaPlayer()
            player = media
            media.setDisplay(holder)
            media.setOnErrorListener { source, _, _ ->
                if (player === source) fail()
                true
            }
            media.setOnPreparedListener { source ->
                if (player === source) {
                    if (source.duration <= 0) fail() else {
                        duration = source.duration
                        preparing = false
                        ready = true
                        seek(position)
                    }
                }
            }
            media.setOnCompletionListener { source ->
                if (player === source) {
                    playing = false
                    rememberTime(duration)
                }
            }
            context.resources.openRawResourceFd(resource).use { descriptor ->
                media.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
            }
            media.prepareAsync()
        } catch (_: java.io.IOException) {
            fail()
        } catch (_: RuntimeException) {
            fail()
        }
    }

    private fun rememberTime(value: Int) {
        position = value.coerceIn(0, duration)
        save(position)
    }

    fun updateTime() {
        if (ready && playing) player?.let { rememberTime(it.currentPosition) }
    }

    fun seek(value: Int) {
        if (!ready) return
        if (value >= duration) pause()
        rememberTime(value)
        // Seek just inside the timeline to show a poster before Play and a final frame after End.
        val point = position.coerceIn(1, (duration - 1).coerceAtLeast(1))
        if (Build.VERSION.SDK_INT >= 26) player?.seekTo(point.toLong(), MediaPlayer.SEEK_CLOSEST)
        else player?.seekTo(point)
    }

    fun toggle() {
        if (!ready) return
        if (playing) return pause()
        if (ended) seek(0)
        player?.start()
        playing = true
    }

    fun pause() {
        if (!playing) return
        player?.pause()
        updateTime()
        playing = false
    }

    fun release() {
        val old = player
        player = null
        preparing = false
        playing = false
        ready = false
        old?.release()
    }

    fun fail() {
        failed = true
        release()
    }
}

/** The controls take space before the video. Never use the display's physical dimensions:
 * split-screen, display cutouts and 3-button navigation all change the usable viewport. */
@Composable
internal fun LessonFrame(
    lesson: Lesson,
    session: LessonSession,
    close: () -> Unit,
    retry: () -> Unit,
    insets: WindowInsets = WindowInsets.safeDrawing.union(WindowInsets.mandatorySystemGestures),
    video: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val action = when {
        session.playing -> "暂停"
        session.ended -> "重播"
        else -> "播放"
    }
    Surface(Modifier.fillMaxSize(), color = colors.surface) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(insets)) {
            val compact = maxHeight < 230.dp
            val scale = LocalDensity.current.fontScale
            // Reserve at least 96 dp for the timeline; stack time above it on narrow screens.
            val stackTime = maxWidth < (if (compact) 248.dp else 196.dp) + 100.dp * scale
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (!compact) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(lesson.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        CloseLesson(close)
                    }
                }
                BoxWithConstraints(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (session.failed) {
                        val showRetryNotice = maxHeight >= 108.dp * scale
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (showRetryNotice) {
                                Text("视频暂时无法播放，请重试。", style = MaterialTheme.typography.bodyMedium)
                            }
                            Button(onClick = retry) { Text("重新加载", maxLines = 1) }
                        }
                    } else {
                        Box(
                            Modifier.aspectRatio(lesson.aspect)
                                .clickable(enabled = session.ready, role = Role.Button,
                                    onClickLabel = action, onClick = session::toggle)
                                .semantics { contentDescription = "视频画面" },
                            contentAlignment = Alignment.Center,
                        ) {
                            video()
                            // Leave a paused frame legible: the play control is below the image.
                            if (!session.ready) {
                                Surface(shape = MaterialTheme.shapes.large, color = colors.surface) {
                                    Text("正在加载视频…", Modifier.padding(10.dp), maxLines = 1)
                                }
                            }
                        }
                    }
                }
                PlaybackControls(session, action, stackTime, compact, close)
            }
        }
    }
}

@Composable
private fun CloseLesson(close: () -> Unit) {
    IconButton(onClick = close, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Rounded.Close, contentDescription = "关闭视频")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaybackControls(
    session: LessonSession,
    action: String,
    stackTime: Boolean,
    compact: Boolean,
    close: () -> Unit,
) {
    var dragging by remember(session, session.ready) { mutableStateOf<Float?>(null) }
    val seekInteractions = remember { MutableInteractionSource() }
    val elapsed = formatTime((dragging?.toInt() ?: session.position) / 1000)
    val total = formatTime(session.duration / 1000)
    val time = "$elapsed / $total"
    Column(
        Modifier.widthIn(max = 840.dp).fillMaxWidth()
            .padding(horizontal = if (compact) 6.dp else 12.dp, vertical = if (compact) 2.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (stackTime && !compact) {
            Text(time, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            // Material adds 10 dp of horizontal hit slop at either end of a slider.
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledIconButton(
                enabled = session.ready, onClick = session::toggle, modifier = Modifier.size(48.dp),
            ) {
                Icon(when {
                    session.playing -> Icons.Rounded.Pause
                    session.ended -> Icons.Rounded.Replay
                    else -> Icons.Rounded.PlayArrow
                }, action)
            }
            Slider(
                value = dragging ?: session.position.toFloat(),
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    dragging?.let { session.seek(it.toInt()) }
                    dragging = null
                },
                valueRange = 0f..session.duration.coerceAtLeast(1).toFloat(),
                enabled = session.ready,
                interactionSource = seekInteractions,
                thumb = {
                    // Size the interactive track, not just the space around the 44 dp thumb.
                    Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                        SliderDefaults.Thumb(interactionSource = seekInteractions, enabled = session.ready)
                    }
                },
                modifier = Modifier.weight(1f).semantics {
                    contentDescription = "视频进度"
                    stateDescription = time
                },
            )
            if (!stackTime) {
                Text(time, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            if (compact) CloseLesson(close)
        }
    }
}
