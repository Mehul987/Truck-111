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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.domain.FastagParsedRow
import com.example.domain.FleetCalculations
import com.example.domain.IndianFormatting
import com.example.domain.PdfAndShareHelper
import com.example.model.Bilty
import com.example.model.Booking
import com.example.model.Business
import com.example.model.Challan
import com.example.model.ComplianceDocument
import com.example.model.Expense
import com.example.model.FuelEntry
import com.example.model.Invoice
import com.example.ui.components.BadgeTone
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FleetTopAppBar
import com.example.ui.components.PhotoAttachRow
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.components.RupeeTextField
import com.example.ui.components.StatusBadge
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.LocalSemanticColors
import com.example.viewmodel.FleetDataBundle

@Composable
fun DieselHomeScreen(bundle: FleetDataBundle, onNavigate: (String) -> Unit, onBack: () -> Unit) {
  val semantic = LocalSemanticColors.current
  val totalLitres = bundle.fuelEntries.filter { it.approvalStatus == "APPROVED" }.sumOf { it.litres }
  val totalSpent = bundle.fuelEntries.filter { it.approvalStatus == "APPROVED" }.sumOf { it.amountPaise }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = "Diesel & Mileage (S-55)",
      onBack = onBack,
      actions = { TextButton(onClick = { onNavigate(AppRoutes.addDiesel()) }) { Text("+ Add", fontWeight = FontWeight.Bold) } }
    )
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      item {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text("Total Approved Fuel", color = MaterialTheme.colorScheme.secondaryContainer)
            Text("${String.format(java.util.Locale.US, "%.1f", totalLitres)} L  •  ${IndianFormatting.formatInr(totalSpent)}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
          }
        }
      }
      item { Text("Truck Mileage Table (S-58)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
      items(bundle.trucks, key = { it.id }) { trk ->
        val entries = bundle.fuelEntries.filter { it.truckId == trk.id }
        val avg = FleetCalculations.calculateTruckMileageKmPerL(entries)
        val low = avg > 0.0 && trk.benchmarkMileage > 0.0 && avg < trk.benchmarkMileage * 0.9
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
            Column {
              Text(trk.regNo, fontWeight = FontWeight.Bold)
              Text("Benchmark: ${trk.benchmarkMileage} km/l", style = MaterialTheme.typography.bodySmall)
            }
            StatusBadge(
              text = if (avg > 0) String.format(java.util.Locale.US, "%.2f km/l", avg) else "Need 2 full fills",
              tone = if (low) BadgeTone.DANGER else if (avg > 0) BadgeTone.SUCCESS else BadgeTone.NEUTRAL
            )
          }
        }
      }
      item { Text("Recent Fuel Entries", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
      items(bundle.fuelEntries, key = { it.id }) { f ->
        val trk = bundle.trucks.firstOrNull { it.id == f.truckId }
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
            Column {
              Text("${trk?.regNo ?: "-"} • ${f.litres}L (${f.paymentMode})", fontWeight = FontWeight.Bold)
              Text("${f.fuelDate} • Odo: ${f.odometer} km${if (f.fullTank) " • Full Tank" else ""}", style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(IndianFormatting.formatInr(f.amountPaise), fontWeight = FontWeight.Bold)
              StatusBadge(f.approvalStatus, if (f.approvalStatus == "APPROVED") BadgeTone.SUCCESS else BadgeTone.WARNING)
            }
          }
        }
      }
    }
  }
}

