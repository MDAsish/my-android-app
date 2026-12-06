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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.AppLanguage
import com.example.data.model.CustomerEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.UserEntity
import com.example.data.security.PermissionGuard
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.SubtleBorderGray
import com.example.ui.viewmodel.StoreSnapshotUi
import com.example.ui.viewmodel.StoreViewModel
import com.example.util.Formatters
import com.example.util.UiStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomersScreen(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    language: AppLanguage,
    strings: UiStrings,
    viewModel: StoreViewModel,
    onNavigateToReports: () -> Unit,
    onNavigateToAdminSettings: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var receiveDueCustomer by remember { mutableStateOf<CustomerEntity?>(null) }

    val filtered = remember(snapshot.customers, search) {
        snapshot.customers.filter {
            search.isBlank() || it.name.contains(search, ignoreCase = true) || it.phone.contains(search)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingCustomer = null
                    showAddEditDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_customer_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addCustomer)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (PermissionGuard.canViewReportsAndExport(currentUser)) {
                    OutlinedButton(onClick = onNavigateToReports, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Assessment, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.reportsExport, maxLines = 1)
                    }
                }
                if (currentUser.isAdmin || PermissionGuard.canManageSettings(currentUser)) {
                    OutlinedButton(onClick = onNavigateToAdminSettings, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.adminSettings, maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("${strings.customerName} / ${strings.phoneNumber}") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyStateCard(Icons.Default.People, strings.noCustomersFound)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { cust ->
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cust.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text(cust.phone, style = MaterialTheme.typography.bodyMedium)
                                    if (cust.address.isNotBlank()) {
                                        Text(cust.address, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "${strings.totalDue}: ${Formatters.formatTaka(cust.totalDue)}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (cust.totalDue > 0) DeepCrimson else BrandEmerald
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (cust.totalDue > 0 && PermissionGuard.canManageKhataPayments(currentUser)) {
                                        OutlinedButton(onClick = { receiveDueCustomer = cust }) {
                                            Text(strings.receivePayment)
                                        }
                                    }
                                    IconButton(onClick = {
                                        editingCustomer = cust
                                        showAddEditDialog = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = strings.edit)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        var name by remember { mutableStateOf(editingCustomer?.name ?: "") }
        var phone by remember { mutableStateOf(editingCustomer?.phone ?: "") }
        var address by remember { mutableStateOf(editingCustomer?.address ?: "") }
        var openingDue by remember { mutableStateOf("0") }

        Dialog(onDismissRequest = { showAddEditDialog = false }) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (editingCustomer == null) strings.addCustomer else strings.editCustomer,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.customerName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("customer_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(strings.phoneNumber) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("customer_phone_input")
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(strings.address) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (editingCustomer == null) {
                        OutlinedTextField(
                            value = openingDue,
                            onValueChange = { openingDue = it },
                            label = { Text("Opening Due (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAddEditDialog = false }, modifier = Modifier.weight(1f)) { Text(strings.cancel) }
                        Button(
                            onClick = {
                                viewModel.saveCustomer(
                                    actor = currentUser,
                                    existingId = editingCustomer?.id,
                                    name = name,
                                    phone = phone,
                                    address = address,
                                    openingDue = openingDue.toDoubleOrNull() ?: 0.0
                                ) { showAddEditDialog = false }
                            },
                            modifier = Modifier.weight(1f).testTag("save_customer_button")
                        ) { Text(strings.save) }
                    }
                }
            }
        }
    }

    if (receiveDueCustomer != null) {
        var amtText by remember { mutableStateOf(Formatters.formatQty(receiveDueCustomer!!.totalDue)) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var note by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { receiveDueCustomer = null }) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${strings.receivePayment}: ${receiveDueCustomer!!.name}", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = amtText, onValueChange = { amtText = it }, label = { Text(strings.amount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { m ->
                            val lbl = if (language == AppLanguage.BENGALI) m.bnLabel else m.enLabel
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(strings.notes) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { receiveDueCustomer = null }, modifier = Modifier.weight(1f)) { Text(strings.cancel) }
                        Button(
                            onClick = {
                                val amt = amtText.toDoubleOrNull() ?: 0.0
                                if (amt > 0.0) {
                                    viewModel.receiveCustomerPayment(currentUser, receiveDueCustomer!!.id, amt, method, note) {
                                        receiveDueCustomer = null
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.save) }
                    }
                }
            }
        }
    }
}
