package com.example.reminder

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlin.random.Random

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val encouragements = listOf(
            "今天也进步一点点，完成 30 道题就很棒！",
            "水獭 HOHO 已经抱好题库啦，一起专注一会儿吧。",
            "不用一下子做到完美，今天认真刷几题也是进步。",
            "来和 HOHO 打个卡吧，稳稳积累会越来越厉害！",
        )
        val encouragement = encouragements[Random.nextInt(encouragements.size)]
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
