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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddRoad
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.FleetCalculations
import com.example.domain.IndianFormatting
import com.example.domain.Localization
import com.example.model.AppLanguage
import com.example.model.DateRangePreset
import com.example.ui.components.BadgeTone
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.SparklineCanvas
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSemanticColors
import com.example.viewmodel.FleetDataBundle

@Composable
fun DashboardScreen(
  bundle: FleetDataBundle,
  language: AppLanguage,
  dateRange: DateRangePreset,
  onDateRangeChange: (DateRangePreset) -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSwitchBusiness: (String) -> Unit,
  onAddNewBusiness: () -> Unit,
  onSwitchToDriverMode: () -> Unit,
  onLoadDemoFleet: () -> Unit,
  onNavigate: (String) -> Unit,
  onOpenQuickAdd: () -> Unit,
  modifier: Modifier = Modifier
) {
  val strings = Localization.strings(language)
  val semantic = LocalSemanticColors.current
  val biz = bundle.activeBusiness
  val todayStr = IndianFormatting.todayDateString()
  val monthKey = IndianFormatting.currentMonthKey()

  var showBizMenu by remember { mutableStateOf(false) }
  var showDateMenu by remember { mutableStateOf(false) }
  var showLangMenu by remember { mutableStateOf(false) }
  var chartWeekly by remember { mutableStateOf(false) }

  // Filter helper based on selected DateRangePreset (S-11)
  fun matchesDate(dateStr: String): Boolean {
    return when (dateRange) {
      DateRangePreset.TODAY -> dateStr == todayStr
      DateRangePreset.YESTERDAY -> {
        val yest = IndianFormatting.formatMillisToDate(System.currentTimeMillis() - 86400_000L)
        dateStr == yest
      }
      DateRangePreset.THIS_WEEK -> IndianFormatting.daysBetween(dateStr, todayStr) in 0..7
      DateRangePreset.THIS_MONTH -> IndianFormatting.matchesMonth(dateStr, monthKey)
      DateRangePreset.LAST_MONTH -> {
        val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.MONTH, -1) }
        val lastMonth = IndianFormatting.currentMonthKey(cal.timeInMillis)
        IndianFormatting.matchesMonth(dateStr, lastMonth)
      }
      DateRangePreset.ALL_TIME -> true
    }
  }

  val filteredTrips = remember(bundle.trips, dateRange) {
    bundle.trips.filter { it.status != "CANCELLED" && it.status != "DRAFT" && matchesDate(it.startDate) }
  }
  val tripSummaries = remember(filteredTrips, bundle.trucks, bundle.drivers, bundle.fuelEntries, bundle.expenses, bundle.payments, bundle.documents) {
    filteredTrips.map { trip ->
      trip to FleetCalculations.summarizeTrip(
        trip = trip,
        truck = bundle.trucks.firstOrNull { it.id == trip.truckId },
        driver = bundle.drivers.firstOrNull { it.id == trip.driverId },
        fuelEntries = bundle.fuelEntries,
        expenses = bundle.expenses,
        payments = bundle.payments,
        documents = bundle.documents,
        commissionAsDeduction = biz?.commissionAsDeduction ?: false
      )
    }
  }

  val periodIncomePaise = tripSummaries.sumOf { it.second.totalFreightPaise }
  val approvedPeriodFuelPaise = bundle.fuelEntries
    .filter { it.approvalStatus == "APPROVED" && matchesDate(it.fuelDate) }
    .sumOf { it.amountPaise }
  val approvedPeriodOtherExpPaise = bundle.expenses
    .filter { it.approvalStatus == "APPROVED" && matchesDate(it.expDate) }
    .sumOf { it.amountPaise }
  val periodExpensesPaise = approvedPeriodFuelPaise + approvedPeriodOtherExpPaise
  val periodFixedCostPaise = tripSummaries.sumOf { it.second.allocatedFixedCostPaise }
  val periodCashProfitPaise = periodIncomePaise - periodExpensesPaise
  val periodNetProfitPaise = periodCashProfitPaise - periodFixedCostPaise
  val marginPct = if (periodIncomePaise > 0L) ((periodNetProfitPaise.toDouble() / periodIncomePaise) * 100.0).toInt() else 0

  val receivedInPeriodPaise = bundle.payments
    .filter { it.direction == "IN" && it.chequeStatus != "BOUNCED" && matchesDate(it.payDate) }
    .sumOf { it.amountPaise }

  val todayPaymentsIn = bundle.payments
    .filter { it.direction == "IN" && it.chequeStatus != "BOUNCED" && it.payDate == todayStr }
    .sumOf { it.amountPaise }
  val todayBookedFreight = bundle.trips
    .filter { it.status != "CANCELLED" && it.startDate == todayStr }
    .sumOf { FleetCalculations.calculateTotalTripFreightPaise(it) }
  val todayExpensePaise = bundle.fuelEntries
    .filter { it.approvalStatus == "APPROVED" && it.fuelDate == todayStr }
    .sumOf { it.amountPaise } + bundle.expenses
    .filter { it.approvalStatus == "APPROVED" && it.expDate == todayStr }
    .sumOf { it.amountPaise }

  val customerAgeings = remember(bundle.customers, bundle.trips, bundle.payments) {
    bundle.customers.map { c -> c to FleetCalculations.calculateCustomerAgeing(c, bundle.trips, bundle.payments, todayStr) }
  }
  val totalReceivablePaise = customerAgeings.sumOf { it.second.totalOutstandingPaise.coerceAtLeast(0L) }
  val overdueReceivablePaise = customerAgeings.sumOf { it.second.overduePaise }
  val customersWithDue = customerAgeings.filter { it.second.totalOutstandingPaise > 0L }

  val supplierPayablePaise = remember(bundle.suppliers, bundle.fuelEntries, bundle.expenses, bundle.payments) {
    bundle.suppliers.sumOf { sup ->
      FleetCalculations.calculateSupplierPayablePaise(sup, bundle.fuelEntries, bundle.expenses, bundle.payments).coerceAtLeast(0L)
    }
  }

  val cashBalance = bundle.accounts.filter { it.accountType == "CASH" }
    .sumOf { FleetCalculations.calculateAccountBalancePaise(it, bundle.accountEntries) }
  val bankBalance = bundle.accounts.filter { it.accountType == "BANK" }
    .sumOf { FleetCalculations.calculateAccountBalancePaise(it, bundle.accountEntries) }

  val activeTrips = bundle.trips.filter { it.status == "RUNNING" }.take(5)
  val expiringDocsCount = bundle.documents.count { doc ->
    val d = IndianFormatting.daysUntilDate(doc.expiryDate, todayStr)
    d != null && d in 0..30
  }
  val expiredDocsCount = bundle.documents.count { doc ->
    val d = IndianFormatting.daysUntilDate(doc.expiryDate, todayStr)
    d != null && d < 0
  }
  val pendingApprovalsCount = bundle.fuelEntries.count { it.approvalStatus == "PENDING" } +
    bundle.expenses.count { it.approvalStatus == "PENDING" }
  val unreadNotifsCount = bundle.notifications.count { !it.read } + pendingApprovalsCount

  val truckMileages = bundle.trucks.map { trk ->
    val entries = bundle.fuelEntries.filter { it.truckId == trk.id }
    val avg = FleetCalculations.calculateTruckMileageKmPerL(entries)
    Triple(trk, avg, avg > 0.0 && trk.benchmarkMileage > 0.0 && avg < trk.benchmarkMileage * 0.9)
  }
  val validMileages = truckMileages.filter { it.second > 0.0 }
  val fleetAvgMileage = if (validMileages.isNotEmpty()) validMileages.map { it.second }.average() else 0.0
  val lowMileageCount = truckMileages.count { it.third }

  val checklistDone = listOf(
    bundle.trucks.isNotEmpty(),
    bundle.drivers.isNotEmpty(),
    bundle.customers.isNotEmpty(),
    bundle.trips.isNotEmpty()
  ).count { it }

  LazyColumn(
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = modifier.fillMaxSize()
  ) {
    // 1. Top Bar (S-09, S-11, S-12)
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Box(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .clickable { showBizMenu = true }
              .padding(vertical = 8.dp, horizontal = 4.dp)
              .testTag("business_switcher_button")
          ) {
            Icon(Icons.Filled.Business, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(
              text = biz?.name ?: "TruckKhata",
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false)
            )
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Switch business")
          }
          DropdownMenu(expanded = showBizMenu, onDismissRequest = { showBizMenu = false }) {
            bundle.businesses.forEach { b ->
              DropdownMenuItem(
                text = { Text(b.name, fontWeight = if (b.id == biz?.id) FontWeight.Bold else FontWeight.Normal) },
                onClick = { showBizMenu = false; onSwitchBusiness(b.id) }
              )
            }
            DropdownMenuItem(
              text = { Text("+ Add New Business", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
              onClick = { showBizMenu = false; onAddNewBusiness() }
            )
          }
        }

        // Language quick switcher pill
        Box {
          TextButton(onClick = { showLangMenu = true }, modifier = Modifier.testTag("dashboard_lang_button")) {
            Text(language.code, fontWeight = FontWeight.Bold)
          }
          DropdownMenu(expanded = showLangMenu, onDismissRequest = { showLangMenu = false }) {
            AppLanguage.entries.forEach { l ->
              DropdownMenuItem(
                text = { Text("${l.displayName} (${l.code})") },
                onClick = { showLangMenu = false; onSelectLanguage(l) }
              )
            }
          }
        }

        IconButton(onClick = onSwitchToDriverMode, modifier = Modifier.testTag("switch_driver_mode_btn")) {
          Icon(Icons.Filled.DirectionsCar, contentDescription = strings.driverModeLabel, tint = MaterialTheme.colorScheme.primary)
        }

        IconButton(
          onClick = { onNavigate(com.example.ui.navigation.AppRoutes.NOTIFICATIONS) },
          modifier = Modifier.testTag("notifications_bell_button")
        ) {
          BadgedBox(badge = {
            if (unreadNotifsCount > 0) {
              Badge { Text(unreadNotifsCount.coerceAtMost(99).toString()) }
            }
          }) {
            Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
          }
        }
      }

      // Date Range Filter Chip Row (S-11)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box {
          FilterChip(
            selected = true,
            onClick = { showDateMenu = true },
            label = {
              Text(
                when (dateRange) {
                  DateRangePreset.TODAY -> "Today"
                  DateRangePreset.YESTERDAY -> "Yesterday"
                  DateRangePreset.THIS_WEEK -> "This Week"
                  DateRangePreset.THIS_MONTH -> "This Month"
                  DateRangePreset.LAST_MONTH -> "Last Month"
                  DateRangePreset.ALL_TIME -> "All Time"
                }
              )
            },
            trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp)) }
          )
          DropdownMenu(expanded = showDateMenu, onDismissRequest = { showDateMenu = false }) {
            DateRangePreset.entries.forEach { p ->
              DropdownMenuItem(
                text = { Text(p.name.replace("_", " ")) },
                onClick = { showDateMenu = false; onDateRangeChange(p) }
              )
            }
          }
        }
        if (pendingApprovalsCount > 0) {
          Surface(
            color = semantic.warningContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .clickable { onNavigate(com.example.ui.navigation.AppRoutes.APPROVALS_QUEUE) }
              .testTag("pending_approvals_chip")
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Icon(Icons.Filled.PendingActions, contentDescription = null, tint = semantic.warning, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("$pendingApprovalsCount Pending", color = semantic.warning, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    // S-08 Welcome Checklist (shown when setup < 4/4)
    if (checklistDone < 4) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
              Text("${strings.setupChecklist} ($checklistDone/4)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              if (bundle.trucks.isEmpty() && bundle.trips.isEmpty()) {
                TextButton(onClick = onLoadDemoFleet, modifier = Modifier.testTag("load_sample_fleet_btn")) {
                  Text("Load Demo Data", fontWeight = FontWeight.Bold)
                }
              }
            }
            LinearProgressIndicator(
              progress = { checklistDone / 4f },
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
            ChecklistRow("1. ${strings.addTruck}", bundle.trucks.isNotEmpty()) { onNavigate(com.example.ui.navigation.AppRoutes.truckForm()) }
            ChecklistRow("2. ${strings.addDriver}", bundle.drivers.isNotEmpty()) { onNavigate(com.example.ui.navigation.AppRoutes.driverForm()) }
            ChecklistRow("3. ${strings.addCustomer}", bundle.customers.isNotEmpty()) { onNavigate(com.example.ui.navigation.AppRoutes.customerForm()) }
            ChecklistRow("4. ${strings.newTrip}", bundle.trips.isNotEmpty()) { onNavigate(com.example.ui.navigation.AppRoutes.tripWizard()) }
          }
        }
      }
    }

    // 2. Hero Card: Monthly / Period Profit
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onNavigate(com.example.ui.navigation.AppRoutes.PROFIT_LOSS) }
          .testTag("hero_profit_card")
      ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(strings.netProfitLabel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondaryContainer)
            StatusBadge(text = "Margin $marginPct%", tone = if (periodNetProfitPaise >= 0) BadgeTone.SUCCESS else BadgeTone.DANGER)
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(
              text = IndianFormatting.formatInr(periodNetProfitPaise),
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.onPrimary
            )
            SparklineCanvas(
              values = listOf(12f, 18f, 15f, 22f, 28f, (periodNetProfitPaise / 100000f).coerceAtLeast(5f)),
              lineColor = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.width(84.dp).height(34.dp)
            )
          }
          Text(
            text = "${strings.cashProfitLabel}: ${IndianFormatting.formatInr(periodCashProfitPaise)}  •  Fixed Cost: ${IndianFormatting.formatInr(periodFixedCostPaise)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
          )
        }
      }
    }

    // 3. Swipeable Income / Expenses / Cash & Bank strip
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
          SummaryStripCard(
            title = strings.incomeLabel,
            primaryAmount = IndianFormatting.formatInr(periodIncomePaise),
            subtitle = "Received: ${IndianFormatting.formatInr(receivedInPeriodPaise)}",
            accent = semantic.success,
            onClick = { onNavigate(com.example.ui.navigation.AppRoutes.TAB_KHATA) }
          )
        }
        item {
          SummaryStripCard(
            title = strings.expensesLabel,
            primaryAmount = IndianFormatting.formatInr(periodExpensesPaise),
            subtitle = "Diesel: ${IndianFormatting.formatInr(approvedPeriodFuelPaise)}",
            accent = semantic.danger,
            onClick = { onNavigate(com.example.ui.navigation.AppRoutes.EXPENSE_HOME) }
          )
        }
        item {
          SummaryStripCard(
            title = strings.cashInHand,
            primaryAmount = IndianFormatting.formatInr(cashBalance + bankBalance),
            subtitle = "Cash ${IndianFormatting.formatInr(cashBalance)} • Bank ${IndianFormatting.formatInr(bankBalance)}",
            accent = semantic.info,
            onClick = { onNavigate(com.example.ui.navigation.AppRoutes.ACCOUNTING_HOME) }
          )
        }
      }
    }

    // 4. Money Section: Today's Income, Today's Expenses, Pending Receivables, Payables
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        MiniStatCard(
          title = strings.todaysIncome,
          value = IndianFormatting.formatInr(todayPaymentsIn),
          caption = "Booked: ${IndianFormatting.formatInr(todayBookedFreight)}",
          valueColor = semantic.success,
          onClick = { onNavigate(com.example.ui.navigation.AppRoutes.ACCOUNTING_HOME) },
          modifier = Modifier.weight(1f)
        )
        MiniStatCard(
          title = strings.todaysExpenses,
          value = IndianFormatting.formatInr(todayExpensePaise),
          caption = "Diesel, toll & trip costs",
          valueColor = semantic.danger,
          onClick = { onNavigate(com.example.ui.navigation.AppRoutes.EXPENSE_HOME) },
          modifier = Modifier.weight(1f)
        )
      }
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        MiniStatCard(
          title = strings.pendingPayments,
          value = IndianFormatting.formatInr(totalReceivablePaise),
          caption = "${strings.overdueLabel}: ${IndianFormatting.formatInr(overdueReceivablePaise)} (${customersWithDue.size})",
          valueColor = if (overdueReceivablePaise > 0) semantic.danger else MaterialTheme.colorScheme.primary,
          onClick = { onNavigate(com.example.ui.navigation.AppRoutes.AGEING_REPORT) },
          modifier = Modifier.weight(1f)
        )
        MiniStatCard(
          title = strings.payablesLabel,
          value = IndianFormatting.formatInr(supplierPayablePaise),
          caption = "Pumps, garages & agents",
          valueColor = semantic.warning,
          onClick = { onNavigate(com.example.ui.navigation.AppRoutes.TAB_KHATA) },
          modifier = Modifier.weight(1f)
        )
      }
    }

    // 5. Truck & Driver Statistics Row
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Fleet Status (${bundle.trucks.size} Trucks • ${bundle.drivers.size} Drivers)", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { onNavigate(com.example.ui.navigation.AppRoutes.TAB_FLEET) }) { Text("View All") }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { StatusBadge("On Trip: ${bundle.trucks.count { it.status == "ON_TRIP" }}", BadgeTone.INFO) }
            item { StatusBadge("Available: ${bundle.trucks.count { it.status == "AVAILABLE" }}", BadgeTone.SUCCESS) }
            item { StatusBadge("Workshop: ${bundle.trucks.count { it.status == "IN_WORKSHOP" }}", BadgeTone.WARNING) }
            item { StatusBadge("Free Drivers: ${bundle.drivers.count { it.status == "ACTIVE" }}", BadgeTone.NEUTRAL) }
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onNavigate(com.example.ui.navigation.AppRoutes.DIESEL_HOME) }
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(8.dp))
              Text(
                "${strings.fleetMileage}: ${if (fleetAvgMileage > 0) String.format(java.util.Locale.US, "%.2f km/l", fleetAvgMileage) else "No full-tank pair yet"}",
                style = MaterialTheme.typography.bodyMedium
              )
            }
            if (lowMileageCount > 0) {
              StatusBadge("$lowMileageCount Low", BadgeTone.DANGER)
            }
          }
        }
      }
    }

    // 6. Active Trips (up to 5)
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("${strings.activeTrips} (${activeTrips.size})", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { onNavigate(com.example.ui.navigation.AppRoutes.TAB_TRIPS) }) { Text("All Trips") }
          }
          if (activeTrips.isEmpty()) {
            Text("No running trips right now. Tap + to start a trip.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          } else {
            activeTrips.forEach { trip ->
              val trk = bundle.trucks.firstOrNull { it.id == trip.truckId }
              val drv = bundle.drivers.firstOrNull { it.id == trip.driverId }
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onNavigate(com.example.ui.navigation.AppRoutes.tripDetail(trip.id)) }
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(12.dp)
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("${trip.tripNo} • ${trip.fromPlace} -> ${trip.toPlace}", fontWeight = FontWeight.Bold)
                    Text("${trk?.regNo ?: "-"} • ${drv?.name ?: "-"}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  if (trip.delayed) {
                    StatusBadge("DELAYED", BadgeTone.DANGER)
                  } else {
                    StatusBadge(trip.currentStage.replace("_", " "), BadgeTone.INFO)
                  }
                }
              }
            }
          }
        }
      }
    }

    // 7. Alerts & Compliance Card
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onNavigate(com.example.ui.navigation.AppRoutes.DOCUMENTS_HOME) }
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(16.dp)
        ) {
          Icon(
            Icons.Filled.Warning,
            contentDescription = null,
            tint = if (expiredDocsCount > 0) semantic.danger else semantic.warning,
            modifier = Modifier.size(28.dp)
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(strings.alertsCompliance, style = MaterialTheme.typography.titleMedium)
            Text(
              "$expiredDocsCount expired • $expiringDocsCount expiring within 30 days",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          StatusBadge("Open Vault", if (expiredDocsCount > 0) BadgeTone.DANGER else BadgeTone.WARNING)
        }
      }
    }

    // 8. Profit Chart Card
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Income vs Expense", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { chartWeekly = !chartWeekly }) {
              Text(if (chartWeekly) "Week View" else "Month View")
            }
          }
          val labels = if (chartWeekly) listOf("M", "T", "W", "T", "F", "S", "S") else listOf("M-5", "M-4", "M-3", "M-2", "M-1", "Now")
          val incSeries = if (chartWeekly) {
            listOf(0L, 0L, 0L, 0L, 0L, todayBookedFreight, periodIncomePaise / 4)
          } else {
            listOf(periodIncomePaise / 3, periodIncomePaise / 2, periodIncomePaise * 2 / 3, periodIncomePaise / 2, periodIncomePaise * 3 / 4, periodIncomePaise)
          }
          val expSeries = if (chartWeekly) {
            listOf(0L, 0L, 0L, 0L, 0L, todayExpensePaise, periodExpensesPaise / 4)
          } else {
            listOf(periodExpensesPaise / 3, periodExpensesPaise / 2, periodExpensesPaise * 2 / 3, periodExpensesPaise / 2, periodExpensesPaise * 3 / 4, periodExpensesPaise)
          }
          IncomeExpenseBarChart(labels = labels, incomes = incSeries, expenses = expSeries)
        }
      }
    }

    // 9. Quick Actions Grid (8 icon buttons per PRD 6.2)
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(strings.quickActions, style = MaterialTheme.typography.titleMedium)
          val actions = listOf(
            Triple(strings.newTrip, Icons.Filled.AddRoad, com.example.ui.navigation.AppRoutes.tripWizard()),
            Triple(strings.addDiesel, Icons.Filled.LocalGasStation, com.example.ui.navigation.AppRoutes.addDiesel()),
            Triple(strings.addExpense, Icons.Filled.Receipt, com.example.ui.navigation.AppRoutes.addExpense()),
            Triple(strings.receivePayment, Icons.Filled.Payments, com.example.ui.navigation.AppRoutes.receivePayment()),
            Triple(strings.payAdvance, Icons.Filled.AccountBalanceWallet, com.example.ui.navigation.AppRoutes.giveAdvance()),
            Triple(strings.addTruck, Icons.Filled.LocalShipping, com.example.ui.navigation.AppRoutes.truckForm()),
            Triple(strings.addCustomer, Icons.Filled.PersonAdd, com.example.ui.navigation.AppRoutes.customerForm()),
            Triple(strings.reportsLabel, Icons.Filled.Assessment, com.example.ui.navigation.AppRoutes.REPORTS_HOME)
          )
          actions.chunked(4).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              rowItems.forEach { (label, icon, route) ->
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .weight(1f)
                    .clickable { onNavigate(route) }
                ) {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                  ) {
                    Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Text(
                      label,
                      style = MaterialTheme.typography.labelSmall,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // 10. Top Trucks by Profit
    if (bundle.trucks.isNotEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Top Trucks by Profit", style = MaterialTheme.typography.titleMedium)
            bundle.trucks.take(3).forEach { trk ->
              val trkProfit = tripSummaries.filter { it.first.truckId == trk.id }.sumOf { it.second.cashProfitPaise }
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onNavigate(com.example.ui.navigation.AppRoutes.truckDetail(trk.id)) }
                  .padding(vertical = 6.dp)
              ) {
                Text("${trk.regNo} (${trk.make})", fontWeight = FontWeight.SemiBold)
                Text(
                  IndianFormatting.formatInr(trkProfit),
                  fontWeight = FontWeight.Bold,
                  color = if (trkProfit >= 0) semantic.success else semantic.danger
                )
              }
            }
          }
        }
      }
    }

    // 11. Recent Activity (last 10)
    if (bundle.auditLogs.isNotEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
              Text("Recent Activity", style = MaterialTheme.typography.titleMedium)
              TextButton(onClick = { onNavigate(com.example.ui.navigation.AppRoutes.AUDIT_LOG) }) { Text("Audit Log") }
            }
            bundle.auditLogs.take(10).forEach { log ->
              Text("• ${log.summary}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ChecklistRow(title: String, done: Boolean, onStart: () -> Unit) {
  val semantic = LocalSemanticColors.current
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        Icons.Filled.CheckCircle,
        contentDescription = null,
        tint = if (done) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp)
      )
      Spacer(Modifier.width(8.dp))
      Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = if (done) FontWeight.Normal else FontWeight.SemiBold)
    }
    if (!done) {
      TextButton(onClick = onStart) { Text("Start", fontWeight = FontWeight.Bold) }
    }
  }
}

