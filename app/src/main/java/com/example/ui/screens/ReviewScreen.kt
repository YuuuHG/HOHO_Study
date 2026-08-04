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
internal fun ReviewScreen(viewModel: QuizViewModel) {
    val errors by viewModel.errorQuestionsFiltered.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteQuestionsFiltered.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableStateOf("errors") }
    var unmasteredOnly by rememberSaveable { mutableStateOf(true) }
    var showResetErrors by rememberSaveable { mutableStateOf(false) }
    var showResetFavorites by rememberSaveable { mutableStateOf(false) }
    val source = if (mode == "errors") errors else favorites
    val questions = if (mode == "errors" && unmasteredOnly) source.filterNot { it.isMastered } else source

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 20.dp,
                top = 16.dp,
                end = 20.dp,
                bottom = FloatingTabBarClearance,
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "复习",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            val canReset = if (mode == "errors") errors.isNotEmpty() else favorites.isNotEmpty()
            OutlinedButton(
                onClick = {
                    if (mode == "errors") showResetErrors = true
                    else showResetFavorites = true
                },
                modifier = Modifier.height(36.dp),
                enabled = canReset,
                contentPadding = PaddingValues(horizontal = 10.dp),
                shape = InnerShape,
            ) {
                Icon(
                    Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    if (mode == "errors") "重置错题" else "重置收藏",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Text(
            "错题历史永久保留，答对后标记已掌握",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
    }

    if (showResetErrors) {
        AlertDialog(
            onDismissRequest = { showResetErrors = false },
            title = { Text("重置全部错题？") },
            text = {
                Text("将清除当前题库的全部错题、错误次数和已掌握标记；题目、收藏和普通练习进度不会删除。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetErrorProgress()
                        showResetErrors = false
                    },
                ) {
                    Text("确认重置", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetErrors = false }) {
                    Text("取消")
                }
            },
        )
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
