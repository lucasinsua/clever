package com.clever.engine

import com.clever.api.AnthropicApiClient
import com.clever.config.CloverRegion
import com.clever.config.RegionConfig
import com.clever.data.model.*
import com.google.gson.Gson
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DisputeAssistantEngine(private val anthropicClient: AnthropicApiClient) {

    private val gson = Gson()
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.US)

    suspend fun triage(
        case: ChargebackCase,
        payment: Payment,
        region: CloverRegion
    ): DisputeTriage {
        val systemPrompt = """
            You are a payments dispute expert helping a merchant respond to a chargeback
            filed through Fiserv/Clover. You know Visa and Mastercard chargeback rules,
            EMV liability shifts, and CNP dispute procedures.
            Be honest. If the merchant's case is weak, say so.
            Respond in ${RegionConfig.getMerchantLanguage(region)}.
        """.trimIndent()

        val userPrompt = buildString {
            appendLine("CHARGEBACK FILED:")
            appendLine("Reason code: ${case.reasonCode}")
            appendLine("Description: ${case.reasonDescription}")
            appendLine("Amount: ${formatAmount(case.amount, case.currency)}")
            appendLine("Days remaining: ${case.daysRemaining}")
            appendLine()
            appendLine("ORIGINAL TRANSACTION:")
            appendLine("Date: ${formatDate(payment.createdTime)}")
            appendLine("Amount: ${formatAmount(payment.amount, payment.currency)}")
            appendLine("Tender: ${payment.tender?.label ?: "Unknown"}")
            payment.cardTransaction?.let {
                appendLine("Entry method: ${it.entryType}")
                appendLine("CVV result: ${it.cvvResult ?: "not provided"}")
                appendLine("Auth code: ${it.authCode ?: "unavailable"}")
            }
            appendLine()
            appendLine("""
                Respond in JSON only:
                {
                  "winProbability": "HIGH|MEDIUM|LOW|NONE",
                  "winProbabilityExplanation": "honest 2-sentence assessment",
                  "strategy": "FIGHT|ACCEPT",
                  "strategyReason": "why this strategy makes sense",
                  "next48Hours": "concrete actions for the merchant right now",
                  "merchantMessage": "plain-language summary in merchant language"
                }
            """.trimIndent())
        }

        val response = anthropicClient.complete(systemPrompt, userPrompt)
        return parseTriageResponse(response)
    }

    suspend fun buildEvidenceChecklist(
        case: ChargebackCase,
        payment: Payment
    ): List<EvidenceItem> {
        val prompt = """
            Generate an evidence checklist for this chargeback.
            Reason code: ${case.reasonCode} - ${case.reasonDescription}
            Entry method: ${payment.cardTransaction?.entryType}

            Return a JSON array only. No other text.
            [{"item": "...", "priority": "REQUIRED|RECOMMENDED", "howToGet": "..."}]
        """.trimIndent()

        val response = anthropicClient.complete(userPrompt = prompt, maxTokens = 400)
        return parseEvidenceList(response)
    }

    suspend fun chat(
        userMessage: String,
        history: List<ConversationMessage>,
        case: ChargebackCase,
        payment: Payment,
        region: CloverRegion
    ): String {
        val systemPrompt = """
            You are a chargeback dispute advisor.
            Case: ${case.reasonCode} - ${case.reasonDescription}
            Transaction: ${formatAmount(payment.amount, payment.currency)}
            on ${formatDate(payment.createdTime)}.
            Days remaining: ${case.daysRemaining}.
            Language: ${RegionConfig.getMerchantLanguage(region)}.
            Be concise. Give actionable advice. Don't repeat prior context.
        """.trimIndent()

        return anthropicClient.completeWithHistory(systemPrompt, history, userMessage)
    }

    suspend fun draftResponseLetter(
        case: ChargebackCase,
        payment: Payment,
        triage: DisputeTriage,
        evidenceGathered: List<EvidenceItem>,
        uploadedEvidence: List<UploadedEvidence>,
        merchant: MerchantContext
    ): String {
        val systemPrompt = """
            Draft a formal chargeback rebuttal letter for a merchant.
            Language: ${merchant.preferredLanguage}.
            Professional tone. Cite every piece of evidence available.
            Do not claim what the data does not support.
            Format as a business letter with date, addressee, and signature block.
        """.trimIndent()

        val prompt = buildString {
            appendLine("MERCHANT: ${merchant.businessName}")
            appendLine("MERCHANT ID: ${merchant.merchantId}")
            appendLine("DATE: ${formatDate(System.currentTimeMillis())}")
            appendLine()
            appendLine("DISPUTED TRANSACTION:")
            appendLine("Date: ${formatDate(payment.createdTime)}")
            appendLine("Amount: ${formatAmount(payment.amount, payment.currency)}")
            appendLine("Auth code: ${payment.cardTransaction?.authCode ?: "N/A"}")
            appendLine("Entry method: ${payment.cardTransaction?.entryType}")
            appendLine("CVV: ${payment.cardTransaction?.cvvResult ?: "not provided"}")
            appendLine()
            appendLine("TRANSACTION DETAILS:")
            appendLine("Payment ID: ${payment.id}")
            appendLine("Card last 4: ${case.cardLast4 ?: "N/A"}")
            appendLine("Card network: ${case.cardNetwork ?: "N/A"}")
            appendLine("Merchant ID: ${case.merchantId ?: merchant.merchantId}")
            appendLine("Transaction date: ${case.transactionDate?.let { formatDate(it) } ?: "N/A"}")
            appendLine("Location: ${case.location ?: "N/A"}")
            appendLine()
            appendLine("DISPUTE REASON: ${case.reasonDescription}")
            appendLine()
            appendLine("EVIDENCE GATHERED:")
            evidenceGathered.filter { it.gathered }.forEach { appendLine("\u2713 ${it.item}") }
            if (uploadedEvidence.isNotEmpty()) {
                appendLine()
                appendLine("ADDITIONAL UPLOADED EVIDENCE:")
                uploadedEvidence.forEach {
                    appendLine("\u2713 ${it.description} (${it.fileName})")
                }
            }
            appendLine()
            appendLine("MERCHANT POSITION: ${triage.strategyReason}")
        }

        return anthropicClient.complete(systemPrompt, prompt, maxTokens = 800)
    }

    private fun parseTriageResponse(response: String): DisputeTriage {
        return try {
            val json = response.substringAfter("{").substringBeforeLast("}").let { "{$it}" }
            val map = gson.fromJson(json, Map::class.java) as Map<String, String>
            DisputeTriage(
                winProbability = WinProbability.valueOf(map["winProbability"] ?: "LOW"),
                winProbabilityExplanation = map["winProbabilityExplanation"] ?: "",
                strategy = DisputeStrategy.valueOf(map["strategy"] ?: "ACCEPT"),
                strategyReason = map["strategyReason"] ?: "",
                next48Hours = map["next48Hours"] ?: "",
                merchantMessage = map["merchantMessage"] ?: ""
            )
        } catch (e: Exception) {
            DisputeTriage(
                winProbability = WinProbability.MEDIUM,
                winProbabilityExplanation = response.take(200),
                strategy = DisputeStrategy.FIGHT,
                strategyReason = "Unable to parse detailed assessment. Review the case manually.",
                next48Hours = "Gather all available transaction evidence.",
                merchantMessage = response.take(300)
            )
        }
    }

    private fun parseEvidenceList(response: String): List<EvidenceItem> {
        return try {
            val json = response.substringAfter("[").substringBeforeLast("]").let { "[$it]" }
            val list = gson.fromJson(json, Array<Map<String, String>>::class.java)
            list.map { item ->
                EvidenceItem(
                    item = item["item"] ?: "",
                    priority = EvidencePriority.valueOf(item["priority"] ?: "RECOMMENDED"),
                    howToGet = item["howToGet"] ?: ""
                )
            }
        } catch (e: Exception) {
            listOf(
                EvidenceItem("Transaction receipt", EvidencePriority.REQUIRED, "Print from Clover POS"),
                EvidenceItem("Authorization code", EvidencePriority.REQUIRED, "Find in Clover payment details"),
                EvidenceItem("Customer signature", EvidencePriority.RECOMMENDED, "Check signed sales slips")
            )
        }
    }

    private fun formatAmount(amount: Long, currency: String): String {
        val dollars = amount / 100.0
        val symbol = RegionConfig.getCurrencySymbol(currency)
        return "$symbol%.2f".format(dollars)
    }

    private fun formatDate(timestamp: Long): String {
        return dateFormat.format(Date(timestamp))
    }
}
