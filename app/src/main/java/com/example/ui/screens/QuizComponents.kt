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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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

internal val OuterShape = RoundedCornerShape(12.dp)
internal val InnerShape = RoundedCornerShape(8.dp)

internal data class TabItem(
    val tab: QuizTab,
    val label: String,
    val icon: ImageVector,
)

internal data class ConfettiParticle(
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

internal enum class CelebrationShape {
    RIBBON,
    STAR,
    HEART,
    SPARKLE,
}

internal data class ShapeConfettiParticle(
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

internal const val ConfettiSpraySeconds = 0.18f
internal const val ConfettiMotionSeconds = 4.15f
internal const val ConfettiTotalSeconds = ConfettiSpraySeconds + ConfettiMotionSeconds
internal const val ExamConfettiSpraySeconds = 0.28f
internal const val ExamConfettiMotionSeconds = 4.1f
internal const val ExamConfettiTotalSeconds =
    ExamConfettiSpraySeconds + ExamConfettiMotionSeconds
internal val FloatingTabBarClearance = 112.dp

internal fun clampUnit(value: Float): Float = value.coerceIn(0f, 1f)

internal fun smoothStep(value: Float): Float {
    val progress = clampUnit(value)
    return progress * progress * (3f - 2f * progress)
}

internal fun shouldStartGoalCelebration(
    goalReached: Boolean,
    isHome: Boolean,
    wasHome: Boolean,
    isRunning: Boolean,
    firstDailyGoal: Boolean,
): Boolean = goalReached &&
    isHome &&
    !isRunning &&
    (!wasHome || firstDailyGoal)


@Composable
internal fun HohoTabBar(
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
                            .semantics { this.selected = isSelected }
                            .clickable(role = Role.Tab) { onSelected(item.tab) },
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
internal fun HohoGlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = OuterShape,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    Box(
        modifier = modifier
            .shadow(
                elevation = 2.dp,
                shape = shape,
                ambientColor = if (isDark) Color.Black.copy(alpha = 0.34f)
                else Color(0x262A68A3),
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.60f),
                shape = shape,
            ),
        content = content,
    )
}

@Composable
internal fun HohoGlassInnerSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "corporate-card-press",
    )
    var focused by remember { mutableStateOf(false) }
    val clickableModifier = if (onClick == null) {
        modifier
    } else {
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .onFocusChanged { focused = it.isFocused }
            .then(
                if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, InnerShape)
                else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
    }
    HohoGlassCard(
        modifier = clickableModifier,
        shape = InnerShape,
        content = content,
    )
}