@Composable
fun AddDieselScreen(
  bundle: FleetDataBundle,
  initialTripId: String,
  initialTruckId: String,
  isDriverSubmission: Boolean,
  isSaving: Boolean,
  onSaveFuel: (FuelEntry, () -> Unit) -> Unit,
  onBack: () -> Unit
) {
  val semantic = LocalSemanticColors.current
  var truckId by remember { mutableStateOf(initialTruckId.ifBlank { bundle.trips.firstOrNull { it.id == initialTripId }?.truckId ?: bundle.trucks.firstOrNull()?.id.orEmpty() }) }
  var tripId by remember { mutableStateOf(initialTripId) }
  var supplierId by remember { mutableStateOf(bundle.suppliers.firstOrNull { it.category == "FUEL_PUMP" }?.id.orEmpty()) }
  var fuelDate by remember { mutableStateOf(IndianFormatting.todayDateString()) }
  var litresText by remember { mutableStateOf("") }
  var rateText by remember { mutableStateOf("92.5") }
  var odoText by remember { mutableStateOf(bundle.trucks.firstOrNull { it.id == truckId }?.currentOdometer?.toString().orEmpty()) }
  var fullTank by remember { mutableStateOf(true) }
  var paymentMode by remember { mutableStateOf("Cash") }
  var paidBy by remember { mutableStateOf(if (isDriverSubmission) "Driver cash" else "Owner") }
  var slipUri by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var err by remember { mutableStateOf<String?>(null) }

  val trk = bundle.trucks.firstOrNull { it.id == truckId }
  val litres = litresText.toDoubleOrNull() ?: 0.0
  val ratePaise = IndianFormatting.rupeesToPaise(rateText)
  val amountPaise = (litres * ratePaise).toLong()
  val tankWarn = trk != null && trk.tankCapacityLiters > 0 && litres > trk.tankCapacityLiters * 1.2

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Add Diesel (S-56)", onBack = onBack)
    if (err != null) ErrorBanner(err!!, onDismiss = { err = null }, modifier = Modifier.padding(16.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
      RequiredFieldLabel("Select Truck")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(bundle.trucks) { t ->
          FilterChip(selected = truckId == t.id, onClick = { truckId = t.id; if (odoText.isBlank()) odoText = t.currentOdometer.toString() }, label = { Text(t.regNo) })
        }
      }
      DatePickerField("Fuel Date", fuelDate, { fuelDate = it })
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = litresText, onValueChange = { litresText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Litres *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).testTag("diesel_litres_input"))
        RupeeTextField("Rate / Litre *", rateText, { rateText = it }, required = true, modifier = Modifier.weight(1f))
      }
      if (tankWarn) {
        Surface(color = semantic.warningContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
          Text("Warning: Litres exceed 120% of tank capacity (${trk!!.tankCapacityLiters} L).", color = semantic.warning, modifier = Modifier.padding(10.dp))
        }
      }
      Text("Total Fuel Amount: ${IndianFormatting.formatInr(amountPaise)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      OutlinedTextField(value = odoText, onValueChange = { odoText = it.filter(Char::isDigit) }, label = { Text("Odometer (km) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Full Tank Fill? (for accurate km/l)")
        Switch(checked = fullTank, onCheckedChange = { fullTank = it })
      }
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Cash", "Credit at pump", "Fuel card", "UPI").forEach { m ->
          item { FilterChip(selected = paymentMode == m, onClick = { paymentMode = m }, label = { Text(m) }) }
        }
      }
      PhotoAttachRow("Upload Pump Slip Photo${if (isDriverSubmission) " *" else ""}", slipUri, onPhotoPicked = { slipUri = it })
      OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
    }
    Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
      Button(
        enabled = !isSaving,
        onClick = {
          val odo = odoText.toLongOrNull() ?: 0L
          err = when {
            truckId.isBlank() -> "Select a truck."
            litres <= 0.0 || ratePaise <= 0L -> "Enter valid litres and rate."
            trk != null && odo < trk.currentOdometer -> "Odometer must be >= last reading (${trk.currentOdometer} km)."
            else -> null
          }
          if (err == null) {
            onSaveFuel(
              FuelEntry(
                truckId = truckId,
                tripId = tripId,
                supplierId = supplierId,
                fuelDate = fuelDate,
                litres = litres,
                ratePaise = ratePaise,
                amountPaise = amountPaise,
                odometer = odo,
                fullTank = fullTank,
                paymentMode = paymentMode,
                paidBy = paidBy,
                slipUri = slipUri,
                approvalStatus = if (isDriverSubmission) "PENDING" else "APPROVED",
                enteredByRole = if (isDriverSubmission) "DRIVER" else "OWNER",
                notes = notes.trim()
              )
            ) { onBack() }
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
        modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp).testTag("save_diesel_button")
      ) { Text("Save Diesel Entry", fontWeight = FontWeight.Bold) }
    }
  }
}

