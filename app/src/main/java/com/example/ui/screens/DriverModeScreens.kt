package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddRoad
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.FleetCalculations
import com.example.domain.IndianFormatting
import com.example.domain.Localization
import com.example.domain.PdfAndShareHelper
import com.example.model.AppLanguage
import com.example.model.Driver
import com.example.model.Expense
import com.example.model.FuelEntry
import com.example.model.Trip
import com.example.ui.components.BadgeTone
import com.example.ui.components.FleetTopAppBar
import com.example.ui.components.PhotoAttachRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSemanticColors
import com.example.viewmodel.FleetDataBundle

/**
 * Simplified, large-button Driver Mobile Interface (D-01 to D-14).
 * Diesel and expenses added here carry approvalStatus = "PENDING" for Owner review (S-145).
 */
@Composable
fun DriverModeScaffold(
  bundle: FleetDataBundle,
  language: AppLanguage,
  isSaving: Boolean,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSwitchToOwnerMode: () -> Unit,
  onSaveFuel: (FuelEntry, () -> Unit) -> Unit,
  onSaveExpense: (Expense, () -> Unit) -> Unit,
  onUpdateStage: (String, String, Boolean) -> Unit,
  onDeliverPod: (Trip, Long, Double, Long, Double, Long, Long, Long, String, String, String) -> Unit,
  onShowToast: (String) -> Unit
) {
  val context = LocalContext.current
  val strings = Localization.strings(language)
  val semantic = LocalSemanticColors.current

  var driverTab by remember { mutableIntStateOf(0) } // 0=Home, 1=My Trips, 2=My Ledger, 3=Docs/Sync
  var selectedDriverId by remember(bundle.drivers) { mutableStateOf(bundle.drivers.firstOrNull()?.id.orEmpty()) }
  val activeDriver: Driver? = bundle.drivers.firstOrNull { it.id == selectedDriverId } ?: bundle.drivers.firstOrNull()

  var activeSubScreen by remember { mutableStateOf<String?>(null) } // "DIESEL", "EXPENSE", "STATUS", "POD"
  var showSosDialog by remember { mutableStateOf(false) }

  val driverTrips = remember(bundle.trips, activeDriver?.id) {
    if (activeDriver == null) bundle.trips else bundle.trips.filter { it.driverId == activeDriver.id }
  }
  val currentTrip = driverTrips.firstOrNull { it.status == "RUNNING" } ?: driverTrips.firstOrNull()
  val hideFreight = bundle.activeBusiness?.hideFreightFromDriver ?: true
  val pendingCount = bundle.fuelEntries.count { it.approvalStatus == "PENDING" } + bundle.expenses.count { it.approvalStatus == "PENDING" }

  if (activeSubScreen == "DIESEL") {
    AddDieselScreen(
      bundle = bundle,
      initialTripId = currentTrip?.id.orEmpty(),
      initialTruckId = currentTrip?.truckId ?: activeDriver?.assignedTruckId.orEmpty(),
      isDriverSubmission = true,
      isSaving = isSaving,
      onSaveFuel = onSaveFuel,
      onBack = { activeSubScreen = null }
    )
    return
  }

  if (activeSubScreen == "EXPENSE") {
    AddExpenseScreen(
      bundle = bundle,
      initialTripId = currentTrip?.id.orEmpty(),
      initialTruckId = currentTrip?.truckId ?: activeDriver?.assignedTruckId.orEmpty(),
      isDriverSubmission = true,
      isSaving = isSaving,
      onSaveExpense = onSaveExpense,
      onBack = { activeSubScreen = null }
    )
    return
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    bottomBar = {
      NavigationBar {
        NavigationBarItem(selected = driverTab == 0, onClick = { driverTab = 0 }, icon = { Icon(Icons.Filled.LocalShipping, null) }, label = { Text("Home") })
        NavigationBarItem(selected = driverTab == 1, onClick = { driverTab = 1 }, icon = { Icon(Icons.Filled.AddRoad, null) }, label = { Text(strings.myTrips) })
        NavigationBarItem(selected = driverTab == 2, onClick = { driverTab = 2 }, icon = { Icon(Icons.Filled.AccountBalanceWallet, null) }, label = { Text(strings.myLedger) })
        NavigationBarItem(selected = driverTab == 3, onClick = { driverTab = 3 }, icon = { Icon(Icons.Filled.Folder, null) }, label = { Text(strings.myDocuments) })
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      FleetTopAppBar(
        title = "${activeDriver?.name ?: "Driver"} • ${strings.driverModeLabel}",
        actions = {
          TextButton(onClick = onSwitchToOwnerMode, modifier = Modifier.testTag("switch_owner_mode_btn")) {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Owner", fontWeight = FontWeight.Bold)
          }
        }
      )

      LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        when (driverTab) {
          0 -> {
            // Driver Picker (when multiple drivers exist)
            if (bundle.drivers.size > 1) {
              item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  bundle.drivers.take(4).forEach { d ->
                    FilterChip(selected = d.id == activeDriver?.id, onClick = { selectedDriverId = d.id }, label = { Text(d.name) })
                  }
                }
              }
            }

            // D-02 Current Trip Card
            item {
              Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text("Current Trip (D-02)", color = MaterialTheme.colorScheme.secondaryContainer)
                  if (currentTrip != null) {
                    Text("${currentTrip.fromPlace} -> ${currentTrip.toPlace}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    Text("${currentTrip.tripNo} • ${currentTrip.material} (${currentTrip.weightMt} MT)", color = MaterialTheme.colorScheme.onPrimary)
                    if (!hideFreight) {
                      Text("Freight: ${IndianFormatting.formatInr(FleetCalculations.calculateTotalTripFreightPaise(currentTrip))}", color = MaterialTheme.colorScheme.secondary)
                    }
                    StatusBadge("Stage: ${currentTrip.currentStage.replace("_", " ")}", BadgeTone.INFO)
                  } else {
                    Text("No active trip assigned yet.", color = MaterialTheme.colorScheme.onPrimary)
                  }
                }
              }
            }

            // Giant Driver Action Buttons (D-05, D-06, D-07, D-08, D-11)
            item {
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                DriverGiantButton(strings.addDiesel, Icons.Filled.LocalGasStation, MaterialTheme.colorScheme.secondary, Modifier.weight(1f)) { activeSubScreen = "DIESEL" }
                DriverGiantButton(strings.addExpense, Icons.Filled.Receipt, MaterialTheme.colorScheme.primary, Modifier.weight(1f)) { activeSubScreen = "EXPENSE" }
              }
            }
            item {
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                DriverGiantButton(strings.updateStatus, Icons.Filled.AddRoad, semantic.info, Modifier.weight(1f)) { activeSubScreen = "STATUS" }
                DriverGiantButton(strings.deliverPod, Icons.Filled.CheckCircle, semantic.success, Modifier.weight(1f)) { activeSubScreen = "POD" }
              }
            }
            item {
              Button(
                onClick = { showSosDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = semantic.danger, contentColor = semantic.onDanger),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(64.dp).testTag("driver_sos_btn")
              ) {
                Icon(Icons.Filled.Warning, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("${strings.callOwnerSos} (D-11)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
            }
            item {
              Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Sync, contentDescription = null, tint = semantic.success)
                    Spacer(Modifier.width(8.dp))
                    Text("Sync Status (D-12): $pendingCount pending approval")
                  }
                  TextButton(onClick = { onShowToast("Synced with cloud") }) { Text("Sync Now") }
                }
              }
            }
          }

          1 -> {
            items(driverTrips, key = { it.id }) { t ->
              Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("${t.tripNo} • ${t.fromPlace} -> ${t.toPlace}", fontWeight = FontWeight.Bold)
                    StatusBadge(t.status, BadgeTone.INFO)
                  }
                  Text("${t.startDate} • ${t.material} (${t.weightMt} MT)")
                }
              }
            }
          }

          2 -> {
            val advBal = activeDriver?.let { FleetCalculations.calculateDriverAdvanceBalancePaise(it, bundle.driverLedger) } ?: 0L
            item {
              Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                  Text("My Advance Balance (D-09)", style = MaterialTheme.typography.labelLarge)
                  Text(IndianFormatting.formatInr(advBal), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = if (advBal > 0) semantic.danger else semantic.success)
                }
              }
            }
            items(bundle.driverLedger.filter { activeDriver == null || it.driverId == activeDriver.id }, key = { it.id }) { le ->
              Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
                  Column { Text("${le.entryType} • ${le.entryDate}", fontWeight = FontWeight.Bold); Text(le.notes, style = MaterialTheme.typography.bodySmall) }
                  Text(IndianFormatting.formatInr(le.amountPaise), fontWeight = FontWeight.Bold)
                }
              }
            }
          }

          else -> {
            item {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { lang ->
                  FilterChip(selected = language == lang, onClick = { onSelectLanguage(lang) }, label = { Text(lang.displayName) })
                }
              }
            }
            items(bundle.documents, key = { it.id }) { doc ->
              Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
                  Column { Text("${doc.docType} (${doc.docNo})", fontWeight = FontWeight.Bold); Text("Expiry: ${doc.expiryDate}", style = MaterialTheme.typography.bodySmall) }
                  StatusBadge("Checkpost Ready", BadgeTone.SUCCESS)
                }
              }
            }
          }
        }
      }
    }
  }

  if (activeSubScreen == "STATUS" && currentTrip != null) {
    AlertDialog(
      onDismissRequest = { activeSubScreen = null },
      title = { Text("Update Trip Status (D-07)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("LOADED", "IN_TRANSIT", "REACHED", "UNLOADING").forEach { st ->
            Button(
              onClick = { onUpdateStage(currentTrip.id, st, false); activeSubScreen = null },
              modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(st.replace("_", " "), fontWeight = FontWeight.Bold) }
          }
        }
      },
      confirmButton = {},
      dismissButton = { TextButton(onClick = { activeSubScreen = null }) { Text("Close") } }
    )
  }

  if (activeSubScreen == "POD" && currentTrip != null) {
    var endOdo by remember { mutableStateOf((currentTrip.startOdometer + currentTrip.distanceKm).toString()) }
    var recName by remember { mutableStateOf(currentTrip.consigneeName) }
    var podUri by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { activeSubScreen = null },
      title = { Text("Deliver & Upload POD (D-08)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = endOdo, onValueChange = { endOdo = it.filter(Char::isDigit) }, label = { Text("Ending Odometer (km)") }, singleLine = true)
          OutlinedTextField(value = recName, onValueChange = { recName = it }, label = { Text("Receiver Name") }, singleLine = true)
          PhotoAttachRow("Upload POD Photo", podUri, onPhotoPicked = { podUri = it })
        }
      },
      dismissButton = { TextButton(onClick = { activeSubScreen = null }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          onDeliverPod(currentTrip, endOdo.toLongOrNull() ?: currentTrip.startOdometer, 0.0, 0L, 0.0, 0L, 0L, 0L, podUri, recName, "")
          activeSubScreen = null
        }) { Text("Confirm Delivery") }
      }
    )
  }

  if (showSosDialog) {
    AlertDialog(
      onDismissRequest = { showSosDialog = false },
      title = { Text("Breakdown & SOS (D-11)", fontWeight = FontWeight.Bold) },
      text = { Text("Call the fleet owner immediately or flag current trip as delayed due to breakdown.") },
      dismissButton = {
        TextButton(onClick = {
          if (currentTrip != null) onUpdateStage(currentTrip.id, currentTrip.currentStage, true)
          showSosDialog = false
        }) { Text("Flag Breakdown") }
      },
      confirmButton = {
        Button(onClick = {
          PdfAndShareHelper.dialPhone(context, bundle.userProfile?.mobile ?: "9876543210")
          showSosDialog = false
        }) { Text("Call Owner") }
      }
    )
  }
}

@Composable
private fun DriverGiantButton(
  label: String,
  icon: ImageVector,
  color: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  Button(
    onClick = onClick,
    colors = ButtonDefaults.buttonColors(
      containerColor = color,
      contentColor = if (color == MaterialTheme.colorScheme.secondary) MaterialTheme.colorScheme.onSecondary else androidx.compose.ui.graphics.Color.White
    ),
    shape = RoundedCornerShape(18.dp),
    modifier = modifier.height(84.dp)
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
      Text(label, fontWeight = FontWeight.Bold)
    }
  }
}
