package com.clever

import com.clever.data.model.*
import com.clever.engine.DepositsLayer
import org.junit.Assert.*
import org.junit.Test

class DepositsLayerTest {

    private val depositsLayer = DepositsLayer()

    @Test
    fun `confirmed deposit returns CONFIRMED`() {
        val batch = SettlementBatch("BATCH-1", "2026-03-20", listOf(
            SettledTransaction("PAY-1", 15400, FeeBreakdown(46, 262, 0), 15092)
        ))
        val deposits = listOf(
            BankDeposit("DEP-1", "BATCH-1", 15092, "2026-03-22", "****4821")
        )

        val results = depositsLayer.reconcile(listOf(batch), deposits)

        assertEquals(1, results.size)
        assertEquals(DepositStatus.CONFIRMED, results[0].status)
        assertEquals(0L, results[0].delta)
    }

    @Test
    fun `missing deposit flagged`() {
        val batch = SettlementBatch("BATCH-1", "2026-03-20", listOf(
            SettledTransaction("PAY-1", 15400, FeeBreakdown(46, 262, 0), 15092)
        ))
        val deposits = emptyList<BankDeposit>()

        val results = depositsLayer.reconcile(listOf(batch), deposits)

        assertEquals(DepositStatus.MISSING, results[0].status)
        assertEquals(15092L, results[0].delta)
    }

    @Test
    fun `short deposit flagged`() {
        val batch = SettlementBatch("BATCH-1", "2026-03-20", listOf(
            SettledTransaction("PAY-1", 15400, FeeBreakdown(46, 262, 0), 15092)
        ))
        val deposits = listOf(
            BankDeposit("DEP-1", "BATCH-1", 10000, "2026-03-22", "****4821")
        )

        val results = depositsLayer.reconcile(listOf(batch), deposits)

        assertEquals(DepositStatus.SHORT, results[0].status)
        assertEquals(5092L, results[0].delta)
    }
}
