package com.obetjoy.pos.ui.services

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.obetjoy.pos.data.entity.ServiceEntity
import com.obetjoy.pos.databinding.ItemServiceBinding
import com.obetjoy.pos.util.CurrencyFormatter

class ServiceAdapter(
    private val onClick: (ServiceEntity) -> Unit,
) : ListAdapter<ServiceEntity, ServiceAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemServiceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onClick)
    }

    class ViewHolder(private val binding: ItemServiceBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(service: ServiceEntity, onClick: (ServiceEntity) -> Unit) {
            binding.textName.text = service.name
            binding.textPrice.text = CurrencyFormatter.format(service.price)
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
