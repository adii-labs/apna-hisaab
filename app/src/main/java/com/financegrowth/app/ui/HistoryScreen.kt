package com.financegrowth.app.ui

import android.app.DatePickerDialog
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.financegrowth.app.data.SourceEntity
import com.financegrowth.app.data.TransactionEntity
import com.financegrowth.app.data.TxType
import com.financegrowth.app.ui.theme.BrandBlue
import com.financegrowth.app.ui.theme.ExpenseRed
import com.financegrowth.app.ui.theme.IncomeGreen
import com.financegrowth.app.util.Formatters
import com.financegrowth.app.util.LocalStrings
import com.financegrowth.app.util.PdfReportGenerator
import java.util.Calendar

private enum class PeriodMode {
    ALL_TIME, MULTI_MONTH, SINGLE_DAY, DATE_RANGE
}

@Composable
fun HistoryScreen(
    transactions: List<TransactionEntity>,
    sources: List<SourceEntity>,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenUdhaar: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var periodMode by remember { mutableStateOf(PeriodMode.ALL_TIME) }
    var selectedMonthKeys by remember { mutableStateOf(setOf<String>()) }
    var singleDayMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var rangeStartMillis by remember { mutableLongStateOf(System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000) }
    var rangeEndMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var typeFilter by remember { mutableStateOf("ALL") } // ALL, INCOME, EXPENSE, TRANSFER, UDHAAR
    var sourceFilterId by remember { mutableStateOf<Long?>(null) }

    var periodMenuOpen by remember { mutableStateOf(false) }
    var typeMenuOpen by remember { mutableStateOf(false) }
    var sourceMenuOpen by remember { mutableStateOf(false) }

    var showMultiMonthDialog by remember { mutableStateOf(false) }
    var showDateRangeDialog by remember { mutableStateOf(false) }

    fun openSingleDayPicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = singleDayMillis }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val picked = Calendar.getInstance().apply {
                    set(y, m, d, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                singleDayMillis = picked.timeInMillis
                periodMode = PeriodMode.SINGLE_DAY
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val filtered = remember(
        transactions, searchQuery, periodMode, selectedMonthKeys,
        singleDayMillis, rangeStartMillis, rangeEndMillis, typeFilter, sourceFilterId
    ) {
        val q = searchQuery.trim().lowercase()
        transactions.filter { tx ->
            val matchesSearch = if (q.isEmpty()) true else {
                tx.title.lowercase().contains(q) ||
                    tx.sourceName.lowercase().contains(q) ||
                    tx.toSourceName.lowercase().contains(q) ||
                    tx.category.lowercase().contains(q) ||
                    tx.note.lowercase().contains(q)
            }

            val matchesPeriod = when (periodMode) {
                PeriodMode.ALL_TIME -> true
                PeriodMode.MULTI_MONTH -> {
                    if (selectedMonthKeys.isEmpty()) true
                    else Formatters.yearMonthKey(tx.dateMillis) in selectedMonthKeys
                }
                PeriodMode.SINGLE_DAY -> Formatters.isSameDay(tx.dateMillis, singleDayMillis)
                PeriodMode.DATE_RANGE -> {
                    val start = Formatters.startOfDayMillis(minOf(rangeStartMillis, rangeEndMillis))
                    val end = Formatters.endOfDayMillis(maxOf(rangeStartMillis, rangeEndMillis))
                    tx.dateMillis in start..end
                }
            }

            val matchesType = when (typeFilter) {
                "INCOME" -> tx.type == TxType.INCOME
                "EXPENSE" -> tx.type == TxType.EXPENSE
                "TRANSFER" -> tx.type == TxType.TRANSFER
                "UDHAAR" -> tx.type == TxType.UDHAAR_IN || tx.type == TxType.UDHAAR_OUT
                else -> true
            }

            val matchesSource = if (sourceFilterId == null) true else {
                tx.sourceId == sourceFilterId || tx.toSourceId == sourceFilterId
            }

            matchesSearch && matchesPeriod && matchesType && matchesSource
        }
    }

    val filteredIncome = remember(filtered) {
        filtered.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    }
    val filteredExpense = remember(filtered) {
        filtered.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    }

    val categoryBreakdown = remember(filtered) {
        filtered
            .filter { it.type == TxType.EXPENSE }
            .groupBy { it.category }
            .map { (catId, list) -> catId to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
    }

    val periodButtonLabel = when (periodMode) {
        PeriodMode.ALL_TIME -> s.allTime
        PeriodMode.MULTI_MONTH -> {
            if (selectedMonthKeys.size == 1) {
                val parts = selectedMonthKeys.first().split("-")
                Formatters.formatMonthYear(parts[0].toInt(), parts[1].toInt(), s.isHindi)
            } else {
                "${selectedMonthKeys.size} ${if (s.isHindi) "महीने" else "Months"}"
            }
        }
        PeriodMode.SINGLE_DAY -> Formatters.formatShortDate(singleDayMillis)
        PeriodMode.DATE_RANGE -> "${Formatters.formatShortDate(rangeStartMillis)}–${Formatters.formatShortDate(rangeEndMillis)}"
    }

    val typeButtonLabel = when (typeFilter) {
        "INCOME" -> s.income
        "EXPENSE" -> s.expense
        "TRANSFER" -> s.transfer
        "UDHAAR" -> s.udhaarLabel
        else -> s.filterType
    }

    val sourceButtonLabel = sourceFilterId?.let { id ->
        sources.firstOrNull { it.id == id }?.name
    } ?: s.filterSource

    val hasActiveFilters = searchQuery.isNotBlank() || periodMode != PeriodMode.ALL_TIME || typeFilter != "ALL" || sourceFilterId != null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Search Bar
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

        // 2. Clean 1-Row 3-Dropdown Filter Bar (Period ▾ | Type ▾ | Source ▾)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Period Dropdown
                    Box(modifier = Modifier.weight(1.15f)) {
                        FilterDropdownPill(
                            text = periodButtonLabel,
                            active = periodMode != PeriodMode.ALL_TIME,
                            onClick = { periodMenuOpen = true }
                        )
                        DropdownMenu(expanded = periodMenuOpen, onDismissRequest = { periodMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(s.allTime) },
                                onClick = {
                                    periodMode = PeriodMode.ALL_TIME
                                    selectedMonthKeys = emptySet()
                                    periodMenuOpen = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.selectMonths) },
                                onClick = {
                                    periodMenuOpen = false
                                    showMultiMonthDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.singleDay) },
                                onClick = {
                                    periodMenuOpen = false
                                    openSingleDayPicker()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(s.dateRange) },
                                onClick = {
                                    periodMenuOpen = false
                                    showDateRangeDialog = true
                                }
                            )
                        }
                    }

                    // Type Dropdown
                    Box(modifier = Modifier.weight(0.95f)) {
                        FilterDropdownPill(
                            text = typeButtonLabel,
                            active = typeFilter != "ALL",
                            onClick = { typeMenuOpen = true }
                        )
                        DropdownMenu(expanded = typeMenuOpen, onDismissRequest = { typeMenuOpen = false }) {
                            val typeOptions = listOf(
                                "ALL" to s.all,
                                "INCOME" to s.income,
                                "EXPENSE" to s.expense,
                                "TRANSFER" to s.transfer,
                                "UDHAAR" to s.udhaarLabel
                            )
                            typeOptions.forEach { (key, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        typeFilter = key
                                        typeMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Source Dropdown
                    Box(modifier = Modifier.weight(1f)) {
                        FilterDropdownPill(
                            text = sourceButtonLabel,
                            active = sourceFilterId != null,
                            onClick = { sourceMenuOpen = true }
                        )
                        DropdownMenu(expanded = sourceMenuOpen, onDismissRequest = { sourceMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(s.allSources) },
                                onClick = {
                                    sourceFilterId = null
                                    sourceMenuOpen = false
                                }
                            )
                            sources.forEach { src ->
                                DropdownMenuItem(
                                    text = { Text(src.name) },
                                    onClick = {
                                        sourceFilterId = src.id
                                        sourceMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (hasActiveFilters) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                searchQuery = ""
                                periodMode = PeriodMode.ALL_TIME
                                selectedMonthKeys = emptySet()
                                typeFilter = "ALL"
                                sourceFilterId = null
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.clearFilters, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // 3. Tinted Income / Expense Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroStatCard(
                    title = s.totalIncome,
                    amount = Formatters.formatRupee(filteredIncome),
                    icon = Icons.Default.ArrowUpward,
                    accent = IncomeGreen,
                    modifier = Modifier.weight(1f)
                )
                HeroStatCard(
                    title = s.totalExpense,
                    amount = Formatters.formatRupee(filteredExpense),
                    icon = Icons.Default.ArrowDownward,
                    accent = ExpenseRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Category Expense Breakdown Bar
        if (filteredExpense > 0.0 && categoryBreakdown.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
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

                        // Segmented Color Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(11.dp)
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            categoryBreakdown.forEach { (catId, amt) ->
                                val weightVal = (amt / filteredExpense).toFloat().coerceAtLeast(0.02f)
                                val catMeta = Formatters.categoryMetaFor(catId)
                                Box(
                                    modifier = Modifier
                                        .weight(weightVal)
                                        .height(11.dp)
                                        .background(catMeta.color)
                                )
                            }
                        }

                        // Top 5 Category Rows
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            categoryBreakdown.take(5).forEach { (catId, amt) ->
                                val catMeta = Formatters.categoryMetaFor(catId)
                                val pct = ((amt / filteredExpense) * 100.0).toInt()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(catMeta.color)
                                        )
                                        Text(
                                            text = catMeta.label(s.isHindi),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Text(
                                        text = "$pct%  •  ${Formatters.formatRupee(amt)}",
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

        // 5. Royal Blue Export PDF Report Button
        item {
            Button(
                onClick = {
                    try {
                        val file = PdfReportGenerator.generateReport(
                            context = context,
                            transactions = filtered,
                            filterLabel = "$periodButtonLabel | $typeButtonLabel | $sourceButtonLabel",
                            isHindi = s.isHindi
                        )
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, s.exportPdf))
                    } catch (e: Exception) {
                        Toast.makeText(context, e.localizedMessage ?: "PDF error", Toast.LENGTH_SHORT).show()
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

        // 6. Transaction List
        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = s.noHistoryFound,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                TransactionRowItem(
                    tx = tx,
                    onClick = {
                        if (tx.type == TxType.UDHAAR_IN || tx.type == TxType.UDHAAR_OUT) {
                            onOpenUdhaar()
                        } else {
                            onEditTransaction(tx)
                        }
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    // Multi-Month Picker Dialog (user can pick 1, 2, 3, or any combination of months across years)
    if (showMultiMonthDialog) {
        MultiMonthPickerDialog(
            initialSelected = selectedMonthKeys,
            onDismiss = { showMultiMonthDialog = false },
            onApply = { chosen ->
                selectedMonthKeys = chosen
                periodMode = if (chosen.isEmpty()) PeriodMode.ALL_TIME else PeriodMode.MULTI_MONTH
                showMultiMonthDialog = false
            }
        )
    }

    // Date Range Dialog (From -> To)
    if (showDateRangeDialog) {
        DateRangePickerDialog(
            initialStart = rangeStartMillis,
            initialEnd = rangeEndMillis,
            onDismiss = { showDateRangeDialog = false },
            onApply = { start, end ->
                rangeStartMillis = start
                rangeEndMillis = end
                periodMode = PeriodMode.DATE_RANGE
                showDateRangeDialog = false
            }
        )
    }
}

@Composable
private fun FilterDropdownPill(
    text: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val bg = if (active) BrandBlue else MaterialTheme.colorScheme.surface
    val fg = if (active) Color.White else MaterialTheme.colorScheme.onSurface
    val borderColor = if (active) BrandBlue else MaterialTheme.colorScheme.outline

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 12.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun MultiMonthPickerDialog(
    initialSelected: Set<String>,
    onDismiss: () -> Unit,
    onApply: (Set<String>) -> Unit
) {
    val s = LocalStrings.current
    val nowYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var viewingYear by remember { mutableIntStateOf(nowYear) }
    var chosenKeys by remember { mutableStateOf(initialSelected) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(s.selectMonths, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewingYear-- }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = null)
                    }
                    Text(text = "$viewingYear", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    IconButton(onClick = { viewingYear++ }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (rowIdx in 0..3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (colIdx in 0..2) {
                            val monthIdx = rowIdx * 3 + colIdx
                            val key = Formatters.makeYearMonthKey(viewingYear, monthIdx)
                            val isSelected = key in chosenKeys
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) BrandBlue else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .clickable {
                                        chosenKeys = if (isSelected) chosenKeys - key else chosenKeys + key
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = Formatters.formatMonthShort(monthIdx, s.isHindi),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(chosenKeys) }) {
                Text(s.apply, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                if (chosenKeys.isNotEmpty()) {
                    TextButton(onClick = { chosenKeys = emptySet() }) {
                        Text(s.clearFilters)
                    }
                }
                TextButton(onClick = onDismiss) { Text(s.cancel) }
            }
        }
    )
}

@Composable
private fun DateRangePickerDialog(
    initialStart: Long,
    initialEnd: Long,
    onDismiss: () -> Unit,
    onApply: (Long, Long) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    var startMillis by remember { mutableLongStateOf(initialStart) }
    var endMillis by remember { mutableLongStateOf(initialEnd) }

    fun pickDate(current: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = current }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val chosen = Calendar.getInstance().apply {
                    set(y, m, d, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onPicked(chosen.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text(s.dateRange, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .clickable { pickDate(startMillis) { startMillis = it } }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = BrandBlue)
                    Column {
                        Text(s.fromDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.formatDate(startMillis), fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .clickable { pickDate(endMillis) { endMillis = it } }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = BrandBlue)
                    Column {
                        Text(s.toDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.formatDate(endMillis), fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(startMillis, endMillis) }) {
                Text(s.apply, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
