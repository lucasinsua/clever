package com.clever.config

import com.clever.BuildConfig

object CloverConfig {
    const val SANDBOX_BASE_URL = "https://apisandbox.dev.clover.com"
    val APP_ID: String get() = BuildConfig.CLOVER_APP_ID
    val API_TOKEN: String get() = BuildConfig.CLOVER_API_TOKEN
    val MERCHANT_ID: String get() = BuildConfig.CLOVER_MERCHANT_ID
}

object AnthropicConfig {
    const val BASE_URL = "https://api.anthropic.com"
    val API_KEY: String get() = BuildConfig.ANTHROPIC_API_KEY
    const val MODEL = "claude-sonnet-4-20250514"
    const val MAX_TOKENS = 1000
}
