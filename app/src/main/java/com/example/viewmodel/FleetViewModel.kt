package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthAndBusinessRepository
import com.example.data.FleetMasterRepository
import com.example.data.LocalAppSettings
import com.example.data.PreferencesManager
import com.example.data.TripAndMoneyRepository
import com.example.domain.FastagParsedRow
import com.example.domain.FleetCalculations
import com.example.domain.IndianFormatting
import com.example.model.AccountEntry
import com.example.model.AppLanguage
import com.example.model.AppNotification
import com.example.model.AttendanceRecord
import com.example.model.AuditLog
import com.example.model.BankAccount
import com.example.model.Bilty
import com.example.model.Booking
import com.example.model.Business
import com.example.model.Challan
import com.example.model.ComplianceDocument
import com.example.model.Customer
import com.example.model.DateRangePreset
import com.example.model.Driver
import com.example.model.DriverLedgerEntry
import com.example.model.Expense
import com.example.model.FuelEntry
import com.example.model.Invoice
import com.example.model.MaintenanceRecord
import com.example.model.Payment
import com.example.model.SalaryRecord
import com.example.model.ServiceSchedule
import com.example.model.StaffMember
import com.example.model.Supplier
import com.example.model.Trip
import com.example.model.Truck
import com.example.model.TyreRecord
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FleetDataBundle(
  val userProfile: UserProfile? = null,
  val businesses: List<Business> = emptyList(),
  val activeBusiness: Business? = null,
  val trucks: List<Truck> = emptyList(),
  val drivers: List<Driver> = emptyList(),
  val customers: List<Customer> = emptyList(),
  val suppliers: List<Supplier> = emptyList(),
  val bookings: List<Booking> = emptyList(),
  val trips: List<Trip> = emptyList(),
  val fuelEntries: List<FuelEntry> = emptyList(),
  val expenses: List<Expense> = emptyList(),
  val maintenance: List<MaintenanceRecord> = emptyList(),
  val tyres: List<TyreRecord> = emptyList(),
  val serviceSchedules: List<ServiceSchedule> = emptyList(),
  val payments: List<Payment> = emptyList(),
  val invoices: List<Invoice> = emptyList(),
  val bilties: List<Bilty> = emptyList(),
  val driverLedger: List<DriverLedgerEntry> = emptyList(),
  val attendance: List<AttendanceRecord> = emptyList(),
  val salaries: List<SalaryRecord> = emptyList(),
  val accounts: List<BankAccount> = emptyList(),
  val accountEntries: List<AccountEntry> = emptyList(),
  val documents: List<ComplianceDocument> = emptyList(),
  val challans: List<Challan> = emptyList(),
  val staff: List<StaffMember> = emptyList(),
  val auditLogs: List<AuditLog> = emptyList(),
  val notifications: List<AppNotification> = emptyList()
) {
  val cashAccount: BankAccount? get() = accounts.firstOrNull { it.accountType == "CASH" } ?: accounts.firstOrNull()
  val bankAccount: BankAccount? get() = accounts.firstOrNull { it.accountType == "BANK" } ?: accounts.firstOrNull()
}

private data class FleetMasterPart(
  val trucks: List<Truck> = emptyList(),
  val drivers: List<Driver> = emptyList(),
  val customers: List<Customer> = emptyList(),
  val suppliers: List<Supplier> = emptyList(),
  val bookings: List<Booking> = emptyList(),
  val trips: List<Trip> = emptyList(),
  val fuelEntries: List<FuelEntry> = emptyList(),
  val expenses: List<Expense> = emptyList()
)

private data class FleetSecondaryPart(
  val maintenance: List<MaintenanceRecord> = emptyList(),
  val tyres: List<TyreRecord> = emptyList(),
  val schedules: List<ServiceSchedule> = emptyList(),
  val payments: List<Payment> = emptyList(),
  val invoices: List<Invoice> = emptyList(),
  val bilties: List<Bilty> = emptyList(),
  val driverLedger: List<DriverLedgerEntry> = emptyList(),
  val attendance: List<AttendanceRecord> = emptyList()
)

