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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.LocalAppSettings
import com.example.domain.IndianFormatting
import com.example.domain.Localization
import com.example.domain.PdfAndShareHelper
import com.example.model.AppLanguage
import com.example.model.Business
import com.example.model.StaffMember
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FleetTopAppBar
import com.example.ui.components.StatusBadge
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.LocalSemanticColors
import com.example.viewmodel.FleetDataBundle

@Composable
fun MoreHubScreen(
  bundle: FleetDataBundle,
  language: AppLanguage,
  onSwitchToDriverMode: () -> Unit,
  onNavigate: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val strings = Localization.strings(language)
  val pendingCount = bundle.fuelEntries.count { it.approvalStatus == "PENDING" } +
    bundle.expenses.count { it.approvalStatus == "PENDING" }

  val items = listOf(
    Triple(strings.reportsLabel, Icons.Filled.Assessment, AppRoutes.REPORTS_HOME),
    Triple(strings.biltyLrLabel + " & " + strings.invoiceLabel, Icons.Filled.Description, AppRoutes.BILTY_INVOICE_HOME),
    Triple("Diesel & Mileage", Icons.Filled.LocalGasStation, AppRoutes.DIESEL_HOME),
    Triple("Expenses & FASTag", Icons.Filled.Receipt, AppRoutes.EXPENSE_HOME),
    Triple(strings.loadBookingLabel, Icons.Filled.Inventory2, AppRoutes.BOOKINGS_HOME),
    Triple(strings.documentsLabel, Icons.Filled.Folder, AppRoutes.DOCUMENTS_HOME),
    Triple("Challans & RTO Fines", Icons.Filled.Gavel, AppRoutes.CHALLANS_HOME),
    Triple("${strings.approvalsQueue} ($pendingCount)", Icons.Filled.PendingActions, AppRoutes.APPROVALS_QUEUE),
    Triple("Staff & Roles Matrix", Icons.Filled.SupervisorAccount, AppRoutes.STAFF_ROLES),
    Triple("Audit & Activity Log", Icons.Filled.History, AppRoutes.AUDIT_LOG),
    Triple(strings.settingsLabel, Icons.Filled.Settings, AppRoutes.SETTINGS)
  )

  Column(modifier = modifier.fillMaxSize()) {
    FleetTopAppBar(title = strings.tabMore)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          modifier = Modifier.fillMaxWidth().clickable { onSwitchToDriverMode() }.testTag("more_switch_driver_btn")
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Switch to Driver Mode (D-02)", fontWeight = FontWeight.Bold)
              Text("Large-button offline-friendly driver screen", style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
      items(items) { (label, icon, route) ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth().clickable { onNavigate(route) }
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}

@Composable
fun ReportsHomeScreen(bundle: FleetDataBundle, onNavigate: (String) -> Unit, onBack: () -> Unit) {
  val context = LocalContext.current
  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Reports & Export Centre (S-125)", onBack = onBack)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      listOf(
        "Profit & Loss + Balance Sheet (S-123)" to AppRoutes.PROFIT_LOSS,
        "Customer Outstanding Ageing (S-87)" to AppRoutes.AGEING_REPORT,
        "Truck Mileage Comparison (S-58)" to AppRoutes.DIESEL_HOME,
        "Expense Category Breakdown (S-63)" to AppRoutes.EXPENSE_HOME,
        "Document Expiry Tracker (S-131)" to AppRoutes.DOCUMENTS_HOME
      ).forEach { (title, route) ->
        item {
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth().clickable { onNavigate(route) }) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(16.dp)) {
              Text(title, fontWeight = FontWeight.SemiBold)
              Text("Open", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
      item {
        Button(
          onClick = {
            val csv = buildString {
              appendLine("VoucherType,Date,TripNo,From,To,AmountINR")
              bundle.trips.forEach { t ->
                appendLine("SalesFreight,${t.startDate},${t.tripNo},${t.fromPlace},${t.toPlace},${t.freightAmountPaise / 100.0}")
              }
              bundle.expenses.forEach { e ->
                appendLine("PaymentVoucher,${e.expDate},${e.category},,,${e.amountPaise / 100.0}")
              }
            }
            PdfAndShareHelper.exportCsvAndShare(context, "tally_vouchers_export.csv", csv, "Tally CSV Vouchers Export")
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
          modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Export Tally CSV Vouchers (S-129)", fontWeight = FontWeight.Bold) }
      }
    }
  }
}

@Composable
fun NotificationsScreen(bundle: FleetDataBundle, onMarkAllRead: (List<String>) -> Unit, onNavigate: (String) -> Unit, onBack: () -> Unit) {
  val unreadIds = bundle.notifications.filter { !it.read }.map { it.id }
  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar(
      title = "Notifications (S-143)",
      onBack = onBack,
      actions = {
        if (unreadIds.isNotEmpty()) {
          TextButton(onClick = { onMarkAllRead(unreadIds) }) { Text("Mark All Read") }
        }
      }
    )
    if (bundle.notifications.isEmpty()) {
      EmptyStateCard("All caught up! No alerts right now.", "Back", onBack, modifier = Modifier.padding(16.dp))
    } else {
      LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(bundle.notifications, key = { it.id }) { n ->
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = if (n.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth().clickable {
              if (n.refType == "FUEL" || n.refType == "EXPENSE") onNavigate(AppRoutes.APPROVALS_QUEUE)
            }
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(n.title, fontWeight = FontWeight.Bold)
              Text(n.body, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }
  }
}

@Composable
fun ApprovalsQueueScreen(
  bundle: FleetDataBundle,
  onApproveFuel: (com.example.model.FuelEntry) -> Unit,
  onRejectFuel: (String, String) -> Unit,
  onApproveExpense: (String) -> Unit,
  onRejectExpense: (String, String) -> Unit,
  onBack: () -> Unit
) {
  val semantic = LocalSemanticColors.current
  val pendingFuels = bundle.fuelEntries.filter { it.approvalStatus == "PENDING" }
  val pendingExp = bundle.expenses.filter { it.approvalStatus == "PENDING" }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Approvals Queue (S-145)", onBack = onBack)
    if (pendingFuels.isEmpty() && pendingExp.isEmpty()) {
      EmptyStateCard("No driver entries awaiting approval.", "Back", onBack, modifier = Modifier.padding(16.dp))
    } else {
      LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(pendingFuels, key = { it.id }) { f ->
          val trk = bundle.trucks.firstOrNull { it.id == f.truckId }
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Diesel Entry • ${trk?.regNo ?: "-"}", fontWeight = FontWeight.Bold)
              Text("${f.litres}L @ ${IndianFormatting.formatInr(f.ratePaise)} = ${IndianFormatting.formatInr(f.amountPaise)} • Odo ${f.odometer} km")
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onApproveFuel(f) }, colors = ButtonDefaults.buttonColors(containerColor = semantic.success, contentColor = semantic.onSuccess), modifier = Modifier.weight(1f)) { Text("Approve") }
                OutlinedButton(onClick = { onRejectFuel(f.id, "Slip mismatch") }, modifier = Modifier.weight(1f)) { Text("Reject", color = semantic.danger) }
              }
            }
          }
        }
        items(pendingExp, key = { it.id }) { e ->
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Expense • ${e.category}", fontWeight = FontWeight.Bold)
              Text("${e.expDate} • ${IndianFormatting.formatInr(e.amountPaise)} • ${e.notes}")
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onApproveExpense(e.id) }, colors = ButtonDefaults.buttonColors(containerColor = semantic.success, contentColor = semantic.onSuccess), modifier = Modifier.weight(1f)) { Text("Approve") }
                OutlinedButton(onClick = { onRejectExpense(e.id, "Bill required") }, modifier = Modifier.weight(1f)) { Text("Reject", color = semantic.danger) }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun StaffRolesScreen(bundle: FleetDataBundle, onSaveStaff: (StaffMember) -> Unit, onBack: () -> Unit) {
  var showAdd by remember { mutableStateOf(false) }
  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Staff & Roles Matrix (S-146)", onBack = onBack, actions = { TextButton(onClick = { showAdd = true }) { Text("+ Staff") } })
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      item {
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Default Role Permissions (Part 10)", fontWeight = FontWeight.Bold)
            Text("• Owner: Full View/Add/Edit/Delete + Archive")
            Text("• Manager: Fleet/Trips/Approvals (Cancel needs owner)")
            Text("• Accountant: Ledgers/Cashbook/P&L/Invoices/Audit")
            Text("• Driver: Own trips, POD, Pending diesel/expense entries")
          }
        }
      }
      items(bundle.staff, key = { it.id }) { s ->
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
            Column {
              Text(s.name, fontWeight = FontWeight.Bold)
              Text("${s.mobile} • ${s.role}", style = MaterialTheme.typography.bodySmall)
            }
            StatusBadge(if (s.active) "ACTIVE" else "INACTIVE", BadgeTone.SUCCESS)
          }
        }
      }
    }
  }
  if (showAdd) {
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("MANAGER") }
    AlertDialog(
      onDismissRequest = { showAdd = false },
      title = { Text("Add Staff Member (S-147)", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, singleLine = true)
          OutlinedTextField(value = mobile, onValueChange = { mobile = it.filter(Char::isDigit).take(10) }, label = { Text("Mobile *") }, singleLine = true)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = role == "MANAGER", onClick = { role = "MANAGER" }, label = { Text("Manager") })
            FilterChip(selected = role == "ACCOUNTANT", onClick = { role = "ACCOUNTANT" }, label = { Text("Accountant") })
          }
        }
      },
      dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
      confirmButton = {
        Button(onClick = {
          if (name.trim().length >= 2 && mobile.length >= 6) {
            onSaveStaff(StaffMember(name = name.trim(), mobile = mobile, role = role))
            showAdd = false
          }
        }) { Text("Save") }
      }
    )
  }
}

