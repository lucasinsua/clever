package com.clever.engine

import com.clever.data.model.*
import java.time.LocalDate

class DepositsLayer {

    fun reconcile(
        batches: List<SettlementBatch>,
        deposits: List<BankDeposit>
    ): List<DepositResult> {

        val depositsByBatchId = deposits.groupBy { it.settlementBatchId }

        return batches.map { batch ->
            val batchDeposits = depositsByBatchId[batch.id] ?: emptyList()
            val expectedNet = batch.transactions.sumOf { it.netAmount }
            val actualDeposited = batchDeposits.sumOf { it.amount }

            when {
                batchDeposits.isEmpty() ->
                    DepositResult(batch, DepositStatus.MISSING,
                        expectedNet, actualDeposited = 0,
                        delta = expectedNet,
                        issue = "No bank deposit found for settlement batch ${batch.id}")

                actualDeposited < expectedNet ->
                    DepositResult(batch, DepositStatus.SHORT,
                        expectedNet, actualDeposited,
                        delta = expectedNet - actualDeposited,
                        issue = "Bank deposit is less than expected net settlement")

                isDelayed(batch, batchDeposits) ->
                    DepositResult(batch, DepositStatus.DELAYED,
                        expectedNet, actualDeposited,
                        delta = 0,
                        issue = "Deposit arrived later than expected T+2 funding window")

                else ->
                    DepositResult(batch, DepositStatus.CONFIRMED,
                        expectedNet, actualDeposited,
                        delta = 0)
            }
        }
    }

    private fun isDelayed(batch: SettlementBatch, deposits: List<BankDeposit>): Boolean {
        return try {
            val latestDeposit = deposits.maxOf { LocalDate.parse(it.depositDate) }
            val expectedBy = LocalDate.parse(batch.settlementDate).plusDays(2)
            latestDeposit.isAfter(expectedBy)
        } catch (e: Exception) {
            false
        }
    }
}
