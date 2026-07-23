package com.example.reminder

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.model.EncouragementMessageDefaults
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                showNotification(context, resolveMessage(context))
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun resolveMessage(context: Context): String {
        val preferences =
            context.getSharedPreferences("hoho_preferences", Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (preferences.getString("reminder_message_date", "") == today) {
            return preferences.getString("reminder_message_text", "").orEmpty()
                .ifBlank { EncouragementMessageDefaults.all.first().text }
        }

        val custom = preferences.getString("custom_reminder_message", "").orEmpty().trim()
        val message = if (custom.isNotEmpty()) {
            custom
        } else {
            var usedIds = preferences.getStringSet("reminder_used_ids", emptySet())
                .orEmpty()
                .mapNotNull(String::toIntOrNull)
                .toSet()
            if (usedIds.size >= EncouragementMessageDefaults.all.size) usedIds = emptySet()
            val excluded = usedIds.ifEmpty { setOf(-1) }
            val selected = AppDatabase.getDatabase(context)
                .questionDao()
                .getRandomEncouragement(excluded.toList())
                ?: EncouragementMessageDefaults.all.first { it.id !in usedIds }
            preferences.edit()
                .putStringSet("reminder_used_ids", (usedIds + selected.id).map(Int::toString).toSet())
                .apply()
            selected.text
        }
        preferences.edit()
            .putString("reminder_message_date", today)
            .putString("reminder_message_text", message)
            .apply()
        return message
    }

    private fun showNotification(context: Context, encouragement: String) {
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("HOHO 来陪你刷题啦 🦦")
            .setContentText(encouragement)
            .setStyle(NotificationCompat.BigTextStyle().bigText(encouragement))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java)
            .notify(2030, notification)
    }
}
