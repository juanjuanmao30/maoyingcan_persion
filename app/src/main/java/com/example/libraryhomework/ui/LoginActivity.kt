package com.example.libraryhomework.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.example.libraryhomework.MainActivity
import com.example.libraryhomework.databinding.ActivityLoginBinding
import com.example.libraryhomework.databinding.DialogRegisterBinding
import com.example.libraryhomework.viewmodel.LoginUiState
import com.example.libraryhomework.viewmodel.LoginViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupListeners()
        observeState()
        viewModel.tryAutoLogin()
    }

    private fun setupListeners() {
        binding.loginButton.setOnClickListener {
            val id = binding.studentIdInput.text.toString()
            val password = binding.passwordInput.text.toString()
            val remember = binding.rememberCheck.isChecked
            val autoLogin = binding.autoLoginCheck.isChecked
            viewModel.login(id, password, remember, autoLogin)
        }

        binding.registerButton.setOnClickListener {
            showRegisterDialog()
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            viewModel.state.collectLatest { state ->
                when (state) {
                    is LoginUiState.Error -> Toast.makeText(this@LoginActivity, state.message, Toast.LENGTH_SHORT).show()
                    is LoginUiState.Success -> {
                        startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                        finish()
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun showRegisterDialog() {
        val dialogBinding = DialogRegisterBinding.inflate(layoutInflater)
        AlertDialog.Builder(this)
            .setTitle("注册新账号")
            .setView(dialogBinding.root)
            .setPositiveButton("注册") { _, _ ->
                val id = dialogBinding.regIdInput.text.toString()
                val name = dialogBinding.regNameInput.text.toString()
                val pwd = dialogBinding.regPwdInput.text.toString()
                val confirm = dialogBinding.regPwdConfirm.text.toString()
                viewModel.register(id, name, pwd, confirm)
            }
            .setNegativeButton("取消", null)
            .show()
    }
}
