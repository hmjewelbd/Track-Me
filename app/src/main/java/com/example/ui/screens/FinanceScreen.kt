package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pending
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LedgerTransaction
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.model.currentMonthKey
import com.example.data.model.formatBanglaDigits
import com.example.data.model.formatBdt
import com.example.data.model.formatBengaliDateLabel
import com.example.data.model.formatBengaliMonthLabel
import com.example.data.model.todayDateKey
import com.example.ui.theme.LocalSemanticFinanceColors
import com.example.ui.theme.PlusJakartaFamily
import com.example.ui.viewmodel.FinanceSummary

private enum class LedgerFilter(val labelBn: String) {
    ALL("সব"),
    INCOME("আয়"),
    EXPENSE("ব্যয়"),
    SAVINGS_DEPOSIT("জমা ও সঞ্চয়"),
    DUES("বকেয়া / পাওনা")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    profile: UserProfile?,
    summary: FinanceSummary,
    transactions: List<LedgerTransaction>,
    autoOpenAddSheet: Boolean,
    onAutoOpenConsumed: () -> Unit,
    onSaveTransaction: (LedgerTransaction) -> Unit,
    onToggleSettled: (LedgerTransaction) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onUpdateBudget: (displayName: String, budget: Double, cash: Double, savings: Double) -> Unit
) {
    val semantic = LocalSemanticFinanceColors.current
    var filter by remember { mutableStateOf(LedgerFilter.ALL) }
    var showTxSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(autoOpenAddSheet) {
        if (autoOpenAddSheet) {
            editingTx = null
            showTxSheet = true
            onAutoOpenConsumed()
        }
    }

    val filteredTxs = remember(transactions, filter) {
        when (filter) {
            LedgerFilter.ALL -> transactions
            LedgerFilter.INCOME -> transactions.filter { it.type == TransactionType.INCOME.name }
            LedgerFilter.EXPENSE -> transactions.filter { it.type == TransactionType.EXPENSE.name }
            LedgerFilter.SAVINGS_DEPOSIT -> transactions.filter {
                it.type == TransactionType.DEPOSIT.name || it.type == TransactionType.SAVINGS.name
            }
            LedgerFilter.DUES -> transactions.filter {
                it.type == TransactionType.DUE_RECEIVABLE.name || it.type == TransactionType.DUE_PAYABLE.name
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Budget Tracker Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${formatBengaliMonthLabel(summary.monthKey)} • বাজেট ট্র্যাকার",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatBdt(summary.budgetRemaining),
                                    fontFamily = PlusJakartaFamily,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = if (summary.budgetRemaining < 0) semantic.expense else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (summary.budgetRemaining < 0) "বাজেট অতিক্রম করেছে" else "অবশিষ্ট বাজেট",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { showBudgetDialog = true },
                                modifier = Modifier.testTag("edit_budget_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "বাজেট সম্পাদনা করুন",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { summary.budgetUsedRatio.coerceIn(0f, 1f) },
                            color = if (summary.budgetUsedRatio > 1f) semantic.expense else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "মোট বাজেট: ${formatBdt(summary.monthlyBudget)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "খরচ: ${formatBdt(summary.totalExpense)} (${formatBanglaDigits((summary.budgetUsedRatio * 100).toInt().toString())}%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (summary.budgetUsedRatio > 0.9f) semantic.expense else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Cashflow Comparison Bar Chart Canvas
            item {
                CashflowBreakdownCard(summary = summary)
            }

            // Compact 4-pillar Accounting Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniLedgerChip(
                        label = "আয়",
                        value = formatBdt(summary.totalIncome),
                        tint = semantic.income,
                        modifier = Modifier.weight(1f)
                    )
                    MiniLedgerChip(
                        label = "ব্যয়",
                        value = formatBdt(summary.totalExpense),
                        tint = semantic.expense,
                        modifier = Modifier.weight(1f)
                    )
                    MiniLedgerChip(
                        label = "নগদ",
                        value = formatBdt(summary.netCashOnHand),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniLedgerChip(
                        label = "মোট জমা",
                        value = formatBdt(summary.totalDeposit),
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    MiniLedgerChip(
                        label = "সঞ্চয়",
                        value = formatBdt(summary.cumulativeSavings),
                        tint = semantic.savings,
                        modifier = Modifier.weight(1f)
                    )
                    MiniLedgerChip(
                        label = "বকেয়া",
                        value = formatBdt(summary.unpaidPayable),
                        tint = semantic.due,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LedgerFilter.entries.forEach { tab ->
                        FilterChip(
                            selected = filter == tab,
                            onClick = { filter = tab },
                            label = { Text(tab.labelBn) }
                        )
                    }
                }
            }

            if (filteredTxs.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "কোনো লেনদেন পাওয়া যায়নি",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "আয়, ব্যয়, জমা, সঞ্চয় বা বকেয়া যোগ করতে '+' চাপুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredTxs, key = { it.id.ifBlank { it.hashCode().toString() } }) { tx ->
                    TransactionRowCard(
                        tx = tx,
                        onEdit = {
                            editingTx = tx
                            showTxSheet = true
                        },
                        onToggleSettled = { onToggleSettled(tx) },
                        onDelete = { onDeleteTransaction(tx.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingTx = null
                showTxSheet = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_transaction_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "নতুন লেনদেন যোগ করুন")
        }
    }

    if (showTxSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showTxSheet = false }, sheetState = sheetState) {
            TransactionEditorSheet(
                initial = editingTx,
                onDismiss = { showTxSheet = false },
                onSave = { tx ->
                    onSaveTransaction(tx)
                    showTxSheet = false
                }
            )
        }
    }

    if (showBudgetDialog) {
        BudgetEditDialog(
            profile = profile,
            onDismiss = { showBudgetDialog = false },
            onSave = { name, budget, cash, savings ->
                onUpdateBudget(name, budget, cash, savings)
                showBudgetDialog = false
            }
        )
    }
}

@Composable
private fun CashflowBreakdownCard(summary: FinanceSummary) {
    val semantic = LocalSemanticFinanceColors.current
    val maxVal = maxOf(
        summary.totalIncome,
        summary.totalExpense,
        summary.totalSavings,
        summary.unpaidPayable,
        1.0
    )
    val bars = listOf(
        Triple("আয়", summary.totalIncome, semantic.income),
        Triple("ব্যয়", summary.totalExpense, semantic.expense),
        Triple("সঞ্চয়", summary.totalSavings, semantic.savings),
        Triple("বকেয়া", summary.unpaidPayable, semantic.due)
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "মাসিক লেনদেনের তুলনা",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
            ) {
                val count = bars.size
                val spacing = 18.dp.toPx()
                val barWidth = (size.width - spacing * (count - 1)) / count
                bars.forEachIndexed { idx, (_, amount, color) ->
                    val ratio = (amount / maxVal).toFloat().coerceIn(0.06f, 1f)
                    val x = idx * (barWidth + spacing)
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    val barH = size.height * ratio
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, size.height - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                bars.forEach { (label, _, color) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniLedgerChip(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tint.copy(alpha = 0.11f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1
            )
            Text(
                text = value,
                fontFamily = PlusJakartaFamily,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TransactionRowCard(
    tx: LedgerTransaction,
    onEdit: () -> Unit,
    onToggleSettled: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = LocalSemanticFinanceColors.current
    val type = TransactionType.fromRaw(tx.type)
    val method = PaymentMethod.fromRaw(tx.paymentMethod)
    val (icon, tint, container) = when (type) {
        TransactionType.INCOME -> Triple(Icons.Rounded.ArrowDownward, semantic.income, semantic.incomeContainer)
        TransactionType.EXPENSE -> Triple(Icons.Rounded.ArrowUpward, semantic.expense, semantic.expenseContainer)
        TransactionType.DEPOSIT -> Triple(Icons.Rounded.AccountBalance, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer)
        TransactionType.SAVINGS -> Triple(Icons.Rounded.Savings, semantic.savings, semantic.savingsContainer)
        TransactionType.DUE_RECEIVABLE -> Triple(Icons.Rounded.Pending, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer)
        TransactionType.DUE_PAYABLE -> Triple(Icons.Rounded.Pending, semantic.due, semantic.dueContainer)
    }
    val isDue = type == TransactionType.DUE_RECEIVABLE || type == TransactionType.DUE_PAYABLE

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEdit)
            .testTag("transaction_item_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = type.labelBn, tint = tint, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${type.labelBn} • ${method.labelBn} • ${formatBengaliDateLabel(tx.dateKey)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatBdt(tx.amount),
                        fontFamily = PlusJakartaFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tint
                    )
                    if (isDue) {
                        Text(
                            text = if (tx.settled) "পরিশোধিত" else "বাকি",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (tx.settled) semantic.income else semantic.due
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "লেনদেন মুছুন",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (isDue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onToggleSettled,
                        modifier = Modifier.testTag("toggle_due_settled_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (tx.settled) "আবার বাকি করুন" else "পরিশোধিত চিহ্নিত করুন")
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionEditorSheet(
    initial: LedgerTransaction?,
    onDismiss: () -> Unit,
    onSave: (LedgerTransaction) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var amountText by remember { mutableStateOf(initial?.amount?.let { if (it > 0) it.toInt().toString() else "" } ?: "") }
    var type by remember { mutableStateOf(TransactionType.fromRaw(initial?.type)) }
    var category by remember { mutableStateOf(initial?.category ?: "সাধারণ") }
    var method by remember { mutableStateOf(PaymentMethod.fromRaw(initial?.paymentMethod)) }
    var settled by remember { mutableStateOf(initial?.settled ?: true) }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val isDue = type == TransactionType.DUE_RECEIVABLE || type == TransactionType.DUE_PAYABLE

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (initial == null) "নতুন লেনদেন যোগ করুন" else "লেনদেন সম্পাদনা",
            style = MaterialTheme.typography.headlineMedium
        )
        Text("লেনদেনের ধরন", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TransactionType.entries.forEach { t ->
                FilterChip(
                    selected = type == t,
                    onClick = {
                        type = t
                        if (t == TransactionType.DUE_RECEIVABLE || t == TransactionType.DUE_PAYABLE) {
                            if (initial == null) settled = false
                        } else {
                            settled = true
                        }
                    },
                    label = { Text(t.labelBn) }
                )
            }
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it; errorMsg = null },
            label = { Text("বিবরণ / খাতের নাম *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("tx_title_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' }; errorMsg = null },
                label = { Text("টাকার পরিমাণ (৳) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("tx_amount_input")
            )
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("ক্যাটাগরি") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }
        Text("পেমেন্ট মাধ্যম", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PaymentMethod.entries.forEach { pm ->
                FilterChip(
                    selected = method == pm,
                    onClick = { method = pm },
                    label = { Text(pm.labelBn) }
                )
            }
        }
        if (isDue) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("এটি কি পরিশোধিত হয়ে গেছে?", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = settled, onCheckedChange = { settled = it })
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("অতিরিক্ত নোট (ঐচ্ছিক)") },
            maxLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        errorMsg?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("বাতিল") }
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    if (title.isBlank()) {
                        errorMsg = "অনুগ্রহ করে বিবরণ লিখুন"
                        return@Button
                    }
                    if (amount <= 0.0) {
                        errorMsg = "সঠিক টাকার পরিমাণ লিখুন (০ এর বেশি)"
                        return@Button
                    }
                    onSave(
                        LedgerTransaction(
                            id = initial?.id ?: "",
                            userId = initial?.userId ?: "",
                            title = title.trim(),
                            type = type.name,
                            amount = amount,
                            category = category.trim().ifBlank { "সাধারণ" },
                            paymentMethod = method.name,
                            settled = settled,
                            dateKey = initial?.dateKey ?: todayDateKey(),
                            monthKey = initial?.monthKey ?: currentMonthKey(),
                            note = note.trim().ifBlank { null }
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("save_transaction_button")
            ) {
                Text("সংরক্ষণ করুন")
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun BudgetEditDialog(
    profile: UserProfile?,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double, Double) -> Unit
) {
    var budgetText by remember { mutableStateOf((profile?.monthlyBudget ?: 25000.0).toInt().toString()) }
    var cashText by remember { mutableStateOf((profile?.cashBalance ?: 0.0).toInt().toString()) }
    var savingsText by remember { mutableStateOf((profile?.savingsBalance ?: 0.0).toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("মাসিক বাজেট ও ব্যালেন্স") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("মাসিক বাজেট (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = cashText,
                    onValueChange = { cashText = it.filter { c -> c.isDigit() || c == '.' || c == '-' } },
                    label = { Text("শুরুর নগদ ব্যালেন্স (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = savingsText,
                    onValueChange = { savingsText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("পূর্বের মোট সঞ্চয় (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    profile?.displayName ?: "ব্যবহারকারী",
                    budgetText.toDoubleOrNull() ?: 25000.0,
                    cashText.toDoubleOrNull() ?: 0.0,
                    savingsText.toDoubleOrNull() ?: 0.0
                )
            }) { Text("আপডেট করুন") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
