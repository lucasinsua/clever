package com.clever

import com.clever.data.model.*
import com.clever.engine.SettlementsLayer
import org.junit.Assert.*
import org.junit.Test

class SettlementsLayerTest {

    private val settlementsLayer = SettlementsLayer()

    @Test
    fun `validated payment returns VALIDATED`() {
        val payments = listOf(Payment("PAY-1", "ORD-1", 15400))
        val batch = SettlementBatch("BATCH-1", "2026-03-20", listOf(
            SettledTransaction("PAY-1", 15400,
                FeeBreakdown(46, 262, 0), 15092)
        ))

        val results = settlementsLayer.reconcile(payments, batch)

        assertEquals(1, results.size)
        assertEquals(SettlementStatus.VALIDATED, results[0].status)
    }

    @Test
    fun `missing payment flagged as NOT_IN_BATCH`() {
        val payments = listOf(Payment("PAY-MISSING", "ORD-1", 22500))
        val batch = SettlementBatch("BATCH-1", "2026-03-20", emptyList())

        val results = settlementsLayer.reconcile(payments, batch)

        assertEquals(SettlementStatus.NOT_IN_BATCH, results[0].status)
        assertEquals(22500L, results[0].delta)
    }

    @Test
    fun `fee discrepancy detected when fees exceed 5 percent`() {
        val payments = listOf(Payment("PAY-1", "ORD-1", 8900))
        val batch = SettlementBatch("BATCH-1", "2026-03-20", listOf(
            SettledTransaction("PAY-1", 8900,
                FeeBreakdown(27, 712, 0), 8161)
        ))

        val results = settlementsLayer.reconcile(payments, batch)

        assertEquals(SettlementStatus.FEE_DISCREPANCY, results[0].status)
    }

    @Test
    fun `gross mismatch detected`() {
        val payments = listOf(Payment("PAY-1", "ORD-1", 15400))
        val batch = SettlementBatch("BATCH-1", "2026-03-20", listOf(
            SettledTransaction("PAY-1", 14000,
                FeeBreakdown(42, 238, 0), 13720)
        ))

        val results = settlementsLayer.reconcile(payments, batch)

        assertEquals(SettlementStatus.GROSS_MISMATCH, results[0].status)
    }
}
