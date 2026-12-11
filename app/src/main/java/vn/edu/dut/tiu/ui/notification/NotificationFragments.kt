package vn.edu.dut.tiu.ui.notification

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import kotlinx.coroutines.launch
import vn.edu.dut.tiu.R
import vn.edu.dut.tiu.data.model.Notification
import vn.edu.dut.tiu.databinding.FragmentNotificationBinding
import vn.edu.dut.tiu.databinding.FragmentNotificationSettingsBinding
import vn.edu.dut.tiu.ui.common.appContainer
import vn.edu.dut.tiu.ui.common.collectOnStarted
import vn.edu.dut.tiu.worker.ReminderManager
import java.util.Locale

class NotificationFragment : Fragment(R.layout.fragment_notification) {

    private val vm: NotificationViewModel by viewModels {
        viewModelFactory {
            initializer { NotificationViewModel(appContainer.notificationRepository) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentNotificationBinding.bind(view)

        b.btnBack.setOnClickListener { findNavController().popBackStack() }
        b.btnSettings.setOnClickListener { findNavController().navigate(R.id.notificationSettingsFragment) }

        b.btnMarkAllRead.setOnClickListener {
            vm.markAllAsRead()
        }

        b.tabAll.setOnClickListener { vm.setFilterTab(0) }
        b.tabBudget.setOnClickListener { vm.setFilterTab(1) }
        b.tabReminder.setOnClickListener { vm.setFilterTab(2) }

        val adapter = NotificationAdapter(
            onItemClick = { notification ->
                if (!notification.isRead) {
                    vm.markAsRead(notification.id)
                }
                navigateFromNotification(notification)
            },
            onItemLongClick = { notification ->
                confirmDeleteNotification(notification)
            },
        )
        b.recyclerNotifications.adapter = adapter

        collectOnStarted(vm.state) { s ->
            selectTab(b, s.filterTab)

            b.textUnreadCount.text = "${s.unreadCount} chưa đọc"
            val hasUnread = s.unreadCount > 0
            b.btnMarkAllRead.visibility = if (hasUnread) View.VISIBLE else View.GONE
            b.textUnreadSeparator.visibility = if (hasUnread) View.VISIBLE else View.GONE

            b.tabAll.text = "Tất cả · ${s.totalCount}"

            adapter.submitSections(s.sections)

            val isEmpty = s.sections.isEmpty()
            b.recyclerNotifications.visibility = if (isEmpty) View.GONE else View.VISIBLE
            b.emptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
            if (isEmpty) {
                val (title, subtitle) = when (s.filterTab) {
                    1 -> "Chưa có cảnh báo ngân sách" to "Khi chi tiêu chạm 80% hoặc vượt hạn mức, thông báo sẽ hiện ở đây."
                    2 -> "Chưa có nhắc nhở hay tổng kết" to "Nhắc ghi chép hằng ngày và tổng kết Chủ nhật sẽ lưu tại đây."
                    else -> "Hộp thư đang trống" to "Các nhắc nhở và cảnh báo ngân sách sẽ hiện tại đây."
                }
                b.textEmptyTitle.text = title
                b.textEmptySubtitle.text = subtitle
            }
        }

        collectOnStarted(vm.messages) { msg ->
            Snackbar.make(view, msg, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun navigateFromNotification(notification: Notification) {
        val destId = when {
            notification.actionUrl == "tiu://budget" || notification.type == "BUDGET" -> R.id.budgetFragment
            notification.actionUrl == "tiu://stats" || notification.type == "SUMMARY" -> R.id.statsFragment
            notification.actionUrl == "tiu://camera" || notification.type == "REMINDER" -> R.id.cameraFragment
            else -> null
        } ?: return

        val options = navOptions {
            launchSingleTop = true
            popUpTo(R.id.homeFragment) { saveState = true }
            restoreState = true
        }
        runCatching { findNavController().navigate(destId, null, options) }
    }

    private fun confirmDeleteNotification(notification: Notification) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_delete_transaction, null)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setBackground(ColorDrawable(Color.TRANSPARENT))
            .create()

        dialogView.findViewById<TextView>(R.id.dialogTitle).text = "Xóa thông báo này?"
        dialogView.findViewById<TextView>(R.id.dialogMessage).text =
            "“${notification.title}” sẽ bị xóa khỏi hộp thư."

        dialogView.findViewById<View>(R.id.btnCancel).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<View>(R.id.btnConfirmDelete).setOnClickListener {
            dialog.dismiss()
            vm.deleteNotification(notification.id)
        }
        dialog.show()
    }

    private fun selectTab(b: FragmentNotificationBinding, index: Int) {
        val tabs = listOf(b.tabAll, b.tabBudget, b.tabReminder)
        tabs.forEachIndexed { i, textView ->
            if (i == index) {
                textView.setBackgroundResource(R.drawable.bg_toggle_selected)
                textView.setTextColor(resources.getColor(R.color.tiu_ink, null))
            } else {
                textView.setBackgroundResource(0)
                textView.setTextColor(resources.getColor(R.color.tiu_text_secondary, null))
            }
        }
    }
}

class NotificationSettingsFragment : Fragment(R.layout.fragment_notification_settings) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentNotificationSettingsBinding.bind(view)
        val context = requireContext()

        b.btnBack.setOnClickListener { findNavController().popBackStack() }

        // Gán trạng thái ban đầu trước khi gắn listener để tránh ghi đè ngoài ý muốn.
        val dailyEnabled = ReminderManager.isReminderEnabled(context)
        b.switchDaily.isChecked = dailyEnabled
        b.switchBudget.isChecked = ReminderManager.isBudgetAlertEnabled(context)
        b.switchWeekly.isChecked = ReminderManager.isWeeklySummaryEnabled(context)
        b.switchSocial.isChecked = false
        b.switchSocial.isEnabled = false
        b.rowSocial.alpha = 0.55f
        b.switchSound.isChecked = ReminderManager.isSoundEnabled(context)

        val (hour, minute) = ReminderManager.getReminderTime(context)
        updateTimeText(b, hour, minute)
        updateDailyRowState(b, dailyEnabled)

        b.switchDaily.setOnCheckedChangeListener { _, isChecked ->
            ReminderManager.setReminderEnabled(context, isChecked)
            updateDailyRowState(b, isChecked)
            syncNotificationPreferences(context)
        }

        b.switchBudget.setOnCheckedChangeListener { _, isChecked ->
            ReminderManager.setBudgetAlertEnabled(context, isChecked)
            syncNotificationPreferences(context)
        }

        b.switchWeekly.setOnCheckedChangeListener { _, isChecked ->
            ReminderManager.setWeeklySummaryEnabled(context, isChecked)
        }

        b.switchSound.setOnCheckedChangeListener { _, isChecked ->
            ReminderManager.setSoundEnabled(context, isChecked)
        }

        b.rowDailyReminder.setOnClickListener {
            if (!b.switchDaily.isChecked) return@setOnClickListener
            val (h, m) = ReminderManager.getReminderTime(context)
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(h)
                .setMinute(m)
                .setTitleText("Chọn giờ nhắc nhở")
                .build()

            picker.addOnPositiveButtonClickListener {
                ReminderManager.setReminderTime(context, picker.hour, picker.minute)
                updateTimeText(b, picker.hour, picker.minute)
            }
            picker.show(childFragmentManager, "REMINDER_TIME_PICKER")
        }

        b.btnTestNotification.setOnClickListener {
            val sent = ReminderManager.sendTestNotification(context)
            if (sent) {
                viewLifecycleOwner.lifecycleScope.launch {
                    if (appContainer.authRepository.currentUserId != null) {
                        runCatching {
                            appContainer.notificationRepository.addNotification(
                                Notification(
                                    title = "Thông báo thử từ tiu",
                                    body = "Hệ thống thông báo đang hoạt động tốt. Chạm để mở nhanh ứng dụng!",
                                    type = "REMINDER",
                                    timestamp = System.currentTimeMillis(),
                                    isRead = false,
                                    actionUrl = "tiu://camera",
                                )
                            )
                        }
                    }
                }
                Snackbar.make(view, "Đã gửi thông báo thử (kiểm tra thanh trạng thái và Hộp thư)", Snackbar.LENGTH_SHORT).show()
            } else {
                Snackbar.make(view, "Thông báo hệ thống đang tắt. Hãy chạm vào thẻ cảnh báo ở trên để bật quyền.", Snackbar.LENGTH_LONG).show()
            }
        }

        updatePermissionBanner(b, context)
    }

    override fun onResume() {
        super.onResume()
        val root = view ?: return
        updatePermissionBanner(FragmentNotificationSettingsBinding.bind(root), requireContext())
    }

    private fun updateDailyRowState(b: FragmentNotificationSettingsBinding, enabled: Boolean) {
        b.rowDailyReminder.alpha = if (enabled) 1f else 0.5f
        b.rowDailyReminder.isClickable = enabled
    }

    private fun syncNotificationPreferences(context: Context) {
        val daily = ReminderManager.isReminderEnabled(context)
        val budget = ReminderManager.isBudgetAlertEnabled(context)
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                appContainer.authRepository.updateNotificationPreferences(daily, budget)
            }
        }
    }

    private fun updatePermissionBanner(b: FragmentNotificationSettingsBinding, context: Context) {
        val granted = ReminderManager.areSystemNotificationsEnabled(context)
        if (granted) {
            b.cardPermissionBanner.setBackgroundResource(R.drawable.bg_doodle_card)
            b.textBannerIcon.text = "🔔"
            b.textBannerTitle.text = "Thông báo đẩy đã sẵn sàng"
            b.textBannerSubtitle.text = "tiu sẽ đồng hành nhắc bạn ghi chi tiêu đúng giờ mỗi ngày."
            b.cardPermissionBanner.setOnClickListener(null)
            b.cardPermissionBanner.isClickable = false
        } else {
            b.cardPermissionBanner.setBackgroundResource(R.drawable.bg_doodle_card_warning)
            b.textBannerIcon.text = "⚠️"
            b.textBannerTitle.text = "Thông báo đẩy đang tắt"
            b.textBannerSubtitle.text = "Chạm để mở Cài đặt hệ thống và bật thông báo cho tiu."
            b.cardPermissionBanner.isClickable = true
            b.cardPermissionBanner.setOnClickListener {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                runCatching { startActivity(intent) }
            }
        }
    }

    private fun updateTimeText(b: FragmentNotificationSettingsBinding, hour: Int, minute: Int) {
        b.textReminderTime.text = String.format(Locale.getDefault(), "Mỗi ngày lúc %02d:%02d (Chạm để đổi giờ)", hour, minute)
    }
}
