package vn.edu.dut.tiu.ui.notification

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.AsyncListDiffer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import vn.edu.dut.tiu.R
import vn.edu.dut.tiu.data.model.Notification
import vn.edu.dut.tiu.databinding.ItemNotificationBinding
import vn.edu.dut.tiu.databinding.ItemNotificationSectionBinding
import vn.edu.dut.tiu.util.DateUtils

class NotificationAdapter(
    private val onItemClick: (Notification) -> Unit,
    private val onItemLongClick: (Notification) -> Unit,
) : RecyclerView.Adapter<NotificationAdapter.SectionVH>() {

    private val differ = AsyncListDiffer(this, SectionDiff)

    fun submitSections(sections: List<NotificationSection>) {
        differ.submitList(sections)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SectionVH {
        val b = ItemNotificationSectionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SectionVH(b)
    }

    override fun onBindViewHolder(holder: SectionVH, position: Int) {
        holder.bind(differ.currentList[position])
    }

    override fun getItemCount(): Int = differ.currentList.size

    inner class SectionVH(private val b: ItemNotificationSectionBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(section: NotificationSection) {
            b.textSectionTitle.text = section.title
            b.rowsContainer.removeAllViews()

            val context = b.root.context
            val inflater = LayoutInflater.from(context)
            val dividerHeight = (1f * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
            val dividerColor = ContextCompat.getColor(context, R.color.tiu_divider)

            section.items.forEachIndexed { index, notification ->
                val rowBinding = ItemNotificationBinding.inflate(inflater, b.rowsContainer, false)
                bindNotificationRow(rowBinding, notification)
                b.rowsContainer.addView(rowBinding.root)

                if (index < section.items.lastIndex) {
                    val divider = View(context).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dividerHeight)
                        setBackgroundColor(dividerColor)
                    }
                    b.rowsContainer.addView(divider)
                }
            }
        }

        private fun bindNotificationRow(binding: ItemNotificationBinding, notification: Notification) {
            binding.textTitle.text = notification.title
            binding.textBody.text = notification.body
            binding.textTime.text = DateUtils.relativeTime(notification.timestamp)

            val (icon, bgRes) = when (notification.type) {
                "BUDGET" -> "⚠️" to R.drawable.bg_doodle_card_warning
                "REMINDER" -> "📷" to R.drawable.bg_doodle_card_orange
                "SUMMARY" -> "📊" to R.drawable.bg_doodle_card
                else -> "🔔" to R.drawable.bg_doodle_card
            }
            binding.iconNotification.text = icon
            binding.iconNotification.setBackgroundResource(bgRes)

            binding.badgeUnread.visibility = if (notification.isRead) View.GONE else View.VISIBLE
            binding.root.alpha = if (notification.isRead) 0.7f else 1f

            binding.root.setOnClickListener { onItemClick(notification) }
            binding.root.setOnLongClickListener {
                onItemLongClick(notification)
                true
            }
        }
    }

    private object SectionDiff : DiffUtil.ItemCallback<NotificationSection>() {
        override fun areItemsTheSame(oldItem: NotificationSection, newItem: NotificationSection): Boolean =
            oldItem.title == newItem.title

        override fun areContentsTheSame(oldItem: NotificationSection, newItem: NotificationSection): Boolean =
            oldItem == newItem
    }
}
