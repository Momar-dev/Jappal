package com.example.data.service

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.core.DateFormatter
import com.example.core.FcfaFormatter
import com.example.data.local.AssociationEntity
import com.example.domain.model.PaymentDetail
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import java.io.File
import java.io.FileOutputStream

class PdfReceiptGenerator(private val context: Context) {

    fun generateReceipt(
        association: AssociationEntity,
        payment: PaymentDetail,
        receiptNumber: String
    ): File {
        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val safeName = receiptNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "recu_$safeName.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val navy = Color.parseColor("#102A43")
        val blue = Color.parseColor("#164E78")
        val gold = Color.parseColor("#E5B93F")
        val green = Color.parseColor("#16A36A")
        val amber = Color.parseColor("#D97706")
        val red = Color.parseColor("#DC3545")
        val lightBg = Color.parseColor("#F5F7FA")
        val mutedText = Color.parseColor("#52657A")
        val darkText = Color.parseColor("#102A43")

        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

        val headerPaint = Paint().apply { color = navy }
        canvas.drawRect(0f, 0f, 595f, 150f, headerPaint)

        val goldBar = Paint().apply { color = gold }
        canvas.drawRect(0f, 150f, 595f, 156f, goldBar)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(association.name.uppercase(), 40f, 64f, titlePaint)

        val subPaint = Paint().apply {
            color = Color.parseColor("#D4E1EC")
            textSize = 12f
            isAntiAlias = true
        }
        canvas.drawText("JÀPPALE — Gestion Associative", 40f, 88f, subPaint)
        val contactLine = listOf(association.phone, association.email, association.address)
            .filter { it.isNotBlank() }
            .joinToString("  •  ")
        if (contactLine.isNotBlank()) {
            canvas.drawText(contactLine.take(78), 40f, 110f, subPaint)
        }

        val docTitlePaint = Paint().apply {
            color = gold
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawText("REÇU DE PAIEMENT", 555f, 64f, docTitlePaint)
        val numPaint = Paint().apply {
            color = Color.WHITE
            textSize = 12f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawText("N° $receiptNumber", 555f, 86f, numPaint)

        val statusColor = when (payment.status) {
            PaymentStatus.CONFIRMED -> green
            PaymentStatus.PENDING_VERIFICATION -> amber
            PaymentStatus.CANCELLED -> red
        }
        val statusLabel = when (payment.status) {
            PaymentStatus.CONFIRMED -> "PAIEMENT CONFIRMÉ"
            PaymentStatus.PENDING_VERIFICATION -> "EN ATTENTE DE VÉRIFICATION"
            PaymentStatus.CANCELLED -> "PAIEMENT ANNULÉ"
        }

        val badgePaint = Paint().apply {
            color = statusColor
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(40f, 186f, 275f, 218f), 10f, 10f, badgePaint)
        val badgeTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(statusLabel, 56f, 206f, badgeTextPaint)

        val amountCard = Paint().apply {
            color = lightBg
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(40f, 240f, 555f, 332f), 12f, 12f, amountCard)
        val amountBorder = Paint().apply {
            color = blue
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(40f, 240f, 555f, 332f), 12f, 12f, amountBorder)

        val labelPaint = Paint().apply {
            color = mutedText
            textSize = 12f
            isAntiAlias = true
        }
        val amountPaint = Paint().apply {
            color = navy
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("MONTANT PAYÉ", 64f, 270f, labelPaint)
        canvas.drawText(FcfaFormatter.format(payment.amountXof), 64f, 310f, amountPaint)

        val methodLabel = when (payment.method) {
            PaymentMethod.CASH -> "Espèces"
            PaymentMethod.WAVE -> "Wave"
            PaymentMethod.ORANGE_MONEY -> "Orange Money"
            PaymentMethod.BANK_TRANSFER -> "Virement bancaire"
            PaymentMethod.OTHER -> "Autre"
        }

        val rows = listOf(
            "Membre" to "${payment.memberName} (${payment.memberNumber})",
            "Téléphone" to payment.memberPhone,
            "Cotisation" to payment.contributionName,
            "Mode de paiement" to methodLabel,
            "Date du paiement" to DateFormatter.formatDateTime(payment.paymentDate),
            "Référence" to payment.transactionReference.ifBlank { "Non renseignée" },
            "Enregistré par" to payment.recordedByName,
            "Validé par" to (payment.verifiedByName ?: "En attente"),
            "Description" to payment.description.ifBlank { "—" }
        )

        var y = 378f
        val valuePaint = Paint().apply {
            color = darkText
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E3E9F0")
            strokeWidth = 1f
        }

        rows.forEach { (key, value) ->
            canvas.drawText(key, 48f, y, labelPaint)
            canvas.drawText(value.take(48), 220f, y, valuePaint)
            canvas.drawLine(40f, y + 14f, 555f, y + 14f, dividerPaint)
            y += 40f
        }

        if (payment.cancellationReason.isNotBlank()) {
            val warnPaint = Paint().apply {
                color = red
                textSize = 11.5f
                isAntiAlias = true
            }
            canvas.drawText("Motif d'annulation : ${payment.cancellationReason.take(65)}", 48f, y + 16f, warnPaint)
        }

        val footerPaint = Paint().apply {
            color = mutedText
            textSize = 10f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawLine(40f, 770f, 555f, 770f, dividerPaint)
        canvas.drawText(
            "Document généré par JÀPPALE • Ensemble, gérons mieux notre association.",
            297.5f,
            794f,
            footerPaint
        )
        canvas.drawText(
            "Émis le ${DateFormatter.formatDateTime(System.currentTimeMillis())}",
            297.5f,
            810f,
            footerPaint
        )

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generateSummaryReport(
        association: AssociationEntity,
        reportTitle: String,
        periodLabel: String,
        highlights: List<Pair<String, String>>,
        headers: List<String>,
        rows: List<List<String>>
    ): File {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val safeTitle = reportTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_")
        val file = File(dir, "rapport_${safeTitle}_${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageIndex = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex).create())
        var canvas = page.canvas

        val navy = Color.parseColor("#102A43")
        val gold = Color.parseColor("#E5B93F")
        val lightBg = Color.parseColor("#F5F7FA")
        val muted = Color.parseColor("#52657A")

        fun drawHeader() {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 110f, Paint().apply { color = navy })
            canvas.drawRect(0f, 110f, pageWidth.toFloat(), 115f, Paint().apply { color = gold })
            canvas.drawText(
                association.name.uppercase(),
                36f,
                46f,
                Paint().apply {
                    color = Color.WHITE
                    textSize = 20f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
            )
            canvas.drawText(
                "$reportTitle — $periodLabel",
                36f,
                74f,
                Paint().apply {
                    color = Color.parseColor("#DCE6F0")
                    textSize = 12f
                    isAntiAlias = true
                }
            )
            canvas.drawText(
                "Généré le ${DateFormatter.formatDateTime(System.currentTimeMillis())}",
                36f,
                94f,
                Paint().apply {
                    color = gold
                    textSize = 10f
                    isAntiAlias = true
                }
            )
        }

        drawHeader()
        var y = 140f

        if (highlights.isNotEmpty()) {
            val colWidth = (pageWidth - 72f) / 2f
            highlights.chunked(2).forEach { pair ->
                pair.forEachIndexed { idx, (label, value) ->
                    val left = 36f + idx * colWidth + if (idx == 1) 6f else 0f
                    val right = left + colWidth - 6f
                    canvas.drawRoundRect(
                        RectF(left, y, right, y + 52f),
                        8f,
                        8f,
                        Paint().apply { color = lightBg; isAntiAlias = true }
                    )
                    canvas.drawText(
                        label,
                        left + 12f,
                        y + 20f,
                        Paint().apply { color = muted; textSize = 10f; isAntiAlias = true }
                    )
                    canvas.drawText(
                        value,
                        left + 12f,
                        y + 40f,
                        Paint().apply {
                            color = navy
                            textSize = 14f
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            isAntiAlias = true
                        }
                    )
                }
                y += 62f
            }
            y += 12f
        }

        if (headers.isNotEmpty()) {
            val colSpan = (pageWidth - 72f) / headers.size.toFloat()

            fun drawTableHeader(topY: Float) {
                canvas.drawRect(36f, topY, pageWidth - 36f, topY + 26f, Paint().apply { color = navy })
                headers.forEachIndexed { idx, header ->
                    canvas.drawText(
                        header.take(18),
                        42f + idx * colSpan,
                        topY + 17f,
                        Paint().apply {
                            color = Color.WHITE
                            textSize = 9.5f
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            isAntiAlias = true
                        }
                    )
                }
            }

            drawTableHeader(y)
            y += 32f

            val rowTextPaint = Paint().apply {
                color = navy
                textSize = 9.5f
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#E3E9F0")
                strokeWidth = 0.8f
            }

            rows.forEachIndexed { rowIdx, row ->
                if (y > 785f) {
                    doc.finishPage(page)
                    pageIndex += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex).create())
                    canvas = page.canvas
                    drawHeader()
                    y = 140f
                    drawTableHeader(y)
                    y += 32f
                }
                if (rowIdx % 2 == 1) {
                    canvas.drawRect(36f, y - 13f, pageWidth - 36f, y + 9f, Paint().apply { color = lightBg })
                }
                row.forEachIndexed { idx, cell ->
                    canvas.drawText(cell.take(22), 42f + idx * colSpan, y, rowTextPaint)
                }
                canvas.drawLine(36f, y + 9f, pageWidth - 36f, y + 9f, linePaint)
                y += 22f
            }
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
