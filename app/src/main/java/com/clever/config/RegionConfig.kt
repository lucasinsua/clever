package com.clever.config

object RegionConfig {

    fun getCurrencies(region: CloverRegion): List<String> = when (region) {
        CloverRegion.ARGENTINA              -> listOf("ARS", "USD")
        CloverRegion.UK                     -> listOf("GBP")
        CloverRegion.GERMANY,
        CloverRegion.AUSTRIA,
        CloverRegion.IRELAND                -> listOf("EUR")
        CloverRegion.BRAZIL                 -> listOf("BRL")
        CloverRegion.MEXICO                 -> listOf("MXN")
        else                                -> listOf("USD")
    }

    fun getDisputeWindowDays(region: CloverRegion): Int = when (region) {
        CloverRegion.UK,
        CloverRegion.GERMANY,
        CloverRegion.AUSTRIA,
        CloverRegion.IRELAND -> 120
        else                 -> 45
    }

    fun getMerchantLanguage(region: CloverRegion): String = when (region) {
        CloverRegion.ARGENTINA,
        CloverRegion.MEXICO      -> "Spanish"
        CloverRegion.BRAZIL      -> "Portuguese"
        CloverRegion.GERMANY,
        CloverRegion.AUSTRIA     -> "German"
        else                     -> "English"
    }

    fun getCurrencySymbol(currency: String): String = when (currency) {
        "USD" -> "$"
        "GBP" -> "\u00a3"
        "EUR" -> "\u20ac"
        "BRL" -> "R$"
        "MXN" -> "MX$"
        "ARS" -> "AR$"
        else  -> "$"
    }
}
