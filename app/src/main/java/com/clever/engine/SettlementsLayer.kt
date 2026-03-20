package com.clever.engine

import com.clever.data.model.*

class SettlementsLayer {

    fun reconcile(
        payments: List<Payment>,
        batch: SettlementBatch
    ): List<SettlementResult> {

        val batchMap = batch.transactions.associateBy { it.cloverPaymentId }

        return payments.map { payment ->
            val settled = batchMap[payment.id]

            when {
                settled == null ->
                    SettlementResult(payment, SettlementStatus.NOT_IN_BATCH,
                        delta = payment.amount,
                        issue = "Payment not found in Fiserv settlement batch")

                settled.grossAmount != payment.amount ->
                    SettlementResult(payment, SettlementStatus.GROSS_MISMATCH,
                        delta = payment.amount - settled.grossAmount,
                        feeBreakdown = settled.fees,
                        issue = "Gross amount in batch \u2260 Clover payment amount")

                !feesAreValid(payment, settled.fees) ->
                    SettlementResult(payment, SettlementStatus.FEE_DISCREPANCY,
                        delta = 0,
                        feeBreakdown = settled.fees,
                        issue = "Fee deductions exceed expected rate for this merchant tier")

                else ->
                    SettlementResult(payment, SettlementStatus.VALIDATED,
                        delta = 0,
                        feeBreakdown = settled.fees)
            }
        }
    }

    private fun feesAreValid(payment: Payment, fees: FeeBreakdown): Boolean {
        val totalFees = fees.total
        val feeRatio = totalFees.toDouble() / payment.amount.toDouble()
        return feeRatio < 0.05
    }
}
