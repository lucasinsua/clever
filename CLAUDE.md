# CLAUDE.md — CLEVER
### Merchant Financial Intelligence for the Clover / Fiserv Platform
> Aleph Hackathon | March '26 | Fiserv Track

---

## 🎯 WHAT THIS PRODUCT IS

**Clever** is an Android app for the Clover POS platform with two features:

1. **Three-Layer Reconciliation Engine** — answers the full financial truth chain across three sequential layers: SALES → SETTLEMENTS → DEPOSITS.
2. **AI Chargeback Dispute Assistant** — when a chargeback has already been filed, a Claude-powered agent guides the merchant through the full dispute process from triage to submitted response letter.

**What this product is NOT:**
- ❌ No chargeback risk scoring on transactions
- ❌ No pre-emptive flags or badges on the transaction list
- ❌ No chargeback rate monitoring
- ❌ No fraud detection

**Platform:** Android (Kotlin) — all Clover devices
**Markets:** All Clover markets (US, Canada, UK, Ireland, Germany, Austria, Argentina, Brazil, Mexico)
**UI:** Make the App inspired with the Clover UI

---

## 🏗️ ARCHITECTURE OVERVIEW

```
┌─────────────────────────────────────────────────────────────┐
│                    CLOVER DEVICE (Android)                   │
│                                                             │
│  ┌────────────┐   ┌──────────────────┐   ┌──────────────┐  │
│  │  Dashboard │   │  Reconciliation  │   │   Dispute    │  │
│  │            │   │  Detail Screen   │   │  Assistant   │  │
│  └─────┬──────┘   └────────┬─────────┘   └──────┬───────┘  │
│        └───────────────────┼─────────────────────┘          │
│                     ┌──────▼───────┐                        │
│                     │  ViewModel   │                        │
│                     │   (MVVM)     │                        │
│                     └──────┬───────┘                        │
│                     ┌──────▼───────┐                        │
│                     │  Repository  │                        │
│                     └──────┬───────┘                        │
└────────────────────────────┼────────────────────────────────┘
                              │
           ┌──────────────────┼──────────────────┐
           ▼                  ▼                  ▼
  ┌──────────────┐   ┌──────────────┐   ┌──────────────────┐
  │ Clover REST  │   │ Reconcilia-  │   │  Anthropic API   │
  │ API          │   │ tion Engine  │   │  (Claude)        │
  │              │   │              │   │                  │
  │ /orders      │   │ SALES        │   │ • Delta explain  │
  │ /payments    │   │ SETTLEMENTS  │   │ • Triage         │
  │ /refunds     │   │ DEPOSITS     │   │ • Evidence list  │
  │ /tenders     │   │              │   │ • Q&A chat       │
  │              │   │              │   │ • Letter draft   │
  └──────────────┘   └──────────────┘   └──────────────────┘
```

### Module Structure

```
app/
├── src/main/java/com/clever
│   ├── api/
│   │   ├── CloverApiClient.kt
│   │   ├── CloverApiService.kt
│   │   └── AnthropicApiClient.kt
│   ├── config/
│   │   ├── CloverRegion.kt
│   │   └── RegionConfig.kt
│   ├── data/
│   │   ├── model/
│   │   │   ├── Payment.kt
│   │   │   ├── Order.kt
│   │   │   ├── Refund.kt
│   │   │   ├── SettlementBatch.kt      # Fiserv settlement report
│   │   │   ├── BankDeposit.kt          # Bank deposit record
│   │   │   ├── ReconciliationReport.kt # Full 3-layer result
│   │   │   └── ChargebackCase.kt       # Active dispute
│   │   └── repository/
│   │       ├── CloverRepository.kt
│   │       ├── SettlementRepository.kt # Reads settlement_batch.json
│   │       └── BankRepository.kt       # Reads bank_deposits.json
│   ├── engine/
│   │   ├── SalesLayer.kt               # Layer 1 — did we record it?
│   │   ├── SettlementsLayer.kt         # Layer 2 — did Fiserv calc right?
│   │   ├── DepositsLayer.kt            # Layer 3 — did the money arrive?
│   │   ├── ReconciliationOrchestrator.kt
│   │   ├── AiExplainerEngine.kt        # Explains deltas in merchant's language
│   │   └── DisputeAssistantEngine.kt   # AI dispute workflow
│   └── ui/
│       ├── dashboard/
│       ├── reconciliation/
│       └── dispute/
├── scripts/
│   ├── SeedClover.kt                   # Seeds Clover Sandbox with test orders
│   ├── GenerateSettlements.kt          # Generates settlement_batch.json
│   └── GenerateDeposits.kt             # Generates bank_deposits.json
└── demo_data/
    ├── seed_ids.json                   # paymentIds written by SeedClover.kt
    ├── settlement_batch.json           # Generated Fiserv settlement (with discrepancies)
    └── bank_deposits.json              # Generated bank records (with missing deposit)
```

