package com.example.ui.screens

import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.displayCutoutPadding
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
        LocalDensity provides Density(baseDensity.density, fontScale),
        LocalHohoHaptics provides remember(context, preferences) { deviceHaptics(context, preferences) },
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
internal fun QuizAppScaffold(
    viewModel: QuizViewModel,
    fontScale: Float,
    onFontScaleChanged: (Float) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
) = ProvideHohoMotion {
    val motionEnabled = LocalHohoMotion.current.enabled
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val studyDays by viewModel.studyDaysFiltered.collectAsStateWithLifecycle()
    val selectedBank by viewModel.selectedBank.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("hoho_preferences", Context.MODE_PRIVATE)
    }
    val todayKey = rememberTodayKey()
    val examState by viewModel.examState.collectAsStateWithLifecycle()
    val inExam = currentTab == QuizTab.EXAM && examState == ExamState.IN_PROGRESS
    val showDock = !inExam && WindowInsets.ime.getBottom(LocalDensity.current) == 0
    val backdrop = if (showDock && !LocalHohoMotion.current.lowMemory && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        LocalView.current.isHardwareAccelerated
    ) {
        rememberGraphicsLayer()
    } else null
    val examSetupState = rememberSaveableStateHolder()
    val todayCount = studyDays.firstOrNull {
        it.dateKey == todayKey && it.bank == selectedBank
    }?.answeredCount ?: 0
    var previousTab by remember { mutableStateOf<QuizTab?>(null) }
    var celebrationTrigger by remember { mutableIntStateOf(0) }
    var celebrationRunning by remember { mutableStateOf(false) }
    val reviewState = rememberSaveableStateHolder()
    val practiceState = rememberSaveableStateHolder()

    LaunchedEffect(todayCount, todayKey, currentTab, selectedBank, motionEnabled) {
        val goalReached = todayCount >= 30
        val firstDailyGoal = goalReached &&
            preferences.getString("goal_celebration_date", "") != todayKey
        if (firstDailyGoal) {
            preferences.edit().putString("goal_celebration_date", todayKey).apply()
        }
        val shouldCelebrate = shouldStartGoalCelebration(
            goalReached = goalReached,
            isHome = currentTab == QuizTab.HOME,
            wasHome = previousTab == QuizTab.HOME,
            isRunning = celebrationRunning,
            firstDailyGoal = firstDailyGoal,
        )
        previousTab = currentTab
        if (!motionEnabled) {
            celebrationRunning = false
        } else if (shouldCelebrate) {
            celebrationRunning = true
            celebrationTrigger++
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop == null) Modifier else Modifier.drawWithContent {
                        if (drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
                            backdrop.record { this@drawWithContent.drawContent() }
                            drawLayer(backdrop)
                        } else {
                            // A bitmap screenshot can request a software draw even for an accelerated window.
                            drawContent()
                        }
                    })
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 840.dp)
                        .fillMaxWidth(),
                ) {
                    when (currentTab) {
                        QuizTab.HOME -> HomeScreen(viewModel, todayKey)
                        QuizTab.PRACTICE -> practiceState.SaveableStateProvider(selectedBank) {
                            PracticeScreen(viewModel)
                        }
                        QuizTab.EXAM -> examSetupState.SaveableStateProvider(selectedBank) {
                            ExamScreen(viewModel)
                        }
                        QuizTab.REVIEW -> reviewState.SaveableStateProvider(selectedBank) {
                            ReviewScreen(viewModel)
                        }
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
            if (showDock) {
                HohoTabBar(
                    selected = currentTab,
                    onSelected = viewModel::selectTab,
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .navigationBarsPadding().displayCutoutPadding().widthIn(max = 600.dp),
                )
            }
            if (motionEnabled && celebrationRunning) {
                ConfettiCelebration(
                    trigger = celebrationTrigger,
                    onFinished = { celebrationRunning = false },
                )
            }
        }
    }
}
