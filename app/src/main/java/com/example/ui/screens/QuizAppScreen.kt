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
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private val OuterShape = RoundedCornerShape(24.dp)
private val InnerShape = RoundedCornerShape(16.dp)

private data class TabItem(
    val tab: QuizTab,
    val label: String,
    val icon: ImageVector,
)

private data class ConfettiParticle(
    val originXFraction: Float,
    val delaySeconds: Float,
    val velocityXFraction: Float,
    val apexYFraction: Float,
    val gravityFraction: Float,
    val flutterSpeed: Float,
    val flutterAmplitude: Float,
    val width: Float,
    val height: Float,
    val phase: Float,
    val baseRotation: Float,
    val angularVelocity: Float,
    val color: Color,
)

private enum class CelebrationShape {
    RIBBON,
    STAR,
    HEART,
    SPARKLE,
}

private data class ShapeConfettiParticle(
    val delaySeconds: Float,
    val originXFraction: Float,
    val velocityXFraction: Float,
    val velocityYFraction: Float,
    val gravityFraction: Float,
    val size: Float,
    val phase: Float,
    val angularVelocity: Float,
    val shape: CelebrationShape,
    val color: Color,
)

private const val ConfettiSpraySeconds = 0.18f
private const val ConfettiMotionSeconds = 4.15f
private const val ConfettiTotalSeconds = ConfettiSpraySeconds + ConfettiMotionSeconds
private const val ExamConfettiSpraySeconds = 0.28f
private const val ExamConfettiMotionSeconds = 4.1f
private const val ExamConfettiTotalSeconds =
    ExamConfettiSpraySeconds + ExamConfettiMotionSeconds

private fun clampUnit(value: Float): Float = value.coerceIn(0f, 1f)

private fun smoothStep(value: Float): Float {
    val progress = clampUnit(value)
    return progress * progress * (3f - 2f * progress)
}

@Composable
fun QuizAppScreen(
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
    viewModel: QuizViewModel = viewModel(),
) {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("hoho_preferences", Context.MODE_PRIVATE)
    }
    var fontScale by remember {
        mutableFloatStateOf(preferences.getFloat("font_scale", 1f))
    }
    val baseDensity = LocalDensity.current

    CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, fontScale)
    ) {
        QuizAppScaffold(
            viewModel = viewModel,
            fontScale = fontScale,
            onFontScaleChanged = {
                fontScale = it
                preferences.edit().putFloat("font_scale", it).apply()
            },
            themeMode = themeMode,
            onThemeModeChanged = onThemeModeChanged,
        )
    }
}

@Composable
private fun QuizAppScaffold(
    viewModel: QuizViewModel,
    fontScale: Float,
    onFontScaleChanged: (Float) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val studyDays by viewModel.studyDaysFiltered.collectAsStateWithLifecycle()
    val selectedBank by viewModel.selectedBank.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("hoho_preferences", Context.MODE_PRIVATE)
    }
    val todayKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    val todayCount = studyDays.firstOrNull {
        it.dateKey == todayKey && it.bank == selectedBank
    }?.answeredCount ?: 0
    var previousTab by remember { mutableStateOf<QuizTab?>(null) }
    var celebrationTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(todayCount, currentTab, selectedBank) {
        var shouldCelebrate = false
        if (todayCount >= 30) {
            if (preferences.getString("goal_celebration_date", "") != todayKey) {
                preferences.edit().putString("goal_celebration_date", todayKey).apply()
                shouldCelebrate = true
            }
            if (currentTab == QuizTab.HOME && previousTab != QuizTab.HOME) {
                shouldCelebrate = true
            }
        }
        previousTab = currentTab
        if (shouldCelebrate) celebrationTrigger++
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                HohoTabBar(
                    selected = currentTab,
                    onSelected = viewModel::selectTab,
                )
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (currentTab) {
                    QuizTab.HOME -> HomeScreen(viewModel)
                    QuizTab.PRACTICE -> PracticeScreen(viewModel)
                    QuizTab.EXAM -> ExamScreen(viewModel)
                    QuizTab.REVIEW -> ReviewScreen(viewModel)
                    QuizTab.SETTINGS -> SettingsScreen(
                        viewModel = viewModel,
                        fontScale = fontScale,
                        onFontScaleChanged = onFontScaleChanged,
                        themeMode = themeMode,
                        onThemeModeChanged = onThemeModeChanged,
                    )
                }
            }
        }
        ConfettiCelebration(trigger = celebrationTrigger)
    }
}

