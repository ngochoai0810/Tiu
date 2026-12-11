package vn.edu.dut.tiu.ui.notification

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import androidx.navigation.fragment.findNavController
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import vn.edu.dut.tiu.R
import vn.edu.dut.tiu.databinding.FragmentNotificationBinding
import vn.edu.dut.tiu.databinding.FragmentNotificationSettingsBinding
import vn.edu.dut.tiu.ui.common.appContainer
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
        
        val adapter = NotificationAdapter { notification ->
            // TODO: Xử lý click item nếu cần (đánh dấu đã đọc 1 item, mở màn hình chi tiết, ...)
        }
        b.recyclerNotifications.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            vm.state.collectLatest { s ->
                selectTab(b, s.filterTab)
                
                val unreadText = if (s.unreadCount > 0) "${s.unreadCount} chưa đọc" else "0 chưa đọc"
                b.textUnreadCount.text = unreadText
                
                b.tabAll.text = "Tất cả · ${s.totalCount}"
                
                adapter.submitList(s.list)
            }
        }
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
        b.switchDaily.isChecked = ReminderManager.isReminderEnabled(context)
        b.switchBudget.isChecked = ReminderManager.isBudgetAlertEnabled(context)
        b.switchWeekly.isChecked = ReminderManager.isWeeklySummaryEnabled(context)
        b.switchSocial.isChecked = ReminderManager.isSocialNotificationEnabled(context)
        b.switchSound.isChecked = ReminderManager.isSoundEnabled(context)

        val (hour, minute) = ReminderManager.getReminderTime(context)
        updateTimeText(b, hour, minute)

        b.switchDaily.setOnCheckedChangeListener { _, isChecked ->
            ReminderManager.setReminderEnabled(context, isChecked)
            syncNotificationPreferences(context)
        }

        b.switchBudget.setOnCheckedChangeListener { _, isChecked ->
            ReminderManager.setBudgetAlertEnabled(context, isChecked)
            syncNotificationPreferences(context)
        }

        b.switchWeekly.setOnCheckedChangeListener { _, isChecked ->
            ReminderManager.setWeeklySummaryEnabled(context, isChecked)
        }

        b.switchSocial.setOnCheckedChangeListener { _, isChecked ->
            ReminderManager.setSocialNotificationEnabled(context, isChecked)
        }

        b.switchSound.setOnCheckedChangeListener { _, isChecked ->
            ReminderManager.setSoundEnabled(context, isChecked)
        }

        b.rowDailyReminder.setOnClickListener {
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

        updatePermissionBanner(b, context)
    }

    override fun onResume() {
        super.onResume()
        val root = view ?: return
        updatePermissionBanner(FragmentNotificationSettingsBinding.bind(root), requireContext())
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
