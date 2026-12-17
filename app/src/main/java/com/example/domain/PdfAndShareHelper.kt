package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.Bilty
import com.example.model.Business
import com.example.model.Customer
import com.example.model.Driver
import com.example.model.Invoice
import com.example.model.SalaryRecord
import com.example.model.Trip
import com.example.model.Truck
import java.io.File
import java.io.FileOutputStream

object PdfAndShareHelper {

  private fun createPdfFile(context: Context, fileName: String, drawBlock: (Canvas, Paint) -> Unit): File {
    val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
    val outFile = File(pdfDir, fileName)
    val doc = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 at 72 dpi
    val page = doc.startPage(pageInfo)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    drawBlock(page.canvas, paint)
    doc.finishPage(page)
    FileOutputStream(outFile).use { fos ->
      doc.writeTo(fos)
    }
    doc.close()
    return outFile
  }

  private fun drawHeader(canvas: Canvas, paint: Paint, business: Business, title: String, subtitle: String): Float {
    paint.color = Color.parseColor("#0B2A4A")
    canvas.drawRect(0f, 0f, 595f, 92f, paint)

    paint.color = Color.WHITE
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    paint.textSize = 20f
    canvas.drawText(business.name.ifBlank { "TruckKhata Fleet" }, 32f, 38f, paint)

    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    paint.textSize = 11f
    val gstLine = buildString {
      if (business.city.isNotBlank()) append("${business.city}, ${business.state}")
      if (business.gstin.isNotBlank()) {
        if (isNotEmpty()) append("  |  ")
        append("GSTIN: ${business.gstin}")
      }
    }
    if (gstLine.isNotBlank()) {
      canvas.drawText(gstLine, 32f, 58f, paint)
    }
    if (business.address.isNotBlank()) {
      canvas.drawText(business.address.take(80), 32f, 75f, paint)
    }

    paint.color = Color.parseColor("#F59E0B")
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    paint.textSize = 16f
    paint.textAlign = Paint.Align.RIGHT
    canvas.drawText(title, 563f, 40f, paint)
    paint.color = Color.WHITE
    paint.textSize = 11f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    canvas.drawText(subtitle, 563f, 60f, paint)
    paint.textAlign = Paint.Align.LEFT
    return 118f
  }

  private fun drawRow(canvas: Canvas, paint: Paint, y: Float, label: String, value: String, bold: Boolean = false): Float {
    paint.color = Color.parseColor("#6B7280")
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    paint.textSize = 11f
    canvas.drawText(label, 32f, y, paint)

    paint.color = Color.parseColor("#111827")
    paint.typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    paint.textSize = if (bold) 12.5f else 11.5f
    canvas.drawText(value, 220f, y, paint)
    return y + 22f
  }

  private fun drawDivider(canvas: Canvas, paint: Paint, y: Float): Float {
    paint.color = Color.parseColor("#E5E7EB")
    paint.strokeWidth = 1f
    canvas.drawLine(32f, y, 563f, y, paint)
    return y + 16f
  }

  fun generateBiltyPdf(
    context: Context,
    business: Business,
    bilty: Bilty,
    trip: Trip?,
    truck: Truck?,
    driver: Driver?
  ): File {
    return createPdfFile(context, "LR_${bilty.lrNo.replace("/", "_")}.pdf") { canvas, paint ->
      var y = drawHeader(canvas, paint, business, "CONSIGNMENT NOTE / BILTY", "LR No: ${bilty.lrNo}  |  Date: ${bilty.lrDate}")
      y = drawRow(canvas, paint, y, "Route", "${bilty.fromPlace}  ->  ${bilty.toPlace}", bold = true)
      y = drawRow(canvas, paint, y, "Truck & Driver", "${truck?.regNo ?: "-"}  |  ${driver?.name ?: "-"} (${driver?.mobile ?: ""})")
      y = drawDivider(canvas, paint, y)
      y = drawRow(canvas, paint, y, "Consignor", bilty.consignorName.ifBlank { "-" })
      y = drawRow(canvas, paint, y, "Consignee", bilty.consigneeName.ifBlank { "-" })
      y = drawRow(canvas, paint, y, "Material & Weight", "${bilty.material}  |  ${bilty.weightMt} MT  |  ${bilty.packages} pkgs")
      y = drawRow(canvas, paint, y, "E-Way Bill No", trip?.ewayBillNo?.ifBlank { "N/A" } ?: "N/A")
      y = drawDivider(canvas, paint, y)
      y = drawRow(canvas, paint, y, "Freight Amount", IndianFormatting.formatInr(bilty.freightAmountPaise), bold = true)
      y = drawRow(canvas, paint, y, "Freight Terms", bilty.freightTerms)
      y = drawRow(canvas, paint, y, "GST Payer", bilty.gstPayer)
      y = drawRow(canvas, paint, y, "Insurance", bilty.insuranceDetails)
      y = drawRow(canvas, paint, y, "Tracking Token", bilty.trackingToken.ifBlank { bilty.lrNo })
      if (bilty.remarks.isNotBlank()) {
        y = drawRow(canvas, paint, y, "Remarks", bilty.remarks)
      }
      y += 24f
      paint.color = Color.parseColor("#6B7280")
      paint.textSize = 10f
      canvas.drawText("Receiver Signature / Stamp: __________________________", 32f, y + 30f, paint)
      canvas.drawText("Authorized Signatory (${business.name})", 340f, y + 30f, paint)
    }
  }

