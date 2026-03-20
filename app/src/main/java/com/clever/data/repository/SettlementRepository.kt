package com.clever.data.repository

import android.content.Context
import com.clever.data.model.SettlementBatch
import com.google.gson.Gson

class SettlementRepository(private val context: Context) {

    private val gson = Gson()

    fun getSettlementBatch(): SettlementBatch {
        val json = context.assets.open("settlement_batch.json").bufferedReader().use { it.readText() }
        return gson.fromJson(json, SettlementBatch::class.java)
    }
}
