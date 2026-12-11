package vn.edu.dut.tiu.worker

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import vn.edu.dut.tiu.R
import vn.edu.dut.tiu.TiuApp
import vn.edu.dut.tiu.data.model.Notification
import vn.edu.dut.tiu.data.model.Transaction
import vn.edu.dut.tiu.domain.BudgetCalculator
import vn.edu.dut.tiu.ui.MainActivity
import vn.edu.dut.tiu.util.DateUtils
import vn.edu.dut.tiu.util.MoneyFormat
import java.time.LocalDate

private const val DEFAULT_EMPTY_REMINDER_BODY =
    "Hôm nay bạn chưa ghi khoản chi nào. Chạm để chụp hóa đơn hoặc thêm nhanh!"

/** Tạo tiêu đề & nội dung nhắc nhở thông minh dựa trên việc hôm nay đã ghi giao dịch hay chưa. */
internal fun buildDailyReminderMessage(
    todayTransactions: List<Transaction>,
    customText: String,
): Pair<String, String> {
    if (todayTransactions.isEmpty()) {
        val body = customText.trim().ifEmpty { DEFAULT_EMPTY_REMINDER_BODY }
        return DailyReminderWorker.TITLE_DAILY_REMINDER to body
    }
    val totalExpense = BudgetCalculator.totalExpense(todayTransactions)
    val title = "Nhật ký hôm nay đã có ${todayTransactions.size} khoản"
    val body = "Tổng chi hôm nay ${MoneyFormat.format(totalExpense)}. Chạm nếu bạn còn hóa đơn cần bổ sung nhé!"
    return title to body
}

class DailyReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!ReminderManager.isReminderEnabled(applicationContext)) return Result.success()

        val customText = ReminderManager.getReminderText(applicationContext)
        val todayTxs = loadTodayTransactions()
        val (title, body) = buildDailyReminderMessage(todayTxs, customText)

        showNotification(title, body)
        persistReminderNotification(title, body)
        return Result.success()
    }

    private suspend fun loadTodayTransactions(): List<Transaction> {
        val app = applicationContext as? TiuApp ?: return emptyList()
        val container = app.container
        if (container.authRepository.currentUserId == null) return emptyList()

        val today = LocalDate.now(DateUtils.zone)
        val startMillis = DateUtils.startOfDay(today)
        val endMillis = DateUtils.startOfDay(today.plusDays(1))

        return runCatching {
            withTimeoutOrNull(5_000L) {
                container.transactionRepository.observeRange(startMillis, endMillis).first()
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    private suspend fun persistReminderNotification(title: String, body: String) {
        val app = applicationContext as? TiuApp ?: return
        val container = app.container
        if (container.authRepository.currentUserId == null) return
        runCatching {
            container.notificationRepository.addNotification(
                Notification(
                    title = title,
                    body = body,
                    type = "REMINDER",
                    timestamp = System.currentTimeMillis(),
                    isRead = false,
                    actionUrl = "tiu://camera",
                )
            )
        }
    }

    private fun showNotification(title: String, body: String) {
        ReminderManager.ensureNotificationChannels(applicationContext)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_FROM_NOTIFICATION, true)
            putExtra(MainActivity.EXTRA_NOTIFICATION_TARGET, MainActivity.TARGET_CAMERA)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID_DAILY,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val soundEnabled = ReminderManager.shouldPlaySound(applicationContext)
        val notification = NotificationCompat.Builder(applicationContext, ReminderManager.CHANNEL_DAILY_REMINDER)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setSilent(!soundEnabled)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                val notificationManager =
                    applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.notify(NOTIFICATION_ID_DAILY, notification)
            }
        } else {
            val notificationManager =
                applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(NOTIFICATION_ID_DAILY, notification)
        }
    }

    companion object {
        private const val NOTIFICATION_ID_DAILY = 1
        const val TITLE_DAILY_REMINDER = "Ghi lại chi tiêu hôm nay nhé"
    }
}
