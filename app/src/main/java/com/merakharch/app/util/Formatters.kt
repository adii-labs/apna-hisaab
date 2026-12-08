package com.merakharch.app.util

import java.text.DecimalFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {
    private val indianLocale = Locale("en", "IN")

    fun formatRupee(amount: Double): String {
        val absVal = kotlin.math.abs(amount)
        val nf = NumberFormat.getNumberInstance(indianLocale) as DecimalFormat
        nf.applyPattern(if (absVal % 1.0 == 0.0) "#,##,##0" else "#,##,##0.00")
        val prefix = if (amount < 0) "-₹" else "₹"
        return "$prefix${nf.format(absVal)}"
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yy", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "अभी तक नहीं"
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun isInCurrentMonth(millis: Long): Boolean {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = millis }
        return now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.MONTH) == target.get(Calendar.MONTH)
    }

    fun isInLastMonth(millis: Long): Boolean {
        val lastMonth = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }
        val target = Calendar.getInstance().apply { timeInMillis = millis }
        return lastMonth.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            lastMonth.get(Calendar.MONTH) == target.get(Calendar.MONTH)
    }

    val expenseCategories = listOf(
        "खाना-पीना",
        "किराना / राशन",
        "यात्रा / पेट्रोल",
        "बिल / रिचार्ज",
        "किराया",
        "शॉपिंग",
        "दवाई / सेहत",
        "उधार दिया",
        "अन्य"
    )

    val incomeCategories = listOf(
        "पैसा मिला",
        "सैलरी / कमाई",
        "उधार वापसी",
        "गिफ्ट / बोनस",
        "बिजनेस",
        "अन्य"
    )
}
