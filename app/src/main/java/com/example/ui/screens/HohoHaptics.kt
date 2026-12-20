package com.example.ui.screens

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Question
import com.example.domain.ReviewQuestions

internal enum class TouchCue { TAB, RIGHT, WRONG }
internal enum class TouchStrength(val label: String, val duration: Long, val amplitude: Int) {
    LIGHT("轻", 14, 70), MEDIUM("中", 21, 130), STRONG("强", 29, 190),
}

// Keep the same rhythm on devices without amplitude control. Duration also scales there.
internal fun TouchCue.timings(strength: TouchStrength): LongArray {
    val pulse = strength.duration
    return when (this) {
        TouchCue.TAB -> longArrayOf(0, pulse + 13)
        TouchCue.RIGHT -> longArrayOf(0, pulse)
        TouchCue.WRONG -> longArrayOf(0, pulse, 72, pulse)
    }
}

private const val ENABLED = "touch_vibration"
private const val STRENGTH = "touch_strength"

internal class HohoHaptics(
    private val prefs: SharedPreferences? = null,
    private val play: (TouchCue, TouchStrength) -> Unit = { _, _ -> },
) {
    var enabled by mutableStateOf(prefs?.getBoolean(ENABLED, true) ?: true)
        private set
    private val saved = prefs?.getString(STRENGTH, null)
    var strength by mutableStateOf(TouchStrength.entries.find { it.name == saved } ?: TouchStrength.MEDIUM)
        private set

    fun toggle(value: Boolean) {
        enabled = value
        prefs?.edit()?.putBoolean(ENABLED, value)?.apply()
    }

    fun adjust(value: TouchStrength) {
        if (!enabled || strength == value) return
        strength = value
        prefs?.edit()?.putString(STRENGTH, value.name)?.apply()
        play(TouchCue.RIGHT, value)
    }

    fun tab() {
        if (enabled) play(TouchCue.TAB, strength)
    }

    fun answer(question: Question, answers: List<String>) {
        if (!enabled || answers.isEmpty() || !ReviewQuestions.canGrade(question)) return
        play(if (question.isAnswerCorrect(answers)) TouchCue.RIGHT else TouchCue.WRONG, strength)
    }

    // Single selections are final on touch. Multi-select checks are drafts until navigation.
    fun examAnswer(question: Question, before: List<String>, after: List<String>, leaving: Boolean) {
        if (leaving != (question.type == "multiple") || before.toSet() == after.toSet()) return
        answer(question, after)
    }
}

internal val LocalHohoHaptics = staticCompositionLocalOf { HohoHaptics() }

@Suppress("DEPRECATION")
internal fun deviceHaptics(context: Context, prefs: SharedPreferences): HohoHaptics {
    val app = context.applicationContext
    val vibrator = if (Build.VERSION.SDK_INT >= 31) {
        app.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else app.getSystemService(Vibrator::class.java)
    return HohoHaptics(prefs) { cue, strength ->
        // A disabled motor or an OEM restriction should never block an answer.
        try {
            if (vibrator?.hasVibrator() == true) vibrateTouch(app, vibrator, cue, strength)
        } catch (_: SecurityException) {
            // Some OEM settings can block the service even with VIBRATE declared.
        }
    }
}

@Suppress("DEPRECATION")
private fun vibrateTouch(context: Context, vibrator: Vibrator, cue: TouchCue, strength: TouchStrength) {
    val timings = cue.timings(strength)
    // Android 13+ routes USAGE_TOUCH through system haptic intensity and accessibility settings.
    if (Build.VERSION.SDK_INT < 33 && Settings.System.getInt(
            context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1,
        ) == 0
    ) return
    val audio = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    if (Build.VERSION.SDK_INT < 26) {
        vibrator.vibrate(timings, -1, audio)
        return
    }
    val amplitude = when {
        !vibrator.hasAmplitudeControl() -> VibrationEffect.DEFAULT_AMPLITUDE
        cue == TouchCue.TAB -> strength.amplitude + 65
        else -> strength.amplitude
    }
    val amplitudes = IntArray(timings.size) { if (it % 2 == 0) 0 else amplitude }
    val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
    if (Build.VERSION.SDK_INT >= 33) {
        val touch = VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_TOUCH).build()
        vibrator.vibrate(effect, touch)
    } else vibrator.vibrate(effect, audio)
}

@Composable
internal fun VibrationPreference() {
    val haptics = LocalHohoHaptics.current
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
            value = haptics.enabled, role = Role.Switch, onValueChange = haptics::toggle,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("震动", fontWeight = FontWeight.SemiBold)
            Text(
                "切换底栏时强震。答对震一次，答错震两次，考试和复习也会提示。",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(checked = haptics.enabled, onCheckedChange = null)
    }
    if (haptics.enabled) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("震动力度", style = MaterialTheme.typography.bodyMedium)
            TouchStrength.entries.forEach { level ->
                FilterChip(
                    modifier = Modifier.weight(1f),
                    selected = haptics.strength == level,
                    onClick = { haptics.adjust(level) },
                    label = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(level.label) } },
                )
            }
        }
    }
}
