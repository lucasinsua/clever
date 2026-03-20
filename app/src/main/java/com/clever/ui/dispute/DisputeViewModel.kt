package com.clever.ui.dispute

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clever.api.AnthropicApiClient
import com.clever.config.CloverRegion
import com.clever.config.RegionConfig
import com.clever.data.model.*
import com.clever.data.repository.ChargebackRepository
import com.clever.engine.DisputeAssistantEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DisputeViewModel : ViewModel() {

    private val anthropicClient = AnthropicApiClient()
    private val disputeEngine = DisputeAssistantEngine(anthropicClient)
    private val region = CloverRegion.US

    private val _chargebackCase = MutableLiveData<ChargebackCase>()
    val chargebackCase: LiveData<ChargebackCase> = _chargebackCase

    private val _payment = MutableLiveData<Payment>()

    private val _triage = MutableLiveData<DisputeTriage>()
    val triage: LiveData<DisputeTriage> = _triage

    private val _evidenceList = MutableLiveData<List<EvidenceItem>>()
    val evidenceList: LiveData<List<EvidenceItem>> = _evidenceList

    private val _chatHistory = MutableLiveData<List<ConversationMessage>>(emptyList())
    val chatHistory: LiveData<List<ConversationMessage>> = _chatHistory

    private val _letter = MutableLiveData<String>()
    val letter: LiveData<String> = _letter

    private val _uploadedEvidence = MutableLiveData<List<UploadedEvidence>>(emptyList())
    val uploadedEvidence: LiveData<List<UploadedEvidence>> = _uploadedEvidence

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    fun loadCase(context: Context, chargebackId: String) {
        val repo = ChargebackRepository(context)
        val cases = repo.getChargebackCases()
        val case = cases.find { it.id == chargebackId } ?: cases.firstOrNull() ?: return

        _chargebackCase.value = case

        // Create a demo payment linked to this case
        val payment = Payment(
            id = case.cloverPaymentId,
            orderId = "ORD-${case.cloverPaymentId.takeLast(3)}",
            amount = case.amount,
            currency = case.currency,
            createdTime = case.transactionDate ?: (case.filedDate - 14 * 86400000L),
            tender = Tender(label = "${case.cardNetwork ?: "Card"} ***${case.cardLast4 ?: "0000"}"),
            cardTransaction = CardTransaction(
                entryType = "SWIPE",
                last4 = case.cardLast4,
                cardType = case.cardNetwork,
                authCode = "AUTH${case.id.takeLast(4)}",
                cvvResult = null
            )
        )
        _payment.value = payment

        // Auto-triage
        runTriage(case, payment)
    }

    private fun runTriage(case: ChargebackCase, payment: Payment) {
        _loading.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = disputeEngine.triage(case, payment, region)
                _triage.postValue(result)
            } catch (e: Exception) {
                // Fallback demo triage
                _triage.postValue(DisputeTriage(
                    winProbability = WinProbability.MEDIUM,
                    winProbabilityExplanation = "Moderate case. The card was present but swiped rather than chip-inserted. You have the authorization code which is strong evidence.",
                    strategy = DisputeStrategy.FIGHT,
                    strategyReason = "Auth code and transaction record give you a fighting chance.",
                    next48Hours = "Locate the original receipt and retrieve the auth code from Clover. Check if any camera footage is available.",
                    merchantMessage = "You have a fair shot at winning this dispute if you can provide the receipt and authorization code."
                ))
            }
            _loading.postValue(false)
        }
    }

    fun buildEvidenceChecklist() {
        val case = _chargebackCase.value ?: return
        val payment = _payment.value ?: return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val items = disputeEngine.buildEvidenceChecklist(case, payment)
                _evidenceList.postValue(items)
            } catch (e: Exception) {
                _evidenceList.postValue(listOf(
                    EvidenceItem("Transaction receipt", EvidencePriority.REQUIRED, "Print from Clover POS"),
                    EvidenceItem("Authorization code", EvidencePriority.REQUIRED, "Find in Clover payment details"),
                    EvidenceItem("Signed sales slip", EvidencePriority.REQUIRED, "Check physical receipt storage"),
                    EvidenceItem("Delivery confirmation", EvidencePriority.RECOMMENDED, "Check shipping provider records")
                ))
            }
        }
    }

    fun updateEvidenceGathered(item: EvidenceItem, gathered: Boolean) {
        val current = _evidenceList.value?.toMutableList() ?: return
        val index = current.indexOfFirst { it.item == item.item }
        if (index >= 0) {
            current[index] = current[index].copy(gathered = gathered)
            _evidenceList.value = current
        }
    }

    fun sendMessage(message: String) {
        val case = _chargebackCase.value ?: return
        val payment = _payment.value ?: return
        val history = _chatHistory.value?.toMutableList() ?: mutableListOf()

        history.add(ConversationMessage("user", message))
        _chatHistory.value = history.toList()

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = disputeEngine.chat(message, history, case, payment, region)
                val updated = history.toMutableList()
                updated.add(ConversationMessage("assistant", response))
                _chatHistory.postValue(updated)
            } catch (e: Exception) {
                val updated = history.toMutableList()
                updated.add(ConversationMessage("assistant",
                    "I'm unable to connect right now. Please check your API key and try again."))
                _chatHistory.postValue(updated)
            }
        }
    }

    fun draftLetter() {
        val case = _chargebackCase.value ?: return
        val payment = _payment.value ?: return
        val triageResult = _triage.value ?: return
        val evidence = _evidenceList.value ?: emptyList()
        val uploads = _uploadedEvidence.value ?: emptyList()

        val merchant = MerchantContext(
            merchantId = case.merchantId ?: "MERCH-001",
            businessName = "Demo Merchant",
            region = region,
            preferredLanguage = RegionConfig.getMerchantLanguage(region)
        )

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val letterText = disputeEngine.draftResponseLetter(
                    case, payment, triageResult, evidence, uploads, merchant
                )
                _letter.postValue(letterText)
            } catch (e: Exception) {
                _letter.postValue("Unable to generate letter. Please check your API key and try again.")
            }
        }
    }

    fun addUploadedEvidence(evidence: UploadedEvidence) {
        val current = _uploadedEvidence.value?.toMutableList() ?: mutableListOf()
        current.add(evidence)
        _uploadedEvidence.value = current
    }

    fun removeUploadedEvidence(evidence: UploadedEvidence) {
        val current = _uploadedEvidence.value?.toMutableList() ?: mutableListOf()
        current.removeAll { it.fileName == evidence.fileName && it.uploadTime == evidence.uploadTime }
        _uploadedEvidence.value = current
    }
}