private data class FleetAdminPart(
  val salaries: List<SalaryRecord> = emptyList(),
  val accounts: List<BankAccount> = emptyList(),
  val accountEntries: List<AccountEntry> = emptyList(),
  val documents: List<ComplianceDocument> = emptyList(),
  val challans: List<Challan> = emptyList(),
  val staff: List<StaffMember> = emptyList(),
  val auditLogs: List<AuditLog> = emptyList(),
  val notifications: List<AppNotification> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class FleetViewModel(
  private val authRepo: AuthAndBusinessRepository,
  private val masterRepo: FleetMasterRepository,
  private val opsRepo: TripAndMoneyRepository,
  private val prefs: PreferencesManager,
  val currentUserId: String
) : ViewModel() {

  private val _dateRangePreset = MutableStateFlow(DateRangePreset.THIS_MONTH)
  val dateRangePreset: StateFlow<DateRangePreset> = _dateRangePreset.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private val _errorBanner = MutableStateFlow<String?>(null)
  val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  val localSettings: StateFlow<LocalAppSettings> = prefs.settingsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalAppSettings())

  private val businessFlow: Flow<Pair<UserProfile?, List<Business>>> = combine(
    authRepo.observeUserProfile(currentUserId),
    authRepo.observeBusinesses(currentUserId)
  ) { profile, businesses -> profile to businesses }

  val fleetState: StateFlow<UiState<FleetDataBundle>> = businessFlow
    .flatMapLatest { (profile, businesses) ->
      val activeBiz = businesses.firstOrNull { it.id == profile?.activeBusinessId }
        ?: businesses.firstOrNull()
      if (activeBiz == null) {
        flowOf(
          FleetDataBundle(
            userProfile = profile,
            businesses = businesses,
            activeBusiness = null
          )
        )
      } else {
        val bizId = activeBiz.id
        val masterPartFlow = combine(
          masterRepo.observeTrucks(bizId, currentUserId),
          masterRepo.observeDrivers(bizId, currentUserId),
          masterRepo.observeCustomers(bizId, currentUserId),
          masterRepo.observeSuppliers(bizId, currentUserId),
          masterRepo.observeBookings(bizId, currentUserId),
          masterRepo.observeTrips(bizId, currentUserId),
          masterRepo.observeFuelEntries(bizId, currentUserId),
          masterRepo.observeExpenses(bizId, currentUserId)
        ) { arr ->
          @Suppress("UNCHECKED_CAST")
          FleetMasterPart(
            trucks = arr[0] as List<Truck>,
            drivers = arr[1] as List<Driver>,
            customers = arr[2] as List<Customer>,
            suppliers = arr[3] as List<Supplier>,
            bookings = arr[4] as List<Booking>,
            trips = arr[5] as List<Trip>,
            fuelEntries = arr[6] as List<FuelEntry>,
            expenses = arr[7] as List<Expense>
          )
        }
        val secondaryPartFlow = combine(
          masterRepo.observeMaintenance(bizId, currentUserId),
          masterRepo.observeTyres(bizId, currentUserId),
          masterRepo.observeServiceSchedules(bizId, currentUserId),
          masterRepo.observePayments(bizId, currentUserId),
          masterRepo.observeInvoices(bizId, currentUserId),
          masterRepo.observeBilties(bizId, currentUserId),
          masterRepo.observeDriverLedger(bizId, currentUserId),
          masterRepo.observeAttendance(bizId, currentUserId)
        ) { arr ->
          @Suppress("UNCHECKED_CAST")
          FleetSecondaryPart(
            maintenance = arr[0] as List<MaintenanceRecord>,
            tyres = arr[1] as List<TyreRecord>,
            schedules = arr[2] as List<ServiceSchedule>,
            payments = arr[3] as List<Payment>,
            invoices = arr[4] as List<Invoice>,
            bilties = arr[5] as List<Bilty>,
            driverLedger = arr[6] as List<DriverLedgerEntry>,
            attendance = arr[7] as List<AttendanceRecord>
          )
        }
        val adminPartFlow = combine(
          masterRepo.observeSalaries(bizId, currentUserId),
          masterRepo.observeAccounts(bizId, currentUserId),
          masterRepo.observeAccountEntries(bizId, currentUserId),
          masterRepo.observeDocuments(bizId, currentUserId),
          masterRepo.observeChallans(bizId, currentUserId),
          masterRepo.observeStaff(bizId, currentUserId),
          masterRepo.observeAuditLogs(bizId, currentUserId),
          masterRepo.observeNotifications(bizId, currentUserId)
        ) { arr ->
          @Suppress("UNCHECKED_CAST")
          FleetAdminPart(
            salaries = arr[0] as List<SalaryRecord>,
            accounts = arr[1] as List<BankAccount>,
            accountEntries = arr[2] as List<AccountEntry>,
            documents = arr[3] as List<ComplianceDocument>,
            challans = arr[4] as List<Challan>,
            staff = arr[5] as List<StaffMember>,
            auditLogs = arr[6] as List<AuditLog>,
            notifications = arr[7] as List<AppNotification>
          )
        }

        combine(masterPartFlow, secondaryPartFlow, adminPartFlow) { master, sec, admin ->
          FleetDataBundle(
            userProfile = profile,
            businesses = businesses,
            activeBusiness = activeBiz,
            trucks = master.trucks,
            drivers = master.drivers,
            customers = master.customers,
            suppliers = master.suppliers,
            bookings = master.bookings,
            trips = master.trips,
            fuelEntries = master.fuelEntries,
            expenses = master.expenses,
            maintenance = sec.maintenance,
            tyres = sec.tyres,
            serviceSchedules = sec.schedules,
            payments = sec.payments,
            invoices = sec.invoices,
            bilties = sec.bilties,
            driverLedger = sec.driverLedger,
            attendance = sec.attendance,
            salaries = admin.salaries,
            accounts = admin.accounts,
            accountEntries = admin.accountEntries,
            documents = admin.documents,
            challans = admin.challans,
            staff = admin.staff,
            auditLogs = admin.auditLogs,
            notifications = admin.notifications
          )
        }
      }
    }
    .map<FleetDataBundle, UiState<FleetDataBundle>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing fleet data", rootError)
      emit(UiState.Error(rootError.message ?: "Saved on phone, will sync when online"))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading
    )

  fun setDateRange(preset: DateRangePreset) {
    _dateRangePreset.value = preset
  }

  fun clearToast() {
    _toastMessage.value = null
  }

  fun clearError() {
    _errorBanner.value = null
  }

  fun showToast(msg: String) {
    _toastMessage.value = msg
  }

  fun ensureSignedInProfile(displayName: String, email: String?) {
    viewModelScope.launch {
      val lang = localSettings.value.language.code
      authRepo.ensureUserProfile(currentUserId, displayName, email, lang)
    }
  }

  fun setLanguage(lang: AppLanguage) {
    viewModelScope.launch {
      prefs.setLanguage(lang)
      authRepo.updateUserPreferences(currentUserId, language = lang.code)
    }
  }

  fun setLargeText(enabled: Boolean) {
    viewModelScope.launch {
      prefs.setLargeText(enabled)
      authRepo.updateUserPreferences(currentUserId, largeText = enabled)
    }
  }

  fun setPinCode(pin: String) {
    viewModelScope.launch {
      prefs.setPinCode(pin)
      authRepo.updateUserPreferences(currentUserId, pinCode = pin)
      _toastMessage.value = "PIN updated"
    }
  }

  fun setActiveMode(mode: String) {
    viewModelScope.launch {
      prefs.setActiveMode(mode)
      authRepo.updateUserPreferences(currentUserId, activeMode = mode)
    }
  }

  fun switchBusiness(businessId: String) {
    viewModelScope.launch {
      authRepo.updateUserPreferences(currentUserId, activeBusinessId = businessId)
        .onSuccess { _toastMessage.value = "Switched business" }
        .onFailure { _errorBanner.value = it.localizedMessage }
    }
  }

  fun createBusiness(
    ownerName: String,
    businessName: String,
    city: String,
    state: String,
    businessType: String,
    gstin: String,
    pan: String,
    address: String,
    biltyPrefix: String,
    fyStartMonth: Long,
    onSuccess: (String) -> Unit = {}
  ) {
    runMutation("Business setup saved") {
      authRepo.createBusinessWithDefaults(
        ownerName = ownerName,
        businessName = businessName,
        city = city,
        state = state,
        businessType = businessType,
        gstin = gstin,
        pan = pan,
        address = address,
        biltyPrefix = biltyPrefix,
        fyStartMonth = fyStartMonth
      ).also { res -> res.onSuccess { onSuccess(it) } }
    }
  }

  fun updateBusiness(business: Business) {
    runMutation("Business profile updated") {
      authRepo.updateBusiness(business)
    }
  }

  fun saveTruck(business: Business, truck: Truck, onDone: (String) -> Unit = {}) {
    val msg = if (truck.id.isBlank()) "Truck add ho gaya" else "Update ho gaya"
    runMutation(msg) {
      masterRepo.saveTruck(business.id, business.ownerUid, business.memberUids, truck)
        .also { res -> res.onSuccess { onDone(it) } }
    }
  }

  fun archiveTruck(business: Business, truck: Truck, onDone: () -> Unit = {}) {
    runMutation("Truck archived") {
      masterRepo.archiveTruck(business.id, truck.id, business.memberUids, truck.regNo)
        .also { res -> res.onSuccess { onDone() } }
    }
  }

  fun correctOdometer(business: Business, truckId: String, newOdometer: Long, reason: String) {
    runMutation("Odometer updated") {
      masterRepo.correctTruckOdometer(business.id, truckId, newOdometer, reason, business.memberUids)
    }
  }

  fun saveDriver(business: Business, driver: Driver, onDone: (String) -> Unit = {}) {
    val msg = if (driver.id.isBlank()) "Driver add ho gaya" else "Update ho gaya"
    runMutation(msg) {
      masterRepo.saveDriver(business.id, business.ownerUid, business.memberUids, driver)
        .also { res -> res.onSuccess { onDone(it) } }
    }
  }

  fun assignTruckToDriver(business: Business, driverId: String, truckId: String) {
    runMutation("Truck assigned") {
      masterRepo.assignTruckToDriver(business.id, driverId, truckId, business.memberUids)
    }
  }

  fun markAttendance(business: Business, driverId: String, date: String, status: String) {
    runMutation("Attendance saved") {
      masterRepo.markAttendance(business.id, business.ownerUid, business.memberUids, driverId, date, status)
    }
  }

  fun giveDriverAdvance(
    business: Business,
    driver: Driver,
    amountPaise: Long,
    date: String,
    purpose: String,
    tripId: String,
    mode: String,
    accountId: String,
    recoveryPlan: String,
    notes: String
  ) {
    runMutation("Advance recorded") {
      masterRepo.addDriverAdvance(
        business.id, business.memberUids, driver, amountPaise, date, purpose, tripId, mode, accountId, recoveryPlan, notes
      )
    }
  }

  fun saveCustomer(business: Business, customer: Customer, onDone: (String) -> Unit = {}) {
    runMutation("Customer saved") {
      masterRepo.saveCustomer(business.id, business.ownerUid, business.memberUids, customer)
        .also { res -> res.onSuccess { onDone(it) } }
    }
  }

  fun archiveCustomer(business: Business, customerId: String) {
    runMutation("Customer archived") {
      masterRepo.archiveCustomer(business.id, customerId)
    }
  }

  fun saveSupplier(business: Business, supplier: Supplier, onDone: (String) -> Unit = {}) {
    runMutation("Supplier saved") {
      masterRepo.saveSupplier(business.id, business.ownerUid, business.memberUids, supplier)
        .also { res -> res.onSuccess { onDone(it) } }
    }
  }

  fun saveBooking(business: Business, booking: Booking, onDone: (String) -> Unit = {}) {
    runMutation("Booking saved") {
      masterRepo.saveBooking(business.id, business.ownerUid, business.memberUids, booking)
        .also { res -> res.onSuccess { onDone(it) } }
    }
  }

  fun createTrip(
    bundle: FleetDataBundle,
    trip: Trip,
    generateBiltyNow: Boolean,
    onDone: (String) -> Unit = {}
  ) {
    val biz = bundle.activeBusiness ?: return
    val msg = if (trip.status == "RUNNING") "Trip shuru ho gayi" else "Trip saved"
    runMutation(msg) {
      opsRepo.createTripAndLink(
        businessId = biz.id,
        members = biz.memberUids,
        trip = trip,
        cashAccountId = bundle.cashAccount?.id.orEmpty(),
        bankAccountId = bundle.bankAccount?.id.orEmpty(),
        generateBiltyNow = generateBiltyNow,
        biltyPrefix = biz.biltyPrefix
      ).also { res -> res.onSuccess { onDone(it) } }
    }
  }

  fun startBookedTrip(business: Business, trip: Trip, startOdometer: Long, photoUri: String) {
    runMutation("Trip shuru ho gayi") {
      opsRepo.startBookedTrip(business.id, trip, startOdometer, photoUri)
    }
  }

  fun updateTripStage(business: Business, tripId: String, stage: String, delayed: Boolean = false) {
    runMutation("Trip stage updated") {
      opsRepo.updateTripStage(business.id, tripId, stage, delayed)
    }
  }

  fun deliverTripWithPod(
    business: Business,
    trip: Trip,
    endOdometer: Long,
    shortageQty: Double,
    shortagePaise: Long,
    damageQty: Double,
    damagePaise: Long,
    detentionDays: Long,
    detentionChargePaise: Long,
    podUri: String,
    receiverName: String,
    receiverPhone: String,
    onDone: () -> Unit = {}
  ) {
    runMutation("Delivery confirmed") {
      opsRepo.deliverTripWithPod(
        business.id, trip, endOdometer, shortageQty, shortagePaise,
        damageQty, damagePaise, detentionDays, detentionChargePaise, podUri, receiverName, receiverPhone
      ).also { res -> res.onSuccess { onDone() } }
    }
  }

  fun closeTrip(
    bundle: FleetDataBundle,
    trip: Trip,
    closingRemarks: String,
    driverSettlementPaise: Long,
    finalPaymentReceivedPaise: Long,
    onDone: () -> Unit = {}
  ) {
    val biz = bundle.activeBusiness ?: return
    runMutation("Trip closed & settled") {
      opsRepo.closeTripAndSettle(
        businessId = biz.id,
        members = biz.memberUids,
        trip = trip,
        closingRemarks = closingRemarks,
        driverSettlementPaise = driverSettlementPaise,
        finalPaymentReceivedPaise = finalPaymentReceivedPaise,
        depositAccountId = bundle.bankAccount?.id ?: bundle.cashAccount?.id.orEmpty()
      ).also { res -> res.onSuccess { onDone() } }
    }
  }

  fun cancelTrip(business: Business, trip: Trip, reason: String) {
    runMutation("Trip cancelled") {
      opsRepo.cancelTrip(business.id, business.memberUids, trip, reason)
    }
  }

  fun addFuelEntry(bundle: FleetDataBundle, entry: FuelEntry, onDone: () -> Unit = {}) {
    val biz = bundle.activeBusiness ?: return
    val msg = if (entry.approvalStatus == "PENDING") "Submitted for owner approval" else "Diesel entry save"
    runMutation(msg) {
      opsRepo.addFuelEntry(biz.id, biz.memberUids, entry, bundle.cashAccount?.id.orEmpty())
        .also { res -> res.onSuccess { onDone() } }
    }
  }

  fun approveFuel(business: Business, entry: FuelEntry) {
    runMutation("Diesel entry approved") { opsRepo.approveFuelEntry(business.id, entry) }
  }

  fun rejectFuel(business: Business, entryId: String, reason: String) {
    runMutation("Diesel entry rejected") { opsRepo.rejectFuelEntry(business.id, entryId, reason) }
  }

  fun addExpense(bundle: FleetDataBundle, expense: Expense, onDone: () -> Unit = {}) {
    val biz = bundle.activeBusiness ?: return
    val msg = if (expense.approvalStatus == "PENDING") "Submitted for owner approval" else "Expense saved"
    runMutation(msg) {
      opsRepo.addExpense(biz.id, biz.memberUids, expense, bundle.cashAccount?.id.orEmpty())
        .also { res -> res.onSuccess { onDone() } }
    }
  }

  fun approveExpense(business: Business, expenseId: String) {
    runMutation("Expense approved") { opsRepo.approveExpense(business.id, expenseId) }
  }

  fun rejectExpense(business: Business, expenseId: String, reason: String) {
    runMutation("Expense rejected") { opsRepo.rejectExpense(business.id, expenseId, reason) }
  }

  fun importFastag(business: Business, rows: List<FastagParsedRow>, onDone: (Int) -> Unit = {}) {
    runMutation("FASTag tolls imported") {
      opsRepo.importFastagRows(business.id, business.memberUids, rows)
        .also { res -> res.onSuccess { onDone(it) } }
    }
  }

  fun addMaintenance(bundle: FleetDataBundle, record: MaintenanceRecord, onDone: () -> Unit = {}) {
    val biz = bundle.activeBusiness ?: return
    runMutation("Service / repair saved") {
      opsRepo.addMaintenanceAndExpense(biz.id, biz.memberUids, record, bundle.cashAccount?.id.orEmpty())
        .also { res -> res.onSuccess { onDone() } }
    }
  }

  fun markBackOnRoad(business: Business, maintId: String, truckId: String) {
    runMutation("Truck marked back on road") {
      opsRepo.markTruckBackOnRoad(business.id, maintId, truckId)
    }
  }

  fun saveTyre(business: Business, tyre: TyreRecord) {
    runMutation("Tyre saved") { opsRepo.saveTyre(business.id, business.memberUids, tyre) }
  }

  fun updateTyreStatus(business: Business, tyreId: String, status: String, retreads: Long) {
    runMutation("Tyre status updated") { opsRepo.updateTyreStatus(business.id, tyreId, status, retreads) }
  }

  fun saveServiceSchedule(business: Business, schedule: ServiceSchedule) {
    runMutation("Service schedule saved") { opsRepo.saveServiceSchedule(business.id, business.memberUids, schedule) }
  }

  fun recordPayment(business: Business, payment: Payment, partyName: String, onDone: () -> Unit = {}) {
    val msg = if (payment.direction == "IN") "Paisa aa gaya" else "Paisa gaya recorded"
    runMutation(msg) {
      opsRepo.recordPayment(business.id, business.memberUids, payment, partyName)
        .also { res -> res.onSuccess { onDone() } }
    }
  }

  fun updateChequeStatus(business: Business, paymentId: String, status: String, bounceChargePaise: Long) {
    runMutation("Cheque status updated") {
      opsRepo.updateChequeStatus(business.id, paymentId, status, bounceChargePaise)
    }
  }

  fun paySalary(business: Business, salary: SalaryRecord, driverName: String, accountId: String, payMode: String) {
    runMutation("Salary paid & posted") {
      opsRepo.paySalaryAndPost(business.id, business.memberUids, salary, driverName, accountId, payMode)
    }
  }

  fun addBankAccount(business: Business, account: BankAccount) {
    runMutation("Account added") { opsRepo.addBankAccount(business.id, business.memberUids, account) }
  }

  fun addAccountEntry(business: Business, entry: AccountEntry) {
    runMutation("Cashbook entry saved") { opsRepo.addManualAccountEntry(business.id, business.memberUids, entry) }
  }

  fun transferFunds(business: Business, fromId: String, toId: String, amountPaise: Long, date: String, notes: String) {
    runMutation("Funds transferred") {
      opsRepo.transferFunds(business.id, business.memberUids, fromId, toId, amountPaise, date, notes)
    }
  }

  fun saveDocument(bundle: FleetDataBundle, doc: ComplianceDocument, recordAsExpense: Boolean) {
    val biz = bundle.activeBusiness ?: return
    runMutation("Document saved") {
      opsRepo.saveComplianceDocument(biz.id, biz.memberUids, doc, recordAsExpense, bundle.bankAccount?.id ?: bundle.cashAccount?.id.orEmpty())
    }
  }

  fun saveChallan(business: Business, challan: Challan) {
    runMutation("Challan recorded") { opsRepo.saveChallan(business.id, business.memberUids, challan) }
  }

  fun updateChallanStatus(business: Business, challanId: String, status: String) {
    runMutation("Challan updated") { opsRepo.updateChallanStatus(business.id, challanId, status) }
  }

  fun generateBilty(business: Business, bilty: Bilty, onDone: () -> Unit = {}) {
    runMutation("Bilty / LR generated") {
      opsRepo.generateBilty(business.id, business.memberUids, bilty, business.nextLrNumber)
        .also { res -> res.onSuccess { onDone() } }
    }
  }

  fun createInvoice(business: Business, invoice: Invoice, onDone: () -> Unit = {}) {
    runMutation("Invoice generated") {
      opsRepo.createInvoice(business.id, business.memberUids, invoice)
        .also { res -> res.onSuccess { onDone() } }
    }
  }

  fun updateInvoiceStatus(business: Business, invoiceId: String, status: String) {
    runMutation("Invoice updated") { opsRepo.updateInvoiceStatus(business.id, invoiceId, status) }
  }

  fun saveStaff(business: Business, staff: StaffMember) {
    runMutation("Staff member saved") { opsRepo.saveStaffMember(business.id, business.memberUids, staff) }
  }

  fun markAllNotificationsRead(business: Business, ids: List<String>) {
    if (ids.isEmpty()) return
    runMutation("Notifications marked read") { opsRepo.markAllNotificationsRead(business.id, ids) }
  }

  fun loadPatelRoadlinesDemo(bundle: FleetDataBundle) {
    val biz = bundle.activeBusiness ?: return
    runMutation("Patel Roadlines sample fleet loaded") {
      opsRepo.seedPatelRoadlinesDemoData(
        businessId = biz.id,
        members = biz.memberUids,
        cashAccountId = bundle.cashAccount?.id.orEmpty(),
        bankAccountId = bundle.bankAccount?.id.orEmpty()
      )
    }
  }

  private fun <T> runMutation(successMessage: String, block: suspend () -> Result<T>) {
    viewModelScope.launch {
      _isSaving.value = true
      try {
        val result = block()
        result.onSuccess {
          _toastMessage.value = successMessage
        }.onFailure { err ->
          _errorBanner.value = err.localizedMessage ?: "Saved on phone, will sync"
        }
      } finally {
        _isSaving.value = false
      }
    }
  }

  companion object {
    private const val TAG = "FleetVM"
    private const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
