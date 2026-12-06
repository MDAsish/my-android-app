package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AccountBalanceEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.CashTransactionEntity
import com.example.data.model.CustomerEntity
import com.example.data.model.CustomerLedgerEntity
import com.example.data.model.ExpenseEntity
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        ProductEntity::class,
        CustomerEntity::class,
        SupplierEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        PurchaseEntity::class,
        PurchaseItemEntity::class,
        ExpenseEntity::class,
        CustomerLedgerEntity::class,
        SupplierLedgerEntity::class,
        AccountBalanceEntity::class,
        CashTransactionEntity::class,
        AuditLogEntity::class,
        ShopSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun productDao(): ProductDao
    abstract fun salesDao(): SalesDao
    abstract fun purchaseExpenseDao(): PurchaseExpenseDao
    abstract fun khataDao(): KhataDao
    abstract fun adminDao(): AdminDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                "asis_omor_enterprise.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaults(getInstance(context))
                        }
                    }
                })
                .build()
        }

        suspend fun seedDefaults(database: AppDatabase) {
            val khataDao = database.khataDao()
            PaymentMethod.entries.forEach { method ->
                if (khataDao.getAccountBalance(method.name) == null) {
                    khataDao.upsertAccountBalance(AccountBalanceEntity(method = method.name, balance = 0.0))
                }
            }
            val adminDao = database.adminDao()
            if (adminDao.getShopSettings() == null) {
                adminDao.upsertShopSettings(ShopSettingsEntity())
            }
        }
    }
}