@Composable
fun ExpenseHomeScreen(bundle: FleetDataBundle, onNavigate: (String) -> Unit, onBack: () -> Unit) {
  val approved = bundle.expenses.filter { it.approvalStatus == "APPROVED" }
  val byCat = approved.groupBy { it.category }.map { (k, v) -> k to v.sumOf { it.amountPaise } }.sortedByDescending { it.second }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = "Expenses & FASTag (S-63)",
      onBack = onBack,
      actions = {
        TextButton(onClick = { onNavigate(AppRoutes.FASTAG_IMPORT) }) { Text("FASTag") }
        TextButton(onClick = { onNavigate(AppRoutes.addExpense()) }) { Text("+ Add", fontWeight = FontWeight.Bold) }
      }
    )
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      if (byCat.isNotEmpty()) {
        item {
          Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Expense Category Split", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              CategoryDonutChart(slices = byCat)
            }
          }
        }
      }
      items(bundle.expenses, key = { it.id }) { e ->
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
            Column {
              Text("${e.category} (${e.scope})", fontWeight = FontWeight.Bold)
              Text("${e.expDate} • ${e.paidBy} • ${e.source}", style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(IndianFormatting.formatInr(e.amountPaise), fontWeight = FontWeight.Bold)
              StatusBadge(e.approvalStatus, if (e.approvalStatus == "APPROVED") BadgeTone.SUCCESS else BadgeTone.WARNING)
            }
          }
        }
      }
    }
  }
}

@Composable
fun AddExpenseScreen(
  bundle: FleetDataBundle,
  initialTripId: String,
  initialTruckId: String,
  isDriverSubmission: Boolean,
  isSaving: Boolean,
  onSaveExpense: (Expense, () -> Unit) -> Unit,
  onBack: () -> Unit
) {
  val categories = listOf("Toll / FASTag", "Driver batta", "Loading", "Unloading", "Police / RTO / Challan", "Border / entry tax", "Parking", "Tyre puncture", "Minor repair", "Food / khurak", "Insurance", "Permit", "Office rent", "Other")
  var scope by remember { mutableStateOf(if (initialTripId.isNotBlank()) "TRIP" else "TRUCK") }
  var category by remember { mutableStateOf("Toll / FASTag") }
  var truckId by remember { mutableStateOf(initialTruckId.ifBlank { bundle.trucks.firstOrNull()?.id.orEmpty() }) }
  var tripId by remember { mutableStateOf(initialTripId) }
  var expDate by remember { mutableStateOf(IndianFormatting.todayDateString()) }
  var amountText by remember { mutableStateOf("") }
  var paidBy by remember { mutableStateOf(if (isDriverSubmission) "Driver cash" else "Owner") }
  var billUri by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Add Expense (S-64)", onBack = onBack)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("TRIP" to "Trip", "TRUCK" to "Truck", "BUSINESS" to "Business").forEach { (k, lbl) ->
          FilterChip(selected = scope == k, onClick = { scope = k }, label = { Text(lbl) })
        }
      }
      RequiredFieldLabel("Category")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(categories) { cat -> FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) }) }
      }
      if (scope != "BUSINESS") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(bundle.trucks) { t -> FilterChip(selected = truckId == t.id, onClick = { truckId = t.id }, label = { Text(t.regNo) }) }
        }
      }
      RupeeTextField("Amount *", amountText, { amountText = it }, required = true)
      DatePickerField("Date", expDate, { expDate = it })
      PhotoAttachRow("Upload Bill / Slip Photo", billUri, onPhotoPicked = { billUri = it })
      OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
    }
    Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
      Button(
        enabled = !isSaving,
        onClick = {
          val p = IndianFormatting.rupeesToPaise(amountText)
          if (p > 0L) {
            onSaveExpense(
              Expense(
                scope = scope,
                category = category,
                truckId = if (scope == "BUSINESS") "" else truckId,
                tripId = if (scope == "TRIP") tripId else "",
                expDate = expDate,
                amountPaise = p,
                paidBy = paidBy,
                billUri = billUri,
                approvalStatus = if (isDriverSubmission) "PENDING" else "APPROVED",
                enteredByRole = if (isDriverSubmission) "DRIVER" else "OWNER",
                notes = notes.trim()
              )
            ) { onBack() }
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
        modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp).testTag("save_expense_button")
      ) { Text("Save Expense", fontWeight = FontWeight.Bold) }
    }
  }
}

