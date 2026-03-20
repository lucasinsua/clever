package com.clever.data.model

data class BankDeposit(
    val id: String,
    val settlementBatchId: String,
    val amount: Long,
    val depositDate: String,
    val bankAccount: String,
    val status: String = "CONFIRMED"
)
