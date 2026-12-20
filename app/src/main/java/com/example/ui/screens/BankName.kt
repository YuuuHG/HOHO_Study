package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.delay

/** Keep the count/chevron stationary. Only overflow scrolls; with motion off it can be read by hand. */
@Composable
internal fun BankName(
    name: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = LocalContentColor.current,
) {
    key(name) {
        val scroll = rememberScrollState()
        val distance = scroll.maxValue
        val animate = LocalHohoMotion.current.enabled
        LaunchedEffect(distance, animate) {
            if (distance == Int.MAX_VALUE) return@LaunchedEffect // Not measured yet.
            scroll.scrollTo(0)
            if (distance == 0 || !animate) return@LaunchedEffect
            while (true) {
                delay(com.example.BuildConfig.MOTION_BANK_PAUSE_MS.toLong())
                scroll.animateScrollTo(distance, tween(com.example.BuildConfig.MOTION_BANK_SCROLL_MS, easing = LinearEasing))
                delay(com.example.BuildConfig.MOTION_BANK_PAUSE_MS.toLong())
                scroll.animateScrollTo(0, tween(com.example.BuildConfig.MOTION_BANK_SCROLL_MS, easing = LinearEasing))
            }
        }
        Text(
            name, modifier = modifier.horizontalScroll(scroll), maxLines = 1,
            softWrap = false, style = style, color = color,
        )
    }
}
