package com.financegrowth.app.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financegrowth.app.data.SourceEntity
import com.financegrowth.app.data.UdhaarEntity
import com.financegrowth.app.data.UdhaarType
import com.financegrowth.app.ui.theme.BrandBlue
import com.financegrowth.app.ui.theme.ExpenseRed
import com.financegrowth.app.ui.theme.IncomeGreen
import com.financegrowth.app.ui.theme.UdhaarPurple
import com.financegrowth.app.ui.theme.WarningAmber
import com.financegrowth.app.util.DueStatus
import com.financegrowth.app.util.Formatters
import com.financegrowth.app.util.LocalStrings
import com.financegrowth.app.viewmodel.UdhaarSummary
import java.util.Calendar

@Composable
fun UdhaarScreen(
    udhaarList: List<UdhaarEntity>,
    udhaarSummary: UdhaarSummary,
    sources: List<SourceEntity>,
    onAddUdhaar: (UdhaarEntity) -> Unit,
    onSettleUdhaar: (UdhaarEntity, Double, SourceEntity) -> Unit,
    onDeleteUdhaar: (UdhaarEntity) -> Unit,
    onNeedSourceToast: () -> Unit
) {
    val s = LocalStrings.current
    // 0 = All Active, 1 = To Receive (Given), 2 = To Pay (Taken), 3 = Settled History
    var filterTab by remember { mutableIntStateOf(0) }
    var showAddSheetType by remember { mutableStateOf<String?>(null) }
    var settleTarget by remember { mutableStateOf<UdhaarEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<UdhaarEntity?>(null) }

    val filtered = remember(udhaarList, filterTab) {
        when (filterTab) {
            1 -> udhaarList.filter { !it.isSettled && it.type == UdhaarType.GIVEN }
            2 -> udhaarList.filter { !it.isSettled && it.type == UdhaarType.TAKEN }
            3 -> udhaarList.filter { it.isSettled }
            else -> udhaarList.filter { !it.isSettled }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Summary Cards: To Receive & To Pay
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroStatCard(
                    title = s.toReceive,
                    amount = Formatters.formatRupee(udhaarSummary.totalToReceive),
                    icon = Icons.Default.ArrowDownward,
                    accent = IncomeGreen,
                    modifier = Modifier.weight(1f)
                )
                HeroStatCard(
                    title = s.toPay,
                    amount = Formatters.formatRupee(udhaarSummary.totalToPay),
                    icon = Icons.Default.ArrowUpward,
                    accent = ExpenseRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2. Two Action Buttons: Udhaar Taken (Red) & Udhaar Given (Purple)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (sources.isEmpty()) onNeedSourceToast() else showAddSheetType = UdhaarType.TAKEN
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed, contentColor = Color.White)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(s.udhaarTakenBtn, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                Button(
                    onClick = {
                        if (sources.isEmpty()) onNeedSourceToast() else showAddSheetType = UdhaarType.GIVEN
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = UdhaarPurple, contentColor = Color.White)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(s.udhaarGivenBtn, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // 3. 4 Clean Filter Pills: All | To Receive | To Pay | Settled History
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(s.filterAll, s.filterGiven, s.filterTaken, s.filterSettled)
                tabs.forEachIndexed { idx, label ->
                    val selected = filterTab == idx
                    FilterChip(
                        selected = selected,
                        onClick = { filterTab = idx },
                        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // 4. List of Udhaar Records
        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Handshake,
                            contentDescription = null,
                            tint = UdhaarPurple.copy(alpha = 0.65f),
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = if (filterTab == 3) s.udhaarEmptySettled else s.udhaarEmptyActive,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { record ->
                UdhaarRecordCard(
                    record = record,
                    onSettleClick = {
                        if (sources.isEmpty()) onNeedSourceToast() else settleTarget = record
                    },
                    onDeleteClick = { deleteTarget = record }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    // Add Udhaar ModalBottomSheet
    showAddSheetType?.let { initialType ->
        AddUdhaarSheet(
            initialType = initialType,
            sources = sources,
            onDismiss = { showAddSheetType = null },
            onSave = { rec ->
                onAddUdhaar(rec)
                showAddSheetType = null
            }
        )
    }

    // 1-Tap Full/Partial Settle Dialog
    settleTarget?.let { target ->
        SettleUdhaarDialog(
            record = target,
            sources = sources,
            onDismiss = { settleTarget = null },
            onConfirm = { amount, src ->
                onSettleUdhaar(target, amount, src)
                settleTarget = null
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text(s.delete, fontWeight = FontWeight.Bold) },
            text = { Text("${target.personName} (${Formatters.formatRupee(target.amount)})") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteUdhaar(target)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                ) {
                    Text(s.delete, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun UdhaarRecordCard(
    record: UdhaarEntity,
    onSettleClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val s = LocalStrings.current
    val isTaken = record.type == UdhaarType.TAKEN
    val accent = if (record.isSettled) IncomeGreen else if (isTaken) ExpenseRed else UdhaarPurple
    val typePillText = if (record.isSettled) {
        s.settledBadge
    } else if (isTaken) {
        s.toPay
    } else {
        s.toReceive
    }

    val dueStatus = if (record.isSettled) DueStatus.NONE else Formatters.evaluateDueStatus(record.dateMillis, record.dueDateMillis)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = record.personName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = typePillText,
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = Formatters.formatRupee(if (record.isSettled) record.amount else record.remainingAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }

            if (!record.isSettled && record.settledAmount > 0.0) {
                Text(
                    text = "${s.remainingLabel}: ${Formatters.formatRupee(record.remainingAmount)} / ${Formatters.formatRupee(record.amount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${record.sourceName} • ${Formatters.formatDate(record.dateMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (record.note.isNotBlank()) {
                Text(
                    text = record.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Smart Due-Date Badge (only for active loans with a due date)
            if (!record.isSettled && record.dueDateMillis != null && dueStatus != DueStatus.NONE) {
                val dueColor: Color
                val dueLabel: String
                when (dueStatus) {
                    DueStatus.OVERDUE -> {
                        dueColor = ExpenseRed
                        dueLabel = "${s.dueOverdue} (${Formatters.formatDate(record.dueDateMillis)})"
                    }
                    DueStatus.DUE_TODAY -> {
                        dueColor = ExpenseRed
                        dueLabel = s.dueToday
                    }
                    DueStatus.DUE_TOMORROW -> {
                        dueColor = WarningAmber
                        dueLabel = s.dueTomorrow
                    }
                    else -> {
                        dueColor = MaterialTheme.colorScheme.onSurfaceVariant
                        dueLabel = "${s.dueOn}: ${Formatters.formatDate(record.dueDateMillis)}"
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(dueColor.copy(alpha = 0.13f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = dueColor, modifier = Modifier.size(14.dp))
                    Text(text = dueLabel, color = dueColor, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (record.isSettled && record.settledDateMillis != null) {
                Text(
                    text = "${s.settledBadge}: ${Formatters.formatDate(record.settledDateMillis)}" +
                        if (record.settledSourceName.isNotBlank()) " • ${record.settledSourceName}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = IncomeGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Bottom Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (!record.isSettled) {
                    Button(
                        onClick = onSettleClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTaken) IncomeGreen else BrandBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isTaken) s.markPaid else s.markReceived,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                IconButton(onClick = onDeleteClick, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = s.delete,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddUdhaarSheet(
    initialType: String,
    sources: List<SourceEntity>,
    onDismiss: () -> Unit,
    onSave: (UdhaarEntity) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember { mutableStateOf(initialType) }
    var personName by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedSource by remember { mutableStateOf(sources.firstOrNull()) }
    var sourceExpanded by remember { mutableStateOf(false) }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var dueDateMillis by remember { mutableStateOf<Long?>(null) }
    var hasError by remember { mutableStateOf(false) }

    fun pickDate(initial: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = initial }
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
                text = s.udhaarTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Toggle Taken (Red) vs Given (Purple)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val takenSelected = type == UdhaarType.TAKEN
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (takenSelected) ExpenseRed else ExpenseRed.copy(alpha = 0.12f))
                        .clickable { type = UdhaarType.TAKEN }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = s.udhaarTakenBtn,
                        color = if (takenSelected) Color.White else ExpenseRed,
                        fontWeight = FontWeight.Bold
                    )
                }

                val givenSelected = type == UdhaarType.GIVEN
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (givenSelected) UdhaarPurple else UdhaarPurple.copy(alpha = 0.12f))
                        .clickable { type = UdhaarType.GIVEN }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = s.udhaarGivenBtn,
                        color = if (givenSelected) Color.White else UdhaarPurple,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedTextField(
                value = personName,
                onValueChange = { personName = it; hasError = false },
                label = { Text(s.personNameLabel) },
                placeholder = { Text(s.personNamePlaceholder) },
                isError = hasError && personName.isBlank(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val cleaned = input.filter { it.isDigit() || it == '.' }
                    if (cleaned.count { it == '.' } <= 1) {
                        amountText = cleaned
                        hasError = false
                    }
                },
                label = { Text(s.amountLabel) },
                placeholder = { Text("0") },
                isError = hasError && (amountText.toDoubleOrNull() ?: 0.0) <= 0.0,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            SourceSelectorField(
                label = if (type == UdhaarType.TAKEN) s.incomeSource else s.expenseSource,
                selected = selectedSource,
                sources = sources,
                expanded = sourceExpanded,
                onExpandedChange = { sourceExpanded = it },
                onSelect = { selectedSource = it }
            )

            // Date Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .clickable { pickDate(dateMillis) { dateMillis = it } }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = BrandBlue)
                Column {
                    Text(s.dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Formatters.formatDate(dateMillis), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                }
            }

            // Optional Return / Due Date Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .clickable { pickDate(dueDateMillis ?: System.currentTimeMillis()) { dueDateMillis = it } }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = UdhaarPurple)
                    Column {
                        Text(s.dueDateOptional, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = dueDateMillis?.let { Formatters.formatDate(it) } ?: s.noDueDate,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (dueDateMillis != null) {
                    IconButton(onClick = { dueDateMillis = null }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(s.noteLabel) },
                placeholder = { Text(s.notePlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    val src = selectedSource
                    if (personName.isBlank() || amt == null || amt <= 0.0 || src == null) {
                        hasError = true
                        return@Button
                    }
                    onSave(
                        UdhaarEntity(
                            type = type,
                            personName = personName.trim(),
                            amount = amt,
                            sourceId = src.id,
                            sourceName = src.name,
                            dateMillis = dateMillis,
                            dueDateMillis = dueDateMillis,
                            note = note.trim()
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (type == UdhaarType.TAKEN) ExpenseRed else UdhaarPurple,
                    contentColor = Color.White
                )
            ) {
                Text(s.save, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettleUdhaarDialog(
    record: UdhaarEntity,
    sources: List<SourceEntity>,
    onDismiss: () -> Unit,
    onConfirm: (Double, SourceEntity) -> Unit
) {
    val s = LocalStrings.current
    val isTaken = record.type == UdhaarType.TAKEN
    var payText by remember {
        mutableStateOf(
            if (record.remainingAmount % 1.0 == 0.0) record.remainingAmount.toLong().toString()
            else record.remainingAmount.toString()
        )
    }
    var selectedSource by remember {
        mutableStateOf(sources.firstOrNull { it.id == record.sourceId } ?: sources.firstOrNull())
    }
    var sourceExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (isTaken) s.settleDialogTitlePay else s.settleDialogTitleReceive,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${record.personName} • ${s.remainingLabel}: ${Formatters.formatRupee(record.remainingAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = payText,
                    onValueChange = { input ->
                        val cleaned = input.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) payText = cleaned
                    },
                    label = { Text(s.settleAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                SourceSelectorField(
                    label = if (isTaken) s.settleSourcePay else s.settleSourceReceive,
                    selected = selectedSource,
                    sources = sources,
                    expanded = sourceExpanded,
                    onExpandedChange = { sourceExpanded = it },
                    onSelect = { selectedSource = it }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amt = payText.toDoubleOrNull()
                    val src = selectedSource
                    if (amt != null && amt > 0.0 && src != null) {
                        onConfirm(amt, src)
                    }
                }
            ) {
                Text(s.settleConfirmBtn, fontWeight = FontWeight.Bold, color = IncomeGreen)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
