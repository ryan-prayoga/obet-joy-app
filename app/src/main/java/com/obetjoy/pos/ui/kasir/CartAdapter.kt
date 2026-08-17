package com.obetjoy.pos.ui.kasir

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.obetjoy.pos.data.entity.TransactionItemEntity
import com.obetjoy.pos.databinding.ItemCartBinding
import com.obetjoy.pos.util.CurrencyFormatter

/** Baris cart Kasir (Phase 3) — qty di sini adalah qty pesanan, bukan usedQty (Section 11). */
class CartAdapter(
    private val onIncrement: (TransactionItemEntity) -> Unit,
    private val onDecrement: (TransactionItemEntity) -> Unit,
    private val onRemove: (TransactionItemEntity) -> Unit,
) : ListAdapter<TransactionItemEntity, CartAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCartBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onIncrement, onDecrement, onRemove)
    }

    class ViewHolder(private val binding: ItemCartBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            item: TransactionItemEntity,
            onIncrement: (TransactionItemEntity) -> Unit,
            onDecrement: (TransactionItemEntity) -> Unit,
            onRemove: (TransactionItemEntity) -> Unit,
        ) {
            binding.textName.text = item.itemName
            binding.textPriceEach.text = if (item.returnedQty > 0) {
                "${CurrencyFormatter.format(item.sellPrice)} / item (Retur ${item.returnedQty})"
            } else {
                "${CurrencyFormatter.format(item.sellPrice)} / item"
            }
            binding.textQty.text = item.qty.toString()
            binding.textSubtotal.text = CurrencyFormatter.format(item.subtotal)
            binding.buttonMinus.setOnClickListener { onDecrement(item) }
            binding.buttonPlus.setOnClickListener { onIncrement(item) }
            binding.buttonRemove.setOnClickListener { onRemove(item) }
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
