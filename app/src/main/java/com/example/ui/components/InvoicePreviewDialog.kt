package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ShopSettingsEntity
import com.example.data.repository.SaleWithItems
import com.example.util.Formatters
import com.example.util.PdfAndCsvExporter
import com.example.util.UiStrings
import java.io.File

@Composable
fun InvoicePreviewDialog(
    saleWithItems: SaleWithItems,
    settings: ShopSettingsEntity,
    strings: UiStrings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sale = saleWithItems.sale

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.invoiceTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = strings.cancel)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFAFAFA), RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!settings.logoPath.isNullOrBlank() && File(settings.logoPath).exists()) {
                        AsyncImage(
                            model = File(settings.logoPath),
                            contentDescription = settings.shopName,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.brand_logo),
                            contentDescription = settings.shopName,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(settings.shopName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(settings.shopAddress, style = MaterialTheme.typography.bodyMedium)
                    Text(settings.shopPhone, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${strings.invoiceNo}: ${sale.invoiceNumber}", fontWeight = FontWeight.Bold)
                    Text(sale.paymentMethod, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Text(Formatters.formatDateTime(sale.createdAt), style = MaterialTheme.typography.labelMedium)
                Text("${strings.customerName}: ${sale.customerName}", style = MaterialTheme.typography.bodyMedium)
                Text("Cashier: ${sale.cashierName}", style = MaterialTheme.typography.bodyMedium)

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                saleWithItems.items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.productName, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${Formatters.formatQty(item.quantity)} x ${Formatters.formatTaka(item.unitPrice)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(Formatters.formatTaka(item.lineTotal), fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                SummaryLine(strings.subtotal, Formatters.formatTaka(sale.subtotal))
                if (sale.discountAmount > 0.0) {
                    SummaryLine(strings.discount, "-${Formatters.formatTaka(sale.discountAmount)}")
                }
                SummaryLine(strings.netTotal, Formatters.formatTaka(sale.netTotal), bold = true)
                SummaryLine(strings.paidAmount, Formatters.formatTaka(sale.paidAmount))
                if (sale.dueAmount > 0.0) {
                    SummaryLine(strings.dueAmount, Formatters.formatTaka(sale.dueAmount), bold = true)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = settings.invoiceFooter,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val pdf = PdfAndCsvExporter.generateSaleInvoicePdf(context, saleWithItems, settings, isThermal80mm = true)
                            PdfAndCsvExporter.shareFile(context, pdf, "application/pdf", strings.thermalReceipt)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_thermal_pdf_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.thermalReceipt, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            val pdf = PdfAndCsvExporter.generateSaleInvoicePdf(context, saleWithItems, settings, isThermal80mm = false)
                            PdfAndCsvExporter.shareFile(context, pdf, "application/pdf", strings.a4Invoice)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_a4_pdf_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.a4Invoice, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = value,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
