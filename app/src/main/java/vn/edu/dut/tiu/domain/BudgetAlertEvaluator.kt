package vn.edu.dut.tiu.domain

import vn.edu.dut.tiu.data.model.Budget
import vn.edu.dut.tiu.data.model.Transaction
import vn.edu.dut.tiu.data.model.TransactionType
import vn.edu.dut.tiu.util.MoneyFormat

/**
 * Đánh giá xem giao dịch chi tiêu vừa lưu có đẩy ngân sách tổng hoặc danh mục
 * chạm ngưỡng cảnh báo (80%) hay vượt mức (>= 100%) mà chưa từng gửi thông báo trong tháng hay không.
 */
object BudgetAlertEvaluator {

    data class BudgetAlert(
        val dedupKey: String,
        val title: String,
        val message: String,
        val isOver: Boolean,
    )

    fun evaluate(
        savedTx: Transaction,
        monthTransactions: List<Transaction>,
        monthBudgets: List<Budget>,
        alreadySentKeys: Set<String>,
    ): List<BudgetAlert> {
        if (savedTx.type != TransactionType.EXPENSE || monthBudgets.isEmpty()) return emptyList()

        val totalSpent = BudgetCalculator.totalExpense(monthTransactions)
        val byCategory = BudgetCalculator.expenseByCategory(monthTransactions)

        val relevantBudgets = monthBudgets.filter { budget ->
            budget.limitAmount > 0L && (budget.categoryId == null || budget.categoryId == savedTx.categoryId)
        }

        val alerts = mutableListOf<BudgetAlert>()
        for (budget in relevantBudgets) {
            val spent = if (budget.categoryId == null) totalSpent else (byCategory[budget.categoryId] ?: 0L)
            val progress = BudgetProgress(limit = budget.limitAmount, spent = spent)
            val isOver = progress.status == BudgetProgress.Status.OVER || progress.percent >= 100
            val level = when {
                isOver -> "OVER"
                progress.status == BudgetProgress.Status.WARNING -> "WARNING"
                else -> continue
            }

            val scopeKey = budget.categoryId ?: Budget.TOTAL_KEY
            val dedupKey = "${budget.month}_${scopeKey}_$level"
            if (dedupKey in alreadySentKeys) continue

            val scopeLabel = if (budget.categoryId == null) {
                "ngân sách tháng"
            } else {
                "danh mục ${savedTx.categoryName.ifBlank { "đã chọn" }}"
            }
            val title = if (isOver) {
                if (budget.categoryId == null) "Vượt ngân sách tháng" else "Vượt ngân sách ${savedTx.categoryName}"
            } else {
                if (budget.categoryId == null) "Sắp chạm hạn mức tháng" else "Sắp hết ngân sách ${savedTx.categoryName}"
            }
            val message = "Chi tiêu $scopeLabel đã đạt ${progress.percent}% (${MoneyFormat.format(spent)} / ${MoneyFormat.format(budget.limitAmount)})."

            alerts.add(
                BudgetAlert(
                    dedupKey = dedupKey,
                    title = title.trim(),
                    message = message,
                    isOver = isOver,
                )
            )
        }
        return alerts
    }
}
