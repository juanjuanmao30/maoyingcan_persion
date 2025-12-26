package com.example.libraryhomework.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.libraryhomework.databinding.FragmentFineManagementBinding
import com.example.libraryhomework.ui.adapter.FineRuleAdapter
import com.example.libraryhomework.viewmodel.FineUiState
import com.example.libraryhomework.viewmodel.FineViewModel
import kotlinx.coroutines.launch

class FineManagementFragment : Fragment() {
    private var _binding: FragmentFineManagementBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FineViewModel by viewModels()
    private lateinit var adapter: FineRuleAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentFineManagementBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = FineRuleAdapter()
        binding.fineRuleList.layoutManager = LinearLayoutManager(requireContext())
        binding.fineRuleList.adapter = adapter
        binding.adjustButton.setOnClickListener { showAdjustDialog() }
        binding.calculateButton.setOnClickListener { showCalculateDialog() }
        observeState()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    when (state) {
                        is FineUiState.Loading -> Unit
                        is FineUiState.Ready -> {
                            adapter.submitList(state.rules)
                            val text = state.lastResult.orEmpty()
                            binding.lastResult.text = text
                            binding.lastResultCard.visibility = if (text.isBlank()) View.GONE else View.VISIBLE
                        }
                        is FineUiState.Error -> Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun showAdjustDialog() {
        val dialogView = layoutInflater.inflate(com.example.libraryhomework.R.layout.dialog_range_adjust, null)
        val startInput = dialogView.findViewById<EditText>(com.example.libraryhomework.R.id.start_category_input)
        val endInput = dialogView.findViewById<EditText>(com.example.libraryhomework.R.id.end_category_input)
        val deltaInput = dialogView.findViewById<EditText>(com.example.libraryhomework.R.id.delta_input)
        AlertDialog.Builder(requireContext())
            .setTitle("批量调整罚款规则")
            .setView(dialogView)
            .setPositiveButton("确认") { _, _ ->
                val start = startInput.text.toString().toIntOrNull()
                val end = endInput.text.toString().toIntOrNull()
                val delta = deltaInput.text.toString().toIntOrNull()
                if (start != null && end != null && delta != null) {
                    viewModel.adjustFine(start, end, delta)
                } else {
                    Toast.makeText(requireContext(), "请输入有效数字", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showCalculateDialog() {
        val dialogView = layoutInflater.inflate(com.example.libraryhomework.R.layout.dialog_calculate_fine, null)
        val categoryInput = dialogView.findViewById<EditText>(com.example.libraryhomework.R.id.category_input)
        val daysInput = dialogView.findViewById<EditText>(com.example.libraryhomework.R.id.days_input)
        AlertDialog.Builder(requireContext())
            .setTitle("罚款计算")
            .setView(dialogView)
            .setPositiveButton("计算") { _, _ ->
                val cat = categoryInput.text.toString().toIntOrNull()
                val days = daysInput.text.toString().toIntOrNull()
                if (cat != null && days != null) {
                    viewModel.calculateFine(cat, days)
                } else {
                    Toast.makeText(requireContext(), "请输入有效数字", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
