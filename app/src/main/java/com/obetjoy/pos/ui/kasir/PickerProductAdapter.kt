package com.obetjoy.pos.ui.kasir

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.obetjoy.pos.data.entity.ProductEntity
import com.obetjoy.pos.databinding.ItemPickerBinding
import com.obetjoy.pos.util.CurrencyFormatter

/** List barang di dialog "+ Barang" Kasir — tap = tambah ke cart qty 1 (Phase 3). */
class PickerProductAdapter(
    private val onClick: (ProductEntity) -> Unit,
) : ListAdapter<ProductEntity, PickerProductAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPickerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onClick)
    }

    class ViewHolder(private val binding: ItemPickerBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(product: ProductEntity, onClick: (ProductEntity) -> Unit) {
            binding.textName.text = product.name
            binding.textSub.text = "${CurrencyFormatter.format(product.sellPrice)} · Stok: ${product.stock}"
            binding.root.setOnClickListener { onClick(product) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ProductEntity>() {
            override fun areItemsTheSame(oldItem: ProductEntity, newItem: ProductEntity) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: ProductEntity, newItem: ProductEntity) = oldItem == newItem
        }
    }
}
