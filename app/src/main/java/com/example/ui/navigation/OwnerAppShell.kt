package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.LocalAppSettings
import com.example.domain.Localization
import com.example.model.AppLanguage
import com.example.model.DateRangePreset
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GreenToastBanner
import com.example.ui.screens.AccountingHomeScreen
import com.example.ui.screens.AddDieselScreen
import com.example.ui.screens.AddExpenseScreen
import com.example.ui.screens.AgeingReportScreen
import com.example.ui.screens.ApprovalsQueueScreen
import com.example.ui.screens.AuditLogScreen
import com.example.ui.screens.BiltyInvoiceHomeScreen
import com.example.ui.screens.BookingsHomeScreen
import com.example.ui.screens.BusinessSetupScreen
import com.example.ui.screens.ChallansHomeScreen
import com.example.ui.screens.ChequeTrackerScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomerFormScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DieselHomeScreen
import com.example.ui.screens.DocumentsHomeScreen
import com.example.ui.screens.DriverDetailScreen
import com.example.ui.screens.DriverFormScreen
import com.example.ui.screens.ExpenseHomeScreen
import com.example.ui.screens.FastagImportScreen
import com.example.ui.screens.FleetHubScreen
import com.example.ui.screens.GiveDriverAdvanceScreen
import com.example.ui.screens.KhataHubScreen
import com.example.ui.screens.MaintenanceHubScreen
import com.example.ui.screens.MakePaymentScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PayrollHomeScreen
import com.example.ui.screens.ProfitLossScreen
import com.example.ui.screens.QuickAddBottomSheet
import com.example.ui.screens.ReceivePaymentScreen
import com.example.ui.screens.ReportsHomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffRolesScreen
import com.example.ui.screens.SupplierDetailScreen
import com.example.ui.screens.TripDetailScreen
import com.example.ui.screens.TripListScreen
import com.example.ui.screens.TripWizardScreen
import com.example.ui.screens.TruckDetailScreen
import com.example.ui.screens.TruckFormScreen
import com.example.viewmodel.FleetDataBundle
import com.example.viewmodel.FleetViewModel

private data class OwnerNavTab(
  val route: String,
  val label: String,
  val icon: ImageVector,
  val testTag: String
)

