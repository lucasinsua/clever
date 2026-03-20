package com.clever.data.model

data class ChargebackCase(
    val id: String,
    val cloverPaymentId: String,
    val reasonCode: String,
    val reasonDescription: String,
    val amount: Long,
    val currency: String,
    val filedDate: Long,
    val responseDeadline: Long,
    val daysRemaining: Int,
    val status: DisputeStatus,
    val merchantId: String? = null,
    val cardLast4: String? = null,
    val cardNetwork: String? = null,
    val transactionDate: Long? = null,
    val location: String? = null
)

enum class DisputeStatus { OPEN, RESPONDED, WON, LOST, EXPIRED }

data class DisputeTriage(
    val winProbability: WinProbability,
    val winProbabilityExplanation: String,
    val strategy: DisputeStrategy,
    val strategyReason: String,
    val next48Hours: String,
    val merchantMessage: String
)

enum class WinProbability { HIGH, MEDIUM, LOW, NONE }
enum class DisputeStrategy { FIGHT, ACCEPT }

data class EvidenceItem(
    val item: String,
    val priority: EvidencePriority,
    val howToGet: String,
    var gathered: Boolean = false
)

enum class EvidencePriority { REQUIRED, RECOMMENDED }

data class UploadedEvidence(
    val fileName: String,
    val filePath: String,
    val description: String,
    val uploadTime: Long = System.currentTimeMillis()
)

data class MerchantContext(
    val merchantId: String,
    val businessName: String,
    val region: com.clever.config.CloverRegion,
    val preferredLanguage: String
)

data class ConversationMessage(
    val role: String,
    val content: String
)
