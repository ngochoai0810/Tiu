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
import vn.edu.dut.tiu.R
import vn.edu.dut.tiu.TiuApp
import vn.edu.dut.tiu.data.model.Notification
import vn.edu.dut.tiu.ui.MainActivity

class DailyReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!ReminderManager.isReminderEnabled(applicationContext)) return Result.success()

        val customText = ReminderManager.getReminderText(applicationContext)
            .takeIf { it.isNotBlank() }
            ?: "Chạm để thêm hoặc chụp món đồ / hóa đơn."

        showNotification(customText)
        persistReminderNotification(customText)
        return Result.success()
    }

    private suspend fun persistReminderNotification(body: String) {
        val app = applicationContext as? TiuApp ?: return
        val container = app.container
        if (container.authRepository.currentUserId == null) return
        runCatching {
            container.notificationRepository.addNotification(
                Notification(
                    title = TITLE_DAILY_REMINDER,
                    body = body,
                    type = "REMINDER",
                    timestamp = System.currentTimeMillis(),
                    isRead = false,
                    actionUrl = "tiu://camera",
                )
            )
        }
    }

    private fun showNotification(customText: String) {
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

        val soundEnabled = ReminderManager.isSoundEnabled(applicationContext)
        val notification = NotificationCompat.Builder(applicationContext, ReminderManager.CHANNEL_DAILY_REMINDER)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(TITLE_DAILY_REMINDER)
            .setContentText(customText)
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
        private const val TITLE_DAILY_REMINDER = "Ghi lại chi tiêu hôm nay nhé"
    }
}
