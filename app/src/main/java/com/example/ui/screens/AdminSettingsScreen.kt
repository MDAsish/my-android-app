package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.UserEntity
import com.example.data.repository.StaffPermissionsInput
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.SoftEmeraldContainer
import com.example.ui.theme.SoftRedContainer
import com.example.ui.theme.SubtleBorderGray
import com.example.ui.viewmodel.StoreSnapshotUi
import com.example.ui.viewmodel.StoreViewModel
import com.example.util.Formatters
import com.example.util.UiStrings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSettingsScreen(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    strings: UiStrings,
    viewModel: StoreViewModel,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(strings.shopSettingsTab, strings.staffUsersTab, strings.auditLogsTab, strings.backupTab)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.adminSettings, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!currentUser.isAdmin) {
            Column(modifier = Modifier.padding(innerPadding).padding(20.dp)) {
                Text(strings.adminOnlyWarning, color = DeepCrimson, fontWeight = FontWeight.Bold)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
                }
            }

            when (selectedTab) {
                0 -> ShopSettingsTab(snapshot, currentUser, strings, viewModel)
                1 -> StaffManagementTab(snapshot, currentUser, strings, viewModel)
                2 -> AuditLogsTab(snapshot)
                3 -> BackupTab(currentUser, strings, viewModel)
            }
        }
    }
}

