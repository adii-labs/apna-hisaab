package com.merakharch.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import com.merakharch.app.data.SourceEntity
import com.merakharch.app.ui.theme.ExpenseRed
import com.merakharch.app.util.SourcePresets

@Composable
fun AddEditSourceDialog(
    existing: SourceEntity? = null,
    onDismiss: () -> Unit,
    onSave: (SourceEntity) -> Unit,
    onDelete: ((SourceEntity) -> Unit)? = null
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var balanceText by remember {
        mutableStateOf(
            existing?.openingBalance?.let {
                if (it == 0.0) "" else if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var nameError by remember { mutableStateOf(false) }

    val (detectedIcon, detectedColor) = remember(name) {
        SourcePresets.detectStyleFromName(name)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SourceBadge(
                    iconKey = detectedIcon,
                    colorHex = detectedColor,
                    name = name.ifBlank { "बैंक" },
                    size = 36.dp
                )
                Text(
                    text = if (existing == null) "नया सोर्स जोड़ें" else "सोर्स बदलें",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (existing == null) {
                    Text(
                        text = "पॉपुलर सुझाव (या खुद नाम लिखें):",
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
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    label = { Text("सोर्स का नाम") },
                    placeholder = { Text("जैसे: Union Bank, SBI, जेब में नकद") },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text("कृपया सोर्स का नाम लिखें") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { input ->
                        val cleaned = input.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) {
                            balanceText = cleaned
                        }
                    },
                    label = { Text("इसमें अभी कितना पैसा है (₹)") },
                    placeholder = { Text("जैसे: 5000 (खाली = ₹0)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (existing != null && onDelete != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    TextButton(
                        onClick = {
                            onDelete(existing)
                            onDismiss()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("यह सोर्स हटाएं")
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
                    val opening = balanceText.toDoubleOrNull() ?: 0.0
                    onSave(
                        SourceEntity(
                            id = existing?.id ?: 0L,
                            name = trimmed,
                            openingBalance = opening,
                            iconKey = iconKey,
                            colorHex = colorHex,
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                    onDismiss()
                }
            ) {
                Text(if (existing == null) "जोड़ें" else "सेव करें", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("रद्द करें")
            }
        }
    )
}