@Composable
fun FastagImportScreen(
  bundle: FleetDataBundle,
  onImportRows: (List<FastagParsedRow>, (Int) -> Unit) -> Unit,
  onBack: () -> Unit
) {
  var csvInput by remember { mutableStateOf("") }
  val parsed = remember(csvInput, bundle.trucks, bundle.trips, bundle.expenses) {
    if (csvInput.isBlank()) emptyList() else FleetCalculations.parseFastagCsv(csvInput, bundle.trucks, bundle.trips, bundle.expenses)
  }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("FASTag Toll Import (S-65)", onBack = onBack)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
      OutlinedButton(onClick = {
        val sampleReg = bundle.trucks.firstOrNull()?.regNo ?: "GJ36AB4521"
        val dt = IndianFormatting.todayDateString()
        csvInput = "txn_id,vehicle_no,date,plaza,amount\nFTG9001,$sampleReg,$dt,Bamanbore Toll Plaza,420\nFTG9002,$sampleReg,$dt,Shahjahanpur Toll,680"
      }) { Text("Load Sample FASTag CSV") }
      OutlinedTextField(
        value = csvInput,
        onValueChange = { csvInput = it },
        label = { Text("Paste CSV (txnId,vehicleNo,dd-MM-yyyy,plaza,amount)") },
        minLines = 4,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )
      parsed.forEach { row ->
        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
            Column {
              Text("${row.plaza} (${row.vehicleRegNo})", fontWeight = FontWeight.Bold)
              Text("${row.txnId} • ${row.txnDate}", style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(IndianFormatting.formatInr(row.amountPaise), fontWeight = FontWeight.Bold)
              StatusBadge(if (row.isDuplicate) "DUPLICATE" else if (row.matchedTruckId != null) "MATCHED" else "UNMATCHED", if (row.isDuplicate) BadgeTone.DANGER else BadgeTone.SUCCESS)
            }
          }
        }
      }
      if (parsed.any { !it.isDuplicate }) {
        Button(onClick = { onImportRows(parsed) { onBack() } }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
          Text("Import ${parsed.count { !it.isDuplicate }} New Tolls", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun BookingsHomeScreen(
  bundle: FleetDataBundle,
  onSaveBooking: (Booking) -> Unit,
  onNavigate: (String) -> Unit,
  onBack: () -> Unit
) {
  var showAdd by remember { mutableStateOf(false) }
  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = "Bookings & Return Loads (S-89)",
      onBack = onBack,
      actions = { TextButton(onClick = { showAdd = true }) { Text("+ Booking", fontWeight = FontWeight.Bold) } }
    )
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      item { Text("Running Trucks Available for Return Load (S-94)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
      items(bundle.trips.filter { it.status == "RUNNING" }) { t ->
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Near ${t.toPlace} (${t.tripNo})", fontWeight = FontWeight.Bold)
              Text("Expected free: ${t.expectedDeliveryDate}", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(onClick = { onNavigate(AppRoutes.tripWizard(truckId = t.truckId, parentTripId = t.id)) }) { Text("Add Return") }
          }
        }
      }
      item { Text("Load Enquiries & Confirmed Bookings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
      items(bundle.bookings, key = { it.id }) { b ->
        val cust = bundle.customers.firstOrNull { it.id == b.customerId }
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
              Text("${b.fromPlace} -> ${b.toPlace}", fontWeight = FontWeight.Bold)
              StatusBadge(b.status, BadgeTone.INFO)
            }
            Text("${cust?.name ?: "-"} • ${b.material} (${b.weightMt} MT) • ${IndianFormatting.formatInr(b.quotedFreightPaise)}")
            if (b.status != "CONVERTED") {
              Button(onClick = { onNavigate(AppRoutes.tripWizard(customerId = b.customerId, bookingId = b.id)) }) {
                Text("Convert to Trip")
              }
            }
          }
        }
      }
    }
  }
  if (showAdd) {
    var custId by remember { mutableStateOf(bundle.customers.firstOrNull()?.id.orEmpty()) }
    var fromP by remember { mutableStateOf("") }
    var toP by remember { mutableStateOf("") }
    var mat by remember { mutableStateOf("Tiles") }
    var quoteRs by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showAdd = false },
      title = { Text("New Booking Enquiry (S-90)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(bundle.customers) { c -> FilterChip(selected = custId == c.id, onClick = { custId = c.id }, label = { Text(c.name) }) } }
          OutlinedTextField(value = fromP, onValueChange = { fromP = it }, label = { Text("From *") }, singleLine = true)
          OutlinedTextField(value = toP, onValueChange = { toP = it }, label = { Text("To *") }, singleLine = true)
          OutlinedTextField(value = mat, onValueChange = { mat = it }, label = { Text("Material") }, singleLine = true)
          RupeeTextField("Quoted Freight", quoteRs, { quoteRs = it })
        }
      },
      dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          if (custId.isNotBlank() && fromP.isNotBlank() && toP.isNotBlank()) {
            onSaveBooking(Booking(customerId = custId, fromPlace = fromP.trim(), toPlace = toP.trim(), material = mat.trim(), pickupDate = IndianFormatting.todayDateString(), quotedFreightPaise = IndianFormatting.rupeesToPaise(quoteRs), status = "CONFIRMED"))
            showAdd = false
          }
        }) { Text("Save Booking") }
      }
    )
  }
}

