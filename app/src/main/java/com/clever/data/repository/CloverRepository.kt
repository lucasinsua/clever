package com.clever.data.repository

import com.clever.api.CloverApiClient
import com.clever.config.CloverConfig
import com.clever.data.model.Order
import com.clever.data.model.Payment
import com.clever.data.model.Refund

class CloverRepository {

    private val api = CloverApiClient.service
    private val merchantId = CloverConfig.MERCHANT_ID
    private val token = "Bearer ${CloverConfig.API_TOKEN}"

    suspend fun getOrders(): List<Order> {
        return api.getOrders(merchantId, token).elements
    }

    suspend fun getPayments(): List<Payment> {
        return api.getPayments(merchantId, token).elements
    }

    suspend fun getRefunds(): List<Refund> {
        return api.getRefunds(merchantId, token).elements
    }
}
