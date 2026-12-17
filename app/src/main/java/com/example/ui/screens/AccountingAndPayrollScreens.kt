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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.FleetCalculations
import com.example.domain.IndianFormatting
import com.example.domain.PdfAndShareHelper
import com.example.model.AccountEntry
import com.example.model.BankAccount
import com.example.model.Business
import com.example.model.Driver
import com.example.model.SalaryRecord
import com.example.ui.components.BadgeTone
import com.example.ui.components.DatePickerField
import com.example.ui.components.FleetTopAppBar
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.components.RupeeTextField
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSemanticColors
import com.example.viewmodel.FleetDataBundle

@Composable
fun PayrollHomeScreen(
  bundle: FleetDataBundle,
  onPaySalary: (SalaryRecord, String, String, String) -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val semantic = LocalSemanticColors.current
  val biz = bundle.activeBusiness ?: Business()
  val monthKey = IndianFormatting.currentMonthKey()
  var selectedDriver by remember { mutableStateOf<Driver?>(null) }

  val totalAdvances = bundle.drivers.sumOf { FleetCalculations.calculateDriverAdvanceBalancePaise(it, bundle.driverLedger) }
  val totalPaidThisMonth = bundle.salaries.filter { it.monthKey == monthKey }.sumOf { it.paidAmountPaise }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Payroll & Salary (S-109)", onBack = onBack)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      item {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Month: $monthKey", color = MaterialTheme.colorScheme.secondaryContainer)
            Text("Paid This Month: ${IndianFormatting.formatInr(totalPaidThisMonth)}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            Text("Outstanding Advances: ${IndianFormatting.formatInr(totalAdvances)}", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
          }
        }
      }

      items(bundle.drivers, key = { it.id }) { drv ->
        val existingSal = bundle.salaries.firstOrNull { it.personId == drv.id && it.monthKey == monthKey }
        val tripsInMonth = bundle.trips.filter { IndianFormatting.matchesMonth(it.startDate, monthKey) }
        val attInMonth = bundle.attendance.filter { IndianFormatting.matchesMonth(it.attDate, monthKey) }
        val advBal = FleetCalculations.calculateDriverAdvanceBalancePaise(drv, bundle.driverLedger)
        val computedPay = FleetCalculations.calculateSalaryPayablePaise(drv, tripsInMonth, attInMonth)

        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(16.dp)) {
            Column(modifier = Modifier.weight(1f)) {
              Text(drv.name, fontWeight = FontWeight.Bold)
              Text("${drv.payType} • Base+Batta: ${IndianFormatting.formatInr(computedPay)}", style = MaterialTheme.typography.bodySmall)
              Text("Advance Due: ${IndianFormatting.formatInr(advBal)}", style = MaterialTheme.typography.bodySmall, color = if (advBal > 0) semantic.danger else semantic.success)
            }
            if (existingSal != null) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(existingSal.status, BadgeTone.SUCCESS)
                IconButton(onClick = {
                  val pdf = PdfAndShareHelper.generateSalarySlipPdf(context, biz, drv.name, existingSal)
                  PdfAndShareHelper.sharePdfFile(context, pdf, "${drv.name} Salary Slip")
                }) { Icon(Icons.Filled.PictureAsPdf, contentDescription = "Salary Slip PDF") }
              }
            } else {
              Button(onClick = { selectedDriver = drv }) { Text("Pay Now") }
            }
          }
        }
      }
    }
  }

  selectedDriver?.let { drv ->
    val tripsInMonth = bundle.trips.filter { IndianFormatting.matchesMonth(it.startDate, monthKey) }
    val attInMonth = bundle.attendance.filter { IndianFormatting.matchesMonth(it.attDate, monthKey) }
    val advBal = FleetCalculations.calculateDriverAdvanceBalancePaise(drv, bundle.driverLedger)
    val baseCalc = FleetCalculations.calculateSalaryPayablePaise(drv, tripsInMonth, attInMonth)
    var bonusText by remember { mutableStateOf("") }
    var dedText by remember { mutableStateOf("") }
    var recText by remember { mutableStateOf(IndianFormatting.paiseToPlainRupeesString(minOf(advBal, baseCalc))) }
    var payMode by remember { mutableStateOf("Bank transfer") }

    val bonusP = IndianFormatting.rupeesToPaise(bonusText)
    val dedP = IndianFormatting.rupeesToPaise(dedText)
    val recP = IndianFormatting.rupeesToPaise(recText)
    val netPayable = (baseCalc + bonusP - dedP - recP).coerceAtLeast(0L)

    AlertDialog(
      onDismissRequest = { selectedDriver = null },
      title = { Text("Pay Salary • ${drv.name} (S-110)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Base + Batta: ${IndianFormatting.formatInr(baseCalc)} | Adv Due: ${IndianFormatting.formatInr(advBal)}")
          RupeeTextField("Bonus", bonusText, { bonusText = it })
          RupeeTextField("Deductions (Fines / Damage)", dedText, { dedText = it })
          RupeeTextField("Advance Recovery", recText, { recText = it })
          Text("Net Payable: ${IndianFormatting.formatInr(netPayable)}", fontWeight = FontWeight.Bold, color = semantic.success)
        }
      },
      dismissButton = { TextButton(onClick = { selectedDriver = null }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          onPaySalary(
            SalaryRecord(
              personType = "DRIVER",
              personId = drv.id,
              monthKey = monthKey,
              grossPaise = baseCalc,
              bonusPaise = bonusP,
              deductionsPaise = dedP,
              advanceRecoveryPaise = recP,
              netPayablePaise = netPayable,
              paidAmountPaise = netPayable,
              status = "PAID"
            ),
            drv.name,
            bundle.bankAccount?.id ?: bundle.cashAccount?.id.orEmpty(),
            payMode
          )
          selectedDriver = null
        }) { Text("Confirm Pay") }
      }
    )
  }
}

