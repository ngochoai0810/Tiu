package vn.edu.dut.tiu.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import vn.edu.dut.tiu.data.model.Notification
import vn.edu.dut.tiu.data.model.Transaction
import vn.edu.dut.tiu.data.model.TransactionType
import vn.edu.dut.tiu.data.repository.NotificationRepository
import vn.edu.dut.tiu.ui.notification.NotificationViewModel
import vn.edu.dut.tiu.ui.notification.groupNotificationsByRecency
import vn.edu.dut.tiu.util.DateUtils
import vn.edu.dut.tiu.worker.ReminderManager
import vn.edu.dut.tiu.worker.buildDailyReminderMessage
import vn.edu.dut.tiu.worker.buildWeeklySummary
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private class FakeNotificationRepository(initial: List<Notification> = emptyList()) : NotificationRepository {
    val items = MutableStateFlow(initial)

    override fun observeNotifications(): Flow<List<Notification>> = items

    override suspend fun markAsRead(notificationId: String) {
        items.value = items.value.map { if (it.id == notificationId) it.copy(isRead = true) else it }
    }

    override suspend fun markAllAsRead() {
        items.value = items.value.map { it.copy(isRead = true) }
    }

    override suspend fun deleteNotification(notificationId: String) {
        items.value = items.value.filterNot { it.id == notificationId }
    }

    override suspend fun addNotification(notification: Notification) {
        items.value = listOf(notification) + items.value
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationSystemTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private lateinit var originalZone: ZoneId
    private val testZone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    private val fixedToday: LocalDate = LocalDate.of(2026, 12, 11)

    @Before
    fun setUp() {
        originalZone = DateUtils.zone
        DateUtils.zone = testZone
    }

    @After
    fun tearDown() {
        DateUtils.zone = originalZone
    }

    private fun millisAt(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(testZone).toInstant().toEpochMilli()

    @Test
    fun should_detect_quiet_hours_between_22_and_7() {
        assertTrue(ReminderManager.isQuietHours(22))
        assertTrue(ReminderManager.isQuietHours(23))
        assertTrue(ReminderManager.isQuietHours(0))
        assertTrue(ReminderManager.isQuietHours(6))

        assertFalse(ReminderManager.isQuietHours(7))
        assertFalse(ReminderManager.isQuietHours(12))
        assertFalse(ReminderManager.isQuietHours(21))
    }

    @Test
    fun should_compute_delay_to_next_sunday_20h() {
        // 2026-12-09 là Thứ 4 -> Chủ nhật kế tiếp là 2026-12-13 20:00 (4 ngày + 10 tiếng)
        val wednesday10am = millisAt(2026, 12, 9, 10, 0)
        val expectedWed = millisAt(2026, 12, 13, 20, 0)
        assertEquals(expectedWed - wednesday10am, ReminderManager.computeDelayToNextSunday20hMillis(wednesday10am, testZone))

        // 2026-12-13 là Chủ nhật lúc 19:00 -> +1 tiếng tới 20:00 cùng ngày
        val sunday19h = millisAt(2026, 12, 13, 19, 0)
        assertEquals(3_600_000L, ReminderManager.computeDelayToNextSunday20hMillis(sunday19h, testZone))

        // 2026-12-13 là Chủ nhật lúc 20:30 -> nhảy sang Chủ nhật tuần sau 2026-12-20 20:00
        val sunday20h30 = millisAt(2026, 12, 13, 20, 30)
        val nextSunday20h = millisAt(2026, 12, 20, 20, 0)
        assertEquals(nextSunday20h - sunday20h30, ReminderManager.computeDelayToNextSunday20hMillis(sunday20h30, testZone))
    }

    @Test
    fun should_format_relative_time_correctly() {
        val now = millisAt(2026, 12, 11, 20, 0)

        assertEquals("Vừa xong", DateUtils.relativeTime(now - 30_000L, now))
        assertEquals("15 phút trước", DateUtils.relativeTime(now - 15 * 60_000L, now))
        assertEquals("Hôm nay · 10:30", DateUtils.relativeTime(millisAt(2026, 12, 11, 10, 30), now))
        assertEquals("Hôm qua · 19:45", DateUtils.relativeTime(millisAt(2026, 12, 10, 19, 45), now))
        assertEquals("05/12 · 08:15", DateUtils.relativeTime(millisAt(2026, 12, 5, 8, 15), now))
    }

    @Test
    fun should_build_smart_daily_reminder_message() {
        val (emptyTitle, emptyBody) = buildDailyReminderMessage(emptyList(), "Nhớ chụp hóa đơn tối nhé")
        assertEquals("Ghi lại chi tiêu hôm nay nhé", emptyTitle)
        assertEquals("Nhớ chụp hóa đơn tối nhé", emptyBody)

        val txs = listOf(
            Transaction(id = "1", type = TransactionType.EXPENSE, amount = 45_000L, categoryName = "Ăn uống"),
            Transaction(id = "2", type = TransactionType.EXPENSE, amount = 35_000L, categoryName = "Di chuyển"),
        )
        val (recordedTitle, recordedBody) = buildDailyReminderMessage(txs, "")
        assertEquals("Nhật ký hôm nay đã có 2 khoản", recordedTitle)
        assertTrue(recordedBody.contains("80.000 ₫"))
    }

    @Test
    fun should_build_weekly_summary_with_top_category() {
        val (emptyTitle, emptyBody) = buildWeeklySummary(emptyList())
        assertEquals("Tổng kết tuần của bạn", emptyTitle)
        assertTrue(emptyBody.contains("chưa ghi nhận"))

        val txs = listOf(
            Transaction(id = "1", type = TransactionType.EXPENSE, amount = 120_000L, categoryName = "Ăn uống"),
            Transaction(id = "2", type = TransactionType.EXPENSE, amount = 250_000L, categoryName = "Mua sắm"),
            Transaction(id = "3", type = TransactionType.INCOME, amount = 500_000L, categoryName = "Lương"),
        )
        val (title, body) = buildWeeklySummary(txs)
        assertEquals("Tổng kết tuần: 370.000 ₫", title)
        assertTrue(body.contains("Mua sắm (250.000 ₫)"))
        assertTrue(body.contains("500.000 ₫"))
    }

    @Test
    fun should_group_notifications_by_recency() {
        val todayTs = millisAt(2026, 12, 11, 15, 0)
        val yesterdayTs = millisAt(2026, 12, 10, 15, 0)
        val n1 = Notification(id = "n1", title = "Tin hôm nay", timestamp = todayTs)
        val n2 = Notification(id = "n2", title = "Tin hôm qua", timestamp = yesterdayTs)

        val sections = groupNotificationsByRecency(listOf(n1, n2), fixedToday)
        assertEquals(2, sections.size)
        assertEquals("Hôm nay", sections[0].title)
        assertEquals(listOf("n1"), sections[0].items.map { it.id })
        assertEquals("Trước đó", sections[1].title)
        assertEquals(listOf("n2"), sections[1].items.map { it.id })
        assertTrue(groupNotificationsByRecency(emptyList(), fixedToday).isEmpty())
    }

    @Test
    fun should_filter_mark_read_and_delete_in_notification_viewmodel() = runTest {
        val todayTs = millisAt(2026, 12, 11, 18, 0)
        val olderTs = millisAt(2026, 12, 9, 20, 0)
        val repo = FakeNotificationRepository(
            listOf(
                Notification(id = "b1", title = "Vượt ngân sách", type = "BUDGET", timestamp = todayTs, isRead = false),
                Notification(id = "r1", title = "Nhắc nhở", type = "REMINDER", timestamp = todayTs, isRead = false),
                Notification(id = "s1", title = "Tổng kết tuần", type = "SUMMARY", timestamp = olderTs, isRead = true),
            )
        )
        val vm = NotificationViewModel(repo) { fixedToday }
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.collect {}
        }

        assertEquals(3, vm.state.value.totalCount)
        assertEquals(2, vm.state.value.unreadCount)
        assertEquals(2, vm.state.value.sections.size)

        vm.setFilterTab(1)
        assertEquals(listOf("b1"), vm.state.value.list.map { it.id })

        vm.setFilterTab(2)
        assertEquals(listOf("r1", "s1"), vm.state.value.list.map { it.id })

        vm.setFilterTab(0)
        vm.markAsRead("b1")
        assertEquals(1, vm.state.value.unreadCount)

        vm.deleteNotification("r1")
        assertEquals(2, vm.state.value.totalCount)
        assertEquals(0, vm.state.value.unreadCount)

        vm.markAllAsRead()
        assertEquals(0, vm.state.value.unreadCount)

        collectJob.cancel()
    }
}