---

## 🌍 MULTI-REGION CONFIG

```kotlin
enum class CloverRegion {
    US, CANADA, UK, IRELAND, GERMANY, AUSTRIA, ARGENTINA, BRAZIL, MEXICO
}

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
        CloverRegion.IRELAND -> 120   // EU consumer protection rules
        else                 -> 45    // Visa/MC standard
    }

    fun getMerchantLanguage(region: CloverRegion): String = when (region) {
        CloverRegion.ARGENTINA,
        CloverRegion.MEXICO      -> "Spanish"
        CloverRegion.BRAZIL      -> "Portuguese"
        CloverRegion.GERMANY,
        CloverRegion.AUSTRIA     -> "German"
        else                     -> "English"
    }
}
```

---

## 🔑 ENVIRONMENT SETUP

### Credentials

```kotlin
object CloverConfig {
    const val SANDBOX_BASE_URL = "https://apisandbox.dev.clover.com"
    const val APP_ID           = BuildConfig.CLOVER_APP_ID
    const val API_TOKEN        = BuildConfig.CLOVER_API_TOKEN
    const val MERCHANT_ID      = BuildConfig.CLOVER_MERCHANT_ID
}

object AnthropicConfig {
    const val BASE_URL   = "https://api.anthropic.com"
    const val API_KEY    = BuildConfig.ANTHROPIC_API_KEY
    const val MODEL      = "claude-sonnet-4-20250514"
    const val MAX_TOKENS = 1000
}
```

### local.properties (never commit)
```properties
CLOVER_APP_ID=your_app_id
CLOVER_API_TOKEN=your_merchant_test_token
CLOVER_MERCHANT_ID=your_13char_merchant_id
ANTHROPIC_API_KEY=your_anthropic_key
```

