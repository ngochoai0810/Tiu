package vn.edu.dut.tiu.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import vn.edu.dut.tiu.R
import vn.edu.dut.tiu.ui.MainActivity
import vn.edu.dut.tiu.util.DateUtils
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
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
    const val CHANNEL_WEEKLY_SUMMARY = "tiu_weekly_summary"

    private const val WORK_NAME = "DailyReminderWork"
    private const val WEEKLY_WORK_NAME = "WeeklySummaryWork"
    private const val TEST_NOTIFICATION_ID = 9901

    fun setReminderEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_IS_ENABLED, enabled).apply()
        if (enabled) {
            scheduleReminder(context, forceUpdate = true)
        } else {
            cancelReminder(context)
        }
    }

    fun isReminderEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_IS_ENABLED, true)
    }

    fun setReminderTime(context: Context, hour: Int, minute: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_HOUR, hour)
            .putInt(KEY_MINUTE, minute)
            .apply()

        if (isReminderEnabled(context)) {
            scheduleReminder(context, forceUpdate = true)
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
        if (enabled) {
            scheduleWeeklySummary(context, forceUpdate = true)
        } else {
            cancelWeeklySummary(context)
        }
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

    /** Giờ ngủ yên tĩnh (22:00–07:00): tắt âm thanh và rung thông báo. */
    fun isQuietHours(hourOfDay: Int): Boolean = hourOfDay >= 22 || hourOfDay < 7

    /** Chỉ phát âm thanh/rung khi người dùng bật và không nằm trong giờ ngủ 22:00–07:00. */
    fun shouldPlaySound(
        context: Context,
        nowHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    ): Boolean = isSoundEnabled(context) && !isQuietHours(nowHour)

    fun getSentBudgetAlertKeys(context: Context, uid: String): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet("${KEY_SENT_BUDGET_ALERTS}_$uid", emptySet())
            ?.toSet()
            ?: emptySet()

    fun markBudgetAlertSent(context: Context, uid: String, key: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefKey = "${KEY_SENT_BUDGET_ALERTS}_$uid"
        val updated = prefs.getStringSet(prefKey, emptySet())?.toMutableSet() ?: mutableSetOf()
        updated.add(key)
        prefs.edit().putStringSet(prefKey, updated).apply()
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
        val weeklyChannel = NotificationChannel(
            CHANNEL_WEEKLY_SUMMARY,
            "Tổng kết tuần",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Báo cáo nhanh tổng chi tiêu mỗi tối Chủ nhật"
        }
        manager.createNotificationChannel(dailyChannel)
        manager.createNotificationChannel(budgetChannel)
        manager.createNotificationChannel(weeklyChannel)
    }

    fun scheduleReminder(context: Context, forceUpdate: Boolean = false) {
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

        val policy = if (forceUpdate) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            policy,
            request
        )
    }

    fun cancelReminder(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    /** Tính khoảng trễ (ms) từ [nowMillis] tới Chủ nhật 20:00 kế tiếp. */
    fun computeDelayToNextSunday20hMillis(
        nowMillis: Long,
        zone: ZoneId = DateUtils.zone,
    ): Long {
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var target = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            .withHour(20)
            .withMinute(0)
            .withSecond(0)
            .withNano(0)
        if (!target.isAfter(now)) {
            target = target.plusWeeks(1)
        }
        return Duration.between(now, target).toMillis().coerceAtLeast(1_000L)
    }

    fun scheduleWeeklySummary(context: Context, forceUpdate: Boolean = false) {
        if (!isWeeklySummaryEnabled(context)) return

        val delayMillis = computeDelayToNextSunday20hMillis(System.currentTimeMillis())
        val request = PeriodicWorkRequestBuilder<WeeklySummaryWorker>(7, TimeUnit.DAYS)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()

        val policy = if (forceUpdate) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WEEKLY_WORK_NAME,
            policy,
            request
        )
    }

    fun cancelWeeklySummary(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WEEKLY_WORK_NAME)
    }

    /** Gửi ngay một thông báo thử trên thanh trạng thái để kiểm tra kênh & quyền hệ thống. */
    fun sendTestNotification(context: Context): Boolean {
        if (!areSystemNotificationsEnabled(context)) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        ensureNotificationChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_FROM_NOTIFICATION, true)
            putExtra(MainActivity.EXTRA_NOTIFICATION_TARGET, MainActivity.TARGET_CAMERA)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            TEST_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY_REMINDER)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle("Thông báo thử từ tiu")
            .setContentText("Hệ thống thông báo đang hoạt động tốt. Chạm để mở nhanh ứng dụng!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setSilent(!shouldPlaySound(context))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(TEST_NOTIFICATION_ID, notification)
        return true
    }
}
