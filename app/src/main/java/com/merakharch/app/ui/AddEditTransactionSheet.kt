package com.merakharch.app.ui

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.merakharch.app.data.SourceEntity
import com.merakharch.app.data.TransactionEntity
import com.merakharch.app.data.TxType
import com.merakharch.app.ui.theme.BrandBlue
import com.merakharch.app.ui.theme.ExpenseRed
import com.merakharch.app.ui.theme.IncomeGreen
import com.merakharch.app.util.Formatters
import com.merakharch.app.util.LocalStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    initialType: String,
    sources: List<SourceEntity>,
    existing: TransactionEntity? = null,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)? = null
) {
    val s = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember { mutableStateOf(existing?.type ?: initialType) }
    var amountText by remember {
        mutableStateOf(
            existing?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""
        )
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }

    val catList = if (type == TxType.INCOME) Formatters.incomeCategoryList else Formatters.expenseCategoryList
    var selectedCategoryId by remember(type) {
        mutableStateOf(
            if (existing != null && existing.type == type) {
                Formatters.categoryMetaFor(existing.category).id
            } else {
                catList.first().id
            }
        )
    }

    var selectedSourceId by remember {
        mutableLongStateOf(
            existing?.sourceId?.takeIf { id -> sources.any { it.id == id } }
                ?: sources.firstOrNull()?.id
                ?: 0L
        )
    }
    var selectedToSourceId by remember {
        mutableStateOf(
            existing?.toSourceId?.takeIf { id -> sources.any { it.id == id } }
                ?: sources.firstOrNull { it.id != selectedSourceId }?.id
        )
    }

    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateMillis = it }
                        showDatePicker = false
                    }
                ) { Text(s.select) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(s.cancel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existing == null) s.addTransaction else s.editTransaction,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // 3 Tall Type Tiles matching the mockup
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TypeTileButton(
                    label = s.income,
                    icon = Icons.Default.ArrowUpward,
                    selected = type == TxType.INCOME,
                    activeColor = IncomeGreen,
                    onClick = { type = TxType.INCOME; errorMessage = "" },
                    modifier = Modifier.weight(1f)
                )
                TypeTileButton(
                    label = s.expense,
                    icon = Icons.Default.ArrowDownward,
                    selected = type == TxType.EXPENSE,
                    activeColor = ExpenseRed,
                    onClick = { type = TxType.EXPENSE; errorMessage = "" },
                    modifier = Modifier.weight(1f)
                )
                TypeTileButton(
                    label = s.transfer,
                    icon = Icons.Default.SwapHoriz,
                    selected = type == TxType.TRANSFER,
                    activeColor = BrandBlue,
                    onClick = { type = TxType.TRANSFER; errorMessage = "" },
                    modifier = Modifier.weight(1f)
                )
            }

            // Large Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val cleaned = input.filter { it.isDigit() || it == '.' }
                    if (cleaned.count { it == '.' } <= 1) {
                        amountText = cleaned
                        errorMessage = ""
                    }
                },
                label = { Text(s.amountLabel) },
                placeholder = { Text("0") },
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // From / Primary Source
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when (type) {
                        TxType.INCOME -> s.incomeSource
                        TxType.TRANSFER -> s.fromSource
                        else -> s.expenseSource
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sources.forEach { src ->
                        FilterChip(
                            selected = selectedSourceId == src.id,
                            onClick = {
                                selectedSourceId = src.id
                                if (selectedToSourceId == src.id) {
                                    selectedToSourceId = sources.firstOrNull { it.id != src.id }?.id
                                }
                                errorMessage = ""
                            },
                            label = { Text(src.name) }
                        )
                    }
                }
            }

            // To Source (Transfers only)
            if (type == TxType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = s.toSource,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sources.filter { it.id != selectedSourceId }.forEach { src ->
                            FilterChip(
                                selected = selectedToSourceId == src.id,
                                onClick = { selectedToSourceId = src.id; errorMessage = "" },
                                label = { Text(src.name) }
                            )
                        }
                    }
                }
            }

            // Purpose / Person
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = {
                    Text(
                        when (type) {
                            TxType.INCOME -> s.purposeIncome
                            TxType.TRANSFER -> s.purposeTransfer
                            else -> s.purposeExpense
                        }
                    )
                },
                placeholder = {
                    Text(
                        when (type) {
                            TxType.INCOME -> s.purposePlaceholderIncome
                            TxType.TRANSFER -> s.purposePlaceholderTransfer
                            else -> s.purposePlaceholderExpense
                        }
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Circular Colored Category Icons (Matching mockup!)
            if (type != TxType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.categoryLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        catList.forEach { meta ->
                            val isSelected = selectedCategoryId == meta.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedCategoryId = meta.id }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) meta.color else meta.color.copy(alpha = 0.16f)
                                        )
                                        .then(
                                            if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = meta.icon,
                                        contentDescription = meta.label(s.isHindi),
                                        tint = if (isSelected) Color.White else meta.color,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = meta.label(s.isHindi),
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Date Field
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("${s.dateLabel}: ${Formatters.formatDate(dateMillis)}")
            }

            // Optional Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(s.noteLabel) },
                placeholder = { Text(s.notePlaceholder) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage.isNotEmpty()) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            // Save & Delete Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(existing)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = s.delete)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.delete)
                    }
                }

                val ctaColor = when (type) {
                    TxType.INCOME -> IncomeGreen
                    TxType.TRANSFER -> BrandBlue
                    else -> ExpenseRed
                }

                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            errorMessage = if (s.isHindi) "सही राशि दर्ज करें।" else "Enter a valid amount."
                            return@Button
                        }
                        val fromSrc = sources.firstOrNull { it.id == selectedSourceId }
                        if (fromSrc == null) {
                            errorMessage = if (s.isHindi) "कृपया सोर्स चुनें।" else "Please select a source."
                            return@Button
                        }
                        val toSrc = if (type == TxType.TRANSFER) {
                            sources.firstOrNull { it.id == selectedToSourceId && it.id != fromSrc.id }
                        } else null

                        if (type == TxType.TRANSFER && toSrc == null) {
                            errorMessage = if (s.isHindi) "दूसरा अलग सोर्स चुनें।" else "Select a different destination source."
                            return@Button
                        }

                        val catMeta = Formatters.categoryMetaFor(selectedCategoryId)
                        val defaultTitle = if (type == TxType.TRANSFER && toSrc != null) {
                            "${fromSrc.name} → ${toSrc.name}"
                        } else {
                            catMeta.label(s.isHindi)
                        }

                        onSave(
                            TransactionEntity(
                                id = existing?.id ?: 0L,
                                type = type,
                                amount = amt,
                                title = title.trim().ifBlank { defaultTitle },
                                category = if (type == TxType.TRANSFER) "Transfer" else catMeta.id,
                                sourceId = fromSrc.id,
                                sourceName = fromSrc.name,
                                toSourceId = toSrc?.id,
                                toSourceName = toSrc?.name ?: "",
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
                    colors = ButtonDefaults.buttonColors(containerColor = ctaColor, contentColor = Color.White)
                ) {
                    Text(
                        text = if (existing == null) s.save else s.update,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun TypeTileButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) activeColor else activeColor.copy(alpha = 0.12f)
    val fg = if (selected) Color.White else activeColor

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Text(text = label, color = fg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