@Composable
fun GiveDriverAdvanceScreen(
  bundle: FleetDataBundle,
  initialDriverId: String,
  isSaving: Boolean,
  onGiveAdvance: (Driver, Long, String, String, String, String, String, String, String) -> Unit,
  onBack: () -> Unit
) {
  val semantic = LocalSemanticColors.current
  var driverId by remember { mutableStateOf(initialDriverId.ifBlank { bundle.drivers.firstOrNull()?.id.orEmpty() }) }
  var amountText by remember { mutableStateOf("") }
  var date by remember { mutableStateOf(IndianFormatting.todayDateString()) }
  var purpose by remember { mutableStateOf("Trip cash") }
  var mode by remember { mutableStateOf("Cash") }
  var recoveryPlan by remember { mutableStateOf("From salary") }
  var accountId by remember { mutableStateOf(bundle.cashAccount?.id ?: bundle.bankAccount?.id.orEmpty()) }
  var notes by remember { mutableStateOf("") }

  val driver = bundle.drivers.firstOrNull { it.id == driverId }
  val amtPaise = IndianFormatting.rupeesToPaise(amountText)
  val currentAdv = driver?.let { FleetCalculations.calculateDriverAdvanceBalancePaise(it, bundle.driverLedger) } ?: 0L
  val exceedsMonth = driver != null && driver.payRatePaise > 0 && (currentAdv + amtPaise) > driver.payRatePaise

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Give Driver Advance (S-112)", onBack = onBack)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
      RequiredFieldLabel("Select Driver")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(bundle.drivers) { d -> FilterChip(selected = driverId == d.id, onClick = { driverId = d.id }, label = { Text(d.name) }) }
      }
      RupeeTextField("Advance Amount *", amountText, { amountText = it }, required = true)
      if (exceedsMonth) {
        Surface(color = semantic.warningContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
          Text("Warning: Total advance will exceed 1 month's pay (${IndianFormatting.formatInr(driver!!.payRatePaise)}).", color = semantic.warning, modifier = Modifier.padding(10.dp))
        }
      }
      DatePickerField("Date", date, { date = it })
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Trip cash", "Personal", "Emergency", "Festival").forEach { p ->
          item { FilterChip(selected = purpose == p, onClick = { purpose = p }, label = { Text(p) }) }
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Cash", "UPI", "Bank").forEach { m -> FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) }) }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("From trip", "From salary", "Instalments").forEach { r -> FilterChip(selected = recoveryPlan == r, onClick = { recoveryPlan = r }, label = { Text(r) }) }
      }
      OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
    }
    Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
      Button(
        enabled = !isSaving && driver != null && amtPaise > 0L,
        onClick = { onGiveAdvance(driver!!, amtPaise, date, purpose, "", mode, accountId, recoveryPlan, notes); onBack() },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
        modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp).testTag("save_advance_btn")
      ) {
        if (isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        else Text("Save & Record Advance", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountingHomeScreen(
  bundle: FleetDataBundle,
  onAddBankAccount: (BankAccount) -> Unit,
  onAddAccountEntry: (AccountEntry) -> Unit,
  onTransferFunds: (String, String, Long, String, String) -> Unit,
  onBack: () -> Unit
) {
  val semantic = LocalSemanticColors.current
  var tab by remember { mutableIntStateOf(0) } // 0=Cashbook, 1=Accounts, 2=DayBook
  var showManualDialog by remember { mutableStateOf<String?>(null) } // "IN" or "OUT"
  var showTransferDialog by remember { mutableStateOf(false) }
  var showAddAccDialog by remember { mutableStateOf(false) }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Accounts & Cashbook (S-117)", onBack = onBack)
    PrimaryTabRow(selectedTabIndex = tab) {
      Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Cashbook") })
      Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Accounts") })
      Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Day Book") })
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (tab == 0) {
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { showManualDialog = "IN" }, colors = ButtonDefaults.buttonColors(containerColor = semantic.success, contentColor = semantic.onSuccess), modifier = Modifier.weight(1f)) { Text("+ Cash In") }
            Button(onClick = { showManualDialog = "OUT" }, colors = ButtonDefaults.buttonColors(containerColor = semantic.danger, contentColor = semantic.onDanger), modifier = Modifier.weight(1f)) { Text("- Cash Out") }
            OutlinedButton(onClick = { showTransferDialog = true }, modifier = Modifier.weight(1f)) { Text("Transfer") }
          }
        }
        items(bundle.accountEntries, key = { it.id }) { e ->
          val acc = bundle.accounts.firstOrNull { it.id == e.accountId }
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${e.category} • ${e.partyName}".trim(), fontWeight = FontWeight.Bold)
                Text("${e.entryDate} • ${acc?.name ?: "Account"}${if (e.transfer) " (Contra)" else ""}", style = MaterialTheme.typography.bodySmall)
              }
              Text(
                IndianFormatting.formatInr(e.amountPaise, showPlusSign = e.direction == "IN"),
                fontWeight = FontWeight.Bold,
                color = if (e.direction == "IN") semantic.success else semantic.danger
              )
            }
          }
        }
      } else if (tab == 1) {
        item { Button(onClick = { showAddAccDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Add Bank Account (S-119)") } }
        items(bundle.accounts, key = { it.id }) { acc ->
          val bal = FleetCalculations.calculateAccountBalancePaise(acc, bundle.accountEntries)
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(16.dp)) {
              Column {
                Text(acc.name, fontWeight = FontWeight.Bold)
                Text("${acc.accountType} ${acc.bankName}".trim(), style = MaterialTheme.typography.bodySmall)
              }
              Text(IndianFormatting.formatInr(bal), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
          }
        }
      } else {
        val today = IndianFormatting.todayDateString()
        val todaysEntries = bundle.accountEntries.filter { it.entryDate == today }
        item { Text("Day Book for $today (${todaysEntries.size} entries)", fontWeight = FontWeight.Bold) }
        items(todaysEntries, key = { it.id }) { e ->
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Text("${e.direction}: ${e.category} (${e.notes})")
              Text(IndianFormatting.formatInr(e.amountPaise), fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }

  showManualDialog?.let { dir ->
    var amt by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(if (dir == "IN") "Owner Capital" else "Office Expense") }
    var accId by remember { mutableStateOf(bundle.cashAccount?.id ?: bundle.accounts.firstOrNull()?.id.orEmpty()) }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showManualDialog = null },
      title = { Text("Add Cash / Bank Entry ($dir)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          RupeeTextField("Amount *", amt, { amt = it }, required = true)
          OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, singleLine = true)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            bundle.accounts.forEach { a -> FilterChip(selected = accId == a.id, onClick = { accId = a.id }, label = { Text(a.name) }) }
          }
          OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, singleLine = true)
        }
      },
      dismissButton = { TextButton(onClick = { showManualDialog = null }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          val p = IndianFormatting.rupeesToPaise(amt)
          if (p > 0L && accId.isNotBlank()) {
            onAddAccountEntry(AccountEntry(accountId = accId, entryDate = IndianFormatting.todayDateString(), direction = dir, amountPaise = p, category = cat, partyName = "Manual", notes = notes))
            showManualDialog = null
          }
        }) { Text("Save") }
      }
    )
  }

  if (showTransferDialog && bundle.accounts.size >= 2) {
    var fromId by remember { mutableStateOf(bundle.accounts[0].id) }
    var toId by remember { mutableStateOf(bundle.accounts[1].id) }
    var amt by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showTransferDialog = false },
      title = { Text("Fund Transfer (Excluded from P&L)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("From Account:")
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { bundle.accounts.forEach { a -> FilterChip(selected = fromId == a.id, onClick = { fromId = a.id }, label = { Text(a.name) }) } }
          Text("To Account:")
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { bundle.accounts.forEach { a -> FilterChip(selected = toId == a.id, onClick = { toId = a.id }, label = { Text(a.name) }) } }
          RupeeTextField("Amount *", amt, { amt = it }, required = true)
        }
      },
      dismissButton = { TextButton(onClick = { showTransferDialog = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          val p = IndianFormatting.rupeesToPaise(amt)
          if (p > 0L && fromId != toId) {
            onTransferFunds(fromId, toId, p, IndianFormatting.todayDateString(), "Contra transfer")
            showTransferDialog = false
          }
        }) { Text("Transfer") }
      }
    )
  }

  if (showAddAccDialog) {
    var name by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var openBal by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showAddAccDialog = false },
      title = { Text("Add Bank Account", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Account Label *") }, singleLine = true)
          OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, singleLine = true)
          RupeeTextField("Opening Balance", openBal, { openBal = it })
        }
      },
      dismissButton = { TextButton(onClick = { showAddAccDialog = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          if (name.isNotBlank()) {
            onAddBankAccount(BankAccount(name = name.trim(), accountType = "BANK", bankName = bankName.trim(), openingBalancePaise = IndianFormatting.rupeesToPaise(openBal)))
            showAddAccDialog = false
          }
        }) { Text("Save") }
      }
    )
  }
}

