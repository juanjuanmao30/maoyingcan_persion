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
import com.example.libraryhomework.R
import com.example.libraryhomework.databinding.FragmentPermissionCheckBinding
import com.example.libraryhomework.ui.adapter.StudentAdapter
import com.example.libraryhomework.viewmodel.PermissionUiState
import com.example.libraryhomework.viewmodel.PermissionViewModel
import kotlinx.coroutines.launch

class PermissionCheckFragment : Fragment() {
    private var _binding: FragmentPermissionCheckBinding? = null
    private val binding get() = _binding!!
    private val viewModel: PermissionViewModel by viewModels()
    private lateinit var adapter: StudentAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentPermissionCheckBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = StudentAdapter()
        binding.studentList.layoutManager = LinearLayoutManager(requireContext())
        binding.studentList.adapter = adapter
        binding.markOverdueButton.setOnClickListener { showMarkDialog() }
        binding.checkPermissionButton.setOnClickListener { showCheckDialog() }
        observeState()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    when (state) {
                        is PermissionUiState.Loading -> Unit
                        is PermissionUiState.Ready -> {
                            adapter.submitList(state.students)
                            val text = state.message.orEmpty()
                            binding.permissionResult.text = text
                            binding.permissionResultCard.visibility = if (text.isBlank()) View.GONE else View.VISIBLE
                        }
                        is PermissionUiState.Error -> Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun showMarkDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_student_input, null)
        val idInput = dialogView.findViewById<EditText>(R.id.student_id_field)
        AlertDialog.Builder(requireContext())
            .setTitle("标记逾期")
            .setView(dialogView)
            .setPositiveButton("确认") { _, _ ->
                val id = idInput.text.toString().toIntOrNull()
                if (id != null) {
                    viewModel.markOverdue(id)
                } else {
                    Toast.makeText(requireContext(), "请输入有效学号", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showCheckDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_student_input, null)
        val idInput = dialogView.findViewById<EditText>(R.id.student_id_field)
        AlertDialog.Builder(requireContext())
            .setTitle("权限校验")
            .setView(dialogView)
            .setPositiveButton("校验") { _, _ ->
                val id = idInput.text.toString().toIntOrNull()
                if (id != null) {
                    viewModel.checkPermission(id)
                } else {
                    Toast.makeText(requireContext(), "请输入有效学号", Toast.LENGTH_SHORT).show()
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
