package com.merakharch.app.util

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

object Formatters {
    private val indianLocale = Locale("en", "IN")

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

    fun formatDateTime(millis: Long, isHindi: Boolean = true): String {
        if (millis <= 0L) return if (isHindi) "अभी तक नहीं" else "Not yet"
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int, isHindi: Boolean): String {
        val list = if (isHindi) hindiMonths else englishMonths
        val name = list.getOrElse(monthZeroBased) { "" }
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
}
