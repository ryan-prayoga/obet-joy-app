package com.obetjoy.pos.ui.products

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.obetjoy.pos.R
import com.obetjoy.pos.data.entity.ProductEntity
import com.obetjoy.pos.databinding.ItemProductBinding
import com.obetjoy.pos.util.CurrencyFormatter

class ProductAdapter(
    private val onClick: (ProductEntity) -> Unit,
) : ListAdapter<ProductEntity, ProductAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onClick)
    }

    class ViewHolder(private val binding: ItemProductBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(product: ProductEntity, onClick: (ProductEntity) -> Unit) {
            binding.textName.text = product.name
            val priceText = if (product.costPrice > 0) {
                "Modal ${CurrencyFormatter.format(product.costPrice)} · Jual ${CurrencyFormatter.format(product.sellPrice)}"
            } else {
                "Jual ${CurrencyFormatter.format(product.sellPrice)}"
            }
            binding.textPrices.text = priceText
            binding.textStock.text = "Stok: ${product.stock}"
            val lowStock = product.stock <= product.minimumStock
            binding.textStock.setTextColor(
                binding.root.context.getColor(if (lowStock) R.color.low_stock_warning else R.color.on_surface),
            )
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
