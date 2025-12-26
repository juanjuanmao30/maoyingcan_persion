package com.example.libraryhomework.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.libraryhomework.databinding.ItemStudentBinding
import com.example.libraryhomework.viewmodel.StudentUiModel

class StudentAdapter : ListAdapter<StudentUiModel, StudentAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemStudentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemStudentBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(model: StudentUiModel) {
            binding.studentName.text = "${model.id} - ${model.name}"
            binding.overdueStatus.text = if (model.hasOverdue) "有逾期记录" else "无逾期记录"
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<StudentUiModel>() {
            override fun areItemsTheSame(oldItem: StudentUiModel, newItem: StudentUiModel): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: StudentUiModel, newItem: StudentUiModel): Boolean {
                return oldItem == newItem
            }
        }
    }
}