@Composable
fun ProfitLossScreen(bundle: FleetDataBundle, onBack: () -> Unit) {
  val context = LocalContext.current
  val semantic = LocalSemanticColors.current
  var viewMode by remember { mutableStateOf("BUSINESS") } // BUSINESS, TRUCK, ROUTE

  val validTrips = bundle.trips.filter { it.status != "CANCELLED" && it.status != "DRAFT" }
  val freightIncome = validTrips.sumOf { FleetCalculations.calculateTotalTripFreightPaise(it) }
  val directFuel = bundle.fuelEntries.filter { it.approvalStatus == "APPROVED" }.sumOf { it.amountPaise }
  val directOther = bundle.expenses.filter { it.approvalStatus == "APPROVED" && it.scope == "TRIP" }.sumOf { it.amountPaise }
  val indirectExp = bundle.expenses.filter { it.approvalStatus == "APPROVED" && it.scope != "TRIP" }.sumOf { it.amountPaise }
  val netProfit = freightIncome - directFuel - directOther - indirectExp

  val cashAndBank = bundle.accounts.sumOf { FleetCalculations.calculateAccountBalancePaise(it, bundle.accountEntries) }
  val receivables = bundle.customers.sumOf { FleetCalculations.calculateCustomerOutstandingPaise(it, bundle.trips, bundle.payments).coerceAtLeast(0L) }
  val payables = bundle.suppliers.sumOf { FleetCalculations.calculateSupplierPayablePaise(it, bundle.fuelEntries, bundle.expenses, bundle.payments).coerceAtLeast(0L) }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = "P&L & Balance Sheet (S-123)",
      onBack = onBack,
      actions = {
        TextButton(onClick = {
          val csv = "Metric,AmountINR\nFreight Income,${freightIncome / 100.0}\nDiesel,${directFuel / 100.0}\nDirect Trip Expense,${directOther / 100.0}\nIndirect Expense,${indirectExp / 100.0}\nNet Profit,${netProfit / 100.0}\n"
          PdfAndShareHelper.exportCsvAndShare(context, "profit_loss.csv", csv, "Export P&L CSV")
        }) { Text("CSV", fontWeight = FontWeight.Bold) }
      }
    )

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("BUSINESS" to "Business", "TRUCK" to "Truck-wise", "ROUTE" to "Route-wise").forEach { (k, lbl) ->
            FilterChip(selected = viewMode == k, onClick = { viewMode = k }, label = { Text(lbl) })
          }
        }
      }

      if (viewMode == "BUSINESS") {
        item {
          Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Profit & Loss Statement", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("Freight Income"); Text(IndianFormatting.formatInr(freightIncome), color = semantic.success, fontWeight = FontWeight.Bold) }
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("Direct: Diesel"); Text(IndianFormatting.formatInr(directFuel)) }
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("Direct: Toll, Batta & Trip Costs"); Text(IndianFormatting.formatInr(directOther)) }
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("Indirect: Maintenance, Salary, Admin"); Text(IndianFormatting.formatInr(indirectExp)) }
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Net Profit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(IndianFormatting.formatInr(netProfit), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (netProfit >= 0) semantic.success else semantic.danger)
              }
            }
          }
        }
        item {
          Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Simple Balance Sheet (S-124)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("Cash & Bank Balances"); Text(IndianFormatting.formatInr(cashAndBank), fontWeight = FontWeight.Bold) }
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("Customer Receivables"); Text(IndianFormatting.formatInr(receivables), fontWeight = FontWeight.Bold) }
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("Supplier Payables (Liability)"); Text(IndianFormatting.formatInr(payables), fontWeight = FontWeight.Bold, color = semantic.warning) }
            }
          }
        }
      } else if (viewMode == "TRUCK") {
        items(bundle.trucks, key = { it.id }) { trk ->
          val inc = validTrips.filter { it.truckId == trk.id }.sumOf { FleetCalculations.calculateTotalTripFreightPaise(it) }
          val exp = bundle.fuelEntries.filter { it.truckId == trk.id && it.approvalStatus == "APPROVED" }.sumOf { it.amountPaise } +
            bundle.expenses.filter { it.truckId == trk.id && it.approvalStatus == "APPROVED" }.sumOf { it.amountPaise }
          val prf = inc - exp
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Text(trk.regNo, fontWeight = FontWeight.Bold)
              Text(IndianFormatting.formatInr(prf), fontWeight = FontWeight.Bold, color = if (prf >= 0) semantic.success else semantic.danger)
            }
          }
        }
      } else {
        val grouped = validTrips.groupBy { "${it.fromPlace} -> ${it.toPlace}" }.entries.toList()
        items(grouped.size) { idx ->
          val (route, list) = grouped[idx]
          val prf = list.sumOf { FleetCalculations.summarizeTrip(it, null, null, bundle.fuelEntries, bundle.expenses, bundle.payments).cashProfitPaise }
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Text("$route (${list.size} trips)", fontWeight = FontWeight.Bold)
              Text(IndianFormatting.formatInr(prf), fontWeight = FontWeight.Bold, color = if (prf >= 0) semantic.success else semantic.danger)
            }
          }
        }
      }
    }
  }
}