  fun generateInvoicePdf(
    context: Context,
    business: Business,
    invoice: Invoice,
    customer: Customer?,
    trips: List<Trip>
  ): File {
    return createPdfFile(context, "INV_${invoice.invoiceNo.replace("/", "_")}.pdf") { canvas, paint ->
      var y = drawHeader(canvas, paint, business, "TAX INVOICE", "Inv: ${invoice.invoiceNo}  |  Date: ${invoice.invoiceDate}")
      y = drawRow(canvas, paint, y, "Bill To", customer?.company?.ifBlank { customer.name } ?: customer?.name ?: "Customer", bold = true)
      if (!customer?.gstin.isNullOrBlank()) {
        y = drawRow(canvas, paint, y, "Customer GSTIN", customer?.gstin ?: "")
      }
      y = drawRow(canvas, paint, y, "Due Date & Status", "${invoice.dueDate}  |  Status: ${invoice.status}")
      y = drawDivider(canvas, paint, y)

      paint.color = Color.parseColor("#0B2A4A")
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      paint.textSize = 11f
      canvas.drawText("Trip No & Route", 32f, y, paint)
      canvas.drawText("Date", 320f, y, paint)
      canvas.drawText("Amount", 460f, y, paint)
      y += 16f
      y = drawDivider(canvas, paint, y)

      for (trip in trips.take(12)) {
        val total = FleetCalculations.calculateTotalTripFreightPaise(trip)
        paint.color = Color.parseColor("#111827")
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 10.5f
        canvas.drawText("${trip.tripNo} (${trip.fromPlace} -> ${trip.toPlace})", 32f, y, paint)
        canvas.drawText(trip.startDate, 320f, y, paint)
        canvas.drawText(IndianFormatting.formatInr(total), 460f, y, paint)
        y += 20f
      }
      y = drawDivider(canvas, paint, y)
      y = drawRow(canvas, paint, y, "Subtotal", IndianFormatting.formatInr(invoice.subtotalPaise))
      val gstLabel = if (invoice.rcm) "GST (RCM - Payable by Consignee)" else "GST (${invoice.gstPercent}%)"
      y = drawRow(canvas, paint, y, gstLabel, IndianFormatting.formatInr(invoice.gstAmountPaise))
      y = drawRow(canvas, paint, y, "Grand Total", IndianFormatting.formatInr(invoice.totalPaise), bold = true)
      y = drawRow(canvas, paint, y, "Terms", invoice.terms)
    }
  }

  fun generateTripProfitPdf(
    context: Context,
    business: Business,
    trip: Trip,
    truck: Truck?,
    driver: Driver?,
    customer: Customer?,
    summary: TripFinancialSummary
  ): File {
    return createPdfFile(context, "TRIP_${trip.tripNo}.pdf") { canvas, paint ->
      var y = drawHeader(canvas, paint, business, "TRIP PROFIT SUMMARY", "${trip.tripNo}  |  ${trip.startDate}")
      y = drawRow(canvas, paint, y, "Route & Material", "${trip.fromPlace} -> ${trip.toPlace} (${trip.material}, ${trip.weightMt} MT)", bold = true)
      y = drawRow(canvas, paint, y, "Customer", customer?.name ?: "-")
      y = drawRow(canvas, paint, y, "Truck / Driver", "${truck?.regNo ?: "-"} / ${driver?.name ?: "-"}  (${summary.kmRun} km)")
      y = drawDivider(canvas, paint, y)
      y = drawRow(canvas, paint, y, "Base Freight", IndianFormatting.formatInr(summary.baseFreightPaise))
      y = drawRow(canvas, paint, y, "Extra Charges (Loading/Unloading/Detention)", IndianFormatting.formatInr(summary.extraChargesPaise))
      y = drawRow(canvas, paint, y, "Shortage / Damage Deductions", IndianFormatting.formatInr(trip.shortagePaise + trip.damagePaise))
      y = drawRow(canvas, paint, y, "Final Freight Receivable", IndianFormatting.formatInr(summary.totalFreightPaise), bold = true)
      y = drawDivider(canvas, paint, y)
      y = drawRow(canvas, paint, y, "Approved Diesel", IndianFormatting.formatInr(summary.approvedFuelPaise))
      y = drawRow(canvas, paint, y, "Approved Expenses & Commission", IndianFormatting.formatInr(summary.approvedOtherExpensePaise + summary.commissionPaise))
      y = drawRow(canvas, paint, y, "Total Trip Expenses", IndianFormatting.formatInr(summary.totalTripExpensesPaise), bold = true)
      y = drawDivider(canvas, paint, y)
      y = drawRow(canvas, paint, y, "Cash Profit", IndianFormatting.formatInr(summary.cashProfitPaise), bold = true)
      y = drawRow(canvas, paint, y, "Allocated Fixed Cost (EMI/Ins/Tax/Salary)", IndianFormatting.formatInr(summary.allocatedFixedCostPaise))
      y = drawRow(canvas, paint, y, "Net Profit (True Profit)", IndianFormatting.formatInr(summary.netProfitPaise), bold = true)
      y = drawRow(canvas, paint, y, "Customer Received / Balance Due", "${IndianFormatting.formatInr(summary.receivedAllocatedPaise)}  /  ${IndianFormatting.formatInr(summary.balanceDuePaise)}")
    }
  }

