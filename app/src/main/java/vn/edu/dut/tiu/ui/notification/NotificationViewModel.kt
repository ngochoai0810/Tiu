package vn.edu.dut.tiu.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vn.edu.dut.tiu.data.model.Notification
import vn.edu.dut.tiu.data.repository.NotificationRepository
import vn.edu.dut.tiu.ui.common.toUserMessage
import vn.edu.dut.tiu.util.DateUtils
import java.time.LocalDate

/** Một nhóm thông báo hiển thị trong cùng một thẻ bo góc (ví dụ: "Hôm nay", "Trước đó"). */
data class NotificationSection(
    val title: String,
    val items: List<Notification>,
)

/** Gom danh sách thông báo thành các nhóm "Hôm nay" và "Trước đó", bỏ qua nhóm rỗng. */
internal fun groupNotificationsByRecency(
    notifications: List<Notification>,
    today: LocalDate,
): List<NotificationSection> {
    if (notifications.isEmpty()) return emptyList()
    val todayItems = mutableListOf<Notification>()
    val olderItems = mutableListOf<Notification>()
    for (item in notifications) {
        if (DateUtils.toLocalDate(item.timestamp) == today) {
            todayItems.add(item)
        } else {
            olderItems.add(item)
        }
    }
    return buildList {
        if (todayItems.isNotEmpty()) add(NotificationSection("Hôm nay", todayItems))
        if (olderItems.isNotEmpty()) add(NotificationSection("Trước đó", olderItems))
    }
}

class NotificationViewModel(
    private val notificationRepository: NotificationRepository,
    private val today: () -> LocalDate = { LocalDate.now(DateUtils.zone) },
) : ViewModel() {

    private val _notifications = MutableStateFlow<List<Notification>>(emptyList())
    private val _filterTab = MutableStateFlow(0) // 0: All, 1: Budget, 2: Reminder & Summary
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val state: StateFlow<NotificationUiState> = combine(_notifications, _filterTab) { list, tab ->
        val filtered = when (tab) {
            1 -> list.filter { it.type == "BUDGET" }
            2 -> list.filter { it.type == "REMINDER" || it.type == "SUMMARY" }
            else -> list
        }
        val unreadCount = list.count { !it.isRead }
        val sections = groupNotificationsByRecency(filtered, today())
        NotificationUiState(
            list = filtered,
            sections = sections,
            unreadCount = unreadCount,
            filterTab = tab,
            totalCount = list.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationUiState())

    init {
        viewModelScope.launch {
            notificationRepository.observeNotifications()
                .catch { e -> _messages.tryEmit(e.toUserMessage()) }
                .collect { list ->
                    _notifications.value = list
                }
        }
    }

    fun setFilterTab(index: Int) {
        _filterTab.value = index
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            try {
                notificationRepository.markAsRead(notificationId)
            } catch (e: Exception) {
                _messages.emit(e.toUserMessage())
            }
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            try {
                notificationRepository.markAllAsRead()
            } catch (e: Exception) {
                _messages.emit(e.toUserMessage())
            }
        }
    }

    fun deleteNotification(notificationId: String) {
        viewModelScope.launch {
            try {
                notificationRepository.deleteNotification(notificationId)
                _messages.emit("Đã xóa thông báo")
            } catch (e: Exception) {
                _messages.emit(e.toUserMessage())
            }
        }
    }
}

data class NotificationUiState(
    val list: List<Notification> = emptyList(),
    val sections: List<NotificationSection> = emptyList(),
    val unreadCount: Int = 0,
    val filterTab: Int = 0,
    val totalCount: Int = 0,
)
