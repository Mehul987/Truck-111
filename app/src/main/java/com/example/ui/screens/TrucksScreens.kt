package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.ui.draw.clip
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
import com.example.model.Truck
import com.example.ui.components.BadgeTone
import com.example.ui.components.ConfirmDeleteArchiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FleetTopAppBar
import com.example.ui.components.PhotoAttachRow
import com.example.ui.components.RequiredFieldLabel
import com.example.ui.components.RupeeTextField
import com.example.ui.components.SearchHeaderBar
import com.example.ui.components.StatusBadge
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.LocalSemanticColors
import com.example.viewmodel.FleetDataBundle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FleetHubScreen(
  bundle: FleetDataBundle,
  language: AppLanguage,
  onNavigate: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val strings = Localization.strings(language)
  var selectedSubTab by remember { mutableIntStateOf(0) } // 0=Trucks, 1=Drivers, 2=Maintenance

  Column(modifier = modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = strings.tabFleet,
      actions = {
        TextButton(onClick = {
          when (selectedSubTab) {
            0 -> onNavigate(AppRoutes.truckForm())
            1 -> onNavigate(AppRoutes.driverForm())
            else -> onNavigate(AppRoutes.MAINTENANCE_HOME)
          }
        }) {
          Text(
            when (selectedSubTab) {
              0 -> "+ Truck"
              1 -> "+ Driver"
              else -> "+ Service"
            },
            fontWeight = FontWeight.Bold
          )
        }
      }
    )

    PrimaryTabRow(selectedTabIndex = selectedSubTab) {
      Tab(selected = selectedSubTab == 0, onClick = { selectedSubTab = 0 }, text = { Text("Trucks (${bundle.trucks.size})") })
      Tab(selected = selectedSubTab == 1, onClick = { selectedSubTab = 1 }, text = { Text("Drivers (${bundle.drivers.size})") })
      Tab(selected = selectedSubTab == 2, onClick = { selectedSubTab = 2 }, text = { Text("Maintenance") })
    }

    when (selectedSubTab) {
      0 -> TruckListPane(bundle, language, onNavigate)
      1 -> DriversListPane(bundle, language, onNavigate)
      else -> MaintenanceHubContent(bundle, onNavigate)
    }
  }
}