### Android Emulator Setup
1. Install Android Studio — minimum 16 GB RAM, 64-bit OS
2. Download Clover dev APKs: `https://sandbox.dev.clover.com/developers/dev-apks`
3. Retarget emulator via [clover/clover-android-sdk](https://github.com/clover/clover-android-sdk) retarget script → select "3) Sandbox"
4. Full guide: https://docs.clover.com/dev/docs/setting-up-an-android-emulator

---

## 📡 CLOVER API

```kotlin
interface CloverApiService {

    @GET("v3/merchants/{mId}/orders")
    suspend fun getOrders(
        @Path("mId") merchantId: String,
        @Header("Authorization") token: String,
        @Query("limit") limit: Int = 100,
        @Query("expand") expand: String = "lineItems,payments"
    ): OrdersResponse

    @GET("v3/merchants/{mId}/payments")
    suspend fun getPayments(
        @Path("mId") merchantId: String,
        @Header("Authorization") token: String,
        @Query("limit") limit: Int = 100,
        @Query("expand") expand: String = "order,tender,cardTransaction"
    ): PaymentsResponse

    @GET("v3/merchants/{mId}/refunds")
    suspend fun getRefunds(
        @Path("mId") merchantId: String,
        @Header("Authorization") token: String,
        @Query("limit") limit: Int = 100
    ): RefundsResponse
}
```

---

## 🗄️ DEMO DATABASE

The three reconciliation layers pull from three different data sources. Each source requires a different generation strategy.

```
LAYER          SOURCE              HOW IT'S GENERATED
─────────────────────────────────────────────────────
SALES          Clover Sandbox API  Seeded via SeedClover.kt (real API calls)
SETTLEMENTS    Local JSON file     Generated by GenerateSettlements.kt
DEPOSITS       Local JSON file     Generated by GenerateDeposits.kt
```

### Why this split?

The SALES layer uses the real Clover Sandbox API so the demo shows authentic Clover `orderId` and `paymentId` values — the judges can verify these in their own sandbox dashboard. The SETTLEMENTS and DEPOSITS layers use local JSON because Fiserv settlement batches and bank deposit records don't flow through the public Clover API in production either (they arrive via SFTP or a separate Fiserv portal). The demo matches production reality.

---

### Step 1 — SeedClover.kt

Seeds the Clover Sandbox with a deterministic set of orders and payments. Writes the resulting `paymentId` values to `demo_data/seed_ids.json` so the downstream generators can reference them.

```kotlin
// scripts/SeedClover.kt
// Run once before demo: ./gradlew seed

suspend fun main() {
    val api = CloverApiClient.create(CloverConfig.SANDBOX_BASE_URL, CloverConfig.API_TOKEN)
    val merchantId = CloverConfig.MERCHANT_ID
    val createdIds = mutableListOf<SeedRecord>()

    // --- Scenario A: Clean payment — all three layers will pass ---
    val cleanOrder = api.createOrder(merchantId, amount = 15400, currency = "USD")
    val cleanPayment = api.createPayment(merchantId, cleanOrder.id, amount = 15400)
    createdIds.add(SeedRecord(
        scenario = "CLEAN",
        orderId = cleanOrder.id,
        paymentId = cleanPayment.id,
        amount = 15400,
        currency = "USD"
    ))

    // --- Scenario B: Payment that will have a fee discrepancy in SETTLEMENTS ---
    val feeOrder = api.createOrder(merchantId, amount = 8900, currency = "USD")
    val feePayment = api.createPayment(merchantId, feeOrder.id, amount = 8900)
    createdIds.add(SeedRecord(
        scenario = "FEE_DISCREPANCY",
        orderId = feeOrder.id,
        paymentId = feePayment.id,
        amount = 8900,
        currency = "USD"
    ))

    // --- Scenario C: Payment that will be missing from the SETTLEMENTS batch ---
    val missingOrder = api.createOrder(merchantId, amount = 22500, currency = "USD")
    val missingPayment = api.createPayment(merchantId, missingOrder.id, amount = 22500)
    createdIds.add(SeedRecord(
        scenario = "MISSING_FROM_SETTLEMENT",
        orderId = missingOrder.id,
        paymentId = missingPayment.id,
        amount = 22500,
        currency = "USD"
    ))

    // --- Scenario D: Refund with no matching payment (orphaned) ---
    val orphanRefund = api.createRefund(
        merchantId,
        paymentId = "PAY_DOES_NOT_EXIST",  // deliberately invalid
        amount = 5000
    )
    createdIds.add(SeedRecord(
        scenario = "ORPHANED_REFUND",
        refundId = orphanRefund.id,
        amount = 5000,
        currency = "USD"
    ))

    // Write to demo_data/seed_ids.json
    val json = Gson().toJson(createdIds)
    File("demo_data/seed_ids.json").writeText(json)
    println("✅ Seeded ${createdIds.size} records. IDs written to demo_data/seed_ids.json")
}

data class SeedRecord(
    val scenario: String,
    val orderId: String? = null,
    val paymentId: String? = null,
    val refundId: String? = null,
    val amount: Long,
    val currency: String
)
```

---

### Step 2 — GenerateSettlements.kt

Reads `seed_ids.json` and generates `settlement_batch.json`. Deliberately introduces a fee discrepancy on Scenario B and omits Scenario C entirely from the batch.

```kotlin
// scripts/GenerateSettlements.kt
// Run after seed: ./gradlew generateSettlements

fun main() {
    val seeds = Gson().fromJson(
        File("demo_data/seed_ids.json").readText(),
        Array<SeedRecord>::class.java
    ).toList()

    val transactions = mutableListOf<SettledTransaction>()

    seeds.forEach { seed ->
        when (seed.scenario) {

            // Scenario A: CLEAN — correct fees, correct net
            "CLEAN" -> transactions.add(SettledTransaction(
                cloverPaymentId = seed.paymentId!!,
                grossAmount = seed.amount,             // $154.00
                fees = FeeBreakdown(
                    networkAssessmentFee = 46,         // 0.30%
                    interchangeFee = 262,              // 1.70%
                    processingFee = 0
                ),
                netAmount = seed.amount - 308          // $154.00 - $3.08 = $150.92
            ))

            // Scenario B: FEE_DISCREPANCY — interchange fee is too high
            "FEE_DISCREPANCY" -> transactions.add(SettledTransaction(
                cloverPaymentId = seed.paymentId!!,
                grossAmount = seed.amount,             // $89.00
                fees = FeeBreakdown(
                    networkAssessmentFee = 27,         // 0.30%
                    interchangeFee = 712,              // 8.00% ← WRONG, should be ~1.70%
                    processingFee = 0
                ),
                netAmount = seed.amount - 739          // $89.00 - $7.39 = $81.61
            ))

            // Scenario C: MISSING_FROM_SETTLEMENT — omitted entirely (no entry added)

            // Scenario D: ORPHANED_REFUND — not relevant to settlements layer, skip
        }
    }

    val batch = SettlementBatch(
        id = "FISERV-BATCH-2026-0320-001",
        settlementDate = "2026-03-20",
        transactions = transactions
    )

    File("demo_data/settlement_batch.json").writeText(Gson().toJson(batch))
    println("✅ Settlement batch written: ${transactions.size} transactions")
    println("   ⚠️  FEE_DISCREPANCY on ${seeds.find { it.scenario == "FEE_DISCREPANCY" }?.paymentId}")
    println("   ❌ MISSING: ${seeds.find { it.scenario == "MISSING_FROM_SETTLEMENT" }?.paymentId}")
}
```

---

### Step 3 — GenerateDeposits.kt

Reads `settlement_batch.json` and generates `bank_deposits.json`. Confirms Scenario A's net amount as a real deposit. Omits the deposit for the batch entirely — simulating the bank never receiving the funds.

```kotlin
// scripts/GenerateDeposits.kt
// Run after generateSettlements: ./gradlew generateDeposits

fun main() {
    val batch = Gson().fromJson(
        File("demo_data/settlement_batch.json").readText(),
        SettlementBatch::class.java
    )

    val deposits = listOf(

        // Deposit 1: Confirmed — clean scenario net amount arrived on time
        BankDeposit(
            id = "DEP-001",
            settlementBatchId = batch.id,
            amount = batch.transactions
                .filter { it.cloverPaymentId != "FEE_DISCREPANCY_ID" }
                .sumOf { it.netAmount },
            depositDate = "2026-03-22",            // T+2, on time
            bankAccount = "****4821",
            status = "CONFIRMED"
        )

        // Deposit 2: MISSING — batch total never arrives in bank
        // (Deliberately omitted — DepositsLayer will flag this as MISSING)
    )

    File("demo_data/bank_deposits.json").writeText(Gson().toJson(deposits))
    println("✅ Bank deposits written: ${deposits.size} deposit(s)")
    println("   ❌ MISSING deposit for batch ${batch.id} — layer 3 will flag this")
}
```

---

### Demo Data Flow Summary

Running the three scripts in sequence produces a deterministic demo dataset with four visible scenarios:

```
./gradlew seed                  # Hits real Clover Sandbox API
./gradlew generateSettlements   # Generates settlement_batch.json
./gradlew generateDeposits      # Generates bank_deposits.json

RESULT:
──────────────────────────────────────────────────────────
Scenario A  CLEAN               All 3 layers pass          ✅✅✅
Scenario B  FEE_DISCREPANCY     Layer 2 flags high fees    ✅⚠️✅
Scenario C  MISSING_SETTLEMENT  Layer 2 flags missing      ✅❌—
Scenario D  ORPHANED_REFUND     Layer 1 flags orphan       ❌——
──────────────────────────────────────────────────────────
Bank        MISSING_DEPOSIT     Layer 3 flags no deposit   ——❌
```

Every failure is deliberate, traceable, and explainable by the AI layer.

---

## ⚙️ FEATURE 1 — THREE-LAYER RECONCILIATION ENGINE

### The Three Layers

```
SALES → SETTLEMENTS → DEPOSITS
 $100       $95           $94
  ↑           ↑             ↑
Did we    Did Fiserv    Did the
record    calc right?   money
it?                     arrive?
```

Each layer answers a different question. Each layer can break independently.

---

### Layer 1 — SALES

> **Question:** Did we correctly record what happened?
> **Data model:** `sales_snapshots`

Compares the Clover POS record against commercial reality.

```kotlin
class SalesLayer {

    fun reconcile(
        orders: List<Order>,
        payments: List<Payment>,
        refunds: List<Refund>
    ): SalesResult {

        val paymentsByOrderId = payments.groupBy { it.orderId }
        val paymentIds = payments.map { it.id }.toSet()

        val orderResults = orders.map { order ->
            val orderPayments = paymentsByOrderId[order.id] ?: emptyList()
            when {
                orderPayments.isEmpty() ->
                    OrderResult(order, SalesStatus.UNMATCHED,
                        "Order has no associated payment")

                orderPayments.sumOf { it.amount } != order.total ->
                    OrderResult(order, SalesStatus.AMOUNT_MISMATCH,
                        "Payment total ${orderPayments.sumOf { it.amount }} " +
                        "≠ order total ${order.total}")

                else ->
                    OrderResult(order, SalesStatus.MATCHED)
            }
        }

        val refundResults = refunds.map { refund ->
            if (refund.paymentId !in paymentIds)
                RefundResult(refund, SalesStatus.ORPHANED,
                    "Refund linked to non-existent payment — possible data integrity issue")
            else
                RefundResult(refund, SalesStatus.MATCHED)
        }

        return SalesResult(orderResults, refundResults)
    }
}

enum class SalesStatus { MATCHED, UNMATCHED, AMOUNT_MISMATCH, ORPHANED }
```

---

### Layer 2 — SETTLEMENTS

> **Question:** Did Fiserv calculate correctly?
> **Data model:** `settlements` + fee logic

Compares expected settlement against the Fiserv batch report.

```kotlin
class SettlementsLayer {

    fun reconcile(
        payments: List<Payment>,
        batch: SettlementBatch
    ): List<SettlementResult> {

        val batchMap = batch.transactions.associateBy { it.cloverPaymentId }

        return payments.map { payment ->
            val settled = batchMap[payment.id]

            when {
                settled == null ->
                    SettlementResult(payment, SettlementStatus.NOT_IN_BATCH,
                        delta = payment.amount,
                        issue = "Payment not found in Fiserv settlement batch")

                settled.grossAmount != payment.amount ->
                    SettlementResult(payment, SettlementStatus.GROSS_MISMATCH,
                        delta = payment.amount - settled.grossAmount,
                        feeBreakdown = settled.fees,
                        issue = "Gross amount in batch ≠ Clover payment amount")

                !feesAreValid(payment, settled.fees) ->
                    SettlementResult(payment, SettlementStatus.FEE_DISCREPANCY,
                        delta = 0,
                        feeBreakdown = settled.fees,
                        issue = "Fee deductions exceed expected rate for this merchant tier")

                else ->
                    SettlementResult(payment, SettlementStatus.VALIDATED,
                        delta = 0,
                        feeBreakdown = settled.fees)
            }
        }
    }

    private fun feesAreValid(payment: Payment, fees: FeeBreakdown): Boolean {
        val totalFees = fees.networkAssessmentFee + fees.interchangeFee + fees.processingFee
        val feeRatio = totalFees.toDouble() / payment.amount.toDouble()
        return feeRatio < 0.05  // Flag if fees exceed 5% — adjust per merchant agreement
    }
}

enum class SettlementStatus { VALIDATED, NOT_IN_BATCH, GROSS_MISMATCH, FEE_DISCREPANCY }

data class SettlementResult(
    val payment: Payment,
    val status: SettlementStatus,
    val delta: Long,
    val feeBreakdown: FeeBreakdown? = null,
    val issue: String? = null
)

data class FeeBreakdown(
    val networkAssessmentFee: Long,   // Goes to card network (Visa/MC)
    val interchangeFee: Long,         // Goes to issuing bank
    val processingFee: Long           // Goes to Fiserv/Clover
)
```

---

### Layer 3 — DEPOSITS

> **Question:** Did the money actually arrive in the bank?
> **Data model:** `bank_deposits`

Compares net settlement amounts against actual bank deposit records.

```kotlin
class DepositsLayer {

    fun reconcile(
        batches: List<SettlementBatch>,
        deposits: List<BankDeposit>
    ): List<DepositResult> {

        val depositsByBatchId = deposits.groupBy { it.settlementBatchId }

        return batches.map { batch ->
            val batchDeposits = depositsByBatchId[batch.id] ?: emptyList()
            val expectedNet = batch.transactions.sumOf { it.netAmount }
            val actualDeposited = batchDeposits.sumOf { it.amount }

            when {
                batchDeposits.isEmpty() ->
                    DepositResult(batch, DepositStatus.MISSING,
                        expectedNet, actualDeposited = 0,
                        delta = expectedNet,
                        issue = "No bank deposit found for settlement batch ${batch.id}")

                actualDeposited < expectedNet ->
                    DepositResult(batch, DepositStatus.SHORT,
                        expectedNet, actualDeposited,
                        delta = expectedNet - actualDeposited,
                        issue = "Bank deposit is less than expected net settlement")

                isDelayed(batch, batchDeposits) ->
                    DepositResult(batch, DepositStatus.DELAYED,
                        expectedNet, actualDeposited,
                        delta = 0,
                        issue = "Deposit arrived later than expected T+2 funding window")

                else ->
                    DepositResult(batch, DepositStatus.CONFIRMED,
                        expectedNet, actualDeposited,
                        delta = 0)
            }
        }
    }

    private fun isDelayed(batch: SettlementBatch, deposits: List<BankDeposit>): Boolean {
        val latestDeposit = deposits.maxOf { it.depositDate }
        val expectedBy = batch.settlementDate.plusDays(2)  // Standard T+2
        return latestDeposit.isAfter(expectedBy)
    }
}

enum class DepositStatus { CONFIRMED, SHORT, MISSING, DELAYED }

data class DepositResult(
    val batch: SettlementBatch,
    val status: DepositStatus,
    val expectedNet: Long,
    val actualDeposited: Long,
    val delta: Long,
    val issue: String? = null
)
```

---

### Reconciliation Orchestrator

Runs all three layers in sequence and produces a unified report. Only calls Claude on anomalies.

```kotlin
class ReconciliationOrchestrator(
    private val salesLayer: SalesLayer,
    private val settlementsLayer: SettlementsLayer,
    private val depositsLayer: DepositsLayer,
    private val aiExplainer: AiExplainerEngine
) {

    suspend fun run(
        orders: List<Order>,
        payments: List<Payment>,
        refunds: List<Refund>,
        settlementBatch: SettlementBatch,
        bankDeposits: List<BankDeposit>,
        region: CloverRegion
    ): ReconciliationReport {

        val sales       = salesLayer.reconcile(orders, payments, refunds)
        val settlements = settlementsLayer.reconcile(payments, settlementBatch)
        val deposits    = depositsLayer.reconcile(listOf(settlementBatch), bankDeposits)

        val anomalies = collectAnomalies(sales, settlements, deposits)

        // Only call AI for anomalies — not for clean results
        val explanations = anomalies.associateWith { anomaly ->
            aiExplainer.explain(anomaly, region)
        }

        return ReconciliationReport(sales, settlements, deposits, anomalies, explanations)
    }
}
```

---

### AI Delta Explainer

```kotlin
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
```

---

## ⚙️ FEATURE 2 — AI CHARGEBACK DISPUTE ASSISTANT

**Trigger condition:** A chargeback has already been filed. This screen is only reachable from an active dispute case. There is no pre-emptive analysis, no scoring, no flags.

---

### Mode 1 — Triage

```kotlin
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
        appendLine("Tender: ${payment.tender.label}")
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
```

---

### Mode 2 — Evidence Checklist

```kotlin
suspend fun buildEvidenceChecklist(
    case: ChargebackCase,
    payment: Payment
): List<EvidenceItem> {

    val prompt = """
        Generate an evidence checklist for this chargeback.
        Reason code: ${case.reasonCode} — ${case.reasonDescription}
        Entry method: ${payment.cardTransaction?.entryType}
        
        Return a JSON array only. No other text.
        [{"item": "...", "priority": "REQUIRED|RECOMMENDED", "howToGet": "..."}]
    """.trimIndent()

    return parseEvidenceList(anthropicClient.complete(userPrompt = prompt, maxTokens = 400))
}

data class EvidenceItem(
    val item: String,
    val priority: EvidencePriority,
    val howToGet: String,
    var gathered: Boolean = false
)

enum class EvidencePriority { REQUIRED, RECOMMENDED }
```

---

### Mode 3 — Conversational Q&A

```kotlin
suspend fun chat(
    userMessage: String,
    history: List<ConversationMessage>,
    case: ChargebackCase,
    payment: Payment,
    region: CloverRegion
): String {

    val systemPrompt = """
        You are a chargeback dispute advisor.
        Case: ${case.reasonCode} — ${case.reasonDescription}
        Transaction: ${formatAmount(payment.amount, payment.currency)} 
        on ${formatDate(payment.createdTime)}.
        Days remaining: ${case.daysRemaining}.
        Language: ${RegionConfig.getMerchantLanguage(region)}.
        Be concise. Give actionable advice. Don't repeat prior context.
    """.trimIndent()

    return anthropicClient.completeWithHistory(systemPrompt, history, userMessage)
}
```

---

### Mode 4 — Response Letter

```kotlin
suspend fun draftResponseLetter(
    case: ChargebackCase,
    payment: Payment,
    triage: DisputeTriage,
    evidenceGathered: List<EvidenceItem>,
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
        appendLine("DISPUTE REASON: ${case.reasonDescription}")
        appendLine()
        appendLine("EVIDENCE GATHERED:")
        evidenceGathered.filter { it.gathered }.forEach { appendLine("✓ ${it.item}") }
        appendLine()
        appendLine("MERCHANT POSITION: ${triage.strategyReason}")
    }

    return anthropicClient.complete(systemPrompt, prompt, maxTokens = 800)
}
```

---

### Chargeback Models

```kotlin
data class ChargebackCase(
    val id: String,
    val cloverPaymentId: String,
    val reasonCode: String,         // e.g. "10.4", "13.1", "4853"
    val reasonDescription: String,
    val amount: Long,
    val currency: String,
    val filedDate: Long,
    val responseDeadline: Long,
    val daysRemaining: Int,
    val status: DisputeStatus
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

enum class WinProbability  { HIGH, MEDIUM, LOW, NONE }
enum class DisputeStrategy { FIGHT, ACCEPT }

data class MerchantContext(
    val merchantId: String,
    val businessName: String,
    val region: CloverRegion,
    val preferredLanguage: String
)
```

---

## 🖥️ UI SCREENS

### Screen 1 — Dashboard

```
┌─────────────────────────────────────────┐
│  🛡️ Clever          [Today ▼]   │
├─────────────────────────────────────────┤
│  SALES                                  │
│  ✅ 142 matched                         │
│  ❌   1 orphaned refund                 │
│                                         │
│  SETTLEMENTS                            │
│  ✅ 140 validated                       │
│  ⚠️   1 fee discrepancy                 │
│  ❌   1 missing from batch              │
│                                         │
│  DEPOSITS                               │
│  ✅ 1 batch confirmed                   │
│  ❌ 1 batch missing from bank           │
├─────────────────────────────────────────┤
│  ACTIVE CHARGEBACKS                     │
│  🔴 CB-2291  $89.00   12 days  →        │
│  🟠 CB-2305  $225.00  31 days  →        │
└─────────────────────────────────────────┘
```

### Screen 2 — Reconciliation Detail

```
┌─────────────────────────────────────────┐
│  ← #ORD-4821                           │
├─────────────────────────────────────────┤
│  SALES                      ✅ MATCHED  │
│  Order $89.00 = Payment $89.00          │
├─────────────────────────────────────────┤
│  SETTLEMENTS           ⚠️ FEE GAP      │
│  Gross:      $89.00                     │
│  Net:         $81.61                    │
│  Expected:    $87.49                    │
│  Delta:        -$5.88                   │
│                                         │
│  💡 The interchange fee charged (8.0%)  │
│  is higher than your merchant agreement │
│  rate (~1.7%). Contact Fiserv to        │
│  request a fee adjustment.              │
├─────────────────────────────────────────┤
│  DEPOSITS                   ✅ CONFIRMED│
│  Batch settled to bank on time.         │
└─────────────────────────────────────────┘
```

### Screen 3 — Dispute Assistant

Four states in sequence.

**State A — Triage**
```
┌─────────────────────────────────────────┐
│  ← Dispute CB-2291        ⏱️ 12 days   │
│  ████████████░░░░░░░░░░░░              │
│  10.4 — Other Fraud · Card Present      │
│  $89.00                                 │
├─────────────────────────────────────────┤
│  YOUR POSITION           🟠 MEDIUM     │
│  "Moderate case. Card was swiped, not   │
│  inserted. You still have the auth      │
│  code which is strong evidence."        │
│                                         │
│  Recommended: FIGHT                     │
│                                         │
│  NEXT 48 HOURS                          │
│  Locate the original receipt and        │
│  retrieve the auth code from Clover.    │
│                                         │
│  [ Build evidence checklist → ]         │
└─────────────────────────────────────────┘
```

**State B — Evidence Checklist**
```
┌─────────────────────────────────────────┐
│  EVIDENCE                    2 / 4 ✅   │
│  ✅ Transaction receipt      REQUIRED   │
│  ✅ Authorization code: 483921 REQUIRED │
│  ☐  Signed sales slip        REQUIRED   │
│  ☐  Delivery confirmation  RECOMMENDED  │
│                                         │
│  [ Ask a question ]  [ Draft letter → ] │
└─────────────────────────────────────────┘
```

**State C — Q&A**
```
┌─────────────────────────────────────────┐
│  💬 DISPUTE ASSISTANT                   │
│                                         │
│  You: "The chip reader was broken,      │
│  that's why I swiped. Does it help?"   │
│                                         │
│  Assistant: "Yes — document it.         │
│  A malfunctioning chip reader is a      │
│  recognized mitigating factor. Include  │
│  maintenance records or a written       │
│  statement in your rebuttal."          │
│                                         │
│  [Type your question…]        [Send]    │
└─────────────────────────────────────────┘
```

**State D — Response Letter**
```
┌─────────────────────────────────────────┐
│  📄 RESPONSE LETTER                     │
│  ─────────────────────────────────────  │
│  March 20, 2026                         │
│  To: Fiserv Dispute Resolution          │
│  Re: Chargeback CB-2291 — $89.00       │
│                                         │
│  We are writing to formally dispute...  │
│  [Full letter — scrollable]             │
│  ─────────────────────────────────────  │
│  [ 📋 Copy ]   [ 📤 Share via email ]   │
└─────────────────────────────────────────┘
```

---

## 🚀 BUILD & RUN

```bash
git clone https://github.com/lucasinsua/clever
cd clever

cp local.properties.example local.properties
# Fill in: CLOVER_API_TOKEN, CLOVER_MERCHANT_ID, ANTHROPIC_API_KEY

# Generate demo database (run once before demo)
./gradlew seed
./gradlew generateSettlements
./gradlew generateDeposits

# Build and install
./gradlew assembleDebug
./gradlew installDebug

# Tests
./gradlew test

# Release APK
./gradlew assembleRelease
```

---

## 📦 DEPENDENCIES

```kotlin
dependencies {
    implementation("com.clover.sdk:clover-android-sdk:latest")
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.6.0")
    implementation("androidx.recyclerview:recyclerview:1.3.0")
    implementation("com.google.android.material:material:1.9.0")
    implementation("com.google.code.gson:gson:2.10.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.mockito.kotlin:mockito-kotlin:4.1.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.0")
}
```

---

## 📚 DEVELOPER RESOURCES

| Resource | URL |
|---|---|
| LATAM QRGs | https://docs.clover.com/dev/docs/quick-reference-guides-latam-developers |
| Clover REST API Reference | https://docs.clover.com/dev/reference/api-reference-overview |
| Android Emulator Guide | https://docs.clover.com/dev/docs/setting-up-an-android-emulator |
| Clover GitHub | https://github.com/clover |
| YouTube Tutorials | https://www.youtube.com/@cloverdeveloperplatform |
| Hackathon Example Project | https://drive.google.com/drive/folders/1Vbhl3ZRTGi5d6cIffjSUIoBYtDMMt00C |
| Sandbox Dashboard | https://sandbox.dev.clover.com |
| Dev Support | dev@clover.com |

---

## 🏆 DEMO FLOW — 2 minutes

**Beat 1 — The problem (15 sec)**
> *"Every Clover merchant has three financial questions they cannot answer today: did we record every sale correctly? did Fiserv charge us the right fees? did the money actually land in the bank? And when a chargeback arrives, they have no idea how to fight it. Clever answers all four."*

**Beat 2 — Three-layer reconciliation (45 sec)**
Open Dashboard → walk through all three layers. Tap the SETTLEMENTS fee discrepancy → show detail screen with the AI explanation: *"The interchange fee charged is 8%, well above your ~1.7% merchant rate — contact Fiserv."* Then tap the DEPOSITS missing entry: *"The settlement batch closed correctly but never arrived in the bank. Without this, the merchant would never have known."*

**Beat 3 — Dispute Assistant (60 sec)**
Tap an active chargeback → show triage: win probability, FIGHT recommendation, next 48 hours. Check off two evidence items. Ask a natural-language question → show the reply. Tap "Draft response letter" → show the generated letter.

> *"From filed dispute to submitted response in minutes — not days of confusion."*

**Closing line:**
> *"This works for every merchant on every Clover market — same product, every currency, every language. This is the app that belongs in the Clover App Market."*

---

## 📋 SUBMISSION CHECKLIST

- [ ] GitHub/Gitlab repo — public or shared with judges
- [ ] Demo video — 2 min max, all 3 screens
- [ ] APK installable on emulator or Dev Kit
- [ ] BUIDL submitted on DoraHacks before deadline
- [ ] Fiserv track selected

---

## 💡 STRATEGIC NOTES

**Why SALES → SETTLEMENTS → DEPOSITS beats simple delta matching:**
Simple reconciliation asks "did the amount match?" Three-layer reconciliation asks three distinct questions at three distinct points in the money flow. A fee discrepancy in SETTLEMENTS that flows through correctly to DEPOSITS is invisible to simple matching. A missing bank deposit in DEPOSITS has nothing to do with the transaction record. The three layers catch fundamentally different classes of error — and merchants lose money at all three.

**Why the demo database is split across three sources:**
The SALES layer hits the real Clover Sandbox API — the judges can verify the `orderId` and `paymentId` values in their own dashboard. The SETTLEMENTS and DEPOSITS layers use local JSON because in production those data sources also don't flow through the public Clover API — they come from Fiserv's SFTP or a separate portal. The demo accurately reflects the production architecture.

**Why honest ACCEPT recommendations are a feature:**
When the AI tells a merchant "your win probability is NONE — accept the chargeback now to avoid paying the $35 dispute fee on top of losing" — that honesty is the product. An advisor that only tells you to fight is not an advisor. Merchants will trust Clever precisely because it tells them the truth.
