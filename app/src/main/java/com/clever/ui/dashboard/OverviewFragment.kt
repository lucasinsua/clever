package com.clever.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.clever.R
import com.clever.data.model.*
import com.clever.databinding.FragmentOverviewBinding
import com.clever.ui.dispute.DisputeActivity

class OverviewFragment : Fragment() {

    private var _binding: FragmentOverviewBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DashboardViewModel
        get() = (requireActivity() as DashboardActivity).viewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, saved: Bundle?): View {
        _binding = FragmentOverviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvChargebacks.layoutManager = LinearLayoutManager(requireContext())

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadData()
        }

        viewModel.report.observe(viewLifecycleOwner) { report ->
            binding.swipeRefresh.isRefreshing = false
            displayReport(report)
        }

        viewModel.chargebacks.observe(viewLifecycleOwner) { cases ->
            displayChargebacks(cases)
        }

        viewModel.loading.observe(viewLifecycleOwner) { loading ->
            binding.swipeRefresh.isRefreshing = loading
        }
    }

    private fun displayReport(report: ReconciliationReport) {
        // Sales
        val matchedOrders = report.sales.orderResults.count { it.status == SalesStatus.MATCHED }
        val totalOrders = report.sales.orderResults.size
        binding.tvSalesMatched.text = "\u2705 $matchedOrders matched"

        val salesIssues = report.sales.orderResults.count { it.status != SalesStatus.MATCHED } +
            report.sales.refundResults.count { it.status != SalesStatus.MATCHED }
        if (salesIssues > 0) {
            binding.tvSalesIssues.visibility = View.VISIBLE
            val orphaned = report.sales.refundResults.count { it.status == SalesStatus.ORPHANED }
            val mismatched = report.sales.orderResults.count { it.status != SalesStatus.MATCHED }
            val parts = mutableListOf<String>()
            if (orphaned > 0) parts.add("\u274c $orphaned orphaned refund${if (orphaned > 1) "s" else ""}")
            if (mismatched > 0) parts.add("\u274c $mismatched unmatched")
            binding.tvSalesIssues.text = parts.joinToString("\n")
        } else {
            binding.tvSalesIssues.visibility = View.GONE
        }

        // Settlements
        val validated = report.settlements.count { it.status == SettlementStatus.VALIDATED }
        binding.tvSettlementsValidated.text = "\u2705 $validated validated"

        val feeDisc = report.settlements.count { it.status == SettlementStatus.FEE_DISCREPANCY }
        if (feeDisc > 0) {
            binding.tvSettlementsWarning.visibility = View.VISIBLE
            binding.tvSettlementsWarning.text = "\u26a0\ufe0f $feeDisc fee discrepanc${if (feeDisc > 1) "ies" else "y"}"
        } else {
            binding.tvSettlementsWarning.visibility = View.GONE
        }

        val missing = report.settlements.count { it.status == SettlementStatus.NOT_IN_BATCH }
        if (missing > 0) {
            binding.tvSettlementsError.visibility = View.VISIBLE
            binding.tvSettlementsError.text = "\u274c $missing missing from batch"
        } else {
            binding.tvSettlementsError.visibility = View.GONE
        }

        // Deposits
        val confirmed = report.deposits.count { it.status == DepositStatus.CONFIRMED }
        binding.tvDepositsConfirmed.text = "\u2705 $confirmed batch${if (confirmed != 1) "es" else ""} confirmed"

        val depositIssues = report.deposits.count { it.status != DepositStatus.CONFIRMED }
        if (depositIssues > 0) {
            binding.tvDepositsError.visibility = View.VISIBLE
            val missingDep = report.deposits.count { it.status == DepositStatus.MISSING }
            binding.tvDepositsError.text = "\u274c $missingDep batch${if (missingDep != 1) "es" else ""} missing from bank"
        } else {
            binding.tvDepositsError.visibility = View.GONE
        }
    }

    private fun displayChargebacks(cases: List<ChargebackCase>) {
        binding.rvChargebacks.adapter = ChargebackAdapter(cases) { cb ->
            val intent = Intent(requireContext(), DisputeActivity::class.java).apply {
                putExtra("chargeback_id", cb.id)
            }
            startActivity(intent)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
