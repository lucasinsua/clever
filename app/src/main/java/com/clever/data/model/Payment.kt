package com.clever.data.model

data class Payment(
    val id: String,
    val orderId: String? = null,
    val amount: Long,
    val currency: String = "USD",
    val createdTime: Long = System.currentTimeMillis(),
    val tender: Tender? = null,
    val cardTransaction: CardTransaction? = null,
    val result: String? = null
)

data class Tender(
    val id: String? = null,
    val label: String = "Credit Card"
)

data class CardTransaction(
    val entryType: String? = null,
    val cardholderName: String? = null,
    val last4: String? = null,
    val cardType: String? = null,
    val authCode: String? = null,
    val cvvResult: String? = null,
    val referenceId: String? = null
)

data class PaymentsResponse(
    val elements: List<Payment> = emptyList()
)
