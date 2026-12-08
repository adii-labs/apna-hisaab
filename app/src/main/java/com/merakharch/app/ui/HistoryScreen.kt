package com.merakharch.app.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.merakharch.app.data.PaymentMode
import com.merakharch.app.data.TransactionEntity
import com.merakharch.app.data.TxType
import com.merakharch.app.ui.theme.ExpenseRed
import com.merakharch.app.ui.theme.IncomeGreen
import com.merakharch.app.util.Formatters
import com.merakharch.app.util.PdfReportGenerator

private enum class PeriodFilter(val label: String) {
    ALL("सभी समय"),
    THIS_MONTH("इस महीने"),
    LAST_MONTH("पिछला महीना")
}

private enum class TypeFilter(val label: String) {
    ALL("सभी"),
    INCOME("पैसा आया"),
    EXPENSE("खर्च"),
    CASH("नकद"),
    BANK_UPI("बैंक/UPI")
}

@Composable
fun HistoryScreen(
    transactions: List<TransactionEntity>,
    onTransactionClick: (TransactionEntity) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var periodFilter by remember { mutableStateOf(PeriodFilter.ALL) }
    var typeFilter by remember { mutableStateOf(TypeFilter.ALL) }

    val filtered = remember(transactions, searchQuery, periodFilter, typeFilter) {
        transactions.filter { tx ->
            val matchPeriod = when (periodFilter) {
                PeriodFilter.ALL -> true
                PeriodFilter.THIS_MONTH -> Formatters.isInCurrentMonth(tx.dateMillis)
                PeriodFilter.LAST_MONTH -> Formatters.isInLastMonth(tx.dateMillis)
            }
            val matchType = when (typeFilter) {
                TypeFilter.ALL -> true
                TypeFilter.INCOME -> tx.type == TxType.INCOME
                TypeFilter.EXPENSE -> tx.type == TxType.EXPENSE
                TypeFilter.CASH -> tx.paymentMode == PaymentMode.CASH
                TypeFilter.BANK_UPI -> tx.paymentMode == PaymentMode.BANK_UPI
            }
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.category.lowercase().contains(q) ||
                tx.note.lowercase().contains(q) ||
                Formatters.formatDate(tx.dateMillis).lowercase().contains(q)

            matchPeriod && matchType && matchQuery
        }
    }

    val filteredIncome = filtered.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val filteredExpense = filtered.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("नाम, काम, श्रेणी या तारीख से खोजें...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "साफ करें")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // Period Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PeriodFilter.entries.forEach { pf ->
                FilterChip(
                    selected = periodFilter == pf,
                    onClick = { periodFilter = pf },
                    label = { Text(pf.label) }
                )
            }
        }

        // Type & Mode Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TypeFilter.entries.forEach { tf ->
                FilterChip(
                    selected = typeFilter == tf,
                    onClick = { typeFilter = tf },
                    label = { Text(tf.label) }
                )
            }
        }

        // Summary Strip + PDF Export Button
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "आया: ${Formatters.formatRupee(filteredIncome)}",
                        color = IncomeGreen,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "खर्च: ${Formatters.formatRupee(filteredExpense)}",
                        color = ExpenseRed,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = {
                        if (filtered.isEmpty()) {
                            Toast.makeText(context, "रिपोर्ट के लिए कोई एंट्री नहीं है।", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        try {
                            val label = "${periodFilter.label} / ${typeFilter.label}"
                            val pdfFile = PdfReportGenerator.generateReport(context, filtered, label)
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                pdfFile
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_SUBJECT, "मेरा खर्च - हिसाब रिपोर्ट")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "PDF रिपोर्ट शेयर या प्रिंट करें"))
                        } catch (e: Exception) {
                            Toast.makeText(context, "PDF बनाने में समस्या आई।", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PDF रिपोर्ट")
                }
            }
        }

        // List
        if (filtered.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    text = "इस फ़िल्टर में कोई एंट्री नहीं मिली।",
                    modifier = Modifier.padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.id }) { tx ->
                    TransactionRowItem(tx = tx, onClick = { onTransactionClick(tx) })
                }
            }
        }
    }
}
