package com.financegrowth.app.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financegrowth.app.data.SourceEntity
import com.financegrowth.app.data.TransactionEntity
import com.financegrowth.app.data.TxType
import com.financegrowth.app.ui.theme.ExpenseRed
import com.financegrowth.app.ui.theme.IncomeGreen
import com.financegrowth.app.ui.theme.TransferBlue
import com.financegrowth.app.util.Formatters
import com.financegrowth.app.util.LocalStrings
import com.financegrowth.app.viewmodel.SourceWithBalance
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    sourcesWithBalance: List<SourceWithBalance>,
    recentExpenseTitles: List<String>,
    recentIncomeTitles: List<String>,
    initialType: String = TxType.EXPENSE,
    existing: TransactionEntity? = null,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDeleteWithOption: ((TransactionEntity, Boolean) -> Unit)? = null
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sources = remember(sourcesWithBalance) { sourcesWithBalance.map { it.source } }
    val balanceMap = remember(sourcesWithBalance) { sourcesWithBalance.associate { it.source.id to it.currentBalance } }

    var txType by remember {
        mutableStateOf(
            when (existing?.type) {
                TxType.INCOME, TxType.EXPENSE, TxType.TRANSFER -> existing.type
                else -> initialType
            }
        )
    }
    var amountText by remember {
        mutableStateOf(
            existing?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val defaultFrom = remember(sources, existing) {
        sources.firstOrNull { it.id == existing?.sourceId } ?: sources.firstOrNull()
    }
    val defaultTo = remember(sources, existing, defaultFrom) {
        sources.firstOrNull { it.id == existing?.toSourceId }
            ?: sources.firstOrNull { it.id != defaultFrom?.id }
            ?: sources.firstOrNull()
    }

    var selectedFrom by remember { mutableStateOf(defaultFrom) }
    var selectedTo by remember { mutableStateOf(defaultTo) }
    var fromMenuExpanded by remember { mutableStateOf(false) }
    var toMenuExpanded by remember { mutableStateOf(false) }

    val categories = if (txType == TxType.INCOME) Formatters.incomeCategoryList else Formatters.expenseCategoryList
    var selectedCategory by remember(txType) {
        mutableStateOf(
            existing?.category?.takeIf { saved -> categories.any { it.id.equals(saved, ignoreCase = true) } }
                ?: categories.first().id
        )
    }
    var amountError by remember { mutableStateOf(false) }
    val evaluatedAmount = remember(amountText) { Formatters.evalPlusExpression(amountText) }

    fun openDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, day, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                dateMillis = picked.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existing == null) s.addTransaction else s.editTransaction,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // 3 Tall Type Tiles: Income / Expense / Transfer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TxTypeTile(
                    label = s.income,
                    icon = Icons.Default.ArrowUpward,
                    accent = IncomeGreen,
                    selected = txType == TxType.INCOME,
                    modifier = Modifier.weight(1f),
                    onClick = { txType = TxType.INCOME }
                )
                TxTypeTile(
                    label = s.expense,
                    icon = Icons.Default.ArrowDownward,
                    accent = ExpenseRed,
                    selected = txType == TxType.EXPENSE,
                    modifier = Modifier.weight(1f),
                    onClick = { txType = TxType.EXPENSE }
                )
                TxTypeTile(
                    label = s.transfer,
                    icon = Icons.Default.SwapHoriz,
                    accent = TransferBlue,
                    selected = txType == TxType.TRANSFER,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        txType = TxType.TRANSFER
                        if (selectedTo?.id == selectedFrom?.id) {
                            selectedTo = sources.firstOrNull { it.id != selectedFrom?.id }
                        }
                    }
                )
            }

            // Amount Input (supports quick + sums like 45+120+35)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        val cleaned = input.filter { it.isDigit() || it == '.' || it == '+' }
                        amountText = cleaned
                        amountError = false
                    },
                    label = { Text(s.amountLabel) },
                    placeholder = { Text(s.amountHintPlus) },
                    isError = amountError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (amountText.contains("+") && evaluatedAmount != null && evaluatedAmount > 0.0) {
                    Text(
                        text = "= ${Formatters.formatRupee(evaluatedAmount)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = IncomeGreen,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }

            // Primary Source Selector (with live balance shown!)
            val sourceLabel = when (txType) {
                TxType.INCOME -> s.incomeSource
                TxType.TRANSFER -> s.fromSource
                else -> s.expenseSource
            }
            SourceSelectorField(
                label = sourceLabel,
                selected = selectedFrom,
                sources = sources,
                balanceMap = balanceMap,
                expanded = fromMenuExpanded,
                onExpandedChange = { fromMenuExpanded = it },
                onSelect = { chosen ->
                    selectedFrom = chosen
                    if (txType == TxType.TRANSFER && selectedTo?.id == chosen.id) {
                        selectedTo = sources.firstOrNull { it.id != chosen.id }
                    }
                }
            )

            // To Source Selector (Transfer only)
            if (txType == TxType.TRANSFER) {
                SourceSelectorField(
                    label = s.toSource,
                    selected = selectedTo,
                    sources = sources.filter { it.id != selectedFrom?.id },
                    balanceMap = balanceMap,
                    expanded = toMenuExpanded,
                    onExpandedChange = { toMenuExpanded = it },
                    onSelect = { selectedTo = it }
                )
            }

            // Purpose / Person + 1-Tap Recent Title Suggestions
            val purposeLabel = when (txType) {
                TxType.INCOME -> s.purposeIncome
                TxType.TRANSFER -> s.purposeTransfer
                else -> s.purposeExpense
            }
            val purposeHint = when (txType) {
                TxType.INCOME -> s.purposePlaceholderIncome
                TxType.TRANSFER -> s.purposePlaceholderTransfer
                else -> s.purposePlaceholderExpense
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(purposeLabel) },
                placeholder = { Text(purposeHint) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            val suggestions = when (txType) {
                TxType.EXPENSE -> recentExpenseTitles
                TxType.INCOME -> recentIncomeTitles
                else -> emptyList()
            }
            if (suggestions.isNotEmpty() && existing == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.recentSuggestions,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    suggestions.forEach { sug ->
                        FilterChip(
                            selected = title.equals(sug, ignoreCase = true),
                            onClick = { title = sug },
                            label = { Text(sug, fontSize = 12.sp) }
                        )
                    }
                }
            }

            // Circular Colored Category Icons (Income & Expense)
            if (txType != TxType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.categoryLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = selectedCategory.equals(cat.id, ignoreCase = true)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedCategory = cat.id }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) cat.color else cat.color.copy(alpha = 0.16f))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 0.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = cat.label(s.isHindi),
                                        tint = if (isSelected) Color.White else cat.color,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = cat.label(s.isHindi),
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Date Picker Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .clickable { openDatePicker() }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = s.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatDate(dateMillis),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // Optional Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(s.noteLabel) },
                placeholder = { Text(s.notePlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            val buttonColor = when (txType) {
                TxType.INCOME -> IncomeGreen
                TxType.TRANSFER -> TransferBlue
                else -> ExpenseRed
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existing != null && onDeleteWithOption != null) {
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = s.delete)
                    }
                }

                Button(
                    onClick = {
                        val amt = evaluatedAmount
                        val from = selectedFrom
                        if (amt == null || amt <= 0.0 || from == null) {
                            amountError = true
                            return@Button
                        }
                        if (txType == TxType.TRANSFER && (selectedTo == null || selectedTo?.id == from.id)) {
                            return@Button
                        }
                        val finalTitle = title.trim().ifEmpty {
                            when (txType) {
                                TxType.TRANSFER -> "${from.name} → ${selectedTo?.name ?: ""}"
                                else -> Formatters.categoryMetaFor(selectedCategory).label(s.isHindi)
                            }
                        }
                        onSave(
                            TransactionEntity(
                                id = existing?.id ?: 0L,
                                type = txType,
                                amount = amt,
                                title = finalTitle,
                                category = if (txType == TxType.TRANSFER) "Transfer" else selectedCategory,
                                sourceId = from.id,
                                sourceName = from.name,
                                toSourceId = if (txType == TxType.TRANSFER) selectedTo?.id else null,
                                toSourceName = if (txType == TxType.TRANSFER) selectedTo?.name ?: "" else "",
                                dateMillis = dateMillis,
                                note = note.trim(),
                                createdAt = existing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = buttonColor, contentColor = Color.White)
                ) {
                    Text(
                        text = if (existing == null) s.save else s.update,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showDeleteDialog && existing != null && onDeleteWithOption != null) {
        DeleteWithBalanceOptionDialog(
            itemCount = 1,
            defaultUpdateBalance = true,
            onDismiss = { showDeleteDialog = false },
            onConfirm = { updateBal ->
                showDeleteDialog = false
                onDeleteWithOption(existing, updateBal)
                onDismiss()
            }
        )
    }
}

@Composable
private fun TxTypeTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) accent else accent.copy(alpha = 0.12f)
    val content = if (selected) Color.White else accent
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = content, modifier = Modifier.size(20.dp))
        Text(text = label, color = content, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
fun SourceSelectorField(
    label: String,
    selected: SourceEntity?,
    sources: List<SourceEntity>,
    balanceMap: Map<Long, Double> = emptyMap(),
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (SourceEntity) -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                .clickable { onExpandedChange(true) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selected != null) {
                    SourceBadge(
                        iconKey = selected.iconKey,
                        colorHex = selected.colorHex,
                        name = selected.name,
                        size = 34.dp
                    )
                }
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val balSuffix = selected?.let { sel ->
                        balanceMap[sel.id]?.let { " • ${Formatters.formatRupee(it)}" } ?: ""
                    } ?: ""
                    Text(
                        text = (selected?.name ?: "—") + balSuffix,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            sources.forEach { src ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SourceBadge(
                                iconKey = src.iconKey,
                                colorHex = src.colorHex,
                                name = src.name,
                                size = 28.dp
                            )
                            val balText = balanceMap[src.id]?.let { " (${Formatters.formatRupee(it)})" } ?: ""
                            Text("${src.name}$balText", fontWeight = FontWeight.Medium)
                        }
                    },
                    onClick = {
                        onSelect(src)
                        onExpandedChange(false)
                    }
                )
            }
        }
    }
}
