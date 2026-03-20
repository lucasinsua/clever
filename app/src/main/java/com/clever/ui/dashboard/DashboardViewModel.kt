package com.clever.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.clever.data.model.*
import com.clever.data.repository.BankRepository
import com.clever.data.repository.ChargebackRepository
import com.clever.data.repository.CloverRepository
import com.clever.data.repository.SettlementRepository
import com.clever.engine.ReconciliationOrchestrator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val cloverRepo = CloverRepository()
    private val settlementRepo = SettlementRepository(application)
    private val bankRepo = BankRepository(application)
    private val chargebackRepo = ChargebackRepository(application)
    private val orchestrator = ReconciliationOrchestrator()

    private val _report = MutableLiveData<ReconciliationReport>()
    val report: LiveData<ReconciliationReport> = _report

    private val _sankeyData = MutableLiveData<SankeyFlowData>()
    val sankeyData: LiveData<SankeyFlowData> = _sankeyData

    private val _unreconciledTransactions = MutableLiveData<List<UnreconciledTransaction>>()
    val unreconciledTransactions: LiveData<List<UnreconciledTransaction>> = _unreconciledTransactions

    private val _chargebacks = MutableLiveData<List<ChargebackCase>>()
    val chargebacks: LiveData<List<ChargebackCase>> = _chargebacks

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun loadData() {
        _loading.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Load data from all sources
                val orders = tryOrDemo { cloverRepo.getOrders() }
                val payments = tryOrDemo { cloverRepo.getPayments() }
                val refunds = tryOrDemo { cloverRepo.getRefunds() }
                val batch = settlementRepo.getSettlementBatch()
                val deposits = bankRepo.getBankDeposits()
                val cbs = chargebackRepo.getOpenCases()

                // Run reconciliation
                val reconcReport = orchestrator.run(
                    orders, payments, refunds, batch, deposits
                )

                // Build Sankey data
                val sankey = orchestrator.buildSankeyData(
                    payments, refunds, cbs, batch, deposits, reconcReport
                )

                // Get unreconciled
                val unreconciled = orchestrator.getUnreconciledTransactions(reconcReport)

                _report.postValue(reconcReport)
                _sankeyData.postValue(sankey)
                _unreconciledTransactions.postValue(unreconciled)
                _chargebacks.postValue(cbs)
                _loading.postValue(false)
                _error.postValue(null)
            } catch (e: Exception) {
                // Fallback to demo data
                loadDemoData()
            }
        }
    }

    private fun loadDemoData() {
        try {
            val app = getApplication<Application>()
            val batch = SettlementRepository(app).getSettlementBatch()
            val deposits = BankRepository(app).getBankDeposits()
            val cbs = ChargebackRepository(app).getOpenCases()

            val demoOrders = listOf(
                Order("ORD-001", 15400, "USD", System.currentTimeMillis() - 86400000L),
                Order("ORD-002", 8900, "USD", System.currentTimeMillis() - 86400000L),
                Order("ORD-003", 22500, "USD", System.currentTimeMillis() - 172800000L)
            )

            val demoPayments = listOf(
                Payment("PAY-DEMO-001", "ORD-001", 15400, "USD",
                    System.currentTimeMillis() - 86400000L,
                    Tender(label = "Visa ***4821"),
                    CardTransaction("CHIP", "John Doe", "4821", "Visa", "AUTH001", "M")),
                Payment("PAY-DEMO-002", "ORD-002", 8900, "USD",
                    System.currentTimeMillis() - 86400000L,
                    Tender(label = "Visa ***9033"),
                    CardTransaction("SWIPE", "Jane Smith", "9033", "Visa", "AUTH002", null)),
                Payment("PAY-DEMO-003", "ORD-003", 22500, "USD",
                    System.currentTimeMillis() - 172800000L,
                    Tender(label = "Mastercard ***1155"),
                    CardTransaction("CHIP", "Bob Wilson", "1155", "Mastercard", "AUTH003", "M"))
            )

            val demoRefunds = listOf(
                Refund("REF-001", "PAY_DOES_NOT_EXIST", 5000, "USD")
            )

            val reconcReport = orchestrator.run(
                demoOrders, demoPayments, demoRefunds, batch, deposits
            )

            val sankey = orchestrator.buildSankeyData(
                demoPayments, demoRefunds, cbs, batch, deposits, reconcReport
            )

            val unreconciled = orchestrator.getUnreconciledTransactions(reconcReport)

            _report.postValue(reconcReport)
            _sankeyData.postValue(sankey)
            _unreconciledTransactions.postValue(unreconciled)
            _chargebacks.postValue(cbs)
            _loading.postValue(false)
        } catch (e: Exception) {
            _error.postValue("Failed to load data: ${e.message}")
            _loading.postValue(false)
        }
    }

    private suspend fun <T> tryOrDemo(block: suspend () -> T): T {
        return try {
            block()
        } catch (e: Exception) {
            throw e
        }
    }
}
