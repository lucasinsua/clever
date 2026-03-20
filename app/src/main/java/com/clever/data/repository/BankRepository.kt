package com.clever.data.repository

import android.content.Context
import com.clever.data.model.BankDeposit
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class BankRepository(private val context: Context) {

    private val gson = Gson()

    fun getBankDeposits(): List<BankDeposit> {
        val json = context.assets.open("bank_deposits.json").bufferedReader().use { it.readText() }
        return gson.fromJson(json, object : TypeToken<List<BankDeposit>>() {}.type)
    }
}
