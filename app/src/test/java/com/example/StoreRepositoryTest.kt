package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.exaএপmple.data.model.PaymentMethod
import com.example.data.model.UserRole
import com.example.data.repository.CartItemInput
import com.example.data.repository.PurchaseItemInput
import com.example.data.repository.StaffPermissionsInput
import com.example.data.repository.StoreRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StoreRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: StoreRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        runBlocking { AppDatabase.seedDefaults(db) }
        repo = StoreRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `owner setup is singular and staff cannot perform admin actions`() = runBlocking {
        val ownerResult = repo.registerInitialOwner("Asis Omor", "owner", "1234")
        assertTrue(ownerResult.isSuccess)
        val owner = ownerResult.getOrThrow()
        assertEquals(UserRole.OWNER_ADMIN, owner.userRole)

        // Second owner registration must fail
        val secondOwner = repo.registerInitialOwner("Fake Owner", "fake", "9999")
        assertTrue(secondOwner.isFailure)

        // Owner creates staff
        val staffCreate = repo.createStaffUser(
            actor = owner,
            fullName = "Rahim Staff",
            username = "rahim",
            pin = "5678",
            permissions = StaffPermissionsInput(canManagePurchases = false, canManageSettings = false)
        )
        assertTrue(staffCreate.isSuccess)

        val staff = repo.login("rahim", "5678").getOrThrow()
        assertEquals(UserRole.STAFF, staff.userRole)

        // Staff cannot create another staff or update settings
        val illegalStaffCreate = repo.createStaffUser(
            actor = staff,
            fullName = "Rogue",
            username = "rogue",
            pin = "1111",
            permissions = StaffPermissionsInput()
        )
        assertTrue(illegalStaffCreate.isFailure)

        val illegalSettings = repo.updateShopSettings(
            actor = staff,
            shopName = "Hacked",
            shopAddress = "X",
            shopPhone = "0",
            logoPath = null,
            invoiceFooter = "",
            nearExpiryAlertDays = 10,
            defaultMinStock = 5.0
        )
        assertTrue(illegalSettings.isFailure)
    }

    @Test
    fun `weighted average cost purchase and credit pos sale update stock ledger and cashbook atomically`() = runBlocking {
        val owner = repo.registerInitialOwner("Asis Omor", "owner", "1234").getOrThrow()

        // Add product: 10 units @ 60.0 purchase, 80.0 retail
        assertTrue(
            repo.saveProduct(
                actor = owner,
                existingId = null,
                name = "Miniket Rice 1kg",
                barcode = "8941234567890",
                category = "Rice",
                brand = "Fresh",
                unit = "kg",
                imagePath = null,
                purchasePrice = 60.0,
                wholesalePrice = 72.0,
                retailPrice = 80.0,
                stockQuantity = 10.0,
                minStock = 3.0,
                expiryDateMillis = null
            ).isSuccess
        )

        // Add supplier & purchase 10 more units @ 70.0 -> WAC = (10*60 + 10*70) / 20 = 65.0
        assertTrue(repo.saveSupplier(owner, "Karim Traders", "Karim", "01711000000", "Dhaka", 0.0).isSuccess)
        val supplier = repo.suppliers.first().first()
        val product = repo.products.first().first()

        assertTrue(
            repo.recordPurchase(
                actor = owner,
                supplierId = supplier.id,
                invoiceNumber = "PUR-01",
                items = listOf(PurchaseItemInput(product, 10.0, 70.0)),
                paidAmount = 500.0,
                paymentMethod = PaymentMethod.CASH,
                notes = "Stock restock"
            ).isSuccess
        )

        val updatedProduct = repo.products.first().first()
        assertEquals(20.0, updatedProduct.stockQuantity, 0.001)
        assertEquals(65.0, updatedProduct.weightedAvgCost, 0.001)

        // Add customer and sell 4 units @ 80.0 = 320.0, discount 20.0 -> net 300.0, paid 200.0 bKash, due 100.0
        assertTrue(repo.saveCustomer(owner, null, "Jamal", "01811000000", "Mirpur", 0.0).isSuccess)
        val customer = repo.customers.first().first()

        val saleRes = repo.completeSale(
            actor = owner,
            cartItems = listOf(CartItemInput(updatedProduct, 4.0, 80.0)),
            discountAmount = 20.0,
            paidAmount = 200.0,
            paymentMethod = PaymentMethod.BKASH,
            customerId = customer.id,
            isWholesale = false
        )
        assertTrue(saleRes.isSuccess)
        val sale = saleRes.getOrThrow().sale
        assertEquals(300.0, sale.netTotal, 0.001)
        assertEquals(260.0, sale.totalCost, 0.001) // 4 * 65.0 WAC
        assertEquals(40.0, sale.profit, 0.001) // 300 - 260
        assertEquals(100.0, sale.dueAmount, 0.001)

        val afterSaleProduct = repo.products.first().first()
        assertEquals(16.0, afterSaleProduct.stockQuantity, 0.001)

        val afterSaleCustomer = repo.customers.first().first()
        assertEquals(100.0, afterSaleCustomer.totalDue, 0.001)

        val balances = repo.accountBalances.first().associate { it.method to it.balance }
        assertEquals(-500.0, balances[PaymentMethod.CASH.name] ?: 0.0, 0.001)
        assertEquals(200.0, balances[PaymentMethod.BKASH.name] ?: 0.0, 0.001)

        val backupJson = repo.exportBackupJson(owner).getOrThrow()
        assertTrue(repo.deleteProduct(owner, afterSaleProduct.id).isSuccess)
        assertEquals(0, repo.products.first().size)

        val restoredCount = repo.restoreBackupJson(owner, backupJson).getOrThrow()
        assertEquals(1, restoredCount)
        assertEquals(1, repo.products.first().size)
    }
}