@Composable
private fun ConfettiCelebration(trigger: Int) {
    if (trigger <= 0) return
    val progress = remember(trigger) { Animatable(0f) }
    val particles = remember(trigger) {
        val random = Random(trigger * 7919)
        val colors = listOf(
            Color(0xFF2474F0),
            Color(0xFFFFC857),
            Color(0xFFFF6B7A),
            Color(0xFF53C7A1),
            Color(0xFF9B7EDE),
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

    LaunchedEffect(trigger) {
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
private fun ExamScoreCelebration(score: Int) {
    if (score <= 90) return
    val progress = remember(score) { Animatable(0f) }
    val particles = remember(score) {
        val random = Random(score * 104729)
        val colors = listOf(
            Color(0xFF2474F0),
            Color(0xFFFFC857),
            Color(0xFFFF6B7A),
            Color(0xFF53C7A1),
            Color(0xFF9B7EDE),
            Color(0xFFFF8E3C),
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

private fun DrawScope.drawCelebrationShape(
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

@Composable
private fun HohoTabBar(
    selected: QuizTab,
    onSelected: (QuizTab) -> Unit,
) {
    val tabs = remember {
        listOf(
            TabItem(QuizTab.HOME, "首页", Icons.Rounded.Home),
            TabItem(QuizTab.PRACTICE, "练习", Icons.Rounded.School),
            TabItem(QuizTab.EXAM, "考试", Icons.Rounded.Quiz),
            TabItem(QuizTab.REVIEW, "复习", Icons.Rounded.Bookmark),
            TabItem(QuizTab.SETTINGS, "设置", Icons.Rounded.Settings),
        )
    }
    val selectedIndex = tabs.indexOfFirst { it.tab == selected }.coerceAtLeast(0)
    var barWidthPx by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var settling by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var settleFromPx by remember { mutableFloatStateOf(0f) }
    var settleTargetPx by remember { mutableFloatStateOf(0f) }
    var settleRequest by remember { mutableIntStateOf(0) }
    val indicatorOffsetPx = remember { Animatable(0f) }
    val slotWidthPx = if (barWidthPx > 0) barWidthPx / tabs.size.toFloat() else 0f
    val targetOffsetPx = selectedIndex * slotWidthPx
    LaunchedEffect(selectedIndex, slotWidthPx) {
        if (!dragging && !settling && slotWidthPx > 0f) {
            indicatorOffsetPx.animateTo(
                targetValue = targetOffsetPx,
                animationSpec = tween(durationMillis = 180),
            )
        }
    }
    LaunchedEffect(settleRequest) {
        if (settleRequest > 0) {
            indicatorOffsetPx.snapTo(settleFromPx)
            settling = false
            indicatorOffsetPx.animateTo(
                targetValue = settleTargetPx,
                animationSpec = tween(durationMillis = 160),
            )
        }
    }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val tabShape = RoundedCornerShape(32.dp)
    val capsuleShape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .shadow(18.dp, tabShape, ambientColor = Color(0x33245D9B))
                .clip(tabShape)
                .background(
                    Brush.verticalGradient(
                        if (isDark) {
                            listOf(Color(0xE62A3545), Color(0xE61B2636))
                        } else {
                            listOf(Color(0xF8FFFFFF), Color(0xEDECF4FC))
                        }
                    )
                )
                .border(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.13f)
                    else Color.White.copy(alpha = 0.92f),
                    tabShape,
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .onSizeChanged { barWidthPx = it.width }
                    .pointerInput(barWidthPx, selectedIndex) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (slotWidthPx <= 0f) return@awaitEachGesture
                            dragOffsetPx = indicatorOffsetPx.value
                            dragging = true
                            var previousX = down.position.x
                            var moved = false
                            var pressed = true
                            while (pressed) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull {
                                    it.id == down.id
                                } ?: break
                                val delta = change.position.x - previousX
                                if (delta != 0f) {
                                    moved = true
                                    dragOffsetPx = (dragOffsetPx + delta).coerceIn(
                                        0f,
                                        slotWidthPx * (tabs.size - 1),
                                    )
                                    change.consume()
                                }
                                previousX = change.position.x
                                pressed = change.pressed
                            }
                            val destination = (
                                dragOffsetPx / slotWidthPx
                                ).roundToInt().coerceIn(tabs.indices)
                            dragging = false
                            if (moved) {
                                settleFromPx = dragOffsetPx
                                settleTargetPx = destination * slotWidthPx
                                settling = true
                                settleRequest++
                                onSelected(tabs[destination].tab)
                            } else {
                                dragOffsetPx = selectedIndex * slotWidthPx
                            }
                        }
                    },
            ) {
                if (slotWidthPx > 0f) {
                    Box(
                        modifier = Modifier
                            .offset {
                                val visualOffset = if (dragging || settling) {
                                    dragOffsetPx
                                } else {
                                    indicatorOffsetPx.value
                                }
                                IntOffset(visualOffset.roundToInt(), 0)
                            }
                            .width(with(LocalDensity.current) { slotWidthPx.toDp() })
                            .fillMaxHeight()
                            .shadow(8.dp, capsuleShape, ambientColor = Color(0x24235C96))
                            .clip(capsuleShape)
                            .background(
                                Brush.verticalGradient(
                                    if (isDark) {
                                        listOf(Color(0xFFF4F0E8), Color(0xFFE4E8EE))
                                    } else {
                                        listOf(Color(0xFFFFFFFF), Color(0xFFF4F1E9))
                                    }
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.88f), capsuleShape)
                    )
                }
                Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { item ->
                    val isSelected = selected == item.tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(capsuleShape)
                            .clickable { onSelected(item.tab) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                modifier = Modifier.size(25.dp),
                                tint = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun HohoGlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = OuterShape,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 8.dp else 12.dp,
                shape = shape,
                ambientColor = if (isDark) Color.Black.copy(alpha = 0.34f)
                else Color(0x262A68A3),
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (isDark) {
                        listOf(Color(0xE5263446), Color(0xE51A2637))
                    } else {
                        listOf(Color(0xF8FFFFFF), Color(0xEAF1F6FC))
                    }
                )
            )
            .border(
                width = 1.dp,
                color = if (isDark) Color.White.copy(alpha = 0.12f)
                else Color.White.copy(alpha = 0.88f),
                shape = shape,
            ),
        content = content,
    )
}

@Composable
private fun HohoGlassInnerSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val clickableModifier = if (onClick == null) modifier else modifier.clickable(onClick = onClick)
    HohoGlassCard(
        modifier = clickableModifier,
        shape = InnerShape,
        content = content,
    )
}

@Composable
private fun HomeScreen(viewModel: QuizViewModel) {
    val allQuestions by viewModel.allQuestions.collectAsStateWithLifecycle()
    val selectedBank by viewModel.selectedBank.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentPracticeIndex.collectAsStateWithLifecycle()
    val examResults by viewModel.mockExamResultsFiltered.collectAsStateWithLifecycle()
    val studyDays by viewModel.studyDaysFiltered.collectAsStateWithLifecycle()
    val bankQuestions = remember(allQuestions, selectedBank) {
        allQuestions.filter { it.bank == selectedBank }
    }
    val answered = bankQuestions.sumOf { it.answeredCount }
    val correct = bankQuestions.sumOf { it.correctCount }
    val accuracy = if (answered == 0) 0 else correct * 100 / answered
    val todayKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    val todayCount = studyDays.firstOrNull { it.dateKey == todayKey }?.answeredCount ?: 0
    var showExamHistory by rememberSaveable { mutableStateOf(false) }
    var showResetExamHistory by rememberSaveable { mutableStateOf(false) }
    var selectedExamId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showAllStatistics by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, 18.dp, 20.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "HOHO",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "好好刷题，慢慢变强",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    modifier = Modifier.size(58.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("🦦", fontSize = 31.sp)
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, OuterShape, ambientColor = Color(0x44245D9B))
                    .clip(OuterShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.82f),
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.25f), OuterShape),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = "继续上次练习",
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                    )
                    Text(
                        text = selectedBank,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val total = bankQuestions.size.coerceAtLeast(1)
                    LinearProgressIndicator(
                        progress = { currentIndex.toFloat() / total },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.onPrimary,
                        trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.24f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "上次做到第 ${currentIndex + 1} 题",
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        FilledTonalButton(
                            onClick = { viewModel.selectTab(QuizTab.PRACTICE) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimary,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                        ) {
                            Text("继续")
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
                        }
                    }
                }
            }
        }

        item {
            SectionTitle(
                title = "今日概览",
                trailing = "查看全部统计",
                onTrailingClick = { showAllStatistics = true },
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("今日题量", todayCount.toString(), "题", Modifier.weight(1f))
                StatCard("累计答题", answered.toString(), "次", Modifier.weight(1f))
                StatCard("正确率", accuracy.toString(), "%", Modifier.weight(1f))
            }
        }

        item {
            MonthlyStudyCalendar(
                studyDays = studyDays,
                bank = selectedBank,
            )
        }

        item {
            HohoGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showExamHistory = true },
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("本题库学习情况", fontWeight = FontWeight.SemiBold)
                            Text(
                                "$selectedBank · ${bankQuestions.size} 道题",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.Rounded.BarChart,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    HorizontalDivider()
                    Text(
                        if (examResults.isEmpty()) {
                            "完成第一次模拟考试后，这里会显示成绩趋势。"
                        } else {
                            "最近考试 ${examResults.first().correctAnswers * 100 / examResults.first().totalQuestions.coerceAtLeast(1)} 分 · 共 ${examResults.size} 次"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "查看全部考试记录",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }

    if (showExamHistory) {
        AlertDialog(
            onDismissRequest = { showExamHistory = false },
            title = {
                Column {
                    Text("考试历史")
                    Text(
                        "$selectedBank · 共 ${examResults.size} 次",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            text = {
                if (examResults.isEmpty()) {
                    Text("还没有考试记录。完成第一次模拟考试后，成绩会出现在这里。")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(examResults, key = { it.id }) { result ->
                            val score = result.correctAnswers * 100 /
                                result.totalQuestions.coerceAtLeast(1)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedExamId = result.id
                                        showExamHistory = false
                                    },
                                shape = InnerShape,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            SimpleDateFormat(
                                                "yyyy-MM-dd HH:mm",
                                                Locale.getDefault(),
                                            ).format(Date(result.date)),
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            "答对 ${result.correctAnswers}/${result.totalQuestions} · 用时 ${formatTime(result.durationSeconds)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                "$score 分",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                if (result.detailsJson.isBlank() || result.detailsJson == "[]") {
                                                    "成绩总览"
                                                } else {
                                                    "回看试卷"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(Icons.Rounded.ChevronRight, null)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExamHistory = false }) {
                    Text("完成")
                }
            },
            dismissButton = {
                if (examResults.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            showExamHistory = false
                            showResetExamHistory = true
                        },
                    ) {
                        Text("重置记录", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
        )
    }

    if (showResetExamHistory) {
        AlertDialog(
            onDismissRequest = { showResetExamHistory = false },
            title = { Text("重置考试记录？") },
            text = {
                Text("将清空“$selectedBank”的全部考试成绩。练习进度、错题和收藏不会受到影响。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetMockExamHistory()
                        showResetExamHistory = false
                        showExamHistory = false
                    },
                ) {
                    Text("确认重置", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetExamHistory = false }) {
                    Text("取消")
                }
            },
        )
    }

    examResults.firstOrNull { it.id == selectedExamId }?.let { result ->
        ExamHistoryDetailDialog(
            result = result,
            onDismiss = { selectedExamId = null },
        )
    }

    if (showAllStatistics) {
        AllStatisticsDialog(
            bank = selectedBank,
            questions = bankQuestions,
            studyDays = studyDays,
            examResults = examResults,
            todayCount = todayCount,
            onDismiss = { showAllStatistics = false },
        )
    }
}

@Composable
private fun ExamHistoryDetailDialog(
    result: MockExamResult,
    onDismiss: () -> Unit,
) {
    val snapshots = remember(result.detailsJson) { result.getQuestionSnapshots() }
    var wrongOnly by rememberSaveable(result.id) { mutableStateOf(false) }
    val shown = snapshots.withIndex().filter { !wrongOnly || !it.value.isCorrect }
    val unanswered = snapshots.count { it.selectedAnswers.isEmpty() }
    val wrong = result.totalQuestions - result.correctAnswers - unanswered
    val score = result.correctAnswers * 100 / result.totalQuestions.coerceAtLeast(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("考试回看 · $score 分")
                Text(
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                        .format(Date(result.date)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(shape = InnerShape) {
                        Column(
                            modifier = Modifier.padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Text("考试总览", fontWeight = FontWeight.SemiBold)
                            Text(
                                "答对 ${result.correctAnswers} · 答错 $wrong · 未答 $unanswered · 共 ${result.totalQuestions} 题"
                            )
                            Text(
                                "用时 ${formatTime(result.durationSeconds)} · 正确率 $score%",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                examEncouragement(score),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                if (snapshots.isEmpty()) {
                    item {
                        Text(
                            "这条记录由旧版本创建，只保存了成绩总览。升级到 v0.1.6 后产生的新考试会完整保存题目、作答和解析。",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = !wrongOnly,
                                onClick = { wrongOnly = false },
                                label = { Text("全部 ${snapshots.size}") },
                            )
                            FilterChip(
                                selected = wrongOnly,
                                onClick = { wrongOnly = true },
                                label = { Text("错题 ${snapshots.count { !it.isCorrect }}") },
                            )
                        }
                    }
                    items(shown, key = { it.index }) { indexed ->
                        ExamSnapshotCard(index = indexed.index, snapshot = indexed.value)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        },
    )
}

@Composable
private fun ExamSnapshotCard(index: Int, snapshot: ExamQuestionSnapshot) {
    val unanswered = snapshot.selectedAnswers.isEmpty()
    val statusText = when {
        unanswered -> "未作答"
        snapshot.isCorrect -> "回答正确"
        else -> "回答错误"
    }
    val statusColor = if (snapshot.isCorrect) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }
    Card(shape = InnerShape) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "第 ${index + 1} 题 · ${snapshot.category}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(statusText, color = statusColor, fontWeight = FontWeight.SemiBold)
            }
            Text(snapshot.text, fontWeight = FontWeight.SemiBold)
            Text(
                "你的答案：${snapshot.selectedAnswers.joinToString("、").ifBlank { "未作答" }}",
                color = if (snapshot.isCorrect) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
            Text("正确答案：${snapshotCorrectAnswer(snapshot)}")
            if (snapshot.explanation.isNotBlank()) {
                HorizontalDivider()
                Text(
                    "解析：${snapshot.explanation}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun snapshotCorrectAnswer(snapshot: ExamQuestionSnapshot): String {
    if (snapshot.type != "multiple") return snapshot.correctAnswer
    val letters = snapshot.correctAnswer.uppercase(Locale.ROOT)
    val answers = letters.mapNotNull { letter ->
        snapshot.options.getOrNull(letter - 'A')
    }
    return answers.joinToString("、").ifBlank { snapshot.correctAnswer }
}

private fun examEncouragement(score: Int): String = when {
    score == 100 -> "满分！HOHO 为你鼓掌，继续保持这份稳定。"
    score >= 90 -> "做得很棒，已经非常接近满分啦！"
    score >= 80 -> "基础很稳，再复盘几道错题就更好了。"
    score >= 70 -> "方向是对的，针对错题再加固一下吧。"
    score >= 60 -> "已经及格，再接再厉，下一次会更好。"
    else -> "不要灰心，每一道错题都在帮你找到提升方向。"
}

@Composable
private fun AllStatisticsDialog(
    bank: String,
    questions: List<Question>,
    studyDays: List<StudyDay>,
    examResults: List<MockExamResult>,
    todayCount: Int,
    onDismiss: () -> Unit,
) {
    val totalAnswered = questions.sumOf { it.answeredCount }
    val totalCorrect = questions.sumOf { it.correctCount }
    val accuracy = if (totalAnswered == 0) 0 else totalCorrect * 100 / totalAnswered
    val monthKey = remember {
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    }
    val monthCount = studyDays.filter { it.dateKey.startsWith(monthKey) }
        .sumOf { it.answeredCount }
    val activeDays = studyDays.count { it.answeredCount > 0 }
    val errorCount = questions.count { it.isError }
    val favoriteCount = questions.count { it.isFavorite }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("全部学习统计")
                Text(
                    bank,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val rows = listOf(
                    "今日题量" to "$todayCount 题",
                    "本月题量" to "$monthCount 题",
                    "累计答题" to "$totalAnswered 次",
                    "累计正确率" to "$accuracy%",
                    "学习天数" to "$activeDays 天",
                    "模拟考试" to "${examResults.size} 次",
                    "历史错题" to "$errorCount 道",
                    "收藏题目" to "$favoriteCount 道",
                )
                items(rows) { (label, value) ->
                    Card(shape = InnerShape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(15.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(value, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        },
    )
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    HohoGlassInnerSurface(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    unit,
                    modifier = Modifier.padding(bottom = 2.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MonthlyStudyCalendar(
    studyDays: List<StudyDay>,
    bank: String,
) {
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    val month = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val year = month.get(Calendar.YEAR)
    val monthNumber = month.get(Calendar.MONTH) + 1
    val daysInMonth = month.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val monthPrefix = String.format(Locale.US, "%04d-%02d", year, monthNumber)
    val dayData = remember(studyDays, monthPrefix) {
        studyDays
            .filter { it.dateKey.startsWith(monthPrefix) }
            .associateBy { it.dateKey }
    }
    val monthlyAnswered = dayData.values.sumOf { it.answeredCount }
    val activeDays = dayData.values.count { it.answeredCount > 0 || it.examCount > 0 }
    val monthlyExams = dayData.values.sumOf { it.examCount }
    val todayKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    val weeks = ((firstDayOffset + daysInMonth + 6) / 7).coerceAtLeast(5)

    HohoGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("本月学习", fontWeight = FontWeight.SemiBold)
                    Text(
                        bank,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { monthOffset-- },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "上个月")
                    }
                    Text(
                        "$year 年 $monthNumber 月",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(
                        onClick = { monthOffset++ },
                        modifier = Modifier.size(36.dp),
                        enabled = monthOffset < 0,
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "下个月")
                    }
                }
            }

            Surface(
                shape = InnerShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "本月 $monthlyAnswered 题",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "学习 $activeDays 天 · 考试 $monthlyExams 次",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { weekday ->
                    Text(
                        weekday,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(weeks) { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        repeat(7) { weekday ->
                            val day = week * 7 + weekday - firstDayOffset + 1
                            if (day !in 1..daysInMonth) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                )
                            } else {
                                val dateKey =
                                    String.format(Locale.US, "%s-%02d", monthPrefix, day)
                                val answeredCount = dayData[dateKey]?.answeredCount ?: 0
                                CalendarDayCell(
                                    day = day,
                                    answeredCount = answeredCount,
                                    isToday = dateKey == todayKey,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    answeredCount: Int,
    isToday: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.height(44.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Surface(
            modifier = Modifier.size(27.dp),
            shape = CircleShape,
            color = when {
                isToday -> MaterialTheme.colorScheme.primary
                answeredCount > 0 -> MaterialTheme.colorScheme.primaryContainer
                else -> Color.Transparent
            },
            contentColor = when {
                isToday -> MaterialTheme.colorScheme.onPrimary
                answeredCount > 0 -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    day.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday || answeredCount > 0) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Normal
                    },
                )
            }
        }
        if (answeredCount > 0) {
            Text(
                "$answeredCount 题",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    trailing: String? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (trailing != null) {
            Text(
                trailing,
                modifier = if (onTrailingClick != null) {
                    Modifier.clickable(onClick = onTrailingClick)
                } else {
                    Modifier
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun PracticeScreen(viewModel: QuizViewModel) {
    val questions by viewModel.filteredQuestions.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentPracticeIndex.collectAsStateWithLifecycle()
    val selectedBank by viewModel.selectedBank.collectAsStateWithLifecycle()
    val categories by viewModel.allCategoriesFiltered.collectAsStateWithLifecycle()
    val selectedCategories by viewModel.selectedCategories.collectAsStateWithLifecycle()
    val errorsOnly by viewModel.practiceErrorsOnly.collectAsStateWithLifecycle()
    val question = questions.getOrNull(currentIndex.coerceAtMost((questions.size - 1).coerceAtLeast(0)))
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showRestartDialog by remember { mutableStateOf(false) }
    var practiceRoundKey by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("练习", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    selectedBank,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FilledTonalButton(onClick = { showCategoryDialog = true }) {
                Icon(Icons.Rounded.Tune, null)
                Spacer(Modifier.width(6.dp))
                Text(if (selectedCategories.isEmpty()) "分类" else "${selectedCategories.size} 个分类")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (errorsOnly) {
                FilledTonalButton(
                    onClick = viewModel::exitErrorPractice,
                    shape = InnerShape,
                ) {
                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("错题专项 · ${questions.size} 道")
                }
            } else {
                Text(
                    "当前题组 · ${questions.size} 道",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { showRestartDialog = true }) {
                Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("重新开始")
            }
        }

        if (question == null) {
            EmptyState(
                emoji = "🦦",
                title = if (errorsOnly) "当前题库还没有错题" else "这个筛选下还没有题目",
                subtitle = if (errorsOnly) {
                    "先去完成一些练习，答错的题会自动加入错题专项。"
                } else {
                    "换个分类，或在设置里导入题库。"
                },
            )
        } else {
            QuestionPracticeContent(
                modifier = Modifier.weight(1f),
                roundKey = practiceRoundKey * 2 + if (errorsOnly) 1 else 0,
                question = question,
                index = currentIndex,
                total = questions.size,
                onPrevious = viewModel::prevPracticeQuestion,
                onNext = viewModel::nextPracticeQuestion,
                onSubmit = { viewModel.submitPracticeAnswer(question, it) },
                onFavorite = { viewModel.toggleFavorite(question) },
                onUpdate = viewModel::updateQuestion,
                onDelete = { viewModel.deleteQuestion(question) },
            )
        }
    }

    if (showCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("选择练习分类") },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.clearCategories() }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = selectedCategories.isEmpty(),
                                onCheckedChange = { viewModel.clearCategories() },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("全部分类", modifier = Modifier.weight(1f))
                        }
                    }
                    items(categories.filter { it != "全部" }) { category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleCategory(category) }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = category in selectedCategories,
                                onCheckedChange = { viewModel.toggleCategory(category) },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                category,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryDialog = false }) { Text("完成") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.clearCategories()
                        showCategoryDialog = false
                    },
                ) { Text("清除筛选") }
            },
        )
    }

    if (showRestartDialog) {
        AlertDialog(
            onDismissRequest = { showRestartDialog = false },
            title = { Text("重新开始本轮练习？") },
            text = {
                Text("题目会回到当前题组的第 1 题；累计答题、正确率、错题和收藏记录都会保留。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.restartPracticeRound()
                        practiceRoundKey++
                        showRestartDialog = false
                    },
                ) { Text("从第 1 题开始") }
            },
            dismissButton = {
                TextButton(onClick = { showRestartDialog = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun QuestionPracticeContent(
    modifier: Modifier = Modifier,
    roundKey: Int,
    question: Question,
    index: Int,
    total: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmit: (List<String>) -> Unit,
    onFavorite: () -> Unit,
    onUpdate: (Question) -> Unit,
    onDelete: () -> Unit,
) {
    var selected by remember(question.id, roundKey) { mutableStateOf(setOf<String>()) }
    var submitted by remember(question.id, roundKey) { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showFullQuestion by remember(question.id, roundKey) { mutableStateOf(false) }
    var showFullExplanation by remember(question.id, roundKey) { mutableStateOf(false) }
    val isMultiple = question.type == "multiple"
    val correct = submitted && question.isAnswerCorrect(selected.toList())
    val options = remember(question.id, question.optionsRaw) { question.getOptionsList() }
    val optionsScrollState = rememberScrollState()
    LaunchedEffect(question.id, roundKey) {
        optionsScrollState.scrollTo(0)
    }
    val correctAnswerLabel = remember(question.id, question.correctAnswer, question.optionsRaw) {
        if (question.type == "multiple") {
            question.correctAnswer.uppercase()
        } else {
            val answerIndex = options.indexOf(question.correctAnswer)
            if (answerIndex >= 0) ('A' + answerIndex).toString() else question.correctAnswer
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(question.id) {
                var drag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onHorizontalDrag = { _, amount -> drag += amount },
                    onDragEnd = {
                        if (drag < -90f) onNext()
                        if (drag > 90f) onPrevious()
                    },
                )
            },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "第 ${index + 1} / $total 题",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row {
                IconButton(onClick = onFavorite, modifier = Modifier.size(38.dp)) {
                    Icon(
                        if (question.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "收藏题目",
                        tint = if (question.isFavorite) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { showEdit = true }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "编辑题目")
                }
                IconButton(onClick = { showDelete = true }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除题目")
                }
            }
        }

        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / total.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
        )

        HohoGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showFullQuestion = true },
            shape = OuterShape,
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 13.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            when (question.type) {
                                "multiple" -> "多选题"
                                "true_false" -> "判断题"
                                else -> "单选题"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "·  ${question.category}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (question.needsReview) {
                            Text(
                                "待核对",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Text(
                        question.text,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(optionsScrollState),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            options.forEachIndexed { optionIndex, option ->
                QuestionOption(
                    letter = ('A' + optionIndex).toString(),
                    option = option,
                    question = question,
                    selected = option in selected,
                    submitted = submitted,
                    onClick = {
                        if (submitted) return@QuestionOption
                        if (isMultiple) {
                            selected = if (option in selected) selected - option else selected + option
                        } else {
                            selected = setOf(option)
                            submitted = true
                            onSubmit(selected.toList())
                        }
                    },
                )
            }
        }

        if (isMultiple && !submitted) {
            Button(
                onClick = {
                    submitted = true
                    onSubmit(selected.toList())
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = selected.isNotEmpty(),
                shape = InnerShape,
            ) {
                Text("确认答案")
            }
        }

        if (submitted) {
            Surface(
                shape = OuterShape,
                color = if (correct) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (correct) "回答正确" else "回答错误 · 正确答案 $correctAnswerLabel",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (correct) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error,
                        )
                        if (question.explanation.length > 46) {
                            TextButton(onClick = { showFullExplanation = true }) {
                                Text("完整解析")
                            }
                        }
                    }
                    Text(
                        question.explanation.ifBlank { "这道题暂时没有解析。" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onPrevious,
                modifier = Modifier.weight(1f),
                shape = InnerShape,
            ) {
                Icon(Icons.Rounded.ChevronLeft, null)
                Text("上一题")
            }
            Button(
                onClick = onNext,
                modifier = Modifier.weight(1f),
                shape = InnerShape,
            ) {
                Text(if (index == total - 1) "完成本轮" else "下一题")
                Icon(Icons.Rounded.ChevronRight, null)
            }
        }
    }

    if (showFullQuestion) {
        AlertDialog(
            onDismissRequest = { showFullQuestion = false },
            title = { Text("题目全文") },
            text = {
                Text(
                    question.text,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = { showFullQuestion = false }) { Text("知道了") }
            },
        )
    }
    if (showFullExplanation) {
        AlertDialog(
            onDismissRequest = { showFullExplanation = false },
            title = { Text("完整解析") },
            text = {
                Text(
                    question.explanation.ifBlank { "这道题暂时没有解析。" },
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = { showFullExplanation = false }) { Text("知道了") }
            },
        )
    }
    if (showEdit) {
        EditQuestionDialog(
            question = question,
            onDismiss = { showEdit = false },
            onSave = {
                onUpdate(it)
                showEdit = false
            },
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("删除这道题？") },
            text = { Text("删除后无法从错题和收藏记录中恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDelete = false
                    }
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun QuestionOption(
    modifier: Modifier = Modifier,
    letter: String,
    option: String,
    question: Question,
    selected: Boolean,
    submitted: Boolean,
    onClick: () -> Unit,
) {
    val correctOptions = remember(question.id) {
        if (question.type == "multiple") {
            question.correctAnswer.uppercase().mapNotNull { letterChar ->
                question.getOptionsList().getOrNull(letterChar - 'A')
            }.toSet()
        } else {
            setOf(question.correctAnswer)
        }
    }
    val containerColor by animateColorAsState(
        targetValue = when {
            submitted && option in correctOptions -> MaterialTheme.colorScheme.primaryContainer
            submitted && selected -> MaterialTheme.colorScheme.errorContainer
            selected -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surface
        },
        label = "answer option color",
    )
    val markerColor = when {
        submitted && option in correctOptions -> MaterialTheme.colorScheme.primary
        submitted && selected -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val markerContentColor = if (selected || (submitted && option in correctOptions)) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                if (selected || (submitted && option in correctOptions)) 7.dp else 3.dp,
                InnerShape,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
            )
            .clip(InnerShape)
            .background(containerColor)
            .border(
                1.dp,
                when {
                    submitted && option in correctOptions ->
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                    submitted && selected ->
                        MaterialTheme.colorScheme.error.copy(alpha = 0.42f)
                    selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
                    else -> Color.White.copy(alpha = 0.38f)
                },
                InnerShape,
            )
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.size(30.dp),
                shape = CircleShape,
                color = markerColor,
                contentColor = markerContentColor,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        letter,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                option,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (submitted && option in correctOptions) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else if (submitted && selected) {
                Icon(
                    Icons.Rounded.Close,
                    null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun EditQuestionDialog(
    question: Question,
    onDismiss: () -> Unit,
    onSave: (Question) -> Unit,
) {
    var text by remember { mutableStateOf(question.text) }
    var explanation by remember { mutableStateOf(question.explanation) }
    var category by remember { mutableStateOf(question.category) }
    val originalOptions = remember(question.id, question.optionsRaw) {
        question.getOptionsList()
    }
    var optionDrafts by remember(question.id, question.optionsRaw) {
        mutableStateOf(originalOptions)
    }
    val optionsValid = optionDrafts.isNotEmpty() &&
        optionDrafts.all { it.isNotBlank() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑题目") },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("题干") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("分类") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "选项文字",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                optionDrafts.forEachIndexed { index, option ->
                    OutlinedTextField(
                        value = option,
                        onValueChange = { updated ->
                            optionDrafts = optionDrafts.toMutableList().also {
                                it[index] = updated
                            }
                        },
                        label = { Text("选项 ${'A' + index}") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 1,
                        maxLines = 4,
                    )
                }
                OutlinedTextField(
                    value = explanation,
                    onValueChange = { explanation = it },
                    label = { Text("解析") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                )
                Text(
                    "题型、选项顺序和永久编号保持不变；修改正确选项文字时，正确答案会同步更新。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank() && optionsValid,
                onClick = {
                    val cleanedOptions = optionDrafts.map { it.trim() }
                    val originalCorrectIndex = originalOptions.indexOf(
                        question.correctAnswer
                    )
                    val updatedCorrectAnswer = if (
                        question.type != "multiple" &&
                        originalCorrectIndex in cleanedOptions.indices
                    ) {
                        cleanedOptions[originalCorrectIndex]
                    } else {
                        question.correctAnswer
                    }
                    onSave(
                        question.copy(
                            text = text.trim(),
                            optionsRaw = cleanedOptions.joinToString("///"),
                            correctAnswer = updatedCorrectAnswer,
                            category = category.trim().ifBlank { "未分类" },
                            explanation = explanation.trim(),
                        )
                    )
                },
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun ExamScreen(viewModel: QuizViewModel) {
    val examState by viewModel.examState.collectAsStateWithLifecycle()
    when (examState) {
        ExamState.IDLE -> ExamSetupScreen(viewModel)
        ExamState.IN_PROGRESS -> ExamInProgressScreen(viewModel)
        ExamState.FINISHED -> ExamResultScreen(viewModel)
    }
}

@Composable
private fun ExamSetupScreen(viewModel: QuizViewModel) {
    val selectedBank by viewModel.selectedBank.collectAsStateWithLifecycle()
    var singleCount by rememberSaveable { mutableIntStateOf(50) }
    var trueFalseCount by rememberSaveable { mutableIntStateOf(50) }
    var multipleCount by rememberSaveable { mutableIntStateOf(20) }
    var duration by rememberSaveable { mutableIntStateOf(120) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        ScreenHeader("模拟考试", "$selectedBank · 百分制")
        HohoGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    Icons.Rounded.Timer,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
                Text("随机抽题，选项随机", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "时间结束自动交卷；未答题也可以提前提交。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HohoGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                StepperRow("单选题", singleCount, 5, 100) { singleCount = it }
                HorizontalDivider()
                StepperRow("判断题", trueFalseCount, 5, 100) { trueFalseCount = it }
                HorizontalDivider()
                StepperRow("多选题", multipleCount, 5, 50) { multipleCount = it }
                HorizontalDivider()
                StepperRow("考试时长", duration, 10, 180, "分钟") { duration = it }
            }
        }
        Text(
            "共 ${singleCount + trueFalseCount + multipleCount} 题",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = {
                viewModel.startMockExam(
                    singleCount = singleCount,
                    trueFalseCount = trueFalseCount,
                    multipleCount = multipleCount,
                    durationMinutes = duration,
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = InnerShape,
        ) {
            Text("开始考试", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    step: Int,
    max: Int,
    unit: String = "题",
    onValueChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(label, fontWeight = FontWeight.Medium)
            Text(
                "$value $unit",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledIconButton(
                onClick = { onValueChange((value - step).coerceAtLeast(step)) },
                modifier = Modifier.size(36.dp),
            ) {
                Text("−")
            }
            Text(
                value.toString(),
                modifier = Modifier.width(52.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                fontWeight = FontWeight.Bold,
            )
            FilledIconButton(
                onClick = { onValueChange((value + step).coerceAtMost(max)) },
                modifier = Modifier.size(36.dp),
            ) {
                Text("+")
            }
        }
    }
}

@Composable
private fun ExamInProgressScreen(viewModel: QuizViewModel) {
    val questions by viewModel.examQuestions.collectAsStateWithLifecycle()
    val answers by viewModel.examAnswers.collectAsStateWithLifecycle()
    val secondsLeft by viewModel.examTimeLeftSeconds.collectAsStateWithLifecycle()
    var index by rememberSaveable { mutableIntStateOf(0) }
    var showSubmit by remember { mutableStateOf(false) }
    val question = questions.getOrNull(index)

    if (question == null) {
        EmptyState("🦦", "正在准备试卷", "请稍候。")
        return
    }
    val options = remember(question.id) { question.getOptionsList().shuffled() }
    val selected = answers[question.id].orEmpty().toSet()
    val isMultiple = question.type == "multiple"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("第 ${index + 1} / ${questions.size} 题", fontWeight = FontWeight.SemiBold)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { showSubmit = true }) {
                    Text("提前交卷")
                }
                Surface(
                    shape = CircleShape,
                    color = if (secondsLeft < 300) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        formatTime(secondsLeft),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        color = if (secondsLeft < 300) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / questions.size.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HohoGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        if (isMultiple) "多选题 · 选完后继续" else "单选 / 判断 · 选择即记录",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        question.text,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            options.forEachIndexed { optionIndex, option ->
                HohoGlassInnerSurface(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        viewModel.selectExamAnswer(
                            questionId = question.id,
                            answerOption = option,
                            isSelected = option !in selected,
                            isMultipleChoice = isMultiple,
                        )
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (option in selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            ('A' + optionIndex).toString(),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(option, modifier = Modifier.weight(1f))
                        if (option in selected) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { index = (index - 1).coerceAtLeast(0) },
                modifier = Modifier.weight(1f),
                enabled = index > 0,
            ) { Text("上一题") }
            Button(
                onClick = {
                    if (index < questions.lastIndex) index++ else showSubmit = true
                },
                modifier = Modifier.weight(1f),
            ) { Text(if (index == questions.lastIndex) "交卷" else "下一题") }
        }
    }
    if (showSubmit) {
        AlertDialog(
            onDismissRequest = { showSubmit = false },
            title = { Text("确认交卷？") },
            text = { Text("还有 ${questions.count { answers[it.id].isNullOrEmpty() }} 道题未作答，仍可提交。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.submitMockExam()
                        showSubmit = false
                    }
                ) { Text("确认交卷") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmit = false }) { Text("继续答题") }
            },
        )
    }
}

@Composable
private fun ExamResultScreen(viewModel: QuizViewModel) {
    val questions by viewModel.examQuestions.collectAsStateWithLifecycle()
    val answers by viewModel.examAnswers.collectAsStateWithLifecycle()
    val correctCount = questions.count { it.isAnswerCorrect(answers[it.id].orEmpty()) }
    val score = if (questions.isEmpty()) 0 else correctCount * 100 / questions.size
    val message = when {
        score == 100 -> "满分！今天的你闪闪发光"
        score >= 90 -> "做得很棒，保持住"
        score >= 80 -> "状态很好，再稳一点"
        score >= 70 -> "正在进步，继续加油"
        score >= 60 -> "已经及格，再接再厉"
        else -> "不要灰心，错题就是方向"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "考试结果",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                FilledTonalButton(
                    onClick = { viewModel.quitMockExam() },
                    shape = InnerShape,
                ) {
                    Text("返回考试首页")
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    HohoGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(if (score >= 60) "🦦⭐" else "🦦", fontSize = 52.sp)
                            Text(
                                "$score 分",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("答对 $correctCount / ${questions.size} 题")
                        }
                    }
                }
                item { SectionTitle("答案与解析") }
                items(questions, key = { it.id }) { question ->
                    val isCorrect = question.isAnswerCorrect(answers[question.id].orEmpty())
                    HohoGlassInnerSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                if (isCorrect) "回答正确" else "回答错误",
                                color = if (isCorrect) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(question.text, fontWeight = FontWeight.Medium)
                            Text(
                                "正确答案：${question.correctAnswer}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                question.explanation.ifBlank { "暂无解析" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        ExamScoreCelebration(score = score)
    }
}

@Composable
private fun ReviewScreen(viewModel: QuizViewModel) {
    val errors by viewModel.errorQuestionsFiltered.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteQuestionsFiltered.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableStateOf("errors") }
    var unmasteredOnly by rememberSaveable { mutableStateOf(true) }
    var showResetFavorites by rememberSaveable { mutableStateOf(false) }
    val source = if (mode == "errors") errors else favorites
    val questions = if (mode == "errors" && unmasteredOnly) source.filterNot { it.isMastered } else source

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader("复习", "错题历史永久保留，答对后标记已掌握")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = mode == "errors",
                onClick = { mode = "errors" },
                label = { Text("错题 ${errors.size}") },
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = mode == "favorites",
                onClick = { mode = "favorites" },
                label = { Text("收藏 ${favorites.size}") },
                modifier = Modifier.weight(1f),
            )
        }
        if (mode == "errors") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("只看未掌握")
                Switch(checked = unmasteredOnly, onCheckedChange = { unmasteredOnly = it })
            }
            if (errors.isNotEmpty()) {
                Button(
                    onClick = {
                        viewModel.startErrorPractice()
                        viewModel.selectTab(QuizTab.PRACTICE)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = InnerShape,
                ) {
                    Icon(Icons.Rounded.School, null)
                    Spacer(Modifier.width(8.dp))
                    Text("开始错题专项 · ${errors.size} 道")
                }
            }
        }
        if (questions.isEmpty()) {
            EmptyState(
                emoji = "🦦",
                title = if (mode == "errors") "这里暂时没有未掌握错题" else "还没有收藏题目",
                subtitle = "继续刷题，HOHO 会帮你整理。",
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 18.dp),
            ) {
                items(questions, key = { it.id }) { question ->
                    HohoGlassInnerSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (mode == "errors") {
                                    viewModel.focusErrorQuestion(question)
                                } else {
                                    viewModel.focusPracticeQuestion(question)
                                }
                                viewModel.selectTab(QuizTab.PRACTICE)
                            },
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    question.category,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    if (mode == "favorites") {
                                        "已收藏"
                                    } else if (question.isMastered) {
                                        "已掌握"
                                    } else {
                                        "错 ${question.errorCount} 次"
                                    },
                                    color = if (mode == "favorites" || question.isMastered) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Text(
                                question.text,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
        if (mode == "errors" && errors.isNotEmpty()) {
            OutlinedButton(
                onClick = viewModel::resetErrorProgress,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.RestartAlt, null)
                Spacer(Modifier.width(8.dp))
                Text("重置当前题库错题记录")
            }
        }
        if (mode == "favorites" && favorites.isNotEmpty()) {
            OutlinedButton(
                onClick = { showResetFavorites = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.RestartAlt, null)
                Spacer(Modifier.width(8.dp))
                Text("重置当前题库收藏")
            }
        }
    }

    if (showResetFavorites) {
        AlertDialog(
            onDismissRequest = { showResetFavorites = false },
            title = { Text("重置全部收藏？") },
            text = { Text("将取消当前题库的全部收藏标记，题目、练习进度和错题记录不会删除。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetFavorites()
                        showResetFavorites = false
                    },
                ) {
                    Text("确认重置", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetFavorites = false }) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun SettingsScreen(
    viewModel: QuizViewModel,
    fontScale: Float,
    onFontScaleChanged: (Float) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val settingsPreferences = remember {
        context.getSharedPreferences("hoho_preferences", Context.MODE_PRIVATE)
    }
    var reminderEnabled by remember {
        mutableStateOf(settingsPreferences.getBoolean("daily_reminder", true))
    }
    var reminderHour by remember {
        mutableIntStateOf(settingsPreferences.getInt("reminder_hour", 20))
    }
    var reminderMinute by remember {
        mutableIntStateOf(settingsPreferences.getInt("reminder_minute", 30))
    }
    var customReminderMessage by remember {
        mutableStateOf(settingsPreferences.getString("custom_reminder_message", "").orEmpty())
    }
    val selectedBank by viewModel.selectedBank.collectAsStateWithLifecycle()
    val banks by viewModel.allBanks.collectAsStateWithLifecycle()
    val questions by viewModel.allQuestions.collectAsStateWithLifecycle()
    val status by viewModel.importResultState.collectAsStateWithLifecycle()
    var showCreateBank by remember { mutableStateOf(false) }
    var showDeleteBank by remember { mutableStateOf(false) }
    var showEditReminderMessage by remember { mutableStateOf(false) }
    var backupContent by remember { mutableStateOf("") }
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            context.contentResolver.openOutputStream(it)?.bufferedWriter()?.use { writer ->
                writer.write(backupContent)
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            context.contentResolver.openInputStream(it)?.bufferedReader()?.use { reader ->
                viewModel.restoreBackup(reader.readText())
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            context.contentResolver.openInputStream(it)?.bufferedReader()?.use { reader ->
                viewModel.importQuestions(reader.readText(), selectedBank)
            }
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderEnabled = true
            settingsPreferences.edit().putBoolean("daily_reminder", true).apply()
            ReminderScheduler.setEnabled(context, true, reminderHour, reminderMinute)
        }
    }
    val bankQuestions = questions.filter { it.bank == selectedBank }
    val answered = bankQuestions.sumOf { it.answeredCount }
    val accuracy = if (answered == 0) 0 else bankQuestions.sumOf { it.correctCount } * 100 / answered

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp, 16.dp, 20.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        item { ScreenHeader("设置", "题库与应用偏好") }
        item {
            HohoGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        "当前正在使用",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                selectedBank,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${bankQuestions.size} 道题 · 正确率 $accuracy%",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("🦦", fontSize = 38.sp)
                    }
                    HorizontalDivider()
                    Text("直接切换题库", fontWeight = FontWeight.SemiBold)
                    banks.forEach { bank ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = InnerShape,
                            color = if (bank == selectedBank) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface,
                            contentColor = if (bank == selectedBank) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                            onClick = { viewModel.selectBank(bank) },
                        ) {
                            Row(
                                modifier = Modifier.padding(15.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(bank, fontWeight = FontWeight.Medium)
                                if (bank == selectedBank) Icon(Icons.Rounded.CheckCircle, null)
                            }
                        }
                    }
                }
            }
        }
        item {
            SettingsGroupTitle("题库", "创建、导入与维护")
            SettingsAction(
                icon = Icons.Rounded.Add,
                title = "新建题库",
                subtitle = "创建一个空题库，随后批量导入",
                onClick = { showCreateBank = true },
            )
            SettingsAction(
                icon = Icons.Rounded.UploadFile,
                title = "导入到当前题库",
                subtitle = "支持 JSON、TXT 和 Markdown",
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
            )
            if (banks.size > 1) {
                SettingsAction(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "删除当前题库",
                    subtitle = "同时删除进度、错题和考试记录",
                    destructive = true,
                    onClick = { showDeleteBank = true },
                )
            }
        }
        item {
            SettingsGroupTitle("学习与提醒", "安排自己的节奏")
            SettingsAction(
                icon = Icons.Rounded.Notifications,
                title = "每日刷题提醒",
                subtitle = if (reminderEnabled) {
                    "已开启 · 每天 %02d:%02d".format(reminderHour, reminderMinute)
                } else {
                    "已关闭 · 开启后每天提醒一次"
                },
                onClick = {},
                trailing = {
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { enabled ->
                            if (
                                enabled &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            } else {
                                reminderEnabled = enabled
                                settingsPreferences.edit()
                                    .putBoolean("daily_reminder", enabled)
                                    .apply()
                                ReminderScheduler.setEnabled(
                                    context,
                                    enabled,
                                    reminderHour,
                                    reminderMinute,
                                )
                            }
                        },
                    )
                },
            )
            SettingsAction(
                icon = Icons.Rounded.Timer,
                title = "提醒时间",
                subtitle = "点击选择 · 当前 %02d:%02d".format(reminderHour, reminderMinute),
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute ->
                            reminderHour = hour
                            reminderMinute = minute
                            settingsPreferences.edit()
                                .putInt("reminder_hour", hour)
                                .putInt("reminder_minute", minute)
                                .apply()
                            if (reminderEnabled) {
                                ReminderScheduler.setEnabled(context, true, hour, minute)
                            }
                        },
                        reminderHour,
                        reminderMinute,
                        true,
                    ).show()
                },
            )
            HohoGlassInnerSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showEditReminderMessage = true },
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "通知预览",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "点击编辑",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    Text("HOHO 来陪你刷题啦 🦦", fontWeight = FontWeight.SemiBold)
                    Text(
                        customReminderMessage.ifBlank {
                            "今天也为自己积累一点点，完成几道题，就比昨天更进一步！"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        if (customReminderMessage.isBlank()) {
                            "系统内置 100 条 · 每天随机且一轮内不重复"
                        } else {
                            "当前使用自定义鼓励语"
                        },
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
        item {
            SettingsGroupTitle("外观", "阅读更舒服")
            HohoGlassInnerSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("主题与字体", fontWeight = FontWeight.SemiBold)
                            Text(
                                "${when (themeMode) {
                                    ThemeMode.SYSTEM -> "跟随系统"
                                    ThemeMode.LIGHT -> "浅色模式"
                                    ThemeMode.DARK -> "深色模式"
                                }} · 字号 ${(fontScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            ThemeMode.SYSTEM to "跟随系统",
                            ThemeMode.LIGHT to "浅色",
                            ThemeMode.DARK to "深色",
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChanged(mode) },
                                label = {
                                    Text(
                                        text = label,
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Slider(
                        value = fontScale,
                        onValueChange = onFontScaleChanged,
                        valueRange = 0.9f..1.3f,
                        steps = 3,
                    )
                }
            }
        }
        item {
            SettingsGroupTitle("数据与备份", "离线数据由你掌控")
            SettingsAction(
                icon = Icons.Rounded.Download,
                title = "导出完整备份",
                subtitle = "包含题库、进度、错题、收藏和考试记录",
                onClick = {
                    backupContent = viewModel.createBackup()
                    val date = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                    backupLauncher.launch("HOHO-backup-$date.json")
                },
            )
            SettingsAction(
                icon = Icons.Rounded.Restore,
                title = "从备份恢复",
                subtitle = "用于手机、平板之间手动迁移",
                onClick = { restoreLauncher.launch(arrayOf("application/json")) },
            )
            SettingsAction(
                icon = Icons.Rounded.Storage,
                title = "本地数据库",
                subtitle = "完全离线 · 数据结构版本 3",
                onClick = {},
            )
        }
    }

    if (showCreateBank) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateBank = false },
            title = { Text("新建题库") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("题库名称") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.createBank(name)
                        showCreateBank = false
                    },
                ) { Text("创建") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateBank = false }) { Text("取消") }
            },
        )
    }
    if (showDeleteBank) {
        AlertDialog(
            onDismissRequest = { showDeleteBank = false },
            title = { Text("删除“$selectedBank”？") },
            text = { Text("该题库的做题进度、错题、收藏和考试记录也会一起删除。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteBank(selectedBank)
                        showDeleteBank = false
                    },
                ) { Text("彻底删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteBank = false }) { Text("取消") }
            },
        )
    }
    if (showEditReminderMessage) {
        var draft by remember(showEditReminderMessage) {
            mutableStateOf(customReminderMessage)
        }
        AlertDialog(
            onDismissRequest = { showEditReminderMessage = false },
            title = { Text("编辑通知鼓励语") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "留空时，HOHO 会从数据库内置的 100 条鼓励语中每日随机选择，一轮内不会重复。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 100) draft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("自定义鼓励语") },
                        supportingText = { Text("${draft.length}/100") },
                        minLines = 3,
                        maxLines = 5,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        customReminderMessage = draft.trim()
                        settingsPreferences.edit()
                            .putString("custom_reminder_message", customReminderMessage)
                            .remove("reminder_message_date")
                            .remove("reminder_message_text")
                            .apply()
                        showEditReminderMessage = false
                    },
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        customReminderMessage = ""
                        settingsPreferences.edit()
                            .remove("custom_reminder_message")
                            .remove("reminder_message_date")
                            .remove("reminder_message_text")
                            .apply()
                        showEditReminderMessage = false
                    },
                ) { Text("恢复系统随机") }
            },
        )
    }
    if (status != null) {
        AlertDialog(
            onDismissRequest = viewModel::clearImportResult,
            title = { Text("数据处理结果") },
            text = { Text(status.orEmpty()) },
            confirmButton = {
                TextButton(onClick = viewModel::clearImportResult) { Text("知道了") }
            },
        )
    }
}

@Composable
private fun SettingsGroupTitle(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsAction(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    HohoGlassInnerSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (destructive) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (destructive) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontWeight = FontWeight.SemiBold,
                    color = if (destructive) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (trailing != null) trailing()
            else Icon(Icons.Rounded.ChevronRight, null)
        }
    }
}

@Composable
private fun ScreenHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyState(emoji: String, title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(emoji, fontSize = 48.sp)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private fun formatTime(seconds: Int): String {
    val minutes = seconds.coerceAtLeast(0) / 60
    val remainder = seconds.coerceAtLeast(0) % 60
    return "%02d:%02d".format(minutes, remainder)
}