@Composable
fun DocumentsHomeScreen(bundle: FleetDataBundle, onSaveDocument: (ComplianceDocument, Boolean) -> Unit, onBack: () -> Unit) {
  var showAdd by remember { mutableStateOf(false) }
  val todayStr = IndianFormatting.todayDateString()
  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Document Vault (S-131)", onBack = onBack, actions = { TextButton(onClick = { showAdd = true }) { Text("+ Add", fontWeight = FontWeight.Bold) } })
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      items(bundle.documents, key = { it.id }) { doc ->
        val ownerName = when (doc.ownerType) {
          "TRUCK" -> bundle.trucks.firstOrNull { it.id == doc.ownerRefId }?.regNo ?: "Truck"
          "DRIVER" -> bundle.drivers.firstOrNull { it.id == doc.ownerRefId }?.name ?: "Driver"
          else -> bundle.activeBusiness?.name ?: "Business"
        }
        val days = IndianFormatting.daysUntilDate(doc.expiryDate, todayStr) ?: 0
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
            Column {
              Text("$ownerName • ${doc.docType}", fontWeight = FontWeight.Bold)
              Text("No: ${doc.docNo} • Expires: ${doc.expiryDate}", style = MaterialTheme.typography.bodySmall)
            }
            StatusBadge(if (days < 0) "EXPIRED" else "${days}d left", if (days < 0) BadgeTone.DANGER else if (days <= 30) BadgeTone.WARNING else BadgeTone.SUCCESS)
          }
        }
      }
    }
  }
  if (showAdd) {
    var truckId by remember { mutableStateOf(bundle.trucks.firstOrNull()?.id.orEmpty()) }
    var docType by remember { mutableStateOf("Insurance") }
    var docNo by remember { mutableStateOf("") }
    var expiry by remember { mutableStateOf("31-12-2026") }
    var costRs by remember { mutableStateOf("") }
    var recordExpense by remember { mutableStateOf(true) }
    AlertDialog(
      onDismissRequest = { showAdd = false },
      title = { Text("Add / Renew Document (S-132)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(bundle.trucks) { t -> FilterChip(selected = truckId == t.id, onClick = { truckId = t.id }, label = { Text(t.regNo) }) } }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("RC", "Insurance", "Fitness", "National Permit", "PUC", "Road Tax").forEach { d -> item { FilterChip(selected = docType == d, onClick = { docType = d }, label = { Text(d) }) } } }
          OutlinedTextField(value = docNo, onValueChange = { docNo = it }, label = { Text("Document Number") }, singleLine = true)
          DatePickerField("Expiry Date *", expiry, { expiry = it }, required = true)
          RupeeTextField("Renewal Cost (Optional)", costRs, { costRs = it })
          Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = recordExpense, onCheckedChange = { recordExpense = it }); Text("Record cost as expense") }
        }
      },
      dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          if (truckId.isNotBlank()) {
            onSaveDocument(
              ComplianceDocument(ownerType = "TRUCK", ownerRefId = truckId, docType = docType, docNo = docNo.trim(), issueDate = todayStr, expiryDate = expiry, renewalCostPaise = IndianFormatting.rupeesToPaise(costRs)),
              recordExpense
            )
            showAdd = false
          }
        }) { Text("Save") }
      }
    )
  }
}

