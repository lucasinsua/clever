package com.clever.ui.dispute

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.clever.R
import com.clever.data.model.*
import com.clever.databinding.ActivityDisputeBinding
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DisputeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDisputeBinding
    private val viewModel: DisputeViewModel by viewModels()
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.US)

    // File picker for evidence upload
    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { handleFileSelected(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDisputeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val chargebackId = intent.getStringExtra("chargeback_id") ?: return

        setupRecyclerViews()
        setupButtons()
        observeViewModel()

        viewModel.loadCase(this, chargebackId)
    }

    private fun setupRecyclerViews() {
        binding.rvEvidence.layoutManager = LinearLayoutManager(this)
        binding.rvChat.layoutManager = LinearLayoutManager(this)
        binding.rvUploadedEvidence.layoutManager = LinearLayoutManager(this)
    }

    private fun setupButtons() {
        // Build evidence
        binding.btnBuildEvidence.setOnClickListener {
            viewModel.buildEvidenceChecklist()
            binding.cardEvidence.visibility = View.VISIBLE
        }

        // Upload file
        binding.btnUploadFile.setOnClickListener {
            filePickerLauncher.launch("*/*")
        }

        // Ask question - show Q&A card
        binding.btnAskQuestion.setOnClickListener {
            binding.cardQA.visibility = View.VISIBLE
        }

        // Send chat message
        binding.btnSend.setOnClickListener {
            val question = binding.etQuestion.text?.toString()?.trim() ?: return@setOnClickListener
            if (question.isNotEmpty()) {
                viewModel.sendMessage(question)
                binding.etQuestion.text?.clear()
            }
        }

        // Draft letter
        binding.btnDraftLetter.setOnClickListener {
            viewModel.draftLetter()
            binding.cardLetter.visibility = View.VISIBLE
        }

        // Copy letter
        binding.btnCopy.setOnClickListener {
            val letter = binding.tvLetter.text?.toString() ?: return@setOnClickListener
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Dispute Letter", letter))
            Snackbar.make(binding.root, "Letter copied to clipboard", Snackbar.LENGTH_SHORT).show()
        }

        // Share via email
        binding.btnShareEmail.setOnClickListener {
            val letter = binding.tvLetter.text?.toString() ?: return@setOnClickListener
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Chargeback Dispute Response")
                putExtra(Intent.EXTRA_TEXT, letter)
            }
            startActivity(Intent.createChooser(intent, "Share letter via"))
        }
    }

    private fun handleFileSelected(uri: Uri) {
        val fileName = getFileName(uri) ?: "uploaded_file"
        val description = binding.etUploadDescription.text?.toString()?.trim()
            ?: "Additional evidence"

        viewModel.addUploadedEvidence(
            UploadedEvidence(
                fileName = fileName,
                filePath = uri.toString(),
                description = description
            )
        )

        binding.etUploadDescription.text?.clear()
        Snackbar.make(binding.root, "Evidence uploaded: $fileName", Snackbar.LENGTH_SHORT).show()
    }

    private fun getFileName(uri: Uri): String? {
        var name: String? = null
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = cursor.getString(idx)
            }
        }
        return name
    }

    private fun observeViewModel() {
        viewModel.chargebackCase.observe(this) { case ->
            displayCaseHeader(case)
            displayTransactionDetails(case)
        }

        viewModel.triage.observe(this) { triage ->
            displayTriage(triage)
        }

        viewModel.evidenceList.observe(this) { items ->
            displayEvidence(items)
        }

        viewModel.chatHistory.observe(this) { messages ->
            displayChat(messages)
        }

        viewModel.letter.observe(this) { letter ->
            binding.progressLetter.visibility = View.GONE
            binding.tvLetter.text = letter
        }

        viewModel.uploadedEvidence.observe(this) { uploads ->
            displayUploadedEvidence(uploads)
        }

        viewModel.loading.observe(this) { loading ->
            binding.progressTriage.visibility = if (loading) View.VISIBLE else View.GONE
        }
    }

    private fun displayCaseHeader(case: ChargebackCase) {
        supportActionBar?.title = "Dispute ${case.id}"

        binding.tvReasonCode.text = "${case.reasonCode} \u2014 ${case.reasonDescription}"
        binding.tvDisputeAmount.text = "$${String.format("%.2f", case.amount / 100.0)}"
        binding.tvDaysRemaining.text = "\u23f1\ufe0f ${case.daysRemaining} days"

        // Progress: based on days used vs total window (45 days)
        val totalWindow = 45
        val daysUsed = totalWindow - case.daysRemaining
        binding.progressDeadline.max = totalWindow
        binding.progressDeadline.progress = daysUsed
    }

    private fun displayTransactionDetails(case: ChargebackCase) {
        binding.tvTxPaymentId.text = "Payment ID: ${case.cloverPaymentId}"
        binding.tvTxCardInfo.text = "Card: ****${case.cardLast4 ?: "N/A"}"
        binding.tvTxNetwork.text = "Network: ${case.cardNetwork ?: "N/A"}"
        binding.tvTxMerchantId.text = "Merchant ID: ${case.merchantId ?: "N/A"}"
        binding.tvTxDate.text = "Date: ${case.transactionDate?.let { dateFormat.format(Date(it)) } ?: "N/A"}"
        binding.tvTxLocation.text = "Location: ${case.location ?: "N/A"}"
    }

    private fun displayTriage(triage: DisputeTriage) {
        binding.progressTriage.visibility = View.GONE

        val (probText, probColor) = when (triage.winProbability) {
            WinProbability.HIGH -> "\ud83d\udfe2 HIGH" to getColor(R.color.status_success)
            WinProbability.MEDIUM -> "\ud83d\udfe0 MEDIUM" to getColor(R.color.status_warning)
            WinProbability.LOW -> "\ud83d\udfe1 LOW" to getColor(R.color.status_warning)
            WinProbability.NONE -> "\ud83d\udd34 NONE" to getColor(R.color.status_error)
        }
        binding.tvWinProbability.text = probText
        binding.tvWinProbability.setTextColor(probColor)

        binding.tvTriageExplanation.text = "\"${triage.winProbabilityExplanation}\""
        binding.tvStrategy.text = "Recommended: ${triage.strategy.name}"
        binding.tvNext48.text = triage.next48Hours
    }

    private fun displayEvidence(items: List<EvidenceItem>) {
        val gathered = items.count { it.gathered }
        binding.tvEvidenceCount.text = "$gathered / ${items.size}"

        binding.rvEvidence.adapter = EvidenceAdapter(items) { item, checked ->
            viewModel.updateEvidenceGathered(item, checked)
        }
    }

    private fun displayChat(messages: List<ConversationMessage>) {
        binding.rvChat.adapter = ChatAdapter(messages)
        if (messages.isNotEmpty()) {
            binding.rvChat.scrollToPosition(messages.size - 1)
        }
    }

    private fun displayUploadedEvidence(uploads: List<UploadedEvidence>) {
        binding.rvUploadedEvidence.adapter = UploadedEvidenceAdapter(uploads) { upload ->
            viewModel.removeUploadedEvidence(upload)
        }
    }
}
