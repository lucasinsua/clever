package com.clever.ui.unreconciled

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.clever.data.model.UnreconciledAction
import com.clever.data.model.UnreconciledTransaction
import com.clever.databinding.FragmentUnreconciledBinding
import com.google.android.material.snackbar.Snackbar

/**
 * Standalone activity for the Unreconciled Transactions screen.
 * Can be launched from the Sankey diagram's "View Details" button.
 */
class UnreconciledActivity : AppCompatActivity() {

    private lateinit var binding: FragmentUnreconciledBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = FragmentUnreconciledBinding.inflate(LayoutInflater.from(this))
        setContentView(binding.root)

        binding.rvUnreconciled.layoutManager = LinearLayoutManager(this)

        // In production this would load from ViewModel; for now show empty state
        binding.emptyState.visibility = View.VISIBLE
        binding.rvUnreconciled.visibility = View.GONE
        binding.tvResultCount.text = "0 unreconciled transactions"
    }
}