@Composable
fun AuditLogScreen(bundle: FleetDataBundle, onBack: () -> Unit) {
  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Activity / Audit Log (S-149)", onBack = onBack)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      items(bundle.auditLogs, key = { it.id }) { log ->
        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text("${log.entity} • ${log.action} (${log.actorName})", fontWeight = FontWeight.Bold)
            Text(log.summary, style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    }
  }
}

@Composable
fun SettingsScreen(
  bundle: FleetDataBundle,
  localSettings: LocalAppSettings,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetLargeText: (Boolean) -> Unit,
  onSetPin: (String) -> Unit,
  onUpdateBusiness: (Business) -> Unit,
  onSwitchToDriverMode: () -> Unit,
  onSignOut: () -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val biz = bundle.activeBusiness
  var bizName by remember(biz?.id) { mutableStateOf(biz?.name ?: "") }
  var biltyPrefix by remember(biz?.id) { mutableStateOf(biz?.biltyPrefix ?: "TK") }
  var hideFreight by remember(biz?.id) { mutableStateOf(biz?.hideFreightFromDriver ?: true) }
  var pinInput by remember { mutableStateOf(localSettings.pinCode) }

  Column(Modifier.fillMaxSize()) {
    FleetTopAppBar("Settings & Profile (S-163)", onBack = onBack)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
      Text("Language (S-165)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppLanguage.entries.forEach { lang ->
          FilterChip(selected = localSettings.language == lang, onClick = { onSetLanguage(lang) }, label = { Text(lang.displayName) })
        }
      }
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("Large Text Accessibility Mode", style = MaterialTheme.typography.bodyLarge)
        Switch(checked = localSettings.largeText, onCheckedChange = onSetLargeText)
      }

      if (biz != null) {
        Text("Business Profile (S-164)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = bizName, onValueChange = { bizName = it }, label = { Text("Business Name") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = biltyPrefix, onValueChange = { biltyPrefix = it.uppercase().take(8) }, label = { Text("Bilty Prefix") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
          Text("Hide Freight from Driver App", style = MaterialTheme.typography.bodyLarge)
          Switch(checked = hideFreight, onCheckedChange = { hideFreight = it })
        }
        Button(onClick = { onUpdateBusiness(biz.copy(name = bizName.trim(), biltyPrefix = biltyPrefix.ifBlank { "TK" }, hideFreightFromDriver = hideFreight)) }) {
          Text("Save Business Settings")
        }
      }

      Text("Security PIN (S-166)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = pinInput, onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it }, label = { Text("4-Digit PIN (blank = off)") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = { onSetPin(pinInput) }) { Text("Save PIN") }
      }

      OutlinedButton(onClick = {
        val csv = "Trips,${bundle.trips.size}\nTrucks,${bundle.trucks.size}\nDrivers,${bundle.drivers.size}\nCustomers,${bundle.customers.size}\n"
        PdfAndShareHelper.exportCsvAndShare(context, "truckkhata_backup.csv", csv, "Backup CSV (S-167)")
      }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Export Data Backup CSV (S-167)") }

      OutlinedButton(onClick = onSwitchToDriverMode, modifier = Modifier.fillMaxWidth().height(48.dp)) {
        Text("Switch to Driver Mode")
      }

      Button(
        onClick = onSignOut,
        colors = ButtonDefaults.buttonColors(containerColor = LocalSemanticColors.current.danger, contentColor = LocalSemanticColors.current.onDanger),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("settings_logout_btn")
      ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Sign Out", fontWeight = FontWeight.Bold)
      }
    }
  }
}
