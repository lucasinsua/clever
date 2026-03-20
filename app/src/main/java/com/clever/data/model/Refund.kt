package com.clever.data.model

data class Refund(
    val id: String,
    val paymentId: String?,
    val amount: Long,
    val currency: String = "USD",
    val createdTime: Long = System.currentTimeMillis()
)

data class RefundsResponse(
    val elements: List<Refund> = emptyList()
)
