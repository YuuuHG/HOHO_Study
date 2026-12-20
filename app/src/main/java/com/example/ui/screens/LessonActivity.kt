package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeMode

/**
 * Use the activity's real content bounds, even when a lesson was launched from a dialog.
 * Only the two bundled resources can be opened. Back returns to the original screen.
 */
class LessonActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lesson = Lesson.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_LESSON) }
            ?: Lesson.GUIDE
        val prefs = getSharedPreferences("hoho_preferences", MODE_PRIVATE)
        val dark = when (prefs.getString("theme_mode", null)) {
            ThemeMode.LIGHT.name -> false
            ThemeMode.DARK.name -> true
            else -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }
        val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
            else SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        val scale = prefs.getFloat("font_scale", 1f)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, LocalDensity.current.fontScale * scale)) {
                MyApplicationTheme(darkTheme = dark) {
                    ProvideHohoMotion { LessonPlayer(lesson, close = ::finish) }
                }
            }
        }
    }

    companion object {
        internal const val EXTRA_LESSON = "com.example.lesson"

        internal fun open(context: Context, lesson: Lesson) {
            context.startActivity(Intent(context, LessonActivity::class.java)
                .putExtra(EXTRA_LESSON, lesson.name)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
        }
    }
}
