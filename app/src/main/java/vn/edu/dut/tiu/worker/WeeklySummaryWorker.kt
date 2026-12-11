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
import vn.edu.dut.tiu.data.model.TransactionType
import vn.edu.dut.tiu.domain.BudgetCalculator
import vn.edu.dut.tiu.ui.MainActivity
import vn.edu.dut.tiu.util.DateUtils
import vn.edu.dut.tiu.util.MoneyFormat
import java.time.LocalDate

/** Tổng hợp tiêu đề & nội dung báo cáo nhanh 7 ngày gần nhất cho thông báo Chủ nhật. */
internal fun buildWeeklySummary(weekTransactions: List<Transaction>): Pair<String, String> {
    val totalExpense = BudgetCalculator.totalExpense(weekTransactions)
    val totalIncome = BudgetCalculator.totalIncome(weekTransactions)
    if (totalExpense == 0L) {
        return "Tổng kết tuần của bạn" to
            "Tuần qua bạn chưa ghi nhận khoản chi tiêu nào. Chạm để xem thống kê chi tiết."
    }

    val topCategory = weekTransactions
        .filter { it.type == TransactionType.EXPENSE }
        .groupBy { it.categoryName.ifBlank { "Khác" } }
        .mapValues { (_, list) -> list.sumOf(Transaction::amount) }
        .maxByOrNull { it.value }

    val title = "Tổng kết tuần: ${MoneyFormat.format(totalExpense)}"
    val topPart = if (topCategory != null) {
        "Chi nhiều nhất cho ${topCategory.key} (${MoneyFormat.format(topCategory.value)})"
    } else {
        "Đã ghi nhận chi tiêu trong tuần"
    }
    val incomePart = if (totalIncome > 0L) " · Thu nhập ${MoneyFormat.format(totalIncome)}" else ""
    val body = "$topPart$incomePart. Chạm để xem biểu đồ chi tiết."
    return title to body
}

class WeeklySummaryWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!ReminderManager.isWeeklySummaryEnabled(applicationContext)) return Result.success()

        val app = applicationContext as? TiuApp ?: return Result.success()
        val container = app.container
        if (container.authRepository.currentUserId == null) return Result.success()

        val today = LocalDate.now(DateUtils.zone)
        val startMillis = DateUtils.startOfDay(today.minusDays(6))
        val endMillis = DateUtils.startOfDay(today.plusDays(1))

        val weekTxs = runCatching {
            withTimeoutOrNull(5_000L) {
                container.transactionRepository.observeRange(startMillis, endMillis).first()
            }.orEmpty()
        }.getOrDefault(emptyList())

        val (title, body) = buildWeeklySummary(weekTxs)
        showNotification(title, body)
        runCatching {
            container.notificationRepository.addNotification(
                Notification(
                    title = title,
                    body = body,
                    type = "SUMMARY",
                    timestamp = System.currentTimeMillis(),
                    isRead = false,
                    actionUrl = "tiu://stats",
                )
            )
        }
        return Result.success()
    }

    private fun showNotification(title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ReminderManager.ensureNotificationChannels(applicationContext)
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_FROM_NOTIFICATION, true)
            putExtra(MainActivity.EXTRA_NOTIFICATION_TARGET, MainActivity.TARGET_STATS)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID_WEEKLY,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val soundEnabled = ReminderManager.shouldPlaySound(applicationContext)
        val notification = NotificationCompat.Builder(applicationContext, ReminderManager.CHANNEL_WEEKLY_SUMMARY)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setSilent(!soundEnabled)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID_WEEKLY, notification)
    }

    companion object {
        private const val NOTIFICATION_ID_WEEKLY = 2
    }
}