@Composable
private fun TruckListPane(
  bundle: FleetDataBundle,
  language: AppLanguage,
  onNavigate: (String) -> Unit
) {
  val strings = Localization.strings(language)
  val semantic = LocalSemanticColors.current
  var query by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf("ALL") }
  val todayStr = IndianFormatting.todayDateString()

  val filtered = remember(bundle.trucks, query, statusFilter) {
    bundle.trucks.filter { t ->
      (statusFilter == "ALL" || t.status == statusFilter) &&
        (query.isBlank() || t.regNo.contains(query, true) || t.nickname.contains(query, true) || t.make.contains(query, true))
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
      SearchHeaderBar(query, { query = it }, "Search reg no (e.g. 4521), nickname...")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("ALL" to "All", "ON_TRIP" to "On Trip", "AVAILABLE" to "Available", "IN_WORKSHOP" to "Workshop").forEach { (k, lbl) ->
          item {
            FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(lbl) })
          }
        }
      }
    }

    if (filtered.isEmpty()) {
      EmptyStateCard(strings.emptyTrucks, strings.addTruck, { onNavigate(AppRoutes.truckForm()) }, modifier = Modifier.padding(16.dp))
    } else {
      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(filtered, key = { it.id }) { truck ->
          val driver = bundle.drivers.firstOrNull { it.id == truck.defaultDriverId }
          val hasExpiredDoc = bundle.documents.any { d ->
            d.ownerType == "TRUCK" && d.ownerRefId == truck.id && ((IndianFormatting.daysUntilDate(d.expiryDate, todayStr) ?: 100) < 0)
          }
          val monthProfit = bundle.trips
            .filter { it.truckId == truck.id && it.status != "CANCELLED" }
            .sumOf {
              FleetCalculations.summarizeTrip(it, truck, driver, bundle.fuelEntries, bundle.expenses, bundle.payments).cashProfitPaise
            }

          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onNavigate(AppRoutes.truckDetail(truck.id)) }
              .testTag("truck_card_${truck.regNo}")
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Spacer(Modifier.width(8.dp))
                  Text(truck.regNo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  if (hasExpiredDoc) {
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(10.dp).clip(CircleShape).background(semantic.danger))
                  }
                }
                StatusBadge(
                  text = truck.status.replace("_", " "),
                  tone = when (truck.status) {
                    "AVAILABLE" -> BadgeTone.SUCCESS
                    "IN_WORKSHOP" -> BadgeTone.WARNING
                    "ON_TRIP" -> BadgeTone.INFO
                    else -> BadgeTone.NEUTRAL
                  }
                )
              }
              Text("${truck.make} ${truck.model} • ${truck.bodyType} (${truck.capacityMt} MT)", style = MaterialTheme.typography.bodyMedium)
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Driver: ${driver?.name ?: "Unassigned"}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Text("Profit: ${IndianFormatting.formatInr(monthProfit)}", fontWeight = FontWeight.Bold, color = if (monthProfit >= 0) semantic.success else semantic.danger)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun TruckFormScreen(
  bundle: FleetDataBundle,
  editTruckId: String,
  isSaving: Boolean,
  onSaveTruck: (Truck, (String) -> Unit) -> Unit,
  onBack: () -> Unit
) {
  val existing = remember(editTruckId) { bundle.trucks.firstOrNull { it.id == editTruckId } }
  var step by remember { mutableIntStateOf(0) } // 0..2 (S-14)
  var err by remember { mutableStateOf<String?>(null) }

  var regNo by remember { mutableStateOf(existing?.regNo ?: "") }
  var nickname by remember { mutableStateOf(existing?.nickname ?: "") }
  var make by remember { mutableStateOf(existing?.make ?: "Tata") }
  var model by remember { mutableStateOf(existing?.model ?: "") }
  var bodyType by remember { mutableStateOf(existing?.bodyType ?: "Open body") }
  var capacityMt by remember { mutableStateOf((existing?.capacityMt ?: 16.0).toString()) }
  var ownership by remember { mutableStateOf(existing?.ownership ?: "Own") }
  var purchasePriceText by remember { mutableStateOf(existing?.purchasePricePaise?.takeIf { it > 0 }?.let { IndianFormatting.paiseToPlainRupeesString(it) } ?: "") }
  var emiText by remember { mutableStateOf(existing?.emiAmountPaise?.takeIf { it > 0 }?.let { IndianFormatting.paiseToPlainRupeesString(it) } ?: "") }
  var openingOdo by remember { mutableStateOf((existing?.openingOdometer ?: 0L).toString()) }
  var benchmarkMileage by remember { mutableStateOf((existing?.benchmarkMileage ?: 4.0).toString()) }
  var tankCapacity by remember { mutableStateOf((existing?.tankCapacityLiters ?: 350L).toString()) }
  var defaultDriverId by remember { mutableStateOf(existing?.defaultDriverId ?: "") }
  var fastagId by remember { mutableStateOf(existing?.fastagId ?: "") }
  var photoUri by remember { mutableStateOf(existing?.photoUri ?: "") }
  var notes by remember { mutableStateOf(existing?.notes ?: "") }

  Column(modifier = Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = if (existing == null) "Add Truck • Step ${step + 1}/3" else "Edit ${existing.regNo}",
      onBack = { if (step > 0) step-- else onBack() }
    )
    if (err != null) {
      ErrorBanner(err!!, onDismiss = { err = null }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
    }

    Column(
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
      when (step) {
        0 -> {
          RequiredFieldLabel("Registration Number (e.g., GJ36AB4521)")
          OutlinedTextField(
            value = regNo,
            onValueChange = { regNo = it.uppercase().replace(" ", "").take(12) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("truck_reg_input")
          )
          OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("Nickname (Optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
          RequiredFieldLabel("Make")
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Tata", "Ashok Leyland", "Eicher", "BharatBenz", "Mahindra", "Other").forEach { mk ->
              item { FilterChip(selected = make == mk, onClick = { make = mk }, label = { Text(mk) }) }
            }
          }
          OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model (e.g. Prima 5530)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
          RequiredFieldLabel("Body Type")
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Open body", "Container", "Tipper", "Trailer", "Tanker", "Mini truck").forEach { bt ->
              item { FilterChip(selected = bodyType == bt, onClick = { bodyType = bt }, label = { Text(bt) }) }
            }
          }
          OutlinedTextField(
            value = capacityMt,
            onValueChange = { capacityMt = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Capacity in MT *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
        }

        1 -> {
          RequiredFieldLabel("Ownership")
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Own", "Attached", "Leased").forEach { own ->
              FilterChip(selected = ownership == own, onClick = { ownership = own }, label = { Text(own) })
            }
          }
          RupeeTextField("Purchase Price (Optional)", purchasePriceText, { purchasePriceText = it })
          RupeeTextField("Monthly EMI Amount", emiText, { emiText = it })
          OutlinedTextField(
            value = openingOdo,
            onValueChange = { openingOdo = it.filter(Char::isDigit) },
            label = { Text("Opening Odometer (km) *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = benchmarkMileage,
              onValueChange = { benchmarkMileage = it.filter { c -> c.isDigit() || c == '.' } },
              label = { Text("Benchmark km/l") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = tankCapacity,
              onValueChange = { tankCapacity = it.filter(Char::isDigit) },
              label = { Text("Tank (Litres)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            )
          }
        }

        2 -> {
          Text("Default Driver", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(selected = defaultDriverId.isBlank(), onClick = { defaultDriverId = "" }, label = { Text("None") }) }
            items(bundle.drivers) { drv ->
              FilterChip(selected = defaultDriverId == drv.id, onClick = { defaultDriverId = drv.id }, label = { Text(drv.name) })
            }
          }
          OutlinedTextField(value = fastagId, onValueChange = { fastagId = it }, label = { Text("FASTag ID (Optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
          PhotoAttachRow("Attach Truck Photo", photoUri, onPhotoPicked = { photoUri = it })
          OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        }
      }
    }

    Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        if (step > 0) {
          OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Back") }
        }
        if (step < 2) {
          Button(
            onClick = {
              val dup = bundle.trucks.any { it.id != existing?.id && it.regNo.equals(regNo.trim(), ignoreCase = true) }
              err = when {
                step == 0 && !IndianFormatting.isValidVehicleRegNo(regNo) -> "Enter valid registration number (e.g., GJ36AB4521)."
                step == 0 && dup -> "Is number ka truck pehle se hai (Duplicate registration number)."
                else -> null
              }
              if (err == null) step++
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
            modifier = Modifier.weight(1f).height(52.dp).testTag("truck_form_next_btn")
          ) { Text("Next", fontWeight = FontWeight.Bold) }
        } else {
          Button(
            enabled = !isSaving,
            onClick = {
              val odo = openingOdo.toLongOrNull() ?: 0L
              val payload = (existing ?: Truck()).copy(
                regNo = regNo.trim(),
                nickname = nickname.trim(),
                make = make,
                model = model.trim(),
                bodyType = bodyType,
                capacityMt = capacityMt.toDoubleOrNull() ?: 16.0,
                ownership = ownership,
                purchasePricePaise = IndianFormatting.rupeesToPaise(purchasePriceText),
                emiAmountPaise = IndianFormatting.rupeesToPaise(emiText),
                openingOdometer = odo,
                currentOdometer = existing?.currentOdometer?.coerceAtLeast(odo) ?: odo,
                benchmarkMileage = benchmarkMileage.toDoubleOrNull() ?: 4.0,
                tankCapacityLiters = tankCapacity.toLongOrNull() ?: 350L,
                defaultDriverId = defaultDriverId,
                fastagId = fastagId.trim(),
                photoUri = photoUri,
                notes = notes.trim()
              )
              onSaveTruck(payload) { onBack() }
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
            modifier = Modifier.weight(1f).height(52.dp).testTag("save_truck_button")
          ) {
            if (isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text("Save Truck", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TruckDetailScreen(
  bundle: FleetDataBundle,
  truckId: String,
  onArchiveTruck: (Truck) -> Unit,
  onCorrectOdometer: (String, Long, String) -> Unit,
  onNavigate: (String) -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val semantic = LocalSemanticColors.current
  val truck = bundle.trucks.firstOrNull { it.id == truckId }

  if (truck == null) {
    Column(Modifier.fillMaxSize()) {
      FleetTopAppBar("Truck Details", onBack = onBack)
      EmptyStateCard("Truck not found", "Go Back", onBack, modifier = Modifier.padding(16.dp))
    }
    return
  }

  val driver = bundle.drivers.firstOrNull { it.id == truck.defaultDriverId }
  val truckTrips = bundle.trips.filter { it.truckId == truck.id }
  val truckFuels = bundle.fuelEntries.filter { it.truckId == truck.id }
  val truckExpenses = bundle.expenses.filter { it.truckId == truck.id }
  val truckMaint = bundle.maintenance.filter { it.truckId == truck.id }
  val truckDocs = bundle.documents.filter { it.ownerType == "TRUCK" && it.ownerRefId == truck.id }
  val avgMileage = FleetCalculations.calculateTruckMileageKmPerL(truckFuels)
  val todayStr = IndianFormatting.todayDateString()

  val totalIncome = truckTrips.filter { it.status != "CANCELLED" }.sumOf { FleetCalculations.calculateTotalTripFreightPaise(it) }
  val totalCost = truckFuels.filter { it.approvalStatus == "APPROVED" }.sumOf { it.amountPaise } +
    truckExpenses.filter { it.approvalStatus == "APPROVED" }.sumOf { it.amountPaise }

  var selectedTab by remember { mutableIntStateOf(0) }
  var showOdoDialog by remember { mutableStateOf(false) }
  var showArchiveDialog by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = truck.regNo,
      onBack = onBack,
      actions = {
        IconButton(onClick = { onNavigate(AppRoutes.truckForm(truck.id)) }) {
          Icon(Icons.Filled.Edit, contentDescription = "Edit Truck")
        }
        IconButton(onClick = { showArchiveDialog = true }) {
          Icon(Icons.Filled.Delete, contentDescription = "Archive Truck", tint = semantic.danger)
        }
      }
    )

    PrimaryTabRow(selectedTabIndex = selectedTab) {
      listOf("Overview", "Trips", "Diesel", "Docs").forEachIndexed { idx, lbl ->
        Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(lbl) })
      }
    }

    LazyColumn(
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize()
    ) {
      if (selectedTab == 0) {
        item {
          Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("${truck.make} ${truck.model} (${truck.capacityMt} MT)", fontWeight = FontWeight.Bold)
                StatusBadge(truck.status, BadgeTone.INFO)
              }
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Current Odometer: ${truck.currentOdometer} km")
                TextButton(onClick = { showOdoDialog = true }) { Text("Correct Odo") }
              }
              Text("Driver: ${driver?.name ?: "Unassigned"}  •  Avg Mileage: ${if (avgMileage > 0) String.format(java.util.Locale.US, "%.2f km/l", avgMileage) else "N/A"}")
            }
          }
        }

        // 6-chip Document Status Strip (S-15)
        item {
          Text("Compliance Documents (6 Core)", style = MaterialTheme.typography.titleMedium)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("RC", "Insurance", "Fitness", "Permit", "PUC", "Road Tax").forEach { docType ->
              val doc = truckDocs.firstOrNull { it.docType.contains(docType, ignoreCase = true) }
              val days = doc?.let { IndianFormatting.daysUntilDate(it.expiryDate, todayStr) }
              val tone = when {
                doc == null -> BadgeTone.NEUTRAL
                days != null && days < 0 -> BadgeTone.DANGER
                days != null && days <= 30 -> BadgeTone.WARNING
                else -> BadgeTone.SUCCESS
              }
              item { StatusBadge(docType, tone, modifier = Modifier.clickable { onNavigate(AppRoutes.DOCUMENTS_HOME) }) }
            }
          }
        }

        item {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.weight(1f)) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text("Total Freight", style = MaterialTheme.typography.labelMedium)
                Text(IndianFormatting.formatInr(totalIncome), fontWeight = FontWeight.Bold, color = semantic.success)
              }
            }
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.weight(1f)) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text("Total Cost", style = MaterialTheme.typography.labelMedium)
                Text(IndianFormatting.formatInr(totalCost), fontWeight = FontWeight.Bold, color = semantic.danger)
              }
            }
          }
        }

        item {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { onNavigate(AppRoutes.tripWizard(truckId = truck.id)) },
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
              modifier = Modifier.weight(1f).height(50.dp)
            ) { Text("Start Trip", fontWeight = FontWeight.Bold) }
            OutlinedButton(
              onClick = { onNavigate(AppRoutes.addExpense(truckId = truck.id)) },
              modifier = Modifier.weight(1f).height(50.dp)
            ) { Text("Add Expense") }
          }
          if (driver != null && driver.mobile.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { PdfAndShareHelper.dialPhone(context, driver.mobile) }, modifier = Modifier.fillMaxWidth()) {
              Icon(Icons.Filled.Call, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Call ${driver.name}")
            }
          }
        }
      } else if (selectedTab == 1) {
        items(truckTrips, key = { it.id }) { t ->
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth().clickable { onNavigate(AppRoutes.tripDetail(t.id)) }) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Column {
                Text("${t.tripNo} • ${t.fromPlace} -> ${t.toPlace}", fontWeight = FontWeight.Bold)
                Text(t.startDate, style = MaterialTheme.typography.bodySmall)
              }
              Text(IndianFormatting.formatInr(FleetCalculations.calculateTotalTripFreightPaise(t)), fontWeight = FontWeight.Bold)
            }
          }
        }
      } else if (selectedTab == 2) {
        items(truckFuels, key = { it.id }) { f ->
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Column {
                Text("${f.litres} L • Odo ${f.odometer} km", fontWeight = FontWeight.Bold)
                Text(f.fuelDate, style = MaterialTheme.typography.bodySmall)
              }
              Text(IndianFormatting.formatInr(f.amountPaise), fontWeight = FontWeight.Bold)
            }
          }
        }
      } else {
        item {
          Button(onClick = { onNavigate(AppRoutes.DOCUMENTS_HOME) }, modifier = Modifier.fillMaxWidth()) {
            Text("+ Add / Renew Document in Vault")
          }
        }
        items(truckDocs, key = { it.id }) { doc ->
          val days = IndianFormatting.daysUntilDate(doc.expiryDate, todayStr) ?: 0
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Column {
                Text("${doc.docType} (${doc.docNo})", fontWeight = FontWeight.Bold)
                Text("Expires: ${doc.expiryDate}", style = MaterialTheme.typography.bodySmall)
              }
              StatusBadge(if (days < 0) "EXPIRED" else "${days}d left", if (days < 0) BadgeTone.DANGER else if (days <= 30) BadgeTone.WARNING else BadgeTone.SUCCESS)
            }
          }
        }
      }
    }
  }

  if (showOdoDialog) {
    var odoVal by remember { mutableStateOf(truck.currentOdometer.toString()) }
    var reason by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showOdoDialog = false },
      title = { Text("Odometer Correction (S-25)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = odoVal, onValueChange = { odoVal = it.filter(Char::isDigit) }, label = { Text("New Reading (km) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
          OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Mandatory Reason *") }, singleLine = true)
        }
      },
      dismissButton = { TextButton(onClick = { showOdoDialog = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          val v = odoVal.toLongOrNull()
          if (v != null && reason.isNotBlank()) {
            onCorrectOdometer(truck.id, v, reason)
            showOdoDialog = false
          }
        }) { Text("Update") }
      }
    )
  }

  if (showArchiveDialog) {
    ConfirmDeleteArchiveDialog(
      title = "Archive ${truck.regNo}?",
      body = if (truckTrips.isNotEmpty()) "This truck has linked trips so it will be archived (hidden from active fleet, keeping past P&L accurate)." else "Archive this truck from your active fleet?",
      confirmLabel = "Archive",
      cancelLabel = "Cancel",
      onConfirm = { showArchiveDialog = false; onArchiveTruck(truck) },
      onDismiss = { showArchiveDialog = false }
    )
  }
}
