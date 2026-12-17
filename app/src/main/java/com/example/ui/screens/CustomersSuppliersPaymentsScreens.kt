package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.FleetCalculations
import com.example.domain.IndianFormatting
import com.example.domain.Localization
import com.example.domain.PdfAndShareHelper
import com.example.model.AppLanguage
import com.example.model.Business
import com.example.model.Customer
import com.example.model.Payment
import com.example.model.PaymentAllocation
import com.example.model.Supplier
import com.example.ui.components.BadgeTone
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FleetTopAppBar
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.components.RupeeTextField
import com.example.ui.components.SearchHeaderBar
import com.example.ui.components.StatusBadge
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.LocalSemanticColors
import com.example.viewmodel.FleetDataBundle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhataHubScreen(
  bundle: FleetDataBundle,
  language: AppLanguage,
  onSaveSupplier: (Supplier) -> Unit,
  onNavigate: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val strings = Localization.strings(language)
  val semantic = LocalSemanticColors.current
  var subTab by remember { mutableIntStateOf(0) } // 0=Customers, 1=Suppliers, 2=Payments, 3=Accounts, 4=Payroll
  var showAddSupplier by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = "${strings.tabKhata} (Money)",
      actions = {
        when (subTab) {
          0 -> TextButton(onClick = { onNavigate(AppRoutes.customerForm()) }) { Text("+ Party", fontWeight = FontWeight.Bold) }
          1 -> TextButton(onClick = { showAddSupplier = true }) { Text("+ Supplier", fontWeight = FontWeight.Bold) }
          2 -> TextButton(onClick = { onNavigate(AppRoutes.receivePayment()) }) { Text("+ Receive", fontWeight = FontWeight.Bold) }
          3 -> TextButton(onClick = { onNavigate(AppRoutes.ACCOUNTING_HOME) }) { Text("Cashbook", fontWeight = FontWeight.Bold) }
          else -> TextButton(onClick = { onNavigate(AppRoutes.PAYROLL_HOME) }) { Text("Payroll", fontWeight = FontWeight.Bold) }
        }
      }
    )

    PrimaryScrollableTabRow(selectedTabIndex = subTab, edgePadding = 12.dp) {
      listOf("Customers", "Suppliers", "Payments", "Cash/Bank", "Payroll").forEachIndexed { idx, lbl ->
        Tab(selected = subTab == idx, onClick = { subTab = idx }, text = { Text(lbl) })
      }
    }

    when (subTab) {
      0 -> {
        var query by remember { mutableStateOf("") }
        val todayStr = IndianFormatting.todayDateString()
        val itemsList = bundle.customers.filter {
          query.isBlank() || it.name.contains(query, true) || it.city.contains(query, true) || it.mobile.contains(query, true)
        }
        Column(Modifier.fillMaxSize()) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            SearchHeaderBar(query, { query = it }, "Search party, mobile, city...", modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { onNavigate(AppRoutes.AGEING_REPORT) }) { Text("Ageing") }
          }
          if (itemsList.isEmpty()) {
            EmptyStateCard(strings.emptyCustomers, strings.addCustomer, { onNavigate(AppRoutes.customerForm()) }, modifier = Modifier.padding(16.dp))
          } else {
            LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              items(itemsList, key = { it.id }) { cust ->
                val ageing = FleetCalculations.calculateCustomerAgeing(cust, bundle.trips, bundle.payments, todayStr)
                Card(
                  shape = RoundedCornerShape(16.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  modifier = Modifier.fillMaxWidth().clickable { onNavigate(AppRoutes.customerDetail(cust.id)) }
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(cust.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      Text("${cust.city} • ${cust.mobile}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      if (ageing.overduePaise > 0) {
                        Spacer(Modifier.height(4.dp))
                        StatusBadge("Overdue ${IndianFormatting.formatInr(ageing.overduePaise)}", BadgeTone.DANGER)
                      }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                      Text(
                        IndianFormatting.formatInr(ageing.totalOutstandingPaise),
                        fontWeight = FontWeight.Bold,
                        color = if (ageing.totalOutstandingPaise > 0) semantic.danger else semantic.success
                      )
                      IconButton(onClick = {
                        val msg = Localization.paymentReminderMessage(
                          language,
                          bundle.activeBusiness?.name ?: "TruckKhata",
                          cust.name,
                          IndianFormatting.formatInr(ageing.totalOutstandingPaise)
                        )
                        PdfAndShareHelper.openWhatsAppMessage(context, cust.mobile, msg)
                      }) {
                        Icon(Icons.Filled.Chat, contentDescription = "WhatsApp Reminder", tint = semantic.success)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      1 -> {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (bundle.suppliers.isEmpty()) {
            item {
              EmptyStateCard("No fuel pumps or garages added yet.", "Add Supplier", { showAddSupplier = true })
            }
          }
          items(bundle.suppliers, key = { it.id }) { sup ->
            val payable = FleetCalculations.calculateSupplierPayablePaise(sup, bundle.fuelEntries, bundle.expenses, bundle.payments)
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              modifier = Modifier.fillMaxWidth().clickable { onNavigate(AppRoutes.supplierDetail(sup.id)) }
            ) {
              Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                Column {
                  Text(sup.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text("${sup.category.replace("_", " ")} • ${sup.city}", style = MaterialTheme.typography.bodySmall)
                }
                Text(IndianFormatting.formatInr(payable), fontWeight = FontWeight.Bold, color = if (payable > 0) semantic.warning else semantic.success)
              }
            }
          }
        }
      }

      2 -> {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              Button(
                onClick = { onNavigate(AppRoutes.receivePayment()) },
                colors = ButtonDefaults.buttonColors(containerColor = semantic.success, contentColor = semantic.onSuccess),
                modifier = Modifier.weight(1f).height(48.dp)
              ) { Text("Paisa Aaya (+)", fontWeight = FontWeight.Bold) }
              OutlinedButton(onClick = { onNavigate(AppRoutes.makePayment()) }, modifier = Modifier.weight(1f).height(48.dp)) {
                Text("Paisa Gaya (-)")
              }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { onNavigate(AppRoutes.CHEQUE_TRACKER) }, modifier = Modifier.fillMaxWidth()) {
              Text("Cheque Tracker (S-107)")
            }
          }
          items(bundle.payments, key = { it.id }) { pay ->
            val party = if (pay.partyType == "CUSTOMER") {
              bundle.customers.firstOrNull { it.id == pay.partyId }?.name ?: "Customer"
            } else {
              bundle.suppliers.firstOrNull { it.id == pay.partyId }?.name ?: "Party"
            }
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
              Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                Column {
                  Text(party, fontWeight = FontWeight.Bold)
                  Text("${pay.payDate} • ${pay.mode} ${pay.reference}".trim(), style = MaterialTheme.typography.bodySmall)
                }
                Text(
                  IndianFormatting.formatInr(pay.amountPaise, showPlusSign = pay.direction == "IN"),
                  fontWeight = FontWeight.Bold,
                  color = if (pay.direction == "IN") semantic.success else semantic.danger
                )
              }
            }
          }
        }
      }

      3 -> {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          items(bundle.accounts, key = { it.id }) { acc ->
            val bal = FleetCalculations.calculateAccountBalancePaise(acc, bundle.accountEntries)
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth().clickable { onNavigate(AppRoutes.ACCOUNTING_HOME) }) {
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(16.dp)) {
                Column {
                  Text(acc.name, fontWeight = FontWeight.Bold)
                  Text(acc.accountType, style = MaterialTheme.typography.bodySmall)
                }
                Text(IndianFormatting.formatInr(bal), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
              }
            }
          }
          item {
            Button(onClick = { onNavigate(AppRoutes.ACCOUNTING_HOME) }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
              Text("Open Cashbook, Day Book & Transfers")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { onNavigate(AppRoutes.PROFIT_LOSS) }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
              Text("Profit & Loss and Balance Sheet")
            }
          }
        }
      }

      else -> {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
          Button(onClick = { onNavigate(AppRoutes.PAYROLL_HOME) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Open Driver Salary & Payroll (S-109)")
          }
          OutlinedButton(onClick = { onNavigate(AppRoutes.giveAdvance()) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Give Driver Advance (S-112)")
          }
        }
      }
    }
  }

  if (showAddSupplier) {
    var sName by remember { mutableStateOf("") }
    var sCat by remember { mutableStateOf("FUEL_PUMP") }
    var sMobile by remember { mutableStateOf("") }
    var sCity by remember { mutableStateOf("") }
    var sOpen by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showAddSupplier = false },
      title = { Text("Add Supplier (S-98)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("Name *") }, singleLine = true)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("FUEL_PUMP", "GARAGE", "TYRE_SHOP", "SPARE_PARTS", "AGENT", "OTHER").forEach { c ->
              item { FilterChip(selected = sCat == c, onClick = { sCat = c }, label = { Text(c.replace("_", " ")) }) }
            }
          }
          OutlinedTextField(value = sMobile, onValueChange = { sMobile = it.filter(Char::isDigit).take(10) }, label = { Text("Mobile") }, singleLine = true)
          OutlinedTextField(value = sCity, onValueChange = { sCity = it }, label = { Text("City") }, singleLine = true)
          RupeeTextField("Opening Payable", sOpen, { sOpen = it })
        }
      },
      dismissButton = { TextButton(onClick = { showAddSupplier = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          if (sName.trim().length >= 2) {
            onSaveSupplier(
              Supplier(name = sName.trim(), category = sCat, mobile = sMobile, city = sCity.trim(), openingBalancePaise = IndianFormatting.rupeesToPaise(sOpen))
            )
            showAddSupplier = false
          }
        }) { Text("Save") }
      }
    )
  }
}

