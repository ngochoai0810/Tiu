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
import kotlinx.coroutines.flow.first
import vn.edu.dut.tiu.R
import vn.edu.dut.tiu.TiuApp
import vn.edu.dut.tiu.data.model.Notification
import vn.edu.dut.tiu.data.model.Transaction
import vn.edu.dut.tiu.data.model.TransactionType
import vn.edu.dut.tiu.domain.BudgetAlertEvaluator
import vn.edu.dut.tiu.ui.MainActivity
import vn.edu.dut.tiu.util.DateUtils
import java.time.YearMonth

/**
 * Kiểm tra ngưỡng ngân sách sau khi lưu khoản chi và bắn thông báo cục bộ + lưu vào hộp thư.
 */
object BudgetAlertNotifier {

    suspend fun checkAndNotify(context: Context, savedTx: Transaction) {
        if (savedTx.type != TransactionType.EXPENSE) return
        if (!ReminderManager.isBudgetAlertEnabled(context)) return

        val app = context.applicationContext as? TiuApp ?: return
        val container = app.container
        val uid = container.authRepository.currentUserId ?: return

        val month = YearMonth.from(DateUtils.toLocalDate(savedTx.date))
        val budgets = container.budgetRepository.observeMonth(month).first()
        if (budgets.isEmpty()) return

        val transactions = container.transactionRepository.observeMonth(month).first()
        val alerts = BudgetAlertEvaluator.evaluate(
            savedTx = savedTx,
            monthTransactions = transactions,
            monthBudgets = budgets,
            alreadySentKeys = ReminderManager.getSentBudgetAlertKeys(context, uid),
        )
        if (alerts.isEmpty()) return

        ReminderManager.ensureNotificationChannels(context)
        val soundEnabled = ReminderManager.shouldPlaySound(context)

        for (alert in alerts) {
            ReminderManager.markBudgetAlertSent(context, uid, alert.dedupKey)
            runCatching {
                container.notificationRepository.addNotification(
                    Notification(
                        title = alert.title,
                        body = alert.message,
                        type = "BUDGET",
                        timestamp = System.currentTimeMillis(),
                        isRead = false,
                        actionUrl = "tiu://budget",
                    )
                )
            }
            showLocalNotification(context, alert, soundEnabled)
        }
    }

    private fun showLocalNotification(
        context: Context,
        alert: BudgetAlertEvaluator.BudgetAlert,
        soundEnabled: Boolean,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_FROM_NOTIFICATION, true)
            putExtra(MainActivity.EXTRA_NOTIFICATION_TARGET, MainActivity.TARGET_BUDGET)
        }
        val requestCode = alert.dedupKey.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, ReminderManager.CHANNEL_BUDGET_ALERT)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(alert.title)
            .setContentText(alert.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(!soundEnabled)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(requestCode, notification)
    }
}
