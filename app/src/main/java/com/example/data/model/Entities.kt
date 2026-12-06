package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val username: String,
    val pinHash: String,
    val pinSalt: String,
    val role: String = UserRole.STAFF.name,
    val isActive: Boolean = true,
    val canEditProducts: Boolean = true,
    val canDeleteProducts: Boolean = false,
    val canAdjustPriceInPos: Boolean = false,
    val canApplyDiscountInPos: Boolean = true,
    val canViewPurchaseCostAndProfit: Boolean = false,
    val canManagePurchases: Boolean = false,
    val canManageExpenses: Boolean = false,
    val canViewReportsAndExport: Boolean = false,
    val canManageKhataPayments: Boolean = true,
    val canManageSettings: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val userRole: UserRole
        get() = UserRole.entries.firstOrNull { it.name == role } ?: UserRole.STAFF

    val isAdmin: Boolean
        get() = userRole == UserRole.OWNER_ADMIN
}

@Entity(
    tableName = "products",
    indices = [Index(value = ["barcode"])]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcode: String,
    val category: String,
    val brand: String,
    val unit: String = "pcs",
    val imagePath: String? = null,
    val purchasePrice: Double,
    val weightedAvgCost: Double,
    val wholesalePrice: Double,
    val retailPrice: Double,
    val stockQuantity: Double,
    val minStock: Double = 5.0,
    val expiryDateMillis: Long? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val address: String = "",
    val totalDue: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val company: String = "",
    val phone: String,
    val address: String = "",
    val totalPayable: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val customerId: Long? = null,
    val customerName: String = "Walk-in",
    val subtotal: Double,
    val discountAmount: Double,
    val netTotal: Double,
    val totalCost: Double,
    val profit: Double,
    val paidAmount: Double,
    val dueAmount: Double,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val isWholesale: Boolean = false,
    val cashierUserId: Long,
    val cashierName: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("saleId"), Index("productId")]
)
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: Long,
    val productId: Long,
    val productName: String,
    val barcode: String,
    val quantity: Double,
    val unitPrice: Double,
    val costPriceAtSale: Double,
    val lineTotal: Double
)

@Entity(tableName = "purchases")
data class PurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val supplierId: Long,
    val supplierName: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val dueAmount: Double,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val notes: String = "",
    val createdByUserId: Long,
    val createdByName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "purchase_items",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("purchaseId"), Index("productId")]
)
data class PurchaseItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val purchaseId: Long,
    val productId: Long,
    val productName: String,
    val quantity: Double,
    val unitCost: Double,
    val lineTotal: Double
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val description: String,
    val amount: Double,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val createdByUserId: Long,
    val createdByName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "customer_ledger",
    indices = [Index("customerId")]
)
data class CustomerLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val customerName: String,
    val entryType: String,
    val amount: Double,
    val balanceAfter: Double,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val referenceNote: String = "",
    val createdByUserId: Long,
    val createdByName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "supplier_ledger",
    indices = [Index("supplierId")]
)
data class SupplierLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val supplierId: Long,
    val supplierName: String,
    val entryType: String,
    val amount: Double,
    val balanceAfter: Double,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val referenceNote: String = "",
    val createdByUserId: Long,
    val createdByName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "account_balances")
data class AccountBalanceEntity(
    @PrimaryKey val method: String,
    val balance: Double = 0.0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cash_transactions")
data class CashTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val txType: String,
    val paymentMethod: String,
    val amount: Double,
    val isInflow: Boolean,
    val note: String,
    val userId: Long,
    val userName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actorUserId: Long,
    val actorName: String,
    val actorRole: String,
    val actionType: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val details: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "shop_settings")
data class ShopSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val shopName: String = "ASIS OMOR ENTERPRISE",
    val shopAddress: String = "Main Road, Dhaka, Bangladesh",
    val shopPhone: String = "+880 1700-000000",
    val logoPath: String? = null,
    val invoiceFooter: String = "ধন্যবাদ! আবার আসবেন • Thank you for shopping!",
    val nearExpiryAlertDays: Int = 15,
    val defaultMinStock: Double = 5.0,
    val updatedAt: Long = System.currentTimeMillis()
)
