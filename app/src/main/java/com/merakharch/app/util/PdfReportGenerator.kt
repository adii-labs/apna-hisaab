package com.merakharch.app.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.merakharch.app.data.TransactionEntity
import com.merakharch.app.data.TxType
import java.io.File
import java.io.FileOutputStream

object PdfReportGenerator {

    fun generateReport(
        context: Context,
        transactions: List<TransactionEntity>,
        filterLabel: String
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val outFile = File(reportsDir, "MeraKharch_Report_${System.currentTimeMillis()}.pdf")

        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val pdf = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas
        var y = 48f

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F766E")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 10.5f
            isAntiAlias = true
        }
        val boxBgPaint = Paint().apply {
            color = Color.parseColor("#F0FDFA")
            style = Paint.Style.FILL
        }
        val boxBorderPaint = Paint().apply {
            color = Color.parseColor("#99F6E4")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#0F766E")
            style = Paint.Style.FILL
        }
        val headerTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val rowTextPaint = Paint().apply {
            color = Color.parseColor("#1F2937")
            textSize = 9f
            isAntiAlias = true
        }
        val incomePaint = Paint(rowTextPaint).apply {
            color = Color.parseColor("#15803D")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val expensePaint = Paint(rowTextPaint).apply {
            color = Color.parseColor("#B91C1C")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val transferPaint = Paint(rowTextPaint).apply {
            color = Color.parseColor("#0369A1")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 0.8f
        }

        // Transfers do NOT count as income or expense
        val totalIncome = transactions.filter { it.type == TxType.INCOME }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
        val net = totalIncome - totalExpense

        canvas.drawText("मेरा खर्च - हिसाब रिपोर्ट", margin, y, titlePaint)
        y += 18f
        canvas.drawText(
            "फ़िल्टर: $filterLabel   |   रिपोर्ट तारीख: ${Formatters.formatDate(System.currentTimeMillis())}",
            margin,
            y,
            subtitlePaint
        )
        y += 16f

        val boxBottom = y + 52f
        canvas.drawRoundRect(margin, y, pageWidth - margin, boxBottom, 8f, 8f, boxBgPaint)
        canvas.drawRoundRect(margin, y, pageWidth - margin, boxBottom, 8f, 8f, boxBorderPaint)

        val labelP = Paint(subtitlePaint).apply { textSize = 9.5f }
        val valP = Paint(rowTextPaint).apply {
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val colW = (pageWidth - 2 * margin) / 3f

        canvas.drawText("कुल आया", margin + 12f, y + 18f, labelP)
        valP.color = Color.parseColor("#15803D")
        canvas.drawText(Formatters.formatRupee(totalIncome), margin + 12f, y + 38f, valP)

        canvas.drawText("कुल खर्च", margin + colW + 12f, y + 18f, labelP)
        valP.color = Color.parseColor("#B91C1C")
        canvas.drawText(Formatters.formatRupee(totalExpense), margin + colW + 12f, y + 38f, valP)

        canvas.drawText("नेट बचत", margin + 2 * colW + 12f, y + 18f, labelP)
        valP.color = Color.parseColor("#0F766E")
        canvas.drawText(Formatters.formatRupee(net), margin + 2 * colW + 12f, y + 38f, valP)

        y = boxBottom + 18f

        fun drawTableHeader() {
            canvas.drawRect(margin, y, pageWidth - margin, y + 22f, headerBgPaint)
            canvas.drawText("तारीख", margin + 6f, y + 15f, headerTextPaint)
            canvas.drawText("विवरण / श्रेणी", margin + 66f, y + 15f, headerTextPaint)
            canvas.drawText("सोर्स", margin + 280f, y + 15f, headerTextPaint)
            canvas.drawText("प्रकार", margin + 402f, y + 15f, headerTextPaint)
            val rightHeader = Paint(headerTextPaint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText("राशि", pageWidth - margin - 6f, y + 15f, rightHeader)
            y += 28f
        }

        drawTableHeader()

        for (tx in transactions) {
            if (y > pageHeight - 54f) {
                canvas.drawText("पृष्ठ $pageNum", pageWidth - margin - 40f, pageHeight - 20f, subtitlePaint)
                pdf.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = 42f
                drawTableHeader()
            }

            val dateStr = Formatters.formatShortDate(tx.dateMillis)
            val titleText = buildString {
                append(tx.title.ifBlank { tx.category })
                if (tx.type != TxType.TRANSFER && tx.title.isNotBlank() && tx.category.isNotBlank()) {
                    append(" (${tx.category})")
                }
            }.take(30)

            val sourceText = if (tx.type == TxType.TRANSFER) {
                "${tx.sourceName} → ${tx.toSourceName}".take(20)
            } else {
                tx.sourceName.take(20)
            }

            val (typeText, amtText, amtPaint) = when (tx.type) {
                TxType.INCOME -> Triple("आया", "+${Formatters.formatRupee(tx.amount)}", incomePaint)
                TxType.TRANSFER -> Triple("ट्रांसफर", "⇄ ${Formatters.formatRupee(tx.amount)}", transferPaint)
                else -> Triple("खर्च", "-${Formatters.formatRupee(tx.amount)}", expensePaint)
            }

            canvas.drawText(dateStr, margin + 6f, y, rowTextPaint)
            canvas.drawText(titleText, margin + 66f, y, rowTextPaint)
            canvas.drawText(sourceText, margin + 280f, y, rowTextPaint)
            canvas.drawText(typeText, margin + 402f, y, rowTextPaint)
            canvas.drawText(amtText, pageWidth - margin - 6f, y, amtPaint)

            y += 7f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 16f
        }

        canvas.drawText("पृष्ठ $pageNum", pageWidth - margin - 40f, pageHeight - 20f, subtitlePaint)
        pdf.finishPage(page)

        FileOutputStream(outFile).use { fos ->
            pdf.writeTo(fos)
        }
        pdf.close()
        return outFile
    }
}
