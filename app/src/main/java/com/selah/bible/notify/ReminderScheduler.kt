package com.selah.bible.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.selah.bible.SelahApp
import com.selah.bible.data.SettingsStore
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 100% offline, battery-friendly local notification scheduler.
 * - Uses inexact AlarmManager.setAndAllowWhileIdle (zero exact-alarm permissions, zero polling).
 * - Only schedules when at least one reminder toggle is enabled by the user.
 * - Reading Challenge reminders only fire if the user has explicitly started a challenge.
 */
object ReminderScheduler {

    const val ACTION_DAILY_REMINDER = "com.selah.bible.ACTION_DAILY_REMINDER"
    const val CHANNEL_DAILY_STREAK = "selah_daily_streak"
    const val CHANNEL_CHALLENGE = "selah_reading_challenge"
    const val EXTRA_OPEN_TAB = "open_tab"

    const val NOTIF_ID_DAILY_STREAK = 4101
    const val NOTIF_ID_CHALLENGE = 4102

    private const val REQUEST_CODE_ALARM = 4100

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_DAILY_STREAK) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_DAILY_STREAK,
                    "Daily Verse & Streak",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Optional daily reminder with your Verse of the Day and reading streak."
                }
            )
        }
        if (nm.getNotificationChannel(CHANNEL_CHALLENGE) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_CHALLENGE,
                    "Reading Challenge",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Optional daily reminder for your active Bible reading challenge."
                }
            )
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun syncSchedule(context: Context) {
        val appCtx = context.applicationContext
        val store = (appCtx as? SelahApp)?.settingsStore ?: SettingsStore(appCtx)
        val s = store.current()
        val anyEnabled = s.notifyDailyVerseStreak || (s.notifyReadingChallenge && s.hasStartedPlan)

        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarmPendingIntent(appCtx)

        if (!anyEnabled) {
            alarmManager.cancel(pi)
            return
        }

        ensureChannels(appCtx)
        val triggerAtMillis = nextTriggerMillis(s.reminderHour, s.reminderMinute)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    fun nextTriggerMillis(
        hour: Int,
        minute: Int,
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMin = minute.coerceIn(0, 59)
        var target = now.withHour(safeHour).withMinute(safeMin).withSecond(0).withNano(0)
        if (!target.isAfter(now.plusSeconds(30))) {
            target = target.plusDays(1)
        }
        return target.atZone(zone).toInstant().toEpochMilli()
    }

    fun formatTime(hour: Int, minute: Int): String {
        val h24 = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "%d:%02d %s".format(h12, m, amPm)
    }

    private fun alarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
