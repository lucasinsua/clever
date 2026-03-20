package com.clever.engine

import com.clever.api.AnthropicApiClient
import com.clever.config.CloverRegion
import com.clever.config.RegionConfig
import com.clever.data.model.Anomaly

class AiExplainerEngine(private val anthropicClient: AnthropicApiClient) {

    suspend fun explain(anomaly: Anomaly, region: CloverRegion): String {
        val prompt = """
            You are a financial assistant helping a merchant understand a discrepancy.
            Respond in ${RegionConfig.getMerchantLanguage(region)}.
            Maximum 3 sentences. No jargon.

            Layer: ${anomaly.layer}
            Status: ${anomaly.status}
            Issue: ${anomaly.issue}
            Amount difference: ${anomaly.delta}

            Explain what happened and what the merchant should do next.
        """.trimIndent()

        return anthropicClient.complete(userPrompt = prompt, maxTokens = 150)
    }
}
