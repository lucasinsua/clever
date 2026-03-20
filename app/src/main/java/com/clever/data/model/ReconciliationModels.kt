package com.clever.data.model

// ── Sales Layer ──

data class SalesResult(
    val orderResults: List<OrderResult>,
    val refundResults: List<RefundResult>
)

data class OrderResult(
    val order: Order,
    val status: SalesStatus,
    val issue: String? = null
)

data class RefundResult(
    val refund: Refund,
    val status: SalesStatus,
    val issue: String? = null
)

enum class SalesStatus { MATCHED, UNMATCHED, AMOUNT_MISMATCH, ORPHANED }

// ── Settlements Layer ──

data class SettlementResult(
    val payment: Payment,
    val status: SettlementStatus,
    val delta: Long,
    val feeBreakdown: FeeBreakdown? = null,
    val issue: String? = null
)

enum class SettlementStatus { VALIDATED, NOT_IN_BATCH, GROSS_MISMATCH, FEE_DISCREPANCY }

// ── Deposits Layer ──

data class DepositResult(
    val batch: SettlementBatch,
    val status: DepositStatus,
    val expectedNet: Long,
    val actualDeposited: Long,
    val delta: Long,
    val issue: String? = null
)

enum class DepositStatus { CONFIRMED, SHORT, MISSING, DELAYED }

// ── Unified Report ──

data class ReconciliationReport(
    val sales: SalesResult,
    val settlements: List<SettlementResult>,
    val deposits: List<DepositResult>,
    val anomalies: List<Anomaly>,
    val explanations: Map<Anomaly, String>
)

data class Anomaly(
    val layer: String,
    val status: String,
    val issue: String,
    val delta: Long,
    val relatedPaymentId: String? = null,
    val relatedOrderId: String? = null
)

// ── Sankey Flow Data ──

data class SankeyFlowData(
    val authorizations: Long,
    val sales: Long,
    val refunds: Long,
    val chargebacks: Long,
    val netSales: Long,
    val fees: Long,
    val settlements: Long,
    val deposits: Long,
    val unreconciledAmount: Long
)

// ── Unreconciled Transaction ──

data class UnreconciledTransaction(
    val id: String,
    val paymentId: String?,
    val orderId: String?,
    val amount: Long,
    val currency: String,
    val date: Long,
    val layer: String,
    val status: String,
    val issue: String,
    val type: UnreconciledType
)

enum class UnreconciledType {
    MISSING_PAYMENT,
    AMOUNT_MISMATCH,
    ORPHANED_REFUND,
    NOT_IN_SETTLEMENT,
    FEE_DISCREPANCY,
    GROSS_MISMATCH,
    MISSING_DEPOSIT,
    SHORT_DEPOSIT,
    DELAYED_DEPOSIT
}

enum class UnreconciledAction {
    INVESTIGATE,
    CONTACT_FISERV,
    CONTACT_BANK,
    FLAG_FOR_REVIEW,
    MARK_RESOLVED,
    CREATE_DISPUTE,
    ACCEPT
}
