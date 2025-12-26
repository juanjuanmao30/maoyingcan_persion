package com.example.libraryhomework.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.libraryhomework.databinding.ItemFineRuleBinding
import com.example.libraryhomework.viewmodel.FineRuleUiModel

class FineRuleAdapter : ListAdapter<FineRuleUiModel, FineRuleAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFineRuleBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemFineRuleBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(model: FineRuleUiModel) {
            binding.categoryInfo.text = "分类 ${model.categoryId}"
            binding.fineValue.text = "单日罚款 ${model.dailyFine} 角"
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<FineRuleUiModel>() {
            override fun areItemsTheSame(oldItem: FineRuleUiModel, newItem: FineRuleUiModel): Boolean {
                return oldItem.categoryId == newItem.categoryId
            }

            override fun areContentsTheSame(oldItem: FineRuleUiModel, newItem: FineRuleUiModel): Boolean {
                return oldItem == newItem
            }
        }
    }
}
