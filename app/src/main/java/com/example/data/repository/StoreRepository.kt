package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.model.AccountBalanceEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.CashTransactionEntity
import com.example.data.model.CashTxType
import com.example.data.model.CustomerEntity
import com.example.data.model.CustomerLedgerEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.LedgerEntryType
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductEntity
import com.example.data.model.PurchaseEntity
import com.example.data.model.PurchaseItemEntity
import com.example.data.model.SaleEntity
import com.example.data.model.SaleItemEntity
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.SupplierEntity
import com.example.data.model.SupplierLedgerEntity
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.security.PasswordHasher
import com.example.data.security.PermissionGuard
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class CartItemInput(
    val product: ProductEntity,
    val quantity: Double,
    val unitPrice: Double
)

data class PurchaseItemInput(
    val product: ProductEntity,
    val quantity: Double,
    val unitCost: Double
)

data class SaleWithItems(
    val sale: SaleEntity,
    val items: List<SaleItemEntity>
)

data class StaffPermissionsInput(
    val canEditProducts: Boolean = true,
    val canDeleteProducts: Boolean = false,
    val canAdjustPriceInPos: Boolean = false,
    val canApplyDiscountInPos: Boolean = true,
    val canViewPurchaseCostAndProfit: Boolean = false,
    val canManagePurchases: Boolean = false,
    val canManageExpenses: Boolean = false,
    val canViewReportsAndExport: Boolean = false,
    val canManageKhataPayments: Boolean = true,
    val canManageSettings: Boolean = false
)

class StoreRepository(private val db: AppDatabase) {
    private val userDao = db.userDao()
    private val productDao = db.productDao()
    private val salesDao = db.salesDao()
    private val purchaseExpenseDao = db.purchaseExpenseDao()
    private val khataDao = db.khataDao()
    private val adminDao = db.adminDao()

    val ownerCount: Flow<Int> = userDao.observeOwnerCount()
    val allUsers: Flow<List<UserEntity>> = userDao.observeAllUsers()
    val activeUsers: Flow<List<UserEntity>> = userDao.observeActiveUsers()
    val products: Flow<List<ProductEntity>> = productDao.observeAllProducts()
    val sales: Flow<List<SaleEntity>> = salesDao.observeAllSales()
    val saleItems: Flow<List<SaleItemEntity>> = salesDao.observeAllSaleItems()
    val purchases: Flow<List<PurchaseEntity>> = purchaseExpenseDao.observeAllPurchases()
    val expenses: Flow<List<ExpenseEntity>> = purchaseExpenseDao.observeAllExpenses()
    val customers: Flow<List<CustomerEntity>> = khataDao.observeCustomers()
    val customerLedger: Flow<List<CustomerLedgerEntity>> = khataDao.observeAllCustomerLedger()
    val suppliers: Flow<List<SupplierEntity>> = khataDao.observeSuppliers()
    val supplierLedger: Flow<List<SupplierLedgerEntity>> = khataDao.observeAllSupplierLedger()
    val accountBalances: Flow<List<AccountBalanceEntity>> = khataDao.observeAccountBalances()
    val cashTransactions: Flow<List<CashTransactionEntity>> = khataDao.observeCashTransactions()
    val auditLogs: Flow<List<AuditLogEntity>> = adminDao.observeAuditLogs()
    val shopSettings: Flow<ShopSettingsEntity?> = adminDao.observeShopSettings()

    fun observeUserById(userId: Long): Flow<UserEntity?> = userDao.observeUserById(userId)

    suspend fun getSaleItems(saleId: Long): List<SaleItemEntity> = salesDao.getSaleItems(saleId)

