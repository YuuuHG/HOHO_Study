package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.content.ContextCompat
import com.example.data.model.ExamQuestionSnapshot
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.StudyDay
import com.example.reminder.ReminderScheduler
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.ExamState
import com.example.ui.viewmodel.QuizTab
import com.example.ui.viewmodel.QuizViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
internal fun ConfettiCelebration(
    trigger: Int,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val animationsEnabled = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        }.getOrDefault(true)
    }
    if (trigger <= 0) return
    val progress = remember(trigger) { Animatable(0f) }
    val particles = remember(trigger) {
        val random = Random(trigger * 7919)
        val colors = listOf(
            Color(0xFFFF1744),
            Color(0xFFFF9100),
            Color(0xFFFFD600),
            Color(0xFF00C853),
            Color(0xFF00B8D4),
            Color(0xFF2962FF),
            Color(0xFFD500F9),
        )
        // Custom Canvas 风格：少量粒子从 Tab 栏整段宽度发射，
        // 而不是全部挤在底部中心点。
        List(26) { index ->
            val direction = if (index % 2 == 0) -1f else 1f
            ConfettiParticle(
                originXFraction = random.nextFloat() * 0.76f + 0.12f,
                delaySeconds = random.nextFloat() * ConfettiSpraySeconds,
                velocityXFraction = direction * (random.nextFloat() * 0.055f + 0.018f),
                apexYFraction = random.nextFloat() * 0.08f + 0.52f,
                gravityFraction = random.nextFloat() * 0.08f + 0.40f,
                flutterSpeed = random.nextFloat() * 1.8f + 2.0f,
                flutterAmplitude = random.nextFloat() * 5f + 6f,
                width = random.nextFloat() * 3f + 4f,
                height = random.nextFloat() * 5f + 8f,
                phase = random.nextFloat() * (PI.toFloat() * 2f),
                baseRotation = random.nextFloat() * 360f,
                angularVelocity = direction * (random.nextFloat() * 115f + 75f),
                color = colors[random.nextInt(colors.size)],
            )
        }
    }

    LaunchedEffect(trigger, animationsEnabled) {
        if (!animationsEnabled) {
            onFinished()
            return@LaunchedEffect
        }
        val tone = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 28) }.getOrNull()
        try {
            tone?.startTone(ToneGenerator.TONE_PROP_ACK, 170)
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = (ConfettiTotalSeconds * 1000).roundToInt(),
                    easing = LinearEasing,
                ),
            )
        } finally {
            tone?.release()
            onFinished()
        }
    }

    if (progress.value < 1f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val elapsedSeconds = progress.value * ConfettiTotalSeconds
            val originY = size.height - 4.dp.toPx()
            particles.forEach { particle ->
                val localTime = elapsedSeconds - particle.delaySeconds
                if (localTime < 0f) return@forEach

                if (localTime > ConfettiMotionSeconds) return@forEach

                val originX = size.width * particle.originXFraction
                val gravity = size.height * particle.gravityFraction
                // 硬限制最高点：中心不得进入屏幕顶部 52% 区域。
                // 即使全屏尺寸、状态栏或导航栏发生变化，也不会再次飞到顶部。
                val apexY = (size.height * particle.apexYFraction)
                    .coerceAtLeast(size.height * 0.52f)
                val launchVelocityY = -sqrt(
                    (2f * gravity * (originY - apexY)).coerceAtLeast(0f)
                )
                val flutter = (
                    sin(localTime * particle.flutterSpeed + particle.phase) -
                        sin(particle.phase)
                    ) * particle.flutterAmplitude.dp.toPx()
                val x = originX +
                    size.width * particle.velocityXFraction * localTime +
                    flutter
                val y = originY +
                    launchVelocityY * localTime +
                    0.5f * gravity * localTime * localTime
                val verticalVelocity = launchVelocityY + gravity * localTime
                if (y >= size.height || x < -40.dp.toPx() || x > size.width + 40.dp.toPx()) {
                    return@forEach
                }
                val fadeProgress = if (verticalVelocity > 0f) {
                    clampUnit((y - size.height * 0.80f) / (size.height * 0.20f))
                } else {
                    0f
                }
                val alpha = 1f - smoothStep(fadeProgress)
                val rotation =
                    particle.baseRotation + particle.angularVelocity * localTime

                val flipPhase =
                    Math.toRadians((rotation * 0.82f).toDouble()) +
                        particle.phase.toDouble()
                val flip = 0.32f +
                    abs(cos(flipPhase)).toFloat() * 0.68f
                val particleWidth = particle.width.dp.toPx() * flip
                val particleHeight = particle.height.dp.toPx()
                rotate(
                    degrees = rotation,
                    pivot = androidx.compose.ui.geometry.Offset(x, y),
                ) {
                    drawRoundRect(
                        color = particle.color.copy(alpha = alpha),
                        topLeft = androidx.compose.ui.geometry.Offset(
                            x - particleWidth / 2f,
                            y - particleHeight / 2f,
                        ),
                        size = androidx.compose.ui.geometry.Size(
                            particleWidth,
                            particleHeight,
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                            2.dp.toPx(),
                            2.dp.toPx(),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun ExamScoreCelebration(score: Int) {
    val context = LocalContext.current
    val animationsEnabled = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        }.getOrDefault(true)
    }
    if (score <= 90 || !animationsEnabled) return
    val progress = remember(score) { Animatable(0f) }
    val particles = remember(score) {
        val random = Random(score * 104729)
        val colors = listOf(
            Color(0xFFFF1744),
            Color(0xFFFF9100),
            Color(0xFFFFD600),
            Color(0xFF00C853),
            Color(0xFF00B8D4),
            Color(0xFF2962FF),
            Color(0xFFD500F9),
        )
        List(30) { index ->
            val direction = if (index % 2 == 0) -1f else 1f
            ShapeConfettiParticle(
                delaySeconds = random.nextFloat() * ExamConfettiSpraySeconds,
                originXFraction = random.nextFloat() * 0.16f + 0.42f,
                velocityXFraction =
                    direction * (random.nextFloat() * 0.19f + 0.055f),
                velocityYFraction = random.nextFloat() * 0.10f + 0.11f,
                gravityFraction = random.nextFloat() * 0.08f + 0.20f,
                size = random.nextFloat() * 6f + 10f,
                phase = random.nextFloat() * (PI.toFloat() * 2f),
                angularVelocity =
                    direction * (random.nextFloat() * 130f + 90f),
                shape = CelebrationShape.entries[
                    random.nextInt(CelebrationShape.entries.size)
                ],
                color = colors[random.nextInt(colors.size)],
            )
        }
    }

    LaunchedEffect(score) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = (ExamConfettiTotalSeconds * 1000).roundToInt(),
                easing = LinearEasing,
            ),
        )
    }

    if (progress.value < 1f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val elapsedSeconds = progress.value * ExamConfettiTotalSeconds
            particles.forEach { particle ->
                val localTime = elapsedSeconds - particle.delaySeconds
                if (localTime < 0f || localTime > ExamConfettiMotionSeconds) {
                    return@forEach
                }
                val sway = (
                    sin(localTime * 2.35f + particle.phase) -
                        sin(particle.phase)
                    ) * 7.dp.toPx()
                val x = size.width * particle.originXFraction +
                    size.width * particle.velocityXFraction * localTime +
                    sway
                val y = -14.dp.toPx() +
                    size.height * particle.velocityYFraction * localTime +
                    0.5f * size.height * particle.gravityFraction *
                    localTime * localTime
                if (y > size.height || x < -40.dp.toPx() || x > size.width + 40.dp.toPx()) {
                    return@forEach
                }
                val fade = smoothStep(
                    (y - size.height * 0.78f) / (size.height * 0.22f)
                )
                drawCelebrationShape(
                    shape = particle.shape,
                    centerX = x,
                    centerY = y,
                    sizePx = particle.size.dp.toPx(),
                    rotation = particle.angularVelocity * localTime,
                    color = particle.color.copy(alpha = 1f - fade),
                    flip = 0.36f +
                        abs(cos(localTime * 4.1f + particle.phase)) * 0.64f,
                )
            }
        }
    }
}

