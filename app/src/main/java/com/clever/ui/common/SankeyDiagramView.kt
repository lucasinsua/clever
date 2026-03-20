package com.clever.ui.common

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.clever.data.model.SankeyFlowData

/**
 * Custom Sankey diagram that visualizes the end-to-end reconciliation flow:
 * Authorizations → Sales → (Refunds/Chargebacks branch off) → Net Sales → (Fees branch off)
 * → Settlements → Deposits
 *
 * The width of each band is proportional to the amount at that step.
 */
class SankeyDiagramView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var flowData: SankeyFlowData? = null
    private var currency: String = "USD"

    // Colors for each flow segment
    private val colorAuth = Color.parseColor("#1E88E5")        // Blue
    private val colorSales = Color.parseColor("#43A047")       // Green
    private val colorRefunds = Color.parseColor("#FB8C00")     // Orange
    private val colorChargebacks = Color.parseColor("#E53935") // Red
    private val colorNetSales = Color.parseColor("#00897B")    // Teal
    private val colorFees = Color.parseColor("#8E24AA")        // Purple
    private val colorSettlements = Color.parseColor("#3949AB") // Indigo
    private val colorDeposits = Color.parseColor("#00695C")    // Dark Teal
    private val colorUnreconciled = Color.parseColor("#D32F2F")// Dark Red

    private val flowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#212121")
        textSize = 32f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#424242")
        textSize = 28f
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun setData(data: SankeyFlowData, currencyCode: String = "USD") {
        this.flowData = data
        this.currency = currencyCode
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = (width * 0.75f).toInt().coerceAtLeast(500)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val data = flowData ?: return
        if (data.authorizations <= 0) return

        val w = width.toFloat()
        val h = height.toFloat()
        val padding = 40f
        val nodeWidth = 8f

        // Calculate column positions (7 columns)
        val cols = 7
        val colSpacing = (w - 2 * padding - nodeWidth) / (cols - 1)
        val colX = (0 until cols).map { padding + it * colSpacing }

        // Scale factor: max band height relative to available height
        val maxAmount = data.authorizations.toFloat()
        val bandArea = h - padding * 4  // available vertical space for bands
        val scale = bandArea / maxAmount

        // Node positions: each node has a vertical center and the band extends proportionally
        val nodeTop = padding * 2

        // === Draw flow bands (curved paths) ===

        // 1. Authorizations → Sales (full amount)
        drawFlowBand(canvas, colX[0], colX[1], nodeTop, nodeTop,
            data.authorizations * scale, data.sales * scale, colorAuth, 80)

        // 2. Sales → splits into: Refunds (branch up), Chargebacks (branch down), Net Sales (straight)
        val salesBandHeight = data.sales * scale
        val refundBandHeight = data.refunds * scale
        val chargebackBandHeight = data.chargebacks * scale
        val netSalesBandHeight = data.netSales * scale

        // Net Sales flow (main trunk)
        val netSalesTop = nodeTop + (salesBandHeight - netSalesBandHeight) / 2
        drawFlowBand(canvas, colX[1], colX[3], nodeTop + refundBandHeight,
            nodeTop, netSalesBandHeight, netSalesBandHeight, colorNetSales, 60)

        // Refunds branch (goes up-right)
        if (data.refunds > 0) {
            drawFlowBand(canvas, colX[1], colX[2], nodeTop,
                nodeTop + netSalesBandHeight + chargebackBandHeight + 20,
                refundBandHeight, refundBandHeight, colorRefunds, 80)
        }

        // Chargebacks branch (goes down-right)
        if (data.chargebacks > 0) {
            drawFlowBand(canvas, colX[1], colX[2],
                nodeTop + refundBandHeight + netSalesBandHeight,
                nodeTop + netSalesBandHeight + chargebackBandHeight + refundBandHeight + 30,
                chargebackBandHeight, chargebackBandHeight, colorChargebacks, 80)
        }

        // 3. Net Sales → Fees branch off + Settlements
        val feesBandHeight = data.fees * scale
        val settlementsBandHeight = data.settlements * scale

        // Settlements flow
        drawFlowBand(canvas, colX[3], colX[5], nodeTop + feesBandHeight,
            nodeTop, settlementsBandHeight, settlementsBandHeight, colorSettlements, 60)

        // Fees branch
        if (data.fees > 0) {
            drawFlowBand(canvas, colX[3], colX[4], nodeTop,
                nodeTop + settlementsBandHeight + 20,
                feesBandHeight, feesBandHeight, colorFees, 80)
        }

        // 4. Settlements → Deposits
        val depositsBandHeight = data.deposits * scale
        drawFlowBand(canvas, colX[5], colX[6], nodeTop, nodeTop,
            settlementsBandHeight, depositsBandHeight, colorDeposits, 60)

        // Unreconciled (if settlements > deposits)
        if (data.unreconciledAmount > 0) {
            val unrecBandHeight = data.unreconciledAmount * scale
            drawFlowBand(canvas, colX[5], colX[6],
                nodeTop + depositsBandHeight,
                nodeTop + depositsBandHeight + 10,
                unrecBandHeight, unrecBandHeight, colorUnreconciled, 100)
        }

        // === Draw node labels ===
        val labels = listOf(
            Triple("AUTH", formatAmount(data.authorizations), colorAuth),
            Triple("SALES", formatAmount(data.sales), colorSales),
            Triple("REFUNDS", formatAmount(data.refunds), colorRefunds),
            Triple("NET SALES", formatAmount(data.netSales), colorNetSales),
            Triple("FEES", formatAmount(data.fees), colorFees),
            Triple("SETTLED", formatAmount(data.settlements), colorSettlements),
            Triple("DEPOSITS", formatAmount(data.deposits), colorDeposits)
        )

        val labelPositions = listOf(
            colX[0], colX[1], colX[2], colX[3], colX[4], colX[5], colX[6]
        )

        labels.forEachIndexed { index, (label, amount, color) ->
            val x = labelPositions[index]

            // Draw node bar
            nodePaint.color = color
            canvas.drawRoundRect(
                x - nodeWidth / 2, nodeTop - 10,
                x + nodeWidth / 2, nodeTop + maxOf(salesBandHeight, 40f) + 10,
                4f, 4f, nodePaint
            )

            // Draw label above
            textPaint.textSize = if (w > 800) 28f else 20f
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(label, x, nodeTop - 30, textPaint)

            // Draw amount below the node
            amountPaint.textSize = if (w > 800) 24f else 18f
            amountPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(amount, x, h - padding, amountPaint)
        }

        // Draw chargebacks label if present
        if (data.chargebacks > 0) {
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = 20f
            val cbY = nodeTop + netSalesBandHeight + chargebackBandHeight + refundBandHeight + 50
            canvas.drawText("CB: ${formatAmount(data.chargebacks)}", colX[2] - 30, cbY, textPaint)
        }

        // Unreconciled label
        if (data.unreconciledAmount > 0) {
            amountPaint.color = colorUnreconciled
            amountPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(
                "UNRECONCILED: ${formatAmount(data.unreconciledAmount)}",
                colX[6], h - padding + 30, amountPaint
            )
            amountPaint.color = Color.parseColor("#424242")
        }
    }

    private fun drawFlowBand(
        canvas: Canvas,
        startX: Float, endX: Float,
        startY: Float, endY: Float,
        startHeight: Float, endHeight: Float,
        color: Int, alpha: Int
    ) {
        if (startHeight <= 0 && endHeight <= 0) return

        val path = Path()
        val midX = (startX + endX) / 2

        // Top edge
        path.moveTo(startX, startY)
        path.cubicTo(midX, startY, midX, endY, endX, endY)

        // Bottom edge (reverse)
        path.lineTo(endX, endY + endHeight)
        path.cubicTo(midX, endY + endHeight, midX, startY + startHeight, startX, startY + startHeight)
        path.close()

        flowPaint.color = color
        flowPaint.alpha = alpha
        canvas.drawPath(path, flowPaint)
    }

    private fun formatAmount(cents: Long): String {
        val dollars = cents / 100.0
        return if (dollars >= 1000) {
            "$${String.format("%.1f", dollars / 1000)}K"
        } else {
            "$${String.format("%.0f", dollars)}"
        }
    }
}
