package com.example.tutafins.ui.means

import android.graphics.Color
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutafins.data.db.CatalogWhatEntity
import com.example.tutafins.databinding.ItemCatalogWhatBinding

class CatalogWhatAdapter(
    private val onItemClick: (CatalogWhatEntity) -> Unit
) : ListAdapter<CatalogWhatEntity, CatalogWhatAdapter.WhatViewHolder>(WhatDiffCallback()) {

    private var selectedId: Long? = null

    fun getSelectedItem(): CatalogWhatEntity? {
        val id = selectedId ?: return currentList.firstOrNull()
        return currentList.firstOrNull { it.id == id } ?: currentList.firstOrNull()
    }

    override fun submitList(list: List<CatalogWhatEntity>?) {
        super.submitList(list)
        if (selectedId == null && !list.isNullOrEmpty()) {
            selectedId = list.first().id
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WhatViewHolder {
        val binding = ItemCatalogWhatBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return WhatViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: WhatViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item, item.id == selectedId)
    }

    inner class WhatViewHolder(
        private val binding: ItemCatalogWhatBinding,
        private val onItemClick: (CatalogWhatEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CatalogWhatEntity, isSelected: Boolean) {
            binding.textWhatName.text = item.name

            val context = binding.root.context
            if (isSelected) {
                val typedValue = TypedValue()
                context.theme.resolveAttribute(com.google.android.material.R.attr.colorPrimary, typedValue, true)
                binding.cardWhatRoot.setCardBackgroundColor(typedValue.data)
                binding.textWhatName.setTextColor(Color.WHITE)
                binding.cardWhatRoot.strokeWidth = 0
            } else {
                val typedValue = TypedValue()
                context.theme.resolveAttribute(com.google.android.material.R.attr.colorSurface, typedValue, true)
                binding.cardWhatRoot.setCardBackgroundColor(typedValue.data)
                val textTypedValue = TypedValue()
                context.theme.resolveAttribute(com.google.android.material.R.attr.colorOnSurface, textTypedValue, true)
                binding.textWhatName.setTextColor(textTypedValue.data)
                binding.cardWhatRoot.strokeWidth = 2
            }

            binding.root.setOnClickListener {
                selectedId = item.id
                notifyDataSetChanged()
                onItemClick(item)
            }
        }
    }

    class WhatDiffCallback : DiffUtil.ItemCallback<CatalogWhatEntity>() {
        override fun areItemsTheSame(oldItem: CatalogWhatEntity, newItem: CatalogWhatEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: CatalogWhatEntity, newItem: CatalogWhatEntity): Boolean {
            return oldItem == newItem
        }
    }
}