internal fun DrawScope.drawCelebrationShape(
    shape: CelebrationShape,
    centerX: Float,
    centerY: Float,
    sizePx: Float,
    rotation: Float,
    color: Color,
    flip: Float,
) {
    rotate(
        degrees = rotation,
        pivot = androidx.compose.ui.geometry.Offset(centerX, centerY),
    ) {
        when (shape) {
            CelebrationShape.RIBBON -> {
                val width = sizePx * 0.48f * flip
                drawRoundRect(
                    color = color,
                    topLeft = androidx.compose.ui.geometry.Offset(
                        centerX - width / 2f,
                        centerY - sizePx / 2f,
                    ),
                    size = androidx.compose.ui.geometry.Size(width, sizePx),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        sizePx * 0.12f,
                        sizePx * 0.12f,
                    ),
                )
            }

            CelebrationShape.STAR -> {
                val path = Path()
                repeat(10) { point ->
                    val radius = if (point % 2 == 0) sizePx * 0.52f else sizePx * 0.23f
                    val angle = -PI.toFloat() / 2f + point * PI.toFloat() / 5f
                    val x = centerX + cos(angle) * radius * flip
                    val y = centerY + sin(angle) * radius
                    if (point == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, color)
            }

            CelebrationShape.HEART -> {
                val half = sizePx * 0.50f
                val path = Path().apply {
                    moveTo(centerX, centerY + half * 0.78f)
                    cubicTo(
                        centerX - half * 1.25f * flip,
                        centerY,
                        centerX - half * 0.92f * flip,
                        centerY - half * 0.92f,
                        centerX,
                        centerY - half * 0.34f,
                    )
                    cubicTo(
                        centerX + half * 0.92f * flip,
                        centerY - half * 0.92f,
                        centerX + half * 1.25f * flip,
                        centerY,
                        centerX,
                        centerY + half * 0.78f,
                    )
                    close()
                }
                drawPath(path, color)
            }

            CelebrationShape.SPARKLE -> {
                val half = sizePx * 0.52f
                val inner = sizePx * 0.12f
                val path = Path().apply {
                    moveTo(centerX, centerY - half)
                    lineTo(centerX + inner * flip, centerY - inner)
                    lineTo(centerX + half * flip, centerY)
                    lineTo(centerX + inner * flip, centerY + inner)
                    lineTo(centerX, centerY + half)
                    lineTo(centerX - inner * flip, centerY + inner)
                    lineTo(centerX - half * flip, centerY)
                    lineTo(centerX - inner * flip, centerY - inner)
                    close()
                }
                drawPath(path, color)
            }
        }
    }
}
