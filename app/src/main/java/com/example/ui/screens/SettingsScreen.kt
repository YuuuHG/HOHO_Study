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
import androidx.compose.foundation.selection.toggleable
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
import com.example.ui.motion.AlertDialog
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
import com.example.ui.motion.TextButton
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
import androidx.compose.ui.semantics.Role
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
import com.example.domain.studyTotals
import com.example.reminder.ReminderScheduler
import com.example.ui.documents.rememberSettingsDocumentActions
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.ExamState
import com.example.ui.viewmodel.QuizTab
import com.example.ui.viewmodel.QuizViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
internal fun MotionPreferenceRow() {
    val motion = LocalHohoMotion.current
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
            value = motion.requested, role = Role.Switch, onValueChange = motion.setRequested,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("界面动效", fontWeight = FontWeight.SemiBold)
            Text(
                when {
                    !motion.requested -> "使用静态反馈，关闭礼花"
                    motion.lowMemory -> "设备内存受限，当前使用静态反馈"
                    !motion.systemAllowed -> "系统已关闭动画，当前使用静态反馈"
                    else -> "翻题、答题反馈与庆祝礼花"
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(checked = motion.requested, onCheckedChange = null)
    }
}

@Composable
internal fun SettingsScreen(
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
    val currentQuestions by viewModel.currentBankQuestions.collectAsStateWithLifecycle()
    val bankQuestions = currentQuestions.takeIf { it.firstOrNull()?.bank == selectedBank }.orEmpty()
    val status by viewModel.importResultState.collectAsStateWithLifecycle()
    var showCreateBank by remember { mutableStateOf(false) }
    var showDeleteBank by remember { mutableStateOf(false) }
    var showEditReminderMessage by remember { mutableStateOf(false) }
    val documentActions = rememberSettingsDocumentActions(viewModel, selectedBank)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderEnabled = true
            settingsPreferences.edit().putBoolean("daily_reminder", true).apply()
            ReminderScheduler.setEnabled(context, true, reminderHour, reminderMinute)
        }
    }
    val days by viewModel.studyDaysFiltered.collectAsStateWithLifecycle()
    val totals = remember(days, bankQuestions, selectedBank) {
        studyTotals(days.filter { it.bank == selectedBank }, bankQuestions)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, FloatingTabBarClearance),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { ScreenHeader("设置", "题库与应用偏好") }
        item {
            SettingsGroupTitle("直接切换题库")
            Column(
                Modifier.fillMaxWidth().clip(OuterShape).background(MaterialTheme.colorScheme.surface)
                    .padding(4.dp),
            ) {
                banks.forEach { bank ->
                    val active = selectedBank == bank
                    Surface(
                        selected = active,
                        onClick = { if (!active) viewModel.selectBank(bank) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = InnerShape,
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                    ) {
                        Row(
                            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                BankName(bank, style = MaterialTheme.typography.titleMedium)
                                if (active) {
                                    Text(
                                        "${bankQuestions.size} 道题 · " + if (totals.answered == 0L) "尚未作答" else "正确率 ${totals.accuracy}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            if (active) Icon(Icons.Rounded.CheckCircle, "当前题库", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        item {
            SettingsGroupTitle("题库管理")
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
                onClick = documentActions.importQuestions,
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
        item { LearningVideos() }
        item {
            SettingsGroupTitle("学习与提醒")
            SettingsAction(
                icon = Icons.Rounded.Notifications,
                title = "每日刷题提醒",
                subtitle = if (reminderEnabled) {
                    "已开启 · 每天 %02d:%02d".format(reminderHour, reminderMinute)
                } else {
                    "已关闭 · 开启后每天提醒一次"
                },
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
                modifier = Modifier.fillMaxWidth(),
                onClick = { showEditReminderMessage = true },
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
            SettingsGroupTitle("外观与触感")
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
                    MotionPreferenceRow()
                    MotionGuide()
                    HorizontalDivider()
                    VibrationPreference()
                }
            }
        }
        item {
            SettingsGroupTitle("数据与备份")
            SettingsAction(
                icon = Icons.Rounded.Download,
                title = "导出完整备份",
                subtitle = "包含题库、进度、错题、收藏和考试记录",
                onClick = documentActions.exportBackup,
            )
            SettingsAction(
                icon = Icons.Rounded.Restore,
                title = "从备份恢复",
                subtitle = "用于手机、平板之间手动迁移",
                onClick = documentActions.restoreBackup,
            )
            SettingsAction(
                icon = Icons.Rounded.Storage,
                title = "本地数据库",
                subtitle = "完全离线 · 数据结构版本 4",
            )
        }
    }

    if (showCreateBank) {
        var name by remember { mutableStateOf("") }
        var saving by remember { mutableStateOf(false) }
        var message by remember { mutableStateOf<String?>(null) }
        val duplicate = name.trim() in banks
        val error = if (duplicate) "已有同名题库，请换一个名称" else message
        AlertDialog(
            onDismissRequest = { if (!saving) showCreateBank = false },
            title = { Text("新建题库") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; message = null },
                    label = { Text("题库名称") },
                    singleLine = true,
                    enabled = !saving,
                    isError = error != null,
                    supportingText = { Text(error ?: "创建后将切换到新题库。") },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !saving && name.isNotBlank() && !duplicate,
                    onClick = {
                        saving = true
                        viewModel.createBank(name) { failure ->
                            saving = false
                            if (failure == null) showCreateBank = false else message = failure
                        }
                    },
                ) { Text(if (saving) "创建中" else "创建") }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { showCreateBank = false }) { Text("取消") }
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
internal fun SettingsGroupTitle(title: String) {
    Text(
        title, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
internal fun SettingsAction(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    destructive: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    HohoGlassInnerSurface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 3.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(icon, null, tint = if (destructive) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (trailing != null) trailing()
            else if (onClick != null) Icon(Icons.Rounded.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun ScreenHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
        if (subtitle.isNotBlank()) {
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun EmptyState(emoji: String, title: String, subtitle: String) {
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

internal fun formatTime(seconds: Int): String {
    val minutes = seconds.coerceAtLeast(0) / 60
    val remainder = seconds.coerceAtLeast(0) % 60
    return "%02d:%02d".format(minutes, remainder)
}
