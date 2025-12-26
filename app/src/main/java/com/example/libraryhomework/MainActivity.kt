package com.example.libraryhomework

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.libraryhomework.R
import com.example.libraryhomework.databinding.ActivityMainBinding
import com.example.libraryhomework.ui.FineManagementFragment
import com.example.libraryhomework.ui.LibraryFragment
import com.example.libraryhomework.ui.PermissionCheckFragment

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupNavigation()
        if (savedInstanceState == null) {
            switchFragment(LibraryFragment())
        }
    }

    private fun setupNavigation() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_library -> switchFragment(LibraryFragment())
                R.id.nav_fine -> switchFragment(FineManagementFragment())
                R.id.nav_permission -> switchFragment(PermissionCheckFragment())
                else -> false
            }
        }
    }

    private fun switchFragment(fragment: Fragment): Boolean {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
        return true
    }
}