@Composable
fun CustomerFormScreen(
  bundle: FleetDataBundle,
  editCustomerId: String,
  isSaving: Boolean,
  onSaveCustomer: (Customer, (String) -> Unit) -> Unit,
  onBack: () -> Unit
) {
  val existing = remember(editCustomerId) { bundle.customers.firstOrNull { it.id == editCustomerId } }
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var company by remember { mutableStateOf(existing?.company ?: "") }
  var customerType by remember { mutableStateOf(existing?.customerType ?: "Trader") }
  var mobile by remember { mutableStateOf(existing?.mobile ?: "") }
  var city by remember { mutableStateOf(existing?.city ?: "") }
  var gstin by remember { mutableStateOf(existing?.gstin ?: "") }
  var creditDays by remember { mutableStateOf((existing?.creditDays ?: 30L).toString()) }
  var openingBal by remember { mutableStateOf(existing?.openingBalancePaise?.takeIf { it > 0 }?.let { IndianFormatting.paiseToPlainRupeesString(it) } ?: "") }
  var err by remember { mutableStateOf<String?>(null) }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar(if (existing == null) "Add Customer (S-80)" else "Edit Customer", onBack = onBack)
    if (err != null) ErrorBanner(err!!, onDismiss = { err = null }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
      RequiredFieldLabel("Customer / Party Name")
      OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().testTag("customer_name_input"))
      OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company Name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Factory", "Trader", "Transporter", "Agent", "Individual").forEach { tp ->
          item { FilterChip(selected = customerType == tp, onClick = { customerType = tp }, label = { Text(tp) }) }
        }
      }
      RequiredFieldLabel("Mobile Number")
      OutlinedTextField(value = mobile, onValueChange = { mobile = it.filter(Char::isDigit).take(10) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().testTag("customer_mobile_input"))
      OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = gstin, onValueChange = { gstin = it.take(15).uppercase() }, label = { Text("GSTIN (Optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = creditDays, onValueChange = { creditDays = it.filter(Char::isDigit) }, label = { Text("Credit Period (Days)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
      RupeeTextField("Opening Balance (They owe you)", openingBal, { openingBal = it })
    }
    Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
      Button(
        enabled = !isSaving,
        onClick = {
          err = when {
            name.trim().length < 2 -> "Enter customer name (min 2 chars)."
            !IndianFormatting.isValidMobile(mobile) -> "Enter valid 10-digit mobile number."
            !IndianFormatting.isValidGstin(gstin) -> "Invalid 15-character GSTIN."
            else -> null
          }
          if (err == null) {
            onSaveCustomer(
              (existing ?: Customer()).copy(
                name = name.trim(),
                company = company.trim(),
                customerType = customerType,
                mobile = mobile,
                city = city.trim(),
                gstin = gstin.trim(),
                creditDays = creditDays.toLongOrNull() ?: 30L,
                openingBalancePaise = IndianFormatting.rupeesToPaise(openingBal)
              )
            ) { onBack() }
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
        modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp).testTag("save_customer_button")
      ) {
        if (isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        else Text("Save Customer", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
fun CustomerDetailScreen(
  bundle: FleetDataBundle,
  customerId: String,
  language: AppLanguage,
  onNavigate: (String) -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val semantic = LocalSemanticColors.current
  val customer = bundle.customers.firstOrNull { it.id == customerId } ?: return
  val biz = bundle.activeBusiness ?: Business()
  val trips = bundle.trips.filter { it.customerId == customer.id && it.status != "CANCELLED" }
  val ageing = FleetCalculations.calculateCustomerAgeing(customer, bundle.trips, bundle.payments)
  val totalBusiness = trips.sumOf { FleetCalculations.calculateTotalTripFreightPaise(it) }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = customer.name,
      onBack = onBack,
      actions = {
        IconButton(onClick = { onNavigate(AppRoutes.customerForm(customer.id)) }) {
          Icon(Icons.Filled.Edit, contentDescription = "Edit Customer")
        }
        IconButton(onClick = {
          val pdf = PdfAndShareHelper.generateCustomerStatementPdf(context, biz, customer, trips, ageing.totalOutstandingPaise)
          PdfAndShareHelper.sharePdfFile(context, pdf, "${customer.name} Statement")
        }) {
          Icon(Icons.Filled.PictureAsPdf, contentDescription = "Statement PDF")
        }
      }
    )
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      item {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Outstanding Balance", style = MaterialTheme.typography.labelLarge)
            Text(IndianFormatting.formatInr(ageing.totalOutstandingPaise), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = if (ageing.totalOutstandingPaise > 0) semantic.danger else semantic.success)
            Text("Total Business: ${IndianFormatting.formatInr(totalBusiness)} • Trips: ${trips.size} • Credit: ${customer.creditDays}d")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
              Button(
                onClick = { onNavigate(AppRoutes.receivePayment(customer.id)) },
                colors = ButtonDefaults.buttonColors(containerColor = semantic.success, contentColor = semantic.onSuccess),
                modifier = Modifier.weight(1f)
              ) { Text("Receive Payment") }
              OutlinedButton(
                onClick = {
                  val msg = Localization.paymentReminderMessage(language, biz.name, customer.name, IndianFormatting.formatInr(ageing.totalOutstandingPaise))
                  PdfAndShareHelper.openWhatsAppMessage(context, customer.mobile, msg)
                },
                modifier = Modifier.weight(1f)
              ) { Text("Send Reminder") }
            }
          }
        }
      }
      item { Text("Customer Ledger / Trips (${trips.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
      items(trips, key = { it.id }) { t ->
        val total = FleetCalculations.calculateTotalTripFreightPaise(t)
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth().clickable { onNavigate(AppRoutes.tripDetail(t.id)) }) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
            Column {
              Text("${t.tripNo} • ${t.fromPlace} -> ${t.toPlace}", fontWeight = FontWeight.Bold)
              Text(t.startDate, style = MaterialTheme.typography.bodySmall)
            }
            Text(IndianFormatting.formatInr(total), fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun SupplierDetailScreen(
  bundle: FleetDataBundle,
  supplierId: String,
  onNavigate: (String) -> Unit,
  onBack: () -> Unit
) {
  val supplier = bundle.suppliers.firstOrNull { it.id == supplierId } ?: return
  val payable = FleetCalculations.calculateSupplierPayablePaise(supplier, bundle.fuelEntries, bundle.expenses, bundle.payments)
  val creditFuels = bundle.fuelEntries.filter { it.supplierId == supplier.id && it.paymentMode.contains("Credit", true) }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar(supplier.name, onBack = onBack)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      item {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${supplier.category.replace("_", " ")} • ${supplier.city}")
            Text("Payable Balance: ${IndianFormatting.formatInr(payable)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = LocalSemanticColors.current.warning)
            Button(onClick = { onNavigate(AppRoutes.makePayment(supplier.id)) }, modifier = Modifier.fillMaxWidth()) {
              Text("Pay Supplier / Settle Pump Credit (S-101 / S-105)")
            }
          }
        }
      }
      items(creditFuels, key = { it.id }) { f ->
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
            Text("${f.fuelDate} • ${f.litres}L diesel", fontWeight = FontWeight.SemiBold)
            Text(IndianFormatting.formatInr(f.amountPaise), fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun ReceivePaymentScreen(
  bundle: FleetDataBundle,
  initialCustomerId: String,
  isSaving: Boolean,
  onRecordPayment: (Payment, String, () -> Unit) -> Unit,
  onBack: () -> Unit
) {
  var customerId by remember { mutableStateOf(initialCustomerId.ifBlank { bundle.customers.firstOrNull()?.id.orEmpty() }) }
  var amountText by remember { mutableStateOf("") }
  var payDate by remember { mutableStateOf(IndianFormatting.todayDateString()) }
  var mode by remember { mutableStateOf("UPI") }
  var reference by remember { mutableStateOf("") }
  var tdsText by remember { mutableStateOf("") }
  var deductionText by remember { mutableStateOf("") }
  var accountId by remember { mutableStateOf(bundle.bankAccount?.id ?: bundle.cashAccount?.id.orEmpty()) }
  val selectedAllocations = remember { mutableStateMapOf<String, Long>() }
  var err by remember { mutableStateOf<String?>(null) }

  val customer = bundle.customers.firstOrNull { it.id == customerId }
  val unpaidTrips = remember(customerId, bundle.trips, bundle.payments) {
    bundle.trips.filter { it.customerId == customerId && it.status != "CANCELLED" }.mapNotNull { t ->
      val sum = FleetCalculations.summarizeTrip(t, null, null, bundle.fuelEntries, bundle.expenses, bundle.payments)
      if (sum.balanceDuePaise > 0L) t to sum.balanceDuePaise else null
    }
  }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Receive Payment (S-104)", onBack = onBack)
    if (err != null) ErrorBanner(err!!, onDismiss = { err = null }, modifier = Modifier.padding(16.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
      RequiredFieldLabel("Select Customer")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(bundle.customers) { c -> FilterChip(selected = customerId == c.id, onClick = { customerId = c.id; selectedAllocations.clear() }, label = { Text(c.name) }) }
      }
      RupeeTextField("Amount Received *", amountText, { amountText = it }, required = true)
      DatePickerField("Payment Date", payDate, { payDate = it }, required = true)
      RequiredFieldLabel("Payment Mode")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("UPI", "Cash", "Bank transfer", "Cheque", "NEFT/RTGS").forEach { m ->
          item { FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) }) }
        }
      }
      OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("UTR / Cheque No (Optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RupeeTextField("TDS Deducted", tdsText, { tdsText = it }, modifier = Modifier.weight(1f))
        RupeeTextField("Other Deduction", deductionText, { deductionText = it }, modifier = Modifier.weight(1f))
      }
      Text("Deposit To Account", style = MaterialTheme.typography.labelLarge)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        bundle.accounts.forEach { acc -> FilterChip(selected = accountId == acc.id, onClick = { accountId = acc.id }, label = { Text(acc.name) }) }
      }
      if (unpaidTrips.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
          Text("Allocate to Unpaid Trips", fontWeight = FontWeight.Bold)
          TextButton(onClick = {
            selectedAllocations.clear()
            var rem = IndianFormatting.rupeesToPaise(amountText) + IndianFormatting.rupeesToPaise(tdsText) + IndianFormatting.rupeesToPaise(deductionText)
            unpaidTrips.forEach { (trip, due) ->
              if (rem > 0L) {
                val alloc = minOf(rem, due)
                selectedAllocations[trip.id] = alloc
                rem -= alloc
              }
            }
          }) { Text("Auto-allocate (Oldest First)") }
        }
        unpaidTrips.forEach { (trip, due) ->
          val allocAmt = selectedAllocations[trip.id] ?: 0L
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable {
            if (allocAmt > 0L) selectedAllocations.remove(trip.id) else selectedAllocations[trip.id] = due
          }) {
            Checkbox(checked = allocAmt > 0L, onCheckedChange = { checked ->
              if (checked) selectedAllocations[trip.id] = due else selectedAllocations.remove(trip.id)
            })
            Text("${trip.tripNo} (${trip.fromPlace}->${trip.toPlace})", modifier = Modifier.weight(1f))
            Text("Due ${IndianFormatting.formatInr(due)}", fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
    Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
      Button(
        enabled = !isSaving,
        onClick = {
          val amt = IndianFormatting.rupeesToPaise(amountText)
          if (customerId.isBlank() || amt <= 0L) {
            err = "Select customer and enter amount > 0."
          } else {
            val allocList = selectedAllocations.map { (id, a) -> PaymentAllocation("TRIP", id, a) }
            onRecordPayment(
              Payment(
                direction = "IN",
                partyType = "CUSTOMER",
                partyId = customerId,
                amountPaise = amt,
                payDate = payDate,
                mode = mode,
                reference = reference.trim(),
                accountId = accountId,
                tdsPaise = IndianFormatting.rupeesToPaise(tdsText),
                otherDeductionPaise = IndianFormatting.rupeesToPaise(deductionText),
                chequeStatus = if (mode == "Cheque") "RECEIVED" else "CLEARED",
                allocations = allocList
              ),
              customer?.name ?: "Customer"
            ) { onBack() }
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
        modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp).testTag("save_receive_payment_btn")
      ) { Text("Save Payment (Paisa Aa Gaya)", fontWeight = FontWeight.Bold) }
    }
  }
}

@Composable
fun MakePaymentScreen(
  bundle: FleetDataBundle,
  initialSupplierId: String,
  isSaving: Boolean,
  onRecordPayment: (Payment, String, () -> Unit) -> Unit,
  onBack: () -> Unit
) {
  var supplierId by remember { mutableStateOf(initialSupplierId.ifBlank { bundle.suppliers.firstOrNull()?.id.orEmpty() }) }
  var amountText by remember { mutableStateOf("") }
  var payDate by remember { mutableStateOf(IndianFormatting.todayDateString()) }
  var mode by remember { mutableStateOf("UPI") }
  var reference by remember { mutableStateOf("") }
  var accountId by remember { mutableStateOf(bundle.bankAccount?.id ?: bundle.cashAccount?.id.orEmpty()) }
  val sup = bundle.suppliers.firstOrNull { it.id == supplierId }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Make Payment (S-105)", onBack = onBack)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
      RequiredFieldLabel("Select Supplier / Pump")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(bundle.suppliers) { s -> FilterChip(selected = supplierId == s.id, onClick = { supplierId = s.id }, label = { Text(s.name) }) }
      }
      RupeeTextField("Amount Paid *", amountText, { amountText = it }, required = true)
      DatePickerField("Date", payDate, { payDate = it })
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("UPI", "Cash", "Bank transfer", "Cheque").forEach { m ->
          FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
        }
      }
      OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("Reference / Bill No") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        bundle.accounts.forEach { acc -> FilterChip(selected = accountId == acc.id, onClick = { accountId = acc.id }, label = { Text(acc.name) }) }
      }
    }
    Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
      Button(
        enabled = !isSaving,
        onClick = {
          val amt = IndianFormatting.rupeesToPaise(amountText)
          if (supplierId.isNotBlank() && amt > 0L) {
            onRecordPayment(
              Payment(
                direction = "OUT",
                partyType = "SUPPLIER",
                partyId = supplierId,
                amountPaise = amt,
                payDate = payDate,
                mode = mode,
                reference = reference.trim(),
                accountId = accountId,
                chequeStatus = if (mode == "Cheque") "ISSUED" else "CLEARED"
              ),
              sup?.name ?: "Supplier"
            ) { onBack() }
          }
        },
        modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp)
      ) { Text("Record Supplier Payment", fontWeight = FontWeight.Bold) }
    }
  }
}

