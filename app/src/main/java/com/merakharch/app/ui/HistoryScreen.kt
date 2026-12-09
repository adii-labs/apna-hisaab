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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.merakharch.app.ui.theme.BrandBlue
import com.merakharch.app.ui.theme.ExpenseRed
import com.merakharch.app.ui.theme.IncomeGreen
import com.merakharch.app.util.Formatters
import com.merakharch.app.util.LocalStrings
import com.merakharch.app.util.PdfReportGenerator
import java.util.Calendar

private enum class DateFilterMode { ALL, MONTH, DAY }
private enum class TxTypeFilter { ALL, INCOME, EXPENSE, TRANSFER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    transactions: List<TransactionEntity>,
    sources: List<SourceEntity>,
    initialSourceFilterId: Long?,
    onClearInitialSourceFilter: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit
) {
    val s = LocalStrings.current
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
                ) { Text(s.select) }
            },
            dismissButton = {
                TextButton(onClick = { showDayPicker = false }) { Text(s.cancel) }
            }
        ) { DatePicker(state = pickerState) }
    }

    if (showMonthDialog) {
        var tempYear by remember { mutableIntStateOf(selectedYear) }
        var tempMonth by remember { mutableIntStateOf(selectedMonth) }

        AlertDialog(
            onDismissRequest = { showMonthDialog = false },
            title = { Text(s.pickMonth, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        IconButton(onClick = { tempYear-- }) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = null)
                        }
                        Text(tempYear.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { tempYear++ }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = null)
                        }
                    }
                    for (row in 0 until 4) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (col in 0 until 3) {
                                val m = row * 3 + col
                                val shortLabel = Formatters.formatMonthYear(tempYear, m, s.isHindi).substringBefore(" ")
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
                ) { Text(s.apply, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showMonthDialog = false }) { Text(s.cancel) }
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

    val categoryTotals = remember(filtered) {
        filtered.filter { it.type == TxType.EXPENSE }
            .groupBy { Formatters.categoryMetaFor(it.category) }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .take(5)
    }

    val periodLabel = when (dateMode) {
        DateFilterMode.ALL -> s.allTime
        DateFilterMode.MONTH -> Formatters.formatMonthYear(selectedYear, selectedMonth, s.isHindi)
        DateFilterMode.DAY -> Formatters.formatDate(selectedDayMillis)
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = BrandBlue,
        selectedLabelColor = Color.White,
        selectedLeadingIconColor = Color.White
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(s.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Date Filter Pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = dateMode == DateFilterMode.ALL,
                    onClick = { dateMode = DateFilterMode.ALL },
                    label = { Text(s.allTime) },
                    colors = chipColors,
                    shape = RoundedCornerShape(20.dp)
                )
                FilterChip(
                    selected = dateMode == DateFilterMode.MONTH,
                    onClick = { showMonthDialog = true },
                    leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            if (dateMode == DateFilterMode.MONTH) Formatters.formatMonthYear(selectedYear, selectedMonth, s.isHindi)
                            else s.pickMonth
                        )
                    },
                    colors = chipColors,
                    shape = RoundedCornerShape(20.dp)
                )
                FilterChip(
                    selected = dateMode == DateFilterMode.DAY,
                    onClick = { showDayPicker = true },
                    leadingIcon = { Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            if (dateMode == DateFilterMode.DAY) Formatters.formatDate(selectedDayMillis)
                            else s.pickDay
                        )
                    },
                    colors = chipColors,
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }

        // Type & Source Filter Pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val typeLabels = mapOf(
                    TxTypeFilter.ALL to s.all,
                    TxTypeFilter.INCOME to s.income,
                    TxTypeFilter.EXPENSE to s.expense,
                    TxTypeFilter.TRANSFER to s.transfer
                )
                TxTypeFilter.entries.forEach { tf ->
                    FilterChip(
                        selected = typeFilter == tf,
                        onClick = { typeFilter = tf },
                        label = { Text(typeLabels[tf] ?: "") },
                        colors = chipColors,
                        shape = RoundedCornerShape(20.dp)
                    )
                }
                if (sources.isNotEmpty()) {
                    FilterChip(
                        selected = selectedSourceId == null,
                        onClick = {
                            selectedSourceId = null
                            onClearInitialSourceFilter()
                        },
                        label = { Text(s.allSources) },
                        colors = chipColors,
                        shape = RoundedCornerShape(20.dp)
                    )
                    sources.forEach { src ->
                        FilterChip(
                            selected = selectedSourceId == src.id,
                            onClick = {
                                selectedSourceId = if (selectedSourceId == src.id) null else src.id
                                onClearInitialSourceFilter()
                            },
                            label = { Text(src.name) },
                            colors = chipColors,
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            }
        }

        // Two Tinted Summary Cards Side-by-Side (Matching mockup!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMiniCard(
                    label = s.totalIncome,
                    amount = filteredIncome,
                    accent = IncomeGreen,
                    icon = Icons.Default.ArrowUpward,
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    label = s.totalExpense,
                    amount = filteredExpense,
                    accent = ExpenseRed,
                    icon = Icons.Default.ArrowDownward,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Category Expense Breakdown Bar (Matching mockup!)
        if (filteredExpense > 0.0 && categoryTotals.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = s.categoryBreakdown,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(11.dp)
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            categoryTotals.forEach { entry ->
                                val weight = (entry.value / filteredExpense).toFloat().coerceAtLeast(0.04f)
                                Box(
                                    modifier = Modifier
                                        .weight(weight)
                                        .height(11.dp)
                                        .background(entry.key.color)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            categoryTotals.forEach { entry ->
                                val pct = ((entry.value / filteredExpense) * 100).toInt()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(entry.key.color)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = entry.key.label(s.isHindi),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = Formatters.formatRupee(entry.value),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-Width Royal Blue Export PDF Button (Matching mockup!)
        item {
            Button(
                onClick = {
                    if (filtered.isEmpty()) {
                        Toast.makeText(context, s.noHistoryFound, Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    try {
                        val srcLabel = sources.firstOrNull { it.id == selectedSourceId }?.name ?: s.allSources
                        val pdfFile = PdfReportGenerator.generateReport(
                            context = context,
                            transactions = filtered,
                            filterLabel = "$periodLabel • $srcLabel",
                            isHindi = s.isHindi
                        )
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            pdfFile
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, s.appTitle)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, s.exportPdf))
                    } catch (_: Exception) {
                        Toast.makeText(context, "PDF error", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(s.exportPdf, fontWeight = FontWeight.Bold)
            }
        }

        // Filtered Transactions List
        if (filtered.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = s.noHistoryFound,
                        modifier = Modifier.padding(24.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                TransactionRowItem(tx = tx, onClick = { onTransactionClick(tx) })
            }
        }
    }
}
