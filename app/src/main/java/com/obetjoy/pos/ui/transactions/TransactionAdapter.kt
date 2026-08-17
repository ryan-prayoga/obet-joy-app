package com.obetjoy.pos.ui.transactions

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.obetjoy.pos.R
import com.obetjoy.pos.data.entity.TransactionEntity
import com.obetjoy.pos.databinding.ItemTransactionBinding
import com.obetjoy.pos.util.Constants
import com.obetjoy.pos.util.CurrencyFormatter
import com.obetjoy.pos.util.DateFormatter
import com.obetjoy.pos.util.StatusFormatter

/** List Riwayat (Phase 7) — tap = detail transaksi. */
class TransactionAdapter(
    private val onClick: (TransactionEntity) -> Unit,
) : ListAdapter<TransactionEntity, TransactionAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onClick)
    }

    class ViewHolder(private val binding: ItemTransactionBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(transaction: TransactionEntity, onClick: (TransactionEntity) -> Unit) {
            binding.textInvoice.text = transaction.invoiceNumber
            binding.textStatus.text = StatusFormatter.formatTransactionStatus(transaction.status)
            binding.textStatus.setTextColor(
                binding.root.context.getColor(
                    when (transaction.status) {
                        Constants.STATUS_COMPLETED -> R.color.on_surface
                        Constants.STATUS_DRAFT -> R.color.primary
                        Constants.STATUS_CANCELLED, Constants.STATUS_VOID -> R.color.error
                        else -> R.color.on_surface
                    },
                ),
            )
            val summary = listOfNotNull(transaction.customerName, transaction.motorBrand, transaction.motorType, transaction.plateNumber)
            binding.textCustomerSummary.text = summary.joinToString(" · ").ifBlank { "Tanpa data pelanggan" }
            binding.textDate.text = DateFormatter.formatDateTime(transaction.createdAt)
            binding.textTotal.text = CurrencyFormatter.format(transaction.grandTotal)
            binding.root.setOnClickListener { onClick(transaction) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<TransactionEntity>() {
            override fun areItemsTheSame(oldItem: TransactionEntity, newItem: TransactionEntity) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: TransactionEntity, newItem: TransactionEntity) = oldItem == newItem
        }
    }
}
