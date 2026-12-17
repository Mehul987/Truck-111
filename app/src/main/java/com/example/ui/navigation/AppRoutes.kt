package com.example.ui.navigation

object AppRoutes {
  const val TAB_HOME = "tab_home"
  const val TAB_TRIPS = "tab_trips"
  const val TAB_FLEET = "tab_fleet"
  const val TAB_KHATA = "tab_khata"
  const val TAB_MORE = "tab_more"

  const val TRIP_WIZARD = "trip_wizard"
  const val TRIP_WIZARD_WITH_TRUCK = "trip_wizard?truckId={truckId}&customerId={customerId}&bookingId={bookingId}&parentTripId={parentTripId}"
  const val TRIP_DETAIL = "trip_detail/{tripId}"

  const val TRUCK_FORM = "truck_form?truckId={truckId}"
  const val TRUCK_DETAIL = "truck_detail/{truckId}"

  const val DRIVER_FORM = "driver_form?driverId={driverId}"
  const val DRIVER_DETAIL = "driver_detail/{driverId}"

  const val MAINTENANCE_HOME = "maintenance_home"

  const val CUSTOMER_FORM = "customer_form?customerId={customerId}"
  const val CUSTOMER_DETAIL = "customer_detail/{customerId}"
  const val SUPPLIER_DETAIL = "supplier_detail/{supplierId}"

  const val RECEIVE_PAYMENT = "receive_payment?customerId={customerId}"
  const val MAKE_PAYMENT = "make_payment?supplierId={supplierId}"
  const val CHEQUE_TRACKER = "cheque_tracker"
  const val AGEING_REPORT = "ageing_report"

  const val ADD_DIESEL = "add_diesel?tripId={tripId}&truckId={truckId}"
  const val DIESEL_HOME = "diesel_home"
  const val ADD_EXPENSE = "add_expense?tripId={tripId}&truckId={truckId}"
  const val EXPENSE_HOME = "expense_home"
  const val FASTAG_IMPORT = "fastag_import"

  const val PAYROLL_HOME = "payroll_home"
  const val GIVE_ADVANCE = "give_advance?driverId={driverId}"
  const val ACCOUNTING_HOME = "accounting_home"
  const val PROFIT_LOSS = "profit_loss"
  const val REPORTS_HOME = "reports_home"

  const val BOOKINGS_HOME = "bookings_home"
  const val DOCUMENTS_HOME = "documents_home"
  const val CHALLANS_HOME = "challans_home"
  const val BILTY_INVOICE_HOME = "bilty_invoice_home"

  const val NOTIFICATIONS = "notifications"
  const val APPROVALS_QUEUE = "approvals_queue"
  const val STAFF_ROLES = "staff_roles"
  const val AUDIT_LOG = "audit_log"
  const val SETTINGS = "settings"

  fun tripDetail(id: String) = "trip_detail/$id"
  fun tripWizard(truckId: String = "", customerId: String = "", bookingId: String = "", parentTripId: String = "") =
    "trip_wizard?truckId=$truckId&customerId=$customerId&bookingId=$bookingId&parentTripId=$parentTripId"
  fun truckForm(truckId: String = "") = "truck_form?truckId=$truckId"
  fun truckDetail(id: String) = "truck_detail/$id"
  fun driverForm(driverId: String = "") = "driver_form?driverId=$driverId"
  fun driverDetail(id: String) = "driver_detail/$id"
  fun customerForm(customerId: String = "") = "customer_form?customerId=$customerId"
  fun customerDetail(id: String) = "customer_detail/$id"
  fun supplierDetail(id: String) = "supplier_detail/$id"
  fun receivePayment(customerId: String = "") = "receive_payment?customerId=$customerId"
  fun makePayment(supplierId: String = "") = "make_payment?supplierId=$supplierId"
  fun addDiesel(tripId: String = "", truckId: String = "") = "add_diesel?tripId=$tripId&truckId=$truckId"
  fun addExpense(tripId: String = "", truckId: String = "") = "add_expense?tripId=$tripId&truckId=$truckId"
  fun giveAdvance(driverId: String = "") = "give_advance?driverId=$driverId"
}
