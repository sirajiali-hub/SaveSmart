package com.example.savesmart

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Savings reminders.
 * An alarm wakes the app every evening at 7 pm. It then checks each goal:
 *   Daily    -> remind every day
 *   Weekly   -> remind on Mondays
 *   HELB day -> remind on the 1st of the month
 * Goals that are already reached get no reminder.
 */
object Reminders {
    private const val CHANNEL = "savings_reminders"

    fun schedule(context: Context) {
        createChannel(context)
        var first = LocalDateTime.of(LocalDate.now(), LocalTime.of(19, 0))
        if (first.isBefore(LocalDateTime.now())) first = first.plusDays(1)
        val millis = first.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = PendingIntent.getBroadcast(
            context, 0, Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarm.setInexactRepeating(AlarmManager.RTC_WAKEUP, millis, AlarmManager.INTERVAL_DAY, pending)
    }

    private fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "Savings reminders", NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = "Reminders to save towards your goals"
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun isDue(reminder: String, today: LocalDate): Boolean = when (reminder) {
        "Daily" -> true
        "Weekly" -> today.dayOfWeek == DayOfWeek.MONDAY
        "HELB day" -> today.dayOfMonth == 1
        else -> false
    }

    private fun message(reminder: String, goal: Goal): String = when (reminder) {
        "Daily" -> "Put aside ${kes(goal.weeklyNeeded() / 7)} today for ${goal.name}."
        "HELB day" -> "Upkeep day: save ${kes(goal.weeklyNeeded() * 4)} this month for ${goal.name}."
        else -> "Save ${kes(goal.weeklyNeeded())} this week to stay on track for ${goal.name}."
    }

    @SuppressLint("MissingPermission")
    suspend fun notifyDue(context: Context, test: Boolean) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        createChannel(context)

        val today = LocalDate.now()
        val openApp = PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val rows = SaveSmartDatabase.get(context).dao().goalsNow()
        for (row in rows) {
            val goal = row.toGoal()
            if (goal.remaining() <= 0.0) continue
            if (!test && !isDue(row.goal.reminder, today)) continue
            val note = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("SaveSmart: ${goal.name}")
                .setContentText(message(row.goal.reminder, goal))
                .setStyle(NotificationCompat.BigTextStyle().bigText(
                    message(row.goal.reminder, goal) + " You have ${kes(goal.saved)} of ${kes(goal.target)}."
                ))
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(row.goal.id, note)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val test = intent.getBooleanExtra("test", false)
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Reminders.notifyDue(context.applicationContext, test)
            } finally {
                done.finish()
            }
        }
    }
}
