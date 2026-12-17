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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddRoad
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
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
import com.example.model.Customer
import com.example.model.Trip
import com.example.model.TripStop
import com.example.ui.components.BadgeTone
import com.example.ui.components.DatePickerField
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
fun TripListScreen(
  bundle: FleetDataBundle,
  language: AppLanguage,
  onNavigate: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val strings = Localization.strings(language)
  val semantic = LocalSemanticColors.current
  val tabs = listOf("BOOKED", "RUNNING", "DELIVERED", "CLOSED", "CANCELLED")
  var selectedTab by remember { mutableIntStateOf(1) } // Running default
  var searchQuery by remember { mutableStateOf("") }
  var paymentFilter by remember { mutableStateOf("ALL") } // ALL, UNPAID, PAID

  val filteredTrips = remember(bundle.trips, selectedTab, searchQuery, paymentFilter, bundle.trucks, bundle.customers, bundle.drivers) {
    val status = tabs[selectedTab]
    bundle.trips.filter { t ->
      t.status == status &&
        (searchQuery.isBlank() ||
          t.tripNo.contains(searchQuery, true) ||
          t.fromPlace.contains(searchQuery, true) ||
          t.toPlace.contains(searchQuery, true) ||
          (bundle.trucks.firstOrNull { it.id == t.truckId }?.regNo?.contains(searchQuery, true) == true) ||
          (bundle.customers.firstOrNull { it.id == t.customerId }?.name?.contains(searchQuery, true) == true) ||
          (bundle.drivers.firstOrNull { it.id == t.driverId }?.name?.contains(searchQuery, true) == true))
    }.filter { t ->
      if (paymentFilter == "ALL") true
      else {
        val summary = FleetCalculations.summarizeTrip(
          t,
          bundle.trucks.firstOrNull { it.id == t.truckId },
          bundle.drivers.firstOrNull { it.id == t.driverId },
          bundle.fuelEntries,
          bundle.expenses,
          bundle.payments
        )
        if (paymentFilter == "PAID") summary.balanceDuePaise <= 0L else summary.balanceDuePaise > 0L
      }
    }
  }

  Column(modifier = modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = "${strings.tabTrips} (${bundle.trips.size})",
      actions = {
        TextButton(
          onClick = { onNavigate(AppRoutes.tripWizard()) },
          modifier = Modifier.testTag("trips_header_new_btn")
        ) {
          Text("+ ${strings.newTrip}", fontWeight = FontWeight.Bold)
        }
      },
      helpTip = "Track booked, running, delivered and closed trips. Tap any trip to add expenses, POD, or settle profit."
    )

    PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
      tabs.forEachIndexed { idx, label ->
        val count = bundle.trips.count { it.status == label }
        Tab(
          selected = selectedTab == idx,
          onClick = { selectedTab = idx },
          text = { Text("${label.lowercase().replaceFirstChar { it.uppercase() }} ($count)") }
        )
      }
    }

    Column(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
      SearchHeaderBar(
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        placeholder = "Search trip no, route, truck, party..."
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("ALL" to "All Payments", "UNPAID" to "Balance Due", "PAID" to "Fully Paid").forEach { (key, lbl) ->
          item {
            FilterChip(
              selected = paymentFilter == key,
              onClick = { paymentFilter = key },
              label = { Text(lbl) }
            )
          }
        }
      }
    }

    if (filteredTrips.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        EmptyStateCard(
          message = strings.emptyTrips,
          actionLabel = strings.newTrip,
          onAction = { onNavigate(AppRoutes.tripWizard()) }
        )
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
      ) {
        items(filteredTrips, key = { it.id }) { trip ->
          val trk = bundle.trucks.firstOrNull { it.id == trip.truckId }
          val drv = bundle.drivers.firstOrNull { it.id == trip.driverId }
          val cust = bundle.customers.firstOrNull { it.id == trip.customerId }
          val summary = FleetCalculations.summarizeTrip(
            trip, trk, drv, bundle.fuelEntries, bundle.expenses, bundle.payments, bundle.documents,
            bundle.activeBusiness?.commissionAsDeduction ?: false
          )
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onNavigate(AppRoutes.tripDetail(trip.id)) }
              .testTag("trip_card_${trip.tripNo}")
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("${trip.tripNo}  •  ${trip.startDate}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                StatusBadge(
                  text = if (summary.balanceDuePaise <= 0L) "PAID" else "DUE ${IndianFormatting.formatInr(summary.balanceDuePaise)}",
                  tone = if (summary.balanceDuePaise <= 0L) BadgeTone.SUCCESS else BadgeTone.WARNING
                )
              }
              Text("${trip.fromPlace}  ->  ${trip.toPlace}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                "${trk?.regNo ?: "-"}  •  ${drv?.name ?: "-"}  •  ${cust?.name ?: "-"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                  Text("Freight: ${IndianFormatting.formatInr(summary.totalFreightPaise)}", fontWeight = FontWeight.SemiBold)
                  Text(
                    "Cash Profit: ${IndianFormatting.formatInr(summary.cashProfitPaise)}",
                    color = if (summary.cashProfitPaise >= 0) semantic.success else semantic.danger,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  if (drv != null && drv.mobile.isNotBlank()) {
                    IconButton(onClick = { PdfAndShareHelper.dialPhone(context, drv.mobile) }) {
                      Icon(Icons.Filled.Call, contentDescription = "Call Driver", tint = MaterialTheme.colorScheme.primary)
                    }
                  }
                  if (trip.status == "RUNNING" || trip.status == "DELIVERED") {
                    IconButton(onClick = { onNavigate(AppRoutes.addExpense(tripId = trip.id, truckId = trip.truckId)) }) {
                      Icon(Icons.Filled.Receipt, contentDescription = "Add Expense", tint = MaterialTheme.colorScheme.secondary)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripWizardScreen(
  bundle: FleetDataBundle,
  initialTruckId: String,
  initialCustomerId: String,
  initialBookingId: String,
  initialParentTripId: String,
  isSaving: Boolean,
  onQuickCreateCustomer: (Customer, (String) -> Unit) -> Unit,
  onCreateTrip: (Trip, Boolean, (String) -> Unit) -> Unit,
  onBack: () -> Unit
) {
  val semantic = LocalSemanticColors.current
  val linkedBooking = remember(initialBookingId) { bundle.bookings.firstOrNull { it.id == initialBookingId } }
  val initialTruck = remember(initialTruckId) { bundle.trucks.firstOrNull { it.id == initialTruckId } }

  var step by remember { mutableIntStateOf(0) } // 0..4 (S-38..S-42)
  var errorMsg by remember { mutableStateOf<String?>(null) }

  // Step 1: Customer & Route (S-38)
  var customerId by remember { mutableStateOf(initialCustomerId.ifBlank { linkedBooking?.customerId.orEmpty() }) }
  var fromPlace by remember { mutableStateOf(linkedBooking?.fromPlace ?: "") }
  var toPlace by remember { mutableStateOf(linkedBooking?.toPlace ?: "") }
  var viaStops by remember { mutableStateOf<List<TripStop>>(emptyList()) }
  var newStopPlace by remember { mutableStateOf("") }
  var distanceKm by remember { mutableStateOf("") }
  var startDate by remember { mutableStateOf(IndianFormatting.todayDateString()) }
  var expectedDelivery by remember { mutableStateOf(IndianFormatting.formatMillisToDate(System.currentTimeMillis() + 3 * 86400_000L)) }
  var showQuickCustomerDialog by remember { mutableStateOf(false) }

  // Step 2: Truck & Driver (S-39)
  var truckId by remember { mutableStateOf(initialTruckId) }
  var driverId by remember { mutableStateOf(initialTruck?.defaultDriverId.orEmpty()) }
  var helperName by remember { mutableStateOf("") }
  var startOdometer by remember { mutableStateOf(initialTruck?.currentOdometer?.toString().orEmpty()) }

  // Step 3: Load Details (S-40)
  var material by remember { mutableStateOf(linkedBooking?.material ?: "Tiles") }
  var weightMt by remember { mutableStateOf(linkedBooking?.weightMt?.takeIf { it > 0 }?.toString() ?: "18") }
  var packages by remember { mutableStateOf("") }
  var consignorName by remember { mutableStateOf("") }
  var consigneeName by remember { mutableStateOf("") }
  var ewayBillNo by remember { mutableStateOf("") }
  var loadingPhotoUri by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }

  // Step 4: Freight & Advance (S-41)
  var freightType by remember { mutableStateOf("FIXED") }
  var freightRateText by remember {
    mutableStateOf(
      linkedBooking?.quotedFreightPaise?.takeIf { it > 0 }?.let { IndianFormatting.paiseToPlainRupeesString(it) } ?: ""
    )
  }
  var freightQtyText by remember { mutableStateOf("1") }
  var loadingChargeText by remember { mutableStateOf("") }
  var unloadingChargeText by remember { mutableStateOf("") }
  var otherChargeText by remember { mutableStateOf("") }
  var commissionType by remember { mutableStateOf("FIXED") }
  var commissionValueText by remember { mutableStateOf("") }
  var agentName by remember { mutableStateOf("") }
  var customerAdvanceText by remember { mutableStateOf("") }
  var driverCashText by remember { mutableStateOf("") }
  var battaPerDayText by remember { mutableStateOf("") }
  var tdsPercentText by remember { mutableStateOf("") }

  // Step 5: Review (S-42)
  var generateBilty by remember { mutableStateOf(true) }

  val selectedCustomer = bundle.customers.firstOrNull { it.id == customerId }
  val selectedTruck = bundle.trucks.firstOrNull { it.id == truckId }
  val selectedDriver = bundle.drivers.firstOrNull { it.id == driverId }

  val ratePaise = IndianFormatting.rupeesToPaise(freightRateText)
  val qtyVal = when (freightType) {
    "PER_MT" -> weightMt.toDoubleOrNull() ?: (freightQtyText.toDoubleOrNull() ?: 1.0)
    "PER_KM" -> distanceKm.toDoubleOrNull() ?: (freightQtyText.toDoubleOrNull() ?: 1.0)
    else -> 1.0
  }
  val baseFreightPaise = FleetCalculations.calculateFreightAmountPaise(freightType, ratePaise, qtyVal)
  val extraPaise = IndianFormatting.rupeesToPaise(loadingChargeText) +
    IndianFormatting.rupeesToPaise(unloadingChargeText) +
    IndianFormatting.rupeesToPaise(otherChargeText)
  val advancePaise = IndianFormatting.rupeesToPaise(customerAdvanceText)
  val previewBalanceDue = (baseFreightPaise + extraPaise - advancePaise).coerceAtLeast(0L)

  fun buildTripObject(status: String): Trip {
    val tripNo = "T-${IndianFormatting.todayDateString().takeLast(4)}-${(1000..9999).random()}"
    return Trip(
      tripNo = tripNo,
      bookingId = initialBookingId,
      customerId = customerId,
      truckId = truckId,
      driverId = driverId,
      helperName = helperName.trim(),
      fromPlace = fromPlace.trim(),
      toPlace = toPlace.trim(),
      stops = viaStops,
      distanceKm = distanceKm.toLongOrNull() ?: 0L,
      startDate = startDate,
      expectedDeliveryDate = expectedDelivery,
      startOdometer = startOdometer.toLongOrNull() ?: 0L,
      material = material.ifBlank { "General Goods" },
      weightMt = weightMt.toDoubleOrNull() ?: 0.0,
      packages = packages.toLongOrNull() ?: 0L,
      consignorName = consignorName.ifBlank { selectedCustomer?.name.orEmpty() },
      consigneeName = consigneeName,
      ewayBillNo = ewayBillNo.trim(),
      loadingPhotoUri = loadingPhotoUri,
      freightType = freightType,
      freightRatePaise = ratePaise,
      freightQty = qtyVal,
      freightAmountPaise = baseFreightPaise,
      loadingChargePaise = IndianFormatting.rupeesToPaise(loadingChargeText),
      unloadingChargePaise = IndianFormatting.rupeesToPaise(unloadingChargeText),
      otherChargePaise = IndianFormatting.rupeesToPaise(otherChargeText),
      commissionType = commissionType,
      commissionValue = commissionValueText.toDoubleOrNull() ?: 0.0,
      agentName = agentName.trim(),
      customerAdvancePaise = advancePaise,
      driverCashGivenPaise = IndianFormatting.rupeesToPaise(driverCashText),
      driverBattaPerDayPaise = IndianFormatting.rupeesToPaise(battaPerDayText),
      tdsPercent = tdsPercentText.toDoubleOrNull() ?: 0.0,
      status = status,
      currentStage = if (status == "RUNNING") "LOADING" else "BOOKED",
      parentTripId = initialParentTripId,
      notes = notes.trim()
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = "New Trip • Step ${step + 1}/5",
      onBack = { if (step > 0) step-- else onBack() },
      helpTip = "Follow the 5 quick steps to dispatch a trip, allocate freight and advance, and generate a Bilty/LR."
    )

    // Step indicator dots
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
      modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) {
      repeat(5) { idx ->
        Box(
          modifier = Modifier
            .size(if (idx == step) 12.dp else 8.dp)
            .clip(CircleShape)
            .background(if (idx <= step) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline)
        )
      }
    }

    if (errorMsg != null) {
      ErrorBanner(
        message = errorMsg!!,
        onDismiss = { errorMsg = null },
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
      )
    }

    Column(
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(16.dp)
    ) {
      when (step) {
        0 -> {
          Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            RequiredFieldLabel("Customer / Party")
            TextButton(onClick = { showQuickCustomerDialog = true }) {
              Text("+ Quick Add Customer", fontWeight = FontWeight.Bold)
            }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(bundle.customers) { c ->
              FilterChip(
                selected = customerId == c.id,
                onClick = {
                  customerId = c.id
                  if (consignorName.isBlank()) consignorName = c.name
                },
                label = { Text(c.name) }
              )
            }
          }
          RequiredFieldLabel("From Place")
          OutlinedTextField(
            value = fromPlace,
            onValueChange = { fromPlace = it },
            placeholder = { Text("e.g., Morbi") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("trip_from_input")
          )
          RequiredFieldLabel("To Place")
          OutlinedTextField(
            value = toPlace,
            onValueChange = { toPlace = it },
            placeholder = { Text("e.g., Delhi") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("trip_to_input")
          )
          // Intermediate Via stops (S-46)
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = newStopPlace,
              onValueChange = { newStopPlace = it },
              label = { Text("Via Stop (Optional)") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = {
              if (newStopPlace.isNotBlank()) {
                viaStops = viaStops + TripStop(seq = (viaStops.size + 1).toLong(), place = newStopPlace.trim())
                newStopPlace = ""
              }
            }) { Text("+ Add") }
          }
          viaStops.forEachIndexed { idx, s ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
              Text("${idx + 1}. ${s.place}", style = MaterialTheme.typography.bodyMedium)
              Row {
                if (idx > 0) {
                  IconButton(onClick = {
                    val m = viaStops.toMutableList()
                    val tmp = m[idx]; m[idx] = m[idx - 1]; m[idx - 1] = tmp
                    viaStops = m.mapIndexed { i, item -> item.copy(seq = (i + 1).toLong()) }
                  }) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up") }
                }
                if (idx < viaStops.lastIndex) {
                  IconButton(onClick = {
                    val m = viaStops.toMutableList()
                    val tmp = m[idx]; m[idx] = m[idx + 1]; m[idx + 1] = tmp
                    viaStops = m.mapIndexed { i, item -> item.copy(seq = (i + 1).toLong()) }
                  }) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down") }
                }
                IconButton(onClick = { viaStops = viaStops.filterIndexed { i, _ -> i != idx } }) {
                  Icon(Icons.Filled.Delete, contentDescription = "Remove stop")
                }
              }
            }
          }
          OutlinedTextField(
            value = distanceKm,
            onValueChange = { distanceKm = it.filter(Char::isDigit) },
            label = { Text("Estimated Distance (km)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
          DatePickerField("Trip Date", startDate, onDateSelected = { startDate = it }, required = true)
          DatePickerField("Expected Delivery Date", expectedDelivery, onDateSelected = { expectedDelivery = it })
        }

        1 -> {
          RequiredFieldLabel("Select Truck")
          val sortedTrucks = bundle.trucks.sortedBy { if (it.status == "AVAILABLE") 0 else 1 }
          sortedTrucks.forEach { trk ->
            val selected = truckId == trk.id
            Card(
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline),
              colors = CardDefaults.cardColors(containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface),
              modifier = Modifier.fillMaxWidth().clickable {
                truckId = trk.id
                if (startOdometer.isBlank()) startOdometer = trk.currentOdometer.toString()
                if (driverId.isBlank() && trk.defaultDriverId.isNotBlank()) driverId = trk.defaultDriverId
              }
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
                Column {
                  Text(trk.regNo, fontWeight = FontWeight.Bold)
                  Text("${trk.bodyType} • ${trk.capacityMt} MT • Odo: ${trk.currentOdometer} km", style = MaterialTheme.typography.bodySmall)
                }
                StatusBadge(trk.status, if (trk.status == "AVAILABLE") BadgeTone.SUCCESS else BadgeTone.WARNING)
              }
            }
          }
          if (selectedTruck != null && selectedTruck.status != "AVAILABLE") {
            Surface(color = semantic.warningContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = semantic.warning)
                Spacer(Modifier.width(8.dp))
                Text("Truck is currently ${selectedTruck.status}. You can continue anyway.", color = semantic.warning)
              }
            }
          }

          RequiredFieldLabel("Select Driver")
          bundle.drivers.forEach { drv ->
            val selected = driverId == drv.id
            val expiredLic = (IndianFormatting.daysUntilDate(drv.licenceExpiry) ?: 100) < 0
            Card(
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline),
              colors = CardDefaults.cardColors(containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface),
              modifier = Modifier.fillMaxWidth().clickable {
                driverId = drv.id
                if (battaPerDayText.isBlank() && drv.battaPerDayPaise > 0L) {
                  battaPerDayText = IndianFormatting.paiseToPlainRupeesString(drv.battaPerDayPaise)
                }
              }
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
                Column {
                  Text(drv.name, fontWeight = FontWeight.Bold)
                  Text("${drv.mobile} • Licence: ${drv.licenceNo}", style = MaterialTheme.typography.bodySmall)
                }
                StatusBadge(if (expiredLic) "LIC EXPIRED" else drv.status, if (expiredLic) BadgeTone.DANGER else BadgeTone.INFO)
              }
            }
          }

          OutlinedTextField(
            value = startOdometer,
            onValueChange = { startOdometer = it.filter(Char::isDigit) },
            label = { Text("Starting Odometer (km) *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = helperName,
            onValueChange = { helperName = it },
            label = { Text("Helper / Cleaner Name (Optional)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
        }

        2 -> {
          RequiredFieldLabel("Material")
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Tiles", "Steel", "Cement", "Grain", "Machinery", "FMCG").forEach { mat ->
              item {
                FilterChip(selected = material == mat, onClick = { material = mat }, label = { Text(mat) })
              }
            }
          }
          OutlinedTextField(
            value = material,
            onValueChange = { material = it },
            label = { Text("Material Description") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = weightMt,
              onValueChange = { weightMt = it.filter { c -> c.isDigit() || c == '.' } },
              label = { Text("Weight (MT)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = packages,
              onValueChange = { packages = it.filter(Char::isDigit) },
              label = { Text("Packages / Boxes") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            )
          }
          OutlinedTextField(value = consignorName, onValueChange = { consignorName = it }, label = { Text("Consignor Name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = consigneeName, onValueChange = { consigneeName = it }, label = { Text("Consignee Name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = ewayBillNo, onValueChange = { ewayBillNo = it }, label = { Text("E-Way Bill / Invoice No") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
          PhotoAttachRow("Attach Loading Photo", loadingPhotoUri, onPhotoPicked = { loadingPhotoUri = it })
          OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Trip Notes") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        }

        3 -> {
          RequiredFieldLabel("Freight Type")
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("FIXED" to "Fixed", "PER_MT" to "Per MT", "PER_KM" to "Per Km").forEach { (k, lbl) ->
              FilterChip(selected = freightType == k, onClick = { freightType = k }, label = { Text(lbl) })
            }
          }
          RupeeTextField("Freight Rate", freightRateText, { freightRateText = it }, required = true)
          if (freightType != "FIXED") {
            Text("Quantity: $qtyVal ${if (freightType == "PER_MT") "MT" else "km"}", style = MaterialTheme.typography.bodyMedium)
          }
          Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text("Calculated Freight", color = MaterialTheme.colorScheme.secondaryContainer, style = MaterialTheme.typography.labelLarge)
              Text(IndianFormatting.formatInr(baseFreightPaise), color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
              Text("Balance Due after advance: ${IndianFormatting.formatInr(previewBalanceDue)}", color = MaterialTheme.colorScheme.onPrimary)
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RupeeTextField("Loading Charge", loadingChargeText, { loadingChargeText = it }, modifier = Modifier.weight(1f))
            RupeeTextField("Unloading Charge", unloadingChargeText, { unloadingChargeText = it }, modifier = Modifier.weight(1f))
          }
          RupeeTextField("Customer Advance Received Now", customerAdvanceText, { customerAdvanceText = it })
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RupeeTextField("Cash Given to Driver", driverCashText, { driverCashText = it }, modifier = Modifier.weight(1f))
            RupeeTextField("Driver Batta / Day", battaPerDayText, { battaPerDayText = it }, modifier = Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = agentName,
              onValueChange = { agentName = it },
              label = { Text("Agent / Dalal") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = commissionValueText,
              onValueChange = { commissionValueText = it.filter { c -> c.isDigit() || c == '.' } },
              label = { Text("Commission (₹)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            )
          }
        }

        4 -> {
          Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Trip Review (S-42)", style = MaterialTheme.typography.titleLarge)
              Text("Party: ${selectedCustomer?.name ?: "-"}  •  $fromPlace -> $toPlace")
              Text("Truck: ${selectedTruck?.regNo ?: "-"}  •  Driver: ${selectedDriver?.name ?: "-"}")
              Text("Load: $material ($weightMt MT)  •  Start Odo: $startOdometer km")
              Text("Base Freight: ${IndianFormatting.formatInr(baseFreightPaise)}  •  Advance: ${IndianFormatting.formatInr(advancePaise)}", fontWeight = FontWeight.Bold)
              Text("Driver Trip Cash: ${IndianFormatting.formatInr(IndianFormatting.rupeesToPaise(driverCashText))}")
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { generateBilty = !generateBilty }) {
            Checkbox(checked = generateBilty, onCheckedChange = { generateBilty = it })
            Text("Auto-generate Bilty / LR after saving", style = MaterialTheme.typography.bodyLarge)
          }
        }
      }
    }

    // Bottom Navigation Buttons
    Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(16.dp)
      ) {
        if (step < 4) {
          if (step == 0) {
            OutlinedButton(
              onClick = {
                if (customerId.isNotBlank() && fromPlace.isNotBlank() && toPlace.isNotBlank() && truckId.isNotBlank() && driverId.isNotBlank()) {
                  onCreateTrip(buildTripObject("BOOKED"), false) { onBack() }
                } else {
                  step++
                }
              },
              modifier = Modifier.weight(1f).height(52.dp)
            ) { Text("Save Draft") }
          } else {
            OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Back") }
          }
          Button(
            onClick = {
              errorMsg = when (step) {
                0 -> when {
                  customerId.isBlank() -> "Please select or add a customer."
                  fromPlace.isBlank() -> "Please enter From location."
                  toPlace.isBlank() -> "Please enter To location."
                  else -> null
                }
                1 -> when {
                  truckId.isBlank() -> "Please select a truck."
                  driverId.isBlank() -> "Please select a driver."
                  else -> null
                }
                3 -> if (baseFreightPaise <= 0L) "Please enter freight rate > 0." else null
                else -> null
              }
              if (errorMsg == null) step++
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
            modifier = Modifier.weight(1f).height(52.dp).testTag("trip_wizard_next_btn")
          ) { Text("Next", fontWeight = FontWeight.Bold) }
        } else {
          OutlinedButton(
            enabled = !isSaving,
            onClick = { onCreateTrip(buildTripObject("BOOKED"), generateBilty) { onBack() } },
            modifier = Modifier.weight(1f).height(52.dp)
          ) { Text("Save Booked") }
          Button(
            enabled = !isSaving,
            onClick = { onCreateTrip(buildTripObject("RUNNING"), generateBilty) { onBack() } },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
            modifier = Modifier.weight(1.3f).height(52.dp).testTag("trip_confirm_start_btn")
          ) {
            if (isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text("Confirm & Start Trip", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }

  if (showQuickCustomerDialog) {
    QuickAddCustomerDialog(
      onDismiss = { showQuickCustomerDialog = false },
      onSave = { name, mobile, city ->
        onQuickCreateCustomer(Customer(name = name, mobile = mobile, city = city)) { newId ->
          customerId = newId
          consignorName = name
          showQuickCustomerDialog = false
        }
      }
    )
  }
}

@Composable
fun QuickAddCustomerDialog(onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
  var name by remember { mutableStateOf("") }
  var mobile by remember { mutableStateOf("") }
  var city by remember { mutableStateOf("") }
  var err by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Quick Add Customer (S-81)", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (err != null) Text(err!!, color = LocalSemanticColors.current.danger)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, singleLine = true)
        OutlinedTextField(value = mobile, onValueChange = { mobile = it.filter(Char::isDigit).take(10) }, label = { Text("Mobile *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    confirmButton = {
      Button(onClick = {
        when {
          name.trim().length < 2 -> err = "Name required (min 2 chars)"
          mobile.length < 6 -> err = "Valid mobile required"
          else -> onSave(name.trim(), mobile, city.trim())
        }
      }) { Text("Save & Select") }
    }
  )
}
