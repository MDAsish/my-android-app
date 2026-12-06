package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.ProductEntity
import com.example.data.model.UserEntity
import com.example.data.security.PermissionGuard
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.SoftAmberContainer
import com.example.ui.theme.SoftEmeraldContainer
import com.example.ui.theme.SoftRedContainer
import com.example.ui.theme.SubtleBorderGray
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.StoreSnapshotUi
import com.example.ui.viewmodel.StoreViewModel
import com.example.util.Formatters
import com.example.util.UiStrings
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import java.util.concurrent.TimeUnit

@Composable
fun ProductsScreen(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    strings: UiStrings,
    viewModel: StoreViewModel,
    initialFilterMode: String = "ALL"
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(if (initialFilterMode == "ADD") "ALL" else initialFilterMode) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var barcodeViewProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showSearchScanner by remember { mutableStateOf(false) }

    LaunchedEffect(initialFilterMode) {
        if (initialFilterMode == "ADD" && PermissionGuard.canEditProducts(currentUser)) {
            editingProduct = null
            showAddEditDialog = true
        } else if (initialFilterMode in listOf("ALL", "LOW_STOCK", "EXPIRY")) {
            filterMode = initialFilterMode
        }
    }

    val now = System.currentTimeMillis()
    val nearExpiryCutoff = now + TimeUnit.DAYS.toMillis(snapshot.shopSettings.nearExpiryAlertDays.toLong())

    val filteredProducts = remember(snapshot.products, searchQuery, filterMode) {
        snapshot.products.filter { prod ->
            val matchesSearch = searchQuery.isBlank() ||
                prod.name.contains(searchQuery, ignoreCase = true) ||
                prod.barcode.contains(searchQuery, ignoreCase = true) ||
                prod.brand.contains(searchQuery, ignoreCase = true) ||
                prod.category.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (filterMode) {
                "LOW_STOCK" -> prod.stockQuantity <= prod.minStock
                "EXPIRY" -> prod.expiryDateMillis != null && prod.expiryDateMillis <= nearExpiryCutoff
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    val canEdit = PermissionGuard.canEditProducts(currentUser)
    val canDelete = PermissionGuard.canDeleteProducts(currentUser)
    val canSeeCost = PermissionGuard.canViewProfitAndCost(currentUser)

    Scaffold(
        floatingActionButton = {
            if (canEdit) {
                FloatingActionButton(
                    onClick = {
                        editingProduct = null
                        showAddEditDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_product_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addProduct)
                }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchProductHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_search_input")
                )
                Surface(
                    onClick = { showSearchScanner = true },
                    color = SoftRedContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("product_scan_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = strings.scan,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterMode == "ALL",
                        onClick = { filterMode = "ALL" },
                        label = { Text("${strings.allFilter} (${snapshot.products.size})") }
                    )
                }
                item {
                    val lowCount = snapshot.products.count { it.stockQuantity <= it.minStock }
                    FilterChip(
                        selected = filterMode == "LOW_STOCK",
                        onClick = { filterMode = "LOW_STOCK" },
                        label = { Text("${strings.lowStockFilter} ($lowCount)") }
                    )
                }
                item {
                    val expCount = snapshot.products.count { it.expiryDateMillis != null && it.expiryDateMillis <= nearExpiryCutoff }
                    FilterChip(
                        selected = filterMode == "EXPIRY",
                        onClick = { filterMode = "EXPIRY" },
                        label = { Text("${strings.expiryFilter} ($expCount)") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredProducts.isEmpty()) {
                EmptyStateCard(icon = Icons.Default.Inventory2, message = strings.noProductsFound)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filteredProducts, key = { it.id }) { prod ->
                        val isLow = prod.stockQuantity <= prod.minStock
                        val isExpired = prod.expiryDateMillis != null && prod.expiryDateMillis <= now
                        val isNearExpiry = prod.expiryDateMillis != null && !isExpired && prod.expiryDateMillis <= nearExpiryCutoff

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, SubtleBorderGray),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!prod.imagePath.isNullOrBlank() && File(prod.imagePath).exists()) {
                                        AsyncImage(
                                            model = File(prod.imagePath),
                                            contentDescription = prod.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(62.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(62.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(SoftRedContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Inventory2,
                                                contentDescription = prod.name,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prod.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${prod.category} • ${prod.brand} • #${prod.barcode}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(
                                                text = "${strings.stockLeft}: ${Formatters.formatQty(prod.stockQuantity)} ${prod.unit}",
                                                textColor = if (isLow) DeepCrimson else BrandEmerald,
                                                containerColor = if (isLow) SoftRedContainer else SoftEmeraldContainer
                                            )
                                            if (isExpired) {
                                                StatusPill(strings.expired, DeepCrimson, SoftRedContainer)
                                            } else if (isNearExpiry) {
                                                StatusPill(strings.nearExpiry, WarningAmber, SoftAmberContainer)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${strings.retailMode}: ${Formatters.formatTaka(prod.retailPrice)} | ${strings.wholesaleMode}: ${Formatters.formatTaka(prod.wholesalePrice)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (canSeeCost) {
                                            Text(
                                                text = "WAC: ${Formatters.formatTaka(prod.weightedAvgCost)} | Last Buy: ${Formatters.formatTaka(prod.purchasePrice)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row {
                                        IconButton(onClick = { barcodeViewProduct = prod }) {
                                            Icon(Icons.Default.QrCode, contentDescription = strings.viewBarcode)
                                        }
                                        if (canEdit) {
                                            IconButton(onClick = {
                                                editingProduct = prod
                                                showAddEditDialog = true
                                            }) {
                                                Icon(Icons.Default.Edit, contentDescription = strings.edit)
                                            }
                                        }
                                        if (canDelete) {
                                            IconButton(onClick = { viewModel.deleteProduct(currentUser, prod.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = DeepCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSearchScanner) {
        BarcodeScannerDialog(
            title = strings.scanBarcode,
            continuousMode = false,
            onBarcodeScanned = { code -> searchQuery = code },
            onDismiss = { showSearchScanner = false }
        )
    }

    if (barcodeViewProduct != null) {
        val prod = barcodeViewProduct!!
        val bmp = remember(prod.barcode) { Formatters.generateBarcodeBitmap(prod.barcode) }
        Dialog(onDismissRequest = { barcodeViewProduct = null }) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(prod.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(Formatters.formatTaka(prod.retailPrice), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = prod.barcode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(prod.barcode, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { barcodeViewProduct = null }) {
                        Text(strings.cancel)
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        AddEditProductDialog(
            existing = editingProduct,
            defaultMinStock = snapshot.shopSettings.defaultMinStock,
            strings = strings,
            canEditCost = canSeeCost || editingProduct == null,
            viewModel = viewModel,
            onDismiss = { showAddEditDialog = false },
            onSave = { name, barcode, category, brand, unit, imgPath, buy, whole, retail, qty, minQty, exp ->
                viewModel.saveProduct(
                    actor = currentUser,
                    existingId = editingProduct?.id,
                    name = name,
                    barcode = barcode,
                    category = category,
                    brand = brand,
                    unit = unit,
                    imagePath = imgPath,
                    purchasePrice = buy,
                    wholesalePrice = whole,
                    retailPrice = retail,
                    stockQuantity = qty,
                    minStock = minQty,
                    expiryDateMillis = exp
                ) {
                    showAddEditDialog = false
                }
            }
        )
    }
}

@Composable
private fun AddEditProductDialog(
    existing: ProductEntity?,
    defaultMinStock: Double,
    strings: UiStrings,
    canEditCost: Boolean,
    viewModel: StoreViewModel,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        barcode: String,
        category: String,
        brand: String,
        unit: String,
        imagePath: String?,
        purchasePrice: Double,
        wholesalePrice: Double,
        retailPrice: Double,
        stockQuantity: Double,
        minStock: Double,
        expiryDateMillis: Long?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var barcode by remember { mutableStateOf(existing?.barcode ?: Formatters.generateEan13Barcode()) }
    var category by remember { mutableStateOf(existing?.category ?: "চাল ও ডাল / Rice & Lentils") }
    var brand by remember { mutableStateOf(existing?.brand ?: "") }
    var unit by remember { mutableStateOf(existing?.unit ?: "pcs") }
    var imagePath by remember { mutableStateOf(existing?.imagePath) }
    var purchasePrice by remember { mutableStateOf(existing?.purchasePrice?.toString() ?: "") }
    var wholesalePrice by remember { mutableStateOf(existing?.wholesalePrice?.toString() ?: "") }
    var retailPrice by remember { mutableStateOf(existing?.retailPrice?.toString() ?: "") }
    var stockQty by remember { mutableStateOf(existing?.stockQuantity?.toString() ?: "0") }
    var minStock by remember { mutableStateOf((existing?.minStock ?: defaultMinStock).toString()) }
    var expiryDateMillis by remember { mutableStateOf(existing?.expiryDateMillis) }
    var showBarcodeScanner by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = viewModel.copyImageUri(context, uri)
                if (savedPath != null) imagePath = savedPath
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existing == null) strings.addProduct else strings.edit,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = strings.cancel)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!imagePath.isNullOrBlank() && File(imagePath!!).exists()) {
                        AsyncImage(
                            model = File(imagePath!!),
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.pickPhoto)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.productName) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { barcode = it },
                        label = { Text(strings.barcode) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_barcode_input")
                    )
                    OutlinedButton(onClick = { barcode = Formatters.generateEan13Barcode() }) {
                        Text(strings.generate)
                    }
                    IconButton(onClick = { showBarcodeScanner = true }) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = strings.scan)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text(strings.category) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text(strings.brand) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canEditCost) {
                        OutlinedTextField(
                            value = purchasePrice,
                            onValueChange = { purchasePrice = it },
                            label = { Text(strings.purchasePrice) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("product_purchase_price_input")
                        )
                    }
                    OutlinedTextField(
                        value = wholesalePrice,
                        onValueChange = { wholesalePrice = it },
                        label = { Text(strings.wholesalePrice) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_wholesale_price_input")
                    )
                    OutlinedTextField(
                        value = retailPrice,
                        onValueChange = { retailPrice = it },
                        label = { Text(strings.retailPrice) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_retail_price_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockQty,
                        onValueChange = { stockQty = it },
                        label = { Text(strings.stockQty) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_stock_input")
                    )
                    OutlinedTextField(
                        value = minStock,
                        onValueChange = { minStock = it },
                        label = { Text(strings.minStock) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text(strings.unit) },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${strings.expiryDate}: ${expiryDateMillis?.let { Formatters.formatDate(it) } ?: "N/A"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row {
                        if (expiryDateMillis != null) {
                            TextButton(onClick = { expiryDateMillis = null }) { Text(strings.clearDate) }
                        }
                        OutlinedButton(onClick = {
                            val cal = Calendar.getInstance()
                            expiryDateMillis?.let { cal.timeInMillis = it }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    cal.set(y, m, d, 23, 59, 59)
                                    expiryDateMillis = cal.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }) {
                            Text(strings.pickExpiryDate)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        onSave(
                            name,
                            barcode,
                            category,
                            brand,
                            unit,
                            imagePath,
                            purchasePrice.toDoubleOrNull() ?: (existing?.purchasePrice ?: 0.0),
                            wholesalePrice.toDoubleOrNull() ?: 0.0,
                            retailPrice.toDoubleOrNull() ?: 0.0,
                            stockQty.toDoubleOrNull() ?: 0.0,
                            minStock.toDoubleOrNull() ?: defaultMinStock,
                            expiryDateMillis
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_product_button")
                ) {
                    Text(strings.save)
                }
            }
        }
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            title = strings.scanBarcode,
            continuousMode = false,
            onBarcodeScanned = { barcode = it },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}
