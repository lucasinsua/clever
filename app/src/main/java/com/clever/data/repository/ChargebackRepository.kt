package com.clever.data.repository

import android.content.Context
import com.clever.data.model.ChargebackCase
import com.clever.data.model.DisputeStatus
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class ChargebackRepository(private val context: Context) {

    private val gson = Gson()

    fun getChargebackCases(): List<ChargebackCase> {
        return try {
            val json = context.assets.open("chargebacks.json").bufferedReader().use { it.readText() }
            gson.fromJson(json, object : TypeToken<List<ChargebackCase>>() {}.type)
        } catch (e: Exception) {
            getDemoChargebacks()
        }
    }

    fun getOpenCases(): List<ChargebackCase> {
        return getChargebackCases().filter { it.status == DisputeStatus.OPEN }
    }

    private fun getDemoChargebacks(): List<ChargebackCase> = listOf(
        ChargebackCase(
            id = "CB-2291",
            cloverPaymentId = "PAY-DEMO-002",
            reasonCode = "10.4",
            reasonDescription = "Other Fraud - Card Present",
            amount = 8900,
            currency = "USD",
            filedDate = System.currentTimeMillis() - 33 * 86400000L,
            responseDeadline = System.currentTimeMillis() + 12 * 86400000L,
            daysRemaining = 12,
            status = DisputeStatus.OPEN,
            merchantId = "MERCH-DEMO-001",
            cardLast4 = "4821",
            cardNetwork = "Visa",
            transactionDate = System.currentTimeMillis() - 45 * 86400000L,
            location = "Store #1 - Main Street"
        ),
        ChargebackCase(
            id = "CB-2305",
            cloverPaymentId = "PAY-DEMO-003",
            reasonCode = "13.1",
            reasonDescription = "Merchandise/Services Not Received",
            amount = 22500,
            currency = "USD",
            filedDate = System.currentTimeMillis() - 14 * 86400000L,
            responseDeadline = System.currentTimeMillis() + 31 * 86400000L,
            daysRemaining = 31,
            status = DisputeStatus.OPEN,
            merchantId = "MERCH-DEMO-001",
            cardLast4 = "9033",
            cardNetwork = "Mastercard",
            transactionDate = System.currentTimeMillis() - 30 * 86400000L,
            location = "Store #2 - Oak Avenue"
        )
    )
}
