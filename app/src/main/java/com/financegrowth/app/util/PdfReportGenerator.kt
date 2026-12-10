package com.financegrowth.app.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.financegrowth.app.data.TransactionEntity
import com.financegrowth.app.data.TxType
import java.io.File
import java.io.FileOutputStream

object PdfReportGenerator {

    fun generateReport(
        context: Context,
        transactions: List<TransactionEntity>,
        filterLabel: String,
        isHindi: Boolean
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val outFile = File(reportsDir, "FinanceGrowth_Report_${System.currentTimeMillis()}.pdf")

        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val pdf = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas
        var y = 48f

        val brandBlue = Color.parseColor("#0B5FFF")
        val titlePaint = Paint().apply {
            color = brandBlue
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 10f
            isAntiAlias = true
        }
        val boxBgPaint = Paint().apply {
            color = Color.parseColor("#EFF6FF")
            style = Paint.Style.FILL
        }
        val boxBorderPaint = Paint().apply {
            color = Color.parseColor("#BFDBFE")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val headerBgPaint = Paint().apply {
            color = brandBlue
            style = Paint.Style.FILL
        }
        val headerTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val rowTextPaint = Paint().apply {
            color = Color.parseColor("#111827")
            textSize = 9f
            isAntiAlias = true
        }
        val incomePaint = Paint(rowTextPaint).apply {
            color = Color.parseColor("#15803D")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val expensePaint = Paint(rowTextPaint).apply {
            color = Color.parseColor("#DC2626")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val transferPaint = Paint(rowTextPaint).apply {
            color = Color.parseColor("#1D4ED8")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val udhaarPaint = Paint(rowTextPaint).apply {
            color = Color.parseColor("#7C3AED")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 0.8f
        }

        val totalIncome = transactions.filter { it.type == TxType.INCOME }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
        val net = totalIncome - totalExpense

        canvas.drawText(
            if (isHindi) "Finance Growth - हिसाब रिपोर्ट" else "Finance Growth - Financial Report",
            margin, y, titlePaint
        )
        y += 18f
        canvas.drawText(
            if (isHindi) "फ़िल्टर: $filterLabel   |   तारीख: ${Formatters.formatDate(System.currentTimeMillis())}"
            else "Filter: $filterLabel   |   Generated: ${Formatters.formatDate(System.currentTimeMillis())}",
            margin, y, subtitlePaint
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

        canvas.drawText(if (isHindi) "कुल आया" else "Total Income", margin + 12f, y + 18f, labelP)
        valP.color = Color.parseColor("#15803D")
        canvas.drawText(Formatters.formatRupee(totalIncome), margin + 12f, y + 38f, valP)

        canvas.drawText(if (isHindi) "कुल खर्च" else "Total Expense", margin + colW + 12f, y + 18f, labelP)
        valP.color = Color.parseColor("#DC2626")
        canvas.drawText(Formatters.formatRupee(totalExpense), margin + colW + 12f, y + 38f, valP)

        canvas.drawText(if (isHindi) "नेट बचत" else "Net Savings", margin + 2 * colW + 12f, y + 18f, labelP)
        valP.color = brandBlue
        canvas.drawText(Formatters.formatRupee(net), margin + 2 * colW + 12f, y + 38f, valP)

        y = boxBottom + 18f

        fun drawTableHeader() {
            canvas.drawRect(margin, y, pageWidth - margin, y + 22f, headerBgPaint)
            canvas.drawText(if (isHindi) "तारीख" else "Date", margin + 6f, y + 15f, headerTextPaint)
            canvas.drawText(if (isHindi) "विवरण / श्रेणी" else "Title / Category", margin + 66f, y + 15f, headerTextPaint)
            canvas.drawText(if (isHindi) "सोर्स" else "Source", margin + 280f, y + 15f, headerTextPaint)
            canvas.drawText(if (isHindi) "प्रकार" else "Type", margin + 402f, y + 15f, headerTextPaint)
            val rightHeader = Paint(headerTextPaint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(if (isHindi) "राशि" else "Amount", pageWidth - margin - 6f, y + 15f, rightHeader)
            y += 28f
        }

        drawTableHeader()

        for (tx in transactions) {
            if (y > pageHeight - 54f) {
                canvas.drawText(if (isHindi) "पृष्ठ $pageNum" else "Page $pageNum", pageWidth - margin - 40f, pageHeight - 20f, subtitlePaint)
                pdf.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = 42f
                drawTableHeader()
            }

            val dateStr = Formatters.formatShortDate(tx.dateMillis)
            val titleText = tx.title.ifBlank { Formatters.categoryMetaFor(tx.category).label(isHindi) }.take(30)
            val sourceText = if (tx.type == TxType.TRANSFER) {
                "${tx.sourceName} → ${tx.toSourceName}".take(20)
            } else {
                tx.sourceName.take(20)
            }

            val (typeText, amtText, amtPaint) = when (tx.type) {
                TxType.INCOME -> Triple(if (isHindi) "आया" else "Income", "+${Formatters.formatRupee(tx.amount)}", incomePaint)
                TxType.TRANSFER -> Triple(if (isHindi) "ट्रांसफर" else "Transfer", "⇄ ${Formatters.formatRupee(tx.amount)}", transferPaint)
                TxType.UDHAAR_IN -> Triple(if (isHindi) "उधार" else "Udhaar", "+${Formatters.formatRupee(tx.amount)}", udhaarPaint)
                TxType.UDHAAR_OUT -> Triple(if (isHindi) "उधार" else "Udhaar", "-${Formatters.formatRupee(tx.amount)}", udhaarPaint)
                else -> Triple(if (isHindi) "खर्च" else "Expense", "-${Formatters.formatRupee(tx.amount)}", expensePaint)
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

        canvas.drawText(if (isHindi) "पृष्ठ $pageNum" else "Page $pageNum", pageWidth - margin - 40f, pageHeight - 20f, subtitlePaint)
        pdf.finishPage(page)

        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()
        return outFile
    }
}
