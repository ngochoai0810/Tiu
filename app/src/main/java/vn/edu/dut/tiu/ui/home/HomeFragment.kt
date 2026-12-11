package vn.edu.dut.tiu.ui.home

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import vn.edu.dut.tiu.R
import vn.edu.dut.tiu.data.model.Transaction
import vn.edu.dut.tiu.data.model.TransactionType
import vn.edu.dut.tiu.databinding.BottomSheetDayTransactionsBinding
import vn.edu.dut.tiu.databinding.FragmentHomeBinding
import vn.edu.dut.tiu.databinding.ItemDayCalendarBinding
import vn.edu.dut.tiu.ui.common.appContainer
import vn.edu.dut.tiu.ui.common.collectOnStarted
import vn.edu.dut.tiu.ui.common.setup
import vn.edu.dut.tiu.util.DateUtils
import vn.edu.dut.tiu.util.MoneyFormat
import java.time.LocalDate

/** Nhật ký: xem (Read) giao dịch trong tháng; chế độ Lịch chi tiêu & Nhật ký ảnh. */
class HomeFragment : Fragment(R.layout.fragment_home) {

    private val vm: HomeViewModel by viewModels {
        viewModelFactory {
            initializer { HomeViewModel(appContainer.transactionRepository, appContainer.categoryRepository) }
        }
    }

    private var photoDialog: AlertDialog? = null
    private var viewingTransactionId: String? = null
    private var daySheet: BottomSheetDialog? = null
    private var daySheetBinding: BottomSheetDayTransactionsBinding? = null
    private var viewingDayDate: LocalDate? = null
    private var viewingDayPhotoMode: Boolean = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentHomeBinding.bind(view)
        // Set setup default
        b.topBar.setup(this)
        
        b.btnSearchHome.setOnClickListener {
            findNavController().navigate(R.id.searchFragment)
        }

        val calendarAdapter = CalendarAdapter(::openDay)
        b.recyclerCalendar.adapter = calendarAdapter

        b.btnPrevMonth.setOnClickListener { vm.previousMonth() }
        b.btnNextMonth.setOnClickListener { vm.nextMonth() }

        b.btnTabCalendar.setOnClickListener {
            b.btnTabCalendar.setBackgroundResource(R.drawable.bg_toggle_selected)
            b.btnTabCalendar.setTextColor(resources.getColor(R.color.tiu_ink, null))
            b.btnTabPhoto.setBackgroundResource(0)
            b.btnTabPhoto.setTextColor(resources.getColor(R.color.tiu_text_secondary, null))
            calendarAdapter.setPhotoMode(false)
            b.tvEyebrow.text = "LỊCH CHI TIÊU"
            b.calendarSummary.visibility = View.VISIBLE
            b.expenseLegend.visibility = View.VISIBLE
            b.summaryDivider.visibility = View.VISIBLE
        }

        b.btnTabPhoto.setOnClickListener {
            b.btnTabPhoto.setBackgroundResource(R.drawable.bg_toggle_selected)
            b.btnTabPhoto.setTextColor(resources.getColor(R.color.tiu_ink, null))
            b.btnTabCalendar.setBackgroundResource(0)
            b.btnTabCalendar.setTextColor(resources.getColor(R.color.tiu_text_secondary, null))
            calendarAdapter.setPhotoMode(true)
            b.tvEyebrow.text = "NHẬT KÝ ẢNH"
            b.calendarSummary.visibility = View.GONE
            b.expenseLegend.visibility = View.GONE
            b.summaryDivider.visibility = View.GONE
        }

