package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.CustomerEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.ProductEntity
import com.example.data.model.PurchaseEntity
import com.example.data.model.SaleEntity
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.SupplierEntity
import com.example.data.repository.SaleWithItems
import java.io.File
import java.io.FileOutputStream

object PdfAndCsvExporter {

    fun generateSaleInvoicePdf(
        context: Context,
        saleWithItems: SaleWithItems,
        settings: ShopSettingsEntity,
        isThermal80mm: Boolean
    ): File {
        val sale = saleWithItems.sale
        val pageWidth = if (isThermal80mm) 240 else 595
        val estimatedHeight = if (isThermal80mm) {
            (320 + saleWithItems.items.size * 34).coerceAtLeast(420)
        } else {
            842
        }

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, estimatedHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = if (isThermal80mm) 12f else 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = if (isThermal80mm) 8.5f else 11f
            typeface = Typeface.DEFAULT
        }
        val boldPaint = Paint().apply {
            color = Color.BLACK
            textSize = if (isThermal80mm) 9f else 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        val centerX = pageWidth / 2f
        val left = if (isThermal80mm) 12f else 36f
        val right = pageWidth - left
        var y = if (isThermal80mm) 24f else 48f

        canvas.drawText(settings.shopName, centerX, y, titlePaint)
        y += if (isThermal80mm) 14f else 18f
        bodyPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(settings.shopAddress, centerX, y, bodyPaint)
        y += if (isThermal80mm) 11f else 15f
        canvas.drawText("Tel: ${settings.shopPhone}", centerX, y, bodyPaint)
        y += if (isThermal80mm) 10f else 16f
        canvas.drawLine(left, y, right, y, linePaint)
        y += if (isThermal80mm) 14f else 20f

        bodyPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Invoice: ${sale.invoiceNumber}", left, y, boldPaint)
        y += if (isThermal80mm) 12f else 16f
        canvas.drawText("Date: ${Formatters.formatDateTime(sale.createdAt)}", left, y, bodyPaint)
        y += if (isThermal80mm) 12f else 16f
        canvas.drawText("Customer: ${sale.customerName}", left, y, bodyPaint)
        y += if (isThermal80mm) 12f else 16f
        canvas.drawText("Cashier: ${sale.cashierName} (${sale.paymentMethod})", left, y, bodyPaint)
        y += if (isThermal80mm) 10f else 14f
        canvas.drawLine(left, y, right, y, linePaint)
        y += if (isThermal80mm) 14f else 18f

        for (item in saleWithItems.items) {
            canvas.drawText(item.productName.take(if (isThermal80mm) 24 else 42), left, y, boldPaint)
            y += if (isThermal80mm) 11f else 14f
            val qtyLine = "${Formatters.formatQty(item.quantity)} x ${Formatters.formatTaka(item.unitPrice)}"
            canvas.drawText(qtyLine, left, y, bodyPaint)
            boldPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(Formatters.formatTaka(item.lineTotal), right, y, boldPaint)
            boldPaint.textAlign = Paint.Align.LEFT
            y += if (isThermal80mm) 14f else 18f
        }

        canvas.drawLine(left, y, right, y, linePaint)
        y += if (isThermal80mm) 14f else 18f

        fun drawSummaryRow(label: String, value: String, paint: Paint = bodyPaint) {
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(label, left, y, paint)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText(value, right, y, paint)
            paint.textAlign = Paint.Align.LEFT
            y += if (isThermal80mm) 13f else 18f
        }

        drawSummaryRow("Subtotal:", Formatters.formatTaka(sale.subtotal))
        if (sale.discountAmount > 0.0) {
            drawSummaryRow("Discount:", "-${Formatters.formatTaka(sale.discountAmount)}")
        }
        drawSummaryRow("Net Total:", Formatters.formatTaka(sale.netTotal), boldPaint)
        drawSummaryRow("Paid (${sale.paymentMethod}):", Formatters.formatTaka(sale.paidAmount))
        if (sale.dueAmount > 0.0) {
            drawSummaryRow("Due:", Formatters.formatTaka(sale.dueAmount), boldPaint)
        }

        y += 8f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 16f
        bodyPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(settings.invoiceFooter, centerX, y, bodyPaint)

        doc.finishPage(page)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "${sale.invoiceNumber}_${if (isThermal80mm) "thermal" else "a4"}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generateBusinessReportPdf(
        context: Context,
        settings: ShopSettingsEntity,
        periodLabel: String,
        sales: List<SaleEntity>,
        purchases: List<PurchaseEntity>,
        expenses: List<ExpenseEntity>,
        customers: List<CustomerEntity>,
        suppliers: List<SupplierEntity>,
        products: List<ProductEntity>,
        includeProfit: Boolean
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint().apply {
            color = Color.rgb(183, 28, 28)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
        }
        val boldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var y = 48f
        val left = 40f
        canvas.drawText("${settings.shopName} — Business Report ($periodLabel)", left, y, headerPaint)
        y += 20f
        canvas.drawText("Generated: ${Formatters.formatDateTime(System.currentTimeMillis())}", left, y, subPaint)
        y += 28f

        val totalSales = sales.sumOf { it.netTotal }
        val totalCogs = sales.sumOf { it.totalCost }
        val totalPurchases = purchases.sumOf { it.totalAmount }
        val totalExpenses = expenses.sumOf { it.amount }
        val grossProfit = totalSales - totalCogs
        val netProfit = grossProfit - totalExpenses
        val customerDue = customers.sumOf { it.totalDue }
        val supplierDue = suppliers.sumOf { it.totalPayable }
        val stockValue = products.sumOf { it.stockQuantity * it.weightedAvgCost }

        val lines = buildList {
            add("Sales Count: ${sales.size}")
            add("Total Net Sales: ${Formatters.formatTaka(totalSales)}")
            add("Total Purchases: ${Formatters.formatTaka(totalPurchases)} (${purchases.size} invoices)")
            add("Total Operating Expenses: ${Formatters.formatTaka(totalExpenses)}")
            if (includeProfit) {
                add("Cost of Goods Sold (WAC): ${Formatters.formatTaka(totalCogs)}")
                add("Gross Profit: ${Formatters.formatTaka(grossProfit)}")
                add("Net Profit / Loss: ${Formatters.formatTaka(netProfit)}")
            }
            add("Total Customer Receivable Due: ${Formatters.formatTaka(customerDue)}")
            add("Total Supplier Payable Due: ${Formatters.formatTaka(supplierDue)}")
            add("Current Inventory Value (WAC): ${Formatters.formatTaka(stockValue)}")
        }

        lines.forEach { line ->
            canvas.drawText(line, left, y, boldPaint)
            y += 22f
        }

        y += 12f
        canvas.drawText("Recent Sales Summary:", left, y, headerPaint.apply { textSize = 14f })
        y += 20f
        sales.take(15).forEach { s ->
            canvas.drawText(
                "${s.invoiceNumber} | ${s.customerName} | ${Formatters.formatTaka(s.netTotal)} | Paid: ${Formatters.formatTaka(s.paidAmount)}",
                left,
                y,
                subPaint
            )
            y += 16f
        }

        doc.finishPage(page)
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "Asis_Omor_Report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generateCsvReport(
        context: Context,
        sales: List<SaleEntity>,
        purchases: List<PurchaseEntity>,
        expenses: List<ExpenseEntity>,
        products: List<ProductEntity>,
        includeProfit: Boolean
    ): File {
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel opens Bengali text cleanly
        sb.append('\uFEFF')
        sb.appendLine("SECTION,ID_OR_CODE,NAME_OR_PARTY,DATE,TOTAL_TAKA,PAID_TAKA,DUE_OR_STOCK,EXTRA")
        sales.forEach { s ->
            val extra = if (includeProfit) "Profit=${s.profit}" else "Method=${s.paymentMethod}"
            sb.appendLine("SALE,${csvEsc(s.invoiceNumber)},${csvEsc(s.customerName)},${csvEsc(Formatters.formatDateTime(s.createdAt))},${s.netTotal},${s.paidAmount},${s.dueAmount},${csvEsc(extra)}")
        }
        purchases.forEach { p ->
            sb.appendLine("PURCHASE,${csvEsc(p.invoiceNumber)},${csvEsc(p.supplierName)},${csvEsc(Formatters.formatDateTime(p.createdAt))},${p.totalAmount},${p.paidAmount},${p.dueAmount},${csvEsc(p.paymentMethod)}")
        }
        expenses.forEach { e ->
            sb.appendLine("EXPENSE,${e.id},${csvEsc(e.category)},${csvEsc(Formatters.formatDateTime(e.createdAt))},${e.amount},${e.amount},0,${csvEsc(e.description)}")
        }
        products.forEach { pr ->
            val costInfo = if (includeProfit) "WAC=${pr.weightedAvgCost}" else "Brand=${pr.brand}"
            sb.appendLine("STOCK,${csvEsc(pr.barcode)},${csvEsc(pr.name)},${csvEsc(pr.category)},${pr.retailPrice},${pr.wholesalePrice},${pr.stockQuantity},${csvEsc(costInfo)}")
        }

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "Asis_Omor_Report_${System.currentTimeMillis()}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    private fun csvEsc(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