@Composable
private fun ShopSettingsTab(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    strings: UiStrings,
    viewModel: StoreViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = snapshot.shopSettings

    var shopName by remember(s.shopName) { mutableStateOf(s.shopName) }
    var shopAddress by remember(s.shopAddress) { mutableStateOf(s.shopAddress) }
    var shopPhone by remember(s.shopPhone) { mutableStateOf(s.shopPhone) }
    var logoPath by remember(s.logoPath) { mutableStateOf(s.logoPath) }
    var invoiceFooter by remember(s.invoiceFooter) { mutableStateOf(s.invoiceFooter) }
    var expiryDays by remember(s.nearExpiryAlertDays) { mutableStateOf(s.nearExpiryAlertDays.toString()) }
    var defaultMinStock by remember(s.defaultMinStock) { mutableStateOf(Formatters.formatQty(s.defaultMinStock)) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val path = viewModel.copyImageUri(context, uri)
                if (path != null) logoPath = path
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text(strings.shopName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = shopAddress, onValueChange = { shopAddress = it }, label = { Text(strings.shopAddress) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = shopPhone, onValueChange = { shopPhone = it }, label = { Text(strings.shopPhone) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = invoiceFooter, onValueChange = { invoiceFooter = it }, label = { Text(strings.invoiceFooter) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = expiryDays, onValueChange = { expiryDays = it }, label = { Text(strings.nearExpiryDays) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = defaultMinStock, onValueChange = { defaultMinStock = it }, label = { Text(strings.minStock) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedButton(
            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.AddAPhoto, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Change Shop Logo")
        }
        Button(
            onClick = {
                viewModel.updateShopSettings(
                    actor = currentUser,
                    shopName = shopName,
                    shopAddress = shopAddress,
                    shopPhone = shopPhone,
                    logoPath = logoPath,
                    invoiceFooter = invoiceFooter,
                    nearExpiryAlertDays = expiryDays.toIntOrNull() ?: 15,
                    defaultMinStock = defaultMinStock.toDoubleOrNull() ?: 5.0
                )
            },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_shop_settings_button")
        ) {
            Text(strings.save)
        }
    }
}

@Composable
private fun StaffManagementTab(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    strings: UiStrings,
    viewModel: StoreViewModel
) {
    var showStaffDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<UserEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = {
                    editingStaff = null
                    showStaffDialog = true
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_staff_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.addStaff)
            }
        }

        items(snapshot.users, key = { it.id }) { user ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SubtleBorderGray),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.fullName, fontWeight = FontWeight.Bold)
                        Text("@${user.username}", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = if (user.isAdmin) strings.ownerBadge else strings.staffBadge,
                                textColor = if (user.isAdmin) DeepCrimson else BrandEmerald,
                                containerColor = if (user.isAdmin) SoftRedContainer else SoftEmeraldContainer
                            )
                            StatusPill(
                                text = if (user.isActive) strings.active else strings.disabled,
                                textColor = if (user.isActive) BrandEmerald else DeepCrimson,
                                containerColor = if (user.isActive) SoftEmeraldContainer else SoftRedContainer
                            )
                        }
                    }

                    if (!user.isAdmin) {
                        Row {
                            IconButton(onClick = {
                                editingStaff = user
                                showStaffDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = strings.edit)
                            }
                            IconButton(onClick = { viewModel.deleteStaffUser(currentUser, user.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = DeepCrimson)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStaffDialog) {
        StaffEditorDialog(
            existing = editingStaff,
            strings = strings,
            onDismiss = { showStaffDialog = false },
            onSave = { fullName, username, pin, isActive, perms ->
                if (editingStaff == null) {
                    viewModel.createStaffUser(currentUser, fullName, username, pin, perms) {
                        showStaffDialog = false
                    }
                } else {
                    viewModel.updateStaffUser(currentUser, editingStaff!!.id, fullName, isActive, pin.ifBlank { null }, perms) {
                        showStaffDialog = false
                    }
                }
            }
        )
    }
}

@Composable
private fun StaffEditorDialog(
    existing: UserEntity?,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean, StaffPermissionsInput) -> Unit
) {
    var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
    var username by remember { mutableStateOf(existing?.username ?: "") }
    var pin by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(existing?.isActive ?: true) }

    var canEditProducts by remember { mutableStateOf(existing?.canEditProducts ?: true) }
    var canDeleteProducts by remember { mutableStateOf(existing?.canDeleteProducts ?: false) }
    var canAdjustPrice by remember { mutableStateOf(existing?.canAdjustPriceInPos ?: false) }
    var canApplyDiscount by remember { mutableStateOf(existing?.canApplyDiscountInPos ?: true) }
    var canViewProfit by remember { mutableStateOf(existing?.canViewPurchaseCostAndProfit ?: false) }
    var canManagePurchases by remember { mutableStateOf(existing?.canManagePurchases ?: false) }
    var canManageExpenses by remember { mutableStateOf(existing?.canManageExpenses ?: false) }
    var canViewReports by remember { mutableStateOf(existing?.canViewReportsAndExport ?: false) }
    var canManageKhata by remember { mutableStateOf(existing?.canManageKhataPayments ?: true) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(modifier = Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(if (existing == null) strings.addStaff else strings.edit, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text(strings.fullName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (existing == null) {
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(strings.username) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text(if (existing == null) strings.pinPassword else "New PIN (optional)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (existing != null) {
                    PermissionToggleRow("Account Active", isActive) { isActive = it }
                }
                PermissionToggleRow("Add / Edit Products", canEditProducts) { canEditProducts = it }
                PermissionToggleRow("Delete Products", canDeleteProducts) { canDeleteProducts = it }
                PermissionToggleRow("Override POS Item Price", canAdjustPrice) { canAdjustPrice = it }
                PermissionToggleRow("Apply POS Discount", canApplyDiscount) { canApplyDiscount = it }
                PermissionToggleRow("View Cost & Profit", canViewProfit) { canViewProfit = it }
                PermissionToggleRow("Record Purchases", canManagePurchases) { canManagePurchases = it }
                PermissionToggleRow("Record Expenses", canManageExpenses) { canManageExpenses = it }
                PermissionToggleRow("View Reports & Export", canViewReports) { canViewReports = it }
                PermissionToggleRow("Receive/Pay Khata Dues", canManageKhata) { canManageKhata = it }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(strings.cancel) }
                    Button(
                        onClick = {
                            onSave(
                                fullName,
                                username,
                                pin,
                                isActive,
                                StaffPermissionsInput(
                                    canEditProducts = canEditProducts,
                                    canDeleteProducts = canDeleteProducts,
                                    canAdjustPriceInPos = canAdjustPrice,
                                    canApplyDiscountInPos = canApplyDiscount,
                                    canViewPurchaseCostAndProfit = canViewProfit,
                                    canManagePurchases = canManagePurchases,
                                    canManageExpenses = canManageExpenses,
                                    canViewReportsAndExport = canViewReports,
                                    canManageKhataPayments = canManageKhata,
                                    canManageSettings = false
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(strings.save) }
                }
            }
        }
    }
}

@Composable
private fun PermissionToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AuditLogsTab(snapshot: StoreSnapshotUi) {
    if (snapshot.auditLogs.isEmpty()) {
        Column(modifier = Modifier.padding(16.dp)) {
            EmptyStateCard(Icons.Default.History, "No audit logs yet")
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(snapshot.auditLogs, key = { it.id }) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SubtleBorderGray),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.actionType, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(Formatters.formatDateTime(log.createdAt), style = MaterialTheme.typography.labelMedium)
                    }
                    Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "By ${log.actorName} (${log.actorRole})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupTab(
    currentUser: UserEntity,
    strings: UiStrings,
    viewModel: StoreViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusText by remember { mutableStateOf("") }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                viewModel.exportBackupJson(currentUser)
                    .onSuccess { json ->
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                        statusText = "Backup saved successfully!"
                    }
                    .onFailure { err ->
                        statusText = err.message ?: "Backup failed"
                    }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (jsonText != null) {
                    viewModel.restoreBackupJson(currentUser, jsonText)
                        .onSuccess { count ->
                            statusText = "Restored $count products & shop settings!"
                        }
                        .onFailure { err ->
                            statusText = err.message ?: "Restore failed"
                        }
                }
            }
        }
    }

    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { createBackupLauncher.launch("Asis_Omor_Backup_${System.currentTimeMillis()}.json") },
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("export_backup_json_button")
        ) {
            Icon(Icons.Default.Backup, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.exportBackupJson)
        }
        OutlinedButton(
            onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("restore_backup_json_button")
        ) {
            Icon(Icons.Default.Backup, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Restore Backup (JSON)")
        }
        if (statusText.isNotBlank()) {
            Text(statusText, color = BrandEmerald, fontWeight = FontWeight.SemiBold)
        }
    }
}
