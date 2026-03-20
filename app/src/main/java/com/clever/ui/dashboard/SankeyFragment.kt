package com.clever.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.clever.databinding.FragmentSankeyBinding
import com.clever.ui.unreconciled.UnreconciledActivity

class SankeyFragment : Fragment() {

    private var _binding: FragmentSankeyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DashboardViewModel
        get() = (requireActivity() as DashboardActivity).viewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, saved: Bundle?): View {
        _binding = FragmentSankeyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.sankeyData.observe(viewLifecycleOwner) { data ->
            binding.sankeyDiagram.setData(data)

            // Update summary cards
            binding.tvAuthAmount.text = formatAmount(data.authorizations)
            binding.tvNetSalesAmount.text = formatAmount(data.netSales)
            binding.tvRefundsAmount.text = formatAmount(data.refunds)
            binding.tvChargebacksAmount.text = formatAmount(data.chargebacks)
            binding.tvFeesAmount.text = formatAmount(data.fees)
            binding.tvSettlementsAmount.text = formatAmount(data.settlements)
            binding.tvDepositsAmount.text = formatAmount(data.deposits)

            // Unreconciled alert
            if (data.unreconciledAmount > 0) {
                binding.cardUnreconciled.visibility = View.VISIBLE
                binding.tvUnreconciledAmount.text = formatAmount(data.unreconciledAmount)
                binding.btnViewUnreconciled.setOnClickListener {
                    startActivity(Intent(requireContext(), UnreconciledActivity::class.java))
                }
            } else {
                binding.cardUnreconciled.visibility = View.GONE
            }
        }
    }

    private fun formatAmount(cents: Long): String {
        return "$${String.format("%.2f", cents / 100.0)}"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