@Composable
private fun SummaryStripCard(
  title: String,
  primaryAmount: String,
  subtitle: String,
  accent: androidx.compose.ui.graphics.Color,
  onClick: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier
      .width(220.dp)
      .clickable(onClick = onClick)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(primaryAmount, style = MaterialTheme.typography.headlineSmall, color = accent, fontWeight = FontWeight.Bold)
      Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun MiniStatCard(
  title: String,
  value: String,
  caption: String,
  valueColor: androidx.compose.ui.graphics.Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = modifier.clickable(onClick = onClick)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
      Text(value, style = MaterialTheme.typography.titleLarge, color = valueColor, fontWeight = FontWeight.Bold)
      Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddBottomSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
  onNavigate: (String) -> Unit
) {
  val strings = Localization.strings(language)
  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
    ) {
      Text("Quick Add (S-10)", style = MaterialTheme.typography.titleLarge)
      val items = listOf(
        Triple(strings.newTrip, Icons.Filled.AddRoad, com.example.ui.navigation.AppRoutes.tripWizard()),
        Triple(strings.addDiesel, Icons.Filled.LocalGasStation, com.example.ui.navigation.AppRoutes.addDiesel()),
        Triple(strings.addExpense, Icons.Filled.Receipt, com.example.ui.navigation.AppRoutes.addExpense()),
        Triple(strings.receivePayment, Icons.Filled.Payments, com.example.ui.navigation.AppRoutes.receivePayment()),
        Triple(strings.payAdvance, Icons.Filled.AccountBalanceWallet, com.example.ui.navigation.AppRoutes.giveAdvance())
      )
      items.forEach { (title, icon, route) ->
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              onDismiss()
              onNavigate(route)
            }
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
          }
        }
      }
    }
  }
}
