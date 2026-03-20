package com.clever.ui.dashboard

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.clever.R
import com.clever.data.model.UnreconciledTransaction
import com.clever.databinding.FragmentUnreconciledBinding
import com.clever.ui.unreconciled.UnreconciledAdapter

class UnreconciledFragment : Fragment() {

    private var _binding: FragmentUnreconciledBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DashboardViewModel
        get() = (requireActivity() as DashboardActivity).viewModel

    private var allItems: List<UnreconciledTransaction> = emptyList()
    private var currentFilter: String = "ALL"
    private var searchQuery: String = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, saved: Bundle?): View {
        _binding = FragmentUnreconciledBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvUnreconciled.layoutManager = LinearLayoutManager(requireContext())

        // Search
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString()?.trim() ?: ""
                applyFilters()
            }
        })

        // Filter chips
        binding.chipAll.setOnClickListener { currentFilter = "ALL"; applyFilters() }
        binding.chipSales.setOnClickListener { currentFilter = "SALES"; applyFilters() }
        binding.chipSettlements.setOnClickListener { currentFilter = "SETTLEMENTS"; applyFilters() }
        binding.chipDeposits.setOnClickListener { currentFilter = "DEPOSITS"; applyFilters() }

        viewModel.unreconciledTransactions.observe(viewLifecycleOwner) { items ->
            allItems = items
            applyFilters()
        }
    }

    private fun applyFilters() {
        var filtered = allItems

        // Layer filter
        if (currentFilter != "ALL") {
            filtered = filtered.filter { it.layer == currentFilter }
        }

        // Intelligent search: search across multiple fields
        if (searchQuery.isNotEmpty()) {
            val query = searchQuery.lowercase()
            filtered = filtered.filter { tx ->
                tx.id.lowercase().contains(query) ||
                    (tx.paymentId?.lowercase()?.contains(query) == true) ||
                    (tx.orderId?.lowercase()?.contains(query) == true) ||
                    tx.layer.lowercase().contains(query) ||
                    tx.status.lowercase().contains(query) ||
                    tx.issue.lowercase().contains(query) ||
                    tx.type.name.lowercase().contains(query) ||
                    formatAmount(tx.amount).contains(query) ||
                    tx.currency.lowercase().contains(query)
            }
        }

        binding.tvResultCount.text = "${filtered.size} unreconciled transaction${if (filtered.size != 1) "s" else ""}"

        if (filtered.isEmpty()) {
            binding.rvUnreconciled.visibility = View.GONE
            binding.emptyState.visibility = View.VISIBLE
        } else {
            binding.rvUnreconciled.visibility = View.VISIBLE
            binding.emptyState.visibility = View.GONE
            binding.rvUnreconciled.adapter = UnreconciledAdapter(filtered) { tx, action ->
                handleAction(tx, action)
            }
        }
    }

    private fun handleAction(tx: UnreconciledTransaction, action: com.clever.data.model.UnreconciledAction) {
        val message = when (action) {
            com.clever.data.model.UnreconciledAction.INVESTIGATE -> "Opening investigation for ${tx.id}"
            com.clever.data.model.UnreconciledAction.CONTACT_FISERV -> "Creating Fiserv support ticket"
            com.clever.data.model.UnreconciledAction.CONTACT_BANK -> "Creating bank inquiry"
            com.clever.data.model.UnreconciledAction.FLAG_FOR_REVIEW -> "Flagged for manual review"
            com.clever.data.model.UnreconciledAction.MARK_RESOLVED -> "Marked as resolved"
            com.clever.data.model.UnreconciledAction.CREATE_DISPUTE -> "Creating new dispute"
            com.clever.data.model.UnreconciledAction.ACCEPT -> "Accepted and archived"
        }
        com.google.android.material.snackbar.Snackbar.make(binding.root, message,
            com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show()
    }

    private fun formatAmount(cents: Long): String {
        return "$${String.format("%.2f", cents / 100.0)}"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