  fun generateSalarySlipPdf(
    context: Context,
    business: Business,
    driverName: String,
    salary: SalaryRecord
  ): File {
    return createPdfFile(context, "SALARY_${driverName.replace(" ", "_")}_${salary.monthKey}.pdf") { canvas, paint ->
      var y = drawHeader(canvas, paint, business, "SALARY SLIP", "Month: ${salary.monthKey}")
      y = drawRow(canvas, paint, y, "Employee Name", driverName, bold = true)
      y = drawRow(canvas, paint, y, "Role", salary.personType)
      y = drawDivider(canvas, paint, y)
      y = drawRow(canvas, paint, y, "Gross Pay", IndianFormatting.formatInr(salary.grossPaise))
      y = drawRow(canvas, paint, y, "Trip Batta Earned", IndianFormatting.formatInr(salary.battaPaise))
      y = drawRow(canvas, paint, y, "Bonus", IndianFormatting.formatInr(salary.bonusPaise))
      y = drawRow(canvas, paint, y, "Deductions (Fines / Damage)", "-${IndianFormatting.formatInr(salary.deductionsPaise)}")
      y = drawRow(canvas, paint, y, "Advance Recovery", "-${IndianFormatting.formatInr(salary.advanceRecoveryPaise)}")
      y = drawDivider(canvas, paint, y)
      y = drawRow(canvas, paint, y, "Net Payable", IndianFormatting.formatInr(salary.netPayablePaise), bold = true)
      y = drawRow(canvas, paint, y, "Paid Amount & Status", "${IndianFormatting.formatInr(salary.paidAmountPaise)}  (${salary.status})")
      y += 30f
      paint.color = Color.parseColor("#6B7280")
      paint.textSize = 10f
      canvas.drawText("Driver Signature: _____________________", 32f, y, paint)
      canvas.drawText("Authorized Signatory: _____________________", 320f, y, paint)
    }
  }

  fun generateCustomerStatementPdf(
    context: Context,
    business: Business,
    customer: Customer,
    trips: List<Trip>,
    outstandingPaise: Long
  ): File {
    return createPdfFile(context, "STATEMENT_${customer.name.replace(" ", "_")}.pdf") { canvas, paint ->
      var y = drawHeader(canvas, paint, business, "CUSTOMER STATEMENT", "As on ${IndianFormatting.todayDateString()}")
      y = drawRow(canvas, paint, y, "Customer", "${customer.name} (${customer.city})", bold = true)
      y = drawRow(canvas, paint, y, "Closing Balance Due", IndianFormatting.formatInr(outstandingPaise), bold = true)
      y = drawDivider(canvas, paint, y)
      for (t in trips.take(15)) {
        val total = FleetCalculations.calculateTotalTripFreightPaise(t)
        y = drawRow(canvas, paint, y, "${t.startDate}  ${t.tripNo}", "${t.fromPlace}->${t.toPlace}: ${IndianFormatting.formatInr(total)}")
      }
    }
  }

  fun sharePdfFile(context: Context, file: File, title: String) {
    val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, title)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
  }

  fun exportCsvAndShare(context: Context, fileName: String, csvContent: String, title: String) {
    val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
    val outFile = File(dir, fileName)
    outFile.writeText(csvContent)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/csv"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, title)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
  }

  fun openWhatsAppMessage(context: Context, phone: String?, message: String) {
    val cleanPhone = phone?.filter { it.isDigit() }?.let {
      if (it.length == 10) "91$it" else it
    }.orEmpty()
    val url = if (cleanPhone.isNotBlank()) {
      "https://wa.me/$cleanPhone?text=${Uri.encode(message)}"
    } else {
      "https://wa.me/?text=${Uri.encode(message)}"
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
      sharePlainText(context, message, "Share via WhatsApp / SMS")
    }
  }

  fun sharePlainText(context: Context, text: String, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
  }

  fun dialPhone(context: Context, phone: String) {
    val clean = phone.filter { it.isDigit() || it == '+' }
    if (clean.isBlank()) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }
}
