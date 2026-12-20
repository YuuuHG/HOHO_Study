package com.example.ui.screens

import android.app.ActivityManager
import android.content.Context
import com.example.BuildConfig as Motion
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.material3.Text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.roundToLong
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.R

internal data class MotionPolicy(
    val requested: Boolean = true,
    val systemAllowed: Boolean = true,
    val lowMemory: Boolean = false,
    val setRequested: (Boolean) -> Unit = {},
) {
    val enabled get() = requested && systemAllowed && !lowMemory
}

internal val LocalHohoMotion = compositionLocalOf { MotionPolicy() }
private const val MOTION_KEY = "interface_motion"

/** Keep the user's choice independent of Android's temporary 'Remove animations' setting. */
@Composable
internal fun ProvideHohoMotion(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("hoho_preferences", Context.MODE_PRIVATE) }
    var requested by remember(preferences) { mutableStateOf(preferences.getBoolean(MOTION_KEY, true)) }
    val resolver = context.contentResolver
    val setting = Settings.Global.ANIMATOR_DURATION_SCALE
    fun systemAllowsMotion() = runCatching {
        Settings.Global.getFloat(resolver, setting, 1f) > 0f
    }.getOrDefault(true)
    var allowed by remember(resolver) { mutableStateOf(systemAllowsMotion()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { allowed = systemAllowsMotion() }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(setting), false, observer)
        allowed = systemAllowsMotion()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    val lowMemory = remember(context) { context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true }
    val motion = remember(requested, allowed, preferences, lowMemory) {
        MotionPolicy(requested, allowed, lowMemory) {
            requested = it
            preferences.edit().putBoolean(MOTION_KEY, it).apply()
        }
    }
    CompositionLocalProvider(LocalHohoMotion provides motion, content = content)
}

@Composable
internal fun Modifier.pressFeedback(source: InteractionSource): Modifier {
    if (!LocalHohoMotion.current.enabled) return this
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) Motion.MOTION_PRESS_SCALE else 1f, tween(Motion.MOTION_PRESS_MS), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Only move the incoming reading area. No outgoing answer controls remain tappable. */
@Composable
internal fun Modifier.questionEntry(id: Int): Modifier {
    if (!LocalHohoMotion.current.enabled) return this
    val progress = remember(id) { Animatable(0f) }
    LaunchedEffect(progress) { progress.animateTo(1f, tween(Motion.MOTION_QUESTION_MS)) }
    return graphicsLayer {
        translationY = 4.dp.toPx() * (1f - progress.value)
        alpha = .86f + .14f * progress.value
    }
}

@Composable
internal fun optionColor(questionId: Int, target: Color): Color {
    if (!LocalHohoMotion.current.enabled) return target
    return key(questionId) { animateColorAsState(target, tween(Motion.MOTION_OPTION_MS), label = "option").value }
}

@Composable
internal fun questionProgress(index: Int, count: Int): () -> Float {
    val target = ((index + 1).toFloat() / count.coerceAtLeast(1)).coerceIn(0f, 1f)
    if (!LocalHohoMotion.current.enabled) return { target }
    val progress = animateFloatAsState(target, tween(Motion.MOTION_PROGRESS_MS), label = "question progress")
    return { progress.value }
}

/** The feedback clock lives above the scrolling result, so reopening it can't replay a success. */
@Composable
internal fun rememberCorrectFeedback(freshCorrectAnswer: Boolean): () -> Float {
    if (!freshCorrectAnswer) return { 1f }
    val enabled = LocalHohoMotion.current.enabled
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(progress, enabled) {
        if (!enabled) progress.snapTo(1f)
        else if (progress.value < 1f) progress.animateTo(1f, tween(Motion.MOTION_CHECK_MS, easing = LinearEasing))
    }
    return { progress.value }
}

@Composable
internal fun CorrectAnswerMark(progress: () -> Float) {
    val size = Modifier.size(22.dp)
    if (LocalHohoMotion.current.enabled) {
        val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.hoho_check))
        if (composition != null) {
            LottieAnimation(
                composition = composition,
                progress = progress,
                modifier = size.background(Color(0xFFDBEAFE), CircleShape),
            )
            return
        }
    }
    Icon(Icons.Rounded.CheckCircle, null, size, tint = MaterialTheme.colorScheme.primary)
}

@Composable
internal fun Modifier.dialogEntry(): Modifier {
    if (!LocalHohoMotion.current.enabled) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(progress) { progress.animateTo(1f, tween(Motion.MOTION_DIALOG_MS)) }
    return graphicsLayer {
        alpha = progress.value
        scaleX = Motion.MOTION_DIALOG_SCALE + (1f - Motion.MOTION_DIALOG_SCALE) * alpha
        scaleY = scaleX
    }
}

@Composable
internal fun Modifier.optionEntry(): Modifier {
    if (!LocalHohoMotion.current.enabled) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(progress) { progress.animateTo(1f, tween(Motion.MOTION_OPTION_MS)) }
    return graphicsLayer { alpha = progress.value }
}

@Composable
internal fun Modifier.monthEntry(month: String): Modifier {
    if (!LocalHohoMotion.current.enabled) return this
    var previous by remember { mutableStateOf(month) }
    val offset = remember(month) { Animatable(month.compareTo(previous).coerceIn(-1, 1).toFloat()) }
    LaunchedEffect(month) {
        previous = month
        if (offset.value != 0f) offset.animateTo(0f, tween(Motion.MOTION_CALENDAR_MS))
    }
    return graphicsLayer { translationX = 18.dp.toPx() * offset.value }
}

private val numericPart = Regex("""\d+(?:\.\d+)?""")

/** Keep the real value in accessibility, and never interpolate commands, dates or timers. */
@Composable
internal fun MotionStatistic(value: String, style: TextStyle, fontWeight: FontWeight? = null, color: Color = Color.Unspecified) {
    val enabled = LocalHohoMotion.current.enabled
    val parts = remember(value) { numericPart.findAll(value).toList() }
    if (!enabled || parts.isEmpty()) {
        Text(value, style = style, fontWeight = fontWeight, color = color)
        return
    }
    val numbers = parts.map { part ->
        val decimals = part.value.substringAfter('.', "").length
        val factor = when (decimals) { 0 -> 1; 1 -> 10; else -> 100 }
        val target = part.value.toFloat()
        val animated by animateFloatAsState(target, tween(Motion.MOTION_NUMBER_MS), label = "study statistic")
        if (animated == target) part.value else {
            val units = (animated * factor).roundToLong()
            if (factor == 1) units.toString() else "${units / factor}.${(units % factor).toString().padStart(decimals, '0')}"
        }
    }
    var index = 0
    val display = numericPart.replace(value) { numbers[index++] }
    Text(display, modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(value) },
        style = style, fontWeight = fontWeight, color = color)
}
