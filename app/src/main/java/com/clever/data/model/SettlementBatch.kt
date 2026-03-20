package com.clever.data.model

data class SettlementBatch(
    val id: String,
    val settlementDate: String,
    val transactions: List<SettledTransaction> = emptyList()
)

data class SettledTransaction(
    val cloverPaymentId: String,
    val grossAmount: Long,
    val fees: FeeBreakdown,
    val netAmount: Long
)

data class FeeBreakdown(
    val networkAssessmentFee: Long,
    val interchangeFee: Long,
    val processingFee: Long
) {
    val total: Long get() = networkAssessmentFee + interchangeFee + processingFee
}