        collectOnStarted(vm.state) { s ->
            val selectedId = viewingTransactionId
            if (selectedId != null && !s.loading && s.items.filterIsInstance<HomeItem.Row>().none { it.transaction.id == selectedId }) {
                photoDialog?.dismiss()
            }
            val activeDate = viewingDayDate
            val activeSheet = daySheet
            val activeBinding = daySheetBinding
            if (activeDate != null && activeSheet?.isShowing == true && activeBinding != null && !s.loading) {
                val updatedRows = rowsForDate(s.items, activeDate, viewingDayPhotoMode)
                if (updatedRows.isEmpty()) {
                    activeSheet.dismiss()
                } else {
                    bindDaySheet(activeBinding, activeDate, updatedRows, viewingDayPhotoMode)
                }
            }
            b.textMonth.text = s.monthLabel
            b.btnNextMonth.alpha = if (s.canGoNext) 1f else 0.3f

            b.tvTitle.text = s.monthLabel.replace(", ${LocalDate.now(DateUtils.zone).year}", "")
            val count = s.items.count { it is HomeItem.Row }
            b.tvSubtitle.text = "$count khoản chi · ${MoneyFormat.format(s.expense)}"

            if (s.maxExpenseDate != null) {
                b.tvMaxExpense.text = "${s.maxExpenseDate.dayOfMonth}/${s.maxExpenseDate.monthValue} · ${MoneyFormat.format(s.maxExpenseAmount)}"
            } else {
                b.tvMaxExpense.text = "–"
            }
            b.tvAvgExpense.text = MoneyFormat.format(s.averageExpensePerDay)

            // Tính số ô trống trước ngày mùng 1
            val firstDayOfWeek = if (s.daysInMonth.isNotEmpty()) s.daysInMonth.first().dayOfWeek.value else 1
            val blanks = firstDayOfWeek - 1
            val calendarItems = List(blanks) { null } + s.daysInMonth
            calendarAdapter.submitData(calendarItems, s.expenseByDate, s.photoByDate, s.maxExpenseAmount)
            // BUG-08 (Tuần 5): trên màn nhỏ wrap_content chỉ đo 2 hàng -> mất ngày 9..31.
            // Đặt chiều cao = số hàng × cạnh ô vuông (ô 1:1, rộng = 1/7 lưới).
            val rv = b.recyclerCalendar
            rv.post {
                val rows = (calendarItems.size + 6) / 7
                val cell = (rv.width - rv.paddingStart - rv.paddingEnd) / 7
                if (cell > 0 && rv.layoutParams.height != rows * cell) {
                    rv.layoutParams = rv.layoutParams.apply { height = rows * cell }
                }
            }
        }
        collectOnStarted(vm.messages) { msg -> Snackbar.make(view, msg, Snackbar.LENGTH_SHORT).show() }
    }
    private fun rowsForDate(items: List<HomeItem>, date: LocalDate, photoMode: Boolean): List<HomeItem.Row> =
        items.filterIsInstance<HomeItem.Row>()
            .filter { DateUtils.toLocalDate(it.transaction.date) == date && (!photoMode || !it.transaction.imageUrl.isNullOrBlank()) }

    private fun openDay(date: LocalDate, photoMode: Boolean) {
        val rows = rowsForDate(vm.state.value.items, date, photoMode)
        if (rows.isEmpty()) {
            view?.let { Snackbar.make(it, if (photoMode) "Ngày này chưa có ảnh" else "Ngày này chưa có giao dịch", Snackbar.LENGTH_SHORT).show() }
            return
        }
        if (photoMode && rows.size == 1) {
            showPhoto(rows.single().transaction)
            return
        }
        showDayTransactionsSheet(date, rows, photoMode)
    }

    private fun showDayTransactionsSheet(date: LocalDate, rows: List<HomeItem.Row>, photoMode: Boolean) {
        daySheet?.dismiss()
        val sheetDialog = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetDayTransactionsBinding.inflate(layoutInflater)
        sheetDialog.setContentView(sheetBinding.root)

        sheetBinding.btnCloseSheet.setOnClickListener { sheetDialog.dismiss() }
        bindDaySheet(sheetBinding, date, rows, photoMode)

        sheetDialog.setOnShowListener {
            val sheet = sheetDialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            if (sheet != null) {
                sheet.setBackgroundColor(Color.TRANSPARENT)
                sheetDialog.behavior.apply {
                    skipCollapsed = true
                    state = BottomSheetBehavior.STATE_EXPANDED
                }
            }
            sheetBinding.sheetScroll.post {
                val maxScroll = (resources.displayMetrics.heightPixels * 0.55f).toInt()
                if (sheetBinding.sheetScroll.height > maxScroll) {
                    sheetBinding.sheetScroll.layoutParams = sheetBinding.sheetScroll.layoutParams.apply {
                        height = maxScroll
                    }
                }
            }
        }
        sheetDialog.setOnDismissListener {
            if (daySheet === sheetDialog) {
                daySheet = null
                daySheetBinding = null
                viewingDayDate = null
            }
        }

        viewingDayDate = date
        viewingDayPhotoMode = photoMode
        daySheet = sheetDialog
        daySheetBinding = sheetBinding
        sheetDialog.show()
    }

    private fun bindDaySheet(
        b: BottomSheetDayTransactionsBinding,
        date: LocalDate,
        rows: List<HomeItem.Row>,
        photoMode: Boolean,
    ) {
        b.tvSheetEyebrow.text = if (photoMode) "ẢNH TRONG NGÀY" else "LỊCH SỬ TRONG NGÀY"
        b.tvSheetDate.text = DateUtils.dayLabel(date)
        val net = rows.sumOf {
            if (it.transaction.type == TransactionType.INCOME) it.transaction.amount else -it.transaction.amount
        }
        b.tvSheetSummary.text = if (photoMode) {
            "${rows.size} ảnh chi tiêu"
        } else {
            val netText = if (net == 0L) MoneyFormat.format(0L) else MoneyFormat.signed(net, net > 0)
            "${rows.size} giao dịch · $netText"
        }
        b.tvSheetHint.visibility = if (photoMode) View.GONE else View.VISIBLE

        populateTransactionGroup(
            container = b.rowsContainer,
            rows = rows,
            onClick = { tx ->
                daySheet?.dismiss()
                if (photoMode) {
                    showPhoto(tx)
                } else {
                    findNavController().navigate(R.id.transactionEditorFragment, Bundle().apply {
                        putString("transactionId", tx.id)
                    })
                }
            },
            onLongClick = if (photoMode) null else { tx -> confirmDeleteTransaction(tx) },
        )
    }

    private fun confirmDeleteTransaction(tx: Transaction) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_delete_transaction, null)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setBackground(ColorDrawable(Color.TRANSPARENT))
            .create()

        val desc = "“${tx.note.ifBlank { tx.categoryName }}” · ${MoneyFormat.format(tx.amount)} · ${DateUtils.shortDate(tx.date)}"
        dialogView.findViewById<TextView>(R.id.dialogMessage).text = "$desc\nẢnh và ghi chú cũng sẽ bị xóa."

        dialogView.findViewById<View>(R.id.btnCancel).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<View>(R.id.btnConfirmDelete).setOnClickListener {
            dialog.dismiss()
            vm.delete(tx)
        }
        dialog.show()
    }

    private fun showPhoto(transaction: Transaction) {
        val imageUrl = transaction.imageUrl ?: return
        photoDialog?.dismiss()
        val image = ImageView(requireContext()).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                (resources.displayMetrics.heightPixels * 0.55f).toInt())
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Ảnh ${transaction.categoryName} · ${MoneyFormat.format(transaction.amount)}"
        }
        val source: Any = if (imageUrl.startsWith("data:image")) {
            try {
                Base64.decode(imageUrl.substringAfter(","), Base64.DEFAULT)
            } catch (_: IllegalArgumentException) {
                view?.let { Snackbar.make(it, "Không đọc được ảnh giao dịch", Snackbar.LENGTH_SHORT).show() }
                return
            }
        } else Uri.parse(imageUrl)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("${transaction.categoryName} · ${MoneyFormat.format(transaction.amount)}")
            .setView(image)
            .setNegativeButton("Đóng", null)
            .create()
        dialog.setOnDismissListener {
            Glide.with(image).clear(image)
            if (photoDialog === dialog) {
                photoDialog = null
                viewingTransactionId = null
            }
        }
        viewingTransactionId = transaction.id
        photoDialog = dialog
        dialog.show()
        Glide.with(image).load(source).error(R.drawable.bg_photo_empty).into(image)
    }

    override fun onDestroyView() {
        photoDialog?.dismiss()
        photoDialog = null
        viewingTransactionId = null
        daySheet?.dismiss()
        daySheet = null
        daySheetBinding = null
        viewingDayDate = null
        super.onDestroyView()
    }

}