@Composable
fun OwnerAppShell(
  bundle: FleetDataBundle,
  localSettings: LocalAppSettings,
  dateRange: DateRangePreset,
  isSaving: Boolean,
  toastMessage: String?,
  errorBanner: String?,
  viewModel: FleetViewModel,
  onSignOut: () -> Unit
) {
  val navController = rememberNavController()
  val backStack by navController.currentBackStackEntryAsState()
  val currentRoute = backStack?.destination?.route ?: AppRoutes.TAB_HOME
  val language = localSettings.language
  val strings = Localization.strings(language)
  val biz = bundle.activeBusiness

  var showQuickAdd by remember { mutableStateOf(false) }
  var showAddNewBusiness by remember { mutableStateOf(false) }

  if (showAddNewBusiness) {
    BackHandler { showAddNewBusiness = false }
    BusinessSetupScreen(
      defaultOwnerName = bundle.userProfile?.name.orEmpty(),
      isSaving = isSaving,
      onSaveBusiness = { ownerName, businessName, city, state, businessType, gstin, pan, address, biltyPrefix ->
        viewModel.createBusiness(
          ownerName = ownerName,
          businessName = businessName,
          city = city,
          state = state,
          businessType = businessType,
          gstin = gstin,
          pan = pan,
          address = address,
          biltyPrefix = biltyPrefix,
          fyStartMonth = 4L,
          onSuccess = { showAddNewBusiness = false }
        )
      }
    )
    return
  }

  val rootTabs = remember(language) {
    listOf(
      OwnerNavTab(AppRoutes.TAB_HOME, strings.tabHome, Icons.Filled.Home, "nav_home"),
      OwnerNavTab(AppRoutes.TAB_TRIPS, strings.tabTrips, Icons.Filled.Route, "nav_trips"),
      OwnerNavTab(AppRoutes.TAB_FLEET, strings.tabFleet, Icons.Filled.LocalShipping, "nav_fleet"),
      OwnerNavTab(AppRoutes.TAB_KHATA, strings.tabKhata, Icons.Filled.AccountBalanceWallet, "nav_khata"),
      OwnerNavTab(AppRoutes.TAB_MORE, strings.tabMore, Icons.Filled.GridView, "nav_more")
    )
  }
  val isRootTab = rootTabs.any { it.route == currentRoute }
  val showFab = currentRoute in setOf(AppRoutes.TAB_HOME, AppRoutes.TAB_TRIPS, AppRoutes.TAB_KHATA)

  fun navigateTo(route: String) {
    if (rootTabs.any { it.route == route }) {
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    } else {
      navController.navigate(route) { launchSingleTop = true }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useRail && isRootTab) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.surface,
          modifier = Modifier.fillMaxHeight()
        ) {
          rootTabs.forEach { tab ->
            NavigationRailItem(
              selected = currentRoute == tab.route,
              onClick = { navigateTo(tab.route) },
              icon = { Icon(tab.icon, contentDescription = tab.label) },
              label = { Text(tab.label) },
              modifier = Modifier.testTag(tab.testTag)
            )
          }
        }
      }

      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
          if (!useRail && isRootTab) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
              rootTabs.forEach { tab ->
                NavigationBarItem(
                  selected = currentRoute == tab.route,
                  onClick = { navigateTo(tab.route) },
                  icon = { Icon(tab.icon, contentDescription = tab.label) },
                  label = { Text(tab.label, maxLines = 1) },
                  modifier = Modifier.testTag(tab.testTag)
                )
              }
            }
          }
        },
        floatingActionButton = {
          if (showFab) {
            FloatingActionButton(
              onClick = { showQuickAdd = true },
              shape = CircleShape,
              containerColor = MaterialTheme.colorScheme.secondary,
              contentColor = MaterialTheme.colorScheme.onSecondary,
              modifier = Modifier.testTag("global_quick_add_fab")
            ) {
              Icon(Icons.Filled.Add, contentDescription = "Quick Add")
            }
          }
        },
        modifier = Modifier.weight(1f)
      ) { innerPadding ->
        Box(
          contentAlignment = Alignment.TopCenter,
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        ) {
          OwnerNavHost(
            navController = navController,
            bundle = bundle,
            localSettings = localSettings,
            dateRange = dateRange,
            isSaving = isSaving,
            viewModel = viewModel,
            onNavigate = ::navigateTo,
            onOpenQuickAdd = { showQuickAdd = true },
            onAddNewBusiness = { showAddNewBusiness = true },
            onSignOut = onSignOut,
            modifier = Modifier
              .widthIn(max = 960.dp)
              .fillMaxSize()
          )

          if (errorBanner != null) {
            ErrorBanner(
              message = errorBanner,
              onDismiss = viewModel::clearError,
              modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp)
            )
          }

          GreenToastBanner(
            message = toastMessage,
            onDismiss = viewModel::clearToast,
            modifier = Modifier.align(Alignment.BottomCenter)
          )
        }
      }
    }
  }

  if (showQuickAdd) {
    QuickAddBottomSheet(
      language = language,
      onDismiss = { showQuickAdd = false },
      onNavigate = { route ->
        showQuickAdd = false
        navigateTo(route)
      }
    )
  }
}

