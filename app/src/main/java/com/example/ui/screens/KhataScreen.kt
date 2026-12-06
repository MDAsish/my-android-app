package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.CustomerEntity
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductEntity
import com.example.data.model.SupplierEntity
import com.example.data.model.UserEntity
import com.example.data.repository.PurchaseItemInput
import com.example.data.security.PermissionGuard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BankBlue
import com.example.ui.theme.BkashMagenta
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.SoftEmeraldContainer
import com.example.ui.theme.SoftRedContainer
import com.example.ui.theme.SubtleBorderGray
import com.example.ui.viewmodel.StoreSnapshotUi
import com.example.ui.viewmodel.StoreViewModel
import com.example.util.Formatters
import com.example.util.UiStrings

@Composable
fun KhataScreen(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    language: AppLanguage,
    strings: UiStrings,
    viewModel: StoreViewModel,
    initialTabIndex: Int = 0
) {
    var selectedTab by remember { mutableIntStateOf(initialTabIndex.coerceIn(0, 3)) }
    LaunchedEffect(initialTabIndex) {
        selectedTab = initialTabIndex.coerceIn(0, 3)
    }

    val tabs = listOf(
        strings.cashbookTab,
        strings.customerKhataTab,
        strings.supplierKhataTab,
        strings.purchaseExpenseTab
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) }
                )
            }
        }

        when (selectedTab) {
            0 -> CashbookTab(snapshot, currentUser, language, strings, viewModel)
            1 -> CustomerKhataTab(snapshot, currentUser, language, strings, viewModel)
            2 -> SupplierKhataTab(snapshot, currentUser, language, strings, viewModel)
            3 -> PurchaseExpenseTab(snapshot, currentUser, language, strings, viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CashbookTab(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    language: AppLanguage,
    strings: UiStrings,
    viewModel: StoreViewModel
) {
    var showCashInOutDialog by remember { mutableStateOf(false) }
    val balanceMap = snapshot.accountBalances.associate { it.method to it.balance }
    val todayStart = remember { Formatters.startOfTodayMillis() }
    val todayIncome = snapshot.cashTransactions.filter { it.createdAt >= todayStart && it.isInflow }.sumOf { it.amount }
    val todayOutflow = snapshot.cashTransactions.filter { it.createdAt >= todayStart && !it.isInflow }.sumOf { it.amount }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BalanceCard("Cash", balanceMap[PaymentMethod.CASH.name] ?: 0.0, BrandEmerald, Modifier.weight(1f))
                BalanceCard("bKash", balanceMap[PaymentMethod.BKASH.name] ?: 0.0, BkashMagenta, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BalanceCard("Nagad", balanceMap[PaymentMethod.NAGAD.name] ?: 0.0, NagadOrange, Modifier.weight(1f))
                BalanceCard("Bank", balanceMap[PaymentMethod.BANK.name] ?: 0.0, BankBlue, Modifier.weight(1f))
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SubtleBorderGray),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.todayIncome, style = MaterialTheme.typography.labelMedium)
                        Text(Formatters.formatTaka(todayIncome), fontWeight = FontWeight.Bold, color = BrandEmerald)
                    }
                    Column {
                        Text(strings.todayOutflow, style = MaterialTheme.typography.labelMedium)
                        Text(Formatters.formatTaka(todayOutflow), fontWeight = FontWeight.Bold, color = DeepCrimson)
                    }
                    if (currentUser.isAdmin) {
                        Button(onClick = { showCashInOutDialog = true }, modifier = Modifier.testTag("cash_in_out_button")) {
                            Text(strings.cashInOut)
                        }
                    }
                }
            }
        }

        if (snapshot.cashTransactions.isEmpty()) {
            item { EmptyStateCard(Icons.Default.AccountBalanceWallet, "No cashbook entries yet") }
        } else {
            items(snapshot.cashTransactions, key = { it.id }) { tx ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SubtleBorderGray),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (tx.isInflow) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = if (tx.isInflow) BrandEmerald else DeepCrimson
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(tx.note, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${tx.paymentMethod} • ${Formatters.formatDateTime(tx.createdAt)} • ${tx.userName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "${if (tx.isInflow) "+" else "-"}${Formatters.formatTaka(tx.amount)}",
                            fontWeight = FontWeight.Bold,
                            color = if (tx.isInflow) BrandEmerald else DeepCrimson
                        )
                    }
                }
            }
        }
    }

    if (showCashInOutDialog) {
        var amount by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var isInflow by remember { mutableStateOf(true) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }

        Dialog(onDismissRequest = { showCashInOutDialog = false }) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.cashInOut, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isInflow, onClick = { isInflow = true }, label = { Text("Cash In (+)") })
                        FilterChip(selected = !isInflow, onClick = { isInflow = false }, label = { Text("Cash Out (-)") })
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { m ->
                            val lbl = if (language == AppLanguage.BENGALI) m.bnLabel else m.enLabel
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text(strings.amount) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(strings.notes) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showCashInOutDialog = false }, modifier = Modifier.weight(1f)) {
                            Text(strings.cancel)
                        }
                        Button(
                            onClick = {
                                val amt = amount.toDoubleOrNull() ?: 0.0
                                if (amt > 0.0) {
                                    viewModel.recordManualCashTransaction(currentUser, method, amt, isInflow, note) {
                                        showCashInOutDialog = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.save)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(title: String, balance: Double, accent: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SubtleBorderGray),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(Formatters.formatTaka(balance), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerKhataTab(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    language: AppLanguage,
    strings: UiStrings,
    viewModel: StoreViewModel
) {
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var payCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    val totalDue = snapshot.customers.sumOf { it.totalDue }
    val canPay = PermissionGuard.canManageKhataPayments(currentUser)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SoftRedContainer),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.customerDues, fontWeight = FontWeight.Bold, color = DeepCrimson)
                    Text(Formatters.formatTaka(totalDue), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = DeepCrimson)
                }
            }
        }

        if (snapshot.customers.isEmpty()) {
            item { EmptyStateCard(Icons.Default.ReceiptLong, strings.noCustomersFound) }
        } else {
            items(snapshot.customers, key = { it.id }) { cust ->
                Card(
                    onClick = { selectedCustomer = cust },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SubtleBorderGray),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cust.name, fontWeight = FontWeight.Bold)
                            Text(cust.phone, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                Formatters.formatTaka(cust.totalDue),
                                fontWeight = FontWeight.Bold,
                                color = if (cust.totalDue > 0) DeepCrimson else BrandEmerald
                            )
                            if (canPay && cust.totalDue > 0) {
                                OutlinedButton(onClick = { payCustomer = cust }) {
                                    Text(strings.receivePayment)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (payCustomer != null) {
        PaymentSettlementDialog(
            title = "${strings.receivePayment}: ${payCustomer!!.name}",
            maxSuggested = payCustomer!!.totalDue,
            language = language,
            strings = strings,
            onDismiss = { payCustomer = null },
            onConfirm = { amt, method, note ->
                viewModel.receiveCustomerPayment(currentUser, payCustomer!!.id, amt, method, note) {
                    payCustomer = null
                }
            }
        )
    }

    if (selectedCustomer != null) {
        val entries = snapshot.customerLedger.filter { it.customerId == selectedCustomer!!.id }
        Dialog(onDismissRequest = { selectedCustomer = null }) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                    Text("${selectedCustomer!!.name} — ${strings.ledgerHistory}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (entries.isEmpty()) {
                        Text("No transactions yet.")
                    } else {
                        entries.forEach { e ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(e.referenceNote, fontWeight = FontWeight.SemiBold)
                                    Text("${Formatters.formatDateTime(e.createdAt)} • ${e.createdByName}", style = MaterialTheme.typography.labelMedium)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        Formatters.formatTaka(e.amount),
                                        fontWeight = FontWeight.Bold,
                                        color = if (e.entryType == "PAYMENT_SETTLEMENT") BrandEmerald else DeepCrimson
                                    )
                                    Text("Bal: ${Formatters.formatTaka(e.balanceAfter)}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = { selectedCustomer = null }, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.cancel)
                    }
                }
            }
        }
    }
}

