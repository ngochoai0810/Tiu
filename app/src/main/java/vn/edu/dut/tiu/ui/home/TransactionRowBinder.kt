package vn.edu.dut.tiu.ui.home

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.bitmap.CircleCrop
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import vn.edu.dut.tiu.R
import vn.edu.dut.tiu.data.model.Transaction
import vn.edu.dut.tiu.data.model.TransactionType
import vn.edu.dut.tiu.databinding.ItemTransactionBinding
import vn.edu.dut.tiu.ui.common.decodeReceiptImageModel
import vn.edu.dut.tiu.util.DateUtils
import vn.edu.dut.tiu.util.MoneyFormat

/** Lấy dòng phụ cho từng khoản giao dịch: ưu tiên ghi chú, nếu trống thì hiển thị giờ HH:mm. */
internal fun resolveSubtext(note: String, dateMillis: Long): String {
    val trimmed = note.trim()
    return trimmed.ifEmpty { DateUtils.formatTime(dateMillis) }
}

/** Đổ dữ liệu một giao dịch vào layout [ItemTransactionBinding] theo thiết kế dòng rõ ràng. */
fun bindTransactionRow(
    b: ItemTransactionBinding,
    row: HomeItem.Row,
    onClick: (Transaction) -> Unit,
    onLongClick: ((Transaction) -> Unit)? = null,
) {
    val tx = row.transaction
    val context = b.root.context
    val isIncome = tx.type == TransactionType.INCOME

    b.textCategory.text = tx.categoryName.ifBlank { "Khác" }
    b.textNote.text = resolveSubtext(tx.note, tx.date)
    b.textNote.visibility = View.VISIBLE

    b.textAmount.text = MoneyFormat.signed(tx.amount, isIncome)
    b.textAmount.setTextColor(
        ContextCompat.getColor(context, if (isIncome) R.color.tiu_income else R.color.tiu_expense)
    )

    Glide.with(b.imgThumb).clear(b.imgThumb)
    b.textIcon.text = row.icon.ifBlank { "•" }

    val imageModel = decodeReceiptImageModel(tx.imageUrl)
    if (imageModel != null) {
        b.imgThumb.visibility = View.VISIBLE
        b.thumbRing.visibility = View.VISIBLE
        b.textIcon.visibility = View.GONE
        Glide.with(b.imgThumb)
            .load(imageModel)
            .transform(CircleCrop())
            .listener(object : RequestListener<Drawable> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<Drawable>,
                    isFirstResource: Boolean,
                ): Boolean {
                    b.imgThumb.visibility = View.GONE
                    b.thumbRing.visibility = View.GONE
                    b.textIcon.visibility = View.VISIBLE
                    return false
                }

                override fun onResourceReady(
                    resource: Drawable,
                    model: Any,
                    target: Target<Drawable>?,
                    dataSource: DataSource,
                    isFirstResource: Boolean,
                ): Boolean = false
            })
            .into(b.imgThumb)
    } else {
        b.imgThumb.visibility = View.GONE
        b.thumbRing.visibility = View.GONE
        b.textIcon.visibility = View.VISIBLE
    }

    b.root.setOnClickListener { onClick(tx) }
    if (onLongClick != null) {
        b.root.isLongClickable = true
        b.root.setOnLongClickListener {
            onLongClick(tx)
            true
        }
    } else {
        b.root.setOnLongClickListener(null)
        b.root.isLongClickable = false
    }
}

/** Đổ danh sách giao dịch vào một thẻ nhóm, tự chèn đường kẻ ngang mảnh 1dp giữa các dòng. */
fun populateTransactionGroup(
    container: ViewGroup,
    rows: List<HomeItem.Row>,
    onClick: (Transaction) -> Unit,
    onLongClick: ((Transaction) -> Unit)? = null,
) {
    val context = container.context
    for (i in 0 until container.childCount) {
        container.getChildAt(i).findViewById<ImageView?>(R.id.imgThumb)?.let { thumb ->
            Glide.with(context).clear(thumb)
        }
    }
    container.removeAllViews()

    val inflater = LayoutInflater.from(context)
    val dividerHeight = (1f * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
    val dividerColor = ContextCompat.getColor(context, R.color.tiu_divider)

    rows.forEachIndexed { index, row ->
        val rowBinding = ItemTransactionBinding.inflate(inflater, container, false)
        bindTransactionRow(rowBinding, row, onClick, onLongClick)
        container.addView(rowBinding.root)

        if (index < rows.lastIndex) {
            val divider = View(context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dividerHeight)
                setBackgroundColor(dividerColor)
            }
            container.addView(divider)
        }
    }
}
