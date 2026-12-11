package vn.edu.dut.tiu.ui

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import vn.edu.dut.tiu.data.model.Transaction
import vn.edu.dut.tiu.data.model.TransactionType
import vn.edu.dut.tiu.ui.home.HomeItem
import vn.edu.dut.tiu.ui.home.groupItemsToDayCards
import vn.edu.dut.tiu.ui.home.resolveSubtext
import vn.edu.dut.tiu.util.DateUtils
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class HomeTransactionListTest {

    private lateinit var originalZone: ZoneId
    private val testZone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")

    @Before
    fun setUp() {
        originalZone = DateUtils.zone
        DateUtils.zone = testZone
    }

    @After
    fun tearDown() {
        DateUtils.zone = originalZone
    }

    @Test
    fun should_format_hour_and_minute_when_given_epoch_millis() {
        val millis = LocalDateTime.of(2026, 11, 3, 14, 5).atZone(testZone).toInstant().toEpochMilli()

        val formatted = DateUtils.formatTime(millis)

        assertEquals("14:05", formatted)
    }

    @Test
    fun should_return_trimmed_note_when_note_is_present() {
        val millis = LocalDateTime.of(2026, 11, 3, 9, 30).atZone(testZone).toInstant().toEpochMilli()

        val subtext = resolveSubtext("  Cà phê với nhóm PBL  ", millis)

        assertEquals("Cà phê với nhóm PBL", subtext)
    }

    @Test
    fun should_fallback_to_time_when_note_is_blank() {
        val millis = LocalDateTime.of(2026, 11, 3, 9, 30).atZone(testZone).toInstant().toEpochMilli()

        val subtext = resolveSubtext("   ", millis)

        assertEquals("09:30", subtext)
    }

    @Test
    fun should_group_headers_and_rows_into_day_cards_preserving_order() {
        val day1 = LocalDate.of(2026, 11, 3)
        val day2 = LocalDate.of(2026, 11, 2)
        val orphanTx = Transaction(id = "t0", type = TransactionType.EXPENSE, amount = 10_000L, categoryName = "Khác")
        val tx1 = Transaction(id = "t1", type = TransactionType.EXPENSE, amount = 45_000L, categoryName = "Ăn uống")
        val tx2 = Transaction(id = "t2", type = TransactionType.INCOME, amount = 200_000L, categoryName = "Lương")
        val tx3 = Transaction(id = "t3", type = TransactionType.EXPENSE, amount = 30_000L, categoryName = "Di chuyển")

        val h1 = HomeItem.Header(day1, "Hôm nay, 03/11", 155_000L)
        val h2 = HomeItem.Header(day2, "Hôm qua, 02/11", -30_000L)

        val groups = groupItemsToDayCards(
            listOf(
                HomeItem.Row(orphanTx, "✨"),
                h1,
                HomeItem.Row(tx1, "🍜"),
                HomeItem.Row(tx2, "💼"),
                h2,
                HomeItem.Row(tx3, "🛵"),
            )
        )

        assertEquals(3, groups.size)
        assertNull(groups[0].header)
        assertEquals(listOf("t0"), groups[0].rows.map { it.transaction.id })

        assertEquals(h1, groups[1].header)
        assertEquals(listOf("t1", "t2"), groups[1].rows.map { it.transaction.id })

        assertEquals(h2, groups[2].header)
        assertEquals(listOf("t3"), groups[2].rows.map { it.transaction.id })
        assertTrue(groupItemsToDayCards(emptyList()).isEmpty())
    }
}