    suspend fun registerInitialOwner(
        fullName: String,
        username: String,
        pin: String
    ): Result<UserEntity> = runCatching {
        val cleanName = fullName.trim()
        val cleanUser = username.trim().lowercase()
        require(cleanName.isNotBlank()) { "Name is required" }
        require(cleanUser.length >= 3) { "Username must be at least 3 characters" }
        require(pin.length >= 4) { "PIN/Password must be at least 4 characters" }

        db.withTransaction {
            if (userDao.getOwnerCount() > 0) {
                throw SecurityException("Owner account already exists. Ask the Owner to sign in.")
            }
            AppDatabase.seedDefaults(db)
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPin(pin, salt)
            val owner = UserEntity(
                fullName = cleanName,
                username = cleanUser,
                pinHash = hash,
                pinSalt = salt,
                role = UserRole.OWNER_ADMIN.name,
                isActive = true,
                canEditProducts = true,
                canDeleteProducts = true,
                canAdjustPriceInPos = true,
                canApplyDiscountInPos = true,
                canViewPurchaseCostAndProfit = true,
                canManagePurchases = true,
                canManageExpenses = true,
                canViewReportsAndExport = true,
                canManageKhataPayments = true,
                canManageSettings = true
            )
            val id = userDao.insertUser(owner)
            val saved = owner.copy(id = id)
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = id,
                    actorName = saved.fullName,
                    actorRole = saved.role,
                    actionType = "CREATE_OWNER",
                    entityType = "USER",
                    entityId = id.toString(),
                    summary = "Initial Super Admin account created: ${saved.username}"
                )
            )
            saved
        }
    }

    suspend fun login(username: String, pin: String): Result<UserEntity> = runCatching {
        val cleanUser = username.trim().lowercase()
        val user = userDao.getUserByUsername(cleanUser)
            ?: throw IllegalArgumentException("User not found")
        if (!user.isActive) {
            throw SecurityException("Account is disabled by Owner")
        }
        if (!PasswordHasher.verifyPin(pin, user.pinSalt, user.pinHash)) {
            throw SecurityException("Incorrect PIN / Password")
        }
        AppDatabase.seedDefaults(db)
        user
    }

    suspend fun createStaffUser(
        actor: UserEntity?,
        fullName: String,
        username: String,
        pin: String,
        permissions: StaffPermissionsInput
    ): Result<Unit> = runCatching {
        PermissionGuard.requireAdmin(actor)
        val cleanName = fullName.trim()
        val cleanUser = username.trim().lowercase()
        require(cleanName.isNotBlank()) { "Staff name required" }
        require(cleanUser.length >= 3) { "Username must be at least 3 chars" }
        require(pin.length >= 4) { "PIN must be at least 4 chars" }
        if (userDao.getUserByUsername(cleanUser) != null) {
            throw IllegalArgumentException("Username already exists")
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPin(pin, salt)
        db.withTransaction {
            val staff = UserEntity(
                fullName = cleanName,
                username = cleanUser,
                pinHash = hash,
                pinSalt = salt,
                role = UserRole.STAFF.name,
                isActive = true,
                canEditProducts = permissions.canEditProducts,
                canDeleteProducts = permissions.canDeleteProducts,
                canAdjustPriceInPos = permissions.canAdjustPriceInPos,
                canApplyDiscountInPos = permissions.canApplyDiscountInPos,
                canViewPurchaseCostAndProfit = permissions.canViewPurchaseCostAndProfit,
                canManagePurchases = permissions.canManagePurchases,
                canManageExpenses = permissions.canManageExpenses,
                canViewReportsAndExport = permissions.canViewReportsAndExport,
                canManageKhataPayments = permissions.canManageKhataPayments,
                canManageSettings = false
            )
            val id = userDao.insertUser(staff)
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor!!.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "CREATE_STAFF",
                    entityType = "USER",
                    entityId = id.toString(),
                    summary = "Created staff account @${staff.username}"
                )
            )
        }
    }

    suspend fun updateStaffUser(
        actor: UserEntity?,
        targetUserId: Long,
        fullName: String,
        isActive: Boolean,
        newPin: String?,
        permissions: StaffPermissionsInput
    ): Result<Unit> = runCatching {
        PermissionGuard.requireAdmin(actor)
        val existing = userDao.getUserById(targetUserId) ?: throw IllegalArgumentException("User not found")
        if (existing.isAdmin) {
            throw SecurityException("Owner role and permissions cannot be modified here")
        }
        val cleanName = fullName.trim()
        require(cleanName.isNotBlank()) { "Name required" }
        val (salt, hash) = if (!newPin.isNullOrBlank()) {
            require(newPin.length >= 4) { "PIN must be at least 4 chars" }
            val newSalt = PasswordHasher.generateSalt()
            newSalt to PasswordHasher.hashPin(newPin, newSalt)
        } else {
            existing.pinSalt to existing.pinHash
        }
        db.withTransaction {
            userDao.updateUser(
                existing.copy(
                    fullName = cleanName,
                    isActive = isActive,
                    pinSalt = salt,
                    pinHash = hash,
                    role = UserRole.STAFF.name,
                    canEditProducts = permissions.canEditProducts,
                    canDeleteProducts = permissions.canDeleteProducts,
                    canAdjustPriceInPos = permissions.canAdjustPriceInPos,
                    canApplyDiscountInPos = permissions.canApplyDiscountInPos,
                    canViewPurchaseCostAndProfit = permissions.canViewPurchaseCostAndProfit,
                    canManagePurchases = permissions.canManagePurchases,
                    canManageExpenses = permissions.canManageExpenses,
                    canViewReportsAndExport = permissions.canViewReportsAndExport,
                    canManageKhataPayments = permissions.canManageKhataPayments,
                    canManageSettings = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor!!.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "UPDATE_STAFF",
                    entityType = "USER",
                    entityId = targetUserId.toString(),
                    summary = "Updated staff @${existing.username} (active=$isActive)"
                )
            )
        }
    }

    suspend fun deleteStaffUser(actor: UserEntity?, targetUserId: Long): Result<Unit> = runCatching {
        PermissionGuard.requireAdmin(actor)
        val existing = userDao.getUserById(targetUserId) ?: throw IllegalArgumentException("User not found")
        if (existing.isAdmin) throw SecurityException("Cannot delete Owner account")
        db.withTransaction {
            userDao.deleteStaffUser(targetUserId)
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor!!.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "DELETE_STAFF",
                    entityType = "USER",
                    entityId = targetUserId.toString(),
                    summary = "Removed staff account @${existing.username}"
                )
            )
        }
    }

    suspend fun saveProduct(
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
        expiryDateMillis: Long?
    ): Result<Unit> = runCatching {
        if (!PermissionGuard.canEditProducts(actor)) {
            throw SecurityException("You do not have permission to add or edit products")
        }
        val cleanName = name.trim()
        val cleanBarcode = barcode.trim().ifBlank { Formatters.generateEan13Barcode() }
        require(cleanName.isNotBlank()) { "Product name is required" }
        require(retailPrice >= 0.0 && wholesalePrice >= 0.0 && purchasePrice >= 0.0) { "Prices cannot be negative" }
        require(stockQuantity >= 0.0 && minStock >= 0.0) { "Stock cannot be negative" }

        db.withTransaction {
            val now = System.currentTimeMillis()
            if (existingId == null || existingId <= 0L) {
                val dup = productDao.getProductByBarcode(cleanBarcode)
                if (dup != null) {
                    throw IllegalArgumentException("Barcode $cleanBarcode is already assigned to ${dup.name}")
                }
                val product = ProductEntity(
                    name = cleanName,
                    barcode = cleanBarcode,
                    category = category.trim().ifBlank { "General" },
                    brand = brand.trim().ifBlank { "Local" },
                    unit = unit.trim().ifBlank { "pcs" },
                    imagePath = imagePath,
                    purchasePrice = purchasePrice,
                    weightedAvgCost = purchasePrice,
                    wholesalePrice = wholesalePrice,
                    retailPrice = retailPrice,
                    stockQuantity = stockQuantity,
                    minStock = minStock,
                    expiryDateMillis = expiryDateMillis,
                    createdAt = now,
                    updatedAt = now
                )
                val newId = productDao.insertProduct(product)
                adminDao.insertAuditLog(
                    AuditLogEntity(
                        actorUserId = actor!!.id,
                        actorName = actor.fullName,
                        actorRole = actor.role,
                        actionType = "CREATE_PRODUCT",
                        entityType = "PRODUCT",
                        entityId = newId.toString(),
                        summary = "Added product $cleanName (Stock: ${Formatters.formatQty(stockQuantity)}, Retail: ${Formatters.formatTaka(retailPrice)})"
                    )
                )
            } else {
                val old = productDao.getProductById(existingId) ?: throw IllegalArgumentException("Product not found")
                val dup = productDao.getProductByBarcode(cleanBarcode)
                if (dup != null && dup.id != existingId) {
                    throw IllegalArgumentException("Barcode $cleanBarcode belongs to ${dup.name}")
                }
                val newWac = if (old.stockQuantity <= 0.0) purchasePrice else old.weightedAvgCost
                val updated = old.copy(
                    name = cleanName,
                    barcode = cleanBarcode,
                    category = category.trim().ifBlank { "General" },
                    brand = brand.trim().ifBlank { "Local" },
                    unit = unit.trim().ifBlank { "pcs" },
                    imagePath = imagePath ?: old.imagePath,
                    purchasePrice = purchasePrice,
                    weightedAvgCost = newWac,
                    wholesalePrice = wholesalePrice,
                    retailPrice = retailPrice,
                    stockQuantity = stockQuantity,
                    minStock = minStock,
                    expiryDateMillis = expiryDateMillis,
                    updatedAt = now
                )
                productDao.updateProduct(updated)
                adminDao.insertAuditLog(
                    AuditLogEntity(
                        actorUserId = actor!!.id,
                        actorName = actor.fullName,
                        actorRole = actor.role,
                        actionType = "UPDATE_PRODUCT",
                        entityType = "PRODUCT",
                        entityId = existingId.toString(),
                        summary = "Edited $cleanName: Retail ${Formatters.formatTaka(old.retailPrice)} -> ${Formatters.formatTaka(retailPrice)}, Stock ${Formatters.formatQty(old.stockQuantity)} -> ${Formatters.formatQty(stockQuantity)}"
                    )
                )
            }
        }
    }

    suspend fun deleteProduct(actor: UserEntity?, productId: Long): Result<Unit> = runCatching {
        if (!PermissionGuard.canDeleteProducts(actor)) {
            throw SecurityException("Permission denied to delete products")
        }
        val old = productDao.getProductById(productId) ?: throw IllegalArgumentException("Product not found")
        db.withTransaction {
            productDao.softDeleteProduct(productId)
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor!!.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "DELETE_PRODUCT",
                    entityType = "PRODUCT",
                    entityId = productId.toString(),
                    summary = "Archived product ${old.name} (${old.barcode})"
                )
            )
        }
    }

    suspend fun completeSale(
        actor: UserEntity?,
        cartItems: List<CartItemInput>,
        discountAmount: Double,
        paidAmount: Double,
        paymentMethod: PaymentMethod,
        customerId: Long?,
        isWholesale: Boolean
    ): Result<SaleWithItems> = runCatching {
        PermissionGuard.requireActiveUser(actor)
        require(cartItems.isNotEmpty()) { "Cart is empty" }
        require(discountAmount >= 0.0 && paidAmount >= 0.0) { "Amounts cannot be negative" }
        if (discountAmount > 0.0 && !PermissionGuard.canApplyDiscountInPos(actor)) {
            throw SecurityException("Not permitted to apply discounts")
        }

        db.withTransaction {
            var subtotal = 0.0
            var totalCost = 0.0
            val preparedItems = mutableListOf<Pair<ProductEntity, CartItemInput>>()

            for (item in cartItems) {
                require(item.quantity > 0.0) { "Quantity must be positive" }
                val fresh = productDao.getProductById(item.product.id)
                    ?: throw IllegalArgumentException("Product ${item.product.name} not found")
                if (fresh.stockQuantity < item.quantity) {
                    throw IllegalStateException("Insufficient stock for ${fresh.name} (${Formatters.formatQty(fresh.stockQuantity)} left)")
                }
                val standardPrice = if (isWholesale) fresh.wholesalePrice else fresh.retailPrice
                if (kotlin.math.abs(item.unitPrice - standardPrice) > 0.01 &&
                    !PermissionGuard.canAdjustPriceInPos(actor)
                ) {
                    throw SecurityException("Not permitted to manually override item price")
                }
                subtotal += item.quantity * item.unitPrice
                totalCost += item.quantity * fresh.weightedAvgCost
                preparedItems += fresh to item
            }

            val boundedDiscount = discountAmount.coerceAtMost(subtotal)
            val netTotal = (subtotal - boundedDiscount).coerceAtLeast(0.0)
            val boundedPaid = paidAmount.coerceAtMost(netTotal)
            val dueAmount = (netTotal - boundedPaid).coerceAtLeast(0.0)

            val customer = if (customerId != null) {
                khataDao.getCustomerById(customerId) ?: throw IllegalArgumentException("Customer not found")
            } else {
                null
            }
            if (dueAmount > 0.01 && customer == null) {
                throw IllegalArgumentException("Select a Customer to record credit due (${Formatters.formatTaka(dueAmount)})")
            }

            val now = System.currentTimeMillis()
            val invoiceNumber = "INV-${(now / 1000).toString().takeLast(6)}"
            val profit = netTotal - totalCost

            val sale = SaleEntity(
                invoiceNumber = invoiceNumber,
                customerId = customer?.id,
                customerName = customer?.name ?: "Walk-in",
                subtotal = subtotal,
                discountAmount = boundedDiscount,
                netTotal = netTotal,
                totalCost = totalCost,
                profit = profit,
                paidAmount = boundedPaid,
                dueAmount = dueAmount,
                paymentMethod = paymentMethod.name,
                isWholesale = isWholesale,
                cashierUserId = actor!!.id,
                cashierName = actor.fullName,
                createdAt = now,
                updatedAt = now
            )
            val saleId = salesDao.insertSale(sale)
            val savedSale = sale.copy(id = saleId)

            val saleItems = preparedItems.map { (fresh, input) ->
                productDao.updateProduct(
                    fresh.copy(
                        stockQuantity = fresh.stockQuantity - input.quantity,
                        updatedAt = now
                    )
                )
                SaleItemEntity(
                    saleId = saleId,
                    productId = fresh.id,
                    productName = fresh.name,
                    barcode = fresh.barcode,
                    quantity = input.quantity,
                    unitPrice = input.unitPrice,
                    costPriceAtSale = fresh.weightedAvgCost,
                    lineTotal = input.quantity * input.unitPrice
                )
            }
            salesDao.insertSaleItems(saleItems)

            if (boundedPaid > 0.0) {
                adjustAccountBalanceInternal(paymentMethod, boundedPaid, now)
                khataDao.insertCashTransaction(
                    CashTransactionEntity(
                        txType = CashTxType.SALE_INCOME.name,
                        paymentMethod = paymentMethod.name,
                        amount = boundedPaid,
                        isInflow = true,
                        note = "POS Sale $invoiceNumber (${customer?.name ?: "Walk-in"})",
                        userId = actor.id,
                        userName = actor.fullName,
                        createdAt = now
                    )
                )
            }

            if (dueAmount > 0.01 && customer != null) {
                val newDue = customer.totalDue + dueAmount
                khataDao.updateCustomer(customer.copy(totalDue = newDue, updatedAt = now))
                khataDao.insertCustomerLedger(
                    CustomerLedgerEntity(
                        customerId = customer.id,
                        customerName = customer.name,
                        entryType = LedgerEntryType.CREDIT_DEBIT.name,
                        amount = dueAmount,
                        balanceAfter = newDue,
                        paymentMethod = paymentMethod.name,
                        referenceNote = "Credit Sale $invoiceNumber",
                        createdByUserId = actor.id,
                        createdByName = actor.fullName,
                        createdAt = now
                    )
                )
            }

            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "POS_SALE",
                    entityType = "SALE",
                    entityId = invoiceNumber,
                    summary = "Sale $invoiceNumber: Total ${Formatters.formatTaka(netTotal)}, Paid ${Formatters.formatTaka(boundedPaid)}, Due ${Formatters.formatTaka(dueAmount)}"
                )
            )
            SaleWithItems(savedSale, saleItems)
        }
    }

    suspend fun recordPurchase(
        actor: UserEntity?,
        supplierId: Long,
        invoiceNumber: String,
        items: List<PurchaseItemInput>,
        paidAmount: Double,
        paymentMethod: PaymentMethod,
        notes: String
    ): Result<Unit> = runCatching {
        if (!PermissionGuard.canManagePurchases(actor)) {
            throw SecurityException("Permission denied to record purchases")
        }
        require(items.isNotEmpty()) { "Add at least one product to the purchase" }
        require(paidAmount >= 0.0) { "Paid amount cannot be negative" }

        db.withTransaction {
            val supplier = khataDao.getSupplierById(supplierId)
                ?: throw IllegalArgumentException("Select a valid supplier")
            val now = System.currentTimeMillis()
            val cleanInv = invoiceNumber.trim().ifBlank { "PUR-${(now / 1000).toString().takeLast(6)}" }
            val totalAmount = items.sumOf { it.quantity * it.unitCost }
            val boundedPaid = paidAmount.coerceAtMost(totalAmount)
            val dueAmount = (totalAmount - boundedPaid).coerceAtLeast(0.0)

            val purchase = PurchaseEntity(
                invoiceNumber = cleanInv,
                supplierId = supplier.id,
                supplierName = supplier.name,
                totalAmount = totalAmount,
                paidAmount = boundedPaid,
                dueAmount = dueAmount,
                paymentMethod = paymentMethod.name,
                notes = notes.trim(),
                createdByUserId = actor!!.id,
                createdByName = actor.fullName,
                createdAt = now
            )
            val purchaseId = purchaseExpenseDao.insertPurchase(purchase)

            val purchaseItems = items.map { input ->
                require(input.quantity > 0.0 && input.unitCost >= 0.0) { "Invalid item quantity or cost" }
                val fresh = productDao.getProductById(input.product.id)
                    ?: throw IllegalArgumentException("Product ${input.product.name} not found")
                val existingStock = fresh.stockQuantity.coerceAtLeast(0.0)
                val newStock = existingStock + input.quantity
                val newWac = if (newStock > 0.0) {
                    ((existingStock * fresh.weightedAvgCost) + (input.quantity * input.unitCost)) / newStock
                } else {
                    input.unitCost
                }
                productDao.updateProduct(
                    fresh.copy(
                        stockQuantity = newStock,
                        purchasePrice = input.unitCost,
                        weightedAvgCost = newWac,
                        updatedAt = now
                    )
                )
                PurchaseItemEntity(
                    purchaseId = purchaseId,
                    productId = fresh.id,
                    productName = fresh.name,
                    quantity = input.quantity,
                    unitCost = input.unitCost,
                    lineTotal = input.quantity * input.unitCost
                )
            }
            purchaseExpenseDao.insertPurchaseItems(purchaseItems)

            if (boundedPaid > 0.0) {
                adjustAccountBalanceInternal(paymentMethod, -boundedPaid, now)
                khataDao.insertCashTransaction(
                    CashTransactionEntity(
                        txType = CashTxType.PURCHASE_PAYMENT.name,
                        paymentMethod = paymentMethod.name,
                        amount = boundedPaid,
                        isInflow = false,
                        note = "Purchase $cleanInv (${supplier.name})",
                        userId = actor.id,
                        userName = actor.fullName,
                        createdAt = now
                    )
                )
            }

            if (dueAmount > 0.01) {
                val newPayable = supplier.totalPayable + dueAmount
                khataDao.updateSupplier(supplier.copy(totalPayable = newPayable, updatedAt = now))
                khataDao.insertSupplierLedger(
                    SupplierLedgerEntity(
                        supplierId = supplier.id,
                        supplierName = supplier.name,
                        entryType = LedgerEntryType.CREDIT_DEBIT.name,
                        amount = dueAmount,
                        balanceAfter = newPayable,
                        paymentMethod = paymentMethod.name,
                        referenceNote = "Credit Purchase $cleanInv",
                        createdByUserId = actor.id,
                        createdByName = actor.fullName,
                        createdAt = now
                    )
                )
            }

            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "PURCHASE",
                    entityType = "PURCHASE",
                    entityId = cleanInv,
                    summary = "Purchase $cleanInv from ${supplier.name}: Total ${Formatters.formatTaka(totalAmount)}, Due ${Formatters.formatTaka(dueAmount)}"
                )
            )
        }
    }

    suspend fun recordExpense(
        actor: UserEntity?,
        category: String,
        description: String,
        amount: Double,
        paymentMethod: PaymentMethod
    ): Result<Unit> = runCatching {
        if (!PermissionGuard.canManageExpenses(actor)) {
            throw SecurityException("Permission denied to record expenses")
        }
        require(amount > 0.0) { "Expense amount must be greater than zero" }
        val cleanDesc = description.trim().ifBlank { category }

        db.withTransaction {
            val now = System.currentTimeMillis()
            val expId = purchaseExpenseDao.insertExpense(
                ExpenseEntity(
                    category = category,
                    description = cleanDesc,
                    amount = amount,
                    paymentMethod = paymentMethod.name,
                    createdByUserId = actor!!.id,
                    createdByName = actor.fullName,
                    createdAt = now
                )
            )
            adjustAccountBalanceInternal(paymentMethod, -amount, now)
            khataDao.insertCashTransaction(
                CashTransactionEntity(
                    txType = CashTxType.EXPENSE.name,
                    paymentMethod = paymentMethod.name,
                    amount = amount,
                    isInflow = false,
                    note = "Expense [$category]: $cleanDesc",
                    userId = actor.id,
                    userName = actor.fullName,
                    createdAt = now
                )
            )
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "EXPENSE",
                    entityType = "EXPENSE",
                    entityId = expId.toString(),
                    summary = "Expense ${Formatters.formatTaka(amount)} ($category) via ${paymentMethod.name}"
                )
            )
        }
    }

    suspend fun saveCustomer(
        actor: UserEntity?,
        existingId: Long?,
        name: String,
        phone: String,
        address: String,
        openingDue: Double
    ): Result<Unit> = runCatching {
        PermissionGuard.requireActiveUser(actor)
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        require(cleanName.isNotBlank()) { "Customer name required" }
        require(cleanPhone.isNotBlank()) { "Phone number required" }
        require(openingDue >= 0.0) { "Due cannot be negative" }

        db.withTransaction {
            val now = System.currentTimeMillis()
            if (existingId == null || existingId <= 0L) {
                val id = khataDao.insertCustomer(
                    CustomerEntity(
                        name = cleanName,
                        phone = cleanPhone,
                        address = address.trim(),
                        totalDue = openingDue,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                if (openingDue > 0.0) {
                    khataDao.insertCustomerLedger(
                        CustomerLedgerEntity(
                            customerId = id,
                            customerName = cleanName,
                            entryType = LedgerEntryType.ADJUSTMENT.name,
                            amount = openingDue,
                            balanceAfter = openingDue,
                            referenceNote = "Opening Due Balance",
                            createdByUserId = actor!!.id,
                            createdByName = actor.fullName,
                            createdAt = now
                        )
                    )
                }
                adminDao.insertAuditLog(
                    AuditLogEntity(
                        actorUserId = actor!!.id,
                        actorName = actor.fullName,
                        actorRole = actor.role,
                        actionType = "CREATE_CUSTOMER",
                        entityType = "CUSTOMER",
                        entityId = id.toString(),
                        summary = "Added customer $cleanName ($cleanPhone)"
                    )
                )
            } else {
                val old = khataDao.getCustomerById(existingId) ?: throw IllegalArgumentException("Customer not found")
                khataDao.updateCustomer(
                    old.copy(
                        name = cleanName,
                        phone = cleanPhone,
                        address = address.trim(),
                        updatedAt = now
                    )
                )
                adminDao.insertAuditLog(
                    AuditLogEntity(
                        actorUserId = actor!!.id,
                        actorName = actor.fullName,
                        actorRole = actor.role,
                        actionType = "UPDATE_CUSTOMER",
                        entityType = "CUSTOMER",
                        entityId = existingId.toString(),
                        summary = "Updated customer $cleanName ($cleanPhone)"
                    )
                )
            }
        }
    }

    suspend fun receiveCustomerPayment(
        actor: UserEntity?,
        customerId: Long,
        amount: Double,
        paymentMethod: PaymentMethod,
        note: String
    ): Result<Unit> = runCatching {
        if (!PermissionGuard.canManageKhataPayments(actor)) {
            throw SecurityException("Permission denied for Khata payments")
        }
        require(amount > 0.0) { "Payment amount must be positive" }

        db.withTransaction {
            val customer = khataDao.getCustomerById(customerId)
                ?: throw IllegalArgumentException("Customer not found")
            val now = System.currentTimeMillis()
            val newDue = (customer.totalDue - amount).coerceAtLeast(0.0)
            khataDao.updateCustomer(customer.copy(totalDue = newDue, updatedAt = now))
            khataDao.insertCustomerLedger(
                CustomerLedgerEntity(
                    customerId = customer.id,
                    customerName = customer.name,
                    entryType = LedgerEntryType.PAYMENT_SETTLEMENT.name,
                    amount = amount,
                    balanceAfter = newDue,
                    paymentMethod = paymentMethod.name,
                    referenceNote = note.trim().ifBlank { "Due Payment Received" },
                    createdByUserId = actor!!.id,
                    createdByName = actor.fullName,
                    createdAt = now
                )
            )
            adjustAccountBalanceInternal(paymentMethod, amount, now)
            khataDao.insertCashTransaction(
                CashTransactionEntity(
                    txType = CashTxType.CUSTOMER_DUE_PAYMENT.name,
                    paymentMethod = paymentMethod.name,
                    amount = amount,
                    isInflow = true,
                    note = "Due received from ${customer.name}",
                    userId = actor.id,
                    userName = actor.fullName,
                    createdAt = now
                )
            )
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "CUSTOMER_PAYMENT",
                    entityType = "CUSTOMER",
                    entityId = customerId.toString(),
                    summary = "Received ${Formatters.formatTaka(amount)} from ${customer.name} via ${paymentMethod.name}"
                )
            )
        }
    }

    suspend fun saveSupplier(
        actor: UserEntity?,
        name: String,
        company: String,
        phone: String,
        address: String,
        openingPayable: Double
    ): Result<Unit> = runCatching {
        if (!PermissionGuard.canManagePurchases(actor) && !PermissionGuard.canManageKhataPayments(actor)) {
            throw SecurityException("Permission denied to add suppliers")
        }
        require(name.isNotBlank() && phone.isNotBlank()) { "Supplier name and phone required" }
        require(openingPayable >= 0.0) { "Payable cannot be negative" }

        db.withTransaction {
            val now = System.currentTimeMillis()
            val id = khataDao.insertSupplier(
                SupplierEntity(
                    name = name.trim(),
                    company = company.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    totalPayable = openingPayable,
                    createdAt = now,
                    updatedAt = now
                )
            )
            if (openingPayable > 0.0) {
                khataDao.insertSupplierLedger(
                    SupplierLedgerEntity(
                        supplierId = id,
                        supplierName = name.trim(),
                        entryType = LedgerEntryType.ADJUSTMENT.name,
                        amount = openingPayable,
                        balanceAfter = openingPayable,
                        referenceNote = "Opening Payable",
                        createdByUserId = actor!!.id,
                        createdByName = actor.fullName,
                        createdAt = now
                    )
                )
            }
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor!!.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "CREATE_SUPPLIER",
                    entityType = "SUPPLIER",
                    entityId = id.toString(),
                    summary = "Added supplier ${name.trim()}"
                )
            )
        }
    }

    suspend fun paySupplier(
        actor: UserEntity?,
        supplierId: Long,
        amount: Double,
        paymentMethod: PaymentMethod,
        note: String
    ): Result<Unit> = runCatching {
        if (!PermissionGuard.canManageKhataPayments(actor) && !PermissionGuard.canManagePurchases(actor)) {
            throw SecurityException("Permission denied to pay suppliers")
        }
        require(amount > 0.0) { "Amount must be positive" }

        db.withTransaction {
            val supplier = khataDao.getSupplierById(supplierId)
                ?: throw IllegalArgumentException("Supplier not found")
            val now = System.currentTimeMillis()
            val newPayable = (supplier.totalPayable - amount).coerceAtLeast(0.0)
            khataDao.updateSupplier(supplier.copy(totalPayable = newPayable, updatedAt = now))
            khataDao.insertSupplierLedger(
                SupplierLedgerEntity(
                    supplierId = supplier.id,
                    supplierName = supplier.name,
                    entryType = LedgerEntryType.PAYMENT_SETTLEMENT.name,
                    amount = amount,
                    balanceAfter = newPayable,
                    paymentMethod = paymentMethod.name,
                    referenceNote = note.trim().ifBlank { "Supplier Payment" },
                    createdByUserId = actor!!.id,
                    createdByName = actor.fullName,
                    createdAt = now
                )
            )
            adjustAccountBalanceInternal(paymentMethod, -amount, now)
            khataDao.insertCashTransaction(
                CashTransactionEntity(
                    txType = CashTxType.SUPPLIER_DUE_PAYMENT.name,
                    paymentMethod = paymentMethod.name,
                    amount = amount,
                    isInflow = false,
                    note = "Paid supplier ${supplier.name}",
                    userId = actor.id,
                    userName = actor.fullName,
                    createdAt = now
                )
            )
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "SUPPLIER_PAYMENT",
                    entityType = "SUPPLIER",
                    entityId = supplierId.toString(),
                    summary = "Paid ${Formatters.formatTaka(amount)} to ${supplier.name} via ${paymentMethod.name}"
                )
            )
        }
    }

    suspend fun recordManualCashTransaction(
        actor: UserEntity?,
        paymentMethod: PaymentMethod,
        amount: Double,
        isInflow: Boolean,
        note: String
    ): Result<Unit> = runCatching {
        PermissionGuard.requireAdmin(actor)
        require(amount > 0.0) { "Amount must be positive" }
        db.withTransaction {
            val now = System.currentTimeMillis()
            val delta = if (isInflow) amount else -amount
            adjustAccountBalanceInternal(paymentMethod, delta, now)
            khataDao.insertCashTransaction(
                CashTransactionEntity(
                    txType = if (isInflow) CashTxType.MANUAL_CASH_IN.name else CashTxType.MANUAL_CASH_OUT.name,
                    paymentMethod = paymentMethod.name,
                    amount = amount,
                    isInflow = isInflow,
                    note = note.trim().ifBlank { if (isInflow) "Cash Deposit" else "Cash Withdrawal" },
                    userId = actor!!.id,
                    userName = actor.fullName,
                    createdAt = now
                )
            )
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = if (isInflow) "CASH_IN" else "CASH_OUT",
                    entityType = "ACCOUNT",
                    entityId = paymentMethod.name,
                    summary = "${if (isInflow) "Added" else "Withdrew"} ${Formatters.formatTaka(amount)} in ${paymentMethod.name}"
                )
            )
        }
    }

    suspend fun updateShopSettings(
        actor: UserEntity?,
        shopName: String,
        shopAddress: String,
        shopPhone: String,
        logoPath: String?,
        invoiceFooter: String,
        nearExpiryAlertDays: Int,
        defaultMinStock: Double
    ): Result<Unit> = runCatching {
        PermissionGuard.requireAdmin(actor)
        require(shopName.isNotBlank()) { "Shop name required" }
        db.withTransaction {
            val old = adminDao.getShopSettings() ?: ShopSettingsEntity()
            val updated = old.copy(
                shopName = shopName.trim(),
                shopAddress = shopAddress.trim(),
                shopPhone = shopPhone.trim(),
                logoPath = logoPath ?: old.logoPath,
                invoiceFooter = invoiceFooter.trim(),
                nearExpiryAlertDays = nearExpiryAlertDays.coerceIn(1, 365),
                defaultMinStock = defaultMinStock.coerceAtLeast(0.0),
                updatedAt = System.currentTimeMillis()
            )
            adminDao.upsertShopSettings(updated)
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor!!.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "UPDATE_SETTINGS",
                    entityType = "SHOP_SETTINGS",
                    entityId = "1",
                    summary = "Updated shop settings for ${updated.shopName}"
                )
            )
        }
    }

    suspend fun copyPickedImageToInternalStorage(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val imagesDir = File(context.filesDir, "images").apply { mkdirs() }
                val destFile = File(imagesDir, "img_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                destFile.absolutePath
            } catch (_: Exception) {
                null
            }
        }

    suspend fun exportBackupJson(actor: UserEntity?): Result<String> = runCatching {
        PermissionGuard.requireAdmin(actor)
        withContext(Dispatchers.IO) {
            val root = JSONObject()
            root.put("exportedAt", System.currentTimeMillis())
            root.put("app", "Asis Omor Enterprise")

            val productsJson = JSONArray()
            productDao.getAllActiveSnapshot().forEach { p ->
                productsJson.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("barcode", p.barcode)
                        put("category", p.category)
                        put("brand", p.brand)
                        put("purchasePrice", p.purchasePrice)
                        put("weightedAvgCost", p.weightedAvgCost)
                        put("wholesalePrice", p.wholesalePrice)
                        put("retailPrice", p.retailPrice)
                        put("stockQuantity", p.stockQuantity)
                        put("minStock", p.minStock)
                        put("expiryDateMillis", p.expiryDateMillis ?: JSONObject.NULL)
                    }
                )
            }
            root.put("products", productsJson)

            val settings = adminDao.getShopSettings() ?: ShopSettingsEntity()
            root.put(
                "shopSettings",
                JSONObject().apply {
                    put("shopName", settings.shopName)
                    put("shopAddress", settings.shopAddress)
                    put("shopPhone", settings.shopPhone)
                    put("invoiceFooter", settings.invoiceFooter)
                }
            )
            root.toString(2)
        }
    }

    suspend fun restoreBackupJson(actor: UserEntity?, jsonString: String): Result<Int> = runCatching {
        PermissionGuard.requireAdmin(actor)
        val root = JSONObject(jsonString)
        val productsArr = root.optJSONArray("products") ?: JSONArray()
        val settingsObj = root.optJSONObject("shopSettings")

        db.withTransaction {
            val now = System.currentTimeMillis()
            var restoredCount = 0
            for (i in 0 until productsArr.length()) {
                val obj = productsArr.getJSONObject(i)
                val barcode = obj.optString("barcode").trim()
                val name = obj.optString("name").trim()
                if (name.isBlank() || barcode.isBlank()) continue
                val existing = productDao.getProductByBarcode(barcode)
                val expiry = if (obj.isNull("expiryDateMillis")) null else obj.optLong("expiryDateMillis")
                val product = ProductEntity(
                    id = existing?.id ?: 0,
                    name = name,
                    barcode = barcode,
                    category = obj.optString("category", "General"),
                    brand = obj.optString("brand", "Local"),
                    unit = obj.optString("unit", "pcs"),
                    purchasePrice = obj.optDouble("purchasePrice", 0.0),
                    weightedAvgCost = obj.optDouble("weightedAvgCost", obj.optDouble("purchasePrice", 0.0)),
                    wholesalePrice = obj.optDouble("wholesalePrice", 0.0),
                    retailPrice = obj.optDouble("retailPrice", 0.0),
                    stockQuantity = obj.optDouble("stockQuantity", 0.0),
                    minStock = obj.optDouble("minStock", 5.0),
                    expiryDateMillis = expiry,
                    isActive = true,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
                if (existing == null) {
                    productDao.insertProduct(product)
                } else {
                    productDao.updateProduct(product)
                }
                restoredCount++
            }
            if (settingsObj != null) {
                val old = adminDao.getShopSettings() ?: ShopSettingsEntity()
                adminDao.upsertShopSettings(
                    old.copy(
                        shopName = settingsObj.optString("shopName", old.shopName),
                        shopAddress = settingsObj.optString("shopAddress", old.shopAddress),
                        shopPhone = settingsObj.optString("shopPhone", old.shopPhone),
                        invoiceFooter = settingsObj.optString("invoiceFooter", old.invoiceFooter),
                        updatedAt = now
                    )
                )
            }
            adminDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = actor!!.id,
                    actorName = actor.fullName,
                    actorRole = actor.role,
                    actionType = "RESTORE_BACKUP",
                    entityType = "BACKUP",
                    entityId = "json",
                    summary = "Restored $restoredCount products from JSON backup"
                )
            )
            restoredCount
        }
    }

    private suspend fun adjustAccountBalanceInternal(
        method: PaymentMethod,
        delta: Double,
        now: Long
    ) {
        val current = khataDao.getAccountBalance(method.name)?.balance ?: 0.0
        khataDao.upsertAccountBalance(
            AccountBalanceEntity(
                method = method.name,
                balance = current + delta,
                updatedAt = now
            )
        )
    }
}
