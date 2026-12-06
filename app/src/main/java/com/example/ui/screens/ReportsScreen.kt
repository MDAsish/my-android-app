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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ReportPeriod
import com.example.data.model.ReportTab
import com.example.data.model.UserEntity
import com.example.data.security.PermissionGuard
import com.example.ui.components.InvoicePreviewDialog
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.SoftEmeraldContainer
import com.example.ui.theme.SubtleBorderGray
import com.example.ui.viewmodel.StoreSnapshotUi
import com.example.ui.viewmodel.StoreViewModel
import com.example.util.Formatters
import com.example.util.PdfAndCsvExporter
import com.example.util.UiStrings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    snapshot: StoreSnapshotUi,
    currentUser: UserEntity,
    language: AppLanguage,
    strings: UiStrings,
    viewModel: StoreViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPeriod by remember { mutableStateOf(ReportPeriod.TODAY) }
    var selectedTab by remember { mutableStateOf(ReportTab.PROFIT_LOSS) }
    var previewSale by remember { mutableStateOf<com.example.data.repository.SaleWithItems?>(null) }

    val startMillis = remember(selectedPeriod) {
        when (selectedPeriod) {
            ReportPeriod.TODAY -> Formatters.startOfTodayMillis()
            ReportPeriod.WEEKLY -> Formatters.startOfWeekMillis()
            ReportPeriod.MONTHLY -> Formatters.startOfMonthMillis()
            ReportPeriod.ALL -> 0L
        }
    }

    val filteredSales = remember(snapshot.sales, startMillis) {
        snapshot.sales.filter { it.createdAt >= startMillis }
    }
    val filteredPurchases = remember(snapshot.purchases, startMillis) {
        snapshot.purchases.filter { it.createdAt >= startMillis }
    }
    val filteredExpenses = remember(snapshot.expenses, startMillis) {
        snapshot.expenses.filter { it.createdAt >= startMillis }
    }

    val canSeeProfit = PermissionGuard.canViewProfitAndCost(currentUser)
    val canAccessReports = PermissionGuard.canViewReportsAndExport(currentUser)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.reportsTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!canAccessReports) {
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
            FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { p ->
                    val lbl = if (language == AppLanguage.BENGALI) p.bnLabel else p.enLabel
                    FilterChip(
                        selected = selectedPeriod == p,
                        onClick = { selectedPeriod = p },
                        label = { Text(lbl) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val periodLbl = if (language == AppLanguage.BENGALI) selectedPeriod.bnLabel else selectedPeriod.enLabel
                        val file = PdfAndCsvExporter.generateBusinessReportPdf(
                            context = context,
                            settings = snapshot.shopSettings,
                            periodLabel = periodLbl,
                            sales = filteredSales,
                            purchases = filteredPurchases,
                            expenses = filteredExpenses,
                            customers = snapshot.customers,
                            suppliers = snapshot.suppliers,
                            products = snapshot.products,
                            includeProfit = canSeeProfit
                        )
                        PdfAndCsvExporter.shareFile(context, file, "application/pdf", strings.exportPdf)
                    },
                    modifier = Modifier.weight(1f).testTag("export_report_pdf_button")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.exportPdf)
                }
                OutlinedButton(
                    onClick = {
                        val file = PdfAndCsvExporter.generateCsvReport(
                            context = context,
                            sales = filteredSales,
                            purchases = filteredPurchases,
                            expenses = filteredExpenses,
                            products = snapshot.products,
                            includeProfit = canSeeProfit
                        )
                        PdfAndCsvExporter.shareFile(context, file, "text/csv", strings.exportCsvExcel)
                    },
                    modifier = Modifier.weight(1f).testTag("export_report_csv_button")
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.exportCsvExcel)
                }
            }

            ScrollableTabRow(
                selectedTabIndex = ReportTab.entries.indexOf(selectedTab),
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                ReportTab.entries.forEach { tab ->
                    val lbl = if (language == AppLanguage.BENGALI) tab.bnLabel else tab.enLabel
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(lbl) }
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    ReportTab.PROFIT_LOSS -> {
                        val netSales = filteredSales.sumOf { it.netTotal }
                        val cogs = filteredSales.sumOf { it.totalCost }
                        val grossProfit = netSales - cogs
                        val expTotal = filteredExpenses.sumOf { it.amount }
                        val netProfit = grossProfit - expTotal

                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, SubtleBorderGray),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(strings.wacCostNote, style = MaterialTheme.typography.labelMedium, color = BrandEmerald)
                                    HorizontalDivider()
                                    ReportRow(strings.grossRevenue, Formatters.formatTaka(netSales))
                                    if (canSeeProfit) {
                                        ReportRow(strings.cogsLabel, Formatters.formatTaka(cogs))
                                        ReportRow(strings.grossProfit, Formatters.formatTaka(grossProfit))
                                    }
                                    ReportRow(strings.operatingExpenses, Formatters.formatTaka(expTotal))
                                    if (canSeeProfit) {
                                        HorizontalDivider()
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = SoftEmeraldContainer),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(strings.netProfit, fontWeight = FontWeight.Bold)
                                                Text(
                                                    Formatters.formatTaka(netProfit),
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (netProfit >= 0) BrandEmerald else DeepCrimson
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ReportTab.SALES -> {
                        items(filteredSales, key = { it.id }) { sale ->
                            Card(
                                onClick = {
                                    scope.launch {
                                        val items = viewModel.loadSaleItems(sale.id)
                                        previewSale = com.example.data.repository.SaleWithItems(sale, items)
                                    }
                                },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, SubtleBorderGray),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("${sale.invoiceNumber} • ${sale.customerName}", fontWeight = FontWeight.Bold)
                                        Text("${Formatters.formatDateTime(sale.createdAt)} • ${sale.paymentMethod}", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                        Text(Formatters.formatTaka(sale.netTotal), fontWeight = FontWeight.Bold)
                                        if (canSeeProfit) {
                                            Text("Profit: ${Formatters.formatTaka(sale.profit)}", style = MaterialTheme.typography.labelMedium, color = BrandEmerald)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ReportTab.PURCHASES -> {
                        items(filteredPurchases, key = { it.id }) { p ->
                            ReportSimpleCard(
                                title = "${p.invoiceNumber} • ${p.supplierName}",
                                subtitle = Formatters.formatDateTime(p.createdAt),
                                amount = Formatters.formatTaka(p.totalAmount)
                            )
                        }
                    }

                    ReportTab.EXPENSES -> {
                        items(filteredExpenses, key = { it.id }) { e ->
                            ReportSimpleCard(
                                title = e.category,
                                subtitle = "${e.description} • ${Formatters.formatDateTime(e.createdAt)}",
                                amount = Formatters.formatTaka(e.amount)
                            )
                        }
                    }

                    ReportTab.CUSTOMER_DUE -> {
                        items(snapshot.customers.filter { it.totalDue > 0.0 }, key = { it.id }) { c ->
                            ReportSimpleCard(c.name, c.phone, Formatters.formatTaka(c.totalDue))
                        }
                    }

                    ReportTab.SUPPLIER_DUE -> {
                        items(snapshot.suppliers.filter { it.totalPayable > 0.0 }, key = { it.id }) { s ->
                            ReportSimpleCard(s.name, "${s.company} • ${s.phone}", Formatters.formatTaka(s.totalPayable))
                        }
                    }

                    ReportTab.STOCK -> {
                        items(snapshot.products, key = { it.id }) { p ->
                            val value = p.stockQuantity * p.weightedAvgCost
                            ReportSimpleCard(
                                title = p.name,
                                subtitle = "${strings.stockLeft}: ${Formatters.formatQty(p.stockQuantity)} ${p.unit}",
                                amount = if (canSeeProfit) Formatters.formatTaka(value) else Formatters.formatTaka(p.stockQuantity * p.retailPrice)
                            )
                        }
                    }
                }
            }
        }
    }

    if (previewSale != null) {
        InvoicePreviewDialog(
            saleWithItems = previewSale!!,
            settings = snapshot.shopSettings,
            strings = strings,
            onDismiss = { previewSale = null }
        )
    }
}

@Composable
private fun ReportRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ReportSimpleCard(title: String, subtitle: String, amount: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SubtleBorderGray),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(amount, fontWeight = FontWeight.Bold)
        }
    }
}
