package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.motion.AlertDialog
import com.example.ui.motion.TextButton

/** Inline text belongs to the page's scroll area; only the dialog scrolls independently. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuestionExplanation(
    explanation: String,
    heading: @Composable () -> Unit = { Text("解析", fontWeight = FontWeight.Bold) },
    extraAction: (@Composable () -> Unit)? = null,
) {
    var expanded by rememberSaveable(explanation) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Keep actions together on the next line if the status needs the full width.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically) {
                heading()
            }
            if (extraAction != null || explanation.isNotBlank()) {
                Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically) {
                    extraAction?.invoke()
                    if (explanation.isNotBlank()) {
                        TextButton(onClick = { expanded = true }) { Text("完整解析") }
                    }
                }
            }
        }
        Text(
            text = explanation.ifBlank { "这道题暂时没有解析。" },
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    if (expanded && explanation.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { expanded = false },
            title = { Text("完整解析") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text(explanation, Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(onClick = { expanded = false }) { Text("知道了") } },
        )
    }
}
