package com.selah.bible.notify

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.selah.bible.MainActivity
import com.selah.bible.R
import com.selah.bible.SelahApp
import com.selah.bible.data.BibleDatabase
import com.selah.bible.data.ReadingPlanCatalog
import com.selah.bible.data.SettingsStore
import com.selah.bible.data.VotdEngine
import com.selah.bible.widget.WidgetUpdater
import java.time.LocalDate

/**
 * Receives daily local reminder alarms and system boot/time events.
 * Posts optional Daily Verse/Streak and active Reading Challenge notifications offline,
 * and keeps home screen widgets synchronized with today's verse.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                ReminderScheduler.syncSchedule(context)
                WidgetUpdater.updateVotdWidgets(context, forceNew = false)
            }
            ReminderScheduler.ACTION_DAILY_REMINDER -> {
                // Always schedule tomorrow's reminder first
                ReminderScheduler.syncSchedule(context)
                // Keep home screen widget synced with today's verse
                WidgetUpdater.updateVotdWidgets(context, forceNew = false)
                postEnabledNotifications(context)
            }
        }
    }

    private fun postEnabledNotifications(context: Context) {
        if (!ReminderScheduler.hasNotificationPermission(context)) return

        val appCtx = context.applicationContext
        val store = (appCtx as? SelahApp)?.settingsStore ?: SettingsStore(appCtx)
        val settings = store.current()
        val db = BibleDatabase.getInstance(appCtx)
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        ReminderScheduler.ensureChannels(appCtx)

        // 1. Optional Daily Verse & Streak Notification
        if (settings.notifyDailyVerseStreak) {
            val streak = db.getStreakStats()
            val votd = VotdEngine(db, store).getTodayVotd(forceNew = false)
            val preview = if (votd.text.length > 150) votd.text.take(149).trimEnd() + "…" else votd.text

            val title = when {
                streak.readToday -> "Daily Verse • ${votd.reference()} (${streak.currentStreak}d streak ✓)"
                streak.currentStreak > 0 -> "Keep your ${streak.currentStreak}-day streak going"
                else -> "Your Verse of the Day is ready"
            }
            val body = "“$preview” — ${votd.reference()} (${votd.translationCode})"

            val openIntent = Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(ReminderScheduler.EXTRA_OPEN_TAB, "home")
            }
            val pi = PendingIntent.getActivity(
                appCtx,
                ReminderScheduler.NOTIF_ID_DAILY_STREAK,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notif = NotificationCompat.Builder(appCtx, ReminderScheduler.CHANNEL_DAILY_STREAK)
                .setSmallIcon(R.drawable.ic_stat_selah)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()

            nm.notify(ReminderScheduler.NOTIF_ID_DAILY_STREAK, notif)
        }

        // 2. Optional Reading Challenge Notification (ONLY if user explicitly started an active, in-season challenge!)
        val effectiveDate = com.selah.bible.data.SeasonalCalendar.effectiveDate(settings)
        if (
            settings.notifyReadingChallenge &&
            settings.hasStartedPlan &&
            ReadingPlanCatalog.isSeasonalPlanAvailable(settings.activePlanId, effectiveDate)
        ) {
            val plan = ReadingPlanCatalog.getById(settings.activePlanId)
            val dayIndex = ((LocalDate.now().toEpochDay() - settings.planStartEpochDay).toInt() + 1)
                .coerceIn(1, plan.totalDays)
            val todayDay = plan.days.getOrNull(dayIndex - 1) ?: return
            val completed = db.getCompletedChaptersForPlan(plan.id)
            val remaining = todayDay.assignments.filter { it.key() !in completed }

            // Skip nagging if today's challenge chapters are already finished!
            if (remaining.isNotEmpty()) {
                val title = "${plan.title} • Day $dayIndex"
                val chaptersStr = remaining.joinToString(", ") { it.label() }
                val body = "Today's reading: $chaptersStr"

                val openIntent = Intent(appCtx, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(ReminderScheduler.EXTRA_OPEN_TAB, "plans")
                }
                val pi = PendingIntent.getActivity(
                    appCtx,
                    ReminderScheduler.NOTIF_ID_CHALLENGE,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notif = NotificationCompat.Builder(appCtx, ReminderScheduler.CHANNEL_CHALLENGE)
                    .setSmallIcon(R.drawable.ic_stat_selah)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .build()

            nm.notify(ReminderScheduler.NOTIF_ID_CHALLENGE, notif)
            }
        }
    }

    companion object {
        /**
         * Fires an immediate local test notification for the Secret Testing Lab.
         * Returns false if Android notification permission is not yet granted.
         */
        fun sendTestNotification(context: Context, kind: String): Boolean {
            if (!ReminderScheduler.hasNotificationPermission(context)) return false
            val appCtx = context.applicationContext
            val store = (appCtx as? SelahApp)?.settingsStore ?: SettingsStore(appCtx)
            val settings = store.current()
            val db = BibleDatabase.getInstance(appCtx)
            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            ReminderScheduler.ensureChannels(appCtx)

            if (kind == "daily") {
                val votd = VotdEngine(db, store).getTodayVotd(forceNew = false)
                val preview = if (votd.text.length > 150) votd.text.take(149).trimEnd() + "…" else votd.text
                val openIntent = Intent(appCtx, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(ReminderScheduler.EXTRA_OPEN_TAB, "home")
                }
                val pi = PendingIntent.getActivity(
                    appCtx,
                    ReminderScheduler.NOTIF_ID_DAILY_STREAK,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(appCtx, ReminderScheduler.CHANNEL_DAILY_STREAK)
                    .setSmallIcon(R.drawable.ic_stat_selah)
                    .setContentTitle("Test Daily Verse • ${votd.reference()}")
                    .setContentText("“$preview” — ${votd.reference()} (${votd.translationCode})")
                    .setStyle(NotificationCompat.BigTextStyle().bigText("“$preview” — ${votd.reference()} (${votd.translationCode})"))
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .build()
                nm.notify(ReminderScheduler.NOTIF_ID_DAILY_STREAK, notif)
            } else {
                val effectiveDate = com.selah.bible.data.SeasonalCalendar.effectiveDate(settings)
                val plan = ReadingPlanCatalog.resolveActivePlan(settings.activePlanId, effectiveDate)
                val dayIndex = ((LocalDate.now().toEpochDay() - settings.planStartEpochDay).toInt() + 1)
                    .coerceIn(1, plan.totalDays)
                val todayDay = plan.days.getOrNull(dayIndex - 1) ?: plan.days.first()
                val chaptersStr = todayDay.assignments.joinToString(", ") { it.label() }
                val openIntent = Intent(appCtx, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(ReminderScheduler.EXTRA_OPEN_TAB, "plans")
                }
                val pi = PendingIntent.getActivity(
                    appCtx,
                    ReminderScheduler.NOTIF_ID_CHALLENGE,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(appCtx, ReminderScheduler.CHANNEL_CHALLENGE)
                    .setSmallIcon(R.drawable.ic_stat_selah)
                    .setContentTitle("Test • ${plan.title} (Day $dayIndex)")
                    .setContentText("Today's reading: $chaptersStr")
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .build()
                nm.notify(ReminderScheduler.NOTIF_ID_CHALLENGE, notif)
            }
            return true
        }
    }
}
