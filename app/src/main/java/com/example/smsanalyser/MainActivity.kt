package com.example.smsanalyser

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.smsanalyser.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val summaryAdapter = SummaryAdapter()

    private val viewModel: TransactionSummaryViewModel by viewModels {
        TransactionSummaryViewModelFactory(SmsRepository(contentResolver))
    }

    private val smsPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                loadAndShowSummary()
            } else {
                binding.statusText.text = getString(R.string.status_denied)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.summaryRecycler.layoutManager = LinearLayoutManager(this)
        binding.summaryRecycler.adapter = summaryAdapter

        binding.requestPermissionButton.setOnClickListener {
            requestSmsPermissionAndLoad()
        }

        lifecycleScope.launch {
            viewModel.uiState.collect { state ->
                when {
                    state.loading       -> binding.statusText.text = getString(R.string.status_loading)
                    state.error != null -> binding.statusText.text = state.error
                    state.items.isEmpty() -> binding.statusText.text = getString(R.string.no_data)
                    else                -> binding.statusText.text = getString(R.string.status_done)
                }
                summaryAdapter.submitList(state.items)
            }
        }

        requestSmsPermissionAndLoad()
    }

    private fun requestSmsPermissionAndLoad() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            loadAndShowSummary()
        } else {
            smsPermissionLauncher.launch(Manifest.permission.READ_SMS)
        }
    }

    private fun loadAndShowSummary() {
        viewModel.loadSummaries()
    }
}
