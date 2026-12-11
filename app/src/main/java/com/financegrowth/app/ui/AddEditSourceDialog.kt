package com.financegrowth.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.financegrowth.app.data.SourceEntity
import com.financegrowth.app.ui.theme.ExpenseRed
import com.financegrowth.app.util.LocalStrings
import com.financegrowth.app.util.SourcePresets

@Composable
fun AddEditSourceDialog(
    existing: SourceEntity? = null,
    existingCurrentBalance: Double? = null,
    onDismiss: () -> Unit,
    onSave: (SourceEntity, Double) -> Unit,
    onDelete: ((SourceEntity) -> Unit)? = null
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    val initialBal = existingCurrentBalance ?: existing?.openingBalance
    var balanceText by remember {
        mutableStateOf(
            initialBal?.let {
                if (it == 0.0) "" else if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var nameError by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val (detectedIcon, detectedColor) = remember(name) {
        SourcePresets.detectStyleFromName(name)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SourceBadge(
                    iconKey = detectedIcon,
                    colorHex = detectedColor,
                    name = name.ifBlank { "Bank" },
                    size = 38.dp
                )
                Text(
                    text = if (existing == null) s.newSourceTitle else s.editSourceTitle,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (existing == null) {
                    Text(
                        text = s.popularSuggestions,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SourcePresets.suggestions.forEach { preset ->
                            FilterChip(
                                selected = name.equals(preset.displayName, ignoreCase = true),
                                onClick = {
                                    name = preset.displayName
                                    nameError = false
                                },
                                label = { Text(preset.displayName) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameError = false },
                    label = { Text(s.sourceNameLabel) },
                    placeholder = { Text(s.sourceNamePlaceholder) },
                    isError = nameError,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { input ->
                        val cleaned = input.filter { it.isDigit() || it == '.' || it == '-' }
                        if (cleaned.count { it == '.' } <= 1 && cleaned.count { it == '-' } <= 1) {
                            balanceText = cleaned
                        }
                    },
                    label = { Text(s.openingBalanceLabel) },
                    placeholder = { Text(s.openingBalancePlaceholder) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (existing != null && onDelete != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.deleteSource)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        nameError = true
                        return@TextButton
                    }
                    val (iconKey, colorHex) = SourcePresets.detectStyleFromName(trimmed)
                    val desiredBal = balanceText.toDoubleOrNull() ?: 0.0
                    onSave(
                        SourceEntity(
                            id = existing?.id ?: 0L,
                            name = trimmed,
                            openingBalance = existing?.openingBalance ?: desiredBal,
                            iconKey = iconKey,
                            colorHex = colorHex,
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        ),
                        desiredBal
                    )
                    onDismiss()
                }
            ) {
                Text(if (existing == null) s.addBtn else s.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )

    if (showDeleteConfirm && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text(s.deleteSource, fontWeight = FontWeight.Bold) },
            text = { Text("${existing.name}\n\n${s.deleteSourceConfirm}") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existing)
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                ) {
                    Text(s.delete, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(s.cancel) }
            }
        )
    }
}
