package com.example.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.example.ui.motion.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.ui.motion.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.model.StudyDay
import com.example.domain.StudyCalendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun rememberTodayKey(): String {
    fun now() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val context = LocalContext.current
    var today by remember { mutableStateOf(now()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { today = now() }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { today = now() }
        }
        val dates = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, dates, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return today
}

@Composable
internal fun MonthlyStudyCalendar(
    studyDays: List<StudyDay>,
    banks: List<String>,
    today: String,
    selectedBank: String,
    onSelectBank: (String) -> Unit,
) {
    var chosenDay by rememberSaveable { mutableStateOf<String?>(null) }
    var allBanks by rememberSaveable(selectedBank) { mutableStateOf(false) }
    var showFilter by rememberSaveable { mutableStateOf(false) }
    val bank = selectedBank.takeUnless { allBanks }
    val date = chosenDay?.takeIf { it < today } ?: today
    val month = remember(date, studyDays, bank) { StudyCalendar(date, studyDays, bank) }
    val details = remember(month, banks) { month.breakdown(banks) }

    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("学习日历", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            TextButton(
                onClick = { showFilter = true },
                modifier = Modifier.weight(1f, fill = false).padding(start = 12.dp),
            ) {
                BankName(
                    if (bank == "全部题库") "单库：$bank" else bank ?: "全部题库",
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(Icons.Rounded.ExpandMore, "筛选日历题库", Modifier.size(20.dp))
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${month.year} 年 ${month.month} 月",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "${month.total} 题 · ${month.activeDays} 天 · ${month.exams} 场考试",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { chosenDay = month.moveMonth(-1, today) }) {
                Icon(Icons.Rounded.ChevronLeft, "上个月")
            }
            TextButton(onClick = { chosenDay = null }, enabled = date != today) { Text("今天") }
            IconButton(
                onClick = { chosenDay = month.moveMonth(1, today) },
                enabled = date.take(7) < today.take(7),
            ) {
                Icon(Icons.Rounded.ChevronRight, "下个月")
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { weekday ->
                Text(
                    weekday, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(Modifier.fillMaxWidth().monthEntry(date.take(7))) {
            repeat(month.weekCount) { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    repeat(7) { column ->
                        val day = week * 7 + column - month.firstColumn + 1
                        if (day in 1..month.daysInMonth) {
                            val key = month.dayKey(day)
                            CalendarDayCell(
                                modifier = Modifier.weight(1f), day = day,
                                count = month.counts[key] ?: 0,
                                selected = date == key, today = today == key, enabled = key <= today,
                                onClick = { chosenDay = key.takeUnless { it == today } },
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${month.month} 月 ${month.day} 日" + if (date == today) " · 今天" else "",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
            )
            MotionStatistic(
                "共 ${details.sumOf { it.second }} 题", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        details.forEach { (name, count) ->
            val highlight = name == selectedBank
            val color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BankName(
                    name, modifier = Modifier.weight(1f), color = color,
                    style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                )
                MotionStatistic("$count 题", color = color, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    if (showFilter) {
        BankPickerDialog(
            banks = banks, selected = bank, calendar = true,
            onSelect = {
                allBanks = it == null
                if (it != null && it != selectedBank) onSelectBank(it)
                showFilter = false
            },
            onDismiss = { showFilter = false },
        )
    }
}

@Composable
private fun CalendarDayCell(
    modifier: Modifier,
    day: Int,
    count: Int,
    selected: Boolean,
    today: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val foreground = when {
        selected -> colors.onPrimary
        !enabled -> colors.onSurface.copy(alpha = 0.38f)
        count > 0 -> colors.onPrimaryContainer
        today -> colors.primary
        else -> colors.onSurface
    }
    Surface(
        shape = shape,
        modifier = modifier.padding(2.dp).clip(shape)
            .selectable(selected = selected, enabled = enabled, onClick = onClick)
            .then(if (today && !selected) Modifier.border(1.dp, colors.primary, shape) else Modifier)
            .semantics {
                contentDescription = (if (today) "今天，" else "") + "${day}日，作答 ${count} 题"
            },
        color = when {
            selected -> colors.primary
            count > 0 -> colors.primaryContainer
            else -> Color.Transparent
        },
        contentColor = foreground,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp).clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                day.toString(), style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected || today) FontWeight.Bold else FontWeight.Medium,
            )
            if (count > 0) {
                Text(
                    if (count > 999) "999+" else count.toString(),
                    style = MaterialTheme.typography.labelSmall, maxLines = 1,
                )
            }
        }
    }
}
