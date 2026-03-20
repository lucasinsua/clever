package com.clever.engine

import com.clever.data.model.*

class SalesLayer {

    fun reconcile(
        orders: List<Order>,
        payments: List<Payment>,
        refunds: List<Refund>
    ): SalesResult {

        val paymentsByOrderId = payments.groupBy { it.orderId }
        val paymentIds = payments.map { it.id }.toSet()

        val orderResults = orders.map { order ->
            val orderPayments = paymentsByOrderId[order.id] ?: emptyList()
            when {
                orderPayments.isEmpty() ->
                    OrderResult(order, SalesStatus.UNMATCHED,
                        "Order has no associated payment")

                orderPayments.sumOf { it.amount } != order.total ->
                    OrderResult(order, SalesStatus.AMOUNT_MISMATCH,
                        "Payment total ${orderPayments.sumOf { it.amount }} " +
                            "\u2260 order total ${order.total}")

                else ->
                    OrderResult(order, SalesStatus.MATCHED)
            }
        }

        val refundResults = refunds.map { refund ->
            if (refund.paymentId !in paymentIds)
                RefundResult(refund, SalesStatus.ORPHANED,
                    "Refund linked to non-existent payment \u2014 possible data integrity issue")
            else
                RefundResult(refund, SalesStatus.MATCHED)
        }

        return SalesResult(orderResults, refundResults)
    }
}
