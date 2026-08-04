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

@Composable
internal fun ExamScreen(viewModel: QuizViewModel) {
    val examState by viewModel.examState.collectAsStateWithLifecycle()
    when (examState) {
        ExamState.IDLE -> ExamSetupScreen(viewModel)
        ExamState.IN_PROGRESS -> ExamInProgressScreen(viewModel)
        ExamState.FINISHED -> ExamResultScreen(viewModel)
    }
}

@Composable
internal fun ExamSetupScreen(viewModel: QuizViewModel) {
    val selectedBank by viewModel.selectedBank.collectAsStateWithLifecycle()
    var singleCount by rememberSaveable { mutableIntStateOf(50) }
    var trueFalseCount by rememberSaveable { mutableIntStateOf(50) }
    var multipleCount by rememberSaveable { mutableIntStateOf(20) }
    var duration by rememberSaveable { mutableIntStateOf(120) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 124.dp),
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
internal fun StepperRow(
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
internal fun ExamInProgressScreen(viewModel: QuizViewModel) {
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
            .padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = FloatingTabBarClearance),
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
internal fun ExamResultScreen(viewModel: QuizViewModel) {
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
                contentPadding = PaddingValues(bottom = 116.dp),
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
