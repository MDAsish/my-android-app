package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.model.AccountBalanceEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.CashTransactionEntity
import com.example.data.model.CustomerEntity
import com.example.data.model.CustomerLedgerEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductEntity
import com.example.data.model.PurchaseEntity
import com.example.data.model.SaleEntity
import com.example.data.model.SaleItemEntity
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.SupplierEntity
import com.example.data.model.SupplierLedgerEntity
import com.example.data.model.UserEntity
import com.example.data.repository.CartItemInput
import com.example.data.repository.PurchaseItemInput
import com.example.data.repository.SaleWithItems
import com.example.data.repository.StaffPermissionsInput
import com.example.data.repository.StoreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CartLine(
    val product: ProductEntity,
    val quantity: Double,
    val unitPrice: Double
) {
    val lineTotal: Double get() = quantity * unitPrice
}

data class StoreSnapshotUi(
    val products: List<ProductEntity> = emptyList(),
    val sales: List<SaleEntity> = emptyList(),
    val saleItems: List<SaleItemEntity> = emptyList(),
    val purchases: List<PurchaseEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val customerLedger: List<CustomerLedgerEntity> = emptyList(),
    val suppliers: List<SupplierEntity> = emptyList(),
    val supplierLedger: List<SupplierLedgerEntity> = emptyList(),
    val accountBalances: List<AccountBalanceEntity> = emptyList(),
    val cashTransactions: List<CashTransactionEntity> = emptyList(),
    val users: List<UserEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val shopSettings: ShopSettingsEntity = ShopSettingsEntity()
)

