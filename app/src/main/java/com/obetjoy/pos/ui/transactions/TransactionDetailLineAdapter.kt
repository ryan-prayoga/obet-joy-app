package com.obetjoy.pos.ui.transactions

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.obetjoy.pos.data.entity.TransactionItemEntity
import com.obetjoy.pos.databinding.ItemTransactionDetailLineBinding
import com.obetjoy.pos.util.CurrencyFormatter
import com.obetjoy.pos.util.StatusFormatter

/** Baris item read-only di dialog detail transaksi (Phase 7) — tanpa aksi, cuma tampilan. */
class TransactionDetailLineAdapter : ListAdapter<TransactionItemEntity, TransactionDetailLineAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTransactionDetailLineBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(private val binding: ItemTransactionDetailLineBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: TransactionItemEntity) {
            val statusLabel = StatusFormatter.formatItemStatus(item.qty, item.usedQty, item.returnedQty)
            binding.textName.text = item.itemName
            binding.textQtyStatus.text = "Qty ${item.qty} · Dipakai ${item.usedQty} · Retur ${item.returnedQty} · $statusLabel"
            binding.textSubtotal.text = CurrencyFormatter.format(item.subtotal)
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<TransactionItemEntity>() {
            override fun areItemsTheSame(oldItem: TransactionItemEntity, newItem: TransactionItemEntity) =
                oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: TransactionItemEntity, newItem: TransactionItemEntity) =
                oldItem == newItem
        }
    }
}
