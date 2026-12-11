package com.financegrowth.app.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.DecimalFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CategoryMeta(
    val id: String,
    val labelEn: String,
    val labelHi: String,
    val icon: ImageVector,
    val color: Color
) {
    fun label(isHindi: Boolean): String = if (isHindi) labelHi else labelEn
}

enum class DueStatus {
    NONE, UPCOMING, DUE_TOMORROW, DUE_TODAY, OVERDUE
}

object Formatters {
    private val indianLocale = Locale("en", "IN")
    private const val ONE_DAY_MS = 24L * 60L * 60L * 1000L

    private val hindiMonths = listOf(
        "जनवरी", "फरवरी", "मार्च", "अप्रैल", "मई", "जून",
        "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर"
    )
    private val englishMonths = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    val expenseCategoryList = listOf(
        CategoryMeta("Food", "Food", "खाना", Icons.Default.Restaurant, Color(0xFFF59E0B)),
        CategoryMeta("Groceries", "Groceries", "किराना", Icons.Default.ShoppingCart, Color(0xFF10B981)),
        CategoryMeta("Travel", "Travel", "यात्रा", Icons.Default.DirectionsCar, Color(0xFF3B82F6)),
        CategoryMeta("Bills", "Bills", "बिल", Icons.Default.Receipt, Color(0xFF8B5CF6)),
        CategoryMeta("Rent", "Rent", "किराया", Icons.Default.Home, Color(0xFFEF4444)),
        CategoryMeta("Shopping", "Shopping", "शॉपिंग", Icons.Default.ShoppingBag, Color(0xFFEC4899)),
        CategoryMeta("Health", "Health", "दवाई", Icons.Default.LocalHospital, Color(0xFF14B8A6)),
        CategoryMeta("Other", "Other", "अन्य", Icons.Default.MoreHoriz, Color(0xFF64748B))
    )

    val incomeCategoryList = listOf(
        CategoryMeta("Salary", "Salary", "सैलरी", Icons.Default.Work, Color(0xFF16A34A)),
        CategoryMeta("Received", "Received", "पैसा मिला", Icons.Default.AccountBalanceWallet, Color(0xFF2563EB)),
        CategoryMeta("Bonus", "Gift / Bonus", "गिफ्ट / बोनस", Icons.Default.CardGiftcard, Color(0xFFF59E0B)),
        CategoryMeta("Other", "Other", "अन्य", Icons.Default.MoreHoriz, Color(0xFF64748B))
    )

    fun categoryMetaFor(savedCategory: String): CategoryMeta {
        val all = expenseCategoryList + incomeCategoryList
        return all.firstOrNull {
            it.id.equals(savedCategory, ignoreCase = true) ||
                it.labelEn.equals(savedCategory, ignoreCase = true) ||
                it.labelHi == savedCategory ||
                savedCategory.contains(it.labelHi)
        } ?: expenseCategoryList.last()
    }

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

    fun formatMonthShort(monthZeroBased: Int, isHindi: Boolean): String {
        val list = if (isHindi) hindiMonths else englishMonths
        return list.getOrElse(monthZeroBased) { "" }
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int, isHindi: Boolean): String {
        return "${formatMonthShort(monthZeroBased, isHindi)} $year"
    }

    fun formatMonthYearFromMillis(millis: Long, isHindi: Boolean): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return formatMonthYear(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), isHindi)
    }

    fun yearMonthKey(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}"
    }

    fun makeYearMonthKey(year: Int, monthZeroBased: Int): String = "$year-$monthZeroBased"

    fun startOfDayMillis(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDayMillis(millis: Long): Long = startOfDayMillis(millis) + ONE_DAY_MS - 1L

    fun isSameDay(millis1: Long, millis2: Long): Boolean {
        return startOfDayMillis(millis1) == startOfDayMillis(millis2)
    }

    fun isToday(millis: Long): Boolean {
        return isSameDay(millis, System.currentTimeMillis())
    }

    fun isInCurrentMonth(millis: Long): Boolean {
        val now = Calendar.getInstance()
        return yearMonthKey(millis) == makeYearMonthKey(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
    }

    /**
     * Evaluates simple addition expressions like "45+120+35" -> 200.0 for quick shop entries.
     */
    fun evalPlusExpression(raw: String): Double? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split("+")
        var total = 0.0
        var hasAny = false
        for (p in parts) {
            val s = p.trim()
            if (s.isEmpty()) continue
            val v = s.toDoubleOrNull() ?: return null
            total += v
            hasAny = true
        }
        return if (hasAny) total else null
    }

    /**
     * Smart due-date evaluation that avoids false panic on short 2-3 day loans.
     */
    fun evaluateDueStatus(loanDateMillis: Long, dueDateMillis: Long?): DueStatus {
        if (dueDateMillis == null) return DueStatus.NONE
        val todayStart = startOfDayMillis(System.currentTimeMillis())
        val dueStart = startOfDayMillis(dueDateMillis)
        val loanStart = startOfDayMillis(loanDateMillis)
        val totalSpanDays = ((dueStart - loanStart) / ONE_DAY_MS).coerceAtLeast(0L)
        val daysLeft = (dueStart - todayStart) / ONE_DAY_MS

        return when {
            daysLeft < 0L -> DueStatus.OVERDUE
            daysLeft == 0L -> DueStatus.DUE_TODAY
            daysLeft == 1L && totalSpanDays >= 3L -> DueStatus.DUE_TOMORROW
            else -> DueStatus.UPCOMING
        }
    }
}