@Composable
fun ChallansHomeScreen(bundle: FleetDataBundle, onSaveChallan: (Challan) -> Unit, onUpdateStatus: (String, String) -> Unit, onBack: () -> Unit) {
  var showAdd by remember { mutableStateOf(false) }
  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Challan / RTO Fine Tracker (S-136)", onBack = onBack, actions = { TextButton(onClick = { showAdd = true }) { Text("+ Add", fontWeight = FontWeight.Bold) } })
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      items(bundle.challans, key = { it.id }) { ch ->
        val trk = bundle.trucks.firstOrNull { it.id == ch.truckId }
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
              Text("${trk?.regNo ?: "-"} • ${ch.challanNo}", fontWeight = FontWeight.Bold)
              StatusBadge(ch.status, if (ch.status == "PAID") BadgeTone.SUCCESS else BadgeTone.DANGER)
            }
            Text("${ch.challanDate} • Borne by: ${ch.borneBy} • ${IndianFormatting.formatInr(ch.amountPaise)}")
            if (ch.status == "PENDING") {
              TextButton(onClick = { onUpdateStatus(ch.id, "PAID") }) { Text("Mark Paid") }
            }
          }
        }
      }
    }
  }
  if (showAdd) {
    var truckId by remember { mutableStateOf(bundle.trucks.firstOrNull()?.id.orEmpty()) }
    var driverId by remember { mutableStateOf(bundle.drivers.firstOrNull()?.id.orEmpty()) }
    var no by remember { mutableStateOf("") }
    var amt by remember { mutableStateOf("") }
    var borneBy by remember { mutableStateOf("OWNER") }
    AlertDialog(
      onDismissRequest = { showAdd = false },
      title = { Text("Add Challan", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(bundle.trucks) { t -> FilterChip(selected = truckId == t.id, onClick = { truckId = t.id }, label = { Text(t.regNo) }) } }
          OutlinedTextField(value = no, onValueChange = { no = it }, label = { Text("Challan No *") }, singleLine = true)
          RupeeTextField("Fine Amount *", amt, { amt = it }, required = true)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = borneBy == "OWNER", onClick = { borneBy = "OWNER" }, label = { Text("Owner Pays") })
            FilterChip(selected = borneBy == "DRIVER", onClick = { borneBy = "DRIVER" }, label = { Text("Driver (Recover)") })
          }
        }
      },
      dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          val p = IndianFormatting.rupeesToPaise(amt)
          if (truckId.isNotBlank() && no.isNotBlank() && p > 0L) {
            onSaveChallan(Challan(truckId = truckId, driverId = driverId, challanNo = no.trim(), challanDate = IndianFormatting.todayDateString(), amountPaise = p, borneBy = borneBy))
            showAdd = false
          }
        }) { Text("Save") }
      }
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BiltyInvoiceHomeScreen(
  bundle: FleetDataBundle,
  onGenerateBilty: (Bilty) -> Unit,
  onCreateInvoice: (Invoice) -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val biz = bundle.activeBusiness ?: Business()
  var tab by remember { mutableIntStateOf(0) } // 0=Bilty/LR, 1=Invoices
  var showCreateBilty by remember { mutableStateOf(false) }
  var showCreateInvoice by remember { mutableStateOf(false) }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = "Bilty / LR & GST Invoices (S-137)",
      onBack = onBack,
      actions = {
        TextButton(onClick = { if (tab == 0) showCreateBilty = true else showCreateInvoice = true }) {
          Text(if (tab == 0) "+ New LR" else "+ New Invoice", fontWeight = FontWeight.Bold)
        }
      }
    )
    PrimaryTabRow(selectedTabIndex = tab) {
      Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Bilty / LR (${bundle.bilties.size})") })
      Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("GST Invoices (${bundle.invoices.size})") })
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (tab == 0) {
        items(bundle.bilties, key = { it.id }) { b ->
          val tr = bundle.trips.firstOrNull { it.id == b.tripId }
          val trk = bundle.trucks.firstOrNull { it.id == tr?.truckId }
          val drv = bundle.drivers.firstOrNull { it.id == tr?.driverId }
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${b.lrNo} • ${b.fromPlace} -> ${b.toPlace}", fontWeight = FontWeight.Bold)
                Text("${b.lrDate} • ${b.material} (${b.weightMt} MT) • ${b.freightTerms}", style = MaterialTheme.typography.bodySmall)
                Text("Tracking Token: ${b.trackingToken}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
              }
              IconButton(onClick = {
                val pdf = PdfAndShareHelper.generateBiltyPdf(context, biz, b, tr, trk, drv)
                PdfAndShareHelper.sharePdfFile(context, pdf, "LR ${b.lrNo}")
              }) { Icon(Icons.Filled.PictureAsPdf, contentDescription = "Share Bilty PDF", tint = MaterialTheme.colorScheme.primary) }
            }
          }
        }
      } else {
        items(bundle.invoices, key = { it.id }) { inv ->
          val cust = bundle.customers.firstOrNull { it.id == inv.customerId }
          val trips = bundle.trips.filter { it.id in inv.tripIds }
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${inv.invoiceNo} • ${cust?.name ?: "Customer"}", fontWeight = FontWeight.Bold)
                Text("${inv.invoiceDate} • Total: ${IndianFormatting.formatInr(inv.totalPaise)} (${if (inv.rcm) "RCM" else "GST ${inv.gstPercent}%"})", style = MaterialTheme.typography.bodySmall)
              }
              IconButton(onClick = {
                val pdf = PdfAndShareHelper.generateInvoicePdf(context, biz, inv, cust, trips)
                PdfAndShareHelper.sharePdfFile(context, pdf, "Invoice ${inv.invoiceNo}")
              }) { Icon(Icons.Filled.PictureAsPdf, contentDescription = "Share Invoice PDF", tint = MaterialTheme.colorScheme.primary) }
            }
          }
        }
      }
    }
  }

  if (showCreateBilty) {
    var tripId by remember { mutableStateOf(bundle.trips.firstOrNull()?.id.orEmpty()) }
    var freightTerms by remember { mutableStateOf("To be billed") }
    var gstPayer by remember { mutableStateOf("Consignee (RCM)") }
    val selectedTrip = bundle.trips.firstOrNull { it.id == tripId }
    AlertDialog(
      onDismissRequest = { showCreateBilty = false },
      title = { Text("Create Bilty / LR (S-139)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(bundle.trips) { t -> FilterChip(selected = tripId == t.id, onClick = { tripId = t.id }, label = { Text(t.tripNo) }) } }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Paid", "To pay", "To be billed").forEach { ft -> FilterChip(selected = freightTerms == ft, onClick = { freightTerms = ft }, label = { Text(ft) }) }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Consignee (RCM)", "Consignor (RCM)", "Transporter (5%/12%)").forEach { gp -> FilterChip(selected = gstPayer == gp, onClick = { gstPayer = gp }, label = { Text(gp) }) }
          }
        }
      },
      dismissButton = { TextButton(onClick = { showCreateBilty = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          if (selectedTrip != null) {
            onGenerateBilty(
              Bilty(
                tripId = selectedTrip.id,
                lrNo = "${biz.biltyPrefix}-${biz.nextLrNumber}",
                lrDate = IndianFormatting.todayDateString(),
                freightTerms = freightTerms,
                gstPayer = gstPayer,
                consignorName = selectedTrip.consignorName,
                consigneeName = selectedTrip.consigneeName,
                fromPlace = selectedTrip.fromPlace,
                toPlace = selectedTrip.toPlace,
                material = selectedTrip.material,
                weightMt = selectedTrip.weightMt,
                packages = selectedTrip.packages,
                freightAmountPaise = FleetCalculations.calculateTotalTripFreightPaise(selectedTrip),
                trackingToken = "TRK${biz.nextLrNumber}"
              )
            )
            showCreateBilty = false
          }
        }) { Text("Generate LR") }
      }
    )
  }

  if (showCreateInvoice) {
    var custId by remember { mutableStateOf(bundle.customers.firstOrNull()?.id.orEmpty()) }
    var gstOpt by remember { mutableStateOf("RCM") } // RCM, 5, 12, 0
    val chosenTrips = remember(custId) { mutableStateListOf<String>() }
    val custTrips = bundle.trips.filter { it.customerId == custId && it.status != "CANCELLED" }
    AlertDialog(
      onDismissRequest = { showCreateInvoice = false },
      title = { Text("Create GST Invoice (S-141)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(bundle.customers) { c -> FilterChip(selected = custId == c.id, onClick = { custId = c.id; chosenTrips.clear() }, label = { Text(c.name) }) } }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("RCM", "5", "12", "0").forEach { g -> FilterChip(selected = gstOpt == g, onClick = { gstOpt = g }, label = { Text(if (g == "RCM") "RCM" else "${g}% GST") }) }
          }
          custTrips.forEach { t ->
            val checked = t.id in chosenTrips
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { if (checked) chosenTrips.remove(t.id) else chosenTrips.add(t.id) }) {
              Checkbox(checked = checked, onCheckedChange = { if (it) chosenTrips.add(t.id) else chosenTrips.remove(t.id) })
              Text("${t.tripNo} (${IndianFormatting.formatInr(FleetCalculations.calculateTotalTripFreightPaise(t))})")
            }
          }
        }
      },
      dismissButton = { TextButton(onClick = { showCreateInvoice = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          if (custId.isNotBlank() && chosenTrips.isNotEmpty()) {
            val sub = bundle.trips.filter { it.id in chosenTrips }.sumOf { FleetCalculations.calculateTotalTripFreightPaise(it) }
            val gstPct = if (gstOpt == "RCM" || gstOpt == "0") 0L else gstOpt.toLong()
            val gstAmt = (sub * gstPct) / 100L
            onCreateInvoice(
              Invoice(
                invoiceNo = "INV-${System.currentTimeMillis().toString().takeLast(4)}",
                customerId = custId,
                invoiceDate = IndianFormatting.todayDateString(),
                dueDate = IndianFormatting.formatMillisToDate(System.currentTimeMillis() + 30L * 86400_000L),
                tripIds = chosenTrips.toList(),
                subtotalPaise = sub,
                gstPercent = gstPct,
                gstAmountPaise = gstAmt,
                totalPaise = sub + gstAmt,
                rcm = gstOpt == "RCM"
              )
            )
            showCreateInvoice = false
          }
        }) { Text("Save Invoice") }
      }
    )
  }
}
