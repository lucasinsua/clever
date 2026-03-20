package com.clever.engine

import com.clever.config.CloverRegion
import com.clever.data.model.*

class ReconciliationOrchestrator(
    private val salesLayer: SalesLayer = SalesLayer(),
    private val settlementsLayer: SettlementsLayer = SettlementsLayer(),
    private val depositsLayer: DepositsLayer = DepositsLayer(),
    private val aiExplainer: AiExplainerEngine? = null
) {

    suspend fun run(
        orders: List<Order>,
        payments: List<Payment>,
        refunds: List<Refund>,
        settlementBatch: SettlementBatch,
        bankDeposits: List<BankDeposit>,
        region: CloverRegion = CloverRegion.US
    ): ReconciliationReport {

        val sales = salesLayer.reconcile(orders, payments, refunds)
        val settlements = settlementsLayer.reconcile(payments, settlementBatch)
        val deposits = depositsLayer.reconcile(listOf(settlementBatch), bankDeposits)

        val anomalies = collectAnomalies(sales, settlements, deposits)

        val explanations = if (aiExplainer != null) {
            anomalies.associateWith { anomaly ->
                aiExplainer.explain(anomaly, region)
            }
        } else {
            emptyMap()
        }

        return ReconciliationReport(sales, settlements, deposits, anomalies, explanations)
    }

    fun buildSankeyData(
        payments: List<Payment>,
        refunds: List<Refund>,
        chargebacks: List<ChargebackCase>,
        settlementBatch: SettlementBatch,
        bankDeposits: List<BankDeposit>,
        report: ReconciliationReport
    ): SankeyFlowData {
        val totalAuthorizations = payments.sumOf { it.amount }
        val totalSales = payments.sumOf { it.amount }
        val totalRefunds = refunds.sumOf { it.amount }
        val totalChargebacks = chargebacks.sumOf { it.amount }
        val netSales = totalSales - totalRefunds - totalChargebacks
        val totalFees = settlementBatch.transactions.sumOf { it.fees.total }
        val totalSettlements = settlementBatch.transactions.sumOf { it.netAmount }
        val totalDeposits = bankDeposits.sumOf { it.amount }
        val unreconciledAmount = report.anomalies.sumOf { kotlin.math.abs(it.delta) }

        return SankeyFlowData(
            authorizations = totalAuthorizations,
            sales = totalSales,
            refunds = totalRefunds,
            chargebacks = totalChargebacks,
            netSales = netSales,
            fees = totalFees,
            settlements = totalSettlements,
            deposits = totalDeposits,
            unreconciledAmount = unreconciledAmount
        )
    }

    fun getUnreconciledTransactions(report: ReconciliationReport): List<UnreconciledTransaction> {
        val unreconciled = mutableListOf<UnreconciledTransaction>()

        report.sales.orderResults
            .filter { it.status != SalesStatus.MATCHED }
            .forEach { result ->
                unreconciled.add(UnreconciledTransaction(
                    id = "UNREC-S-${result.order.id}",
                    paymentId = null,
                    orderId = result.order.id,
                    amount = result.order.total,
                    currency = result.order.currency,
                    date = result.order.createdTime,
                    layer = "SALES",
                    status = result.status.name,
                    issue = result.issue ?: "Unknown issue",
                    type = when (result.status) {
                        SalesStatus.UNMATCHED -> UnreconciledType.MISSING_PAYMENT
                        SalesStatus.AMOUNT_MISMATCH -> UnreconciledType.AMOUNT_MISMATCH
                        else -> UnreconciledType.MISSING_PAYMENT
                    }
                ))
            }

        report.sales.refundResults
            .filter { it.status != SalesStatus.MATCHED }
            .forEach { result ->
                unreconciled.add(UnreconciledTransaction(
                    id = "UNREC-R-${result.refund.id}",
                    paymentId = result.refund.paymentId,
                    orderId = null,
                    amount = result.refund.amount,
                    currency = result.refund.currency,
                    date = result.refund.createdTime,
                    layer = "SALES",
                    status = result.status.name,
                    issue = result.issue ?: "Orphaned refund",
                    type = UnreconciledType.ORPHANED_REFUND
                ))
            }

        report.settlements
            .filter { it.status != SettlementStatus.VALIDATED }
            .forEach { result ->
                unreconciled.add(UnreconciledTransaction(
                    id = "UNREC-ST-${result.payment.id}",
                    paymentId = result.payment.id,
                    orderId = result.payment.orderId,
                    amount = result.payment.amount,
                    currency = result.payment.currency,
                    date = result.payment.createdTime,
                    layer = "SETTLEMENTS",
                    status = result.status.name,
                    issue = result.issue ?: "Settlement issue",
                    type = when (result.status) {
                        SettlementStatus.NOT_IN_BATCH -> UnreconciledType.NOT_IN_SETTLEMENT
                        SettlementStatus.FEE_DISCREPANCY -> UnreconciledType.FEE_DISCREPANCY
                        SettlementStatus.GROSS_MISMATCH -> UnreconciledType.GROSS_MISMATCH
                        else -> UnreconciledType.NOT_IN_SETTLEMENT
                    }
                ))
            }

        report.deposits
            .filter { it.status != DepositStatus.CONFIRMED }
            .forEach { result ->
                unreconciled.add(UnreconciledTransaction(
                    id = "UNREC-D-${result.batch.id}",
                    paymentId = null,
                    orderId = null,
                    amount = result.delta,
                    currency = "USD",
                    date = System.currentTimeMillis(),
                    layer = "DEPOSITS",
                    status = result.status.name,
                    issue = result.issue ?: "Deposit issue",
                    type = when (result.status) {
                        DepositStatus.MISSING -> UnreconciledType.MISSING_DEPOSIT
                        DepositStatus.SHORT -> UnreconciledType.SHORT_DEPOSIT
                        DepositStatus.DELAYED -> UnreconciledType.DELAYED_DEPOSIT
                        else -> UnreconciledType.MISSING_DEPOSIT
                    }
                ))
            }

        return unreconciled
    }

    private fun collectAnomalies(
        sales: SalesResult,
        settlements: List<SettlementResult>,
        deposits: List<DepositResult>
    ): List<Anomaly> {
        val anomalies = mutableListOf<Anomaly>()

        sales.orderResults
            .filter { it.status != SalesStatus.MATCHED }
            .forEach {
                anomalies.add(Anomaly(
                    layer = "SALES",
                    status = it.status.name,
                    issue = it.issue ?: "",
                    delta = it.order.total,
                    relatedOrderId = it.order.id
                ))
            }

        sales.refundResults
            .filter { it.status != SalesStatus.MATCHED }
            .forEach {
                anomalies.add(Anomaly(
                    layer = "SALES",
                    status = it.status.name,
                    issue = it.issue ?: "",
                    delta = it.refund.amount,
                    relatedPaymentId = it.refund.paymentId
                ))
            }

        settlements
            .filter { it.status != SettlementStatus.VALIDATED }
            .forEach {
                anomalies.add(Anomaly(
                    layer = "SETTLEMENTS",
                    status = it.status.name,
                    issue = it.issue ?: "",
                    delta = it.delta,
                    relatedPaymentId = it.payment.id
                ))
            }

        deposits
            .filter { it.status != DepositStatus.CONFIRMED }
            .forEach {
                anomalies.add(Anomaly(
                    layer = "DEPOSITS",
                    status = it.status.name,
                    issue = it.issue ?: "",
                    delta = it.delta
                ))
            }

        return anomalies
    }
}
