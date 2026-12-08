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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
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
import com.merakharch.app.data.SourceEntity
import com.merakharch.app.data.TransactionEntity
import com.merakharch.app.data.TxType
import com.merakharch.app.ui.theme.ExpenseRed
import com.merakharch.app.ui.theme.IncomeGreen
import com.merakharch.app.ui.theme.TransferBlue
import com.merakharch.app.util.Formatters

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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember { mutableStateOf(existing?.type ?: initialType) }
    var amountText by remember {
        mutableStateOf(
            existing?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""
        )
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }

    val categories = when (type) {
        TxType.INCOME -> Formatters.incomeCategories
        TxType.TRANSFER -> listOf("सेल्फ ट्रांसफर")
        else -> Formatters.expenseCategories
    }
    var category by remember(type) {
        mutableStateOf(
            if (existing != null && existing.type == type && existing.category in categories) {
                existing.category
            } else {
                categories.first()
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
                ) { Text("चुनें") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("रद्द करें") }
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
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Text(
                text = when {
                    existing != null -> "एंट्री बदलें"
                    type == TxType.INCOME -> "पैसा आया"
                    type == TxType.TRANSFER -> "सोर्स ट्रांसफर"
                    else -> "खर्च जोड़ें"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Type Switch: Expense / Income / Transfer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = type == TxType.EXPENSE,
                    onClick = { type = TxType.EXPENSE; errorMessage = "" },
                    label = { Text("खर्च (-)") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = type == TxType.INCOME,
                    onClick = { type = TxType.INCOME; errorMessage = "" },
                    label = { Text("आया (+)") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = type == TxType.TRANSFER,
                    onClick = { type = TxType.TRANSFER; errorMessage = "" },
                    label = { Text("ट्रांसफर") },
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
                        errorMessage = ""
                    }
                },
                label = { Text("राशि (₹)") },
                placeholder = { Text("जैसे: 500") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Source Selection (From Source)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when (type) {
                        TxType.INCOME -> "किस सोर्स में पैसा आया?"
                        TxType.TRANSFER -> "किस सोर्स से भेज रहे हैं? (From)"
                        else -> "किस सोर्स से खर्च किया?"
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

            // To Source Selection (Only for TRANSFER)
            if (type == TxType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "किस सोर्स में पैसा जाएगा? (To)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (sources.size < 2) {
                        Text(
                            text = "ट्रांसफर के लिए कम से कम 2 सोर्स होने चाहिए।",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            sources.filter { it.id != selectedSourceId }.forEach { src ->
                                FilterChip(
                                    selected = selectedToSourceId == src.id,
                                    onClick = {
                                        selectedToSourceId = src.id
                                        errorMessage = ""
                                    },
                                    label = { Text(src.name) }
                                )
                            }
                        }
                    }
                }
            }

            // Title / Purpose
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = {
                    Text(
                        when (type) {
                            TxType.INCOME -> "किसने भेजा / कहाँ से आया"
                            TxType.TRANSFER -> "विवरण (वैकल्पिक)"
                            else -> "किस काम के लिए खर्च किया"
                        }
                    )
                },
                placeholder = {
                    Text(
                        when (type) {
                            TxType.INCOME -> "जैसे: सैलरी या राहुल ने भेजे"
                            TxType.TRANSFER -> "जैसे: ATM से निकाला या बैंक ट्रांसफर"
                            else -> "जैसे: सब्ज़ी और दूध"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Category chips (Hidden for Transfer)
            if (type != TxType.TRANSFER) {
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
            }

            // Date Picker
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("तारीख: ${Formatters.formatDate(dateMillis)}")
            }

            // Optional Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("अतिरिक्त नोट (वैकल्पिक)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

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

                val btnColor = when (type) {
                    TxType.INCOME -> IncomeGreen
                    TxType.TRANSFER -> TransferBlue
                    else -> ExpenseRed
                }

                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            errorMessage = "सही राशि दर्ज करें।"
                            return@Button
                        }
                        val fromSrc = sources.firstOrNull { it.id == selectedSourceId }
                        if (fromSrc == null) {
                            errorMessage = "कृपया सोर्स चुनें।"
                            return@Button
                        }
                        val toSrc = if (type == TxType.TRANSFER) {
                            sources.firstOrNull { it.id == selectedToSourceId && it.id != fromSrc.id }
                        } else null

                        if (type == TxType.TRANSFER && toSrc == null) {
                            errorMessage = "ट्रांसफर के लिए दूसरा अलग सोर्स चुनें।"
                            return@Button
                        }

                        val defaultTitle = if (type == TxType.TRANSFER && toSrc != null) {
                            "${fromSrc.name} → ${toSrc.name}"
                        } else {
                            category
                        }

                        onSave(
                            TransactionEntity(
                                id = existing?.id ?: 0L,
                                type = type,
                                amount = amt,
                                title = title.trim().ifBlank { defaultTitle },
                                category = if (type == TxType.TRANSFER) "सेल्फ ट्रांसफर" else category,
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
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = btnColor,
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
