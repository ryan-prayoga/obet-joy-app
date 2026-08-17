package com.obetjoy.pos.ui.stock

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.obetjoy.pos.data.dao.ProductUsageRow
import com.obetjoy.pos.databinding.ItemUsageBinding
import com.obetjoy.pos.util.StatusFormatter

/** Baris barang di tab "Pemakaian" (Phase 4) — Mark Used / Undo / Return per item transaksi. */
class UsageAdapter(
    private val onUse: (ProductUsageRow) -> Unit,
    private val onUndo: (ProductUsageRow) -> Unit,
    private val onReturn: (ProductUsageRow) -> Unit,
) : ListAdapter<ProductUsageRow, UsageAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemUsageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onUse, onUndo, onReturn)
    }

    class ViewHolder(private val binding: ItemUsageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            row: ProductUsageRow,
            onUse: (ProductUsageRow) -> Unit,
            onUndo: (ProductUsageRow) -> Unit,
            onReturn: (ProductUsageRow) -> Unit,
        ) {
            val item = row.item
            val status = StatusFormatter.formatItemStatus(item.qty, item.usedQty, item.returnedQty)
            binding.textInvoice.text = row.invoiceNumber
            binding.textItemName.text = item.itemName
            binding.textStatus.text =
                "Qty ${item.qty} · Dipakai ${item.usedQty} · Retur ${item.returnedQty} · $status"

            binding.buttonUse.isEnabled = item.usedQty < item.qty
            binding.buttonUndo.isEnabled = item.usedQty > item.returnedQty
            binding.buttonReturn.isEnabled = item.usedQty > item.returnedQty

            binding.buttonUse.setOnClickListener { onUse(row) }
            binding.buttonUndo.setOnClickListener { onUndo(row) }
            binding.buttonReturn.setOnClickListener { onReturn(row) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ProductUsageRow>() {
            override fun areItemsTheSame(oldItem: ProductUsageRow, newItem: ProductUsageRow) =
                oldItem.item.id == newItem.item.id
            override fun areContentsTheSame(oldItem: ProductUsageRow, newItem: ProductUsageRow) =
                oldItem == newItem
        }
    }
}
