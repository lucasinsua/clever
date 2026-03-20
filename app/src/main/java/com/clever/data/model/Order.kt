package com.clever.data.model

data class Order(
    val id: String,
    val total: Long,
    val currency: String = "USD",
    val createdTime: Long = System.currentTimeMillis(),
    val title: String? = null,
    val state: String? = null,
    val payments: List<Payment>? = null
)

data class OrdersResponse(
    val elements: List<Order> = emptyList()
)
