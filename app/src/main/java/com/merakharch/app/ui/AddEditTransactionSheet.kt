package com.merakharch.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.merakharch.app.data.PaymentMode
import com.merakharch.app.data.TransactionEntity
import com.merakharch.app.data.TxType
import com.merakharch.app.ui.theme.ExpenseRed
import com.merakharch.app.ui.theme.IncomeGreen
import com.merakharch.app.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    initialType: String,
    existing: TransactionEntity? = null,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember { mutableStateOf(existing?.type ?: initialType) }
    var amountText by remember {
        mutableStateOf(
            existing?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""
        )
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    val categories = if (type == TxType.INCOME) Formatters.incomeCategories else Formatters.expenseCategories
    var category by remember(type) {
        mutableStateOf(
            if (existing != null && existing.type == type && existing.category in categories) {
                existing.category
            } else {
                categories.first()
            }
        )
    }
    var paymentMode by remember { mutableStateOf(existing?.paymentMode ?: PaymentMode.BANK_UPI) }
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }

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
                ) {
                    Text("चुनें")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("रद्द करें")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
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
                text = if (existing == null) {
                    if (type == TxType.INCOME) "पैसा आया (Income)" else "खर्च जोड़ें (Expense)"
                } else {
                    "एंट्री बदलें"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Type switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = type == TxType.EXPENSE,
                    onClick = { type = TxType.EXPENSE },
                    label = { Text("खर्च किया (-)") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = type == TxType.INCOME,
                    onClick = { type = TxType.INCOME },
                    label = { Text("पैसा आया (+)") },
                    modifier = Modifier.weight(1f)
                )
            }

            // Amount
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val cleaned = input.filter { it.isDigit() || it == '.' }
                    if (cleaned.count { it == '.' } <= 1) {
                        amountText = cleaned
                        amountError = false
                    }
                },
                label = { Text("राशि (₹)") },
                placeholder = { Text("जैसे: 500") },
                isError = amountError,
                supportingText = if (amountError) {
                    { Text("सही राशि दर्ज करें") }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Title / Person / Purpose
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = {
                    Text(
                        if (type == TxType.INCOME) "किसने भेजा / कहाँ से आया"
                        else "किस काम के लिए खर्च किया"
                    )
                },
                placeholder = {
                    Text(if (type == TxType.INCOME) "जैसे: राहुल ने भेजे" else "जैसे: सब्ज़ी और दूध")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Payment mode: Cash vs Bank/UPI
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "माध्यम चुनें",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = paymentMode == PaymentMode.BANK_UPI,
                        onClick = { paymentMode = PaymentMode.BANK_UPI },
                        label = { Text("बैंक / UPI") },
                        leadingIcon = {
                            Icon(Icons.Default.AccountBalance, contentDescription = null)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = paymentMode == PaymentMode.CASH,
                        onClick = { paymentMode = PaymentMode.CASH },
                        label = { Text("नकद (Cash)") },
                        leadingIcon = {
                            Icon(Icons.Default.Payments, contentDescription = null)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Category chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "श्रेणी (Category)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            // Date selector
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("तारीख: ${Formatters.formatDate(dateMillis)}")
            }

            // Optional note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("अतिरिक्त नोट (वैकल्पिक)") },
                singleLine = false,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Save & Delete row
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
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "हटाएं")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("हटाएं")
                    }
                }

                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            amountError = true
                            return@Button
                        }
                        val finalTx = TransactionEntity(
                            id = existing?.id ?: 0L,
                            type = type,
                            amount = amt,
                            title = title.trim().ifBlank { category },
                            category = category,
                            paymentMode = paymentMode,
                            dateMillis = dateMillis,
                            note = note.trim(),
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        )
                        onSave(finalTx)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (type == TxType.INCOME) IncomeGreen else ExpenseRed,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = if (existing == null) "सेव करें" else "अपडेट करें",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
