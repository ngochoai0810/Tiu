package vn.edu.dut.tiu.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderManager {

    private const val PREFS_NAME = "TiuReminderPrefs"
    private const val KEY_IS_ENABLED = "is_enabled"
    private const val KEY_HOUR = "hour"
    private const val KEY_MINUTE = "minute"
    private const val KEY_TEXT = "text"
    private const val KEY_BUDGET_ALERT_ENABLED = "budget_alert_enabled"
    private const val KEY_WEEKLY_SUMMARY_ENABLED = "weekly_summary_enabled"
    private const val KEY_SOCIAL_ENABLED = "social_enabled"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_SENT_BUDGET_ALERTS = "sent_budget_alerts"

    const val CHANNEL_DAILY_REMINDER = "tiu_daily_reminder"
    const val CHANNEL_BUDGET_ALERT = "tiu_budget_alert"

    private const val WORK_NAME = "DailyReminderWork"

    fun setReminderEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_IS_ENABLED, enabled).apply()
        if (enabled) {
            scheduleReminder(context)
        } else {
            cancelReminder(context)
        }
    }

    fun isReminderEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_IS_ENABLED, true) // Mặc định bật
    }

    fun setReminderTime(context: Context, hour: Int, minute: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_HOUR, hour)
            .putInt(KEY_MINUTE, minute)
            .apply()
        
        if (isReminderEnabled(context)) {
            scheduleReminder(context)
        }
    }

    fun getReminderTime(context: Context): Pair<Int, Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return Pair(prefs.getInt(KEY_HOUR, 21), prefs.getInt(KEY_MINUTE, 0))
    }

    fun setReminderText(context: Context, text: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_TEXT, text).apply()
    }

    fun getReminderText(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_TEXT, "") ?: ""
    }

    fun isBudgetAlertEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_BUDGET_ALERT_ENABLED, true)

    fun setBudgetAlertEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_BUDGET_ALERT_ENABLED, enabled)
            .apply()
    }

    fun isWeeklySummaryEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_WEEKLY_SUMMARY_ENABLED, true)

    fun setWeeklySummaryEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_WEEKLY_SUMMARY_ENABLED, enabled)
            .apply()
    }

    fun isSocialNotificationEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_SOCIAL_ENABLED, true)

    fun setSocialNotificationEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_SOCIAL_ENABLED, enabled)
            .apply()
    }

    fun isSoundEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_SOUND_ENABLED, false)

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_SOUND_ENABLED, enabled)
            .apply()
    }

    fun getSentBudgetAlertKeys(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_SENT_BUDGET_ALERTS, emptySet())
            ?.toSet()
            ?: emptySet()

    fun markBudgetAlertSent(context: Context, key: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = prefs.getStringSet(KEY_SENT_BUDGET_ALERTS, emptySet())?.toMutableSet() ?: mutableSetOf()
        updated.add(key)
        prefs.edit().putStringSet(KEY_SENT_BUDGET_ALERTS, updated).apply()
    }

    fun areSystemNotificationsEnabled(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    fun ensureNotificationChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val dailyChannel = NotificationChannel(
            CHANNEL_DAILY_REMINDER,
            "Nhắc nhở ghi chép",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Nhắc nhở bạn ghi lại chi tiêu hàng ngày"
        }
        val budgetChannel = NotificationChannel(
            CHANNEL_BUDGET_ALERT,
            "Cảnh báo ngân sách",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Thông báo khi chi tiêu chạm ngưỡng 80% hoặc vượt ngân sách"
        }
        manager.createNotificationChannel(dailyChannel)
        manager.createNotificationChannel(budgetChannel)
    }

    fun scheduleReminder(context: Context) {
        if (!isReminderEnabled(context)) return

        val (hour, minute) = getReminderTime(context)
        val currentDate = Calendar.getInstance()
        val dueDate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (dueDate.before(currentDate)) {
            dueDate.add(Calendar.HOUR_OF_DAY, 24)
        }
        val timeDiff = dueDate.timeInMillis - currentDate.timeInMillis

        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(timeDiff, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE, // Update instead of Keep để cập nhật lại delay
            request
        )
    }

    fun cancelReminder(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
