package com.clever

import com.clever.data.model.*
import com.clever.engine.SalesLayer
import org.junit.Assert.*
import org.junit.Test

class SalesLayerTest {

    private val salesLayer = SalesLayer()

    @Test
    fun `matched order returns MATCHED status`() {
        val orders = listOf(Order("ORD-1", 10000))
        val payments = listOf(Payment("PAY-1", "ORD-1", 10000))
        val refunds = emptyList<Refund>()

        val result = salesLayer.reconcile(orders, payments, refunds)

        assertEquals(1, result.orderResults.size)
        assertEquals(SalesStatus.MATCHED, result.orderResults[0].status)
    }

    @Test
    fun `order without payment returns UNMATCHED status`() {
        val orders = listOf(Order("ORD-1", 10000))
        val payments = emptyList<Payment>()
        val refunds = emptyList<Refund>()

        val result = salesLayer.reconcile(orders, payments, refunds)

        assertEquals(SalesStatus.UNMATCHED, result.orderResults[0].status)
    }

    @Test
    fun `amount mismatch detected`() {
        val orders = listOf(Order("ORD-1", 10000))
        val payments = listOf(Payment("PAY-1", "ORD-1", 9500))
        val refunds = emptyList<Refund>()

        val result = salesLayer.reconcile(orders, payments, refunds)

        assertEquals(SalesStatus.AMOUNT_MISMATCH, result.orderResults[0].status)
    }

    @Test
    fun `orphaned refund detected`() {
        val orders = emptyList<Order>()
        val payments = listOf(Payment("PAY-1", "ORD-1", 10000))
        val refunds = listOf(Refund("REF-1", "PAY_NONEXISTENT", 5000))

        val result = salesLayer.reconcile(orders, payments, refunds)

        assertEquals(1, result.refundResults.size)
        assertEquals(SalesStatus.ORPHANED, result.refundResults[0].status)
    }

    @Test
    fun `matched refund returns MATCHED`() {
        val orders = emptyList<Order>()
        val payments = listOf(Payment("PAY-1", "ORD-1", 10000))
        val refunds = listOf(Refund("REF-1", "PAY-1", 5000))

        val result = salesLayer.reconcile(orders, payments, refunds)

        assertEquals(SalesStatus.MATCHED, result.refundResults[0].status)
    }
}