@Composable
private fun SupplierKhataTab(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    language: AppLanguage,
    strings: UiStrings,
    viewModel: StoreViewModel
) {
    var showAddSupplier by remember { mutableStateOf(false) }
    var payTarget by remember { mutableStateOf<SupplierEntity?>(null) }
    var detailTarget by remember { mutableStateOf<SupplierEntity?>(null) }
    val totalPayable = snapshot.suppliers.sumOf { it.totalPayable }
    val canManage = PermissionGuard.canManagePurchases(currentUser) || PermissionGuard.canManageKhataPayments(currentUser)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.supplierDues, fontWeight = FontWeight.Bold, color = NagadOrange)
                        Text(Formatters.formatTaka(totalPayable), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = DeepCrimson)
                    }
                    if (canManage) {
                        Button(onClick = { showAddSupplier = true }, modifier = Modifier.testTag("add_supplier_button")) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.addSupplier)
                        }
                    }
                }
            }
        }

        if (snapshot.suppliers.isEmpty()) {
            item { EmptyStateCard(Icons.Default.AccountBalanceWallet, "No suppliers added yet") }
        } else {
            items(snapshot.suppliers, key = { it.id }) { supp ->
                Card(
                    onClick = { detailTarget = supp },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SubtleBorderGray),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(supp.name, fontWeight = FontWeight.Bold)
                            Text("${supp.company} • ${supp.phone}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(Formatters.formatTaka(supp.totalPayable), fontWeight = FontWeight.Bold, color = DeepCrimson)
                            if (canManage && supp.totalPayable > 0) {
                                OutlinedButton(onClick = { payTarget = supp }) {
                                    Text(strings.paySupplier)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSupplier) {
        var name by remember { mutableStateOf("") }
        var company by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var opening by remember { mutableStateOf("0") }
        Dialog(onDismissRequest = { showAddSupplier = false }) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.addSupplier, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Supplier Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phoneNumber) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(strings.address) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opening, onValueChange = { opening = it }, label = { Text("Opening Payable (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAddSupplier = false }, modifier = Modifier.weight(1f)) { Text(strings.cancel) }
                        Button(
                            onClick = {
                                viewModel.saveSupplier(currentUser, name, company, phone, address, opening.toDoubleOrNull() ?: 0.0) {
                                    showAddSupplier = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.save) }
                    }
                }
            }
        }
    }

    if (payTarget != null) {
        PaymentSettlementDialog(
            title = "${strings.paySupplier}: ${payTarget!!.name}",
            maxSuggested = payTarget!!.totalPayable,
            language = language,
            strings = strings,
            onDismiss = { payTarget = null },
            onConfirm = { amt, method, note ->
                viewModel.paySupplier(currentUser, payTarget!!.id, amt, method, note) {
                    payTarget = null
                }
            }
        )
    }

    if (detailTarget != null) {
        val entries = snapshot.supplierLedger.filter { it.supplierId == detailTarget!!.id }
        Dialog(onDismissRequest = { detailTarget = null }) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                    Text("${detailTarget!!.name} — ${strings.ledgerHistory}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    entries.forEach { e ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(e.referenceNote, fontWeight = FontWeight.SemiBold)
                                Text(Formatters.formatDateTime(e.createdAt), style = MaterialTheme.typography.labelMedium)
                            }
                            Text(Formatters.formatTaka(e.amount), fontWeight = FontWeight.Bold)
                        }
                        HorizontalDivider()
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = { detailTarget = null }, modifier = Modifier.fillMaxWidth()) { Text(strings.cancel) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PurchaseExpenseTab(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    language: AppLanguage,
    strings: UiStrings,
    viewModel: StoreViewModel
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Purchase, 1 = Expense
    var showPurchaseDialog by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }

    val canPurchase = PermissionGuard.canManagePurchases(currentUser)
    val canExpense = PermissionGuard.canManageExpenses(currentUser)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text(strings.recordPurchase) })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text(strings.recordExpense) })
            }
        }

        if (mode == 0) {
            if (canPurchase) {
                item {
                    Button(
                        onClick = { showPurchaseDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_purchase_dialog_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.recordPurchase)
                    }
                }
            }
            if (snapshot.purchases.isEmpty()) {
                item { EmptyStateCard(Icons.Default.ReceiptLong, "No purchases recorded yet") }
            } else {
                items(snapshot.purchases, key = { it.id }) { p ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SubtleBorderGray),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.invoiceNumber} • ${p.supplierName}", fontWeight = FontWeight.Bold)
                                Text("${Formatters.formatDateTime(p.createdAt)} • ${p.paymentMethod}", style = MaterialTheme.typography.labelMedium)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(Formatters.formatTaka(p.totalAmount), fontWeight = FontWeight.Bold)
                                StatusPill(
                                    text = if (p.dueAmount > 0.0) "Due: ${Formatters.formatTaka(p.dueAmount)}" else "Paid",
                                    textColor = if (p.dueAmount > 0.0) DeepCrimson else BrandEmerald,
                                    containerColor = if (p.dueAmount > 0.0) SoftRedContainer else SoftEmeraldContainer
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (canExpense) {
                item {
                    Button(
                        onClick = { showExpenseDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_expense_dialog_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.recordExpense)
                    }
                }
            }
            if (snapshot.expenses.isEmpty()) {
                item { EmptyStateCard(Icons.Default.ReceiptLong, "No expenses recorded yet") }
            } else {
                items(snapshot.expenses, key = { it.id }) { exp ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SubtleBorderGray),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exp.category, fontWeight = FontWeight.Bold)
                                Text("${exp.description} • ${Formatters.formatDateTime(exp.createdAt)}", style = MaterialTheme.typography.labelMedium)
                            }
                            Text(Formatters.formatTaka(exp.amount), fontWeight = FontWeight.Bold, color = DeepCrimson)
                        }
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        var selectedCat by remember { mutableStateOf(ExpenseCategory.OTHER) }
        var description by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }

        Dialog(onDismissRequest = { showExpenseDialog = false }) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.recordExpense, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExpenseCategory.entries.forEach { cat ->
                            val lbl = if (language == AppLanguage.BENGALI) cat.bnLabel else cat.enLabel
                            FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(strings.notes) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text(strings.amount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { m ->
                            val lbl = if (language == AppLanguage.BENGALI) m.bnLabel else m.enLabel
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(lbl) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showExpenseDialog = false }, modifier = Modifier.weight(1f)) { Text(strings.cancel) }
                        Button(
                            onClick = {
                                val catName = if (language == AppLanguage.BENGALI) selectedCat.bnLabel else selectedCat.enLabel
                                viewModel.recordExpense(currentUser, catName, description, amount.toDoubleOrNull() ?: 0.0, method) {
                                    showExpenseDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.save) }
                    }
                }
            }
        }
    }

    if (showPurchaseDialog) {
        PurchaseEntryDialog(
            suppliers = snapshot.suppliers,
            products = snapshot.products,
            language = language,
            strings = strings,
            onDismiss = { showPurchaseDialog = false },
            onSave = { supplierId, invNo, items, paid, method, notes ->
                viewModel.recordPurchase(currentUser, supplierId, invNo, items, paid, method, notes) {
                    showPurchaseDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PurchaseEntryDialog(
    suppliers: List<SupplierEntity>,
    products: List<ProductEntity>,
    language: AppLanguage,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onSave: (Long, String, List<PurchaseItemInput>, Double, PaymentMethod, String) -> Unit
) {
    var selectedSupplier by remember { mutableStateOf(suppliers.firstOrNull()) }
    var suppExpanded by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf(products.firstOrNull()) }
    var prodExpanded by remember { mutableStateOf(false) }
    var invoiceNo by remember { mutableStateOf("") }
    var qtyInput by remember { mutableStateOf("1") }
    var costInput by remember { mutableStateOf(products.firstOrNull()?.purchasePrice?.toString() ?: "") }
    var items by remember { mutableStateOf<List<PurchaseItemInput>>(emptyList()) }
    var paidInput by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }

    val total = items.sumOf { it.quantity * it.unitCost }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.recordPurchase, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                if (suppliers.isEmpty() || products.isEmpty()) {
                    Text("Please add at least one Supplier and one Product before recording a purchase.")
                    Button(onClick = onDismiss) { Text(strings.cancel) }
                    return@Column
                }

                ExposedDropdownMenuBox(expanded = suppExpanded, onExpandedChange = { suppExpanded = !suppExpanded }) {
                    OutlinedTextField(
                        value = selectedSupplier?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.supplier) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(suppExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = suppExpanded, onDismissRequest = { suppExpanded = false }) {
                        suppliers.forEach { s ->
                            DropdownMenuItem(text = { Text("${s.name} (${s.company})") }, onClick = { selectedSupplier = s; suppExpanded = false })
                        }
                    }
                }

                OutlinedTextField(value = invoiceNo, onValueChange = { invoiceNo = it }, label = { Text(strings.invoiceNo) }, singleLine = true, modifier = Modifier.fillMaxWidth())

                ExposedDropdownMenuBox(expanded = prodExpanded, onExpandedChange = { prodExpanded = !prodExpanded }) {
                    OutlinedTextField(
                        value = selectedProduct?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.productName) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(prodExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = prodExpanded, onDismissRequest = { prodExpanded = false }) {
                        products.forEach { p ->
                            DropdownMenuItem(text = { Text(p.name) }, onClick = {
                                selectedProduct = p
                                costInput = p.purchasePrice.toString()
                                prodExpanded = false
                            })
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = qtyInput, onValueChange = { qtyInput = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = costInput, onValueChange = { costInput = it }, label = { Text("Unit Cost") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        val prod = selectedProduct ?: return@Button
                        val q = qtyInput.toDoubleOrNull() ?: 0.0
                        val c = costInput.toDoubleOrNull() ?: 0.0
                        if (q > 0.0 && c >= 0.0) {
                            items = items + PurchaseItemInput(prod, q, c)
                            paidInput = (total + q * c).toString()
                        }
                    }) { Text("+ Add") }
                }

                items.forEachIndexed { idx, line ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${line.product.name} (${Formatters.formatQty(line.quantity)} x ${Formatters.formatTaka(line.unitCost)})", modifier = Modifier.weight(1f))
                        IconButton(onClick = { items = items.filterIndexed { i, _ -> i != idx } }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, tint = DeepCrimson)
                        }
                    }
                }

                Text("${strings.totalAmount}: ${Formatters.formatTaka(total)}", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = paidInput, onValueChange = { paidInput = it }, label = { Text(strings.paidAmount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        val lbl = if (language == AppLanguage.BENGALI) m.bnLabel else m.enLabel
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notes) }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(strings.cancel) }
                    Button(
                        onClick = {
                            val supp = selectedSupplier ?: return@Button
                            onSave(supp.id, invoiceNo, items, paidInput.toDoubleOrNull() ?: 0.0, method, notes)
                        },
                        enabled = items.isNotEmpty() && selectedSupplier != null,
                        modifier = Modifier.weight(1f)
                    ) { Text(strings.save) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaymentSettlementDialog(
    title: String,
    maxSuggested: Double,
    language: AppLanguage,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMethod, String) -> Unit
) {
    var amount by remember { mutableStateOf(Formatters.formatQty(maxSuggested)) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(strings.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        val lbl = if (language == AppLanguage.BENGALI) m.bnLabel else m.enLabel
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.notes) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(strings.cancel) }
                    Button(
                        onClick = {
                            val amt = amount.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0) onConfirm(amt, method, note)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(strings.save) }
                }
            }
        }
    }
}