@Composable
fun ChequeTrackerScreen(
  bundle: FleetDataBundle,
  onUpdateChequeStatus: (String, String, Long) -> Unit,
  onBack: () -> Unit
) {
  val cheques = bundle.payments.filter { it.mode.equals("Cheque", ignoreCase = true) }
  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Cheque Tracker (S-107)", onBack = onBack)
    if (cheques.isEmpty()) {
      EmptyStateCard("No cheque payments recorded.", "Back", onBack, modifier = Modifier.padding(16.dp))
    } else {
      LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(cheques, key = { it.id }) { chq ->
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("${chq.payDate} • Chq ${chq.reference}", fontWeight = FontWeight.Bold)
                StatusBadge(chq.chequeStatus, if (chq.chequeStatus == "CLEARED") BadgeTone.SUCCESS else if (chq.chequeStatus == "BOUNCED") BadgeTone.DANGER else BadgeTone.WARNING)
              }
              Text("Amount: ${IndianFormatting.formatInr(chq.amountPaise)}")
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onUpdateChequeStatus(chq.id, "DEPOSITED", 0L) }) { Text("Deposited") }
                TextButton(onClick = { onUpdateChequeStatus(chq.id, "CLEARED", 0L) }) { Text("Cleared") }
                TextButton(onClick = { onUpdateChequeStatus(chq.id, "BOUNCED", 50000L) }) { Text("Bounced (₹500)", color = LocalSemanticColors.current.danger) }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AgeingReportScreen(bundle: FleetDataBundle, onNavigate: (String) -> Unit, onBack: () -> Unit) {
  val context = LocalContext.current
  val rows = bundle.customers.map { c -> c to FleetCalculations.calculateCustomerAgeing(c, bundle.trips, bundle.payments) }
    .filter { it.second.totalOutstandingPaise > 0L }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = "Outstanding Ageing (S-87)",
      onBack = onBack,
      actions = {
        TextButton(onClick = {
          val csv = buildString {
            appendLine("Customer,Total,0-30d,31-60d,61-90d,90+d")
            rows.forEach { (c, a) ->
              appendLine("${c.name},${a.totalOutstandingPaise / 100.0},${a.bucket0to30Paise / 100.0},${a.bucket31to60Paise / 100.0},${a.bucket61to90Paise / 100.0},${a.bucket90PlusPaise / 100.0}")
            }
          }
          PdfAndShareHelper.exportCsvAndShare(context, "ageing_report.csv", csv, "Export Ageing CSV")
        }) { Text("CSV", fontWeight = FontWeight.Bold) }
      }
    )
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      items(rows, key = { it.first.id }) { (c, a) ->
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth().clickable { onNavigate(AppRoutes.customerDetail(c.id)) }) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
              Text(c.name, fontWeight = FontWeight.Bold)
              Text(IndianFormatting.formatInr(a.totalOutstandingPaise), fontWeight = FontWeight.Bold, color = LocalSemanticColors.current.danger)
            }
            Text("0-30d: ${IndianFormatting.formatInr(a.bucket0to30Paise)} | 31-60d: ${IndianFormatting.formatInr(a.bucket31to60Paise)} | 61-90d: ${IndianFormatting.formatInr(a.bucket61to90Paise)} | 90+d: ${IndianFormatting.formatInr(a.bucket90PlusPaise)}", style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    }
  }
}
