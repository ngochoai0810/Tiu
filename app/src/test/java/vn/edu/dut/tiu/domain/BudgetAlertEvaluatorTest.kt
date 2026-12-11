package vn.edu.dut.tiu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.edu.dut.tiu.data.model.Budget
import vn.edu.dut.tiu.data.model.Transaction
import vn.edu.dut.tiu.data.model.TransactionType

class BudgetAlertEvaluatorTest {

    private fun expense(id: String, categoryId: String, categoryName: String, amount: Long) = Transaction(
        id = id,
        type = TransactionType.EXPENSE,
        amount = amount,
        categoryId = categoryId,
        categoryName = categoryName,
        date = 1_733_800_000_000L,
    )

    @Test
    fun should_triggerWarningOnce_when_expenseReaches80Percent() {
        val tx = expense("tx1", "an_uong", "Ăn uống", 800_000L)
        val budgets = listOf(
            Budget(id = "2026-12_an_uong", month = "2026-12", categoryId = "an_uong", limitAmount = 1_000_000L)
        )

        val firstAlerts = BudgetAlertEvaluator.evaluate(tx, listOf(tx), budgets, emptySet())
        assertEquals(1, firstAlerts.size)
        assertFalse(firstAlerts[0].isOver)
        assertEquals("2026-12_an_uong_WARNING", firstAlerts[0].dedupKey)

        val secondAlerts = BudgetAlertEvaluator.evaluate(
            tx,
            listOf(tx),
            budgets,
            setOf("2026-12_an_uong_WARNING"),
        )
        assertTrue(secondAlerts.isEmpty())
    }

    @Test
    fun should_triggerOver_when_expenseReaches100PercentEvenAfterWarning() {
        val tx1 = expense("tx1", "an_uong", "Ăn uống", 800_000L)
        val tx2 = expense("tx2", "an_uong", "Ăn uống", 250_000L)
        val budgets = listOf(
            Budget(id = "2026-12_an_uong", month = "2026-12", categoryId = "an_uong", limitAmount = 1_000_000L)
        )

        val alerts = BudgetAlertEvaluator.evaluate(
            savedTx = tx2,
            monthTransactions = listOf(tx1, tx2),
            monthBudgets = budgets,
            alreadySentKeys = setOf("2026-12_an_uong_WARNING"),
        )
        assertEquals(1, alerts.size)
        assertTrue(alerts[0].isOver)
        assertEquals("2026-12_an_uong_OVER", alerts[0].dedupKey)
    }

    @Test
    fun should_notTriggerAlert_when_transactionIsIncome() {
        val income = Transaction(
            id = "inc1",
            type = TransactionType.INCOME,
            amount = 5_000_000L,
            categoryId = "luong",
            categoryName = "Lương",
        )
        val budgets = listOf(
            Budget(id = "2026-12_ALL", month = "2026-12", categoryId = null, limitAmount = 1_000_000L)
        )

        val alerts = BudgetAlertEvaluator.evaluate(income, listOf(income), budgets, emptySet())
        assertTrue(alerts.isEmpty())
    }

    @Test
    fun should_triggerBothTotalAndCategoryAlerts_when_bothReachThreshold() {
        val tx = expense("tx1", "an_uong", "Ăn uống", 900_000L)
        val otherTx = expense("tx2", "di_lai", "Đi lại", 1_600_000L)
        val budgets = listOf(
            Budget(id = "2026-12_ALL", month = "2026-12", categoryId = null, limitAmount = 2_000_000L),
            Budget(id = "2026-12_an_uong", month = "2026-12", categoryId = "an_uong", limitAmount = 1_000_000L),
            Budget(id = "2026-12_di_lai", month = "2026-12", categoryId = "di_lai", limitAmount = 1_000_000L),
        )

        val alerts = BudgetAlertEvaluator.evaluate(tx, listOf(tx, otherTx), budgets, emptySet())
        assertEquals(2, alerts.size)
        assertEquals(setOf("2026-12_ALL_OVER", "2026-12_an_uong_WARNING"), alerts.map { it.dedupKey }.toSet())
    }
}
