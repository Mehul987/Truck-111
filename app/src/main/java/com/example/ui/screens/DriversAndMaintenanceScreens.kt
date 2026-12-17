package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.model.Driver
import com.example.model.MaintenanceRecord
import com.example.model.ServiceSchedule
import com.example.model.TyreRecord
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

@Composable
fun DriversListPane(
  bundle: FleetDataBundle,
  language: AppLanguage,
  onNavigate: (String) -> Unit
) {
  val context = LocalContext.current
  val strings = Localization.strings(language)
  val semantic = LocalSemanticColors.current
  var query by remember { mutableStateOf("") }
  val todayStr = IndianFormatting.todayDateString()

  val filtered = remember(bundle.drivers, query) {
    bundle.drivers.filter { d ->
      query.isBlank() || d.name.contains(query, true) || d.mobile.contains(query, true) || d.licenceNo.contains(query, true)
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    SearchHeaderBar(query, { query = it }, "Search driver name, mobile, licence...", modifier = Modifier.padding(16.dp))
    if (filtered.isEmpty()) {
      EmptyStateCard(strings.emptyDrivers, strings.addDriver, { onNavigate(AppRoutes.driverForm()) }, modifier = Modifier.padding(16.dp))
    } else {
      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(filtered, key = { it.id }) { drv ->
          val trk = bundle.trucks.firstOrNull { it.id == drv.assignedTruckId }
          val advBal = FleetCalculations.calculateDriverAdvanceBalancePaise(drv, bundle.driverLedger)
          val licDays = IndianFormatting.daysUntilDate(drv.licenceExpiry, todayStr)
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().clickable { onNavigate(AppRoutes.driverDetail(drv.id)) }.testTag("driver_card_${drv.name}")
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer)
              ) { Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(drv.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${trk?.regNo ?: "Unassigned"} • ${drv.mobile}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                  StatusBadge(drv.status, if (drv.status == "ACTIVE") BadgeTone.SUCCESS else BadgeTone.INFO)
                  if (advBal > 0L) StatusBadge("Adv ${IndianFormatting.formatInr(advBal)}", BadgeTone.DANGER)
                  if (licDays != null && licDays <= 30) {
                    StatusBadge(if (licDays < 0) "LIC EXPIRED" else "Lic ${licDays}d", if (licDays < 0) BadgeTone.DANGER else BadgeTone.WARNING)
                  }
                }
              }
              IconButton(onClick = { PdfAndShareHelper.dialPhone(context, drv.mobile) }) {
                Icon(Icons.Filled.Call, contentDescription = "Call Driver", tint = MaterialTheme.colorScheme.primary)
              }
              IconButton(onClick = { PdfAndShareHelper.openWhatsAppMessage(context, drv.mobile, "Namaste ${drv.name}") }) {
                Icon(Icons.Filled.Chat, contentDescription = "WhatsApp Driver", tint = semantic.success)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun DriverFormScreen(
  bundle: FleetDataBundle,
  editDriverId: String,
  isSaving: Boolean,
  onSaveDriver: (Driver, (String) -> Unit) -> Unit,
  onBack: () -> Unit
) {
  val existing = remember(editDriverId) { bundle.drivers.firstOrNull { it.id == editDriverId } }
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var mobile by remember { mutableStateOf(existing?.mobile ?: "") }
  var city by remember { mutableStateOf(existing?.city ?: "") }
  var aadhaar4 by remember { mutableStateOf(existing?.aadhaarLast4 ?: "") }
  var emergencyPhone by remember { mutableStateOf(existing?.emergencyContactPhone ?: "") }
  var licenceNo by remember { mutableStateOf(existing?.licenceNo ?: "") }
  var licenceClass by remember { mutableStateOf(existing?.licenceClass ?: "HMV") }
  var licenceExpiry by remember { mutableStateOf(existing?.licenceExpiry ?: "31-12-2027") }
  var joiningDate by remember { mutableStateOf(existing?.joiningDate ?: IndianFormatting.todayDateString()) }
  var payType by remember { mutableStateOf(existing?.payType ?: "MONTHLY") }
  var payRateText by remember { mutableStateOf(existing?.payRatePaise?.takeIf { it > 0 }?.let { IndianFormatting.paiseToPlainRupeesString(it) } ?: "18000") }
  var battaText by remember { mutableStateOf(existing?.battaPerDayPaise?.takeIf { it > 0 }?.let { IndianFormatting.paiseToPlainRupeesString(it) } ?: "400") }
  var openingAdvText by remember { mutableStateOf(existing?.openingAdvancePaise?.takeIf { it > 0 }?.let { IndianFormatting.paiseToPlainRupeesString(it) } ?: "") }
  var assignedTruckId by remember { mutableStateOf(existing?.assignedTruckId ?: "") }
  var err by remember { mutableStateOf<String?>(null) }

  Column(modifier = Modifier.fillMaxSize()) {
    FleetTopAppBar(if (existing == null) "Add Driver (S-28)" else "Edit Driver", onBack = onBack)
    if (err != null) ErrorBanner(err!!, onDismiss = { err = null }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
      RequiredFieldLabel("Full Name")
      OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().testTag("driver_name_input"))
      RequiredFieldLabel("Mobile Number")
      OutlinedTextField(value = mobile, onValueChange = { mobile = it.filter(Char::isDigit).take(10) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().testTag("driver_mobile_input"))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Village / City") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
        OutlinedTextField(value = aadhaar4, onValueChange = { aadhaar4 = it.filter(Char::isDigit).take(4) }, label = { Text("Aadhaar Last 4") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
      }
      OutlinedTextField(value = emergencyPhone, onValueChange = { emergencyPhone = it.filter(Char::isDigit).take(10) }, label = { Text("Emergency Contact Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
      RequiredFieldLabel("Licence Number")
      OutlinedTextField(value = licenceNo, onValueChange = { licenceNo = it.uppercase() }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("LMV", "HMV", "HGMV", "HPMV").forEach { cls ->
          FilterChip(selected = licenceClass == cls, onClick = { licenceClass = cls }, label = { Text(cls) })
        }
      }
      DatePickerField("Licence Expiry Date", licenceExpiry, { licenceExpiry = it }, required = true)
      DatePickerField("Joining Date", joiningDate, { joiningDate = it })

      RequiredFieldLabel("Pay Type")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("MONTHLY" to "Monthly Fixed", "PER_TRIP" to "Per Trip", "PER_KM" to "Per Km", "DAILY" to "Daily").forEach { (k, lbl) ->
          item { FilterChip(selected = payType == k, onClick = { payType = k }, label = { Text(lbl) }) }
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RupeeTextField("Pay Rate *", payRateText, { payRateText = it }, required = true, modifier = Modifier.weight(1f))
        RupeeTextField("Batta / Day", battaText, { battaText = it }, modifier = Modifier.weight(1f))
      }
      RupeeTextField("Opening Advance Balance", openingAdvText, { openingAdvText = it })

      Text("Assign Default Truck", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { FilterChip(selected = assignedTruckId.isBlank(), onClick = { assignedTruckId = "" }, label = { Text("None") }) }
        items(bundle.trucks) { trk ->
          FilterChip(selected = assignedTruckId == trk.id, onClick = { assignedTruckId = trk.id }, label = { Text(trk.regNo) })
        }
      }
    }

    Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
      Button(
        enabled = !isSaving,
        onClick = {
          val dup = bundle.drivers.any { it.id != existing?.id && it.mobile == mobile }
          err = when {
            name.trim().length < 2 -> "Enter driver name (min 2 chars)."
            !IndianFormatting.isValidMobile(mobile) -> "Enter valid 10-digit mobile number."
            dup -> "This mobile number is already used by another driver."
            else -> null
          }
          if (err == null) {
            val payload = (existing ?: Driver()).copy(
              name = name.trim(),
              mobile = mobile,
              city = city.trim(),
              aadhaarLast4 = aadhaar4,
              emergencyContactPhone = emergencyPhone,
              licenceNo = licenceNo.ifBlank { "PENDING" },
              licenceClass = licenceClass,
              licenceExpiry = licenceExpiry,
              joiningDate = joiningDate,
              payType = payType,
              payRatePaise = IndianFormatting.rupeesToPaise(payRateText),
              battaPerDayPaise = IndianFormatting.rupeesToPaise(battaText),
              openingAdvancePaise = IndianFormatting.rupeesToPaise(openingAdvText),
              assignedTruckId = assignedTruckId
            )
            onSaveDriver(payload) { onBack() }
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
        modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp).testTag("save_driver_button")
      ) {
        if (isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        else Text("Save Driver", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverDetailScreen(
  bundle: FleetDataBundle,
  driverId: String,
  onMarkAttendance: (String, String, String) -> Unit,
  onAssignTruck: (String, String) -> Unit,
  onNavigate: (String) -> Unit,
  onBack: () -> Unit
) {
  val semantic = LocalSemanticColors.current
  val driver = bundle.drivers.firstOrNull { it.id == driverId }
  if (driver == null) {
    Column(Modifier.fillMaxSize()) {
      FleetTopAppBar("Driver Profile", onBack = onBack)
      EmptyStateCard("Driver not found", "Back", onBack, modifier = Modifier.padding(16.dp))
    }
    return
  }

  val truck = bundle.trucks.firstOrNull { it.id == driver.assignedTruckId }
  val ledgerEntries = bundle.driverLedger.filter { it.driverId == driver.id }
  val advBalance = FleetCalculations.calculateDriverAdvanceBalancePaise(driver, bundle.driverLedger)
  val driverTrips = bundle.trips.filter { it.driverId == driver.id }
  val perfScore = FleetCalculations.calculateDriverPerformanceScore(
    shortageFreeRatio = if (driverTrips.isEmpty()) 1.0 else driverTrips.count { it.shortagePaise == 0L }.toDouble() / driverTrips.size
  )
  val todayStr = IndianFormatting.todayDateString()
  val todayAtt = bundle.attendance.firstOrNull { it.personId == driver.id && it.attDate == todayStr }?.status ?: "PRESENT"

  var selectedTab by remember { mutableIntStateOf(0) }
  var showAssignDialog by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = driver.name,
      onBack = onBack,
      actions = {
        IconButton(onClick = { onNavigate(AppRoutes.driverForm(driver.id)) }) {
          Icon(Icons.Filled.Edit, contentDescription = "Edit Driver")
        }
      }
    )

    PrimaryTabRow(selectedTabIndex = selectedTab) {
      listOf("Profile", "Ledger", "Attendance").forEachIndexed { idx, lbl ->
        Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(lbl) })
      }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
      if (selectedTab == 0) {
        item {
          Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("${driver.mobile} • ${driver.licenceNo}", fontWeight = FontWeight.Bold)
                StatusBadge(driver.status, BadgeTone.INFO)
              }
              Text("Assigned Truck: ${truck?.regNo ?: "None"}  •  Pay: ${driver.payType} (${IndianFormatting.formatInr(driver.payRatePaise)})")
              Text("Advance Balance: ${IndianFormatting.formatInr(advBalance)}", fontWeight = FontWeight.Bold, color = if (advBalance > 0) semantic.danger else semantic.success)
              Text("Performance Score: $perfScore / 100", fontWeight = FontWeight.SemiBold)
              LinearProgressIndicator(progress = { perfScore / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
            }
          }
        }
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { onNavigate(AppRoutes.giveAdvance(driver.id)) },
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
              modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("Give Advance", fontWeight = FontWeight.Bold) }
            OutlinedButton(onClick = { showAssignDialog = true }, modifier = Modifier.weight(1f).height(48.dp)) {
              Text("Assign Truck")
            }
          }
          Spacer(Modifier.height(8.dp))
          OutlinedButton(onClick = { onNavigate(AppRoutes.PAYROLL_HOME) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("Generate / Pay Salary (S-110)")
          }
        }
      } else if (selectedTab == 1) {
        items(ledgerEntries, key = { it.id }) { entry ->
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Column {
                Text("${entry.entryType} • ${entry.entryDate}", fontWeight = FontWeight.Bold)
                Text(entry.notes, style = MaterialTheme.typography.bodySmall)
              }
              Text(IndianFormatting.formatInr(entry.amountPaise), fontWeight = FontWeight.Bold, color = if (entry.entryType == "RECOVERY") semantic.success else semantic.danger)
            }
          }
        }
      } else {
        item {
          Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text("Today's Attendance ($todayStr): $todayAtt", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("PRESENT", "HALF", "ABSENT", "ON_TRIP").forEach { st ->
                  FilterChip(
                    selected = todayAtt == st,
                    onClick = { onMarkAttendance(driver.id, todayStr, st) },
                    label = { Text(st.replace("_", " ")) }
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAssignDialog) {
    AlertDialog(
      onDismissRequest = { showAssignDialog = false },
      title = { Text("Assign Truck (S-34)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          bundle.trucks.forEach { t ->
            OutlinedButton(
              onClick = { onAssignTruck(driver.id, t.id); showAssignDialog = false },
              modifier = Modifier.fillMaxWidth()
            ) { Text("${t.regNo} (${t.status})") }
          }
        }
      },
      confirmButton = {},
      dismissButton = { TextButton(onClick = { showAssignDialog = false }) { Text("Cancel") } }
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceHubScreen(
  bundle: FleetDataBundle,
  onAddMaintenance: (MaintenanceRecord) -> Unit,
  onMarkBackOnRoad: (String, String) -> Unit,
  onSaveTyre: (TyreRecord) -> Unit,
  onUpdateTyre: (String, String, Long) -> Unit,
  onSaveSchedule: (ServiceSchedule) -> Unit,
  onBack: () -> Unit
) {
  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Maintenance & Tyres (S-69)", onBack = onBack)
    MaintenanceHubFull(bundle, onAddMaintenance, onMarkBackOnRoad, onSaveTyre, onUpdateTyre, onSaveSchedule)
  }
}

@Composable
fun MaintenanceHubContent(bundle: FleetDataBundle, onNavigate: (String) -> Unit) {
  LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    item {
      Button(onClick = { onNavigate(AppRoutes.MAINTENANCE_HOME) }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
        Icon(Icons.Filled.Build, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Open Full Maintenance, Tyres & Schedules")
      }
    }
    items(bundle.maintenance, key = { it.id }) { m ->
      val trk = bundle.trucks.firstOrNull { it.id == m.truckId }
      Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
          Column {
            Text("${trk?.regNo ?: "-"} • ${m.serviceType}", fontWeight = FontWeight.Bold)
            Text("${m.serviceDate} • Odo: ${m.odometer} km", style = MaterialTheme.typography.bodySmall)
          }
          Text(IndianFormatting.formatInr(m.totalAmountPaise), fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceHubFull(
  bundle: FleetDataBundle,
  onAddMaintenance: (MaintenanceRecord) -> Unit,
  onMarkBackOnRoad: (String, String) -> Unit,
  onSaveTyre: (TyreRecord) -> Unit,
  onUpdateTyre: (String, String, Long) -> Unit,
  onSaveSchedule: (ServiceSchedule) -> Unit
) {
  var tab by remember { mutableIntStateOf(0) } // 0=Repairs, 1=Tyres, 2=Schedules
  var showAddRepair by remember { mutableStateOf(false) }
  var showAddTyre by remember { mutableStateOf(false) }
  var showAddSchedule by remember { mutableStateOf(false) }

  Column(Modifier.fillMaxSize()) {
    PrimaryTabRow(selectedTabIndex = tab) {
      Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Repairs (${bundle.maintenance.size})") })
      Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Tyres (${bundle.tyres.size})") })
      Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Schedules") })
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
      when (tab) {
        0 -> {
          item {
            Button(onClick = { showAddRepair = true }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
              Text("+ Add Service / Repair (S-70)")
            }
          }
          items(bundle.maintenance, key = { it.id }) { m ->
            val trk = bundle.trucks.firstOrNull { it.id == m.truckId }
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                  Text("${trk?.regNo ?: "-"} • ${m.serviceType}", fontWeight = FontWeight.Bold)
                  Text(IndianFormatting.formatInr(m.totalAmountPaise), fontWeight = FontWeight.Bold)
                }
                Text("${m.serviceDate} • ${m.partsSummary} • ${m.paymentStatus}", style = MaterialTheme.typography.bodySmall)
                if (m.inWorkshop) {
                  OutlinedButton(onClick = { onMarkBackOnRoad(m.id, m.truckId) }) { Text("Mark Truck Back on Road (S-72)") }
                }
              }
            }
          }
        }
        1 -> {
          item {
            Button(onClick = { showAddTyre = true }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
              Text("+ Fit / Add Tyre (S-76)")
            }
          }
          items(bundle.tyres, key = { it.id }) { ty ->
            val trk = bundle.trucks.firstOrNull { it.id == ty.truckId }
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                  Text("${ty.serialNo} (${ty.brand})", fontWeight = FontWeight.Bold)
                  StatusBadge(ty.status, if (ty.status == "RUNNING") BadgeTone.SUCCESS else BadgeTone.WARNING)
                }
                Text("${trk?.regNo ?: "-"} • ${ty.position} • Retreads: ${ty.retreadCount} • ${IndianFormatting.formatInr(ty.costPaise)}")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  TextButton(onClick = { onUpdateTyre(ty.id, "RETREADING", ty.retreadCount + 1) }) { Text("Retread (+1)") }
                  TextButton(onClick = { onUpdateTyre(ty.id, "SCRAPPED", ty.retreadCount) }) { Text("Scrap") }
                }
              }
            }
          }
        }
        else -> {
          item {
            Button(onClick = { showAddSchedule = true }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
              Text("+ Add Recurring Service Schedule (S-77)")
            }
          }
          items(bundle.serviceSchedules, key = { it.id }) { s ->
            val trk = bundle.trucks.firstOrNull { it.id == s.truckId }
            val nextKm = s.lastDoneKm + s.intervalKm
            val remainingKm = nextKm - (trk?.currentOdometer ?: 0L)
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
                Column {
                  Text("${trk?.regNo ?: "-"} • ${s.item}", fontWeight = FontWeight.Bold)
                  Text("Every ${s.intervalKm} km • Next at $nextKm km", style = MaterialTheme.typography.bodySmall)
                }
                StatusBadge(if (remainingKm <= 0) "OVERDUE" else "$remainingKm km left", if (remainingKm <= 0) BadgeTone.DANGER else BadgeTone.SUCCESS)
              }
            }
          }
        }
      }
    }
  }

  if (showAddRepair) {
    var truckId by remember { mutableStateOf(bundle.trucks.firstOrNull()?.id.orEmpty()) }
    var serviceType by remember { mutableStateOf("Regular service") }
    var partsSummary by remember { mutableStateOf("") }
    var partsRs by remember { mutableStateOf("") }
    var labourRs by remember { mutableStateOf("") }
    var inWorkshop by remember { mutableStateOf(false) }
    var payStatus by remember { mutableStateOf("Paid") }
    AlertDialog(
      onDismissRequest = { showAddRepair = false },
      title = { Text("Add Service / Repair", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(bundle.trucks) { t -> FilterChip(selected = truckId == t.id, onClick = { truckId = t.id }, label = { Text(t.regNo) }) }
          }
          OutlinedTextField(value = serviceType, onValueChange = { serviceType = it }, label = { Text("Service Type *") }, singleLine = true)
          OutlinedTextField(value = partsSummary, onValueChange = { partsSummary = it }, label = { Text("Parts Used Summary") }, singleLine = true)
          RupeeTextField("Parts Amount", partsRs, { partsRs = it })
          RupeeTextField("Labour Amount", labourRs, { labourRs = it })
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = inWorkshop, onCheckedChange = { inWorkshop = it })
            Text("Mark truck In Workshop")
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = payStatus == "Paid", onClick = { payStatus = "Paid" }, label = { Text("Paid") })
            FilterChip(selected = payStatus == "Credit", onClick = { payStatus = "Credit" }, label = { Text("Credit") })
          }
        }
      },
      dismissButton = { TextButton(onClick = { showAddRepair = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          val p = IndianFormatting.rupeesToPaise(partsRs)
          val l = IndianFormatting.rupeesToPaise(labourRs)
          if (truckId.isNotBlank() && (p + l) > 0L) {
            val trk = bundle.trucks.firstOrNull { it.id == truckId }
            onAddMaintenance(
              MaintenanceRecord(
                truckId = truckId,
                serviceType = serviceType,
                serviceDate = IndianFormatting.todayDateString(),
                odometer = trk?.currentOdometer ?: 0L,
                partsSummary = partsSummary,
                partsAmountPaise = p,
                labourAmountPaise = l,
                totalAmountPaise = p + l,
                paymentStatus = payStatus,
                inWorkshop = inWorkshop,
                workshopFrom = if (inWorkshop) IndianFormatting.todayDateString() else ""
              )
            )
            showAddRepair = false
          }
        }) { Text("Save") }
      }
    )
  }

  if (showAddTyre) {
    var truckId by remember { mutableStateOf(bundle.trucks.firstOrNull()?.id.orEmpty()) }
    var serial by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("MRF") }
    var position by remember { mutableStateOf("Front-Left") }
    var costRs by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showAddTyre = false },
      title = { Text("Fit / Add Tyre", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(bundle.trucks) { t -> FilterChip(selected = truckId == t.id, onClick = { truckId = t.id }, label = { Text(t.regNo) }) }
          }
          OutlinedTextField(value = serial, onValueChange = { serial = it }, label = { Text("Serial No *") }, singleLine = true)
          OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand") }, singleLine = true)
          OutlinedTextField(value = position, onValueChange = { position = it }, label = { Text("Position (e.g. Rear-Outer-3)") }, singleLine = true)
          RupeeTextField("Cost", costRs, { costRs = it })
        }
      },
      dismissButton = { TextButton(onClick = { showAddTyre = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          if (truckId.isNotBlank() && serial.isNotBlank()) {
            val trk = bundle.trucks.firstOrNull { it.id == truckId }
            onSaveTyre(
              TyreRecord(
                truckId = truckId,
                serialNo = serial.trim(),
                brand = brand.trim(),
                position = position.trim(),
                fittedDate = IndianFormatting.todayDateString(),
                fittedOdometer = trk?.currentOdometer ?: 0L,
                costPaise = IndianFormatting.rupeesToPaise(costRs)
              )
            )
            showAddTyre = false
          }
        }) { Text("Save Tyre") }
      }
    )
  }

  if (showAddSchedule) {
    var truckId by remember { mutableStateOf(bundle.trucks.firstOrNull()?.id.orEmpty()) }
    var item by remember { mutableStateOf("Engine Oil Change") }
    var intervalKm by remember { mutableStateOf("15000") }
    AlertDialog(
      onDismissRequest = { showAddSchedule = false },
      title = { Text("Add Service Schedule", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(bundle.trucks) { t -> FilterChip(selected = truckId == t.id, onClick = { truckId = t.id }, label = { Text(t.regNo) }) }
          }
          OutlinedTextField(value = item, onValueChange = { item = it }, label = { Text("Service Item *") }, singleLine = true)
          OutlinedTextField(value = intervalKm, onValueChange = { intervalKm = it.filter(Char::isDigit) }, label = { Text("Interval (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        }
      },
      dismissButton = { TextButton(onClick = { showAddSchedule = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          if (truckId.isNotBlank() && item.isNotBlank()) {
            val trk = bundle.trucks.firstOrNull { it.id == truckId }
            onSaveSchedule(
              ServiceSchedule(
                truckId = truckId,
                item = item.trim(),
                intervalKm = intervalKm.toLongOrNull() ?: 15000L,
                lastDoneKm = trk?.currentOdometer ?: 0L,
                lastDoneDate = IndianFormatting.todayDateString()
              )
            )
            showAddSchedule = false
          }
        }) { Text("Save") }
      }
    )
  }
}
