package com.financegrowth.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.financegrowth.app.R
import com.financegrowth.app.data.TransactionEntity
import com.financegrowth.app.data.TxType
import com.financegrowth.app.ui.theme.BrandBlue
import com.financegrowth.app.ui.theme.BrandBlueDeep
import com.financegrowth.app.ui.theme.ExpenseRed
import com.financegrowth.app.ui.theme.IncomeGreen
import com.financegrowth.app.ui.theme.TransferBlue
import com.financegrowth.app.ui.theme.UdhaarPurple
import com.financegrowth.app.ui.theme.WarningAmber
import com.financegrowth.app.util.Formatters
import com.financegrowth.app.util.LocalStrings
import com.financegrowth.app.viewmodel.BalanceSummary
import com.financegrowth.app.viewmodel.SourceWithBalance
import com.financegrowth.app.viewmodel.UdhaarSummary

@Composable
fun HomeScreen(
    summary: BalanceSummary,
    udhaarSummary: UdhaarSummary,
    sourcesWithBalance: List<SourceWithBalance>,
    transactions: List<TransactionEntity>,
    monthlyBudget: Double,
    hideBalance: Boolean,
    onToggleHideBalance: () -> Unit,
    onAddSource: () -> Unit,
    onEditSource: (SourceWithBalance) -> Unit,
    onOpenSourceHistory: (Long) -> Unit,
    onQuickAction: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransactions: (List<TransactionEntity>, Boolean) -> Unit,
    onOpenUdhaar: () -> Unit,
    onOpenHistory: () -> Unit,
    onEditBudget: () -> Unit
) {
    val s = LocalStrings.current
    val recentTx = remember(transactions) { transactions.take(8) }

    // 0 = Today, 1 = This Month, 2 = All Time
    var summaryPeriod by remember { mutableIntStateOf(1) }

    // Multi-select state for recent transactions
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val inSelectionMode = selectedIds.isNotEmpty()

    val selectedTxList = remember(recentTx, selectedIds) {
        recentTx.filter { it.id in selectedIds }
    }

    val shownIncome = when (summaryPeriod) {
        0 -> summary.todayIncome
        1 -> summary.currentMonthIncome
        else -> summary.totalIncome
    }
    val shownExpense = when (summaryPeriod) {
        0 -> summary.todayExpense
        1 -> summary.currentMonthExpense
        else -> summary.totalExpense
    }

    fun maskOrFormat(amount: Double): String = if (hideBalance) "₹•••••" else Formatters.formatRupee(amount)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Royal Blue Hero Card with Eye (Hide Balance) button + Today / Month / All Time Stat Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(BrandBlue, BrandBlueDeep)))
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_app_logo),
                                contentDescription = "Finance Growth",
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column {
                                Text(
                                    text = s.totalBalance,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = maskOrFormat(summary.totalBalance),
                                    color = Color.White,
                                    fontSize = 29.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(onClick = onToggleHideBalance) {
                            Icon(
                                imageVector = if (hideBalance) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }

                // Today | This Month | All Time segmented switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val periodLabels = listOf(s.periodToday, s.periodMonth, s.periodAll)
                    periodLabels.forEachIndexed { idx, label ->
                        val active = summaryPeriod == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) BrandBlue else Color.Transparent)
                                .clickable { summaryPeriod = idx }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroStatCard(
                        title = s.totalIncome,
                        amount = maskOrFormat(shownIncome),
                        icon = Icons.Default.ArrowUpward,
                        accent = IncomeGreen,
                        modifier = Modifier.weight(1f)
                    )
                    HeroStatCard(
                        title = s.totalExpense,
                        amount = maskOrFormat(shownExpense),
                        icon = Icons.Default.ArrowDownward,
                        accent = ExpenseRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. My Sources Section (Tap card = Source Passbook in History; Tap pencil = Edit Source)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = s.mySources,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onAddSource) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.addSource, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (sourcesWithBalance.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = s.addFirstSourceTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = s.addFirstSourceDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onAddSource,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White)
                            ) {
                                Text(s.createFirstSource, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        sourcesWithBalance.forEach { item ->
                            CompactSourceCard(
                                item = item,
                                hideBalance = hideBalance,
                                onOpenHistory = { onOpenSourceHistory(item.source.id) },
                                onEdit = { onEditSource(item) }
                            )
                        }
                    }
                }
            }
        }

        // 3. 3 Vibrant Action Buttons: Income / Expense / Transfer
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    label = s.income,
                    icon = Icons.Default.Add,
                    bgColor = IncomeGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickAction(TxType.INCOME) }
                )
                QuickActionTile(
                    label = s.expense,
                    icon = Icons.Default.Remove,
                    bgColor = ExpenseRed,
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickAction(TxType.EXPENSE) }
                )
                QuickActionTile(
                    label = s.transfer,
                    icon = Icons.Default.SwapHoriz,
                    bgColor = TransferBlue,
                    modifier = Modifier.weight(1f),
                    onClick = { onQuickAction(TxType.TRANSFER) }
                )
            }
        }

        // 4. Compact Udhaar Due Reminder Banner
        if (udhaarSummary.urgentDueCount > 0) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(UdhaarPurple.copy(alpha = 0.14f))
                        .border(1.dp, UdhaarPurple.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenUdhaar)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(UdhaarPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${udhaarSummary.urgentDueCount}",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        text = s.udhaarDueAlertHome,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = UdhaarPurple)
                }
            }
        }

        // 5. Monthly Budget Progress Card
        if (monthlyBudget > 0.0) {
            item {
                val ratio = (summary.currentMonthExpense / monthlyBudget).toFloat().coerceIn(0f, 1f)
                val pct = ((summary.currentMonthExpense / monthlyBudget) * 100.0).toInt()
                val barColor = when {
                    pct >= 100 -> ExpenseRed
                    pct >= 80 -> WarningAmber
                    else -> IncomeGreen
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(WarningAmber.copy(alpha = 0.12f))
                        .border(1.dp, WarningAmber.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onEditBudget)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${s.monthlyBudget}: ${Formatters.formatRupee(monthlyBudget)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = barColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // 6. Recent Transactions Header OR Multi-Select Action Bar
        item {
            if (inSelectionMode) {
                SelectionActionBar(
                    selectedCount = selectedTxList.size,
                    selectedTotalAmount = selectedTxList.sumOf { it.amount },
                    onSelectAll = { selectedIds = recentTx.map { it.id }.toSet() },
                    onDeleteClick = { showDeleteDialog = true },
                    onClearSelection = { selectedIds = emptySet() }
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = s.recentTransactions,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (recentTx.isNotEmpty()) {
                            Text(
                                text = s.longPressHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (transactions.isNotEmpty()) {
                        TextButton(onClick = onOpenHistory) {
                            Text(s.seeAll, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (recentTx.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = s.noTransactionsHome,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(recentTx, key = { it.id }) { tx ->
                val isSelected = tx.id in selectedIds
                TransactionRowItem(
                    tx = tx,
                    isSelected = isSelected,
                    onClick = {
                        if (inSelectionMode) {
                            selectedIds = if (isSelected) selectedIds - tx.id else selectedIds + tx.id
                        } else if (tx.type == TxType.UDHAAR_IN || tx.type == TxType.UDHAAR_OUT) {
                            onOpenUdhaar()
                        } else {
                            onEditTransaction(tx)
                        }
                    },
                    onLongClick = {
                        selectedIds = if (isSelected) selectedIds - tx.id else selectedIds + tx.id
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDeleteDialog && selectedTxList.isNotEmpty()) {
        val allUdhaar = selectedTxList.all { it.type == TxType.UDHAAR_IN || it.type == TxType.UDHAAR_OUT }
        DeleteWithBalanceOptionDialog(
            itemCount = selectedTxList.size,
            defaultUpdateBalance = !allUdhaar,
            onDismiss = { showDeleteDialog = false },
            onConfirm = { updateBal ->
                showDeleteDialog = false
                onDeleteTransactions(selectedTxList, updateBal)
                selectedIds = emptySet()
            }
        )
    }
}

@Composable
fun HeroStatCard(
    title: String,
    amount: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.13f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = amount,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactSourceCard(
    item: SourceWithBalance,
    hideBalance: Boolean,
    onOpenHistory: () -> Unit,
    onEdit: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(108.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenHistory)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SourceBadge(
                iconKey = item.source.iconKey,
                colorHex = item.source.colorHex,
                name = item.source.name,
                size = 40.dp
            )
            Text(
                text = item.source.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (hideBalance) "₹••••" else Formatters.formatRupee(item.currentBalance),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (item.currentBalance < 0) ExpenseRed else MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Top-right Edit pencil button (opens Edit Source dialog)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                .clickable(onClick = onEdit),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    bgColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionRowItem(
    tx: TransactionEntity,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val s = LocalStrings.current
    val catMeta = Formatters.categoryMetaFor(tx.category)

    val badgeColor: Color
    val badgeIcon: ImageVector
    val amountText: String
    val amountColor: Color

    when (tx.type) {
        TxType.INCOME -> {
            badgeColor = IncomeGreen
            badgeIcon = Icons.Default.ArrowUpward
            amountText = "+${Formatters.formatRupee(tx.amount)}"
            amountColor = IncomeGreen
        }
        TxType.TRANSFER -> {
            badgeColor = TransferBlue
            badgeIcon = Icons.Default.SwapHoriz
            amountText = "⇄ ${Formatters.formatRupee(tx.amount)}"
            amountColor = TransferBlue
        }
        TxType.UDHAAR_IN -> {
            badgeColor = UdhaarPurple
            badgeIcon = Icons.Default.Handshake
            amountText = "+${Formatters.formatRupee(tx.amount)}"
            amountColor = UdhaarPurple
        }
        TxType.UDHAAR_OUT -> {
            badgeColor = UdhaarPurple
            badgeIcon = Icons.Default.Handshake
            amountText = "-${Formatters.formatRupee(tx.amount)}"
            amountColor = UdhaarPurple
        }
        else -> {
            badgeColor = catMeta.color
            badgeIcon = catMeta.icon
            amountText = "-${Formatters.formatRupee(tx.amount)}"
            amountColor = ExpenseRed
        }
    }

    val subSource = if (tx.type == TxType.TRANSFER) {
        "${tx.sourceName} → ${tx.toSourceName}"
    } else {
        tx.sourceName
    }

    val rowBg = if (isSelected) BrandBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
    val rowBorder = if (isSelected) BrandBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(rowBg)
            .border(if (isSelected) 1.5.dp else 1.dp, rowBorder, RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (isSelected) BrandBlue else badgeColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Default.CheckCircle else badgeIcon,
                contentDescription = null,
                tint = if (isSelected) Color.White else badgeColor,
                modifier = Modifier.size(21.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.title.ifBlank { catMeta.label(s.isHindi) },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$subSource • ${Formatters.formatDate(tx.dateMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = amountText,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.ExtraBold,
            color = amountColor,
            maxLines = 1
        )
    }
}
