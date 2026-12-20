package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.QuizTab
import kotlin.math.roundToInt

private val destinations = listOf(
    TabItem(QuizTab.HOME, "首页", Icons.Rounded.Home),
    TabItem(QuizTab.PRACTICE, "练习", Icons.Rounded.School),
    TabItem(QuizTab.EXAM, "考试", Icons.Rounded.Quiz),
    TabItem(QuizTab.REVIEW, "复习", Icons.Rounded.Bookmark),
    TabItem(QuizTab.SETTINGS, "设置", Icons.Rounded.Settings),
)

@Composable
internal fun HohoTabBar(
    selected: QuizTab,
    onSelected: (QuizTab) -> Unit,
    backdrop: GraphicsLayer?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.35f
    val index = destinations.indexOfFirst { it.tab == selected }.coerceAtLeast(0)
    val offset = if (LocalHohoMotion.current.enabled) {
        animateFloatAsState(index.toFloat(), tween(com.example.BuildConfig.MOTION_TAB_MS), label = "dock")
    } else null
    var drag by remember(index) { mutableStateOf<Float?>(null) }
    val haptics = LocalHohoHaptics.current
    val choose by rememberUpdatedState<(QuizTab) -> Unit>({ tab ->
        onSelected(tab)
        haptics.tab()
    })
    Box(
        modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)
            .height(68.dp)
            .shadow(6.dp, CircleShape, ambientColor = colors.primary.copy(alpha = .24f))
            .clip(CircleShape)
            .border(1.dp, if (dark) Color.White.copy(alpha = .14f) else Color.White, CircleShape),
    ) {
        // Only draw the cropped scenery into the blur layer. Icons and labels are siblings,
        // never children of that layer. Older devices use the opaque tonal surface instead.
        if (backdrop != null) {
            var origin by remember { mutableStateOf(Offset.Zero) }
            Box(
                Modifier.matchParentSize()
                    .onGloballyPositioned { origin = it.positionInRoot() }
                    .blur(16.dp)
                    .drawBehind {
                        if (drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
                            translate(-origin.x, -origin.y) { drawLayer(backdrop) }
                        }
                    },
            )
        }
        Box(
            Modifier.matchParentSize()
                .drawBehind {
                    val glass = backdrop != null && drawContext.canvas.nativeCanvas.isHardwareAccelerated
                    drawRect(colors.surface.copy(alpha = if (glass) .76f else 1f))
                }
                .padding(6.dp)
                .pointerInput(index) {
                    detectHorizontalDragGestures(
                        onDragStart = { drag = index.toFloat() },
                        onDragCancel = { drag = null },
                        onDragEnd = {
                            val target = drag?.roundToInt()
                            drag = null
                            if (target != null && target != index) choose(destinations[target].tab)
                        },
                    ) { change, dx ->
                        change.consume()
                        drag = ((drag ?: index.toFloat()) + dx * destinations.size / size.width.coerceAtLeast(1))
                            .coerceIn(0f, destinations.lastIndex.toFloat())
                    }
                },
        ) {
            Box(
                Modifier.fillMaxHeight().fillMaxWidth(1f / destinations.size)
                    .graphicsLayer { translationX = (drag ?: offset?.value ?: index.toFloat()) * size.width }
                    .background(colors.primaryContainer, CircleShape),
            )
            Row(Modifier.fillMaxSize().selectableGroup()) {
                destinations.forEach { item ->
                    val active = item.tab == selected
                    val tint = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                            .selectable(active, role = Role.Tab) { if (!active) choose(item.tab) },
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                        Text(item.label, color = tint, style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                    }
                }
            }
        }
    }
}
