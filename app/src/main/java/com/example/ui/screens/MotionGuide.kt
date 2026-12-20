package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.BuildConfig as T
import com.example.ui.motion.AlertDialog
import com.example.ui.motion.TextButton

@Composable
internal fun MotionGuide() {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }) { Text("查看动效说明") }
    if (!open) return
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("HOHO 动效说明") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("HOHO Motion Design System", style = MaterialTheme.typography.titleSmall)
                listOf(
                    "按钮按下 · 缩至 ${(T.MOTION_PRESS_SCALE * 100).toInt()}%" to T.MOTION_PRESS_MS,
                    "选项 · 颜色与图标" to T.MOTION_OPTION_MS,
                    "导航 · 指示器滑动" to T.MOTION_TAB_MS,
                    "切题 · 轻移淡入" to T.MOTION_QUESTION_MS,
                    "弹窗 · 缩放淡入" to T.MOTION_DIALOG_MS,
                    "日历 · 水平切月" to T.MOTION_CALENDAR_MS,
                    "统计 · 数字变化" to T.MOTION_NUMBER_MS,
                    "答题进度" to T.MOTION_PROGRESS_MS,
                    "答对 · 勾选提示" to T.MOTION_CHECK_MS,
                ).forEach { (name, time) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(name, Modifier.weight(1f))
                        Text("$time 毫秒", color = MaterialTheme.colorScheme.primary)
                    }
                }
                Text("达标礼花独立播放一轮，切页不中断，未落完不重复。礼花不会触发震动。")
                Text("关闭动效后，仍可通过文字、图标和颜色查看结果。震动可以单独设置。")
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text("知道了") } },
    )
}