class StoreViewModel(
    private val repository: StoreRepository,
    private val prefs: PreferencesManager
) : ViewModel() {

    private val coreDataFlow = combine(
        repository.products,
        repository.sales,
        repository.saleItems,
        repository.purchases,
        repository.expenses
    ) { products, sales, saleItems, purchases, expenses ->
        CoreLists(products, sales, saleItems, purchases, expenses)
    }

    private val khataDataFlow = combine(
        repository.customers,
        repository.customerLedger,
        repository.suppliers,
        repository.supplierLedger,
        repository.accountBalances
    ) { customers, custLedger, suppliers, suppLedger, balances ->
        KhataLists(customers, custLedger, suppliers, suppLedger, balances)
    }

    private val adminDataFlow = combine(
        repository.cashTransactions,
        repository.allUsers,
        repository.auditLogs,
        repository.shopSettings
    ) { cashTx, users, logs, settings ->
        AdminLists(cashTx, users, logs, settings ?: ShopSettingsEntity())
    }

    val snapshot: StateFlow<StoreSnapshotUi> = combine(
        coreDataFlow,
        khataDataFlow,
        adminDataFlow
    ) { core, khata, admin ->
        StoreSnapshotUi(
            products = core.products,
            sales = core.sales,
            saleItems = core.saleItems,
            purchases = core.purchases,
            expenses = core.expenses,
            customers = khata.customers,
            customerLedger = khata.custLedger,
            suppliers = khata.suppliers,
            supplierLedger = khata.suppLedger,
            accountBalances = khata.balances,
            cashTransactions = admin.cashTx,
            users = admin.users,
            auditLogs = admin.logs,
            shopSettings = admin.settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreSnapshotUi())

    val posWholesaleMode: StateFlow<Boolean> = prefs.posWholesaleMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _cart = MutableStateFlow<List<CartLine>>(emptyList())
    val cart: StateFlow<List<CartLine>> = _cart.asStateFlow()

    private val _lastSaleInvoice = MutableStateFlow<SaleWithItems?>(null)
    val lastSaleInvoice: StateFlow<SaleWithItems?> = _lastSaleInvoice.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun clearLastInvoice() {
        _lastSaleInvoice.value = null
    }

    fun setWholesaleMode(wholesale: Boolean) {
        viewModelScope.launch {
            prefs.setPosWholesaleMode(wholesale)
            _cart.value = _cart.value.map { line ->
                val price = if (wholesale) line.product.wholesalePrice else line.product.retailPrice
                line.copy(unitPrice = price)
            }
        }
    }

    fun addProductToCart(product: ProductEntity, qtyToAdd: Double = 1.0): Boolean {
        val existing = _cart.value.firstOrNull { it.product.id == product.id }
        val desiredQty = (existing?.quantity ?: 0.0) + qtyToAdd
        if (desiredQty > product.stockQuantity) {
            _toastMessage.value = "স্টক পর্যাপ্ত নেই: ${product.name} (${product.stockQuantity.toInt()})"
            return false
        }
        val defaultPrice = if (posWholesaleMode.value) product.wholesalePrice else product.retailPrice
        _cart.value = if (existing == null) {
            _cart.value + CartLine(product, qtyToAdd, defaultPrice)
        } else {
            _cart.value.map {
                if (it.product.id == product.id) it.copy(quantity = desiredQty) else it
            }
        }
        return true
    }

    fun scanBarcodeToCart(barcode: String): ProductEntity? {
        val match = snapshot.value.products.firstOrNull { it.barcode.equals(barcode.trim(), ignoreCase = true) }
        if (match == null) {
            _toastMessage.value = "বারকোড পাওয়া যায়নি: $barcode"
            return null
        }
        addProductToCart(match, 1.0)
        return match
    }

    fun updateCartItemQuantity(productId: Long, newQty: Double) {
        if (newQty <= 0.0) {
            _cart.value = _cart.value.filterNot { it.product.id == productId }
            return
        }
        _cart.value = _cart.value.map { line ->
            if (line.product.id == productId) {
                val capped = newQty.coerceAtMost(line.product.stockQuantity.coerceAtLeast(0.0))
                if (newQty > line.product.stockQuantity) {
                    _toastMessage.value = "সর্বোচ্চ স্টক: ${line.product.stockQuantity}"
                }
                line.copy(quantity = capped)
            } else line
        }
    }

    fun updateCartItemPrice(productId: Long, newPrice: Double) {
        if (newPrice < 0.0) return
        _cart.value = _cart.value.map { line ->
            if (line.product.id == productId) line.copy(unitPrice = newPrice) else line
        }
    }

    fun removeCartItem(productId: Long) {
        _cart.value = _cart.value.filterNot { it.product.id == productId }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun completeSale(
        actor: UserEntity?,
        discountAmount: Double,
        paidAmount: Double,
        paymentMethod: PaymentMethod,
        customerId: Long?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val inputs = _cart.value.map { CartItemInput(it.product, it.quantity, it.unitPrice) }
            repository.completeSale(
                actor = actor,
                cartItems = inputs,
                discountAmount = discountAmount,
                paidAmount = paidAmount,
                paymentMethod = paymentMethod,
                customerId = customerId,
                isWholesale = posWholesaleMode.value
            ).onSuccess { result ->
                _cart.value = emptyList()
                _lastSaleInvoice.value = result
                _toastMessage.value = "বিক্রি সম্পন্ন হয়েছে: ${result.sale.invoiceNumber}"
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Sale failed"
            }
        }
    }

    fun saveProduct(
        actor: UserEntity?,
        existingId: Long?,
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
        expiryDateMillis: Long?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveProduct(
                actor, existingId, name, barcode, category, brand, unit, imagePath,
                purchasePrice, wholesalePrice, retailPrice, stockQuantity, minStock, expiryDateMillis
            ).onSuccess {
                _toastMessage.value = "পণ্য সংরক্ষিত হয়েছে"
                onDone()
            }.onFailure {
                _toastMessage.value = it.message ?: "Failed to save product"
            }
        }
    }

    fun deleteProduct(actor: UserEntity?, productId: Long) {
        viewModelScope.launch {
            repository.deleteProduct(actor, productId)
                .onSuccess { _toastMessage.value = "পণ্য মুছে ফেলা হয়েছে" }
                .onFailure { _toastMessage.value = it.message ?: "Delete failed" }
        }
    }

    fun saveCustomer(
        actor: UserEntity?,
        existingId: Long?,
        name: String,
        phone: String,
        address: String,
        openingDue: Double,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveCustomer(actor, existingId, name, phone, address, openingDue)
                .onSuccess {
                    _toastMessage.value = "গ্রাহক সংরক্ষিত হয়েছে"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.message ?: "Failed" }
        }
    }

    fun receiveCustomerPayment(
        actor: UserEntity?,
        customerId: Long,
        amount: Double,
        paymentMethod: PaymentMethod,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.receiveCustomerPayment(actor, customerId, amount, paymentMethod, note)
                .onSuccess {
                    _toastMessage.value = "বাকি টাকা জমা হয়েছে"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.message ?: "Failed" }
        }
    }

    fun saveSupplier(
        actor: UserEntity?,
        name: String,
        company: String,
        phone: String,
        address: String,
        openingPayable: Double,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveSupplier(actor, name, company, phone, address, openingPayable)
                .onSuccess {
                    _toastMessage.value = "সাপ্লায়ার সংরক্ষিত হয়েছে"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.message ?: "Failed" }
        }
    }

    fun paySupplier(
        actor: UserEntity?,
        supplierId: Long,
        amount: Double,
        paymentMethod: PaymentMethod,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.paySupplier(actor, supplierId, amount, paymentMethod, note)
                .onSuccess {
                    _toastMessage.value = "সাপ্লায়ার পেমেন্ট সম্পন্ন হয়েছে"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.message ?: "Failed" }
        }
    }

    fun recordPurchase(
        actor: UserEntity?,
        supplierId: Long,
        invoiceNumber: String,
        items: List<PurchaseItemInput>,
        paidAmount: Double,
        paymentMethod: PaymentMethod,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.recordPurchase(actor, supplierId, invoiceNumber, items, paidAmount, paymentMethod, notes)
                .onSuccess {
                    _toastMessage.value = "ক্রয় এন্ট্রি সংরক্ষিত হয়েছে"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.message ?: "Failed" }
        }
    }

    fun recordExpense(
        actor: UserEntity?,
        category: String,
        description: String,
        amount: Double,
        paymentMethod: PaymentMethod,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.recordExpense(actor, category, description, amount, paymentMethod)
                .onSuccess {
                    _toastMessage.value = "খরচ সংরক্ষিত হয়েছে"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.message ?: "Failed" }
        }
    }

    fun recordManualCashTransaction(
        actor: UserEntity?,
        paymentMethod: PaymentMethod,
        amount: Double,
        isInflow: Boolean,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.recordManualCashTransaction(actor, paymentMethod, amount, isInflow, note)
                .onSuccess {
                    _toastMessage.value = "ক্যাশবুক আপডেট হয়েছে"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.message ?: "Failed" }
        }
    }

    fun createStaffUser(
        actor: UserEntity?,
        fullName: String,
        username: String,
        pin: String,
        permissions: StaffPermissionsInput,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createStaffUser(actor, fullName, username, pin, permissions)
                .onSuccess {
                    _toastMessage.value = "স্টাফ অ্যাকাউন্ট তৈরি হয়েছে"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.message ?: "Failed" }
        }
    }

    fun updateStaffUser(
        actor: UserEntity?,
        targetUserId: Long,
        fullName: String,
        isActive: Boolean,
        newPin: String?,
        permissions: StaffPermissionsInput,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateStaffUser(actor, targetUserId, fullName, isActive, newPin, permissions)
                .onSuccess {
                    _toastMessage.value = "স্টাফ তথ্য আপডেট হয়েছে"
                    onDone()
                }
                .onFailure { _toastMessage.value = it.message ?: "Failed" }
        }
    }

    fun deleteStaffUser(actor: UserEntity?, targetUserId: Long) {
        viewModelScope.launch {
            repository.deleteStaffUser(actor, targetUserId)
                .onSuccess { _toastMessage.value = "স্টাফ মুছে ফেলা হয়েছে" }
                .onFailure { _toastMessage.value = it.message ?: "Failed" }
        }
    }

    fun updateShopSettings(
        actor: UserEntity?,
        shopName: String,
        shopAddress: String,
        shopPhone: String,
        logoPath: String?,
        invoiceFooter: String,
        nearExpiryAlertDays: Int,
        defaultMinStock: Double
    ) {
        viewModelScope.launch {
            repository.updateShopSettings(
                actor, shopName, shopAddress, shopPhone, logoPath,
                invoiceFooter, nearExpiryAlertDays, defaultMinStock
            ).onSuccess {
                _toastMessage.value = "দোকান সেটিংস সংরক্ষিত হয়েছে"
            }.onFailure {
                _toastMessage.value = it.message ?: "Failed"
            }
        }
    }

    suspend fun copyImageUri(context: Context, uri: Uri): String? =
        repository.copyPickedImageToInternalStorage(context, uri)

    suspend fun loadSaleItems(saleId: Long): List<SaleItemEntity> =
        repository.getSaleItems(saleId)

    suspend fun exportBackupJson(actor: UserEntity?): Result<String> =
        repository.exportBackupJson(actor)

    suspend fun restoreBackupJson(actor: UserEntity?, jsonString: String): Result<Int> =
        repository.restoreBackupJson(actor, jsonString)

    private data class CoreLists(
        val products: List<ProductEntity>,
        val sales: List<SaleEntity>,
        val saleItems: List<SaleItemEntity>,
        val purchases: List<PurchaseEntity>,
        val expenses: List<ExpenseEntity>
    )

    private data class KhataLists(
        val customers: List<CustomerEntity>,
        val custLedger: List<CustomerLedgerEntity>,
        val suppliers: List<SupplierEntity>,
        val suppLedger: List<SupplierLedgerEntity>,
        val balances: List<AccountBalanceEntity>
    )

    private data class AdminLists(
        val cashTx: List<CashTransactionEntity>,
        val users: List<UserEntity>,
        val logs: List<AuditLogEntity>,
        val settings: ShopSettingsEntity
    )
}
