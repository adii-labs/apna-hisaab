package com.merakharch.app.util

import java.text.DecimalFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {
    private val indianLocale = Locale("en", "IN")

    private val hindiMonths = listOf(
        "जनवरी", "फरवरी", "मार्च", "अप्रैल", "मई", "जून",
        "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर"
    )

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

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val name = hindiMonths.getOrElse(monthZeroBased) { "" }
        return "$name $year"
    }

    fun isSameMonth(millis: Long, year: Int, monthZeroBased: Int): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased
    }

    fun isSameDay(millis1: Long, millis2: Long): Boolean {
        val c1 = Calendar.getInstance().apply { timeInMillis = millis1 }
        val c2 = Calendar.getInstance().apply { timeInMillis = millis2 }
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
    }

    fun isInCurrentMonth(millis: Long): Boolean {
        val now = Calendar.getInstance()
        return isSameMonth(millis, now.get(Calendar.YEAR), now.get(Calendar.MONTH))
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
