package com.example.libraryhomework.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.libraryhomework.databinding.ItemCategoryBinding
import com.example.libraryhomework.viewmodel.CategoryUiModel

class LibraryAdapter(
    private val onBorrow: (Int) -> Unit,
    private val onReturn: (Int) -> Unit

) : ListAdapter<CategoryUiModel, LibraryAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemCategoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(model: CategoryUiModel) {
            binding.categoryName.text = "分类 ${model.categoryId}: ${model.name}"

            val maxStock = currentList.maxOfOrNull { it.stock }?.coerceAtLeast(1) ?: 1
            binding.stockValue.text = if (model.stock > 0) {
                "库存 ${model.stock}"
            } else {
                "库存 0（缺货）"
            }
            binding.stockProgress.max = maxStock
            binding.stockProgress.progress = model.stock.coerceAtLeast(0)

            binding.borrowButton.isEnabled = model.stock > 0
            binding.borrowButton.setOnClickListener { onBorrow(model.categoryId) }
            binding.returnButton.setOnClickListener { onReturn(model.categoryId) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<CategoryUiModel>() {
            override fun areItemsTheSame(oldItem: CategoryUiModel, newItem: CategoryUiModel): Boolean {
                return oldItem.categoryId == newItem.categoryId
            }

            override fun areContentsTheSame(oldItem: CategoryUiModel, newItem: CategoryUiModel): Boolean {
                return oldItem == newItem
            }
        }
    }
}
