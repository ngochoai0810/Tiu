package vn.edu.dut.tiu.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.AsyncListDiffer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import vn.edu.dut.tiu.R
import vn.edu.dut.tiu.data.model.Transaction
import vn.edu.dut.tiu.databinding.ItemDayGroupBinding
import vn.edu.dut.tiu.util.MoneyFormat

/** Nhóm các giao dịch của cùng một ngày vào chung một thẻ bo góc. */
internal data class DayGroup(
    val header: HomeItem.Header?,
    val rows: List<HomeItem.Row>,
)

/** Gom danh sách phẳng [HomeItem] (Header + Row) thành danh sách các thẻ nhóm theo ngày. */
internal fun groupItemsToDayCards(items: List<HomeItem>): List<DayGroup> {
    val groups = mutableListOf<DayGroup>()
    var currentHeader: HomeItem.Header? = null
    var currentRows = mutableListOf<HomeItem.Row>()

    for (item in items) {
        when (item) {
            is HomeItem.Header -> {
                if (currentHeader != null || currentRows.isNotEmpty()) {
                    groups.add(DayGroup(currentHeader, currentRows))
                }
                currentHeader = item
                currentRows = mutableListOf()
            }
            is HomeItem.Row -> currentRows.add(item)
        }
    }
    if (currentHeader != null || currentRows.isNotEmpty()) {
        groups.add(DayGroup(currentHeader, currentRows))
    }
    return groups
}

class HomeAdapter(
    private val onClick: (Transaction) -> Unit,
    private val onLongClick: (Transaction) -> Unit,
) : RecyclerView.Adapter<HomeAdapter.DayGroupVH>() {

    private val differ = AsyncListDiffer(this, DayGroupDiff)

    fun submitList(items: List<HomeItem>) {
        differ.submitList(groupItemsToDayCards(items))
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayGroupVH {
        val b = ItemDayGroupBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DayGroupVH(b)
    }

    override fun onBindViewHolder(holder: DayGroupVH, position: Int) {
        holder.bind(differ.currentList[position])
    }

    override fun getItemCount(): Int = differ.currentList.size

    inner class DayGroupVH(private val b: ItemDayGroupBinding) : RecyclerView.ViewHolder(b.root) {
        internal fun bind(group: DayGroup) {
            val header = group.header
            if (header != null) {
                b.header.root.visibility = View.VISIBLE
                b.header.textDay.text = header.label
                b.header.textDayTotal.text = if (header.net == 0L) {
                    MoneyFormat.format(0L)
                } else {
                    MoneyFormat.signed(header.net, header.net > 0)
                }
                val totalColor = when {
                    header.net > 0 -> R.color.tiu_income
                    header.net < 0 -> R.color.tiu_expense
                    else -> R.color.tiu_text_secondary
                }
                b.header.textDayTotal.setTextColor(ContextCompat.getColor(b.root.context, totalColor))
            } else {
                b.header.root.visibility = View.GONE
            }
            populateTransactionGroup(b.rowsContainer, group.rows, onClick, onLongClick)
        }
    }

    private object DayGroupDiff : DiffUtil.ItemCallback<DayGroup>() {
        override fun areItemsTheSame(old: DayGroup, new: DayGroup): Boolean = when {
            old.header != null && new.header != null -> old.header.date == new.header.date
            old.header == null && new.header == null ->
                old.rows.firstOrNull()?.transaction?.id == new.rows.firstOrNull()?.transaction?.id
            else -> false
        }

        override fun areContentsTheSame(old: DayGroup, new: DayGroup): Boolean = old == new
    }
}
