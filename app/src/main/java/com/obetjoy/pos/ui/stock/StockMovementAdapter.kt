package com.obetjoy.pos.ui.stock

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.obetjoy.pos.R
import com.obetjoy.pos.data.entity.StockMovementEntity
import com.obetjoy.pos.databinding.ItemStockMovementBinding
import com.obetjoy.pos.util.DateFormatter
import com.obetjoy.pos.util.StatusFormatter

/** Riwayat movement satu produk (Section 15/16) — dialog "Riwayat Stok" (Phase 4 stock detail). */
class StockMovementAdapter : ListAdapter<StockMovementEntity, StockMovementAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemStockMovementBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(private val binding: ItemStockMovementBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(movement: StockMovementEntity) {
            binding.textType.text = StatusFormatter.formatMovementType(movement.type)
            binding.textQuantity.text = if (movement.quantity >= 0) "+${movement.quantity}" else movement.quantity.toString()
            binding.textQuantity.setTextColor(
                binding.root.context.getColor(if (movement.quantity < 0) R.color.error else R.color.on_surface),
            )
            binding.textDate.text = DateFormatter.formatDateTime(movement.createdAt)
            if (movement.note.isNullOrBlank()) {
                binding.textNote.visibility = View.GONE
            } else {
                binding.textNote.visibility = View.VISIBLE
                binding.textNote.text = movement.note
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<StockMovementEntity>() {
            override fun areItemsTheSame(oldItem: StockMovementEntity, newItem: StockMovementEntity) =
                oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: StockMovementEntity, newItem: StockMovementEntity) =
                oldItem == newItem
        }
    }
}
