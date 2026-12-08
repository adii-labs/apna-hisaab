package com.merakharch.app.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.merakharch.app.data.SourceEntity
import com.merakharch.app.data.TransactionEntity
import com.merakharch.app.data.TxType
import com.merakharch.app.ui.theme.ExpenseRed
import com.merakharch.app.ui.theme.IncomeGreen
import com.merakharch.app.util.Formatters
import com.merakharch.app.util.PdfReportGenerator
import java.util.Calendar

private enum class DateFilterMode {
    ALL, MONTH, DAY
}

private enum class TxTypeFilter(val label: String) {
    ALL("सभी"),
    INCOME("आया"),
    EXPENSE("खर्च"),
    TRANSFER("ट्रांसफर")
}

private val categoryPalette = listOf(
    Color(0xFF0F766E),
    Color(0xFF2563EB),
    Color(0xFFD97706),
    Color(0xFFDC2626),
    Color(0xFF7C3AED),
    Color(0xFF64748B)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    transactions: List<TransactionEntity>,
    sources: List<SourceEntity>,
    initialSourceFilterId: Long?,
    onClearInitialSourceFilter: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit
) {
    val context = LocalContext.current
    val nowCal = remember { Calendar.getInstance() }

    var searchQuery by remember { mutableStateOf("") }
    var dateMode by remember { mutableStateOf(DateFilterMode.ALL) }
    var selectedYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH)) }
    var selectedDayMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var showMonthDialog by remember { mutableStateOf(false) }
    var showDayPicker by remember { mutableStateOf(false) }

    var typeFilter by remember { mutableStateOf(TxTypeFilter.ALL) }
    var selectedSourceId by remember(initialSourceFilterId) { mutableStateOf(initialSourceFilterId) }

    // Specific Day Picker Dialog
    if (showDayPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDayMillis)
        DatePickerDialog(
            onDismissRequest = { showDayPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            selectedDayMillis = it
                            dateMode = DateFilterMode.DAY
                        }
                        showDayPicker = false
                    }
                ) { Text("देखें") }
            },
            dismissButton = {
                TextButton(onClick = { showDayPicker = false }) { Text("रद्द करें") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    // Month-Year Picker Dialog
    if (showMonthDialog) {
        var tempYear by remember { mutableIntStateOf(selectedYear) }
        var tempMonth by remember { mutableIntStateOf(selectedMonth) }

        AlertDialog(
            onDismissRequest = { showMonthDialog = false },
            title = { Text("महीना चुनें", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        IconButton(onClick = { tempYear-- }) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "पिछला साल")
                        }
                        Text(
                            text = tempYear.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { tempYear++ }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "अगला साल")
                        }
                    }

                    // 4 rows x 3 months
                    for (row in 0 until 4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (col in 0 until 3) {
                                val m = row * 3 + col
                                val shortLabel = Formatters.formatMonthYear(tempYear, m).substringBefore(" ")
                                FilterChip(
                                    selected = tempMonth == m,
                                    onClick = { tempMonth = m },
                                    label = { Text(shortLabel, fontSize = 11.sp, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedYear = tempYear
                        selectedMonth = tempMonth
                        dateMode = DateFilterMode.MONTH
                        showMonthDialog = false
                    }
                ) { Text("लागू करें", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showMonthDialog = false }) { Text("रद्द करें") }
            }
        )
    }

    val filtered = remember(
        transactions, searchQuery, dateMode, selectedYear, selectedMonth,
        selectedDayMillis, typeFilter, selectedSourceId
    ) {
        transactions.filter { tx ->
            val matchDate = when (dateMode) {
                DateFilterMode.ALL -> true
                DateFilterMode.MONTH -> Formatters.isSameMonth(tx.dateMillis, selectedYear, selectedMonth)
                DateFilterMode.DAY -> Formatters.isSameDay(tx.dateMillis, selectedDayMillis)
            }
            val matchType = when (typeFilter) {
                TxTypeFilter.ALL -> true
                TxTypeFilter.INCOME -> tx.type == TxType.INCOME
                TxTypeFilter.EXPENSE -> tx.type == TxType.EXPENSE
                TxTypeFilter.TRANSFER -> tx.type == TxType.TRANSFER
            }
            val matchSource = selectedSourceId == null ||
                tx.sourceId == selectedSourceId ||
                tx.toSourceId == selectedSourceId

            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.category.lowercase().contains(q) ||
                tx.sourceName.lowercase().contains(q) ||
                tx.toSourceName.lowercase().contains(q) ||
                tx.note.lowercase().contains(q) ||
                Formatters.formatDate(tx.dateMillis).lowercase().contains(q)

            matchDate && matchType && matchSource && matchQuery
        }
    }

    val filteredIncome = filtered.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val filteredExpense = filtered.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }

    // Category expense breakdown (top 5 + अन्य)
    val categoryTotals = remember(filtered) {
        val expenses = filtered.filter { it.type == TxType.EXPENSE }
        expenses.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .take(5)
    }

    val periodLabel = when (dateMode) {
        DateFilterMode.ALL -> "सभी समय"
        DateFilterMode.MONTH -> Formatters.formatMonthYear(selectedYear, selectedMonth)
        DateFilterMode.DAY -> Formatters.formatDate(selectedDayMillis)
    }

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
            placeholder = { Text("नाम, बैंक, श्रेणी या तारीख खोजें...") },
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

        // Date Filter Row: All | Month Picker | Specific Day Picker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = dateMode == DateFilterMode.ALL,
                onClick = { dateMode = DateFilterMode.ALL },
                label = { Text("सभी समय") }
            )
            FilterChip(
                selected = dateMode == DateFilterMode.MONTH,
                onClick = { showMonthDialog = true },
                leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = {
                    Text(
                        if (dateMode == DateFilterMode.MONTH) Formatters.formatMonthYear(selectedYear, selectedMonth)
                        else "महीना चुनें"
                    )
                }
            )
            FilterChip(
                selected = dateMode == DateFilterMode.DAY,
                onClick = { showDayPicker = true },
                leadingIcon = { Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = {
                    Text(
                        if (dateMode == DateFilterMode.DAY) Formatters.formatDate(selectedDayMillis)
                        else "खास दिन चुनें"
                    )
                }
            )
        }

        // Source & Type Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TxTypeFilter.entries.forEach { tf ->
                FilterChip(
                    selected = typeFilter == tf,
                    onClick = { typeFilter = tf },
                    label = { Text(tf.label) }
                )
            }
            if (sources.isNotEmpty()) {
                FilterChip(
                    selected = selectedSourceId == null,
                    onClick = {
                        selectedSourceId = null
                        onClearInitialSourceFilter()
                    },
                    label = { Text("सभी सोर्स") }
                )
                sources.forEach { src ->
                    FilterChip(
                        selected = selectedSourceId == src.id,
                        onClick = {
                            selectedSourceId = if (selectedSourceId == src.id) null else src.id
                            onClearInitialSourceFilter()
                        },
                        label = { Text(src.name) }
                    )
                }
            }
        }

        // Summary + PDF Export + Category Breakdown Strip
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                val srcLabel = sources.firstOrNull { it.id == selectedSourceId }?.name ?: "सभी सोर्स"
                                val label = "$periodLabel • $srcLabel"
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
                            } catch (_: Exception) {
                                Toast.makeText(context, "PDF बनाने में समस्या आई।", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF रिपोर्ट")
                    }
                }

                // Category Expense Breakdown Bar
                if (filteredExpense > 0.0 && categoryTotals.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                    ) {
                        categoryTotals.forEachIndexed { idx, entry ->
                            val weight = (entry.value / filteredExpense).toFloat().coerceAtLeast(0.03f)
                            Box(
                                modifier = Modifier
                                    .weight(weight)
                                    .height(10.dp)
                                    .background(categoryPalette[idx % categoryPalette.size])
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        categoryTotals.forEachIndexed { idx, entry ->
                            val pct = ((entry.value / filteredExpense) * 100).toInt()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(categoryPalette[idx % categoryPalette.size])
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${entry.key} $pct% (${Formatters.formatRupee(entry.value)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Transaction List
        if (filtered.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    text = "$periodLabel में कोई एंट्री नहीं मिली।",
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
