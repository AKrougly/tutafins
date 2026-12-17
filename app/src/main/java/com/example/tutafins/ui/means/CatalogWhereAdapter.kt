package com.example.tutafins.ui.means

import android.graphics.Color
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutafins.data.db.CatalogWhereEntity
import com.example.tutafins.databinding.ItemCatalogWhereBinding

class CatalogWhereAdapter(
    private val onItemClick: (CatalogWhereEntity) -> Unit
) : ListAdapter<CatalogWhereEntity, CatalogWhereAdapter.WhereViewHolder>(WhereDiffCallback()) {

    private var selectedId: Long? = null

    fun getSelectedItem(): CatalogWhereEntity? {
        val id = selectedId ?: return currentList.firstOrNull()
        return currentList.firstOrNull { it.id == id } ?: currentList.firstOrNull()
    }

    override fun submitList(list: List<CatalogWhereEntity>?) {
        super.submitList(list)
        if (selectedId == null && !list.isNullOrEmpty()) {
            selectedId = list.first().id
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WhereViewHolder {
        val binding = ItemCatalogWhereBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return WhereViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: WhereViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item, item.id == selectedId)
    }

    inner class WhereViewHolder(
        private val binding: ItemCatalogWhereBinding,
        private val onItemClick: (CatalogWhereEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CatalogWhereEntity, isSelected: Boolean) {
            binding.textWhereName.text = item.name
            binding.textWhereType.text = item.type

            val context = binding.root.context
            if (isSelected) {
                val typedValue = TypedValue()
                context.theme.resolveAttribute(com.google.android.material.R.attr.colorPrimary, typedValue, true)
                binding.cardWhereRoot.setCardBackgroundColor(typedValue.data)
                binding.textWhereName.setTextColor(Color.WHITE)
                binding.textWhereType.setTextColor(Color.parseColor("#E0E0E0"))
                binding.cardWhereRoot.strokeWidth = 0
            } else {
                val typedValue = TypedValue()
                context.theme.resolveAttribute(com.google.android.material.R.attr.colorSurface, typedValue, true)
                binding.cardWhereRoot.setCardBackgroundColor(typedValue.data)
                val textTypedValue = TypedValue()
                context.theme.resolveAttribute(com.google.android.material.R.attr.colorOnSurface, textTypedValue, true)
                binding.textWhereName.setTextColor(textTypedValue.data)
                val secondaryTextTypedValue = TypedValue()
                context.theme.resolveAttribute(com.google.android.material.R.attr.colorOnSurfaceVariant, secondaryTextTypedValue, true)
                binding.textWhereType.setTextColor(secondaryTextTypedValue.data)
                binding.cardWhereRoot.strokeWidth = 2
            }

            binding.root.setOnClickListener {
                selectedId = item.id
                notifyDataSetChanged()
                onItemClick(item)
            }
        }
    }

    class WhereDiffCallback : DiffUtil.ItemCallback<CatalogWhereEntity>() {
        override fun areItemsTheSame(oldItem: CatalogWhereEntity, newItem: CatalogWhereEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: CatalogWhereEntity, newItem: CatalogWhereEntity): Boolean {
            return oldItem == newItem
        }
    }
}