@Composable
private fun OwnerNavHost(
  navController: NavHostController,
  bundle: FleetDataBundle,
  localSettings: LocalAppSettings,
  dateRange: DateRangePreset,
  isSaving: Boolean,
  viewModel: FleetViewModel,
  onNavigate: (String) -> Unit,
  onOpenQuickAdd: () -> Unit,
  onAddNewBusiness: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier
) {
  val biz = bundle.activeBusiness ?: return
  val language: AppLanguage = localSettings.language

  NavHost(
    navController = navController,
    startDestination = AppRoutes.TAB_HOME,
    modifier = modifier
  ) {
    composable(AppRoutes.TAB_HOME) {
      DashboardScreen(
        bundle = bundle,
        language = language,
        dateRange = dateRange,
        onDateRangeChange = viewModel::setDateRange,
        onSelectLanguage = viewModel::setLanguage,
        onSwitchBusiness = viewModel::switchBusiness,
        onAddNewBusiness = onAddNewBusiness,
        onSwitchToDriverMode = { viewModel.setActiveMode("DRIVER") },
        onLoadDemoFleet = { viewModel.loadPatelRoadlinesDemo(bundle) },
        onNavigate = onNavigate,
        onOpenQuickAdd = onOpenQuickAdd
      )
    }

    composable(AppRoutes.TAB_TRIPS) {
      TripListScreen(bundle = bundle, language = language, onNavigate = onNavigate)
    }

    composable(AppRoutes.TAB_FLEET) {
      FleetHubScreen(bundle = bundle, language = language, onNavigate = onNavigate)
    }

    composable(AppRoutes.TAB_KHATA) {
      KhataHubScreen(
        bundle = bundle,
        language = language,
        onSaveSupplier = { sup -> viewModel.saveSupplier(biz, sup) },
        onNavigate = onNavigate
      )
    }

    composable(AppRoutes.TAB_MORE) {
      MoreHubScreen(
        bundle = bundle,
        language = language,
        onSwitchToDriverMode = { viewModel.setActiveMode("DRIVER") },
        onNavigate = onNavigate
      )
    }

    composable(
      route = AppRoutes.TRIP_WIZARD_WITH_TRUCK,
      arguments = listOf(
        navArgument("truckId") { type = NavType.StringType; defaultValue = "" },
        navArgument("customerId") { type = NavType.StringType; defaultValue = "" },
        navArgument("bookingId") { type = NavType.StringType; defaultValue = "" },
        navArgument("parentTripId") { type = NavType.StringType; defaultValue = "" }
      )
    ) { entry ->
      TripWizardScreen(
        bundle = bundle,
        initialTruckId = entry.arguments?.getString("truckId").orEmpty(),
        initialCustomerId = entry.arguments?.getString("customerId").orEmpty(),
        initialBookingId = entry.arguments?.getString("bookingId").orEmpty(),
        initialParentTripId = entry.arguments?.getString("parentTripId").orEmpty(),
        isSaving = isSaving,
        onQuickCreateCustomer = { cust, onId -> viewModel.saveCustomer(biz, cust, onId) },
        onCreateTrip = { trip, genBilty, onId ->
          viewModel.createTrip(bundle, trip, genBilty) { newId ->
            navController.popBackStack()
            onNavigate(AppRoutes.tripDetail(newId))
          }
        },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.TRIP_DETAIL) { entry ->
      val tripId = entry.arguments?.getString("tripId").orEmpty()
      TripDetailScreen(
        bundle = bundle,
        tripId = tripId,
        onStartBookedTrip = { t, odo, uri -> viewModel.startBookedTrip(biz, t, odo, uri) },
        onUpdateStage = { id, st, del -> viewModel.updateTripStage(biz, id, st, del) },
        onDeliverPod = { t, endOdo, sq, sp, dq, dp, dd, dc, pod, rn, rp ->
          viewModel.deliverTripWithPod(biz, t, endOdo, sq, sp, dq, dp, dd, dc, pod, rn, rp)
        },
        onCloseTrip = { t, rem, drvSettle, finPay -> viewModel.closeTrip(bundle, t, rem, drvSettle, finPay) },
        onCancelTrip = { t, reason -> viewModel.cancelTrip(biz, t, reason); navController.popBackStack() },
        onNavigate = onNavigate,
        onBack = { navController.popBackStack() }
      )
    }

    composable(
      route = AppRoutes.TRUCK_FORM,
      arguments = listOf(navArgument("truckId") { type = NavType.StringType; defaultValue = "" })
    ) { entry ->
      TruckFormScreen(
        bundle = bundle,
        editTruckId = entry.arguments?.getString("truckId").orEmpty(),
        isSaving = isSaving,
        onSaveTruck = { truck, onDone -> viewModel.saveTruck(biz, truck) { onDone(it) } },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.TRUCK_DETAIL) { entry ->
      TruckDetailScreen(
        bundle = bundle,
        truckId = entry.arguments?.getString("truckId").orEmpty(),
        onArchiveTruck = { trk -> viewModel.archiveTruck(biz, trk) { navController.popBackStack() } },
        onCorrectOdometer = { id, odo, reason -> viewModel.correctOdometer(biz, id, odo, reason) },
        onNavigate = onNavigate,
        onBack = { navController.popBackStack() }
      )
    }

    composable(
      route = AppRoutes.DRIVER_FORM,
      arguments = listOf(navArgument("driverId") { type = NavType.StringType; defaultValue = "" })
    ) { entry ->
      DriverFormScreen(
        bundle = bundle,
        editDriverId = entry.arguments?.getString("driverId").orEmpty(),
        isSaving = isSaving,
        onSaveDriver = { drv, onDone -> viewModel.saveDriver(biz, drv) { onDone(it) } },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.DRIVER_DETAIL) { entry ->
      DriverDetailScreen(
        bundle = bundle,
        driverId = entry.arguments?.getString("driverId").orEmpty(),
        onMarkAttendance = { drvId, dt, st -> viewModel.markAttendance(biz, drvId, dt, st) },
        onAssignTruck = { drvId, trkId -> viewModel.assignTruckToDriver(biz, drvId, trkId) },
        onNavigate = onNavigate,
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.MAINTENANCE_HOME) {
      MaintenanceHubScreen(
        bundle = bundle,
        onAddMaintenance = { rec -> viewModel.addMaintenance(bundle, rec) },
        onMarkBackOnRoad = { mId, tId -> viewModel.markBackOnRoad(biz, mId, tId) },
        onSaveTyre = { tyre -> viewModel.saveTyre(biz, tyre) },
        onUpdateTyre = { id, st, ret -> viewModel.updateTyreStatus(biz, id, st, ret) },
        onSaveSchedule = { sch -> viewModel.saveServiceSchedule(biz, sch) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(
      route = AppRoutes.CUSTOMER_FORM,
      arguments = listOf(navArgument("customerId") { type = NavType.StringType; defaultValue = "" })
    ) { entry ->
      CustomerFormScreen(
        bundle = bundle,
        editCustomerId = entry.arguments?.getString("customerId").orEmpty(),
        isSaving = isSaving,
        onSaveCustomer = { cust, onDone -> viewModel.saveCustomer(biz, cust) { onDone(it) } },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.CUSTOMER_DETAIL) { entry ->
      CustomerDetailScreen(
        bundle = bundle,
        customerId = entry.arguments?.getString("customerId").orEmpty(),
        language = language,
        onNavigate = onNavigate,
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.SUPPLIER_DETAIL) { entry ->
      SupplierDetailScreen(
        bundle = bundle,
        supplierId = entry.arguments?.getString("supplierId").orEmpty(),
        onNavigate = onNavigate,
        onBack = { navController.popBackStack() }
      )
    }

    composable(
      route = AppRoutes.RECEIVE_PAYMENT,
      arguments = listOf(navArgument("customerId") { type = NavType.StringType; defaultValue = "" })
    ) { entry ->
      ReceivePaymentScreen(
        bundle = bundle,
        initialCustomerId = entry.arguments?.getString("customerId").orEmpty(),
        isSaving = isSaving,
        onRecordPayment = { pay, pName, onDone -> viewModel.recordPayment(biz, pay, pName, onDone) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(
      route = AppRoutes.MAKE_PAYMENT,
      arguments = listOf(navArgument("supplierId") { type = NavType.StringType; defaultValue = "" })
    ) { entry ->
      MakePaymentScreen(
        bundle = bundle,
        initialSupplierId = entry.arguments?.getString("supplierId").orEmpty(),
        isSaving = isSaving,
        onRecordPayment = { pay, pName, onDone -> viewModel.recordPayment(biz, pay, pName, onDone) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.CHEQUE_TRACKER) {
      ChequeTrackerScreen(
        bundle = bundle,
        onUpdateChequeStatus = { id, st, chg -> viewModel.updateChequeStatus(biz, id, st, chg) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.AGEING_REPORT) {
      AgeingReportScreen(bundle = bundle, onNavigate = onNavigate, onBack = { navController.popBackStack() })
    }

    composable(AppRoutes.DIESEL_HOME) {
      DieselHomeScreen(bundle = bundle, onNavigate = onNavigate, onBack = { navController.popBackStack() })
    }

    composable(
      route = AppRoutes.ADD_DIESEL,
      arguments = listOf(
        navArgument("tripId") { type = NavType.StringType; defaultValue = "" },
        navArgument("truckId") { type = NavType.StringType; defaultValue = "" }
      )
    ) { entry ->
      AddDieselScreen(
        bundle = bundle,
        initialTripId = entry.arguments?.getString("tripId").orEmpty(),
        initialTruckId = entry.arguments?.getString("truckId").orEmpty(),
        isDriverSubmission = false,
        isSaving = isSaving,
        onSaveFuel = { f, onDone -> viewModel.addFuelEntry(bundle, f, onDone) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.EXPENSE_HOME) {
      ExpenseHomeScreen(bundle = bundle, onNavigate = onNavigate, onBack = { navController.popBackStack() })
    }

    composable(
      route = AppRoutes.ADD_EXPENSE,
      arguments = listOf(
        navArgument("tripId") { type = NavType.StringType; defaultValue = "" },
        navArgument("truckId") { type = NavType.StringType; defaultValue = "" }
      )
    ) { entry ->
      AddExpenseScreen(
        bundle = bundle,
        initialTripId = entry.arguments?.getString("tripId").orEmpty(),
        initialTruckId = entry.arguments?.getString("truckId").orEmpty(),
        isDriverSubmission = false,
        isSaving = isSaving,
        onSaveExpense = { e, onDone -> viewModel.addExpense(bundle, e, onDone) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.FASTAG_IMPORT) {
      FastagImportScreen(
        bundle = bundle,
        onImportRows = { rows, onDone -> viewModel.importFastag(biz, rows) { onDone(it) } },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.PAYROLL_HOME) {
      PayrollHomeScreen(
        bundle = bundle,
        onPaySalary = { sal, dName, accId, mode -> viewModel.paySalary(biz, sal, dName, accId, mode) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(
      route = AppRoutes.GIVE_ADVANCE,
      arguments = listOf(navArgument("driverId") { type = NavType.StringType; defaultValue = "" })
    ) { entry ->
      GiveDriverAdvanceScreen(
        bundle = bundle,
        initialDriverId = entry.arguments?.getString("driverId").orEmpty(),
        isSaving = isSaving,
        onGiveAdvance = { drv, amt, dt, purp, tId, mode, accId, plan, notes ->
          viewModel.giveDriverAdvance(biz, drv, amt, dt, purp, tId, mode, accId, plan, notes)
        },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.ACCOUNTING_HOME) {
      AccountingHomeScreen(
        bundle = bundle,
        onAddBankAccount = { acc -> viewModel.addBankAccount(biz, acc) },
        onAddAccountEntry = { e -> viewModel.addAccountEntry(biz, e) },
        onTransferFunds = { f, t, a, dt, n -> viewModel.transferFunds(biz, f, t, a, dt, n) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.PROFIT_LOSS) {
      ProfitLossScreen(bundle = bundle, onBack = { navController.popBackStack() })
    }

    composable(AppRoutes.REPORTS_HOME) {
      ReportsHomeScreen(bundle = bundle, onNavigate = onNavigate, onBack = { navController.popBackStack() })
    }

    composable(AppRoutes.BOOKINGS_HOME) {
      BookingsHomeScreen(
        bundle = bundle,
        onSaveBooking = { bk -> viewModel.saveBooking(biz, bk) },
        onNavigate = onNavigate,
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.DOCUMENTS_HOME) {
      DocumentsHomeScreen(
        bundle = bundle,
        onSaveDocument = { doc, recExp -> viewModel.saveDocument(bundle, doc, recExp) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.CHALLANS_HOME) {
      ChallansHomeScreen(
        bundle = bundle,
        onSaveChallan = { ch -> viewModel.saveChallan(biz, ch) },
        onUpdateStatus = { id, st -> viewModel.updateChallanStatus(biz, id, st) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.BILTY_INVOICE_HOME) {
      BiltyInvoiceHomeScreen(
        bundle = bundle,
        onGenerateBilty = { b -> viewModel.generateBilty(biz, b) },
        onCreateInvoice = { inv -> viewModel.createInvoice(biz, inv) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.NOTIFICATIONS) {
      NotificationsScreen(
        bundle = bundle,
        onMarkAllRead = { ids -> viewModel.markAllNotificationsRead(biz, ids) },
        onNavigate = onNavigate,
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.APPROVALS_QUEUE) {
      ApprovalsQueueScreen(
        bundle = bundle,
        onApproveFuel = { f -> viewModel.approveFuel(biz, f) },
        onRejectFuel = { id, r -> viewModel.rejectFuel(biz, id, r) },
        onApproveExpense = { id -> viewModel.approveExpense(biz, id) },
        onRejectExpense = { id, r -> viewModel.rejectExpense(biz, id, r) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.STAFF_ROLES) {
      StaffRolesScreen(
        bundle = bundle,
        onSaveStaff = { st -> viewModel.saveStaff(biz, st) },
        onBack = { navController.popBackStack() }
      )
    }

    composable(AppRoutes.AUDIT_LOG) {
      AuditLogScreen(bundle = bundle, onBack = { navController.popBackStack() })
    }

    composable(AppRoutes.SETTINGS) {
      SettingsScreen(
        bundle = bundle,
        localSettings = localSettings,
        onSetLanguage = viewModel::setLanguage,
        onSetLargeText = viewModel::setLargeText,
        onSetPin = viewModel::setPinCode,
        onUpdateBusiness = viewModel::updateBusiness,
        onSwitchToDriverMode = { viewModel.setActiveMode("DRIVER") },
        onSignOut = onSignOut,
        onBack = { navController.popBackStack() }
      )
    }
  }
}
