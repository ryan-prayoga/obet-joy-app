package com.obetjoy.pos.ui.kasir

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.obetjoy.pos.data.entity.ServiceEntity
import com.obetjoy.pos.databinding.ItemPickerBinding
import com.obetjoy.pos.util.CurrencyFormatter

/** List jasa di dialog "+ Jasa" Kasir — tap = tambah ke cart qty 1 (Phase 3). */
class PickerServiceAdapter(
    private val onClick: (ServiceEntity) -> Unit,
) : ListAdapter<ServiceEntity, PickerServiceAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPickerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onClick)
    }

    class ViewHolder(private val binding: ItemPickerBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(service: ServiceEntity, onClick: (ServiceEntity) -> Unit) {
            binding.textName.text = service.name
            binding.textSub.text = CurrencyFormatter.format(service.price)
            binding.root.setOnClickListener { onClick(service) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ServiceEntity>() {
            override fun areItemsTheSame(oldItem: ServiceEntity, newItem: ServiceEntity) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: ServiceEntity, newItem: ServiceEntity) = oldItem == newItem
        }
    }
}
