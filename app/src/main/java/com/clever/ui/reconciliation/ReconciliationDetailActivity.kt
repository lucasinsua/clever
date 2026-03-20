package com.clever.ui.reconciliation

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.clever.R
import com.clever.data.model.*
import com.clever.databinding.ActivityReconciliationDetailBinding

class ReconciliationDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReconciliationDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReconciliationDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val orderId = intent.getStringExtra("order_id") ?: return
        supportActionBar?.title = "#$orderId"

        // In production, load actual data from ViewModel
        displayDemoData(orderId)
    }

    private fun displayDemoData(orderId: String) {
        // Sales layer
        binding.tvSalesStatus.text = "\u2705 MATCHED"
        binding.tvSalesStatus.setTextColor(getColor(R.color.status_success))
        binding.tvSalesDetail.text = "Order \$89.00 = Payment \$89.00"

        // Settlements layer
        binding.tvSettlementStatus.text = "\u26a0\ufe0f FEE GAP"
        binding.tvSettlementStatus.setTextColor(getColor(R.color.status_warning))
        binding.tvSettlementDetail.text = buildString {
            appendLine("Gross:      \$89.00")
            appendLine("Net:         \$81.61")
            appendLine("Expected:    \$87.49")
            appendLine("Delta:        -\$5.88")
        }

        // AI Explanation
        binding.cardAiExplanation.visibility = View.VISIBLE
        binding.tvAiExplanation.text = "\uD83D\uDCA1 The interchange fee charged (8.0%) is higher than your merchant agreement rate (~1.7%). Contact Fiserv to request a fee adjustment."

        // Deposits layer
        binding.tvDepositStatus.text = "\u2705 CONFIRMED"
        binding.tvDepositStatus.setTextColor(getColor(R.color.status_success))
        binding.tvDepositDetail.text = "Batch settled to bank on time."
    }
}