class CalendarAdapter(private val onDayClick: (LocalDate, Boolean) -> Unit) : RecyclerView.Adapter<CalendarAdapter.VH>() {
    private var items: List<LocalDate?> = emptyList()
    private var expenseByDate: Map<LocalDate, Long> = emptyMap()
    private var photoByDate: Map<LocalDate, String> = emptyMap()
    private var maxAmount: Long = 0L
    private var isPhotoMode: Boolean = false

    fun submitData(days: List<LocalDate?>, expenses: Map<LocalDate, Long>, photos: Map<LocalDate, String>, max: Long) {
        items = days
        expenseByDate = expenses
        photoByDate = photos
        maxAmount = max
        notifyDataSetChanged()
    }

    fun setPhotoMode(photoMode: Boolean) {
        if (isPhotoMode != photoMode) {
            isPhotoMode = photoMode
            notifyDataSetChanged()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemDayCalendarBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val b = holder.b
        val context = holder.itemView.context
        Glide.with(context).clear(b.imgPhoto)
        b.imgPhoto.setImageDrawable(null)
        b.imgPhoto.visibility = View.GONE
        b.tvDay.visibility = View.GONE
        b.dot.visibility = View.GONE
        b.dayContainer.backgroundTintList = null
        b.dayContainer.setBackgroundColor(Color.TRANSPARENT)

        holder.itemView.setOnClickListener(null)
        val date = items[position] ?: return
        holder.itemView.setOnClickListener { onDayClick(date, isPhotoMode) }
        val amount = expenseByDate[date] ?: 0L
        if (isPhotoMode) {
            b.dayContainer.setBackgroundResource(R.drawable.bg_photo_empty)
            b.dayContainer.contentDescription = "Ngày ${date.dayOfMonth}, chưa có ảnh"
            val photoUrl = photoByDate[date]?.takeIf { it.isNotBlank() } ?: return
            b.imgPhoto.visibility = View.VISIBLE
            b.imgPhoto.imageTintList = null
            b.imgPhoto.setPadding(0, 0, 0, 0)
            b.imgPhoto.scaleType = ImageView.ScaleType.CENTER_CROP
            val imageSource: Any = if (photoUrl.startsWith("data:image")) {
                try {
                    Base64.decode(photoUrl.substringAfter(","), Base64.DEFAULT)
                } catch (_: IllegalArgumentException) {
                    b.imgPhoto.visibility = View.GONE
                    return
                }
            } else {
                Uri.parse(photoUrl)
            }
            b.dayContainer.contentDescription = "Ảnh chi tiêu ngày ${date.dayOfMonth}"
            val cornerPx = (10 * context.resources.displayMetrics.density).toInt()
            Glide.with(context)
                .load(imageSource)
                .transform(CenterCrop(), RoundedCorners(cornerPx))
                .placeholder(R.drawable.bg_photo_empty)
                .error(R.drawable.bg_photo_empty)
                .into(b.imgPhoto)
            return
        }

        b.dayContainer.contentDescription = "Ngày ${date.dayOfMonth}, ${MoneyFormat.format(amount)}"
        b.tvDay.visibility = View.VISIBLE
        b.tvDay.text = date.dayOfMonth.toString()
        b.dayContainer.setBackgroundResource(R.drawable.bg_calendar_day)
        val intensity = amount.toFloat() / maxAmount.coerceAtLeast(1L)
        b.tvDay.setTextColor(Color.parseColor(if (amount > 0 && intensity > 0.6f) "#FFFFFF" else "#4A3427"))
        if (amount > 0) {
            b.dot.visibility = View.VISIBLE
            val color = when {
                intensity > 0.6f -> "#E85D45"
                intensity > 0.3f -> "#FFAD66"
                else -> "#FFD8B5"
            }
            b.dayContainer.backgroundTintList = ColorStateList.valueOf(Color.parseColor(color))
        }
    }

    override fun getItemCount(): Int = items.size

    class VH(val b: ItemDayCalendarBinding) : RecyclerView.ViewHolder(b.root)
}
