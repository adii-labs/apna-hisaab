package com.financegrowth.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financegrowth.app.ui.theme.BrandBlue
import com.financegrowth.app.ui.theme.ExpenseRed
import com.financegrowth.app.util.Formatters
import com.financegrowth.app.util.LocalStrings

/**
 * Compact multi-select action bar shown on Home, History, or Udhaar when user long-presses items.
 * Displays live count + live sum of selected items, Select All, and Delete.
 */
@Composable
fun SelectionActionBar(
    selectedCount: Int,
    selectedTotalAmount: Double,
    onSelectAll: () -> Unit,
    onDeleteClick: () -> Unit,
    onClearSelection: () -> Unit
) {
    val s = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BrandBlue)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            IconButton(onClick = onClearSelection, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Close, contentDescription = s.cancel, tint = Color.White)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(
                    text = "$selectedCount ${s.selectedCount}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1
                )
                Text(
                    text = Formatters.formatRupee(selectedTotalAmount),
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onSelectAll, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.SelectAll, contentDescription = s.selectAll, tint = Color.White)
            }
            IconButton(onClick = onDeleteClick, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Delete, contentDescription = s.delete, tint = Color.White)
            }
        }
    }
}

/**
 * Confirmation dialog for deleting 1 or more transactions / Udhaar records,
 * with a clear checkbox asking whether to also update the Source (Bank/Cash) balance.
 */
@Composable
fun DeleteWithBalanceOptionDialog(
    itemCount: Int,
    defaultUpdateBalance: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (updateSourceBalance: Boolean) -> Unit
) {
    val s = LocalStrings.current
    var updateBalance by remember { mutableStateOf(defaultUpdateBalance) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "${s.deleteConfirmTitle} ($itemCount)",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = s.deleteConfirmMsg,
                    style = MaterialTheme.typography.bodyMedium
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .clickable { updateBalance = !updateBalance }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = updateBalance,
                        onCheckedChange = { updateBalance = it }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = s.updateSourceBalanceCheckbox,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = s.updateSourceBalanceHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(updateBalance) },
                colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
            ) {
                Text(s.delete, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        }
    )
}
