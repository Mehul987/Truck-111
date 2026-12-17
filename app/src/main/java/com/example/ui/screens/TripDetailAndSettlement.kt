package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.FleetCalculations
import com.example.domain.IndianFormatting
import com.example.domain.PdfAndShareHelper
import com.example.model.Business
import com.example.model.Trip
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FleetTopAppBar
import com.example.ui.components.PhotoAttachRow
import com.example.ui.components.RupeeTextField
import com.example.ui.components.StatusBadge
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.LocalSemanticColors
import com.example.viewmodel.FleetDataBundle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailScreen(
  bundle: FleetDataBundle,
  tripId: String,
  onStartBookedTrip: (Trip, Long, String) -> Unit,
  onUpdateStage: (String, String, Boolean) -> Unit,
  onDeliverPod: (Trip, Long, Double, Long, Double, Long, Long, Long, String, String, String) -> Unit,
  onCloseTrip: (Trip, String, Long, Long) -> Unit,
  onCancelTrip: (Trip, String) -> Unit,
  onNavigate: (String) -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val semantic = LocalSemanticColors.current
  val biz = bundle.activeBusiness ?: Business()
  val trip = bundle.trips.firstOrNull { it.id == tripId }

  if (trip == null) {
    Column(modifier = Modifier.fillMaxSize()) {
      FleetTopAppBar(title = "Trip Details", onBack = onBack)
      EmptyStateCard("Trip not found.", "Back to Trips", onAction = onBack, modifier = Modifier.padding(16.dp))
    }
    return
  }

  val truck = bundle.trucks.firstOrNull { it.id == trip.truckId }
  val driver = bundle.drivers.firstOrNull { it.id == trip.driverId }
  val customer = bundle.customers.firstOrNull { it.id == trip.customerId }
  val tripFuels = bundle.fuelEntries.filter { it.tripId == trip.id }
  val tripExpenses = bundle.expenses.filter { it.tripId == trip.id }
  val summary = FleetCalculations.summarizeTrip(
    trip, truck, driver, bundle.fuelEntries, bundle.expenses, bundle.payments, bundle.documents,
    biz.commissionAsDeduction
  )

  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf("Overview", "Expenses", "Diesel", "Payments")

  var showStartDialog by remember { mutableStateOf(false) }
  var showStageDialog by remember { mutableStateOf(false) }
  var showPodDialog by remember { mutableStateOf(false) }
  var showCloseDialog by remember { mutableStateOf(false) }
  var showCancelDialog by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = trip.tripNo,
      onBack = onBack,
      actions = {
        IconButton(onClick = {
          val pdf = PdfAndShareHelper.generateTripProfitPdf(context, biz, trip, truck, driver, customer, summary)
          PdfAndShareHelper.sharePdfFile(context, pdf, "Trip ${trip.tripNo} Profit Summary")
        }) {
          Icon(Icons.Filled.PictureAsPdf, contentDescription = "Share Profit PDF")
        }
        IconButton(onClick = {
          val msg = "Trip ${trip.tripNo}: ${trip.fromPlace} -> ${trip.toPlace} | Truck: ${truck?.regNo ?: "-"} | Status: ${trip.currentStage} | Freight: ${IndianFormatting.formatInr(summary.totalFreightPaise)}"
          PdfAndShareHelper.openWhatsAppMessage(context, customer?.mobile, msg)
        }) {
          Icon(Icons.Filled.Share, contentDescription = "Share on WhatsApp")
        }
      }
    )

    PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
      tabs.forEachIndexed { idx, lbl ->
        Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(lbl) })
      }
    }

    LazyColumn(
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize()
    ) {
      if (selectedTab == 0) {
        // Route & Status Card (S-48)
        item {
          Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("${trip.fromPlace}  ->  ${trip.toPlace}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                StatusBadge(trip.status, if (trip.status == "CLOSED") BadgeTone.SUCCESS else if (trip.status == "CANCELLED") BadgeTone.DANGER else BadgeTone.INFO)
              }
              Text("Stage: ${trip.currentStage.replace("_", " ")}  •  ${trip.material} (${trip.weightMt} MT)")
              Text("Customer: ${customer?.name ?: "-"}  •  Truck: ${truck?.regNo ?: "-"}  •  Driver: ${driver?.name ?: "-"}")
              Text("Odometer: ${trip.startOdometer} km -> ${if (trip.endOdometer > 0) "${trip.endOdometer} km (${summary.kmRun} km)" else "Running"}")
            }
          }
        }

        // Live Profit Card (turns red if negative!)
        item {
          val neg = summary.cashProfitPaise < 0L
          Surface(
            color = if (neg) semantic.dangerContainer else semantic.successContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Live Trip Profit (S-52)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                  Text("Cash Profit", style = MaterialTheme.typography.labelMedium)
                  Text(
                    IndianFormatting.formatInr(summary.cashProfitPaise),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (neg) semantic.danger else semantic.success,
                    fontWeight = FontWeight.Bold
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text("Net Profit (after fixed cost)", style = MaterialTheme.typography.labelMedium)
                  Text(
                    IndianFormatting.formatInr(summary.netProfitPaise),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (summary.netProfitPaise < 0) semantic.danger else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
              Text(
                "Allocated Fixed Cost: ${IndianFormatting.formatInr(summary.allocatedFixedCostPaise)}  •  Profit/km: ${IndianFormatting.formatInr(summary.profitPerKmPaise)}",
                style = MaterialTheme.typography.bodySmall
              )
            }
          }
        }

        // Money & Expenses Card
        item {
          Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Freight & Settlement", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              MoneyLine("Base Freight", summary.baseFreightPaise)
              MoneyLine("Extras (Load/Unload/Detention)", summary.extraChargesPaise)
              MoneyLine("Shortage / Damage Deduction", -(trip.shortagePaise + trip.damagePaise))
              MoneyLine("Total Freight Receivable", summary.totalFreightPaise, bold = true)
              MoneyLine("Received / Advance", summary.receivedAllocatedPaise)
              MoneyLine("Customer Balance Due", summary.balanceDuePaise, bold = true)
            }
          }
        }

        item {
          Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Expenses Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              MoneyLine("Approved Diesel", summary.approvedFuelPaise)
              MoneyLine("Approved Toll & Trip Expenses", summary.approvedOtherExpensePaise)
              if (summary.commissionPaise > 0) MoneyLine("Agent Commission", summary.commissionPaise)
              MoneyLine("Total Trip Expenses", summary.totalTripExpensesPaise, bold = true)
              MoneyLine("Driver Cash Given", trip.driverCashGivenPaise)
              MoneyLine("Driver Spent (Logged)", summary.driverWalletSpentPaise)
              MoneyLine("Driver Wallet Balance (+To Return / -Pay)", summary.driverWalletBalancePaise, bold = true)
            }
          }
        }

        // Action Buttons by Status (S-48)
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (trip.status == "BOOKED") {
              Button(
                onClick = { showStartDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("start_booked_trip_btn")
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Start Booked Trip (S-47)", fontWeight = FontWeight.Bold)
              }
            }
            if (trip.status == "RUNNING") {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                  onClick = { onNavigate(AppRoutes.addDiesel(tripId = trip.id, truckId = trip.truckId)) },
                  modifier = Modifier.weight(1f).height(48.dp)
                ) {
                  Icon(Icons.Filled.LocalGasStation, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Add Diesel")
                }
                OutlinedButton(
                  onClick = { onNavigate(AppRoutes.addExpense(tripId = trip.id, truckId = trip.truckId)) },
                  modifier = Modifier.weight(1f).height(48.dp)
                ) {
                  Icon(Icons.Filled.Receipt, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Add Expense")
                }
              }
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                  onClick = { showStageDialog = true },
                  modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Update Stage") }
                Button(
                  onClick = { showPodDialog = true },
                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("mark_delivered_pod_btn")
                ) { Text("Deliver + POD", fontWeight = FontWeight.Bold) }
              }
            }
            if (trip.status == "DELIVERED") {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                  onClick = { onNavigate(AppRoutes.receivePayment(customerId = trip.customerId)) },
                  modifier = Modifier.weight(1f).height(52.dp)
                ) {
                  Icon(Icons.Filled.Payments, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Receive Payment")
                }
                Button(
                  onClick = { showCloseDialog = true },
                  colors = ButtonDefaults.buttonColors(containerColor = semantic.success, contentColor = semantic.onSuccess),
                  modifier = Modifier.weight(1f).height(52.dp).testTag("close_trip_settle_btn")
                ) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Close & Settle", fontWeight = FontWeight.Bold)
                }
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(
                onClick = { onNavigate(AppRoutes.BILTY_INVOICE_HOME) },
                modifier = Modifier.weight(1f).height(48.dp)
              ) { Text("Bilty / Invoice") }
              if (trip.status != "CLOSED" && trip.status != "CANCELLED") {
                OutlinedButton(
                  onClick = { showCancelDialog = true },
                  modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Cancel Trip", color = semantic.danger) }
              }
            }
          }
        }
      } else if (selectedTab == 1) {
        item {
          Button(onClick = { onNavigate(AppRoutes.addExpense(tripId = trip.id, truckId = trip.truckId)) }, modifier = Modifier.fillMaxWidth()) {
            Text("+ Add Expense to ${trip.tripNo}")
          }
        }
        items(tripExpenses.size) { i ->
          val e = tripExpenses[i]
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Column(modifier = Modifier.weight(1f)) {
                Text(e.category, fontWeight = FontWeight.Bold)
                Text("${e.expDate} • Paid by: ${e.paidBy} (${e.paymentMode})", style = MaterialTheme.typography.bodySmall)
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(IndianFormatting.formatInr(e.amountPaise), fontWeight = FontWeight.Bold)
                StatusBadge(e.approvalStatus, if (e.approvalStatus == "APPROVED") BadgeTone.SUCCESS else BadgeTone.WARNING)
              }
            }
          }
        }
      } else if (selectedTab == 2) {
        item {
          Button(onClick = { onNavigate(AppRoutes.addDiesel(tripId = trip.id, truckId = trip.truckId)) }, modifier = Modifier.fillMaxWidth()) {
            Text("+ Add Diesel to ${trip.tripNo}")
          }
        }
        items(tripFuels.size) { i ->
          val f = tripFuels[i]
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${f.litres} L  @  ${IndianFormatting.formatInr(f.ratePaise)}/L", fontWeight = FontWeight.Bold)
                Text("${f.fuelDate} • Odo: ${f.odometer} km • ${f.paidBy}", style = MaterialTheme.typography.bodySmall)
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(IndianFormatting.formatInr(f.amountPaise), fontWeight = FontWeight.Bold)
                StatusBadge(f.approvalStatus, if (f.approvalStatus == "APPROVED") BadgeTone.SUCCESS else BadgeTone.WARNING)
              }
            }
          }
        }
      } else {
        val allocPayments = bundle.payments.filter { p -> p.allocations.any { it.targetId == trip.id } }
        item {
          Button(onClick = { onNavigate(AppRoutes.receivePayment(customerId = trip.customerId)) }, modifier = Modifier.fillMaxWidth()) {
            Text("+ Receive Payment")
          }
        }
        items(allocPayments.size) { i ->
          val p = allocPayments[i]
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
              Column {
                Text("${p.payDate} • ${p.mode}", fontWeight = FontWeight.Bold)
                if (p.reference.isNotBlank()) Text("Ref: ${p.reference}", style = MaterialTheme.typography.bodySmall)
              }
              Text(IndianFormatting.formatInr(p.amountPaise), fontWeight = FontWeight.Bold, color = semantic.success)
            }
          }
        }
      }
    }
  }

  // Start Booked Trip Dialog (S-47)
  if (showStartDialog) {
    var odo by remember { mutableStateOf((truck?.currentOdometer ?: trip.startOdometer).toString()) }
    var photo by remember { mutableStateOf(trip.loadingPhotoUri) }
    AlertDialog(
      onDismissRequest = { showStartDialog = false },
      title = { Text("Start Booked Trip (S-47)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(value = odo, onValueChange = { odo = it.filter(Char::isDigit) }, label = { Text("Starting Odometer (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
          PhotoAttachRow("Loading Photo", photo, onPhotoPicked = { photo = it })
        }
      },
      dismissButton = { TextButton(onClick = { showStartDialog = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          onStartBookedTrip(trip, odo.toLongOrNull() ?: trip.startOdometer, photo)
          showStartDialog = false
        }) { Text("Start Trip") }
      }
    )
  }

  // Update Stage Dialog (S-49)
  if (showStageDialog) {
    val stages = listOf("LOADING", "LOADED", "IN_TRANSIT", "REACHED", "UNLOADING")
    var chosenStage by remember { mutableStateOf(trip.currentStage) }
    var isDelayed by remember { mutableStateOf(trip.delayed) }
    AlertDialog(
      onDismissRequest = { showStageDialog = false },
      title = { Text("Update Trip Stage (S-49)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          stages.forEach { st ->
            FilterChip(selected = chosenStage == st, onClick = { chosenStage = st }, label = { Text(st.replace("_", " ")) })
          }
          FilterChip(selected = isDelayed, onClick = { isDelayed = !isDelayed }, label = { Text("Flag as Delayed") })
        }
      },
      dismissButton = { TextButton(onClick = { showStageDialog = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          onUpdateStage(trip.id, chosenStage, isDelayed)
          showStageDialog = false
        }) { Text("Update") }
      }
    )
  }

  // Delivery Confirmation POD Dialog (S-50)
  if (showPodDialog) {
    var endOdo by remember { mutableStateOf((trip.startOdometer + trip.distanceKm).coerceAtLeast(trip.startOdometer).toString()) }
    var shortageQty by remember { mutableStateOf("0") }
    var shortageRs by remember { mutableStateOf("0") }
    var damageQty by remember { mutableStateOf("0") }
    var damageRs by remember { mutableStateOf("0") }
    var detentionDays by remember { mutableStateOf("0") }
    var detentionRs by remember { mutableStateOf("0") }
    var receiverName by remember { mutableStateOf(trip.consigneeName) }
    var receiverPhone by remember { mutableStateOf(trip.consigneePhone) }
    var podUri by remember { mutableStateOf(trip.podUri) }
    var podErr by remember { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showPodDialog = false },
      title = { Text("Confirm Delivery & POD (S-50)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (podErr != null) Text(podErr!!, color = semantic.danger)
          OutlinedTextField(value = endOdo, onValueChange = { endOdo = it.filter(Char::isDigit) }, label = { Text("Ending Odometer (km) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = shortageRs, onValueChange = { shortageRs = it.filter(Char::isDigit) }, label = { Text("Shortage ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = damageRs, onValueChange = { damageRs = it.filter(Char::isDigit) }, label = { Text("Damage ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = detentionDays, onValueChange = { detentionDays = it.filter(Char::isDigit) }, label = { Text("Detention Days") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = detentionRs, onValueChange = { detentionRs = it.filter(Char::isDigit) }, label = { Text("Detention ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
          }
          OutlinedTextField(value = receiverName, onValueChange = { receiverName = it }, label = { Text("Receiver Name") }, singleLine = true)
          OutlinedTextField(value = receiverPhone, onValueChange = { receiverPhone = it.filter(Char::isDigit).take(10) }, label = { Text("Receiver Phone") }, singleLine = true)
          PhotoAttachRow("Upload POD Photo", podUri, onPhotoPicked = { podUri = it })
        }
      },
      dismissButton = { TextButton(onClick = { showPodDialog = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          val endVal = endOdo.toLongOrNull() ?: 0L
          if (endVal < trip.startOdometer) {
            podErr = "Ending odometer must be >= ${trip.startOdometer} km"
          } else {
            onDeliverPod(
              trip,
              endVal,
              shortageQty.toDoubleOrNull() ?: 0.0,
              IndianFormatting.rupeesToPaise(shortageRs),
              damageQty.toDoubleOrNull() ?: 0.0,
              IndianFormatting.rupeesToPaise(damageRs),
              detentionDays.toLongOrNull() ?: 0L,
              IndianFormatting.rupeesToPaise(detentionRs),
              podUri,
              receiverName,
              receiverPhone
            )
            showPodDialog = false
          }
        }) { Text("Confirm Delivery") }
      }
    )
  }

  // Close Trip & Final Settlement Dialog (S-51)
  if (showCloseDialog) {
    var finalPayText by remember { mutableStateOf(IndianFormatting.paiseToPlainRupeesString(summary.balanceDuePaise)) }
    var driverSettleText by remember { mutableStateOf(IndianFormatting.paiseToPlainRupeesString(kotlin.math.abs(summary.driverWalletBalancePaise))) }
    var remarks by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showCloseDialog = false },
      title = { Text("Close & Settle Trip (S-51)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Customer Balance Due: ${IndianFormatting.formatInr(summary.balanceDuePaise)}", fontWeight = FontWeight.Bold)
          Text("Driver Wallet Balance: ${IndianFormatting.formatInr(summary.driverWalletBalancePaise)}")
          RupeeTextField("Final Payment Received Now (Optional)", finalPayText, { finalPayText = it })
          RupeeTextField("Driver Settlement Amount", driverSettleText, { driverSettleText = it })
          OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Closing Remarks") }, singleLine = true)
        }
      },
      dismissButton = { TextButton(onClick = { showCloseDialog = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          val sign = if (summary.driverWalletBalancePaise >= 0L) 1L else -1L
          onCloseTrip(
            trip,
            remarks,
            IndianFormatting.rupeesToPaise(driverSettleText) * sign,
            IndianFormatting.rupeesToPaise(finalPayText)
          )
          showCloseDialog = false
        }) { Text("Close Trip") }
      }
    )
  }

  // Cancel Trip Dialog (S-54)
  if (showCancelDialog) {
    var reason by remember { mutableStateOf("Customer cancelled") }
    AlertDialog(
      onDismissRequest = { showCancelDialog = false },
      title = { Text("Cancel Trip (S-54)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("Customer cancelled", "Truck breakdown", "Rate mismatch", "Other").forEach { r ->
            FilterChip(selected = reason == r, onClick = { reason = r }, label = { Text(r) })
          }
          OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason *") }, singleLine = true)
        }
      },
      dismissButton = { TextButton(onClick = { showCancelDialog = false }) { Text("Keep Trip") } },
      confirmButton = {
        Button(
          onClick = {
            if (reason.isNotBlank()) {
              onCancelTrip(trip, reason)
              showCancelDialog = false
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = semantic.danger, contentColor = semantic.onDanger)
        ) { Text("Confirm Cancel") }
      }
    )
  }
}

@Composable
private fun MoneyLine(label: String, paise: Long, bold: Boolean = false) {
  Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    Text(IndianFormatting.formatInr(paise), fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)
  }
}
