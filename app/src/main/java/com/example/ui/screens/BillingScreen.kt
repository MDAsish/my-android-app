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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.AppLanguage
import com.example.data.model.CustomerEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.UserEntity
import com.example.data.security.PermissionGuard
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InvoicePreviewDialog
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.SoftEmeraldContainer
import com.example.ui.theme.SoftRedContainer
import com.example.ui.theme.SubtleBorderGray
import com.example.ui.viewmodel.CartLine
import com.example.ui.viewmodel.StoreSnapshotUi
import com.example.ui.viewmodel.StoreViewModel
import com.example.util.Formatters
import com.example.util.UiStrings

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BillingScreen(
    snapshot: StoreSnapshotUi,
    cart: List<CartLine>,
    isWholesale: Boolean,
    currentUser: UserEntity,
    language: AppLanguage,
    strings: UiStrings,
    viewModel: StoreViewModel,
    lastInvoice: com.example.data.repository.SaleWithItems?
) {
    var searchText by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }
    var discountInput by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var customerDropdownExpanded by remember { mutableStateOf(false) }

    val subtotal = cart.sumOf { it.lineTotal }
    val discount = if (PermissionGuard.canApplyDiscountInPos(currentUser)) {
        (discountInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    } else 0.0
    val netTotal = (subtotal - discount).coerceAtLeast(0.0)

    var paidInput by remember { mutableStateOf("") }
    var userEditedPaid by remember { mutableStateOf(false) }

    LaunchedEffect(netTotal, cart.size) {
        if (!userEditedPaid) {
            paidInput = if (netTotal > 0.0) Formatters.formatQty(netTotal) else ""
        }
    }

    val paidAmount = (paidInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, netTotal)
    val dueAmount = (netTotal - paidAmount).coerceAtLeast(0.0)

    val quickProducts = remember(snapshot.products, searchText) {
        snapshot.products.filter {
            it.stockQuantity > 0.0 && (searchText.isBlank() ||
                it.name.contains(searchText, ignoreCase = true) ||
                it.barcode.contains(searchText, ignoreCase = true))
        }.take(20)
    }

    val canAdjustPrice = PermissionGuard.canAdjustPriceInPos(currentUser)
    val canDiscount = PermissionGuard.canApplyDiscountInPos(currentUser)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.posTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !isWholesale,
                        onClick = { viewModel.setWholesaleMode(false) },
                        label = { Text(strings.retailMode) }
                    )
                    FilterChip(
                        selected = isWholesale,
                        onClick = { viewModel.setWholesaleMode(true) },
                        label = { Text(strings.wholesaleMode) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = { Text(strings.searchProductHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pos_search_input")
                )
                Button(
                    onClick = { showScanner = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("pos_scan_button")
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = strings.scanBarcode)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.scan)
                }
            }
        }

        if (quickProducts.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickProducts, key = { it.id }) { prod ->
                        val unitPrice = if (isWholesale) prod.wholesalePrice else prod.retailPrice
                        Card(
                            onClick = { viewModel.addProductToCart(prod, 1.0) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, SubtleBorderGray),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(prod.name, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(
                                    "${Formatters.formatTaka(unitPrice)} • ${strings.stockLeft}: ${Formatters.formatQty(prod.stockQuantity)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (cart.isEmpty()) {
            item {
                EmptyStateCard(icon = Icons.Default.PointOfSale, message = strings.cartEmpty)
            }
        } else {
            items(cart, key = { it.product.id }) { line ->
                CartLineCard(
                    line = line,
                    canAdjustPrice = canAdjustPrice,
                    onQtyChange = { viewModel.updateCartItemQuantity(line.product.id, it) },
                    onPriceChange = { viewModel.updateCartItemPrice(line.product.id, it) },
                    onRemove = { viewModel.removeCartItem(line.product.id) }
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SubtleBorderGray),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = customerDropdownExpanded,
                            onExpandedChange = { customerDropdownExpanded = !customerDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedCustomer?.let { "${it.name} (${it.phone})" } ?: strings.walkInCustomer,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.selectCustomer) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerDropdownExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = customerDropdownExpanded,
                                onDismissRequest = { customerDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(strings.walkInCustomer) },
                                    onClick = {
                                        selectedCustomer = null
                                        customerDropdownExpanded = false
                                    }
                                )
                                snapshot.customers.forEach { cust ->
                                    DropdownMenuItem(
                                        text = { Text("${cust.name} (${cust.phone}) - Due: ${Formatters.formatTaka(cust.totalDue)}") },
                                        onClick = {
                                            selectedCustomer = cust
                                            customerDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (canDiscount) {
                                OutlinedTextField(
                                    value = discountInput,
                                    onValueChange = { discountInput = it },
                                    label = { Text(strings.discount) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pos_discount_input")
                                )
                            }
                            OutlinedTextField(
                                value = paidInput,
                                onValueChange = {
                                    userEditedPaid = true
                                    paidInput = it
                                },
                                label = { Text(strings.paidAmount) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pos_paid_input")
                            )
                        }

                        Text(strings.paymentMethod, style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PaymentMethod.entries.forEach { method ->
                                val label = if (language == AppLanguage.BENGALI) method.bnLabel else method.enLabel
                                FilterChip(
                                    selected = selectedPaymentMethod == method,
                                    onClick = { selectedPaymentMethod = method },
                                    label = { Text(label) }
                                )
                            }
                        }

                        HorizontalDivider()

                        BillSummaryRow(strings.subtotal, Formatters.formatTaka(subtotal))
                        if (discount > 0.0) {
                            BillSummaryRow(strings.discount, "-${Formatters.formatTaka(discount)}")
                        }
                        BillSummaryRow(strings.netTotal, Formatters.formatTaka(netTotal), highlight = true)
                        BillSummaryRow(strings.paidAmount, Formatters.formatTaka(paidAmount))
                        if (dueAmount > 0.0) {
                            BillSummaryRow(
                                strings.dueAmount,
                                Formatters.formatTaka(dueAmount),
                                valueColor = DeepCrimson
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.clearCart()
                                    discountInput = ""
                                    userEditedPaid = false
                                },
                                modifier = Modifier.weight(0.4f)
                            ) {
                                Text(strings.cancel)
                            }
                            Button(
                                onClick = {
                                    viewModel.completeSale(
                                        actor = currentUser,
                                        discountAmount = discount,
                                        paidAmount = paidAmount,
                                        paymentMethod = selectedPaymentMethod,
                                        customerId = selectedCustomer?.id
                                    ) {
                                        discountInput = ""
                                        userEditedPaid = false
                                        selectedCustomer = null
                                    }
                                },
                                modifier = Modifier
                                    .weight(0.6f)
                                    .height(52.dp)
                                    .testTag("pos_complete_sale_button")
                            ) {
                                Text(strings.completeSale, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            title = strings.scanBarcode,
            continuousMode = true,
            onBarcodeScanned = { code -> viewModel.scanBarcodeToCart(code) },
            onDismiss = { showScanner = false }
        )
    }

    if (lastInvoice != null) {
        InvoicePreviewDialog(
            saleWithItems = lastInvoice,
            settings = snapshot.shopSettings,
            strings = strings,
            onDismiss = { viewModel.clearLastInvoice() }
        )
    }
}

@Composable
private fun CartLineCard(
    line: CartLine,
    canAdjustPrice: Boolean,
    onQtyChange: (Double) -> Unit,
    onPriceChange: (Double) -> Unit,
    onRemove: () -> Unit
) {
    var priceText by remember(line.product.id, line.unitPrice) {
        mutableStateOf(Formatters.formatQty(line.unitPrice))
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SubtleBorderGray),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(line.product.name, fontWeight = FontWeight.Bold)
                    Text(
                        "#${line.product.barcode} • ${Formatters.formatTaka(line.unitPrice)} / ${line.product.unit}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = Formatters.formatTaka(line.lineTotal),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = { onQtyChange(line.quantity - 1.0) },
                        color = SoftRedContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = DeepCrimson, modifier = Modifier.padding(8.dp))
                    }
                    Text(
                        text = Formatters.formatQty(line.quantity),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    Surface(
                        onClick = { onQtyChange(line.quantity + 1.0) },
                        color = SoftEmeraldContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase", tint = BrandEmerald, modifier = Modifier.padding(8.dp))
                    }
                }

                if (canAdjustPrice) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = {
                            priceText = it
                            it.toDoubleOrNull()?.let(onPriceChange)
                        },
                        label = { Text("Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.width(100.dp)
                    )
                }

                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove", tint = DeepCrimson)
                }
            }
        }
    }
}

@Composable
private fun BillSummaryRow(
    label: String,
    value: String,
    highlight: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
        )
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.primary else valueColor,
            style = if (highlight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium
        )
    }
}
