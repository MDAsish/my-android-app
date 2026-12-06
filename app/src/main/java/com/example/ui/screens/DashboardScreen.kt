package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.PaymentMethod
import com.example.data.model.UserEntity
import com.example.data.security.PermissionGuard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.QuickActionTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BankBlue
import com.example.ui.theme.BkashMagenta
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.SoftAmberContainer
import com.example.ui.theme.SoftEmeraldContainer
import com.example.ui.theme.SoftRedContainer
import com.example.ui.theme.SubtleBorderGray
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.StoreSnapshotUi
import com.example.util.Formatters
import com.example.util.UiStrings
import java.io.File
import java.util.concurrent.TimeUnit

@Composable
fun DashboardScreen(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    language: AppLanguage,
    strings: UiStrings,
    onToggleLanguage: () -> Unit,
    onNavigateToBilling: () -> Unit,
    onNavigateToProducts: (filterMode: String) -> Unit,
    onNavigateToKhata: (tabIndex: Int) -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToAdminSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val todayStart = remember { Formatters.startOfTodayMillis() }
    val now = System.currentTimeMillis()
    val nearExpiryCutoff = now + TimeUnit.DAYS.toMillis(snapshot.shopSettings.nearExpiryAlertDays.toLong())

    val todaySales = snapshot.sales.filter { it.createdAt >= todayStart }
    val todaySalesTotal = todaySales.sumOf { it.netTotal }
    val todayProfitTotal = todaySales.sumOf { it.profit }
    val todayPurchasesTotal = snapshot.purchases.filter { it.createdAt >= todayStart }.sumOf { it.totalAmount }
    val todayExpensesTotal = snapshot.expenses.filter { it.createdAt >= todayStart }.sumOf { it.amount }
    val totalCustomerDues = snapshot.customers.sumOf { it.totalDue }
    val totalSupplierDues = snapshot.suppliers.sumOf { it.totalPayable }

    val balanceMap = snapshot.accountBalances.associate { it.method to it.balance }
    val cashBal = balanceMap[PaymentMethod.CASH.name] ?: 0.0
    val bkashBal = balanceMap[PaymentMethod.BKASH.name] ?: 0.0
    val nagadBal = balanceMap[PaymentMethod.NAGAD.name] ?: 0.0
    val bankBal = balanceMap[PaymentMethod.BANK.name] ?: 0.0

    val lowStockProducts = snapshot.products.filter { it.stockQuantity <= it.minStock }
    val expiryProducts = snapshot.products.filter { it.expiryDateMillis != null && it.expiryDateMillis <= nearExpiryCutoff }

    val showProfit = PermissionGuard.canViewProfitAndCost(currentUser)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(DeepCrimson, CrimsonRed)))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (!snapshot.shopSettings.logoPath.isNullOrBlank() && File(snapshot.shopSettings.logoPath).exists()) {
                                AsyncImage(
                                    model = File(snapshot.shopSettings.logoPath),
                                    contentDescription = snapshot.shopSettings.shopName,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.brand_logo),
                                    contentDescription = snapshot.shopSettings.shopName,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = snapshot.shopSettings.shopName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${currentUser.fullName} • ${if (currentUser.isAdmin) strings.ownerBadge else strings.staffBadge}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }

                        Row {
                            IconButton(
                                onClick = onToggleLanguage,
                                modifier = Modifier.testTag("dashboard_language_button")
                            ) {
                                Icon(Icons.Default.Language, contentDescription = "Language", tint = Color.White)
                            }
                            IconButton(
                                onClick = onLogout,
                                modifier = Modifier.testTag("dashboard_logout_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.signOut, tint = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniBalanceChip("Cash", Formatters.formatTaka(cashBal, 0))
                            MiniBalanceChip("bKash", Formatters.formatTaka(bkashBal, 0))
                            MiniBalanceChip("Nagad", Formatters.formatTaka(nagadBal, 0))
                            MiniBalanceChip("Bank", Formatters.formatTaka(bankBal, 0))
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = strings.quickActions)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = strings.newPosBill,
                        icon = Icons.Default.PointOfSale,
                        tint = CrimsonRed,
                        containerColor = SoftRedContainer,
                        onClick = onNavigateToBilling,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_pos_button")
                    )
                    QuickActionTile(
                        label = strings.addProduct,
                        icon = Icons.Default.AddBox,
                        tint = BrandEmerald,
                        containerColor = SoftEmeraldContainer,
                        onClick = { onNavigateToProducts("ADD") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_product_button")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (PermissionGuard.canManagePurchases(currentUser)) {
                        QuickActionTile(
                            label = strings.addPurchase,
                            icon = Icons.Default.ShoppingCartCheckout,
                            tint = BankBlue,
                            containerColor = Color(0xFFE3F2FD),
                            onClick = { onNavigateToKhata(3) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_purchase_button")
                        )
                    }
                    if (PermissionGuard.canManageExpenses(currentUser)) {
                        QuickActionTile(
                            label = strings.addExpense,
                            icon = Icons.Default.Receipt,
                            tint = WarningAmber,
                            containerColor = SoftAmberContainer,
                            onClick = { onNavigateToKhata(3) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_expense_button")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (PermissionGuard.canViewReportsAndExport(currentUser)) {
                        QuickActionTile(
                            label = strings.reportsExport,
                            icon = Icons.Default.Assessment,
                            tint = BkashMagenta,
                            containerColor = Color(0xFFFCE4EC),
                            onClick = onNavigateToReports,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_reports_button")
                        )
                    }
                    if (currentUser.isAdmin || PermissionGuard.canManageSettings(currentUser)) {
                        QuickActionTile(
                            label = strings.adminSettings,
                            icon = Icons.Default.AdminPanelSettings,
                            tint = DeepCrimson,
                            containerColor = SoftRedContainer,
                            onClick = onNavigateToAdminSettings,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_admin_button")
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = strings.todaySales,
                        value = Formatters.formatTaka(todaySalesTotal),
                        subtitle = "${todaySales.size} Bills",
                        icon = Icons.Default.PointOfSale,
                        accentColor = CrimsonRed,
                        containerColor = SoftRedContainer,
                        onClick = onNavigateToBilling,
                        modifier = Modifier.weight(1f)
                    )
                    if (showProfit) {
                        KpiStatCard(
                            title = strings.todayProfit,
                            value = Formatters.formatTaka(todayProfitTotal),
                            icon = Icons.Default.TrendingUp,
                            accentColor = BrandEmerald,
                            containerColor = SoftEmeraldContainer,
                            onClick = onNavigateToReports,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        KpiStatCard(
                            title = strings.totalProducts,
                            value = snapshot.products.size.toString(),
                            icon = Icons.Default.Inventory2,
                            accentColor = BrandEmerald,
                            containerColor = SoftEmeraldContainer,
                            onClick = { onNavigateToProducts("ALL") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = strings.todayPurchases,
                        value = Formatters.formatTaka(todayPurchasesTotal),
                        icon = Icons.Default.Storefront,
                        accentColor = BankBlue,
                        containerColor = Color(0xFFE3F2FD),
                        onClick = { onNavigateToKhata(3) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = strings.todayExpenses,
                        value = Formatters.formatTaka(todayExpensesTotal),
                        icon = Icons.Default.AttachMoney,
                        accentColor = WarningAmber,
                        containerColor = SoftAmberContainer,
                        onClick = { onNavigateToKhata(3) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = strings.customerDues,
                        value = Formatters.formatTaka(totalCustomerDues),
                        icon = Icons.Default.People,
                        accentColor = CrimsonRed,
                        containerColor = SoftRedContainer,
                        onClick = { onNavigateToKhata(1) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = strings.supplierDues,
                        value = Formatters.formatTaka(totalSupplierDues),
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = NagadOrange,
                        containerColor = SoftAmberContainer,
                        onClick = { onNavigateToKhata(2) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = strings.cashBalance,
                        value = Formatters.formatTaka(cashBal),
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = BrandEmerald,
                        containerColor = SoftEmeraldContainer,
                        onClick = { onNavigateToKhata(0) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = strings.totalProducts,
                        value = snapshot.products.size.toString(),
                        subtitle = "${lowStockProducts.size} Low",
                        icon = Icons.Default.Inventory2,
                        accentColor = BankBlue,
                        containerColor = Color(0xFFE3F2FD),
                        onClick = { onNavigateToProducts("ALL") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            SectionHeader(title = "${strings.lowStockAlert} (${lowStockProducts.size})")
            Spacer(modifier = Modifier.height(6.dp))
            if (lowStockProducts.isEmpty() && expiryProducts.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SoftEmeraldContainer),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = strings.noAlertsGood,
                        color = BrandEmerald,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    lowStockProducts.take(5).forEach { prod ->
                        Card(
                            onClick = { onNavigateToProducts("LOW_STOCK") },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, SubtleBorderGray),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = WarningAmber)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(prod.name, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${prod.category} • Min: ${Formatters.formatQty(prod.minStock)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                StatusPill(
                                    text = "${strings.stockLeft}: ${Formatters.formatQty(prod.stockQuantity)} ${prod.unit}",
                                    textColor = DeepCrimson,
                                    containerColor = SoftRedContainer
                                )
                            }
                        }
                    }

                    if (expiryProducts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        SectionHeader(title = "${strings.expiryAlert} (${expiryProducts.size})")
                        expiryProducts.take(5).forEach { prod ->
                            val isExpired = (prod.expiryDateMillis ?: Long.MAX_VALUE) <= now
                            Card(
                                onClick = { onNavigateToProducts("EXPIRY") },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, SubtleBorderGray),
                                shape = RoundedCornerShape(14.dp)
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
                                            Icons.Default.EventBusy,
                                            contentDescription = null,
                                            tint = if (isExpired) DeepCrimson else WarningAmber
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(prod.name, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                Formatters.formatDate(prod.expiryDateMillis ?: 0L),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    StatusPill(
                                        text = if (isExpired) strings.expired else strings.nearExpiry,
                                        textColor = if (isExpired) DeepCrimson else WarningAmber,
                                        containerColor = if (isExpired) SoftRedContainer else SoftAmberContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBalanceChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.85f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}
